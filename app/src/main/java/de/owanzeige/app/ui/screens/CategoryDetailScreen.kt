package de.owanzeige.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import de.owanzeige.app.ui.components.ChecklistItemRow
import de.owanzeige.app.ui.components.LocationCard
import de.owanzeige.app.util.DateFormatter
import de.owanzeige.app.viewmodel.CategoryViewModel

/**
 * Detail-Screen einer Kategorie:
 *  - Checkliste mit abhakbaren Punkten (Angaben/Belege für die Anzeige),
 *  - Textnotizen,
 *  - Freitext-Beschreibung (TODO LLM-Strukturierung),
 *  - Standorterfassung,
 *  - Button zum offiziellen Online-Portal.
 * Alle Eingaben werden lokal (Room) gespeichert – siehe CategoryViewModel.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryDetailScreen(
    onBack: () -> Unit,
    onOpenPortal: (String) -> Unit,   // bekommt die Kategorie-ID für den Portal-Screen
    viewModel: CategoryViewModel = viewModel()
) {
    val category = viewModel.category
    val state by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(category.titel) },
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()), // Screen ist scrollbar
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Checkliste: Diese Angaben und Belege sind für die Anzeige nützlich. " +
                        "Haken Sie ab, was Sie bereits notiert oder fotografiert haben.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Checkliste: ein Eintrag pro Punkt aus dem Katalog.
            Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Vorbereitung",
                        style = MaterialTheme.typography.titleMedium
                    )
                    category.checklistPunkte.forEachIndexed { index, punkt ->
                        ChecklistItemRow(
                            text = punkt,
                            checked = index in state.checked,
                            onToggle = { viewModel.toggleItem(index) }
                        )
                    }
                }
            }

            // Textnotizen – werden lokal gespeichert.
            OutlinedTextField(
                value = state.notes,
                onValueChange = { viewModel.onNotesChange(it) },
                label = { Text("Ihre Notizen (z. B. Kennzeichen, Zeugen)") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3
            )

            // Freitext-Beschreibung des Vorfalls.
            // TODO (Nice-to-have): Dieses Feld später per LLM-API in eine
            // strukturierte Vorfallbeschreibung umformulieren lassen.
            OutlinedTextField(
                value = state.freeText,
                onValueChange = { viewModel.onFreeTextChange(it) },
                label = { Text("Freitext-Beschreibung des Vorfalls") },
                placeholder = { Text("Beschreiben Sie hier in eigenen Worten, was passiert ist …") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 4
            )

            // Standorterfassung (Berechtigung + Koordinaten + Adresse).
            LocationCard()

            // Hinweis zum Speichern + Button zum offiziellen Portal.
            state.updatedAt?.let {
                Text(
                    text = "Entwurf lokal gespeichert am ${DateFormatter.format(it)}. " +
                            "Die Daten verlassen Ihr Gerät nicht.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Button(
                onClick = { onOpenPortal(category.id) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.OpenInNew, contentDescription = null)
                Text(
                    text = "Zur Online-Anzeige (offizielles Portal der Stadt)",
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
        }
    }
}
