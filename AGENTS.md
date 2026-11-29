# AGENTS.md – OW-Anzeige Wuppertal

## Projekt Überblick

Native Android-App (Kotlin + Jetpack Compose / Material 3) zur Erfassung von
Ordnungswidrigkeiten bei der Stadt Wuppertal.

| Feld | Wert |
|---|---|
| App-ID | `de.owanzeige.app` |
| minSdk | 26 |
| target / compileSdk | 35 |
| JDK | 17 |
| Gradle Wrapper | 8.10.2 |
| Sprache | Kotlin (offizieller Code-Stil) |
| UI | Jetpack Compose + Material 3 |

**Datenschutz-Grundsatz:** Alle Daten bleiben lokal auf dem Gerät (Room-Datenbank).
Die App übermittelt keine Daten an Dritte. Das offizielle Stadt-Formular wird nur
in einer WebView angezeigt – Ausfüllen und Absenden erfolgt manuell durch den Nutzer.

---

## Schnell-Referenz: Befehle

```bash
# Projekt öffnen
# Android Studio → File → Open → G:\Software Development\OW-Wuppertal

# Debug-Build
./gradlew :app:assembleDebug

# Unit-Tests
./gradlew :app:testDebugUnitTest

# App starten: Run-Konfiguration "app" in Android Studio (Emulator oder Gerät)
```

---

## Architektur (MVVM)

```
app/src/main/java/de/owanzeige/app/
├── MainActivity.kt               Einstiegspunkt, Compose-Theme + Navigation
├── data/
│   ├── CategoryCatalog.kt        18 Kategorien mit Checklistenpunkten (statisch)
│   ├── model/                    Datenklassen (Category, DraftUiModel, ...)
│   ├── local/                    Room: Entities, DAOs, AppDatabase
│   └── repository/               einzige Stellen, die mit der DB sprechen
├── viewmodel/                    HomeViewModel, CategoryViewModel, DraftsViewModel, ...
├── ui/
│   ├── screens/                  HomeScreen, CategoryDetailScreen, DraftsScreen, ...
│   ├── components/               Wiederverwendbare Compose-Komponenten
│   ├── navigation/AppNavGraph.kt Routen: home, detail/{categoryId}, drafts, portal, witness
│   └── theme/                    Material-3-Theme (Wuppertal-Grün, Material You ab API 31)
└── util/                         Constants, LocationHelper, DateFormatter, ClipboardHelper, ...
```

**Datenfluss (immer einhalten):** UI → ViewModel → Repository → DAO → Room.
Repositories sind die einzige Schicht, die mit der Datenbank spricht. Screens beziehen
ihre Daten ausschließlich über ViewModels (`collectAsState`), nie direkt aus Repositories.

---

## Code-Konventionen

- **Sprache:** Kommentare und Dokumentation auf **Deutsch**, Variablen- und
  Funktionsnamen auf Englisch (offizieller Kotlin-Stil, `kotlin.code.style=official`).
- **Encoding:** Alle Dateien sind UTF-8 (`.editorconfig`, `gradle.properties`,
  `compileOptions.encoding`). Umlaute und ß müssen überall korrekt bleiben.
- **Indentation:** 4 Spaces (siehe `.editorconfig`).
- **Kommentare:** Ausführliche, anfängerfreundliche Erklärungen auf Deutsch – nicht nur
  *was*, sondern *warum*. KDoc (`/** ... */`) für Klassen und öffentliche Funktionen
  mit `@param`-Beschreibungen.
- **Compose:** Singular Responsibility pro Composable – ein Composable macht eine Sache.
- **Navigation:** Compose Navigation mit Routen, zentral definiert in `AppNavGraph.kt`.
- **ViewModels:** State als `StateFlow` exponieren, in der UI mit `collectAsState()`
  collects. Einseitige Events (z. B. Navigation) als `Channel` oder `SharedFlow`.

---

## Build & Test

- **Öffnen:** Android Studio → File → Open → `G:\Software Development\OW-Wuppertal`
- **Build CLI:** `./gradlew :app:assembleDebug` (JDK 17 erforderlich, `JAVA_HOME` setzen)
- **Run:** Run-Konfiguration `app` in Android Studio, Emulator oder physisches Gerät
- **Tests:** `./gradlew :app:testDebugUnitTest` – Unit-Tests liegen unter `app/src/test/`
- **Vor jedem Commit:** Build muss mit `./gradlew :app:assembleDebug` fehlerfrei durchlaufen.

---

## Wichtige Regeln (nicht verhandelbar)

1. **Niemals Nutzerdaten an externe Server senden.** Die App ist bewusst offline/lokal.
   - Ausnahme ohne Nutzerdaten: Das ML-Kit-OCR-Modell wird beim ersten Einsatz einmalig
     heruntergeladen. Fotos werden ausschließlich **on-device** per ML Kit analysiert und
     verlassen das Gerät nicht (app-privater Cache + Room).
   - OCR-Ergebnisse sind best-effort und werden dem Nutzer vor der Übernahme als
     editierbare Felder zur Prüfung angezeigt.
2. **Das Stadt-Formular wird niemals automatisch befüllt oder abgeschickt.** Per
   JavaScript wird auf einer „Zeugendaten“-Seite nur ein Button „Automatisch Füllen“
   injiziert; erst der Klick des Nutzers befüllt die Felder best-effort über
   Feld-Heuristiken – nie feste sitzungsabhängige Feldnamen (siehe
   `util/FormFillHelper.kt`). Der Nutzer prüft die Felder und sendet manuell ab.
   Kopieren über die Zwischenablage bleibt die manuelle Fallback-Variante.
3. **`.editorconfig` und UTF-8-Einstellungen nicht ändern** – sonst werden Umlaute
   beschädigt.
4. **Vor dem Commit immer bauen:** `./gradlew :app:assembleDebug` muss fehlerfrei sein.

---

## Häufige Aufgaben

| Aufgabe | Wo |
|---|---|
| Neue Kategorie + Checkliste hinzufügen | `data/CategoryCatalog.kt` |
| Neue Route registrieren | `ui/navigation/AppNavGraph.kt` |
| Datenbank-Schema ändern (neue Spalte/Tabelle) | `data/local/` – Migration in `AppDatabase` erhöhen |
| Neues ViewModel | `viewmodel/` – StateFlow + Repository-Injektion |
| Neuer Screen | `ui/screens/` – Daten über ViewModel beziehen |
| Formular-Feld-Heuristik anpassen | `util/FormFillHelper.kt` |
| Portal-URL ändern | `util/Constants.kt` |
