package io.github.edname.ltparking.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import io.github.edname.ltparking.R
import io.github.edname.ltparking.parking.ParkingController
import io.github.edname.ltparking.parking.ParkingStore
import io.github.edname.ltparking.parking.Session
import io.github.edname.ltparking.parking.SmsSender
import io.github.edname.ltparking.parking.Confirmation
import io.github.edname.ltparking.parking.SmsStatus
import io.github.edname.ltparking.tariff.PaidState
import io.github.edname.ltparking.tariff.Tariffs
import io.github.edname.ltparking.tariff.ZoneColor
import io.github.edname.ltparking.zones.ZonePolygon
import io.github.edname.ltparking.zones.ZoneRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.ZonedDateTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen() {
    val context = LocalContext.current
    val store = remember { ParkingStore.get(context) }
    val repo = remember { ZoneRepository(context) }
    val scope = rememberCoroutineScope()
    val session by store.session.collectAsState()

    var zones by remember { mutableStateOf<ZoneRepository.Zones?>(null) }
    var loadError by remember { mutableStateOf(false) }
    var loadTick by remember { mutableIntStateOf(0) }
    var selected by remember { mutableStateOf<ZonePolygon?>(null) }
    var showZone by remember { mutableStateOf(false) }
    var showStart by remember { mutableStateOf(false) }
    // Zone under the user's position: only a default for Start, nothing opens by itself.
    var showHistory by remember { mutableStateOf(false) }
    var locationZone by remember { mutableStateOf<ZonePolygon?>(null) }
    var locationOn by remember { mutableStateOf(hasLocation(context)) }
    var recenter by remember { mutableIntStateOf(0) }
    var now by remember { mutableStateOf(ParkingController.now()) }

    LaunchedEffect(Unit) { while (true) { now = ParkingController.now(); delay(15_000) } }

    LaunchedEffect(loadTick) {
        loadError = false
        runCatching { repo.load() }.onSuccess { zones = it }.onFailure { loadError = true }
    }

    val locationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { r ->
        if (r.values.any { it }) { locationOn = true; recenter++ }
    }

    Box(Modifier.fillMaxSize()) {
        ZoneMap(
            geojson = zones?.geojson,
            selectedObjectId = selected?.objectId,
            locationEnabled = locationOn,
            recenter = recenter,
            onTap = { lat, lon ->
                val hit = zones?.index?.find(lat, lon)
                selected = hit
                showZone = hit != null
            },
            onLocation = { loc ->
                if (loc != null) locationZone = zones?.index?.find(loc.latitude, loc.longitude)
            },
            modifier = Modifier.fillMaxSize(),
        )

        if (zones == null || loadError) {
            Card(Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(12.dp)) {
                Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(if (loadError) R.string.zones_error else R.string.zones_loading))
                    if (loadError) TextButton(onClick = { loadTick++ }) { Text(stringResource(R.string.retry)) }
                }
            }
        }

        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding().padding(16.dp),
            horizontalAlignment = Alignment.End,
        ) {
            SmallFloatingActionButton(onClick = { showHistory = true }) {
                Icon(Icons.Filled.DateRange, stringResource(R.string.history_title))
            }
            Spacer(Modifier.height(8.dp))
            FloatingActionButton(onClick = {
                if (locationOn) recenter++
                else locationLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
            }) { Icon(Icons.Filled.LocationOn, stringResource(R.string.my_location)) }
            Spacer(Modifier.height(12.dp))
            val s = session
            if (s != null) ActiveParkingCard(s, now)
            else Button(
                onClick = { showStart = true },
                modifier = Modifier.fillMaxWidth().height(64.dp),
                shape = RoundedCornerShape(32.dp),
            ) {
                Icon(Icons.Filled.KeyboardArrowUp, null, Modifier.size(32.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.start), fontSize = 22.sp, fontWeight = FontWeight.Bold)
            }
        }
    }

    val zone = selected
    if (showZone && zone != null) {
        ModalBottomSheet(onDismissRequest = { showZone = false }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
            ZoneCard(zone.zone, now, canStart = session == null) { showZone = false; showStart = true }
        }
    }

    if (showHistory) {
        val history by store.history.collectAsState()
        ModalBottomSheet(onDismissRequest = { showHistory = false }) {
            HistorySheet(history, now) { store.clearHistory() }
        }
    }

    if (showStart) {
        ModalBottomSheet(onDismissRequest = { showStart = false }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
            StartSheet((zone ?: locationZone)?.zone, store, now) { color, plate, minutes ->
                ParkingController.start(context, color, plate, minutes)
                showStart = false
            }
        }
    }
}

