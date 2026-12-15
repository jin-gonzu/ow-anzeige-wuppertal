package de.owanzeige.app.util

/**
 * Ergebnis der Foto-Auswertung (alle Felder best-effort erkannt, der Nutzer
 * kann afterwards alles in den Textfeldern korrigieren).
 */
data class ParsedTatData(
    val adresse: String = "",
    val tatzeit: String = "",   // Tatzeit (Feststellung)
    val fahrzeugArt: String = "",
    val hersteller: String = "",
    val farbe: String = "",
    val kennzeichen: String = "",
    val tatbestand: String = ""
)

/**
 * Heuristische Auswertung des per OCR erkannten Textes eines Tat-Fotos.
 *
 * WICHTIG: Das ist eine Best-effort-Erkennung – sie kann danebenliegen.
 * Deshalb werden die Ergebnisse NICHT direkt ins Formular übernommen, sondern
 * dem Nutzer als editierbare Felder zur Prüfung angezeigt.
 */
object OcrParser {

    // Deutsches Kennzeichen: z. B. "W-AB 1234", "B-MW 42 E" (E = E-Kennzeichen).
    private val plateRegex =
        Regex("""\b[A-ZÄÖÜ]{1,3}[ -]?[A-ZÄÖÜ]{1,2}[ -]?\d{1,4}[A-Z]?\b""")

    private val dateRegex = Regex("""\b\d{1,2}\.\d{1,2}\.\d{2,4}\b""")
    private val timeRegex = Regex("""\b\d{1,2}:\d{2}\b""")

    // Straße + Hausnummer: "Musterstraße 12", "Hauptstr. 3a", "Am Weg 7".
    private val streetRegex =
        Regex("""\b\S+(?:straße|str\.|weg|allee|platz|gasse|ring|damm|ufer)\s+\d+\w*\b""", RegexOption.IGNORE_CASE)

    private val brands = listOf(
        "Volkswagen", "VW", "BMW", "Mercedes-Benz", "Mercedes", "Audi", "Opel", "Ford",
        "Toyota", "Hyundai", "Kia", "Nissan", "Mazda", "Skoda", "Seat", "Peugeot", "Renault",
        "Citroen", "Fiat", "Honda", "Volvo", "Tesla", "Mini", "Porsche", "Smart", "Dacia",
        "Jeep", "Suzuki", "Mitsubishi", "Subaru", "Lexus", "Alfa Romeo"
    )

    private val colors = listOf(
        "schwarz", "weiß", "weiss", "grau", "silber", "rot", "blau", "grün", "gelb",
        "braun", "beige", "orange", "violett", "lila", "rosa", "gold", "bordeaux"
    )

    private val vehicleTypes = listOf(
        "PKW", "LKW", "Motorrad", "Motorroller", "Roller", "Fahrrad", "E-Scooter", "Bus", "Anhänger"
    )

    private val brandRegexes = brands.associateWith { Regex("\\b$it\\b", RegexOption.IGNORE_CASE) }
    private val colorRegexes = colors.associateWith { Regex("\\b$it\\b", RegexOption.IGNORE_CASE) }
    private val vehicleTypeRegexes = vehicleTypes.associateWith { Regex("\\b$it\\b", RegexOption.IGNORE_CASE) }

    /** Zerlegt den OCR-Text in Zeilen und wertet jede Heuristik aus. */
    fun parse(rawText: String): ParsedTatData {
        val lines = rawText.lines().map { it.trim() }.filter { it.isNotBlank() }
        val upper = rawText.uppercase()

        // Kennzeichen: erstes vollständiges Kennzeichen-Muster im Text.
        val kennzeichen = plateRegex.find(upper)?.value?.replace(" ", "")?.replace("-", "-") ?: ""

        // Adresse der Tat: erste Zeile mit Straße + Hausnummer.
        val adresse = lines.firstOrNull { streetRegex.containsMatchIn(it) }
            ?.let { streetRegex.find(it)?.value } ?: ""

        // Datum/Uhrzeit: erster Treffer = Tatzeit (Feststellung). Wird mit der
        // Foto-Aufnahmezeit (EXIF) vorbefüllt.
        val dates = dateRegex.findAll(rawText).map { it.value }.toList()
        val times = timeRegex.findAll(rawText).map { it.value }.toList()
        val tatzeit = if (dates.isNotEmpty()) {
            val t = times.firstOrNull() ?: ""
            if (t.isNotBlank()) "${dates[0]} $t" else dates[0]
        } else {
            ""
        }

        // Fahrzeugart, Hersteller, Farbe: erstes passendes Wort.
        val fahrzeugArt = vehicleTypes.firstOrNull { vehicleTypeRegexes[it]?.containsMatchIn(rawText) == true } ?: ""
        val hersteller = brands.firstOrNull { brandRegexes[it]?.containsMatchIn(rawText) == true } ?: ""
        val farbe = colors.firstOrNull { colorRegexes[it]?.containsMatchIn(rawText) == true } ?: ""

        // Tatbestand: Zeile mit „Tatbestand“, sonst die längste Textzeile als Schätzung.
        val tatbestand = lines.firstOrNull { it.contains("tatbestand", ignoreCase = true) }
            ?.substringAfterLast(':')?.trim()?.takeIf { it.isNotBlank() }
            ?: lines.maxByOrNull { it.length }?.take(200) ?: ""

        return ParsedTatData(
            adresse = adresse,
            tatzeit = tatzeit,
            fahrzeugArt = fahrzeugArt,
            hersteller = hersteller,
            farbe = farbe,
            kennzeichen = kennzeichen,
            tatbestand = tatbestand
        )
    }
}
