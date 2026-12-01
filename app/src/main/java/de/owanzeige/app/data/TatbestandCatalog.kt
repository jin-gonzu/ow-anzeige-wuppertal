package de.owanzeige.app.data

/**
 * Ein Tatbestand aus dem Katalog – als Formulierungs-Vorschlag für das
 * Tatbestand-Feld im Formular der Stadt.
 *
 * @param tbNr           Tatbestandsnummer (BKat)
 * @param titel          exakter Verstoß-Text aus dem Bußgeldkatalog
 * @param beschreibung   exakter Verstoß-Text aus dem Bußgeldkatalog
 * @param sanktion       Sanktion laut Katalog (z. B. "10 €"), "" wenn unbekannt
 * @param vorschlagsText fertiger Formulierungsvorschlag (exakter Text + TBNR)
 * @param keywords       Stichworte für das Filter-/Matching im Dropdown
 * @param erklaerung       alltagssprachliche Erklärung, was der Verstoß bedeutet
 */
data class Tatbestand(
    val tbNr: String,
    val titel: String,
    val beschreibung: String,
    val sanktion: String = "",
    val vorschlagsText: String,
    val keywords: List<String> = emptyList(),
    val erklaerung: String = "",
)

/**
 * Katalog der Tatbestände zum Parken.
 *
 * Quelle: Tatbestandskatalog zum Parken, bussgeldkatalog.org/tatbestandskatalog-parken/
 * (abgerufen beim Anlegen). Alle Texte sind 1:1 aus dem Katalog übernommen;
 * nur Verschärfungen (Behinderung/„und Andere behindert“, Gefährdung/„B-Verstoß“,
 * Rettungsfahrzeuge nicht mehr gewährleistet) wurden weggelassen.
 *
 * Reine Datenquelle wie [CategoryCatalog] – hier gibt es keine Logik.
 */
object TatbestandCatalog {

