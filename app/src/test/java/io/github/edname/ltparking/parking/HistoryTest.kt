package io.github.edname.ltparking.parking

import io.github.edname.ltparking.tariff.Tariffs
import io.github.edname.ltparking.tariff.ZoneColor
import java.time.LocalDateTime
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.json.JSONObject
import org.junit.Test

class HistoryTest {
    private fun ms(s: String) = ZonedDateTime.of(LocalDateTime.parse(s), Tariffs.TIME_ZONE).toInstant().toEpochMilli()

    private fun session(zone: ZoneColor, start: String, confirmation: Confirmation = Confirmation.CONFIRMED) =
        Session(zone, "ABC123", ms(start), ms(start) + 3_600_000, ms(start) + 3_600_000, SmsStatus.SENT, confirmation)

    @Test fun redHalfHour() {
        // Red: €0.50 per 10 min, Saturday 12:17 → 12:47.
        val e = HistoryEntry.of(session(ZoneColor.RED, "2026-12-19T12:17:00"), ms("2026-12-19T12:47:00"), EndReason.AUTO_STOP)
        assertEquals(1.50, e.price!!, 1e-9)
    }

    @Test fun onlyPaidMinutesCount() {
        // Yellow is paid Mon–Fri 08–20: Friday 19:30 → 21:00 has 30 paid minutes.
        val t = Tariffs.of(ZoneColor.YELLOW)!!
        assertEquals(30, HistoryEntry.paidMinutes(t, ms("2026-12-18T19:30:00"), ms("2026-12-18T21:00:00")))
    }

    @Test fun endBeforeStartIsZero() {
        val e = HistoryEntry.of(session(ZoneColor.BLUE, "2026-12-19T12:00:00"), ms("2026-12-19T11:00:00"), EndReason.STOPPED_ELSEWHERE)
        assertEquals(0.0, e.price!!, 1e-9)
    }

    @Test fun jsonRoundTripKeepsAlreadyRunning() {
        val e = HistoryEntry.of(session(ZoneColor.RED, "2026-12-19T13:37:00", Confirmation.ALREADY_RUNNING), ms("2026-12-19T14:07:00"), EndReason.AUTO_STOP)
        val back = HistoryEntry.fromJson(JSONObject(e.toJson().toString()))
        assertEquals(e, back)
        assertTrue(back.alreadyRunning)
    }
}
