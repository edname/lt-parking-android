package io.github.edname.ltparking.parking

import android.content.Context
import android.content.SharedPreferences
import io.github.edname.ltparking.tariff.ZoneColor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

/** State of the last SMS the app tried to send. */
enum class SmsStatus { SENDING, SENT, FAILED }

/** What the 1332 service answered to Start (known only with the RECEIVE_SMS permission). */
enum class Confirmation { WAITING, CONFIRMED, ALREADY_RUNNING }

/**
 * An active parking order. [stopAtMillis] is when the app sends Stop; null means the order ends
 * by itself at [endsAtMillis] (end of the zone's paid period).
 */
data class Session(
    val zone: ZoneColor,
    val plate: String,
    val startedAtMillis: Long,
    val endsAtMillis: Long,
    val stopAtMillis: Long?,
    val startSms: SmsStatus,
    val confirmation: Confirmation = Confirmation.WAITING,
    /** Last 1332 reply the app did not recognise, shown to the user as is. */
    val unknownReply: String? = null,
) {
    fun toJson(): JSONObject = JSONObject()
        .put("zone", zone.name).put("plate", plate)
        .put("startedAt", startedAtMillis).put("endsAt", endsAtMillis)
        .put("stopAt", stopAtMillis ?: JSONObject.NULL)
        .put("startSms", startSms.name)
        .put("confirmation", confirmation.name)
        .put("unknownReply", unknownReply ?: JSONObject.NULL)

    companion object {
        fun fromJson(o: JSONObject) = Session(
            zone = ZoneColor.valueOf(o.getString("zone")),
            plate = o.getString("plate"),
            startedAtMillis = o.getLong("startedAt"),
            endsAtMillis = o.getLong("endsAt"),
            stopAtMillis = if (o.isNull("stopAt")) null else o.getLong("stopAt"),
            startSms = SmsStatus.valueOf(o.optString("startSms", SmsStatus.SENT.name)),
            confirmation = runCatching { Confirmation.valueOf(o.getString("confirmation")) }.getOrDefault(Confirmation.WAITING),
            unknownReply = if (o.isNull("unknownReply")) null else o.optString("unknownReply"),
        )
    }
}

/** Everything the app keeps: on the phone only, in private SharedPreferences. */
class ParkingStore private constructor(private val prefs: SharedPreferences) {

    private val _session = MutableStateFlow(readSession())
    val session: StateFlow<Session?> = _session.asStateFlow()

    private val _plates = MutableStateFlow(readPlates())
    val plates: StateFlow<List<String>> = _plates.asStateFlow()

    fun setSession(s: Session?) {
        prefs.edit().apply { if (s == null) remove(KEY_SESSION) else putString(KEY_SESSION, s.toJson().toString()) }.apply()
        _session.value = s
    }

    private val _history = MutableStateFlow(readHistory())
    /** Finished parkings, newest first. */
    val history: StateFlow<List<HistoryEntry>> = _history.asStateFlow()

    fun addHistory(e: HistoryEntry) = writeHistory((listOf(e) + _history.value).take(MAX_HISTORY))

    fun clearHistory() = writeHistory(emptyList())

    private fun writeHistory(list: List<HistoryEntry>) {
        prefs.edit().putString(KEY_HISTORY, JSONArray(list.map { it.toJson() }).toString()).apply()
        _history.value = list
    }

    private fun readHistory(): List<HistoryEntry> =
        prefs.getString(KEY_HISTORY, null)?.let { s ->
            runCatching { JSONArray(s).let { a -> (0 until a.length()).map { HistoryEntry.fromJson(a.getJSONObject(it)) } } }.getOrNull()
        } ?: emptyList()

    /** Remembers [plate] as the most recently used car. */
    fun rememberPlate(plate: String) {
        val list = listOf(plate) + _plates.value.filterNot { it == plate }
        prefs.edit().putString(KEY_PLATES, JSONArray(list.take(MAX_PLATES)).toString()).apply()
        _plates.value = list.take(MAX_PLATES)
    }

    fun removePlate(plate: String) {
        val list = _plates.value.filterNot { it == plate }
        prefs.edit().putString(KEY_PLATES, JSONArray(list).toString()).apply()
        _plates.value = list
    }

    var reminderMinutes: Int
        get() = prefs.getInt(KEY_REMINDER, 5)
        set(v) = prefs.edit().putInt(KEY_REMINDER, v).apply()

    var noticeAccepted: Boolean
        get() = prefs.getBoolean(KEY_NOTICE, false)
        set(v) = prefs.edit().putBoolean(KEY_NOTICE, v).apply()

    private fun readSession(): Session? =
        prefs.getString(KEY_SESSION, null)?.let { runCatching { Session.fromJson(JSONObject(it)) }.getOrNull() }

    private fun readPlates(): List<String> =
        prefs.getString(KEY_PLATES, null)?.let { s ->
            runCatching { JSONArray(s).let { a -> (0 until a.length()).map { a.getString(it) } } }.getOrNull()
        } ?: emptyList()

    companion object {
        private const val KEY_SESSION = "session"
        private const val KEY_PLATES = "plates"
        private const val KEY_REMINDER = "reminderMinutes"
        private const val KEY_NOTICE = "noticeAccepted"
        private const val MAX_PLATES = 5
        private const val KEY_HISTORY = "history"
        private const val MAX_HISTORY = 200

        @Volatile private var instance: ParkingStore? = null

        fun get(context: Context): ParkingStore = instance ?: synchronized(this) {
            instance ?: ParkingStore(
                context.applicationContext.getSharedPreferences("lt_parking", Context.MODE_PRIVATE)
            ).also { instance = it }
        }

        /** Lithuanian plates: letters and digits, no spaces; the SMS service expects them like this. */
        fun normalizePlate(input: String): String = input.uppercase().filter { it in 'A'..'Z' || it in '0'..'9' }

        fun isValidPlate(plate: String) = plate.length in 2..8
    }
}
