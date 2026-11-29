// app/build.gradle.kts – Konfiguration des App-Moduls.
// Hier stehen applicationId, SDK-Versionen und alle Abhängigkeiten.

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("com.google.devtools.ksp")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    // Der Java-Paketname der App (App-ID im Play-Store-Sinn).
    namespace = "de.owanzeige.app"
    // Gegen welche Android-Version wir kompilieren (API 35 = Android 15).
    compileSdk = 35

    defaultConfig {
        applicationId = "de.owanzeige.app"   // App-ID, z. B. für den Play Store
        minSdk = 26                              // Mindest-API-Level: Android 8.0 (Oreo)
        targetSdk = 35                           // Ziel-API-Level: Android 15
        versionCode = 1
        versionName = "1.0"
    }

    buildTypes {
        release {
            // Ressourcen-Minifizierung für Release-Builds (hier deaktiviert,
            // damit der Code für Anfänger nachvollziehbar bleibt).
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        // Quellcode-Dateien sind UTF-8 – wichtig für Umlaute und ß in den Texten.
        encoding = "UTF-8"
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        // Schaltet Jetpack Compose für dieses Modul frei.
        compose = true
    }
}

dependencies {
    // Compose-BOM: versioniert ALLE Compose-Bibliotheken konsistent,
    // damit wir für ui, material3 usw. keine Einzelversionen angeben müssen.
    val composeBom = platform("androidx.compose:compose-bom:2025.02.00")
    implementation(composeBom)

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")   // Vorschau in Android Studio
    implementation("androidx.compose.material3:material3")     // Material-3-Komponenten
    // Erweiterte Material-Icons (enthält auch die Basis-Icons).
    implementation("androidx.compose.material:material-icons-extended")

    // Activity + ViewModel-Anbindung an Compose.
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")

    // Navigation zwischen den Screens (Compose Navigation).
    implementation("androidx.navigation:navigation-compose:2.8.5")

    implementation("androidx.core:core-ktx:1.15.0")

    // Room: lokale Datenbank für die Entwürfe (alles bleibt auf dem Gerät).
    implementation("androidx.room:room-runtime:2.7.0")
    implementation("androidx.room:room-ktx:2.7.0")
    ksp("androidx.room:room-compiler:2.7.0")   // erzeugt Dao-/Datenbank-Code per KSP

    // Google Play Services Location: FusedLocationProviderClient für den Standort.
    implementation("com.google.android.gms:play-services-location:21.3.0")

    // ML Kit Texterkennung (OCR) – läuft komplett ON-DEVICE auf dem Gerät:
    // Das Foto wird nicht an einen Server geschickt, nur das Modell wird beim
    // ersten Einsatz einmalig von Google heruntergeladen (keine Nutzerdaten).
    implementation("com.google.mlkit:text-recognition:16.0.1")

    // EXIF-Metadaten des Fotos auslesen (GPS-Koordinaten, Aufnahmezeit) – lokal.
    implementation("androidx.exifinterface:exifinterface:1.4.1")

    // Nur für die Vorschau in Android Studio (Debug-Builds).
    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
