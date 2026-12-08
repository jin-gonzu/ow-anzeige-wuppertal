package de.owanzeige.app.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import de.owanzeige.app.data.TatbestandCatalog
import de.owanzeige.app.viewmodel.TatDataViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Karte „Foto aufnehmen oder auswählen“ auf dem Kategorie-Detail-Screen:
 *  - Foto per Kamera-App schießen (ACTION_IMAGE_CAPTURE, Datei im app-privaten
 *    Dauerspeicher unter filesDir/tat_photos – überlebt auch Cache-Bereinigungen),
 *  - ODER mehrere vorhandene Bilder aus der Galerie auswählen (Photo Picker,
 *    keine Berechtigung nötig; jedes Bild wird in den app-privaten Dauerspeicher
 *    kopiert),
 *  - jedes Foto wird automatisch so komprimiert, dass es später über das
 *    Stadt-Formular hochgeladen werden kann (dort gilt: max. 5 MB pro Bild),
 *  - das erste Foto wird lokal per ML Kit OCR ausgelesen und die Farbe aus den
 *    Pixeln geschätzt (alles on-device – die Fotos verlassen das Gerät nicht),
 *  - erkannte Tat-/Fahrzeugdaten werden heuristisch in editierbare Felder übernommen.
 *
 * Ein Vorgang kann mehrere Fotos haben; jedes kann einzeln wieder gelöscht
 * werden. Die Erkennung ist best-effort: Der Nutzer prüft und korrigiert die
 * Felder, bevor sie im Portal-Screen kopiert/übernommen werden.
 */
