package de.owanzeige.app.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Kleine Hilfsklasse, um Zeitstempel menschenlesbar anzuzeigen
 * (z. B. in der Verlaufsansicht der Entwürfe).
 */
object DateFormatter {

    /** Format: "28.11.2026, 14:52" (deutsches Datumsformat). */
    fun format(millis: Long): String =
        SimpleDateFormat("dd.MM.yyyy, HH:mm", Locale.GERMANY).format(Date(millis))
}
