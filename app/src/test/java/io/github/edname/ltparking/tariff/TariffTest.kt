package io.github.edname.ltparking.tariff

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZonedDateTime

class TariffTest {
    // 2026-12-21 is a Monday.
    private fun at(day: Int, hour: Int, minute: Int = 0) =
        ZonedDateTime.of(2026, 12, day, hour, minute, 0, 0, Tariffs.TIME_ZONE)

    private val yellow = Tariffs.of(ZoneColor.YELLOW)!!
    private val red = Tariffs.of(ZoneColor.RED)!!
    private val blue = Tariffs.of(ZoneColor.BLUE)!!

    @Test fun yellowPaidOnWeekdayDaytime() {
        assertTrue(yellow.isPaid(at(21, 8)))
        assertTrue(yellow.isPaid(at(21, 19, 59)))
        assertFalse(yellow.isPaid(at(21, 20)))
        assertFalse(yellow.isPaid(at(21, 7, 59)))
    }

    @Test fun yellowFreeOnWeekend() {
        assertFalse(yellow.isPaid(at(26, 12))) // Saturday
        val s = yellow.state(at(26, 12))
        assertEquals(PaidState.FreeUntil(at(28, 8)), s) // next Monday 08:00
    }

    @Test fun redPaidSaturdayUntil22() {
        assertEquals(PaidState.PaidUntil(at(26, 22)), red.state(at(26, 21, 0)))
        assertEquals(PaidState.FreeUntil(at(28, 8)), red.state(at(27, 10))) // Sunday
    }

    @Test fun bluePaidNonStop() {
        assertEquals(PaidState.PaidNonStop, blue.state(at(27, 3)))
    }

    @Test fun prices() {
        assertEquals(1.00, yellow.price(60), 1e-9)
        assertEquals(0.20, yellow.price(1), 1e-9) // minimum charge: one 12-minute step
        assertEquals(1.50, red.price(30), 1e-9) // 30 min = 3 started 12-minute steps x 0.50
        assertEquals(3.50, blue.firstHourPrice, 1e-9)
        assertEquals(4.00, blue.laterHourPrice, 1e-9)
        assertEquals(3.50 + 4.00, blue.price(120), 1e-9)
    }

    @Test fun planWithinPaidTimeSchedulesStop() {
        val p = Tariffs.plan(yellow, at(21, 10), 60)!!
        assertEquals(at(21, 11), p.endsAt)
        assertEquals(at(21, 11), p.stopAt)
        assertEquals(1.00, p.price, 1e-9)
    }

    @Test fun planPastPaidEndNeedsNoStop() {
        val p = Tariffs.plan(yellow, at(21, 19, 20), 120)!!
        assertEquals(at(21, 20), p.endsAt)
        assertNull(p.stopAt)
        assertEquals(40, p.minutes)
    }

    @Test fun planRefusedWhenFree() {
        assertNull(Tariffs.plan(yellow, at(26, 12), 60))
    }

    @Test fun extendKeepsExactSeconds() {
        val now = at(21, 10).plusSeconds(43)
        val p = Tariffs.planUntil(blue, now, now.plusMinutes(60))!!
        assertEquals(now.plusMinutes(60), p.stopAt)
    }
}
