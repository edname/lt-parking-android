package io.github.edname.ltparking.parking

import android.app.Activity
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.telephony.SmsManager

/** Vilnius SMS parking service (judu.lt): `Start <code> <plate>` and `Stop` to 1332. */
object SmsSender {
    const val NUMBER = "1332"
    const val STOP_TEXT = "Stop"

    const val KIND_START = "start"
    const val KIND_STOP = "stop"
    const val EXTRA_KIND = "kind"
    const val EXTRA_ATTEMPT = "attempt"

    fun startText(code: String, plate: String) = "Start $code $plate"

    /** Sends [text]; the result arrives in [SmsSentReceiver]. */
    fun send(context: Context, text: String, kind: String, attempt: Int = 1) {
        val sent = PendingIntent.getBroadcast(
            context,
            kind.hashCode() * 10 + attempt,
            Intent(context, SmsSentReceiver::class.java)
                .putExtra(EXTRA_KIND, kind).putExtra(EXTRA_ATTEMPT, attempt),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        smsManager(context).sendTextMessage(NUMBER, null, text, sent, null)
    }

    private fun smsManager(context: Context): SmsManager =
        if (Build.VERSION.SDK_INT >= 31) context.getSystemService(SmsManager::class.java)
        else @Suppress("DEPRECATION") SmsManager.getDefault()
}

/** Result of a sent SMS: updates the session and retries a failed Stop. */
class SmsSentReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val kind = intent.getStringExtra(SmsSender.EXTRA_KIND) ?: return
        val attempt = intent.getIntExtra(SmsSender.EXTRA_ATTEMPT, 1)
        val ok = resultCode == Activity.RESULT_OK
        val store = ParkingStore.get(context)
        when (kind) {
            SmsSender.KIND_START -> {
                val s = store.session.value ?: return
                store.setSession(s.copy(startSms = if (ok) SmsStatus.SENT else SmsStatus.FAILED))
                if (ok) Notifications.showActive(context, store.session.value!!)
                else {
                    ParkingController.cancelAlarms(context)
                    store.setSession(null)
                    Notifications.cancelActive(context)
                    Notifications.alert(context, Notifications.Alert.START_FAILED)
                }
            }
            SmsSender.KIND_STOP -> when {
                ok -> Notifications.alert(context, Notifications.Alert.STOPPED)
                attempt < MAX_STOP_ATTEMPTS -> ParkingController.scheduleStopRetry(context, attempt + 1)
                else -> Notifications.alert(context, Notifications.Alert.STOP_FAILED)
            }
        }
    }

    private companion object {
        const val MAX_STOP_ATTEMPTS = 3
    }
}
