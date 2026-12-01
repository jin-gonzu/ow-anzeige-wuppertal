package de.owanzeige.app.update

import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import de.owanzeige.app.util.Constants
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * UpdateManager – Self-Update der App über GitHub Releases.
 *
 * Ablauf:
 *  1. [checkForUpdate] lädt `version.json` vom neuesten GitHub-Release
 *     (statische URL, kein api.github.com-Call -> kein Rate-Limit) und
 *     vergleicht den `versionCode` mit dem der installierten App.
 *  2. [startDownload] lädt die APK über den System-DownloadManager in das
 *     app-private externe Download-Verzeichnis und prüft afterwards den
 *     SHA256-Hash der Datei gegen den Wert aus `version.json`.
 *  3. [install] startet den Paket-Installer über einen FileProvider –
 *     vorher wird `canRequestPackageInstalls()` geprüft; fehlt die Erlaubnis,
 *     wird der Nutzer zu den Einstellungen geschickt und die Datei als
 *     `pendingInstall` gemerkt ([tryInstallPending] stößt die Installation
 *     nach der Rückkehr in die App an).
 *
 * WICHTIG: Updates funktionieren nur zwischen APKs mit derselben Signatur.
 * Die Release-APKs werden in der CI mit dem Keystore aus den Secrets signiert;
 * ein lokal gebauter Debug-Build kann den Update-Dialog zwar anzeigen, die
 * Installation würde aber an der abweichenden Signatur scheitern.
 *
 * Alle Netzwerk-/ Dateioperationen laufen auf Dispatchers.IO, der State wird
 * auf dem Main-Thread aktualisiert (der übergebene Scope ist i. d. R. der
 * lifecycleScope der Activity).
 */
