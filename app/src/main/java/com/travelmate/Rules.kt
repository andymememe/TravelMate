package com.travelmate

import java.time.DateTimeException
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeParseException

fun initialDay(start: LocalDate, end: LocalDate, today: LocalDate) =
    if (today in start..end) today else start

fun parseDay(value: String): LocalDate? = try {
    LocalDate.parse(value).takeIf { it.year in 1..9999 }
} catch (_: DateTimeParseException) {
    null
}

fun validPeriod(start: String, end: String): Boolean {
    val first = parseDay(start) ?: return false
    val last = parseDay(end) ?: return false
    return first <= last
}

fun validTime(value: String): Boolean = try {
    value.length == 5 && LocalTime.parse(value).second == 0
} catch (_: DateTimeParseException) {
    false
}

fun withinTrip(day: String, start: String, end: String) =
    parseDay(day) != null && day in start..end

data class Endpoint(val place: String, val day: String, val time: String, val zone: String,
                    val offset: String = "") {
    private fun local() = parseDay(day)?.takeIf { validTime(time) }?.atTime(LocalTime.parse(time))

    fun offsets(): List<ZoneOffset> {
        val local = local() ?: return emptyList()
        return try {
            ZoneId.of(zone).rules.getValidOffsets(local)
        } catch (_: DateTimeException) {
            emptyList()
        }
    }

    fun instant(): java.time.Instant? {
        val options = offsets()
        val chosen = options.singleOrNull() ?: options.find { it.id == offset } ?: return null
        return local()?.toInstant(chosen)
    }
}

fun transportError(start: Endpoint, end: Endpoint): String? {
    for (point in listOf(start, end)) {
        if (point.place.isBlank()) return "請填寫起訖地點"
        if (point.instant() == null) return "請確認日期、時間、時區及重複時段的 UTC 偏移量"
    }
    return if (end.instant()!! <= start.instant()!!) "抵達時間須晚於出發時間" else null
}

fun validStay(checkIn: String, checkOut: String) =
    validPeriod(checkIn, checkOut) && checkIn < checkOut

fun coversNight(checkIn: String, checkOut: String, day: String) =
    day >= checkIn && day < checkOut

fun overlaps(start: String, end: String, otherStart: String, otherEnd: String) =
    start < otherEnd && otherStart < end
