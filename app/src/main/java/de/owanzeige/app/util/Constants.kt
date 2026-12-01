package de.owanzeige.app.util

/**
 * Zentrale Konstanten der App – URLs und ähnliches an einer Stelle,
 * damit sie nicht im Code verstreut sind.
 */
object Constants {

    /**
     * Direkter Einstieg in das Online-Formular „Ordnungswidrigkeiten-Anzeige“
     * (das ist die URL hinter dem Button auf der Dienstleistungsseite 3232).
     * Leitet serverseitig auf das eigentliche Formular weiter und startet dabei
     * eine neue Formular-Sitzung.
     *
     * WICHTIG: Die weitergeleitete End-Adresse (formulare.wuppertal.de/metaform/...)
     * enthält eine Sitzungs-ID und darf NICHT fest in der App hinterlegt werden –
     * genau deshalb warnt die Stadt vor Bookmarks auf Formular-Links.
     * Diese egov-ws-Einstiegs-URL ist dagegen der stabile, session-unabhängige Startpunkt.
     */
    const val PORTAL_URL =
        "https://serviceportal.wuppertal.de/home/-/egov-ws/fs/3232/3271"

    /**
     * Info-/Dienstleistungsseite der Online-Anzeige im Serviceportal
     * (Menschen-lesbare Beschreibung mit dem Button zum Formular).
     * Gut als Fallback, falls der Direkteinstieg nicht klappt.
     */
    const val PORTAL_INFO_URL =
        "https://serviceportal.wuppertal.de/suche/-/vr-bis-detail/dienstleistung/3232/show"

    /**
     * GitHub-Repository, über das die signierten Release-APKs verteilt werden
     * (Sideload, kein Play Store). Updates funktionieren nur zwischen APKs
     * mit derselben Signatur – deshalb hängen alle Releases am CI-Keystore.
     */
    const val GITHUB_REPO = "jin-gonzu/ow-anzeige-wuppertal"

    /**
     * Statische Download-URL des neuesten Releases. "latest/download" löst
     * GitHub serverseitig auf den zuletzt angelegten Release auf.
     *
     * WICHTIG: Bewusst KEIN api.github.com-Aufruf – so gibt es kein
     * Rate-Limit; die Datei liegt als Release-Asset öffentlich vor.
     * version.json wird vom Release-Workflow erzeugt und enthält
     * tag, versionName, versionCode, sha256 und den APK-Dateinamen.
     */
    const val VERSION_JSON_URL =
        "https://github.com/$GITHUB_REPO/releases/latest/download/version.json"

    /**
     * Basis-URL für den APK-Download aus dem neuesten Release
     * (Dateiname kommt aus version.json, Feld "apk").
     */
    const val APK_DOWNLOAD_BASE_URL =
        "https://github.com/$GITHUB_REPO/releases/latest/download"

    /** Baut die Download-URL für eine konkrete APK-Datei aus dem neuesten Release. */
    fun apkDownloadUrl(apkName: String): String = "$APK_DOWNLOAD_BASE_URL/$apkName"
}
