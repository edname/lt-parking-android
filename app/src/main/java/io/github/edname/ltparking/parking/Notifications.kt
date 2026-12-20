package io.github.edname.ltparking.parking

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import io.github.edname.ltparking.MainActivity
import io.github.edname.ltparking.R
import io.github.edname.ltparking.ui.money
import io.github.edname.ltparking.ui.zoneName
import java.time.Instant
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import io.github.edname.ltparking.tariff.Tariffs

object Notifications {
    private const val CHANNEL_ACTIVE = "active"
    private const val CHANNEL_ALERTS = "alerts"
    private const val ID_ACTIVE = 1
    private const val ID_ALERT = 2
    private const val ID_SERVICE = 3

    enum class Alert { START_FAILED, STOPPED, STOP_FAILED, ENDED, ALREADY_RUNNING, STOPPED_ELSEWHERE, STOP_CONFIRMED }

    private val HHMM = DateTimeFormatter.ofPattern("HH:mm")

    fun hhmm(millis: Long): String =
        ZonedDateTime.ofInstant(Instant.ofEpochMilli(millis), Tariffs.TIME_ZONE).format(HHMM)

    fun createChannels(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_ACTIVE, context.getString(R.string.channel_active), NotificationManager.IMPORTANCE_LOW)
        )
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_ALERTS, context.getString(R.string.channel_alerts), NotificationManager.IMPORTANCE_HIGH)
        )
    }

    private fun openApp(context: Context): PendingIntent = PendingIntent.getActivity(
        context, 0,
        Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    /**
     * The ongoing notification: time parked (a live chronometer), cost so far and the planned
     * end with its cost. The cost changes once per billing step, so the next update is scheduled
     * for then.
     */
    fun showActive(context: Context, s: Session, nowMillis: Long = System.currentTimeMillis()) {
        val tariff = Tariffs.of(s.zone)
        val end = hhmm(s.endsAtMillis)
        val cost = if (tariff != null) context.getString(
            R.string.notif_active_cost,
            money(LiveCost.soFar(tariff, s.startedAtMillis, nowMillis)), end,
            money(LiveCost.planned(tariff, s.startedAtMillis, s.endsAtMillis)),
        ) else context.getString(R.string.notif_active_until, end)
        val how = if (s.stopAtMillis != null) context.getString(R.string.notif_active_auto_stop)
        else context.getString(R.string.notif_active_ends_itself)
        val b = NotificationCompat.Builder(context, CHANNEL_ACTIVE)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.notif_active_title, zoneName(context, s.zone), s.plate))
            .setContentText(cost)
            .setStyle(NotificationCompat.BigTextStyle().bigText("$cost\n$how"))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setWhen(s.startedAtMillis)
            .setShowWhen(true)
            .setUsesChronometer(true)
            .setContentIntent(openApp(context))
            .addAction(0, context.getString(R.string.action_stop_now), ParkingController.actionIntent(context, ParkingController.ACTION_STOP_NOW))
            .addAction(0, context.getString(R.string.action_extend_30), ParkingController.actionIntent(context, ParkingController.ACTION_EXTEND, 30))
        when (s.confirmation) {
            Confirmation.CONFIRMED -> b.setSubText(context.getString(R.string.status_confirmed))
            Confirmation.ALREADY_RUNNING -> b.setSubText(context.getString(R.string.status_already_running))
            Confirmation.WAITING -> {}
        }
        notify(context, ID_ACTIVE, b.build())
        ParkingController.scheduleRefresh(
            context, tariff?.let { LiveCost.nextChange(it, s.startedAtMillis, nowMillis, s.endsAtMillis) },
        )
    }

    fun cancelActive(context: Context) = NotificationManagerCompat.from(context).cancel(ID_ACTIVE)

    fun reminder(context: Context, s: Session) {
        val minutes = ParkingStore.get(context).reminderMinutes
        val text = if (s.stopAtMillis != null) context.getString(R.string.notif_reminder_auto_stop, minutes, hhmm(s.endsAtMillis))
        else context.getString(R.string.notif_reminder_ends_itself, minutes, hhmm(s.endsAtMillis))
        val n = NotificationCompat.Builder(context, CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.notif_reminder_title))
            .setContentText(text)
            .setAutoCancel(true)
            .setContentIntent(openApp(context))
            .addAction(0, context.getString(R.string.action_extend_30), ParkingController.actionIntent(context, ParkingController.ACTION_EXTEND, 30))
            .addAction(0, context.getString(R.string.action_extend_60), ParkingController.actionIntent(context, ParkingController.ACTION_EXTEND, 60))
            .build()
        notify(context, ID_ALERT, n)
    }

    fun alert(context: Context, alert: Alert, vararg args: Any) {
        val (title, text) = when (alert) {
            Alert.START_FAILED -> R.string.alert_start_failed_title to R.string.alert_start_failed_text
            Alert.STOPPED -> R.string.alert_stopped_title to R.string.alert_stopped_text
            Alert.STOP_FAILED -> R.string.alert_stop_failed_title to R.string.alert_stop_failed_text
            Alert.ENDED -> R.string.alert_ended_title to R.string.alert_ended_text
            Alert.ALREADY_RUNNING -> R.string.alert_already_running_title to R.string.alert_already_running_text
            Alert.STOPPED_ELSEWHERE -> R.string.alert_stopped_elsewhere_title to R.string.alert_stopped_elsewhere_text
            Alert.STOP_CONFIRMED -> R.string.alert_stopped_title to R.string.alert_stop_confirmed_text
        }
        val body = context.getString(text, *args)
        val b = NotificationCompat.Builder(context, CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(title))
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setContentIntent(openApp(context))
        if (alert == Alert.STOP_FAILED) {
            // Last resort: the user's own SMS app with the Stop message ready to send.
            val sms = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${SmsSender.NUMBER}"))
                .putExtra("sms_body", SmsSender.STOP_TEXT)
            val pi = PendingIntent.getActivity(context, 1, sms, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            b.addAction(0, context.getString(R.string.action_open_sms), pi)
        }
        notify(context, ID_ALERT, b.build())
    }

    /** A 1332 reply the app does not understand (an error, a new format): show it as is. */
    fun serviceMessage(context: Context, text: String) {
        val n = NotificationCompat.Builder(context, CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.alert_service_message_title, SmsSender.NUMBER))
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setAutoCancel(true)
            .setContentIntent(openApp(context))
            .build()
        notify(context, ID_SERVICE, n)
    }

    private fun notify(context: Context, id: Int, n: android.app.Notification) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED ||
            android.os.Build.VERSION.SDK_INT < 33
        ) {
            @Suppress("MissingPermission")
            NotificationManagerCompat.from(context).notify(id, n)
        }
    }
}
