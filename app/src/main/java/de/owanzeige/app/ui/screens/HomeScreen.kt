package de.owanzeige.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import de.owanzeige.app.data.model.DraftUiModel
import de.owanzeige.app.ui.components.CategoryCard
import de.owanzeige.app.util.DateFormatter
import de.owanzeige.app.viewmodel.HomeViewModel

/**
 * StartScreen der App:
 *  - oben eine kurze Erklärung,
 *  - darunter ein 2-spaltiges Grid mit allen Anzeige-Kategorien (Icon + Text),
 *  - ganz unten eine kleine Vorschau der zuletzt bearbeiteten Entwürfe.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onCategoryClick: (String) -> Unit,   // wird mit der Kategorie-ID aufgerufen
    onDraftClick: (String) -> Unit,      // Entwurf in der Vorschau angeklickt
    onDraftsClick: () -> Unit,            // Verlauf öffnen (Icon in der TopBar)
    onWitnessClick: () -> Unit,           // Zeugendaten öffnen (Icon in der TopBar)
    viewModel: HomeViewModel = viewModel()
) {
    val categories = viewModel.categories
    val recentDrafts by viewModel.recentDrafts.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("OW-Anzeige Wuppertal") },
                actions = {
                    IconButton(onClick = onWitnessClick) {
                        Icon(
                            imageVector = Icons.Filled.Person,
                            contentDescription = "Zeugendaten bearbeiten"
                        )
                    }
                    IconButton(onClick = onDraftsClick) {
                        Icon(
                            imageVector = Icons.Filled.History,
                            contentDescription = "Verlauf der Entwürfe öffnen"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),                 // 2 Spalten
            contentPadding = PaddingValues(
                start = 16.dp, end = 16.dp, top = innerPadding.calculateTopPadding() + 8.dp,
                bottom = innerPadding.calculateBottomPadding() + 16.dp
            ),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Header über die volle Breite des Grids.
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Was möchten Sie anzeigen?",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = "Wählen Sie eine Kategorie. Die App hilft Ihnen mit einer Checkliste, " +
                                "alle wichtigen Angaben zu sammeln, und verlinkt auf das offizielle " +
                                "Online-Formular der Stadt Wuppertal.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Aktive Kategorien zuerst – nur diese navigieren weiter.
            val aktiv = categories.filter { it.aktiv }
            val inaktiv = categories.filter { !it.aktiv }
            items(aktiv) { category ->
                CategoryCard(
                    category = category,
                    onClick = { onCategoryClick(category.id) }
                )
            }

            // Trennstrich + Ueberschrift, dann alle Kategorien "In Vorbereitung"
            // (in der Kachel selbst steht kein Badge mehr, sie ist nur grau/deaktiviert).
            if (inaktiv.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column(modifier = Modifier.padding(top = 8.dp)) {
                        HorizontalDivider()
                        Text(
                            text = "In Vorbereitung",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                        )
                    }
                }
                items(inaktiv) { category ->
                    CategoryCard(
                        category = category,
                        onClick = { /* inaktiv: kein Navigieren */ }
                    )
                }
            }

            // Vorschau "Zuletzt bearbeitet", falls es Entwürfe gibt.
            if (recentDrafts.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column(
                        modifier = Modifier.padding(top = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Zuletzt bearbeitet",
                            style = MaterialTheme.typography.titleMedium
                        )
                        recentDrafts.forEach { draft ->
                            DraftPreviewRow(draft = draft, onClick = { onDraftClick(draft.categoryId) })
                        }
                    }
                }
            }
        }
    }
}

/** Eine Zeile in der "Zuletzt bearbeitet"-Vorschau auf dem StartScreen. */
@Composable
private fun DraftPreviewRow(draft: DraftUiModel, onClick: () -> Unit) {
    TextButton(onClick = onClick) {
        Text(
            text = "${draft.titel} – ${draft.checkedCount}/${draft.totalCount} erledigt – " +
                    DateFormatter.format(draft.updatedAt),
            style = MaterialTheme.typography.bodyMedium
        )
    }
}
