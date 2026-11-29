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
}
