package de.owanzeige.app.ui.screens

import android.content.Intent
import androidx.core.net.toUri
import android.widget.Toast
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.webkit.WebView as AndroidWebView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import de.owanzeige.app.data.local.hasAnyData
import de.owanzeige.app.ui.components.CardPager
import de.owanzeige.app.ui.components.DisclaimerCard
import de.owanzeige.app.ui.components.NotesCard
import de.owanzeige.app.ui.components.TatDataCard
import de.owanzeige.app.ui.components.WitnessCard
import de.owanzeige.app.util.Constants
import de.owanzeige.app.util.FormFillHelper
import de.owanzeige.app.viewmodel.PortalViewModel

/**
 * Screen mit der eingebetteten WebView zum offiziellen Online-Portal der Stadt
 * Wuppertal. Die Seite wird IN der App geladen (kein externer Browser).
 *
 * Wichtig: Die App übermittelt KEINE Daten automatisch. Der Nutzer füllt das
 * Formular selbst im Portal aus und schickt es selbst ab.
 *
 * Damit die vorbereiteten Angaben im Formular verfügbar sind, zeigt dieser
 * Screen oberhalb der WebView einen Karten-Pager (CardPager) mit „Zurück“/„Weiter“:
 * 1. Seite Disclaimer/Datenschutz, 2. Seite Zeugendaten (feldweise kopierbar),
 * 3. Seite Notizen (NotesCard) mit Kopier- und Teilen-Funktion – der Nutzer kopiert
 * die Angaben und fügt sie selbst ein.
 *
 * HINWEIS: Das Formular wird NIEMALS automatisch befüllt oder abgeschickt. Beim Laden
 * einer Seite mit „Zeugendaten“-Kasten (onPageFinished) wird per JavaScript nur ein
 * Button „Automatisch Füllen“ injiziert (siehe FormFillHelper); erst der Klick des
 * Nutzers darauf befüllt die Felder best-effort über Feld-Heuristiken – nie über feste
 * sitzungsabhängige Feldnamen (die können sich jederzeit ändern; die Stadt warnt
 * ausdrücklich vor automatisierten Zugriffen bzw. Bookmarks auf Formular-Links).
 * Der Nutzer prüft und sendet manuell ab.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PortalScreen(
    onBack: () -> Unit,
    onEditWitness: () -> Unit = {},   // öffnet den Zeugendaten-Screen
    viewModel: PortalViewModel = viewModel()
) {
    val context = LocalContext.current

    // Referenz auf die WebView, damit wir sie beim Verlassen des Screens aufräumen.
    var webView by remember { mutableStateOf<AndroidWebView?>(null) }

    // Kategorie + gespeicherter Entwurf (Notizen) + Zeugendaten + Tatdaten für die Karten.
    val category = viewModel.category
    val draft by viewModel.draft.collectAsStateWithLifecycle()
    val witness by viewModel.witness.collectAsStateWithLifecycle()
    val tatData by viewModel.tatData.collectAsStateWithLifecycle()
    var notesExpanded by remember { mutableStateOf(true) }
    var witnessExpanded by remember { mutableStateOf(true) }
    var tatExpanded by remember { mutableStateOf(true) }

    /**
     * Halbautomatisches Befüllen der Zeugendaten-Felder im aktuell geladenen
     * Formular der Stadt (best effort über Feld-Heuristiken, siehe FormFillHelper).
     * Es wird NIEMALS automatisch abgeschickt – der Nutzer prüft und sendet selbst.
     */
    fun fillWitnessIntoForm() {
        val w = witness ?: return
        if (!w.hasAnyData() && tatData?.hasAnyData() != true) return
        // Kategorie-Titel (z. B. "Falschparken") wird mitgegeben: Tatdaten duerfen nur
        // auf die Formularseite mit diesem Titel (und dort nicht im Zeugen-Kasten).
        val script = FormFillHelper.buildFillScript(w, tatData, category?.titel)
        webView?.evaluateJavascript(script) { result ->
            // Rückgabe des Skripts: "<Anzahl>|<keys>" (als JSON-String verpackt).
            val cleaned = result?.trim()?.trim('"') ?: ""
            val count = cleaned.substringBefore('|').toIntOrNull() ?: 0
            val msg = if (count > 0) {
                "Halbautomatisch $count Feld(er) übernommen – bitte im Formular prüfen!"
            } else {
                "Keine passenden Felder gefunden – bitte über die Kopier-Buttons manuell eintragen."
            }
            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
        }
    }

    // Merkt sich die zuletzt injizierte URL (nicht jede Seite doppelt).
    var lastInjectedUrl by remember { mutableStateOf<String?>(null) }

    /**
     * Injiziert auf einer Seite mit „Zeugendaten“-Kasten einen Button
     * „Automatisch Füllen“ in den Kasten (best-effort, siehe FormFillHelper).
     * Erst wenn der Nutzer diesen Button IM FORMULAR klickt, werden die Daten
     * eingefügt – niemals automatisches Befüllen oder Absenden!
     * Das metaform rendert dynamisch – deshalb kurz verzögert ausführen.
     */
    fun injectAutoFillButton(view: WebView?, url: String?) {
        val w = witness ?: return
        if (!w.hasAnyData() && tatData?.hasAnyData() != true) return
        if (url != null && url == lastInjectedUrl) return
        lastInjectedUrl = url
        view?.postDelayed({
            view.evaluateJavascript(FormFillHelper.buildInjectButtonScript(w, tatData, category?.titel)) { result ->
                val cleaned = result?.trim()?.trim('"') ?: ""
                if (cleaned.startsWith("ok")) {
                    Toast.makeText(
                        context,
                        "Button „Automatisch Füllen“ wurde ins Formular eingefügt.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }, 1500)
    }

    // Seiten des Karten-Pagers über der WebView (per „Zurück“/„Weiter“ blätterbar).
    // Weitere Karten einfach als weitere Seite in diese Liste ergänzen:
    // 1. Disclaimer/Datenschutz, 2. Zeugendaten, 3. Tat-/Fahrzeugdaten, 4. Notizen.
    val cardPages: List<@Composable () -> Unit> = buildList {
        add { DisclaimerCard() }
        add {
            WitnessCard(
                witness = witness,
                expanded = witnessExpanded,
                onToggle = { witnessExpanded = !witnessExpanded },
                onAutoFill = { fillWitnessIntoForm() }
            )
        }
        add {
            TatDataCard(
                tatData = tatData,
                expanded = tatExpanded,
                onToggle = { tatExpanded = !tatExpanded },
                onAutoFill = { fillWitnessIntoForm() }
            )
        }
        category?.let { cat ->
            add {
                NotesCard(
                    category = cat,
                    draft = draft,
                    expanded = notesExpanded,
                    onToggle = { notesExpanded = !notesExpanded }
                )
            }
        }
    }

    // Wenn der Nutzer im Portal zurück-navigieren möchte: erst WebView-Verlauf,
    // dann App-Screen verlassen.
    BackHandler(enabled = webView?.canGoBack() == true) {
        webView?.goBack()
    }

    // WebView sauber zerstören, sobald der Screen nicht mehr angezeigt wird.
    DisposableEffect(Unit) {
        onDispose { webView?.destroy() }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Online-Anzeige (Stadt Wuppertal)") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Zurück"
                        )
                    }
                },
                actions = {
                    // Zeugendaten bearbeiten (Seite „Zeugendaten“ im Formular vorbereiten).
                    IconButton(onClick = onEditWitness) {
                        Icon(Icons.Filled.Person, contentDescription = "Zeugendaten bearbeiten")
                    }
                    // Info-Seite der Dienstleistung laden (dort führt der offizielle
                    // Button zum Formular) – Fallback, falls der Direkteinstieg nicht klappt.
                    IconButton(onClick = { webView?.loadUrl(Constants.PORTAL_INFO_URL) }) {
                        Icon(Icons.Filled.Info, contentDescription = "Info-Seite der Dienstleistung laden")
                    }
                    IconButton(onClick = { webView?.reload() }) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Seite neu laden")
                    }
                    IconButton(onClick = {
                        // Fallback: Portal im externen Browser öffnen,
                        // falls es in der WebView nicht funktioniert.
                        val intent = Intent(Intent.ACTION_VIEW, Constants.PORTAL_URL.toUri())
                        context.startActivity(intent)
                    }) {
                        Icon(Icons.Filled.OpenInBrowser, contentDescription = "Im Browser öffnen")
                    }
                }
            )
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Maximale Höhe des oberen Karten-Bereichs: die Hälfte des Screens.
            val cardsMaxHeight = maxHeight * 0.5f
            Column(modifier = Modifier.fillMaxSize()) {
                // Oben die Karten (CardPager) – auf max. die Hälfte der Höhe begrenzt
                // und intern scrollbar. Durch den Pager wird immer nur eine Karte
                // angezeigt, der Bereich bleibt also kompakt und die Karte ist immer
                // sichtbar, ohne dass die WebView verdrängt wird.
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = cardsMaxHeight)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Karten-Pager mit „Zurück“/„Weiter“: 1. Seite Disclaimer/Datenschutz,
                    // 2. Seite Zeugendaten (feldweise kopierbar für die Seite „Zeugendaten“
                    // im Formular), 3. Seite Notizen.
                    CardPager(
                        pageCount = cardPages.size,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    ) { page ->
                        cardPages[page]()
                    }
                }

                // Unten die WebView mit dem Formular: bekommt den restlichen Platz und
                // scrollt SELBST (sie darf nicht in eine scrollbare Compose-Spalte,
                // sonst würde diese die Scroll-Gesten übernehmen und das Formular
                // ließe sich nicht mehr scrollen).
                AndroidView(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                factory = { ctx ->
                    AndroidWebView(ctx).apply {
                        webView = this
                        webViewClient = object : WebViewClient() {
                            // Sobald eine Seite fertig geladen ist: auf einer
                            // „Zeugendaten“-Seite den Button „Automatisch Füllen"
                            // injizieren. Erst der Klick darauf befüllt die Felder!
                            override fun onPageFinished(view: WebView?, url: String?) {
                                super.onPageFinished(view, url)
                                injectAutoFillButton(view, url)
                            }

                            // Nur http/https bleibt in der WebView; externe Schemata
                            // (z. B. tel:, mailto:) öffnen wir über einen Intent.
                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                request: WebResourceRequest?
                            ): Boolean {
                                val url = request?.url ?: return false
                                return if (url.scheme == "http" || url.scheme == "https") {
                                    false // im WebView laden
                                } else {
                                    ctx.startActivity(Intent(Intent.ACTION_VIEW, url))
                                    true
                                }
                            }
                        }
                        settings.apply {
                            // JavaScript aktivieren (das Portal braucht es für das Formular).
                            javaScriptEnabled = true
                            domStorageEnabled = true
                            // Safe Browsing schützt vor gefährlichen Seiten.
                            safeBrowsingEnabled = true
                            // Zoom erlauben, damit das Formular auf kleinen Screens bedienbar ist.
                            setSupportZoom(true)
                            builtInZoomControls = true
                            displayZoomControls = false
                            loadWithOverviewMode = true
                            useWideViewPort = true
                        }
                        loadUrl(Constants.PORTAL_URL)
                    }
                }
                )
            }
        }
    }
}
