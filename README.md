# OW-Anzeige Wuppertal

Native Android-App (Kotlin + Jetpack Compose / Material 3) als Vorbereitung für eine
Online-Anzeige von Ordnungswidrigkeiten bei der Stadt Wuppertal.

**App-ID:** `de.owanzeige.app` · **minSdk 26** · **target/compileSdk 35**

> **Datenschutz:** Die App übermittelt keine Daten an Dritte. Alle Eingaben
> (Checkliste, Notizen, Freitext) werden lokal auf dem Gerät in einer Room-Datenbank
> gespeichert. Das offizielle Formular der Stadt wird nur in einer WebView angezeigt –
> das Ausfüllen und Absenden erfolgt manuell durch den Nutzer im Serviceportal.

## In Android Studio öffnen

1. Android Studio starten → **File → Open …** → Ordner
   `G:\Software Development\OW-Wuppertal` wählen.
2. Gradle synchronisiert automatisch (Wrapper: Gradle 8.10.2, wird lokal cached).
3. Run-Konfiguration **app** wählen und auf dem Emulator oder Gerät starten
   (Run ▶). Zum Bauen auf der Kommandozeile:
   `./gradlew :app:assembleDebug` (JDK 17 erforderlich, z. B. `JAVA_HOME` setzen).

## Aufbau (MVVM)

```
app/src/main/java/de/owanzeige/app/
├── MainActivity.kt               Einstiegspunkt, setzt Compose-Theme + Navigation
├── data/
│   ├── CategoryCatalog.kt        alle 18 Kategorien mit Checklistenpunkten (statisch)
│   ├── model/Category.kt         Datenklassen (Category, CategoryIcon, DraftUiModel)
│   ├── local/                    Room: DraftEntity, DraftDao, WitnessEntity, WitnessDao, AppDatabase
│   └── repository/               DraftRepository, WitnessRepository – einzige Stellen, die mit der DB sprechen
├── viewmodel/                    HomeViewModel, CategoryViewModel, DraftsViewModel, PortalViewModel, WitnessViewModel
├── ui/
│   ├── screens/                  HomeScreen (Grid), CategoryDetailScreen,
│   │                             DraftsScreen (Verlauf), WitnessScreen (Zeugendaten),
│   │                             PortalScreen (WebView)
│   ├── components/               CategoryCard, ChecklistItemRow, LocationCard, CategoryIcon
│   ├── navigation/AppNavGraph.kt Routen: home, detail/{categoryId}, drafts, portal
│   └── theme/                    Material-3-Theme (Wuppertal-Grün, Material You ab API 31)
└── util/                         Constants (Portal-URL), LocationHelper, DateFormatter
```

## Funktionen

- **StartScreen:** 2-spaltiges Grid mit allen 18 Kategorien (Icon + Kurzerklärung)
  plus Vorschau der zuletzt bearbeiteten Entwürfe.
- **Kategorie-Detail:** Checkliste (abhaken + speichern), Textnotizen,
  Freitext-Beschreibung, Standorterfassung, Button zum Portal.
- **Standort:** `ACCESS_FINE_LOCATION` per `rememberLauncherForActivityResult`,
  Koordinaten über `FusedLocationProviderClient`, Adresse per `Geocoder`.
- **Verlauf:** alle Entwürfe mit Datum und Fortschritt (Room, lokal).
- **Zeugendaten:** eigener Screen mit Einzelfeldern (Familienname, Vorname, Geburtsdatum,
  PLZ, Ort, Straße und Hausnummer), lokal in Room gespeichert (Singleton-Zeile, Migration
  1→2). Im Portal-Screen zeigt eine Zeugendaten-Karte jedes Feld einzeln mit eigenem
  Kopier-Button, damit die Werte 1:1 in die Einzelfelder der Seite „Zeugendaten“ im
  offiziellen Formular übernommen werden können (plus „Alle kopieren“ mit/ohne Umlaute).
- **Foto → Tat-/Fahrzeugdaten (OCR):** Auf dem Kategorie-Detail-Screen kann ein Foto
  aufgenommen werden (Kamera-App, Datei im app-privaten Cache via FileProvider). ML Kit
  liest den Text **on-device** aus (keine Nutzerdaten verlassen das Gerät) und
  `OcrParser` befüllt heuristisch editierbare Felder (Adresse der Tat, Zeitpunkt/Zeitraum,
  2× Fehler mit Datum/Uhrzeit, Fahrzeugart, Hersteller, Farbe, Kennzeichen, Tatbestand) –
  der Nutzer prüft/korrigiert. Gespeichert in Room (`tat_data`, Migration 2→3); im
  Portal-Screen als eigene Pager-Karte mit Kopier-Buttons je Feld und „Automatisch Füllen“-Support.
- **Portal-Screen:** WebView (JavaScript an, Safe Browsing an) mit dem Direkteinstieg
  `https://serviceportal.wuppertal.de/home/-/egov-ws/fs/3232/3271` (URL hinter dem Button
  der Dienstleistungsseite 3232; leitet auf das eigentliche Formular weiter und startet
  eine neue Sitzung). Info-Fallback: Dienstleistungsseite
  `https://serviceportal.wuppertal.de/suche/-/vr-bis-detail/dienstleistung/3232/show`
  (Icon in der TopBar) sowie „Im Browser öffnen“. Die sessiongebundene End-Adresse
  (`formulare.wuppertal.de/metaform/...`) wird bewusst NICHT fest hinterlegt –
  die Stadt warnt vor Bookmarks auf Formular-Links.
- **Notizen im Portal-Screen:** Oberhalb der WebView zeigt eine einklappbare Karte die
  lokal gespeicherten Angaben (abgehakte Punkte, Notizen, Freitext) mit „Alles kopieren“
  (Zwischenablage), „Ohne Umlaute kopieren (ß → ss, ä → ae …)“ und „Teilen“. Das Formular
  wird nie automatisch befüllt oder abgeschickt; auf einer „Zeugendaten“-Seite wird ein
  Button „Automatisch Füllen“ injiziert, erst dessen Klick befüllt die Felder best-effort
  per Feld-Heuristik (zusätzlich manuell über „Ins Formular übernehmen“ in der App). Die
  Feldnamen des Stadt-Formulars sind sitzungsabhängig, der Nutzer prüft und sendet manuell ab.
- **Encoding:** Alle Projektdateien sind UTF-8 (`.editorconfig` mit `charset = utf-8`,
  `file.encoding=UTF-8` in gradle.properties, `compileOptions.encoding = "UTF-8"`), damit
  Umlaute/ß in Android Studio und im Build korrekt bleiben.

## TODOs (Nice-to-have)

- Freitext-Beschreibung per LLM-API in eine strukturierte Vorfallbeschreibung
  umformulieren (siehe `CategoryDetailScreen` / `CategoryViewModel`, markiert mit TODO).
