package de.owanzeige.app.data.model

/**
 * Ein Icon-Schlüssel für eine Kategorie.
 * Wir speichern bewusst KEIN fertiges Icon im Datenmodell, damit die
 * Datenschicht unabhängig von der UI bleibt. Das Mapping zu einem
 * Material-Icon passiert in ui/components/CategoryIcon.kt.
 */
enum class CategoryIcon {
    FALSCHPARKEN,
    VERKEHR,
    LAERM,
    MUELL,
    RATTEN,
    SPIELPLATZ,
    TIERHALTUNG,
    NICHTRAUCHER,
    JUGENDSCHUTZ,
    LADENSCHLUSS,
    GASTSTAETTEN,
    GEWERBE,
    HANDWERK,
    PREISAUSZEICHNUNG,
    SCHWARZARBEIT,
    WINTERDIENST,
    BAUM,
    SONSTIGES
}

/**
 * Eine Kategorie von Ordnungswidrigkeiten, die bei der Stadt Wuppertal
 * angezeigt werden kann.
 *
 * @param id               stabiler Schlüssel, z. B. "falschparken" (wird in der Navigation und in der Datenbank verwendet)
 * @param titel            Anzeigename in der App
 * @param beschreibung     kurze Erklärung für das Grid auf dem StartScreen
 * @param icon             Icon-Schlüssel (siehe [CategoryIcon])
 * @param checklistPunkte  Angaben/Belege, die für die Anzeige nützlich sind (Checkliste im Detail-Screen)
 * @param aktiv            true = Kategorie ist fertig und kann geöffnet werden; false = wird auf dem
 *                         StartScreen abgegrenzt (grau, „In Vorbereitung“) und ist nicht anklickbar
 */
data class Category(
    val id: String,
    val titel: String,
    val beschreibung: String,
    val icon: CategoryIcon,
    val checklistPunkte: List<String>,
    val aktiv: Boolean = false
)

/**
 * UI-Modell für einen gespeicherten Entwurf (z. B. in der Verlaufsansicht).
 *
 * @param categoryId   Schlüssel der Kategorie
 * @param titel        Anzeigename der Kategorie (aus dem Katalog nachgeschlagen)
 * @param checkedCount Anzahl abgehakter Checklistenpunkte
 * @param totalCount   Anzahl aller Checklistenpunkte der Kategorie
 * @param notes        Notiztext des Nutzers (Vorschau in der Liste)
 * @param updatedAt    Zeitpunkt der letzten Speicherung (Millisekunden seit 1970)
 */
data class DraftUiModel(
    val categoryId: String,
    val titel: String,
    val checkedCount: Int,
    val totalCount: Int,
    val notes: String,
    val updatedAt: Long
)
