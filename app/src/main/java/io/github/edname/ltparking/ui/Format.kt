package io.github.edname.ltparking.ui

import android.content.Context
import io.github.edname.ltparking.R
import io.github.edname.ltparking.tariff.PaidState
import io.github.edname.ltparking.tariff.Tariff
import io.github.edname.ltparking.tariff.ZoneColor
import java.time.DayOfWeek
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val HHMM = DateTimeFormatter.ofPattern("HH:mm")

fun zoneName(context: Context, zone: ZoneColor): String = context.getString(
    when (zone) {
        ZoneColor.BLUE -> R.string.zone_blue
        ZoneColor.RED -> R.string.zone_red
        ZoneColor.YELLOW -> R.string.zone_yellow
        ZoneColor.GREEN -> R.string.zone_green
        ZoneColor.LOT -> R.string.zone_lot
    }
)

fun money(amount: Double): String = String.format(Locale.getDefault(), "%.2f €", amount)

fun hhmm(t: ZonedDateTime): String = t.format(HHMM)

fun minuteOfDay(m: Int): String = if (m >= 24 * 60) "24:00" else "%02d:%02d".format(m / 60, m % 60)

fun dayName(day: DayOfWeek): String =
    day.getDisplayName(TextStyle.SHORT, Locale.getDefault()).replaceFirstChar { it.titlecase(Locale.getDefault()) }

/** "until 20:00", "tomorrow 08:00", "Mon 08:00". */
private fun whenText(context: Context, now: ZonedDateTime, t: ZonedDateTime): String = when (t.toLocalDate()) {
    now.toLocalDate() -> hhmm(t)
    now.toLocalDate().plusDays(1) -> context.getString(R.string.tomorrow_at, hhmm(t))
    else -> "${dayName(t.dayOfWeek)} ${hhmm(t)}"
}

/** Large status line of the zone card and the Start button. */
fun stateText(context: Context, state: PaidState, now: ZonedDateTime): String = when (state) {
    PaidState.PaidNonStop -> context.getString(R.string.state_paid_nonstop)
    is PaidState.PaidUntil -> context.getString(R.string.state_paid_until, whenText(context, now, state.until))
    is PaidState.FreeUntil -> context.getString(R.string.state_free_until, whenText(context, now, state.from))
}

/** Paid hours on [day], e.g. "08:00–20:00", or null if free all day. */
fun hoursOn(tariff: Tariff, day: DayOfWeek): String? =
    tariff.windowsOn(day).takeIf { it.isNotEmpty() }
        ?.joinToString(", ") { "${minuteOfDay(it.first)}–${minuteOfDay(it.last + 1)}" }

fun durationText(context: Context, minutes: Long): String {
    val h = minutes / 60
    val m = minutes % 60
    return when {
        h == 0L -> context.getString(R.string.duration_min, m)
        m == 0L -> context.getString(R.string.duration_h, h)
        else -> context.getString(R.string.duration_h_min, h, m)
    }
}
