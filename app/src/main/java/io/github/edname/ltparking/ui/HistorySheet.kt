package io.github.edname.ltparking.ui

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.edname.ltparking.R
import io.github.edname.ltparking.parking.EndReason
import io.github.edname.ltparking.parking.HistoryEntry
import io.github.edname.ltparking.tariff.Tariffs
import java.time.Instant
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

private val DATE = DateTimeFormatter.ofPattern("MM-dd")

private fun time(ms: Long) = ZonedDateTime.ofInstant(Instant.ofEpochMilli(ms), Tariffs.TIME_ZONE)

/** Finished parkings with the app's cost estimate and this month's total. */
@Composable
fun HistorySheet(history: List<HistoryEntry>, now: ZonedDateTime, onClear: () -> Unit) {
    val context = LocalContext.current
    var confirmClear by remember { mutableStateOf(false) }
    val thisMonth = history.filter { time(it.startedAtMillis).let { t -> t.year == now.year && t.month == now.month } }

    Column(Modifier.padding(horizontal = 24.dp).padding(bottom = 24.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.history_title), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            if (history.isNotEmpty()) TextButton(onClick = { confirmClear = true }) { Text(stringResource(R.string.history_clear)) }
        }
        if (history.isEmpty()) {
            Text(stringResource(R.string.history_empty), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(vertical = 24.dp))
            return@Column
        }
        Text(
            stringResource(R.string.history_month_total, money(thisMonth.sumOf { it.price ?: 0.0 }), thisMonth.size),
            style = MaterialTheme.typography.titleMedium,
        )
        Text(stringResource(R.string.history_estimate_note), style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(8.dp))
        LazyColumn {
            items(history) { e ->
                HorizontalDivider()
                HistoryRow(context, e)
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            text = { Text(stringResource(R.string.history_clear_confirm)) },
            confirmButton = { TextButton(onClick = { confirmClear = false; onClear() }) { Text(stringResource(R.string.history_clear)) } },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

@Composable
private fun HistoryRow(context: Context, e: HistoryEntry) {
    val start = time(e.startedAtMillis)
    val end = time(e.endedAtMillis)
    val minutes = (e.endedAtMillis - e.startedAtMillis) / 60_000
    Column(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ZoneDot(e.zone, 14)
            Text("${zoneName(context, e.zone)} · ${e.plate}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            Text(e.price?.let { "≈ " + money(it) } ?: "—", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(4.dp))
        Text(
            "${dayName(start.dayOfWeek)} ${start.format(DATE)} · ${hhmm(start)}–${hhmm(end)} · ${durationText(context, minutes)}",
            style = MaterialTheme.typography.bodyMedium,
        )
        Text(
            stringResource(
                when (e.reason) {
                    EndReason.STOPPED -> R.string.history_reason_stopped
                    EndReason.AUTO_STOP -> R.string.history_reason_auto
                    EndReason.PERIOD_ENDED -> R.string.history_reason_period
                    EndReason.STOPPED_ELSEWHERE -> R.string.history_reason_elsewhere
                }
            ) + if (e.alreadyRunning) " · " + stringResource(R.string.history_already_running) else "",
            style = MaterialTheme.typography.bodySmall,
        )
    }
}
