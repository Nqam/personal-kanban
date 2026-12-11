package com.personalkanban.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskDatePickerDialog(
    initialMillis: Long?,
    onDateSelected: (LocalDate) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    val state = rememberDatePickerState(
        initialSelectedDateMillis = DateTimeFormatters.localDateToUtcPickerMillis(
            initialMillis ?: System.currentTimeMillis()
        )
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                state.selectedDateMillis?.let { utcMillis ->
                    onDateSelected(DateTimeFormatters.utcPickerMillisToLocalDate(utcMillis))
                }
                onDismiss()
            }) {
                Text("Выбрать")
            }
        },
        dismissButton = {
            TextButton(onClick = {
                onClear()
                onDismiss()
            }) {
                Text("Без срока")
            }
        }
    ) {
        DatePicker(state = state)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskTimePickerDialog(
    initialMillis: Long?,
    hasTime: Boolean = false,
    onTimeSelected: (hour: Int, minute: Int) -> Unit,
    onClearTime: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val initialTime = if (hasTime && initialMillis != null) {
        Instant.ofEpochMilli(initialMillis).atZone(ZoneId.systemDefault()).toLocalTime()
    } else {
        LocalTime.of(9, 0)
    }
    val state = rememberTimePickerState(
        initialHour = initialTime.hour,
        initialMinute = initialTime.minute,
        is24Hour = true
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Время выполнения") },
        text = { TimePicker(state = state) },
        confirmButton = {
            TextButton(onClick = {
                onTimeSelected(state.hour, state.minute)
                onDismiss()
            }) {
                Text("Готово")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (onClearTime != null && hasTime) {
                    TextButton(onClick = {
                        onClearTime()
                        onDismiss()
                    }) {
                        Text("Без времени")
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Отмена")
                }
            }
        }
    )
}
