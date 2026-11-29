# OW-Anzeige Wuppertal

Native Android-App (Kotlin + Jetpack Compose / Material 3) zur Erfassung von
Ordnungswidrigkeiten bei der Stadt Wuppertal – als strukturierte Vorbereitung für die
Online-Anzeige im offiziellen Serviceportal der Stadt.

**App-ID:** `de.owanzeige.app` · **minSdk 26** · **target/compileSdk 35** · **JDK 17** · **Gradle 8.10.2**

> **Datenschutz-Grundsatz:** Alle Daten bleiben lokal auf dem Gerät (Room-Datenbank).
> Die App übermittelt keine Daten an Dritte. Das offizielle Stadt-Formular wird nur in
> einer WebView angezeigt – Ausfüllen und Absenden erfolgt immer manuell durch den Nutzer.

---

## Funktionen

- **StartScreen** – 2-spaltiges Grid mit allen 18 Verstoß-Kategorien (Icon + Kurzerklärung)
  und Vorschau der zuletzt bearbeiteten Entwürfe.
- **Kategorie-Detail** – Checkliste zum Abhaken, Textnotizen, Freitext-Beschreibung,
  Standorterfassung und direkter Absprung zum Serviceportal.
- **Standort** – `ACCESS_FINE_LOCATION` per `rememberLauncherForActivityResult`,
  Koordinaten über `FusedLocationProviderClient`, Adresse per `Geocoder`.
- **Verlauf (Entwürfe)** – Alle gespeicherten Entwürfe mit Datum und Fortschritt,
  lokal in Room gespeichert.
- **Zeugendaten** – Eigener Screen mit Einzelfeldern (Familienname, Vorname, Geburtsdatum,
  PLZ, Ort, Straße + Hausnummer), lokal in Room als Singleton-Zeile (Migration 1→2).
  Im Portal-Screen werden die Felder einzeln mit Kopier-Button angezeigt, plus
  „Alle kopieren“ (mit und ohne Umlaute: ß → ss, ä → ae …).
- **Foto → Tat-/Fahrzeugdaten (OCR)** – Foto aufnehmen (externe Kamera-App, Datei im
  app-privaten Cache via FileProvider). ML Kit liest den Text **on-device** aus –
  keine Nutzerdaten verlassen das Gerät. `OcrParser` befüllt heuristisch editierbare
  Felder (Adresse der Tat, Zeitpunkt/Zeitraum, 2× Fehler mit Datum/Uhrzeit, Fahrzeugart,
  Hersteller, Farbe, Kennzeichen, Tatbestand). Der Nutzer prüft und korrigiert vor der
  Übernahme. Speicherung in Room (`tat_data`, Migration 2→3); im Portal-Screen als
  eigene Karte mit Kopier-Buttons je Feld.
- **Portal-Screen** – WebView (JavaScript an, Safe Browsing an) mit Direkteinstieg
  `https://serviceportal.wuppertal.de/home/-/egov-ws/fs/3232/3271` (leitet auf das
  eigentliche Formular weiter und startet eine neue Sitzung). Fallback:
  Dienstleistungsseite `…/vr-bis-detail/dienstleistung/3232/show` (Icon in der TopBar)
  sowie „Im Browser öffnen“. Die sessiongebundene End-Adresse
  (`formulare.wuppertal.de/metaform/...`) wird bewusst nicht fest hinterlegt – die Stadt
  warnt ausdrücklich vor Bookmarks auf Formular-Links.
- **Notizen-Karte im Portal** – Einklappbare Karte oberhalb der WebView mit allen lokal
  gespeicherten Angaben (abgehakte Punkte, Notizen, Freitext). „Alles kopieren“,
  „Ohne Umlaute kopieren“ und „Teilen“ legen den Text in die Zwischenablage.
- **„Automatisch Füllen“ (manueller Trigger)** – Auf einer „Zeugendaten“-Seite des
  Stadt-Formulars wird per JavaScript ein Button injiziert. Erst der Klick des Nutzers
  befüllt die Felder best-effort über Feld-Heuristiken (nie feste sitzungsabhängige
  Feldnamen, siehe `util/FormFillHelper.kt`). Der Nutzer prüft und sendet manuell ab.

