package com.travelmate

import java.time.LocalDate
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
