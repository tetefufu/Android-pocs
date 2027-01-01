package dev.pocs.snoozer

import java.time.DayOfWeek
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

data class Preset(val label: String, val at: ZonedDateTime)

fun presets(now: ZonedDateTime): List<Preset> {
    val today = now.truncatedTo(ChronoUnit.DAYS)
    return listOfNotNull(
        Preset("1 hour", now.plusHours(1)),
        Preset("This evening", today.withHour(18)).takeIf { it.at.isAfter(now) },
        Preset("Tomorrow", today.plusDays(1).withHour(8)),
        Preset("Next week", today.with(TemporalAdjusters.next(DayOfWeek.MONDAY)).withHour(8)),
    )
}
