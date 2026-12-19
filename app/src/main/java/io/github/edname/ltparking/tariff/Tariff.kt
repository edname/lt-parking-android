package io.github.edname.ltparking.tariff

import java.time.DayOfWeek
import java.time.Duration
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.ceil

/** Vilnius paid parking zones. [arcgisName] is the `zona` value in the public ArcGIS layer. */
enum class ZoneColor(val smsCode: String?, val arcgisName: String, val argb: Int) {
    BLUE("M", "Melyna", 0xFF0070FF.toInt()),
    RED("R", "Raudona", 0xFFFF0000.toInt()),
    YELLOW("G", "Geltona", 0xFFFFD800.toInt()),
    GREEN("Z", "Zalia", 0xFF4CE600.toInt()),
    /** Car parks in the layer: no SMS code is published for them. */
    LOT(null, "Aikstele", 0xFF888888.toInt());

    companion object {
        fun fromArcgis(name: String?): ZoneColor? = entries.firstOrNull { it.arcgisName.equals(name, ignoreCase = true) }
    }
}

/** Paid period on the given days, in minutes since midnight; [toMinute] may be 1440 (24:00). */
data class PaidWindow(val days: Set<DayOfWeek>, val fromMinute: Int, val toMinute: Int) {
    fun contains(day: DayOfWeek, minute: Int) = day in days && minute >= fromMinute && minute < toMinute
}

sealed interface PaidState {
    /** Paid now; the order ends automatically at [until]. */
    data class PaidUntil(val until: ZonedDateTime) : PaidState
    /** Paid now and around the clock (blue zone). */
    data object PaidNonStop : PaidState
    /** Free now; paid again from [from]. */
    data class FreeUntil(val from: ZonedDateTime) : PaidState
}

/**
 * Tariff of one zone. Billing is per [stepMinutes]; [firstHourStepPrice] applies to the
 * first hour and [laterStepPrice] after it (they differ only in the blue zone).
 */
data class Tariff(
    val zone: ZoneColor,
    val windows: List<PaidWindow>,
    val stepMinutes: Int,
    val firstHourStepPrice: Double,
    val laterStepPrice: Double,
) {
    val firstHourPrice: Double get() = firstHourStepPrice * 60 / stepMinutes
    val laterHourPrice: Double get() = laterStepPrice * 60 / stepMinutes

    fun isPaid(t: ZonedDateTime): Boolean {
        val local = t.withZoneSameInstant(Tariffs.TIME_ZONE)
        return windows.any { it.contains(local.dayOfWeek, local.hour * 60 + local.minute) }
    }

    fun state(t: ZonedDateTime): PaidState {
        val now = t.withZoneSameInstant(Tariffs.TIME_ZONE).withSecond(0).withNano(0)
        return if (isPaid(now)) {
            var cursor = now
            repeat(MAX_STEPS) {
                cursor = cursor.plusMinutes(1)
                if (!isPaid(cursor)) return PaidState.PaidUntil(cursor)
            }
            PaidState.PaidNonStop
        } else {
            var cursor = now
            repeat(MAX_STEPS) {
                cursor = cursor.plusMinutes(1)
                if (isPaid(cursor)) return PaidState.FreeUntil(cursor)
            }
            error("zone ${zone.name} is never paid")
        }
    }

    /** Estimated cost of [minutes] of parking. */
    fun price(minutes: Long): Double {
        if (minutes <= 0) return 0.0
        val steps = ceil(minutes / stepMinutes.toDouble()).toLong()
        val firstHourSteps = minOf(steps, (60 / stepMinutes).toLong())
        return firstHourSteps * firstHourStepPrice + (steps - firstHourSteps) * laterStepPrice
    }

    /** Paid windows for [day] as minute ranges (empty = free all day). */
    fun windowsOn(day: DayOfWeek): List<IntRange> =
        windows.filter { day in it.days }.map { it.fromMinute until it.toMinute }

    private companion object {
        /** One week in minutes: enough to find the next change for any weekly schedule. */
        const val MAX_STEPS = 7 * 24 * 60 + 1
    }
}

/** Planned parking: [stopAt] is when the app must send Stop (null = the order ends by itself at [endsAt]). */
data class Plan(val endsAt: ZonedDateTime, val stopAt: ZonedDateTime?, val minutes: Long, val price: Double)

object Tariffs {
    val TIME_ZONE: ZoneId = ZoneId.of("Europe/Vilnius")
    const val SOURCE_URL = "https://judu.lt/en/?p=71977"
    const val CHECKED = "2026-12-19"

    private val ALL = DayOfWeek.entries.toSet()
    private val MON_SAT = ALL - DayOfWeek.SUNDAY
    private val MON_FRI = MON_SAT - DayOfWeek.SATURDAY

    val all: Map<ZoneColor, Tariff> = listOf(
        Tariff(ZoneColor.BLUE, listOf(PaidWindow(ALL, 0, 24 * 60)), 12, 0.70, 0.80),
        Tariff(ZoneColor.RED, listOf(PaidWindow(MON_SAT, 8 * 60, 22 * 60)), 12, 0.50, 0.50),
        Tariff(ZoneColor.YELLOW, listOf(PaidWindow(MON_FRI, 8 * 60, 20 * 60)), 12, 0.20, 0.20),
        Tariff(ZoneColor.GREEN, listOf(PaidWindow(MON_FRI, 8 * 60, 18 * 60)), 12, 0.10, 0.10),
    ).associateBy { it.zone }

    fun of(zone: ZoneColor): Tariff? = all[zone]

    /**
     * Plans a parking of [requestedMinutes] starting at [now]. If the paid period ends first,
     * the order ends by itself then and no Stop SMS is needed.
     */
    fun plan(tariff: Tariff, now: ZonedDateTime, requestedMinutes: Long): Plan? =
        planUntil(tariff, now, now.plusMinutes(requestedMinutes))

    /** Like [plan], with the wanted end time (used when extending an order). */
    fun planUntil(tariff: Tariff, now: ZonedDateTime, requestedEnd: ZonedDateTime): Plan? {
        val requestedMinutes = Duration.between(now, requestedEnd).toMinutes()
        return when (val s = tariff.state(now)) {
            is PaidState.FreeUntil -> null
            PaidState.PaidNonStop -> Plan(requestedEnd, requestedEnd, requestedMinutes, tariff.price(requestedMinutes))
            is PaidState.PaidUntil ->
                if (requestedEnd.isBefore(s.until)) {
                    Plan(requestedEnd, requestedEnd, requestedMinutes, tariff.price(requestedMinutes))
                } else {
                    val minutes = Duration.between(now, s.until).toMinutes()
                    Plan(s.until, null, minutes, tariff.price(minutes))
                }
        }
    }
}
