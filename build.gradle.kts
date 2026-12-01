// build.gradle.kts (Projekt-Ebene) – hier deklarieren wir die Plugin-Versionen,
// die im gesamten Projekt gelten. `apply false` heißt: das Plugin wird hier nur
// versióniert, aber erst in app/build.gradle.kts tatsächlich angewendet.

plugins {
    // Android Gradle Plugin – baut die APK.
    id("com.android.application") version "9.4.1" apply false
    // Kotlin-Plugin für Android.
    id("org.jetbrains.kotlin.android") version "2.2.10" apply false
    // KSP (Kotlin Symbol Processing) – wird vom Room-Compiler benötigt,
    // um den Datenbank-Code zur Build-Zeit zu erzeugen.
    id("com.google.devtools.ksp") version "2.3.14" apply false
    // Compose-Compiler-Plugin – übersetzt @Composable-Funktionen.
    id("org.jetbrains.kotlin.plugin.compose") version "2.2.10" apply false
}
