# AGENTS.md – OW-Anzeige Wuppertal

## Projekt Überblick

Native Android-App (Kotlin + Jetpack Compose / Material 3) zur Erfassung von
Ordnungswidrigkeiten bei der Stadt Wuppertal. App-ID: `de.owanzeige.app`,
minSdk 26, target/compileSdk 35, JDK 17, Gradle Wrapper 8.10.2.

**Datenschutz-Grundsatz:** Alle Daten bleiben lokal auf dem Gerät (Room-Datenbank).
Die App übermittelt keine Daten an Dritte. Das offizielle Stadt-Formular wird nur
in einer WebView angezeigt – Ausfüllen und Absenden erfolgt manuell durch den Nutzer.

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

## Code-Konventionen

- **Sprache:** Kommentare und Dokumentation auf **Deutsch**, variablen- und
  Funktionsnamen auf Englisch (offizieller Kotlin-Stil, `kotlin.code.style=official`).
- **Encoding:** Alle Dateien sind UTF-8 (`.editorconfig`, `gradle.properties`,
  `compileOptions.encoding`). Umlaute und ß müssen überall korrekt bleiben.
- **Indentation:** 4 Spaces (siehe `.editorconfig`).
- **Kommentare:** Ausführliche, anfängerfreundliche Erklärungen in Deutsch –
  nicht nur *was*, sondern *warum*. KDoc (`/** ... */`) für Klassen und öffentliche
  Funktionen mit `@param`-Beschreibungen.
- **Compose:** Singular- responsibility pro Composable; Screens bekommen ihre
  Daten über ViewModels (`collectAsState`), nie direkt aus Repositories.
- **Datenfluss:** UI → ViewModel → Repository → DAO → Room. Repositories sind die
  einzige Schicht, die mit der Datenbank spricht.
- **Navigation:** Compose Navigation mit Routen in `AppNavGraph.kt`.

## Build & Test

- **Öffnen:** Android Studio → File → Open → `G:\Software Development\OW-Wuppertal`
- **Build CLI:** `./gradlew :app:assembleDebug` (JDK 17, `JAVA_HOME` setzen)
- **Run:** Run-Konfiguration `app` in Android Studio, Emulator oder Gerät
- **Tests:** `./gradlew :app:testDebugUnitTest` (Unit-Tests liegen unter `app/src/test/`)

## Wichtige Regeln

- Niemals Daten an externe Server senden – die App ist bewusst offline/lokal.
  Ausnahme ohne Nutzerdaten: Das ML-Kit-OCR-Modell wird beim ersten Einsatz einmalig
  heruntergeladen; Fotos werden ausschließlich **on-device** per ML Kit analysiert und
  verlassen das Gerät nicht (app-privater Cache + Room). OCR-Ergebnisse sind best-effort
  und werden dem Nutzer vor der Übernahme als editierbare Felder zur Prüfung angezeigt.
- Das Stadt-Formular wird **niemals automatisch befüllt oder abgeschickt**. Per
  JavaScript wird auf einer „Zeugendaten“-Seite nur ein Button „Automatisch Füllen“
  injiziert; erst der Klick des Nutzers darauf befüllt die Felder best-effort über
  Feld-Heuristiken (nie feste sitzungsabhängige Feldnamen, siehe
  `util/FormFillHelper.kt`). Der Nutzer prüft die Felder und sendet manuell ab.
  Kopieren über die Zwischenablage bleibt die manuelle Fallback-Variante.
- Vor dem Commit: Build muss mit `./gradlew :app:assembleDebug` fehlerfrei durchlaufen.
- `.editorconfig` und UTF-8-Einstellungen nicht ändern – sonst werden Umlaute beschädigt.
