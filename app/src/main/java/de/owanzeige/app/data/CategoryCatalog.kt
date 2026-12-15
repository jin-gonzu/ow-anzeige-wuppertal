package de.owanzeige.app.data

import de.owanzeige.app.data.model.Category
import de.owanzeige.app.data.model.CategoryIcon

/**
 * Der feste Katalog aller Anzeige-Kategorien der Stadt Wuppertal.
 * Das ist eine reine Datenquelle (object = Singleton in Kotlin) –
 * hier gibt es keine Logik, nur die Inhalte der App.
 */
object CategoryCatalog {

    /** Alle Kategorien in der Reihenfolge, in der sie auf dem StartScreen erscheinen. */
    val categories: List<Category> = listOf(
        Category(
            id = "falschparken",
            titel = "Falschparken",
            beschreibung = "z. B. auf Gehweg, Radweg oder in zweiter Reihe",
            icon = CategoryIcon.FALSCHPARKEN,
            // aktuell die einzige fertige Kategorie – alle anderen sind inaktiv
            aktiv = true,
            checklistPunkte = listOf(
                "Kennzeichen des Fahrzeugs notieren",
                "Farbe und Fahrzeugtyp aufschreiben",
                "Genaue Stelle beschreiben (Straße, Hausnummer)",
                "Datum und Uhrzeit notieren",
                "Foto machen, wenn möglich (Kennzeichen erkennbar)",
                "Verkehrsschilder oder Bodenmarkierungen am Ort fotografieren"
            )
        ),
        Category(
            id = "verkehr",
            titel = "Fließender Verkehr / Verkehrsbehinderung",
            beschreibung = "z. B. defekte Ampel, kaputtes Verkehrszeichen",
            icon = CategoryIcon.VERKEHR,
            checklistPunkte = listOf(
                "Genaue Stelle beschreiben (Straße, Kreuzung)",
                "Datum und Uhrzeit notieren",
                "Was genau behindert den Verkehr?",
                "Foto machen, wenn möglich",
                "Sind Personen gefährdet?"
            )
        ),
        Category(
            id = "laerm",
            titel = "Lärm",
            beschreibung = "z. B. laute Musik, Bauarbeiten zur Ruhezeit",
            icon = CategoryIcon.LAERM,
            checklistPunkte = listOf(
                "Art des Lärms beschreiben (Musik, Baustelle, Tier)",
                "Woher kommt der Lärm? (Adresse)",
                "Seit wann und wie lange dauert der Lärm an?",
                "Datum und Uhrzeit notieren",
                "Aufnahme mit Ton, wenn möglich",
                "Weitere Betroffene oder Zeugen notieren (freiwillig)"
            )
        ),
        Category(
            id = "muell",
            titel = "Sperrmüll / Müll",
            beschreibung = "z. B. illegal abgelagerter Sperrmüll im öffentlichen Raum",
            icon = CategoryIcon.MUELL,
            checklistPunkte = listOf(
                "Was wurde abgelagert? (Möbel, Bauschutt, Elektrogeräte)",
                "Menge beschreiben (z. B. ein Sofa, drei Säcke)",
                "Genaue Stelle (Adresse, Hinterhof, Straße)",
                "Datum und Uhrzeit, wann es gesehen wurde",
                "Foto machen, wenn möglich"
            )
        ),
        Category(
            id = "ratten",
            titel = "Ratten",
            beschreibung = "z. B. Ratten auf dem Spielplatz oder an Mülltonnen",
            icon = CategoryIcon.RATTEN,
            checklistPunkte = listOf(
                "Wo wurden die Ratten gesehen? (genaue Stelle)",
                "Wie viele Tiere waren es ungefähr?",
                "Datum und Uhrzeit notieren",
                "Foto machen, wenn möglich",
                "Sind Lebensmittel oder Müll in der Nähe?"
            )
        ),
        Category(
            id = "spielplatz",
            titel = "Spielplatz",
            beschreibung = "z. B. kaputte Geräte, Vandalismus, starke Verschmutzung",
            icon = CategoryIcon.SPIELPLATZ,
            checklistPunkte = listOf(
                "Welcher Spielplatz? (Name oder Adresse)",
                "Was ist kaputt oder verschmutzt?",
                "Besteht Gefahr für Kinder?",
                "Datum und Uhrzeit notieren",
                "Foto machen, wenn möglich"
            )
        ),
        Category(
            id = "tierhaltung",
            titel = "Tierhaltung / Beißvorfälle",
            beschreibung = "z. B. aggressiver Hund, schlecht gehaltene Tiere",
            icon = CategoryIcon.TIERHALTUNG,
            checklistPunkte = listOf(
                "Art des Tieres beschreiben",
                "Wo hält sich das Tier auf? (Adresse)",
                "Was ist genau passiert? (z. B. Biss, aggressives Verhalten)",
                "Datum und Uhrzeit notieren",
                "Foto des Tieres, wenn möglich und sicher",
                "Verletzungen beschreiben, falls vorhanden",
                "Zeugen notieren (freiwillig)"
            )
        ),
        Category(
            id = "nichtraucherschutz",
            titel = "Nichtraucherschutz",
            beschreibung = "z. B. Rauchen in Nichtraucherbereichen",
            icon = CategoryIcon.NICHTRAUCHER,
            checklistPunkte = listOf(
                "Wo wird geraucht? (genaue Adresse, Bereich)",
                "In welchem Raum oder Außenbereich?",
                "Datum und Uhrzeit notieren",
                "Gibt es ein Rauchverbotsschild?",
                "Foto vom fehlenden Schild, wenn möglich"
            )
        ),
        Category(
            id = "jugendschutz",
            titel = "Jugendschutz",
            beschreibung = "z. B. Verkauf von Alkohol oder Tabak an Minderjährige",
            icon = CategoryIcon.JUGENDSCHUTZ,
            checklistPunkte = listOf(
                "Welches Geschäft? (Name und Adresse)",
                "Was wurde verkauft oder angeboten?",
                "Datum und Uhrzeit des Vorfalls",
                "Alter der betroffenen Person ungefähr schätzen",
                "Foto des Ladens oder Produkts, wenn möglich",
                "Zeugen notieren (freiwillig)"
            )
        ),
        Category(
            id = "ladenschluss",
            titel = "Ladenschluss",
            beschreibung = "z. B. ein Geschäft ist länger geöffnet als erlaubt",
            icon = CategoryIcon.LADENSCHLUSS,
            checklistPunkte = listOf(
                "Name und Adresse des Geschäfts",
                "Datum und Uhrzeit, wann es geöffnet war",
                "Wie lange war das Geschäft geöffnet?",
                "Foto vom geöffneten Geschäft, wenn möglich"
            )
        ),
        Category(
            id = "gaststaetten",
            titel = "Gaststätten",
            beschreibung = "z. B. Hygienemängel oder Ruhestörung durch eine Gaststätte",
            icon = CategoryIcon.GASTSTAETTEN,
            checklistPunkte = listOf(
                "Name und Adresse der Gaststätte",
                "Was ist aufgefallen? (Geruch, Lärm, Schmutz)",
                "Datum und Uhrzeit notieren",
                "Fotos machen, wenn möglich",
                "Zeugen notieren (freiwillig)"
            )
        ),
        Category(
            id = "gewerbe",
            titel = "Gewerbe",
            beschreibung = "z. B. fehlende Gewerbeanmeldung oder fehlender Aushang",
            icon = CategoryIcon.GEWERBE,
            checklistPunkte = listOf(
                "Name und Adresse des Betriebs",
                "Welche Tätigkeit wird ausgeübt?",
                "Datum und Uhrzeit notieren",
                "Foto vom Betriebssitz, wenn möglich"
            )
        ),
        Category(
            id = "handwerk",
            titel = "Handwerk",
            beschreibung = "z. B. Arbeiten ohne Anmeldung, mangelhafte Ausführung",
            icon = CategoryIcon.HANDWERK,
            checklistPunkte = listOf(
                "Name und Adresse des Betriebs",
                "Welche Arbeiten wurden ausgeführt?",
                "Wann wurden die Arbeiten beobachtet?",
                "Qualität der Arbeit beschreiben",
                "Foto der Arbeit, wenn möglich",
                "Zeugen notieren (freiwillig)"
            )
        ),
        Category(
            id = "preisauszeichnung",
            titel = "Preisauszeichnung",
            beschreibung = "z. B. fehlende oder falsche Preise an der Ware",
            icon = CategoryIcon.PREISAUSZEICHNUNG,
            checklistPunkte = listOf(
                "Name und Adresse des Geschäfts",
                "Welches Produkt hatte welchen Preis?",
                "Preis an der Ware im Vergleich zum Kassenpreis",
                "Datum und Uhrzeit notieren",
                "Foto vom Preisschild, wenn möglich"
            )
        ),
        Category(
            id = "schwarzarbeit",
            titel = "Schwarzarbeit",
            beschreibung = "z. B. Arbeiten ohne Rechnung und ohne Anmeldung",
            icon = CategoryIcon.SCHWARZARBEIT,
            checklistPunkte = listOf(
                "Wo finden die Arbeiten statt? (Adresse)",
                "Welche Arbeiten werden gemacht?",
                "Wann wurden die Arbeiten beobachtet? (Datum, Uhrzeit)",
                "Wie viele Personen arbeiten dort ungefähr?",
                "Fotos nur machen, wenn es sicher ist",
                "Zeugen notieren (freiwillig)"
            )
        ),
        Category(
            id = "winterdienst",
            titel = "Winterdienst",
            beschreibung = "z. B. Gehweg nicht geräumt oder nicht gestreut",
            icon = CategoryIcon.WINTERDIENST,
            checklistPunkte = listOf(
                "Genaue Stelle (Straße, Hausnummer)",
                "Was ist nicht geräumt oder gestreut?",
                "Datum und Uhrzeit notieren",
                "Foto vom Schnee oder Eis, wenn möglich",
                "Besteht Rutschgefahr für Fußgänger?"
            )
        ),
        Category(
            id = "baum",
            titel = "Gefahrenstelle Baum",
            beschreibung = "z. B. morscher Baum, herabhängende Äste über dem Gehweg",
            icon = CategoryIcon.BAUM,
            checklistPunkte = listOf(
                "Genaue Stelle des Baums (Straße, Hausnummer)",
                "Was ist gefährlich? (Ast, Krone, Wurzeln)",
                "Hängt etwas über Gehweg oder Straße?",
                "Datum und Uhrzeit notieren",
                "Foto vom Baum, wenn möglich"
            )
        ),
        Category(
            id = "sonstiges",
            titel = "Sonstiges",
            beschreibung = "alles, was nicht in die anderen Kategorien passt",
            icon = CategoryIcon.SONSTIGES,
            checklistPunkte = listOf(
                "Genaue Stelle beschreiben",
                "Was ist passiert?",
                "Datum und Uhrzeit notieren",
                "Fotos machen, wenn möglich",
                "Zeugen notieren (freiwillig)"
            )
        )
    )

    private val byIdMap: Map<String, Category> by lazy { categories.associateBy { it.id } }

    /** Sucht eine Kategorie anhand ihrer ID (z. B. aus der Navigation). */
    fun byId(id: String): Category =
        byIdMap[id] ?: categories.first { it.id == id }
}