class UpdateManager(
    private val context: Context,
    private val scope: CoroutineScope
) {
    companion object {
        private const val TAG = "UpdateManager"
        /** Dateiname der heruntergeladenen APK im app-privaten Download-Ordner. */
        private const val UPDATE_APK_NAME = "update.apk"
        /** Poll-Intervall für den Download-Fortschritt. */
        private const val PROGRESS_POLL_MS = 500L
    }

    /** Informationen über einen Release, wie sie in version.json stehen. */
    data class ReleaseInfo(
        val tag: String,
        val versionName: String,
        val versionCode: Long,
        val sha256: String,
        val apkName: String
    )

    /** Version der aktuell installierten App (für Anzeige + Vergleich). */
    data class AppVersion(
        val packageName: String,
        val versionName: String,
        val versionCode: Long
    )

    /**
     * UI-Zustand des Update-Flusses. Die Activity/Settings-Screen zeigen je
     * nach Zustand einen passenden Dialog an.
     */
    sealed interface UiState {
        /** Kein Update geprüft bzw. App ist aktuell (oder Dialog geschlossen). */
        data object Idle : UiState
        /** Update-Prüfung läuft gerade. */
        data object Checking : UiState
        /** Ein neuerer Release existiert – Download kann gestartet werden. */
        data class Available(val info: ReleaseInfo) : UiState
        /** Download läuft; progress ist 0..1, oder -1 wenn die Gesamtgröße unbekannt ist. */
        data class Downloading(val info: ReleaseInfo, val progress: Float) : UiState
        /** APK ist heruntergeladen und der SHA256-Hash stimmt – bereit zur Installation. */
        data class ReadyToInstall(val info: ReleaseInfo, val file: File) : UiState
        /** Sichtbarer Fehler (Dialog mit Retry) – wird nie stillschweigend geschluckt. */
        data class Error(val message: String) : UiState
    }

    private val _state = MutableStateFlow<UiState>(UiState.Idle)
    val state: StateFlow<UiState> = _state.asStateFlow()

    private val downloadManager =
        context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager

    /** ID des laufenden Downloads (DownloadManager.enqueue), -1 wenn keiner läuft. */
    private var downloadId: Long = -1L

    /** Gemerkte APK-Datei, deren Installation nach der Erlaubnis in den Settings starten soll. */
    private var pendingInstall: File? = null

    /**
     * Empfängt ACTION_DOWNLOAD_COMPLETE vom System. Ab API 33 muss der Receiver
     * mit RECEIVER_NOT_EXPORTED registriert werden ( zielgerichtet an diese App);
     * ContextCompat erledigt das versionsabhängig.
     */
    private val downloadReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context, intent: Intent) {
            val id = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L)
            if (id == downloadId) {
                scope.launch { onDownloadComplete(id) }
            }
        }
    }

    init {
        ContextCompat.registerReceiver(
            context,
            downloadReceiver,
            IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE),
            Context.RECEIVER_NOT_EXPORTED
        )
    }

    /** Entfernt den BroadcastReceiver – wird aus MainActivity.onDestroy aufgerufen. */
    fun release() {
        runCatching { context.unregisterReceiver(downloadReceiver) }
    }

    /** Schließt den Dialog: zurück auf Idle (z. B. "Später" / "Schließen"). */
    fun dismiss() {
        _state.value = UiState.Idle
    }

    /** Version der aktuell installierten App aus dem PackageManager lesen. */
    @Suppress("DEPRECATION")
    fun currentAppVersion(): AppVersion {
        val pm = context.packageManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val info = pm.getPackageInfo(
                context.packageName,
                PackageManager.PackageInfoFlags.of(0)
            )
            AppVersion(context.packageName, info.versionName ?: "?", info.longVersionCode)
        } else {
            val info = pm.getPackageInfo(context.packageName, 0)
            AppVersion(context.packageName, info.versionName ?: "?", info.versionCode.toLong())
        }
    }

    /**
     * Prüft, ob auf GitHub ein neuerer Release existiert. Lädt dazu version.json
     * (statische "latest/download"-URL – bewusst kein api.github.com-Call, damit
     * kein Rate-Limit zuschlägt) und vergleicht den versionCode mit der
     * installierten App. Bei neuem Release -> [UiState.Available], sonst [UiState.Idle].
     * Fehler werden geloggt UND als [UiState.Error] sichtbar gemeldet.
     */
    fun checkForUpdate() {
        scope.launch {
            _state.value = UiState.Checking
            try {
                val info = fetchLatestReleaseInfo()
                val current = currentAppVersion().versionCode
                Log.d(TAG, "Release ${info.tag} (versionCode ${info.versionCode}), lokal $current")
                _state.value =
                    if (info.versionCode > current) UiState.Available(info)
                    else UiState.Idle
            } catch (e: Exception) {
                Log.e(TAG, "Update-Prüfung fehlgeschlagen", e)
                _state.value = UiState.Error(
                    "Update-Prüfung fehlgeschlagen: ${e.message ?: e.javaClass.simpleName}"
                )
            }
        }
    }

    /**
     * Lädt version.json vom neuesten GitHub-Release und parst die Felder.
     * Läuft auf Dispatchers.IO, weil es ein Netzwerkzugriff ist.
     */
    private suspend fun fetchLatestReleaseInfo(): ReleaseInfo = withContext(Dispatchers.IO) {
        val connection = (URL(Constants.VERSION_JSON_URL).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15000
            readTimeout = 15000
            // GitHub verlangt prinzipiell einen User-Agent.
            setRequestProperty("User-Agent", "OW-Anzeige-Wuppertal-App")
            // "latest/download" leitet (302) auf die eigentliche Asset-URL weiter –
            // HttpURLConnection folgt Redirects standardmäßig.
            instanceFollowRedirects = true
        }
        try {
            val code = connection.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("HTTP $code beim Laden von version.json")
            }
            val body = connection.inputStream.use { it.bufferedReader().readText() }
            val json = JSONObject(body)
            ReleaseInfo(
                tag = json.getString("tag"),
                versionName = json.getString("versionName"),
                versionCode = json.getLong("versionCode"),
                sha256 = json.getString("sha256"),
                apkName = json.getString("apk")
            )
        } finally {
            connection.disconnect()
        }
    }

    /**
     * Startet den Download der Update-APK über den System-DownloadManager.
     * Das Ziel ist das app-private externe Download-Verzeichnis (ohne extra
     * Berechtigung nutzbar) – dieselbe Datei, die später über den FileProvider
     * installiert wird. Der Fortschritt wird alle 500 ms gepollt und als
     * [UiState.Downloading] gemeldet; bei Erfolg prüft [onDownloadComplete]
     * den SHA256-Hash.
     */
    fun startDownload(info: ReleaseInfo) {
        scope.launch {
            try {
                val file = updateApkFile()
                // Eine evtl. alte Datei von einem früheren Versuch entfernen,
                // damit die SHA256-Prüfung nicht versehentlich eine Stale-Datei bestätigt.
                if (file.exists()) file.delete()

                val request = DownloadManager.Request(Uri.parse(Constants.apkDownloadUrl(info.apkName)))
                    .setTitle("OW-Anzeige Update ${info.versionName}")
                    .setDescription("Lädt Version ${info.versionName} (${info.tag}) herunter …")
                    .setMimeType("application/vnd.android.package-archive")
                    .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                    .setDestinationInExternalFilesDir(
                        context,
                        Environment.DIRECTORY_DOWNLOADS,
                        UPDATE_APK_NAME
                    )
                downloadId = downloadManager.enqueue(request)
                _state.value = UiState.Downloading(info, -1f)
                pollDownloadProgress(info)
            } catch (e: Exception) {
                Log.e(TAG, "Download konnte nicht gestartet werden", e)
                _state.value = UiState.Error(
                    "Download fehlgeschlagen: ${e.message ?: e.javaClass.simpleName}"
                )
            }
        }
    }

    /** Datei-Objekt der Update-APK im app-privaten externen Download-Ordner. */
    private fun updateApkFile(): File =
        File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), UPDATE_APK_NAME)

    /**
     * Pollt den Fortschritt des Downloads alle 500 ms und aktualisiert den State.
     * Beendet sich, sobald der State nicht mehr [UiState.Downloading] ist –
     * der Abschluss (Erfolg/Fehler) wird von [onDownloadComplete] gesetzt,
     * das sowohl vom BroadcastReceiver als auch von hier aus aufgerufen wird.
     */
    private suspend fun pollDownloadProgress(info: ReleaseInfo) {
        while (_state.value is UiState.Downloading) {
            val s = queryDownloadStatus(downloadId)
            if (s == null) {
                // Download nicht (mehr) in der DownloadManager-Datenbank – weiter pollen.
                delay(PROGRESS_POLL_MS)
                continue
            }
            when (s.status) {
                DownloadManager.STATUS_RUNNING, DownloadManager.STATUS_PAUSED -> {
                    val progress =
                        if (s.totalBytes > 0) s.downloadedBytes.toFloat() / s.totalBytes.toFloat()
                        else -1f
                    _state.value = UiState.Downloading(info, progress)
                }
                DownloadManager.STATUS_SUCCESSFUL -> {
                    onDownloadComplete(downloadId)
                    return
                }
                DownloadManager.STATUS_FAILED -> {
                    Log.e(TAG, "Download fehlgeschlagen, Grund=${s.reason}")
                    _state.value = UiState.Error(
                        "Download fehlgeschlagen (Grund ${s.reason}). Bitte erneut versuchen."
                    )
                    return
                }
                else -> { /* STATUS_PENDING – weiter pollen */ }
            }
            delay(PROGRESS_POLL_MS)
        }
    }

    /** Abgefragter Zustand eines Downloads in der DownloadManager-Datenbank. */
    private data class DownloadStatus(
        val status: Int,
        val totalBytes: Long,
        val downloadedBytes: Long,
        val reason: Int
    )

    /**
     * Fragt Status, Gesamtgröße, heruntergeladene Bytes und Fehlergrund des
     * Downloads ab. Rückgabe null, wenn der Download nicht (mehr) gefunden wird.
     */
    private suspend fun queryDownloadStatus(id: Long): DownloadStatus? =
        withContext(Dispatchers.IO) {
            val query = DownloadManager.Query().setFilterById(id)
            downloadManager.query(query).use { cursor ->
                if (!cursor.moveToFirst()) return@withContext null
                DownloadStatus(
                    status = cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS)),
                    totalBytes = cursor.getLong(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)),
                    downloadedBytes = cursor.getLong(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)),
                    reason = cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON))
                )
            }
        }

    /**
     * Wird bei ACTION_DOWNLOAD_COMPLETE (Receiver) und vom Poller bei
     * STATUS_SUCCESSFUL aufgerufen. Idempotent: nur der erste Aufruf während
     * [UiState.Downloading] zählt. Prüft den SHA256-Hash der Datei gegen den
     * Wert aus version.json und setzt dann [UiState.ReadyToInstall] – oder löscht
     * die Datei und meldet [UiState.Error], wenn der Hash nicht stimmt.
     */
    private suspend fun onDownloadComplete(id: Long) {
        val current = _state.value
        if (current !is UiState.Downloading) return
        val info = current.info
        try {
            val status = queryDownloadStatus(id)
            if (status?.status != DownloadManager.STATUS_SUCCESSFUL) {
                _state.value = UiState.Error("Download wurde nicht erfolgreich abgeschlossen.")
                return
            }
            val file = updateApkFile()
            val actualSha = sha256Hex(file)
            if (actualSha.equals(info.sha256, ignoreCase = true)) {
                Log.d(TAG, "SHA256 OK (${info.tag}) – bereit zur Installation")
                _state.value = UiState.ReadyToInstall(info, file)
            } else {
                // Datei löschen, damit keine manipulierte/beschädigte APK installiert wird.
                file.delete()
                Log.e(TAG, "SHA256-Prüfung fehlgeschlagen: erwartet ${info.sha256}, erhalten $actualSha")
                _state.value = UiState.Error(
                    "Integritätsprüfung fehlgeschlagen (SHA256 stimmt nicht). Datei wurde gelöscht."
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Fehler beim Abschluss des Downloads", e)
            _state.value = UiState.Error(
                "Download-Abschluss fehlgeschlagen: ${e.message ?: e.javaClass.simpleName}"
            )
        }
    }

    /** SHA256-Hash einer Datei als hex-String (kleingeschrieben), auf Dispatchers.IO. */
    private suspend fun sha256Hex(file: File): String = withContext(Dispatchers.IO) {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(8192)
            while (true) {
                val read = input.read(buffer)
                if (read == -1) break
                digest.update(buffer, 0, read)
            }
        }
        digest.digest().joinToString("") { "%02x".format(it) }
    }

    /**
     * Startet die Installation der heruntergeladenen APK über den Paket-Installer.
     * Prüft zuerst `canRequestPackageInstalls()`: ohne die Erlaubnis wird der
     * Nutzer zu den Einstellungen der App geschickt (ACTION_MANAGE_UNKNOWN_APP_SOURCES)
     * und die Datei als `pendingInstall` gemerkt – [tryInstallPending] startet die
     * Installation, sobald die Erlaubnis nach Rückkehr in die App vorliegt.
     * Mit Erlaubnis wird die Datei über den FileProvider (content://) mit
     * Leseberechtigung an den Installer übergeben.
     */
    fun install(file: File) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !context.packageManager.canRequestPackageInstalls()
        ) {
            pendingInstall = file
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(intent) }
                .onFailure { e ->
                    Log.e(TAG, "Einstellungs-Screen konnte nicht geöffnet werden", e)
                    _state.value = UiState.Error(
                        "Bitte erlauben Sie in den Android-Einstellungen, dass diese App Pakete installieren darf."
                    )
                }
            return
        }
        launchInstall(file)
    }

    /**
     * Stößt die gemerkte Installation an, sobald die Erlaubnis vorliegt.
     * Wird aus MainActivity.onResume aufgerufen (Rückkehr aus den Einstellungen).
     */
    fun tryInstallPending() {
        val file = pendingInstall ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !context.packageManager.canRequestPackageInstalls()
        ) {
            return // Erlaubnis noch nicht erteilt – beim nächsten onResume erneut prüfen.
        }
        pendingInstall = null
        launchInstall(file)
    }

    /** Baut den ACTION_VIEW-Intent mit FileProvider-Uri und startet die Installation. */
    private fun launchInstall(file: File) {
        try {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Installation konnte nicht gestartet werden", e)
            _state.value = UiState.Error(
                "Installation fehlgeschlagen: ${e.message ?: e.javaClass.simpleName}"
            )
        }
    }
}