@Composable
fun PhotoCaptureCard(
    categoryId: String,
    viewModel: TatDataViewModel = viewModel()
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsState()
    val photos by viewModel.photos.collectAsState()

    /** Maximale Anzahl Bilder pro Mehrfachauswahl (der Picker erlaubt max. 5). */
    val maxPickItems = 5

    // Uri für das nächste Kamera-Foto (app-privater Dauerspeicher + FileProvider).
    var photoUri by remember { mutableStateOf<Uri?>(null) }
    val takePicture = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            photoUri?.let { viewModel.onPhotoTaken(it) }
        } else {
            // Abbruch: Die vor dem Start angelegte (leere) Datei wieder
            // entfernen, sonst sammeln sich verwaiste Dateien im Dauerspeicher.
            photoUri?.path?.let { path -> File(path).delete() }
        }
    }

    // Photo Picker mit MEHRFACHAUSWAHL (Android-System-Galerie; braucht keine
    // Storage-Berechtigung und respektiert die private Foto-Auswahl des Nutzers).
    val pickImages = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(maxItems = maxPickItems)
    ) { uris ->
        if (uris.isNotEmpty()) {
            // Jedes Bild aus der Galerie wird in den app-privaten Dauerspeicher
            // kopiert, damit es unabhängig von der Galerie dauerhaft verfügbar ist.
            viewModel.onPhotosPicked(uris)
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Foto aufnehmen oder auswählen (Tat-/Fahrzeugdaten)",
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = "Fotografieren Sie das Fahrzeug oder wählen Sie ein oder mehrere " +
                        "vorhandene Bilder aus der Galerie (max. $maxPickItems pro Auswahl, " +
                        "wiederholbar). Der Text des ersten Fotos wird lokal auf dem Gerät per " +
                        "OCR erkannt (Kennzeichen, Hersteller), die Farbe aus den Bildpixeln " +
                        "geschätzt; Adresse und Zeitpunkt der Tat kommen aus den Foto-" +
                        "Metadaten (GPS, Aufnahmezeit). Jedes Foto wird automatisch unter " +
                        "5 MB komprimiert, damit der Upload im Stadt-Formular möglich ist. " +
                        "Bitte danach prüfen und korrigieren. Die Fotos bleiben dauerhaft " +
                        "in der App gespeichert.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Button(
                onClick = {
                    // Dauerspeicher statt Cache: Das Foto muss später hochgeladen
                    // werden können und darf nicht vom System gelöscht werden.
                    val dir = File(context.filesDir, "tat_photos").apply { mkdirs() }
                    val file = File.createTempFile("tat_", ".jpg", dir)
                    val uri = FileProvider.getUriForFile(
                        context,
                        "de.owanzeige.app.fileprovider",
                        file
                    )
                    photoUri = uri
                    takePicture.launch(uri)
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.PhotoCamera, contentDescription = null)
                Text(
                    text = if (state.photoFileName.isBlank()) "Foto aufnehmen" else "Neues Foto aufnehmen",
                    modifier = Modifier.padding(start = 8.dp)
                )
            }

            // Galerie-Auswahl mit Mehrfachauswahl: Das Original bleibt in der
            // Galerie, die Kopien liegen im app-privaten Dauerspeicher
            // (Datenschutz: alles bleibt lokal).
            OutlinedButton(
                onClick = {
                    pickImages.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.PhotoLibrary, contentDescription = null)
                Text(
                    text = "Bilder aus der Galerie auswählen (mehrere möglich)",
                    modifier = Modifier.padding(start = 8.dp)
                )
            }

            // Vorschau aller gespeicherten Fotos des Vorgangs – jedes Foto kann
            // einzeln gelöscht werden. Das erste Foto ist das Hauptfoto, auf
            // dessen Basis OCR und Farbschätzung laufen.
            if (photos.isNotEmpty()) {
                Text(
                    text = "${photos.size} Foto(s) gespeichert – das erste dient der Erkennung:",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(photos, key = { it.id }) { photo ->
                        val file = remember(photo.fileName) {
                            viewModel.photoFileFor(photo.fileName)
                        }
                        file?.let {
                            // Dekodierung bewusst NICHT in remember während der
                            // Komposition: Datei-I/O + Bitmap-Decode auf dem
                            // UI-Thread würde bei mehreren großen Kamera-Fotos
                            // die Liste sichtbar ruckeln lassen (bis zum ANR).
                            // produceState + Dispatchers.IO laden asynchron;
                            // bis dahin bleibt der Platz schlicht leer.
                            // awaitDispose + recycle: Sobald das Foto aus der
                            // Komposition fällt (gescrollt/gelöscht), wird das
                            // Bitmap recycelt statt auf die GC zu warten – bei
                            // mehreren großen Vorschau-Bitmaps Relevantes für
                            // den Speicherdruck.
                            val preview by produceState<Bitmap?>(initialValue = null, file) {
                                val bmp = withContext(Dispatchers.IO) {
                                    decodeScaledBitmap(file, maxDim = 512)
                                }
                                if (bmp == null) return@produceState
                                try {
                                    value = bmp
                                    awaitDispose { }
                                } finally {
                                    bmp.recycle()
                                }
                            }
                            preview?.let { bmp ->
                                Box {
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = "Gespeichertes Tat-Foto ${photo.fileName}",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(width = 140.dp, height = 100.dp)
                                    )
                                    // Löschen-Button oben rechts über dem Thumbnail.
                                    IconButton(
                                        onClick = { viewModel.deletePhoto(photo) },
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .size(32.dp)
                                    ) {
                                        Icon(
                                            Icons.Filled.Close,
                                            contentDescription = "Foto ${photo.fileName} löschen",
                                            tint = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (state.status.isNotBlank()) {
                Text(
                    text = state.status,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            // Editierbare Felder mit den erkannten Werten.
            TatField("Adresse der Tat (Straße/Hausnr.)", state.adresse, viewModel::onAdresseChange)
            // Datumsfeld als DateTime-Picker (kein Freitext). Tatzeit wird mit der
            // Foto-Aufnahmezeit vorbefüllt und ist danach änderbar:
            DateTimePickerField("Tatzeit (Feststellung)", state.tatzeit, viewModel::onTatzeitChange)
            // Fahrzeugart als Dropdown:
            FahrzeugArtDropdown(state.fahrzeugArt, viewModel::onFahrzeugArtChange)
            TatField("Fahrzeughersteller", state.hersteller, viewModel::onHerstellerChange)
            TatField("Farbe", state.farbe, viewModel::onFarbeChange)
            TatField("Kennzeichen", state.kennzeichen, viewModel::onKennzeichenChange)
            // Tatbestand: Katalog-Vorschläge (Dropdown) – Auswahl übernimmt einen
            // Formulierungsvorschlag ins darunterliegende, weiterhin editierbare Feld.
            TatbestandDropdown(
                categoryId = categoryId,
                onSelect = { viewModel.onTatbestandChange(it) }
            )
            TatField("Tatbestand", state.tatbestand, viewModel::onTatbestandChange, minLines = 2)
        }
    }
}

/**
 * Dekodiert ein Foto speicherschonend für die Vorschau: Erst werden nur die
 * Bildmaße gelesen (inJustDecodeBounds), dann wird die eigentliche Dekodierung
 * per inSampleSize so verkleinert, dass die längste Seite maxDim Pixel nicht
 * überschreitet. Verhindert Out-of-Memory bei großen Kamera-Fotos.
 *
 * @param file   die Bilddatei im app-privaten Dauerspeicher
 * @param maxDim maximale Kantenlänge der dekodierten Vorschau in Pixeln
 * @return skaliertes Bitmap oder null, falls die Datei nicht lesbar ist
 */
private fun decodeScaledBitmap(file: File, maxDim: Int): Bitmap? {
    if (!file.exists()) return null
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.absolutePath, bounds)
    var sample = 1
    while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) {
        sample *= 2
    }
    return BitmapFactory.decodeFile(
        file.absolutePath,
        BitmapFactory.Options().apply { inSampleSize = sample }
    )
}

/**
 * Filterbare Kombi-Box mit Tatbestand-Vorschlägen aus dem Katalog
 * (TatbestandCatalog): Der Nutzer kann tippen (z. B. „Halteverbot“, „Zebrastreifen“)
 * und die Liste filtert live auf passende Einträge (Titel/Beschreibung/Keywords).
 * Auswahl übernimmt den Formulierungsvorschlag; der eigene Text kann ebenfalls
 * übernommen werden.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TatbestandDropdown(
    categoryId: String,
    onSelect: (String) -> Unit
) {
    val eintraege = TatbestandCatalog.forCategory(categoryId)
    if (eintraege.isEmpty()) return
    var query by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }

    // Live-Filter: Eingabe matcht Titel, Beschreibung oder Keywords.
    val filtered = if (query.isBlank()) {
        eintraege
    } else {
        eintraege.filter { e ->
            e.titel.contains(query, ignoreCase = true) ||
                    e.beschreibung.contains(query, ignoreCase = true) ||
                    e.keywords.any { it.contains(query, ignoreCase = true) }
        }
    }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it }
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = {
                query = it
                expanded = true   // beim Tippen aufklappen
            },
            label = { Text("Tatbestand-Vorschlag (Katalog)") },
            placeholder = { Text("z. B. Halteverbot, Zebrastreifen …") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            textStyle = MaterialTheme.typography.bodySmall,
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(MenuAnchorType.PrimaryEditable)
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            filtered.forEach { eintrag ->
                DropdownMenuItem(
                    text = {
                        Column {
                            Text(
                                text = if (eintrag.tbNr.isNotBlank()) {
                                    "${eintrag.titel} (TBNR ${eintrag.tbNr})"
                                } else {
                                    eintrag.titel
                                },
                                style = MaterialTheme.typography.bodySmall
                            )
                            if (eintrag.sanktion.isNotBlank()) {
                                Text(
                                    text = "Sanktion: ${eintrag.sanktion}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (eintrag.erklaerung.isNotBlank()) {
                                Text(
                                    text = eintrag.erklaerung,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    onClick = {
                        onSelect(eintrag.vorschlagsText)
                        query = eintrag.titel
                        expanded = false
                    }
                )
            }
            // Eigener Text: wenn nichts passt, kann die Eingabe direkt übernommen werden.
            if (query.isNotBlank() && filtered.isEmpty()) {
                DropdownMenuItem(
                    text = { Text("„${query}“ als eigenen Text übernehmen") },
                    onClick = {
                        onSelect(query)
                        expanded = false
                    }
                )
            }
            if (filtered.isEmpty() && query.isBlank()) {
                DropdownMenuItem(
                    text = { Text("Keine Vorschläge") },
                    onClick = { }
                )
            }
        }
    }
}

/** Dropdown für die Fahrzeugart (statt Freitext). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FahrzeugArtDropdown(
    value: String,
    onChange: (String) -> Unit
) {
    val arten = listOf(
        "PKW", "LKW", "Motorrad", "Motorroller", "Fahrrad",
        "E-Scooter", "Bus", "Anhänger", "Sonstiges"
    )
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it }
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            readOnly = true,
            label = { Text("Fahrzeugart") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            textStyle = MaterialTheme.typography.bodySmall,
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            arten.forEach { art ->
                DropdownMenuItem(
                    text = { Text(art) },
                    onClick = {
                        onChange(art)
                        expanded = false
                    }
                )
            }
        }
    }
}

/** Ein kompaktes, editierbares Textfeld für ein erkanntes Tat-Feld. */
@Composable
private fun TatField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    minLines: Int = 1
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        textStyle = MaterialTheme.typography.bodySmall,
        singleLine = minLines == 1,
        minLines = minLines,
        modifier = Modifier.fillMaxWidth()
    )
}
