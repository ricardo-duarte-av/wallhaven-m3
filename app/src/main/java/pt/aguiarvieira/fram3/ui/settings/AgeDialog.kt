package pt.aguiarvieira.fram3.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DisplayMode
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import pt.aguiarvieira.fram3.R

/**
 * Asked before the first API key, which gives access to NSFW wallpapers. It doesn't say which age is
 * needed: knowing it would tell children what to answer.
 */
@Composable
fun AgeDialog(onAnswer: (LocalDate) -> Unit, onDismiss: () -> Unit) {
    val today = remember { LocalDate.now() }
    val birth = rememberDatePickerState(
        yearRange = FIRST_YEAR..today.year,
        initialDisplayMode = DisplayMode.Input,
        selectableDates = remember {
            object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) = !dateOf(utcTimeMillis).isAfter(today)
            }
        },
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            Button(
                onClick = { birth.selectedDateMillis?.let { onAnswer(dateOf(it)) } },
                enabled = birth.selectedDateMillis != null,
            ) { Text(stringResource(R.string.age_continue)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    ) {
        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
            Column(
                Modifier.padding(start = 24.dp, end = 24.dp, top = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    stringResource(R.string.age_title),
                    Modifier.semantics { heading() },
                    style = MaterialTheme.typography.headlineSmall,
                )
                Text(stringResource(R.string.age_body), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            // Finding a birthday in a calendar takes long, so it is typed.
            DatePicker(birth, title = null, headline = null, showModeToggle = false)
        }
    }
}

private fun dateOf(utcMillis: Long): LocalDate = Instant.ofEpochMilli(utcMillis).atZone(ZoneOffset.UTC).toLocalDate()

private const val FIRST_YEAR = 1900