private fun hasLocation(context: android.content.Context) =
    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

@Composable
internal fun ZoneDot(zone: ZoneColor, size: Int = 20) {
    Box(Modifier.size(size.dp).background(Color(zone.argb), CircleShape))
}

@Composable
private fun ZoneCard(zone: ZoneColor, now: ZonedDateTime, canStart: Boolean, onStart: () -> Unit) {
    val context = LocalContext.current
    val tariff = Tariffs.of(zone)
    Column(Modifier.padding(horizontal = 24.dp).padding(bottom = 32.dp).verticalScroll(rememberScrollState())) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ZoneDot(zone, 28)
            Spacer(Modifier.width(12.dp))
            Text(zoneName(context, zone), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            zone.smsCode?.let { Text(stringResource(R.string.sms_code, it), style = MaterialTheme.typography.titleMedium) }
        }
        Spacer(Modifier.height(16.dp))
        if (tariff == null) {
            Text(stringResource(R.string.lot_no_sms), style = MaterialTheme.typography.bodyLarge)
            return@Column
        }
        val state = tariff.state(now)
        val paid = state !is PaidState.FreeUntil
        Text(
            stateText(context, state, now),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = if (paid) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary,
        )
        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.schedule), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(4.dp))
        DayOfWeek.entries.forEach { day ->
            val today = day == now.dayOfWeek
            Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                Text(dayName(day), Modifier.width(64.dp), fontWeight = if (today) FontWeight.Bold else FontWeight.Normal)
                Text(
                    hoursOn(tariff, day) ?: stringResource(R.string.free_all_day),
                    fontWeight = if (today) FontWeight.Bold else FontWeight.Normal,
                    color = if (hoursOn(tariff, day) == null) MaterialTheme.colorScheme.secondary else Color.Unspecified,
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.prices), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(4.dp))
        if (tariff.firstHourPrice != tariff.laterHourPrice) {
            Text(stringResource(R.string.price_first_hour, money(tariff.firstHourPrice)))
            Text(stringResource(R.string.price_later_hours, money(tariff.laterHourPrice)))
        } else {
            Text(stringResource(R.string.price_per_hour, money(tariff.firstHourPrice)))
        }
        Text(stringResource(R.string.price_step, money(tariff.firstHourStepPrice), tariff.stepMinutes))
        if (zone == ZoneColor.BLUE) Text(stringResource(R.string.blue_ev_note), style = MaterialTheme.typography.bodySmall)
        if (zone == ZoneColor.YELLOW) Text(stringResource(R.string.lakes_note), style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.tariff_source, Tariffs.CHECKED), style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(16.dp))
        Button(onClick = onStart, enabled = paid && canStart, modifier = Modifier.fillMaxWidth().height(56.dp)) {
            Text(if (paid) stringResource(R.string.start_here) else stateText(context, state, now))
        }
    }
}

