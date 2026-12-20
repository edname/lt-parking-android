package io.github.edname.ltparking.parking

import io.github.edname.ltparking.tariff.Tariff
import java.time.Instant
import java.time.ZonedDateTime
import io.github.edname.ltparking.tariff.Tariffs

/** Running cost of an active parking, for the notification. Estimates without operator fees. */
object LiveCost {
    private const val MINUTE = 60_000L

    /** Cost so far: every started billing step counts, free minutes do not. */
    fun soFar(tariff: Tariff, startedAtMillis: Long, nowMillis: Long): Double =
        tariff.price(HistoryEntry.paidMinutes(tariff, startedAtMillis, nowMillis))

    /** Cost if the parking runs until [endsAtMillis]. */
    fun planned(tariff: Tariff, startedAtMillis: Long, endsAtMillis: Long): Double =
        tariff.price(HistoryEntry.paidMinutes(tariff, startedAtMillis, endsAtMillis))

    /**
     * When [soFar] goes up next (a new billing step starts), or null if not before [endsAtMillis].
     * The result is a moment just after the step starts, so [soFar] already includes it.
     */
    fun nextChange(tariff: Tariff, startedAtMillis: Long, nowMillis: Long, endsAtMillis: Long): Long? {
        var t = ZonedDateTime.ofInstant(Instant.ofEpochMilli(startedAtMillis), Tariffs.TIME_ZONE)
        var paid = 0L
        var guard = 7 * 24 * 60
        while (guard-- > 0) {
            val at = t.toInstant().toEpochMilli()
            if (at >= endsAtMillis) return null
            if (tariff.isPaid(t)) {
                if (paid % tariff.stepMinutes == 0L && at > nowMillis) return at + 1_000L
                paid++
            }
            t = t.plusMinutes(1)
        }
        return null
    }
}