    /** Tatbestände für die Kategorie „Falschparken“ (exakte Texte aus dem Bußgeldkatalog). */
    val falschparken: List<Tatbestand> = listOf(
        Tatbestand(
            tbNr = "112102",
            titel = "Parken an einer engen/unübersichtlichen Straßenstelle",
            beschreibung = "Parken an einer engen/unübersichtlichen Straßenstelle",
            sanktion = "35 €",
            vorschlagsText = "TBNR 112102: Parken an einer engen/unübersichtlichen Straßenstelle",
            keywords = listOf("parken", "engen", "unübersichtlichen", "straßenstelle"),
            erklaerung = "An einer engen oder schlecht einsehbaren Stelle geparkt."
        ),
        Tatbestand(
            tbNr = "112104",
            titel = "Parken länger als 1 Stunde an einer engen/unübersichtlichen Straßenstelle",
            beschreibung = "Parken länger als 1 Stunde an einer engen/unübersichtlichen Straßenstelle",
            sanktion = "55 €",
            vorschlagsText = "TBNR 112104: Parken länger als 1 Stunde an einer engen/unübersichtlichen Straßenstelle",
            keywords = listOf("parken", "länger", "stunde", "engen", "unübersichtlichen", "straßenstelle"),
            erklaerung = "Wie der Grundtatbestand, aber länger geparkt (daher höheres Bußgeld)."
        ),
        Tatbestand(
            tbNr = "112112",
            titel = "Parken im Bereich einer scharfen Kurve",
            beschreibung = "Parken im Bereich einer scharfen Kurve",
            sanktion = "35 €",
            vorschlagsText = "TBNR 112112: Parken im Bereich einer scharfen Kurve",
            keywords = listOf("parken", "bereich", "scharfen", "kurve"),
            erklaerung = "An einer engen Kurve geparkt – der Gegenverkehr ist nicht mehr rechtzeitig zu sehen."
        ),
        Tatbestand(
            tbNr = "112114",
            titel = "Parken länger als 1 Stunde im Bereich einer scharfen Kurve",
            beschreibung = "Parken länger als 1 Stunde im Bereich einer scharfen Kurve",
            sanktion = "55 €",
            vorschlagsText = "TBNR 112114: Parken länger als 1 Stunde im Bereich einer scharfen Kurve",
            keywords = listOf("parken", "länger", "stunde", "bereich", "scharfen", "kurve"),
            erklaerung = "Wie der Grundtatbestand, aber länger geparkt (daher höheres Bußgeld)."
        ),
        Tatbestand(
            tbNr = "112216",
            titel = "Parken vor oder in einer amtlich gekennzeichneten Feuerwehrzufahrt",
            beschreibung = "Parken vor oder in einer amtlich gekennzeichneten Feuerwehrzufahrt",
            sanktion = "55 €",
            vorschlagsText = "TBNR 112216: Parken vor oder in einer amtlich gekennzeichneten Feuerwehrzufahrt",
            keywords = listOf("parken", "amtlich", "gekennzeichneten", "feuerwehrzufahrt"),
            erklaerung = "Zufahrt für Feuerwehr und Rettung blockiert – im Einsatz kann das lebensgefährlich sein."
        ),
        Tatbestand(
            tbNr = "112262",
            titel = "Parken weniger als 5 Meter vor der Kreuzung/Einmündung",
            beschreibung = "Parken weniger als 5 Meter vor der Kreuzung/Einmündung",
            sanktion = "10 €",
            vorschlagsText = "TBNR 112262: Parken weniger als 5 Meter vor der Kreuzung/Einmündung",
            keywords = listOf("parken", "meter", "kreuzung", "einmündung"),
            erklaerung = "Weniger als 5 m vor einer Kreuzung geparkt – abbiegende Fahrzeuge sehen einander schlecht."
        ),
        Tatbestand(
            tbNr = "112264",
            titel = "Parken länger als 3 Stunden weniger als 5 Meter vor der Kreuzung/Einmündung",
            beschreibung = "Parken länger als 3 Stunden weniger als 5 Meter vor der Kreuzung/Einmündung",
            sanktion = "20 €",
            vorschlagsText = "TBNR 112264: Parken länger als 3 Stunden weniger als 5 Meter vor der Kreuzung/Einmündung",
            keywords = listOf("parken", "länger", "stunden", "meter", "kreuzung", "einmündung"),
            erklaerung = "Wie der Grundtatbestand, aber länger geparkt (daher höheres Bußgeld)."
        ),
        Tatbestand(
            tbNr = "112266",
            titel = "Parken weniger als 8 Meter vor der Kreuzung/Einmündung trotz vorhandenem Radweg rechts neben der Fahrbahn",
            beschreibung = "Parken weniger als 8 Meter vor der Kreuzung/Einmündung trotz vorhandenem Radweg rechts neben der Fahrbahn",
            sanktion = "10 €",
            vorschlagsText = "TBNR 112266: Parken weniger als 8 Meter vor der Kreuzung/Einmündung trotz vorhandenem Radweg rechts neben der Fahrbahn",
            keywords = listOf("parken", "meter", "kreuzung", "einmündung", "radweg", "fahrbahn"),
            erklaerung = "Vor einer Kreuzung mit Radweg zu nah geparkt – Radfahrer werden leicht übersehen."
        ),
        Tatbestand(
            tbNr = "112268",
            titel = "Parken länger als 3 Stunden weniger als 8 Meter vor der Kreuzung/Einmündung trotz vorhandenem Radweg rechts neben der Fahrbahn",
            beschreibung = "Parken länger als 3 Stunden weniger als 8 Meter vor der Kreuzung/Einmündung trotz vorhandenem Radweg rechts neben der Fahrbahn",
            sanktion = "20 €",
            vorschlagsText = "TBNR 112268: Parken länger als 3 Stunden weniger als 8 Meter vor der Kreuzung/Einmündung trotz vorhandenem Radweg rechts neben der Fahrbahn",
            keywords = listOf("parken", "länger", "stunden", "meter", "kreuzung", "einmündung"),
            erklaerung = "Wie der Grundtatbestand, aber länger geparkt (daher höheres Bußgeld)."
        ),
        Tatbestand(
            tbNr = "112272",
            titel = "Parken weniger als 5 Meter hinter der Kreuzung/Einmündung",
            beschreibung = "Parken weniger als 5 Meter hinter der Kreuzung/Einmündung",
            sanktion = "10 €",
            vorschlagsText = "TBNR 112272: Parken weniger als 5 Meter hinter der Kreuzung/Einmündung",
            keywords = listOf("parken", "meter", "kreuzung", "einmündung"),
            erklaerung = "Weniger als 5 m hinter einer Kreuzung geparkt – ebenfalls unübersichtlich."
        ),
        Tatbestand(
            tbNr = "112274",
            titel = "Parken länger als 3 Stunden weniger als 5 Meter hinter der Kreuzung/Einmündung",
            beschreibung = "Parken länger als 3 Stunden weniger als 5 Meter hinter der Kreuzung/Einmündung",
            sanktion = "20 €",
            vorschlagsText = "TBNR 112274: Parken länger als 3 Stunden weniger als 5 Meter hinter der Kreuzung/Einmündung",
            keywords = listOf("parken", "länger", "stunden", "meter", "kreuzung", "einmündung"),
            erklaerung = "Wie der Grundtatbestand, aber länger geparkt (daher höheres Bußgeld)."
        ),
        Tatbestand(
            tbNr = "112282",
            titel = "Verbotswidrig parken und Benutzung gekennzeichneter Parkflächen verhindert",
            beschreibung = "Verbotswidrig parken und Benutzung gekennzeichneter Parkflächen verhindert",
            sanktion = "10 €",
            vorschlagsText = "TBNR 112282: Verbotswidrig parken und Benutzung gekennzeichneter Parkflächen verhindert",
            keywords = listOf("verbotswidrig", "parken", "benutzung", "gekennzeichneter", "parkflächen", "verhindert"),
            erklaerung = "Kennzeichnete Parkfläche blockiert (z. B. Behinderten-/Bewohnerparkplatz), sodass sie nicht nutzbar ist."
        ),
        Tatbestand(
            tbNr = "112284",
            titel = "Parken länger als 3 Stunden verbotswidrig und Benutzung gekennzeichneter Parkflächen verhindert",
            beschreibung = "Parken länger als 3 Stunden verbotswidrig und Benutzung gekennzeichneter Parkflächen verhindert",
            sanktion = "20 €",
            vorschlagsText = "TBNR 112284: Parken länger als 3 Stunden verbotswidrig und Benutzung gekennzeichneter Parkflächen verhindert",
            keywords = listOf("parken", "länger", "stunden", "verbotswidrig", "benutzung", "gekennzeichneter"),
            erklaerung = "Wie der Grundtatbestand, aber länger geparkt (daher höheres Bußgeld)."
        ),
        Tatbestand(
            tbNr = "112292",
            titel = "Parken im Bereich einer Grundstücksein- bzw. -ausfahrt",
            beschreibung = "Parken im Bereich einer Grundstücksein- bzw. -ausfahrt",
            sanktion = "10 €",
            vorschlagsText = "TBNR 112292: Parken im Bereich einer Grundstücksein- bzw. -ausfahrt",
            keywords = listOf("parken", "bereich", "grundstücksein", "ausfahrt"),
            erklaerung = "Einfahrt zu einem Grundstück blockiert – Bewohner können nicht mehr rein oder raus."
        ),
        Tatbestand(
            tbNr = "112294",
            titel = "Parken länger als 3 Stunden im Bereich einer Grundstücksein- bzw. -ausfahrt",
            beschreibung = "Parken länger als 3 Stunden im Bereich einer Grundstücksein- bzw. -ausfahrt",
            sanktion = "20 €",
            vorschlagsText = "TBNR 112294: Parken länger als 3 Stunden im Bereich einer Grundstücksein- bzw. -ausfahrt",
            keywords = listOf("parken", "länger", "stunden", "bereich", "grundstücksein", "ausfahrt"),
            erklaerung = "Wie der Grundtatbestand, aber länger geparkt (daher höheres Bußgeld)."
        ),
        Tatbestand(
            tbNr = "112302",
            titel = "Parken auf einer schmalen Fahrbahn gegenüber einer Grundstücksein- bzw. -ausfahrt",
            beschreibung = "Parken auf einer schmalen Fahrbahn gegenüber einer Grundstücksein- bzw. -ausfahrt",
            sanktion = "10 €",
            vorschlagsText = "TBNR 112302: Parken auf einer schmalen Fahrbahn gegenüber einer Grundstücksein- bzw. -ausfahrt",
            keywords = listOf("parken", "schmalen", "fahrbahn", "gegenüber", "grundstücksein", "ausfahrt"),
            erklaerung = "Gegenüber einer Grundstückseinfahrt auf schmaler Fahrbahn geparkt – die Einfahrt ist nicht nutzbar."
        ),
        Tatbestand(
            tbNr = "112304",
            titel = "Parken länger als 3 Stunden auf einer schmalen Fahrbahn gegenüber einer Grundstücksein- bzw. -ausfahrt",
            beschreibung = "Parken länger als 3 Stunden auf einer schmalen Fahrbahn gegenüber einer Grundstücksein- bzw. -ausfahrt",
            sanktion = "20 €",
            vorschlagsText = "TBNR 112304: Parken länger als 3 Stunden auf einer schmalen Fahrbahn gegenüber einer Grundstücksein- bzw. -ausfahrt",
            keywords = listOf("parken", "länger", "stunden", "schmalen", "fahrbahn", "gegenüber"),
            erklaerung = "Wie der Grundtatbestand, aber länger geparkt (daher höheres Bußgeld)."
        ),
        Tatbestand(
            tbNr = "112322",
            titel = "Parken auf einem Gehweg über einem Schachtdeckel oder sonstigen Verschluss",
            beschreibung = "Parken auf einem Gehweg über einem Schachtdeckel oder sonstigen Verschluss",
            sanktion = "10 €",
            vorschlagsText = "TBNR 112322: Parken auf einem Gehweg über einem Schachtdeckel oder sonstigen Verschluss",
            keywords = listOf("parken", "gehweg", "schachtdeckel", "sonstigen", "verschluss"),
            erklaerung = "Gehweg über einem Kanaldeckel/Schacht blockiert – der muss für Wartungsarbeiten frei bleiben."
        ),
        Tatbestand(
            tbNr = "112324",
            titel = "Parken auf einem Gehweg länger als 3 Stunden über einem Schachtdeckel oder sonstigen Verschluss",
            beschreibung = "Parken auf einem Gehweg länger als 3 Stunden über einem Schachtdeckel oder sonstigen Verschluss",
            sanktion = "20 €",
            vorschlagsText = "TBNR 112324: Parken auf einem Gehweg länger als 3 Stunden über einem Schachtdeckel oder sonstigen Verschluss",
            keywords = listOf("parken", "gehweg", "länger", "stunden", "schachtdeckel", "sonstigen"),
            erklaerung = "Wie der Grundtatbestand, aber länger geparkt (daher höheres Bußgeld)."
        ),
        Tatbestand(
            tbNr = "112372",
            titel = "Parken vor einer Bordsteinabsenkung",
            beschreibung = "Parken vor einer Bordsteinabsenkung",
            sanktion = "10 €",
            vorschlagsText = "TBNR 112372: Parken vor einer Bordsteinabsenkung",
            keywords = listOf("parken", "bordsteinabsenkung"),
            erklaerung = "Bordsteinabsenkungen sind z. B. für Rollstühle und Kinderwagen – dort darf nicht geparkt werden."
        ),
        Tatbestand(
            tbNr = "112374",
            titel = "Parken länger als 3 Stunden vor einer Bordsteinabsenkung",
            beschreibung = "Parken länger als 3 Stunden vor einer Bordsteinabsenkung",
            sanktion = "20 €",
            vorschlagsText = "TBNR 112374: Parken länger als 3 Stunden vor einer Bordsteinabsenkung",
            keywords = listOf("parken", "länger", "stunden", "bordsteinabsenkung"),
            erklaerung = "Wie der Grundtatbestand, aber länger geparkt (daher höheres Bußgeld)."
        ),
        Tatbestand(
            tbNr = "112396",
            titel = "Kraftfahrzeug parken mit einer zulässigen Gesamtmasse von mehr als 7,5 t in einem verbotenen Gebiet",
            beschreibung = "Kraftfahrzeug parken mit einer zulässigen Gesamtmasse von mehr als 7,5 t in einem verbotenen Gebiet",
            sanktion = "30 €",
            vorschlagsText = "TBNR 112396: Kraftfahrzeug parken mit einer zulässigen Gesamtmasse von mehr als 7,5 t in einem verbotenen Gebiet",
            keywords = listOf("kraftfahrzeug", "parken", "zulässigen", "gesamtmasse", "verbotenen", "gebiet"),
            erklaerung = "Lkw über 7,5 t in einem Gebiet geparkt, in dem das verboten ist."
        ),
        Tatbestand(
            tbNr = "112397",
            titel = "Kraftfahrzeuganhänger parken mit einer zulässigen Gesamtmasse von mehr als 2 t in einem verbotenen Gebiet",
            beschreibung = "Kraftfahrzeuganhänger parken mit einer zulässigen Gesamtmasse von mehr als 2 t in einem verbotenen Gebiet",
            sanktion = "30 €",
            vorschlagsText = "TBNR 112397: Kraftfahrzeuganhänger parken mit einer zulässigen Gesamtmasse von mehr als 2 t in einem verbotenen Gebiet",
            keywords = listOf("kraftfahrzeuganhänger", "parken", "zulässigen", "gesamtmasse", "verbotenen", "gebiet"),
            erklaerung = "Anhänger über 2 t in einem Gebiet geparkt, in dem das verboten ist."
        ),
        Tatbestand(
            tbNr = "112398",
            titel = "Kraftfahrzeuganhänger parken ohne Zugfahrzeug länger als zwei Wochen",
            beschreibung = "Kraftfahrzeuganhänger parken ohne Zugfahrzeug länger als zwei Wochen",
            sanktion = "20 €",
            vorschlagsText = "TBNR 112398: Kraftfahrzeuganhänger parken ohne Zugfahrzeug länger als zwei Wochen",
            keywords = listOf("kraftfahrzeuganhänger", "parken", "zugfahrzeug", "länger", "zwei", "wochen"),
            erklaerung = "Anhänger ohne Zugfahrzeug länger als zwei Wochen abgestellt."
        ),
        Tatbestand(
            tbNr = "112042",
            titel = "Verbotswidrig parken auf linker Fahrbahnseite / linken Seitenstreifen",
            beschreibung = "Verbotswidrig parken auf linker Fahrbahnseite / linken Seitenstreifen",
            sanktion = "15 €",
            vorschlagsText = "TBNR 112042: Verbotswidrig parken auf linker Fahrbahnseite / linken Seitenstreifen",
            keywords = listOf("verbotswidrig", "parken", "linker", "fahrbahnseite", "linken", "seitenstreifen"),
            erklaerung = "Auf der linken Straßenseite geparkt – dort ist Parken grundsätzlich verboten (Gegenverkehr)."
        ),
        Tatbestand(
            tbNr = "112044",
            titel = "Parken länger als 1 Stunde auf linker Fahrbahnseite / linken Seitenstreifen",
            beschreibung = "Parken länger als 1 Stunde auf linker Fahrbahnseite / linken Seitenstreifen",
            sanktion = "25 €",
            vorschlagsText = "TBNR 112044: Parken länger als 1 Stunde auf linker Fahrbahnseite / linken Seitenstreifen",
            keywords = listOf("parken", "länger", "stunde", "linker", "fahrbahnseite", "linken"),
            erklaerung = "Wie der Grundtatbestand, aber länger geparkt (daher höheres Bußgeld)."
        ),
        Tatbestand(
            tbNr = "112454",
            titel = "Parken auf dem Gehweg",
            beschreibung = "Parken auf dem Gehweg",
            sanktion = "",
            vorschlagsText = "TBNR 112454: Parken auf dem Gehweg",
            keywords = listOf("parken", "gehweg"),
            erklaerung = "Fußgänger müssen auf die Straße ausweichen, weil das Auto den Gehweg blockiert."
        ),
        // Weitere Parkverstöße mit Verkehrszeichen (exakte Regelsatz-Texte aus dem
        // bundeseinheitlichen Tatbestandskatalog / bussgeldkatalog.org):
        Tatbestand(
            tbNr = "141312",
            titel = "Sie parkten im absoluten Haltverbot (Zeichen 283).",
            beschreibung = "Sie parkten im absoluten Haltverbot (Zeichen 283).",
            sanktion = "60 €",
            vorschlagsText = "TBNR 141312: Sie parkten im absoluten Haltverbot (Zeichen 283).",
            keywords = listOf("halteverbot", "zeichen 283", "absolut"),
            erklaerung = "Schild „absolutes Halteverbot“ (283, roter Kreis mit rotem X) – dort darf nicht mal gehalten, geschweige denn geparkt werden."
        ),
        Tatbestand(
            tbNr = "141322",
            titel = "Sie parkten unzulässig im eingeschränkten Haltverbot (Zeichen 286).",
            beschreibung = "Sie parkten unzulässig im eingeschränkten Haltverbot (Zeichen 286).",
            sanktion = "15 €",
            vorschlagsText = "TBNR 141322: Sie parkten unzulässig im eingeschränkten Haltverbot (Zeichen 286).",
            keywords = listOf("halteverbot", "zeichen 286", "eingeschränkt"),
            erklaerung = "Schild „eingeschränktes Halteverbot“ (286, roter Kreis mit rotem Schrägstrich) – nur kurzes Halten erlaubt, Parken verboten."
        ),
        Tatbestand(
            tbNr = "141100",
            titel = "Sie parkten auf einem Radweg (Zeichen 237).",
            beschreibung = "Sie parkten auf einem Radweg (Zeichen 237).",
            vorschlagsText = "TBNR 141100: Sie parkten auf einem Radweg (Zeichen 237).",
            keywords = listOf("radweg", "zeichen 237", "fahrrad"),
            erklaerung = "Blaues Schild mit weißem Fahrrad (237) – der Radweg ist blockiert, Radfahrer müssen auf die Straße."
        ),
        Tatbestand(
            tbNr = "141174",
            titel = "Sie parkten auf einem Geh- und Radweg (Zeichen 240/241).",
            beschreibung = "Sie parkten auf einem Geh- und Radweg (Zeichen 240/241).",
            vorschlagsText = "TBNR 141174: Sie parkten auf einem Geh- und Radweg (Zeichen 240/241).",
            keywords = listOf("gehweg", "radweg", "zeichen 240", "241", "kombiniert"),
            erklaerung = "Schild 240/241 (Fußgänger + Fahrrad) – kombinierter Weg blockiert."
        ),
        Tatbestand(
            tbNr = "141402",
            titel = "Sie parkten in einem Abstand von weniger als 15 Metern von einem Haltestellenschild (Zeichen 224).",
            beschreibung = "Sie parkten in einem Abstand von weniger als 15 Metern von einem Haltestellenschild (Zeichen 224).",
            vorschlagsText = "TBNR 141402: Sie parkten in einem Abstand von weniger als 15 Metern von einem Haltestellenschild (Zeichen 224).",
            keywords = listOf("bushaltestelle", "haltestellenschild", "zeichen 224", "bus", "15 metern"),
            erklaerung = "Weniger als 15 m vor einem Bushaltestellenschild (224) geparkt – Busse können nicht halten."
        ),
        Tatbestand(
            tbNr = "112484",
            titel = "Sie parkten auf einem Fußgängerüberweg.",
            beschreibung = "Sie parkten auf einem Fußgängerüberweg.",
            vorschlagsText = "TBNR 112484: Sie parkten auf einem Fußgängerüberweg.",
            keywords = listOf("zebrastreifen", "fußgängerüberweg", "überweg"),
            erklaerung = "Auf einem Zebrastreifen geparkt – Fußgänger werden gefährdet."
        ),
        Tatbestand(
            tbNr = "113301",
            titel = "Sie parkten bei Zeichen 314/315, ohne die durch Zusatzzeichen vorgeschriebene Parkscheibe (Bild 318) von außen gut lesbar im oder am Fahrzeug angebracht zu haben.",
            beschreibung = "Sie parkten bei Zeichen 314/315, ohne die durch Zusatzzeichen vorgeschriebene Parkscheibe (Bild 318) von außen gut lesbar im oder am Fahrzeug angebracht zu haben.",
            vorschlagsText = "TBNR 113301: Sie parkten bei Zeichen 314/315, ohne die durch Zusatzzeichen vorgeschriebene Parkscheibe (Bild 318) von außen gut lesbar im oder am Fahrzeug angebracht zu haben.",
            keywords = listOf("parkscheibe", "zeichen 314", "315", "parkschein"),
            erklaerung = "Parkscheiben-Pflicht (Zusatzzeichen zum Parkplatz-Schild 314/315) – keine gültige Parkscheibe im Auto."
        ),
        Tatbestand(
            tbNr = "112464",
            titel = "Sie parkten unzulässig in der zweiten Reihe.",
            beschreibung = "Sie parkten unzulässig in der zweiten Reihe.",
            vorschlagsText = "TBNR 112464: Sie parkten unzulässig in der zweiten Reihe.",
            keywords = listOf("zweite reihe", "doppelt"),
            erklaerung = "Hinter einem bereits geparkten Auto in zweiter Reihe geparkt – der Verkehr wird blockiert."
        ),
        Tatbestand(
            tbNr = "142284",
            titel = "Sie parkten unberechtigt auf einem Parkplatz für elektrisch betriebene Fahrzeuge (Zeichen 314/315) mit Zusatzzeichen.",
            beschreibung = "Sie parkten unberechtigt auf einem Parkplatz für elektrisch betriebene Fahrzeuge (Zeichen 314/315) mit Zusatzzeichen.",
            vorschlagsText = "TBNR 142284: Sie parkten unberechtigt auf einem Parkplatz für elektrisch betriebene Fahrzeuge (Zeichen 314/315) mit Zusatzzeichen.",
            keywords = listOf("e-parkplatz", "ladesäule", "elektro", "314", "315"),
            erklaerung = "E-Ladeplatz blockiert, ohne zu laden – andere E-Autos können nicht laden."
        ),
    )

    /** Tatbestände zu einer Kategorie-ID (aktuell nur „falschparken“). */
    fun forCategory(categoryId: String): List<Tatbestand> =
        when (categoryId) {
            "falschparken" -> falschparken
            else -> emptyList()
        }
}