---

## Voraussetzungen

| Komponente | Version |
|---|---|
| JDK | 17 (z. B. `JAVA_HOME` setzen) |
| Android Studio | aktuelle Stable (Ladybug oder neuer empfohlen) |
| Gradle | 8.10.2 (Wrapper, wird automatisch geladen) |
| Android SDK | compileSdk / targetSdk 35, minSdk 26 |

---

## Schnellstart

### In Android Studio

1. Android Studio starten → **File → Open …** → Ordner
   `G:\Software Development\OW-Wuppertal` wählen.
2. Gradle synchronisiert automatisch (Wrapper cached lokal).
3. Run-Konfiguration **app** wählen und auf Emulator oder Gerät starten (Run ▶).

### Auf der Kommandozeile

```bash
# Debug-APK bauen
./gradlew :app:assembleDebug

# Unit-Tests ausführen
./gradlew :app:testDebugUnitTest
```

---

## Projektstruktur (MVVM)

```
app/src/main/java/de/owanzeige/app/
├── MainActivity.kt               Einstiegspunkt, Compose-Theme + Navigation
├── data/
│   ├── CategoryCatalog.kt        18 Kategorien mit Checklistenpunkten (statisch)
│   ├── model/                    Datenklassen (Category, DraftUiModel, ...)
│   ├── local/                    Room: Entities, DAOs, AppDatabase
│   └── repository/               DraftRepository, WitnessRepository – einzige Stellen mit DB-Zugriff
├── viewmodel/                    HomeViewModel, CategoryViewModel, DraftsViewModel,
│                                 PortalViewModel, WitnessViewModel
├── ui/
│   ├── screens/                  HomeScreen, CategoryDetailScreen, DraftsScreen,
│   │                             WitnessScreen, PortalScreen
│   ├── components/               CategoryCard, ChecklistItemRow, LocationCard, CategoryIcon …
│   ├── navigation/AppNavGraph.kt  Routen: home, detail/{categoryId}, drafts, portal, witness
│   └── theme/                    Material-3-Theme (Wuppertal-Grün, Material You ab API 31)
└── util/                         Constants, LocationHelper, DateFormatter, ClipboardHelper, FormFillHelper …
```

**Datenfluss:** UI → ViewModel → Repository → DAO → Room. Repositories sind die einzige
Schicht, die mit der Datenbank spricht.

---

## Datenschutz & Sicherheit

- **Keine Netzwerkübertragung von Nutzerdaten.** Alle Eingaben (Checkliste, Notizen,
  Freitext, Zeugendaten, OCR-Ergebnisse) werden ausschließlich lokal in der
  Room-Datenbank auf dem Gerät gespeichert.
- **ML-Kit-OCR** ist die einzige Ausnahme: Das OCR-Modell wird beim ersten Einsatz
  einmalig heruntergeladen (keine Nutzerdaten). Die eigentliche Texterkennung läuft
  vollständig on-device; Fotos liegen im app-privaten Cache und verlassen das Gerät nicht.
- **Das Stadt-Formular wird niemals automatisch befüllt oder abgeschickt.** Der Nutzer
  заполнит und sendet immer manuell.
- **Encoding:** Alle Projektdateien sind UTF-8 (`.editorconfig` mit `charset = utf-8`,
  `file.encoding=UTF-8` in `gradle.properties`, `compileOptions.encoding = "UTF-8"`),
  damit Umlaute und ß im Build korrekt bleiben.

---

## Roadmap / TODOs

- Freitext-Beschreibung per LLM-API in eine strukturierte Vorfallbeschreibung
  umformulieren (markiert mit TODO in `CategoryDetailScreen` / `CategoryViewModel`).
- Weitere Kategorien oder Checklistenpunkte ergänzen.
- UI-Tests (Compose Testing) für die wichtigsten Screens.

---

## Lizenz

Privates Projekt der Stadt Wuppertal – keine öffentliche Lizenz.
