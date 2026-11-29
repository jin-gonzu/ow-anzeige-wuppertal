// settings.gradle.kts – zentrale Konfiguration des Projekts.
// Hier definieren wir, welche Plugin- und Dependency-Repositories
// (google() = Android-Abhängigkeiten, mavenCentral() = allgemeine Java-Bibliotheken)
// Gradle durchsuchen darf.

pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    // Verhindert, dass einzelne Module eigene Repositories definieren.
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "OW-Anzeige Wuppertal"
include(":app")