private val DURATIONS = listOf(30L, 60L, 120L)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StartSheet(
    zone: ZoneColor?,
    store: ParkingStore,
    now: ZonedDateTime,
    onStart: (ZoneColor, String, Long) -> Unit,
) {
    val context = LocalContext.current
    val plates by store.plates.collectAsState()
    var plate by remember { mutableStateOf(plates.firstOrNull() ?: "") }
    var minutes by remember { mutableLongStateOf(60L) }
    var custom by remember { mutableStateOf(false) }
    var pickTime by remember { mutableStateOf(false) }
    var askExact by remember { mutableStateOf(false) }
    var smsDenied by remember { mutableStateOf(false) }

    val normalized = ParkingStore.normalizePlate(plate)
    val plan = zone?.let { ParkingController.plan(it, minutes, now) }
    val tariff = zone?.let { Tariffs.of(it) }

    fun go() {
        if (zone != null) onStart(zone, normalized, minutes)
    }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { r ->
        if (r[Manifest.permission.SEND_SMS] == true) {
            if (ParkingController.canScheduleExact(context)) go() else askExact = true
        } else smsDenied = true
    }

    Column(Modifier.padding(horizontal = 24.dp).padding(bottom = 32.dp).verticalScroll(rememberScrollState())) {
        Text(stringResource(R.string.start_title), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(16.dp))

        // Zone
        if (zone == null) {
            Text(stringResource(R.string.pick_zone_first), style = MaterialTheme.typography.bodyLarge)
            return@Column
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            ZoneDot(zone)
            Spacer(Modifier.width(8.dp))
            Text(zoneName(context, zone), style = MaterialTheme.typography.titleMedium)
        }
        if (tariff == null) {
            Spacer(Modifier.height(8.dp)); Text(stringResource(R.string.lot_no_sms)); return@Column
        }
        val state = tariff.state(now)
        Text(stateText(context, state, now), style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(16.dp))

        // Car
        Text(stringResource(R.string.car_plate), style = MaterialTheme.typography.titleMedium)
        if (plates.isNotEmpty()) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            plates.forEach { p -> FilterChip(selected = normalized == p, onClick = { plate = p }, label = { Text(p) }) }
        }
        OutlinedTextField(
            value = plate,
            onValueChange = { plate = it.uppercase().take(10) },
            placeholder = { Text("ABC123") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(16.dp))

        // Duration
        Text(stringResource(R.string.duration), style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DURATIONS.forEach { d ->
                FilterChip(selected = !custom && minutes == d, onClick = { custom = false; minutes = d }, label = { Text(durationText(context, d)) })
            }
            FilterChip(
                selected = custom,
                onClick = { pickTime = true },
                label = { Text(if (custom) durationText(context, minutes) else stringResource(R.string.custom)) },
            )
        }
        Spacer(Modifier.height(16.dp))

        // Summary
        if (plan == null) {
            Text(stringResource(R.string.cannot_start_free), color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold)
        } else {
            Text(stringResource(R.string.summary_until, hhmm(plan.endsAt), money(plan.price)), style = MaterialTheme.typography.titleMedium)
            Text(
                if (plan.stopAt != null) stringResource(R.string.summary_auto_stop)
                else stringResource(R.string.summary_ends_itself, hhmm(plan.endsAt)),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        Spacer(Modifier.height(8.dp))
        val preview = SmsSender.startText(zone.smsCode ?: "?", normalized.ifEmpty { "ABC123" })
        Text(stringResource(R.string.sms_preview, preview, SmsSender.NUMBER), style = MaterialTheme.typography.bodySmall)
        Text(stringResource(R.string.operator_fee_note), style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(16.dp))

        Button(
            onClick = {
                val perms = buildList {
                    add(Manifest.permission.SEND_SMS)
                    add(Manifest.permission.RECEIVE_SMS)
                    if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
                }
                val missing = perms.filter { ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED }
                when {
                    missing.isNotEmpty() -> permLauncher.launch(missing.toTypedArray())
                    !ParkingController.canScheduleExact(context) -> askExact = true
                    else -> go()
                }
            },
            enabled = plan != null && ParkingStore.isValidPlate(normalized),
            modifier = Modifier.fillMaxWidth().height(56.dp),
        ) { Text(stringResource(R.string.start_send_sms), fontSize = 18.sp) }
    }

    if (pickTime) {
        val end = now.plusMinutes(minutes)
        val tp = rememberTimePickerState(initialHour = end.hour, initialMinute = end.minute, is24Hour = true)
        AlertDialog(
            onDismissRequest = { pickTime = false },
            title = { Text(stringResource(R.string.pick_end_time)) },
            text = { TimePicker(tp) },
            confirmButton = {
                TextButton(onClick = {
                    var target = now.withHour(tp.hour).withMinute(tp.minute).withSecond(0).withNano(0)
                    if (!target.isAfter(now)) target = target.plusDays(1)
                    minutes = Duration.between(now.withSecond(0).withNano(0), target).toMinutes().coerceAtLeast(1)
                    custom = true
                    pickTime = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { pickTime = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }

    if (askExact) {
        AlertDialog(
            onDismissRequest = { askExact = false },
            title = { Text(stringResource(R.string.exact_title)) },
            text = { Text(stringResource(R.string.exact_text)) },
            confirmButton = {
                TextButton(onClick = {
                    askExact = false
                    if (Build.VERSION.SDK_INT >= 31) context.startActivity(
                        Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}"))
                    )
                }) { Text(stringResource(R.string.open_settings)) }
            },
            dismissButton = { TextButton(onClick = { askExact = false; go() }) { Text(stringResource(R.string.start_anyway)) } },
        )
    }

    if (smsDenied) {
        // Sideloaded apps (installed from a browser) get "restricted settings" on Android 13+:
        // SEND_SMS can only be allowed from the app info screen, so lead the user there.
        AlertDialog(
            onDismissRequest = { smsDenied = false },
            title = { Text(stringResource(R.string.sms_denied_title)) },
            text = { Text(stringResource(R.string.sms_denied)) },
            confirmButton = {
                TextButton(onClick = {
                    smsDenied = false
                    context.startActivity(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }) { Text(stringResource(R.string.open_app_info)) }
            },
            dismissButton = { TextButton(onClick = { smsDenied = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

@Composable
private fun ActiveParkingCard(s: Session, now: ZonedDateTime) {
    val context = LocalContext.current
    var confirmStop by remember { mutableStateOf(false) }
    val end = ZonedDateTime.ofInstant(Instant.ofEpochMilli(s.endsAtMillis), Tariffs.TIME_ZONE)
    val left = Duration.between(now, end).toMinutes().coerceAtLeast(0)
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ZoneDot(s.zone)
                Spacer(Modifier.width(8.dp))
                Text("${zoneName(context, s.zone)} · ${s.plate}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                stringResource(R.string.active_until, hhmm(end), durationText(context, left)),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
            Text(
                if (s.stopAtMillis != null) stringResource(R.string.summary_auto_stop)
                else stringResource(R.string.summary_ends_itself, hhmm(end)),
                style = MaterialTheme.typography.bodyMedium,
            )
            val readsReplies = ContextCompat.checkSelfPermission(context, Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED
            Text(
                when (s.startSms) {
                    SmsStatus.SENDING -> stringResource(R.string.sms_sending)
                    SmsStatus.FAILED -> stringResource(R.string.sms_failed)
                    SmsStatus.SENT -> when {
                        s.confirmation == Confirmation.CONFIRMED -> stringResource(R.string.sms_confirmed)
                        s.confirmation == Confirmation.ALREADY_RUNNING -> stringResource(R.string.sms_already_running, hhmm(end))
                        readsReplies -> stringResource(R.string.sms_waiting_reply)
                        else -> stringResource(R.string.sms_sent)
                    }
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (s.confirmation == Confirmation.CONFIRMED) Color(0xFF1B8A3A) else Color.Unspecified,
            )
            s.unknownReply?.let {
                Text(
                    stringResource(R.string.service_reply, SmsSender.NUMBER, it),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { ParkingController.extend(context, 30) }) { Text("+30 min") }
                OutlinedButton(onClick = { ParkingController.extend(context, 60) }) { Text("+1 h") }
                Spacer(Modifier.weight(1f))
                Button(
                    onClick = { confirmStop = true },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) { Text(stringResource(R.string.action_stop_now)) }
            }
        }
    }
    if (confirmStop) {
        AlertDialog(
            onDismissRequest = { confirmStop = false },
            text = { Text(stringResource(R.string.confirm_stop)) },
            confirmButton = { TextButton(onClick = { confirmStop = false; ParkingController.stop(context) }) { Text(stringResource(R.string.action_stop_now)) } },
            dismissButton = { TextButton(onClick = { confirmStop = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}
