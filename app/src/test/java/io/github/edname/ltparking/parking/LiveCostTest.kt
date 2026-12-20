package io.github.edname.ltparking.parking

import io.github.edname.ltparking.tariff.Tariffs
import io.github.edname.ltparking.tariff.ZoneColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.ZonedDateTime

class LiveCostTest {
    private val red = Tariffs.of(ZoneColor.RED)!!
    private fun at(h: Int, m: Int, s: Int = 0) =
        ZonedDateTime.of(2026, 12, 21, h, m, s, 0, Tariffs.TIME_ZONE).toInstant().toEpochMilli() // Monday

    @Test fun firstStepIsChargedAtOnce() = assertEquals(0.50, LiveCost.soFar(red, at(10, 0), at(10, 0, 5)), 1e-9)

    @Test fun secondStepAfterTwelveMinutes() {
        assertEquals(0.50, LiveCost.soFar(red, at(10, 0), at(10, 12)), 1e-9)
        assertEquals(1.00, LiveCost.soFar(red, at(10, 0), at(10, 12, 30)), 1e-9)
    }

    @Test fun nextChangeIsTheNextStep() =
        assertEquals(at(10, 24, 1), LiveCost.nextChange(red, at(10, 0), at(10, 13), at(12, 0)))

    @Test fun noChangeAfterTheEnd() = assertNull(LiveCost.nextChange(red, at(10, 0), at(10, 50), at(11, 0)))

    @Test fun freeHoursAreNotCharged() {
        // Red is paid until 22:00: 21:50–22:30 is 10 paid minutes = one step.
        assertEquals(0.50, LiveCost.soFar(red, at(21, 50), at(22, 30)), 1e-9)
        assertNull(LiveCost.nextChange(red, at(21, 50), at(21, 55), at(23, 0)))
    }

    @Test fun plannedHour() = assertEquals(2.50, LiveCost.planned(red, at(10, 0), at(11, 0)), 1e-9)
}
