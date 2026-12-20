package io.github.edname.ltparking.parking

import io.github.edname.ltparking.tariff.Tariff
import io.github.edname.ltparking.tariff.Tariffs
import io.github.edname.ltparking.tariff.ZoneColor
import java.time.Instant
import java.time.ZonedDateTime
import org.json.JSONObject

/** How a parking ended. */
enum class EndReason { STOPPED, AUTO_STOP, PERIOD_ENDED, STOPPED_ELSEWHERE }

/** A finished parking, kept on the phone only. [price] is the app's estimate without operator fees. */
data class HistoryEntry(
    val zone: ZoneColor,
    val plate: String,
    val startedAtMillis: Long,
    val endedAtMillis: Long,
    val reason: EndReason,
    val alreadyRunning: Boolean,
    val price: Double?,
) {
    fun toJson(): JSONObject = JSONObject()
        .put("zone", zone.name).put("plate", plate)
        .put("startedAt", startedAtMillis).put("endedAt", endedAtMillis)
        .put("reason", reason.name).put("alreadyRunning", alreadyRunning)
        .put("price", price ?: JSONObject.NULL)

    companion object {
        fun fromJson(o: JSONObject) = HistoryEntry(
            zone = ZoneColor.valueOf(o.getString("zone")),
            plate = o.getString("plate"),
            startedAtMillis = o.getLong("startedAt"),
            endedAtMillis = o.getLong("endedAt"),
            reason = EndReason.valueOf(o.getString("reason")),
            alreadyRunning = o.optBoolean("alreadyRunning"),
            price = if (o.isNull("price")) null else o.getDouble("price"),
        )

        fun of(s: Session, endedAtMillis: Long, reason: EndReason): HistoryEntry {
            val end = maxOf(endedAtMillis, s.startedAtMillis)
            return HistoryEntry(
                zone = s.zone, plate = s.plate,
                startedAtMillis = s.startedAtMillis, endedAtMillis = end,
                reason = reason,
                alreadyRunning = s.confirmation == Confirmation.ALREADY_RUNNING,
                price = Tariffs.of(s.zone)?.let { it.price(paidMinutes(it, s.startedAtMillis, end)) },
            )
        }

        /** Minutes between the two times that fall in the zone's paid hours (at most a week). */
        fun paidMinutes(tariff: Tariff, fromMillis: Long, toMillis: Long): Long {
            var t = ZonedDateTime.ofInstant(Instant.ofEpochMilli(fromMillis), Tariffs.TIME_ZONE)
            val end = ZonedDateTime.ofInstant(Instant.ofEpochMilli(toMillis), Tariffs.TIME_ZONE)
            var paid = 0L
            var guard = 7 * 24 * 60
            while (t.isBefore(end) && guard-- > 0) {
                if (tariff.isPaid(t)) paid++
                t = t.plusMinutes(1)
            }
            return paid
        }
    }
}
