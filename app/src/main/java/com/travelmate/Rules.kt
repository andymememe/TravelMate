package com.travelmate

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
