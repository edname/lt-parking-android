package io.github.edname.ltparking.parking

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony

/**
 * Reads replies from the 1332 service only; every other message is ignored and nothing is
 * stored except the session's confirmation state.
 */
class SmsReplyReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        val parts = Telephony.Sms.Intents.getMessagesFromIntent(intent) ?: return
        val first = parts.firstOrNull() ?: return
        if (!ReplyParser.isService(first.originatingAddress)) return
        handle(context, ReplyParser.parse(parts.joinToString("") { it.messageBody.orEmpty() }), System.currentTimeMillis())
    }

    companion object {
        /** A reply that arrives this long after Start still belongs to it. */
        private const val START_WINDOW_MS = 15 * 60_000L
        private const val SLACK_MS = 60_000L

        fun handle(context: Context, reply: Reply, nowMillis: Long) {
            val store = ParkingStore.get(context)
            val s = store.session.value
            val fresh = s != null && s.confirmation == Confirmation.WAITING && nowMillis - s.startedAtMillis < START_WINDOW_MS
            when (reply.kind) {
                ReplyKind.STARTED -> if (fresh) {
                    val updated = s!!.copy(confirmation = Confirmation.CONFIRMED, unknownReply = null)
                    store.setSession(updated)
                    Notifications.showActive(context, updated)
                }
                ReplyKind.ALREADY_RUNNING -> if (fresh) ParkingController.adoptRunning(context)
                ReplyKind.STOPPED -> {
                    // The app's own Stop clears the session before the reply comes. A session still
                    // here that began before the stop time was stopped outside the app.
                    val stoppedAt = reply.atMillis ?: nowMillis
                    if (s == null) Notifications.alert(context, Notifications.Alert.STOP_CONFIRMED)
                    else if (stoppedAt + SLACK_MS >= s.startedAtMillis && nowMillis - s.startedAtMillis > SLACK_MS) {
                        ParkingController.stoppedElsewhere(context, stoppedAt)
                    }
                }
                ReplyKind.REMINDER -> Unit
                ReplyKind.OTHER -> {
                    if (s != null) store.setSession(s.copy(unknownReply = reply.text))
                    Notifications.serviceMessage(context, reply.text)
                }
            }
        }
    }
}
