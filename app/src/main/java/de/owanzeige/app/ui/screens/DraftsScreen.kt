package de.owanzeige.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import de.owanzeige.app.data.model.DraftUiModel
import de.owanzeige.app.util.DateFormatter
import de.owanzeige.app.viewmodel.DraftsViewModel

/**
 * Verlauf/Screen "Entwürfe": Übersicht über alle lokal gespeicherten
 * Bearbeitungsstände (Kategorie + Datum + Fortschritt + Notiz-Vorschau).
 * Tippen auf einen Eintrag öffnet wieder den Detail-Screen der Kategorie.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DraftsScreen(
    onBack: () -> Unit,
    onDraftClick: (String) -> Unit,
    viewModel: DraftsViewModel = viewModel()
) {
    val drafts by viewModel.drafts.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Entwürfe / Verlauf") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Zurück"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        if (drafts.isEmpty()) {
            // Leer-Zustand mit freundlicher Erklärung.
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "Noch keine Entwürfe vorhanden.",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "Wählen Sie auf dem StartScreen eine Kategorie aus und haken Sie Punkte ab – " +
                            "der Stand wird automatisch lokal auf diesem Gerät gespeichert.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(drafts, key = { it.categoryId }) { draft ->
                    DraftCard(draft = draft, onClick = { onDraftClick(draft.categoryId) })
                }
            }
        }
    }
}

/** Eine Karte pro Entwurf in der Verlaufsliste. */
@Composable
private fun DraftCard(draft: DraftUiModel, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(text = draft.titel, style = MaterialTheme.typography.titleMedium)
            Text(
                text = "Bearbeitet am ${DateFormatter.format(draft.updatedAt)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Checkliste: ${draft.checkedCount} von ${draft.totalCount} Punkten abgehakt",
                style = MaterialTheme.typography.bodyMedium
            )
            if (draft.notes.isNotBlank()) {
                Text(
                    text = "Notiz: " + draft.notes.take(120) + if (draft.notes.length > 120) "…" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
