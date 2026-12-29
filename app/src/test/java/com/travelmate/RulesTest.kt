package com.travelmate

import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class RulesTest {
    @Test fun localActivityBoundaries() {
        assertTrue(validTime("00:00"))
        assertTrue(validTime("23:59"))
        assertFalse(validTime("24:00"))
        assertFalse(validTime("9:00"))
        assertFalse(validTime("10:70"))
        assertTrue(withinTrip("2027-04-03", "2027-04-03", "2027-04-03"))
        assertFalse(withinTrip("2027-04-07", "2027-04-01", "2027-04-06"))
    }

    private val first = LocalDate.of(2027, 4, 1)
    private val last = first.plusDays(5)

    @Test fun selectionIncludesBothEndsAndFallsBackToFirst() {
        for (day in listOf(first, first.plusDays(1), last)) {
            assertEquals(day, initialDay(first, last, day))
        }
        assertEquals(first, initialDay(first, last, first.minusDays(1)))
        assertEquals(first, initialDay(first, last, last.plusDays(1)))
        assertEquals(first, initialDay(first, first, last))
    }

    @Test fun periodRequiresRealOrderedDates() {
        assertTrue(validPeriod("2028-02-29", "2028-02-29"))
        assertFalse(validPeriod("2027-02-29", "2027-03-01"))
        assertFalse(validPeriod("2027-04-02", "2027-04-01"))
        assertFalse(validPeriod("2027-04-01", ""))
    }
}
