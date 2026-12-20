package io.github.edname.ltparking.parking

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import io.github.edname.ltparking.tariff.Plan
import io.github.edname.ltparking.tariff.Tariffs
import io.github.edname.ltparking.tariff.ZoneColor
import java.time.Instant
import java.time.ZonedDateTime

/** Starts, extends and stops parking orders and keeps the alarms in step with the stored session. */
object ParkingController {
    const val ACTION_STOP = "io.github.edname.ltparking.STOP"
    const val ACTION_STOP_NOW = "io.github.edname.ltparking.STOP_NOW"
    const val ACTION_STOP_RETRY = "io.github.edname.ltparking.STOP_RETRY"
    const val ACTION_ENDED = "io.github.edname.ltparking.ENDED"
    const val ACTION_REMIND = "io.github.edname.ltparking.REMIND"
    const val ACTION_EXTEND = "io.github.edname.ltparking.EXTEND"
    const val ACTION_REFRESH = "io.github.edname.ltparking.REFRESH"
    const val EXTRA_MINUTES = "minutes"

    private const val RETRY_DELAY_MS = 30_000L

    fun now(): ZonedDateTime = ZonedDateTime.now(Tariffs.TIME_ZONE)

    private fun millis(t: ZonedDateTime) = t.toInstant().toEpochMilli()
    private fun time(ms: Long) = ZonedDateTime.ofInstant(Instant.ofEpochMilli(ms), Tariffs.TIME_ZONE)

    /** Plans a parking of [minutes] in [zone] now, or null if the zone is free now / has no SMS code. */
    fun plan(zone: ZoneColor, minutes: Long, at: ZonedDateTime = now()): Plan? {
        if (zone.smsCode == null) return null
        return Tariffs.of(zone)?.let { Tariffs.plan(it, at, minutes) }
    }

    /** Sends the Start SMS and schedules the automatic Stop. Returns false if the zone is free now. */
    fun start(context: Context, zone: ZoneColor, plate: String, minutes: Long): Boolean {
        val code = zone.smsCode ?: return false
        val start = now()
        val plan = plan(zone, minutes, start) ?: return false
        val store = ParkingStore.get(context)
        val session = Session(
            zone = zone,
            plate = plate,
            startedAtMillis = millis(start),
            endsAtMillis = millis(plan.endsAt),
            stopAtMillis = plan.stopAt?.let(::millis),
            startSms = SmsStatus.SENDING,
        )
        store.rememberPlate(plate)
        store.setSession(session)
        scheduleAlarms(context, session)
        Notifications.showActive(context, session)
        SmsSender.send(context, SmsSender.startText(code, plate), SmsSender.KIND_START)
        return true
    }

    /** Moves the end of the active order by [minutes] (no SMS needed: the order runs until Stop). */
    fun extend(context: Context, minutes: Long) {
        val store = ParkingStore.get(context)
        val s = store.session.value ?: return
        val tariff = Tariffs.of(s.zone) ?: return
        val from = maxOf(s.endsAtMillis, millis(now()))
        val plan = Tariffs.planUntil(tariff, now(), time(from).plusMinutes(minutes)) ?: return
        val updated = s.copy(endsAtMillis = millis(plan.endsAt), stopAtMillis = plan.stopAt?.let(::millis))
        store.setSession(updated)
        scheduleAlarms(context, updated)
        Notifications.showActive(context, updated)
    }

    /** Ends the session and writes it to the history. */
    private fun finish(context: Context, endedAtMillis: Long, reason: EndReason) {
        val store = ParkingStore.get(context)
        cancelAlarms(context)
        store.session.value?.let { store.addHistory(HistoryEntry.of(it, endedAtMillis, reason)) }
        store.setSession(null)
    }

    /** Sends Stop now and clears the session. */
    fun stop(context: Context, reason: EndReason = EndReason.STOPPED) {
        finish(context, System.currentTimeMillis(), reason)
        Notifications.cancelActive(context)
        SmsSender.send(context, SmsSender.STOP_TEXT, SmsSender.KIND_STOP)
    }

    /** The paid period ended: the order ended by itself, nothing to send. */
    fun ended(context: Context) {
        val s = ParkingStore.get(context).session.value
        finish(context, s?.endsAtMillis ?: System.currentTimeMillis(), EndReason.PERIOD_ENDED)
        Notifications.cancelActive(context)
        Notifications.alert(context, Notifications.Alert.ENDED)
    }

    /**
     * 1332 says this car already had an order (started outside the app). The service keeps that
     * order until Stop, so make sure the app sends Stop even where it planned to let it end.
     */
    fun adoptRunning(context: Context) {
        val store = ParkingStore.get(context)
        val s = store.session.value ?: return
        val updated = s.copy(confirmation = Confirmation.ALREADY_RUNNING, stopAtMillis = s.stopAtMillis ?: s.endsAtMillis)
        store.setSession(updated)
        scheduleAlarms(context, updated)
        Notifications.showActive(context, updated)
        Notifications.alert(context, Notifications.Alert.ALREADY_RUNNING, hhmm(updated.stopAtMillis!!))
    }

