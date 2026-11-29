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
import de.owanzeige.app.util.DateFormatter
import de.owanzeige.app.viewmodel.WitnessViewModel

/**
 * Screen „Zeugendaten“: Hier trägt der Nutzer die Angaben zum Zeugen in
 * EINZELNE Felder ein – passend zu den Einzelfeldern auf der Seite
 * „Zeugendaten“ im offiziellen Online-Formular der Stadt.
 *
 * Alle Eingaben werden automatisch lokal auf dem Gerät gespeichert (Room) –
 * siehe WitnessViewModel. Die Daten verlassen das Gerät nicht; im Portal-Screen
 * kann jedes Feld einzeln kopiert und ins Formular eingefügt werden.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WitnessScreen(
    onBack: () -> Unit,
    viewModel: WitnessViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Zeugendaten") },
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
                text = "Tragen Sie hier die Zeugendaten ein. Jedes Feld entspricht einem " +
                        "Einzelfeld auf der Seite „Zeugendaten“ im Online-Formular der Stadt. " +
                        "Die Angaben werden nur lokal auf diesem Gerät gespeichert und können " +
                        "im Portal-Screen feldweise kopiert werden.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Angaben zum Zeugen",
                        style = MaterialTheme.typography.titleMedium
                    )

                    OutlinedTextField(
                        value = state.familienname,
                        onValueChange = { viewModel.onFamiliennameChange(it) },
                        label = { Text("Familienname") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = state.vorname,
                        onValueChange = { viewModel.onVornameChange(it) },
                        label = { Text("Vorname") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Alle Felder erlauben beliebige Zeichen (inkl. Umlaute und ß) –
                    // es gibt keine Zeicheneinschränkung, damit z. B. „Köln“ oder
                    // „Musterstraße“ problemlos eingetragen werden können.
                    OutlinedTextField(
                        value = state.geburtsdatum,
                        onValueChange = { viewModel.onGeburtsdatumChange(it) },
                        label = { Text("Geburtsdatum") },
                        placeholder = { Text("TT.MM.JJJJ") },
                        supportingText = { Text("Format: TT.MM.JJJJ") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = state.plz,
                        onValueChange = { viewModel.onPlzChange(it) },
                        label = { Text("PLZ") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = state.ort,
                        onValueChange = { viewModel.onOrtChange(it) },
                        label = { Text("Ort") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = state.strasseHausnummer,
                        onValueChange = { viewModel.onStrasseHausnummerChange(it) },
                        label = { Text("Straße und Hausnummer") },
                        placeholder = { Text("z. B. Musterstraße 12") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Hinweis zum Speichern.
            state.updatedAt?.let {
                Text(
                    text = "Lokal gespeichert am ${DateFormatter.format(it)}. " +
                            "Die Daten verlassen Ihr Gerät nicht.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
