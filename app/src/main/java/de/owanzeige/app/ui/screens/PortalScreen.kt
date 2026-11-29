package de.owanzeige.app.ui.screens

import android.content.Intent
import android.net.Uri
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.webkit.WebView as AndroidWebView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.viewmodel.compose.viewModel
import de.owanzeige.app.ui.components.CardPager
import de.owanzeige.app.ui.components.DisclaimerCard
import de.owanzeige.app.ui.components.NotesCard
import de.owanzeige.app.ui.components.WitnessCard
import de.owanzeige.app.util.Constants
import de.owanzeige.app.viewmodel.PortalViewModel

/**
 * Screen mit der eingebetteten WebView zum offiziellen Online-Portal der Stadt
 * Wuppertal. Die Seite wird IN der App geladen (kein externer Browser).
 *
 * Wichtig: Die App übermittelt KEINE Daten automatisch. Der Nutzer füllt das
 * Formular selbst im Portal aus und schickt es selbst ab.
 *
 * Damit die vorbereiteten Angaben im Formular verfügbar sind, zeigt dieser
 * Screen oberhalb der WebView einen Karten-Pager (CardPager) mit „Zurück“/„Weiter“:
 * 1. Seite Disclaimer/Datenschutz, 2. Seite Zeugendaten (feldweise kopierbar),
 * 3. Seite Notizen (NotesCard) mit Kopier- und Teilen-Funktion – der Nutzer kopiert
 * die Angaben und fügt sie selbst ein.
 *
 * HINWEIS: Das Formular wird NICHT automatisch per JavaScript gefüllt
 * (webView.evaluateJavascript(...)). Gründe: Die Feldnamen des städtischen
 * Formulars sind sitzungsabhängig und können sich jederzeit ändern (die Stadt
 * warnt ausdrücklich vor automatisierten Zugriffen bzw. Bookmarks auf
 * Formular-Links), und die App soll keine Daten automatisiert an ein
 * fremdes Formular übergeben.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PortalScreen(
    onBack: () -> Unit,
    onEditWitness: () -> Unit = {},   // öffnet den Zeugendaten-Screen
    viewModel: PortalViewModel = viewModel()
) {
    val context = LocalContext.current

    // Referenz auf die WebView, damit wir sie beim Verlassen des Screens aufräumen.
    var webView by remember { mutableStateOf<AndroidWebView?>(null) }

    // Kategorie + gespeicherter Entwurf (Notizen) + Zeugendaten für die Karten.
    val category = viewModel.category
    val draft by viewModel.draft.collectAsState()
    val witness by viewModel.witness.collectAsState()
    var notesExpanded by remember { mutableStateOf(true) }
    var witnessExpanded by remember { mutableStateOf(true) }

    // Seiten des Karten-Pagers über der WebView (per „Zurück“/„Weiter“ blätterbar).
    // Weitere Karten einfach als weitere Seite in diese Liste ergänzen:
    // 1. Seite Disclaimer/Datenschutz, 2. Seite Zeugendaten, 3. Seite Notizen.
    val cardPages: List<@Composable () -> Unit> = buildList {
        add { DisclaimerCard() }
        add {
            WitnessCard(
                witness = witness,
                expanded = witnessExpanded,
                onToggle = { witnessExpanded = !witnessExpanded }
            )
        }
        category?.let { cat ->
            add {
                NotesCard(
                    category = cat,
                    draft = draft,
                    expanded = notesExpanded,
                    onToggle = { notesExpanded = !notesExpanded }
                )
            }
        }
    }

    // Wenn der Nutzer im Portal zurück-navigieren möchte: erst WebView-Verlauf,
    // dann App-Screen verlassen.
    BackHandler(enabled = webView?.canGoBack() == true) {
        webView?.goBack()
    }

    // WebView sauber zerstören, sobald der Screen nicht mehr angezeigt wird.
    DisposableEffect(Unit) {
        onDispose { webView?.destroy() }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Online-Anzeige (Stadt Wuppertal)") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Zurück"
                        )
                    }
                },
                actions = {
                    // Zeugendaten bearbeiten (Seite „Zeugendaten“ im Formular vorbereiten).
                    IconButton(onClick = onEditWitness) {
                        Icon(Icons.Filled.Person, contentDescription = "Zeugendaten bearbeiten")
                    }
                    // Info-Seite der Dienstleistung laden (dort führt der offizielle
                    // Button zum Formular) – Fallback, falls der Direkteinstieg nicht klappt.
                    IconButton(onClick = { webView?.loadUrl(Constants.PORTAL_INFO_URL) }) {
                        Icon(Icons.Filled.Info, contentDescription = "Info-Seite der Dienstleistung laden")
                    }
                    IconButton(onClick = { webView?.reload() }) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Seite neu laden")
                    }
                    IconButton(onClick = {
                        // Fallback: Portal im externen Browser öffnen,
                        // falls es in der WebView nicht funktioniert.
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(Constants.PORTAL_URL))
                        context.startActivity(intent)
                    }) {
                        Icon(Icons.Filled.OpenInBrowser, contentDescription = "Im Browser öffnen")
                    }
                }
            )
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Maximale Höhe des oberen Karten-Bereichs: die Hälfte des Screens.
            val cardsMaxHeight = maxHeight * 0.5f
            Column(modifier = Modifier.fillMaxSize()) {
                // Oben die Karten (CardPager) – auf max. die Hälfte der Höhe begrenzt
                // und intern scrollbar. Durch den Pager wird immer nur eine Karte
                // angezeigt, der Bereich bleibt also kompakt und die Karte ist immer
                // sichtbar, ohne dass die WebView verdrängt wird.
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = cardsMaxHeight)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Karten-Pager mit „Zurück“/„Weiter“: 1. Seite Disclaimer/Datenschutz,
                    // 2. Seite Zeugendaten (feldweise kopierbar für die Seite „Zeugendaten“
                    // im Formular), 3. Seite Notizen.
                    CardPager(
                        pageCount = cardPages.size,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    ) { page ->
                        cardPages[page]()
                    }
                }

                // Unten die WebView mit dem Formular: bekommt den restlichen Platz und
                // scrollt SELBST (sie darf nicht in eine scrollbare Compose-Spalte,
                // sonst würde diese die Scroll-Gesten übernehmen und das Formular
                // ließe sich nicht mehr scrollen).
                AndroidView(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                factory = { ctx ->
                    AndroidWebView(ctx).apply {
                        webView = this
                        webViewClient = object : WebViewClient() {
                            // Nur http/https bleibt in der WebView; externe Schemata
                            // (z. B. tel:, mailto:) öffnen wir über einen Intent.
                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                request: WebResourceRequest?
                            ): Boolean {
                                val url = request?.url ?: return false
                                return if (url.scheme == "http" || url.scheme == "https") {
                                    false // im WebView laden
                                } else {
                                    ctx.startActivity(Intent(Intent.ACTION_VIEW, url))
                                    true
                                }
                            }
                        }
                        settings.apply {
                            // JavaScript aktivieren (das Portal braucht es für das Formular).
                            javaScriptEnabled = true
                            domStorageEnabled = true
                            // Safe Browsing schützt vor gefährlichen Seiten.
                            safeBrowsingEnabled = true
                            // Zoom erlauben, damit das Formular auf kleinen Screens bedienbar ist.
                            setSupportZoom(true)
                            builtInZoomControls = true
                            displayZoomControls = false
                            loadWithOverviewMode = true
                            useWideViewPort = true
                        }
                        loadUrl(Constants.PORTAL_URL)
                    }
                }
                )
            }
        }
    }
}