    /** 1332 confirmed a Stop that the app did not send (for example from the SMS app). */
    fun stoppedElsewhere(context: Context, stoppedAtMillis: Long) {
        finish(context, stoppedAtMillis, EndReason.STOPPED_ELSEWHERE)
        Notifications.cancelActive(context)
        Notifications.alert(context, Notifications.Alert.STOPPED_ELSEWHERE)
    }

    private fun hhmm(ms: Long) = Notifications.hhmm(ms)

    fun scheduleStopRetry(context: Context, attempt: Int) {
        val pi = alarmIntent(context, ACTION_STOP_RETRY, attempt)
        setAlarm(context, System.currentTimeMillis() + RETRY_DELAY_MS, pi)
    }

    /** Re-creates the alarms for the stored session (after boot or a permission change). */
    fun restore(context: Context) {
        val s = ParkingStore.get(context).session.value ?: return
        val due = s.stopAtMillis ?: s.endsAtMillis
        if (due <= System.currentTimeMillis()) {
            if (s.stopAtMillis != null) stop(context, EndReason.AUTO_STOP) else ended(context)
        } else {
            scheduleAlarms(context, s)
            Notifications.showActive(context, s)
        }
    }

    fun canScheduleExact(context: Context): Boolean =
        Build.VERSION.SDK_INT < 31 || context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

    private fun scheduleAlarms(context: Context, s: Session) {
        cancelAlarms(context)
        if (s.stopAtMillis != null) setAlarm(context, s.stopAtMillis, alarmIntent(context, ACTION_STOP))
        else setAlarm(context, s.endsAtMillis, alarmIntent(context, ACTION_ENDED))
        val remindMin = ParkingStore.get(context).reminderMinutes
        val remindAt = s.endsAtMillis - remindMin * 60_000L
        if (remindMin > 0 && remindAt > System.currentTimeMillis()) setAlarm(context, remindAt, alarmIntent(context, ACTION_REMIND))
    }

    /**
     * Redraws the notification when the cost goes up. Not a wake-up alarm: while the screen is
     * off nobody sees it, and it is delivered as soon as the phone wakes.
     */
    fun scheduleRefresh(context: Context, atMillis: Long?) {
        val am = context.getSystemService(AlarmManager::class.java)
        val pi = alarmIntent(context, ACTION_REFRESH)
        if (atMillis == null) { am.cancel(pi); return }
        if (canScheduleExact(context)) am.setExact(AlarmManager.RTC, atMillis, pi)
        else am.set(AlarmManager.RTC, atMillis, pi)
    }

    fun cancelAlarms(context: Context) {
        val am = context.getSystemService(AlarmManager::class.java)
        listOf(ACTION_STOP, ACTION_ENDED, ACTION_REMIND, ACTION_REFRESH).forEach { am.cancel(alarmIntent(context, it)) }
    }

    private fun setAlarm(context: Context, atMillis: Long, pi: PendingIntent) {
        val am = context.getSystemService(AlarmManager::class.java)
        if (canScheduleExact(context)) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, pi)
        else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, pi)
    }

    private fun alarmIntent(context: Context, action: String, attempt: Int = 0): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            action.hashCode(),
            Intent(context, ParkingAlarmReceiver::class.java).setAction(action).putExtra(SmsSender.EXTRA_ATTEMPT, attempt),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    /** PendingIntent for notification buttons. */
    fun actionIntent(context: Context, action: String, minutes: Long = 0): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            (action + minutes).hashCode(),
            Intent(context, ParkingAlarmReceiver::class.java).setAction(action).putExtra(EXTRA_MINUTES, minutes),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
}

class ParkingAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ParkingController.ACTION_STOP ->
                if (ParkingStore.get(context).session.value != null) ParkingController.stop(context, EndReason.AUTO_STOP)
            ParkingController.ACTION_STOP_NOW ->
                if (ParkingStore.get(context).session.value != null) ParkingController.stop(context)
            ParkingController.ACTION_STOP_RETRY ->
                SmsSender.send(
                    context, SmsSender.STOP_TEXT, SmsSender.KIND_STOP,
                    intent.getIntExtra(SmsSender.EXTRA_ATTEMPT, 2),
                )
            ParkingController.ACTION_ENDED -> ParkingController.ended(context)
            ParkingController.ACTION_REMIND ->
                ParkingStore.get(context).session.value?.let { Notifications.reminder(context, it) }
            ParkingController.ACTION_REFRESH ->
                ParkingStore.get(context).session.value?.let { Notifications.showActive(context, it) }
            ParkingController.ACTION_EXTEND ->
                ParkingController.extend(context, intent.getLongExtra(ParkingController.EXTRA_MINUTES, 30))
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = ParkingController.restore(context)
}
