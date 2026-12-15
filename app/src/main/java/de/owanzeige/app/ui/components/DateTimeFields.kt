package de.owanzeige.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Calendar

private val DATE_FORMATTER = DateTimeFormatter.ofPattern("dd.MM.yyyy")
private val DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")
private val DATE_PARSER = DateTimeFormatter.ofPattern("d.M.yyyy")
private val TIME_PARSER = DateTimeFormatter.ofPattern("H:mm")

/** Formatiert Millisekunden als Datum „TT.MM.JJJJ“. */
fun formatDate(millis: Long): String =
    Instant.ofEpochMilli(millis)
        .atZone(ZoneId.systemDefault())
        .toLocalDate()
        .format(DATE_FORMATTER)

/** Formatiert Millisekunden als Datum + Uhrzeit „TT.MM.JJJJ HH:MM“. */
fun formatDateTime(millis: Long): String =
    Instant.ofEpochMilli(millis)
        .atZone(ZoneId.systemDefault())
        .toLocalDateTime()
        .format(DATE_TIME_FORMATTER)

/**
 * Parst „TT.MM.JJJJ“ oder „TT.MM.JJJJ HH:MM“ zu Millisekunden seit 1970
 * (null, wenn der Text nicht parsebar ist – z. B. weil der Nutzer Freitext
 * wie einen Zeitraum eingegeben hat).
 */
fun parseDateTimeOrNull(text: String): Long? {
    val t = text.trim()
    if (t.isBlank()) return null
    return try {
        val datePart = t.substringBefore(' ')
        val timePart = t.substringAfter(' ', "")
        val date = LocalDate.parse(datePart, DATE_PARSER)
        val time = if (timePart.contains(':')) {
            LocalTime.parse(timePart, TIME_PARSER)
        } else {
            LocalTime.MIDNIGHT
        }
        LocalDateTime.of(date, time).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    } catch (_: Exception) {
        null
    }
}

/**
 * Datumsfeld mit Material-3-Date-Picker (kein Freitext). Der angezeigte Wert
 * bleibt ein String „TT.MM.JJJJ“ – nur das Eingeben erfolgt über den Picker.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatePickerField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showPicker by remember { mutableStateOf(false) }

    // Äußere Box mit clickable öffnet den Picker. Das TextField ist zusätzlich
    // enabled = false: Ein deaktiviertes Feld verbraucht keine Taps (kein Fokus-Handling),
    // dadurch landet jeder Tap zuverlässig im clickable – unabhängig vom Fokus-Zustand.
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clickable { showPicker = true }
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = {},          // read-only: Eingabe nur über den Picker
            readOnly = true,
            enabled = false,             // verbraucht keine Taps, siehe clickable oben
            colors = OutlinedTextFieldDefaults.colors(
                disabledTextColor = MaterialTheme.colorScheme.onSurface,
                disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                disabledBorderColor = MaterialTheme.colorScheme.outline,
                disabledContainerColor = Color.Transparent,
                disabledTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                disabledPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant
            ),
            label = { Text(label) },
            placeholder = { Text("TT.MM.JJJJ") },
            trailingIcon = { Icon(Icons.Filled.CalendarMonth, contentDescription = "Datum wählen") },
            textStyle = MaterialTheme.typography.bodySmall,
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
    }

    if (showPicker) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = parseDateTimeOrNull(value)
        )
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        state.selectedDateMillis?.let { onChange(formatDate(it)) }
                        showPicker = false
                    }
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) { Text("Abbrechen") }
            }
        ) {
            DatePicker(state = state)
        }
    }
}

/**
 * Datums-Uhrzeit-Feld mit Material-3-Date-Picker + Time-Picker (kein Freitext).
 * Der angezeigte Wert bleibt ein String „TT.MM.JJJJ HH:MM“.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateTimePickerField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var pendingDateMillis by remember { mutableStateOf<Long?>(null) }

    // Äußere Box mit clickable öffnet den Picker. Das TextField ist zusätzlich
    // enabled = false: Ein deaktiviertes Feld verbraucht keine Taps (kein Fokus-Handling),
    // dadurch landet jeder Tap zuverlässig im clickable – unabhängig vom Fokus-Zustand.
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clickable { showDatePicker = true }
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = {},          // read-only: Eingabe nur über die Picker
            readOnly = true,
            enabled = false,             // verbraucht keine Taps, siehe clickable oben
            colors = OutlinedTextFieldDefaults.colors(
                disabledTextColor = MaterialTheme.colorScheme.onSurface,
                disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                disabledBorderColor = MaterialTheme.colorScheme.outline,
                disabledContainerColor = Color.Transparent,
                disabledTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                disabledPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant
            ),
            label = { Text(label) },
            placeholder = { Text("TT.MM.JJJJ HH:MM") },
            trailingIcon = { Icon(Icons.Filled.AccessTime, contentDescription = "Datum und Uhrzeit wählen") },
            textStyle = MaterialTheme.typography.bodySmall,
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
    }

    if (showDatePicker) {
        val dateState = rememberDatePickerState(
            initialSelectedDateMillis = parseDateTimeOrNull(value)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDateMillis = dateState.selectedDateMillis
                        showDatePicker = false
                        showTimePicker = true   // danach Uhrzeit wählen
                    }
                ) { Text("Weiter") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Abbrechen") }
            }
        ) {
            DatePicker(state = dateState)
        }
    }

    if (showTimePicker) {
        val initialMillis = pendingDateMillis ?: parseDateTimeOrNull(value) ?: System.currentTimeMillis()
        val cal = Calendar.getInstance().apply { timeInMillis = initialMillis }
        val timeState = rememberTimePickerState(
            initialHour = cal[Calendar.HOUR_OF_DAY],
            initialMinute = cal[Calendar.MINUTE]
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val date = pendingDateMillis ?: initialMillis
                        val combined = Calendar.getInstance().apply {
                            timeInMillis = date
                            set(Calendar.HOUR_OF_DAY, timeState.hour)
                            set(Calendar.MINUTE, timeState.minute)
                            set(Calendar.SECOND, 0)
                        }
                        onChange(formatDateTime(combined.timeInMillis))
                        showTimePicker = false
                    }
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Abbrechen") }
            },
            text = { TimePicker(state = timeState) }
        )
    }
}
