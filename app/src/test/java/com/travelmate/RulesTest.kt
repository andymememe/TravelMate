package com.travelmate

import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class RulesTest {
    @Test fun hotelNights() {
        val first = "2027-04-02"
        val next = "2027-04-03"
        val change = "2027-04-04"
        val last = "2027-04-06"
        assertFalse(validStay(first, first))
        assertFalse(validStay(next, first))
        assertTrue(validStay(first, next))
        assertTrue(coversNight(first, next, first))
        assertFalse(coversNight(first, next, next))
        assertFalse(overlaps(first, change, change, last))
        assertTrue(overlaps(first, change, next, last))
        assertTrue(overlaps(first, last, next, change))
        assertFalse(coversNight(change, last, first))
    }

    @Test fun ticketTimes() {
        val origin = Endpoint("桃園", "2027-04-01", "23:30", "Asia/Taipei")
        val arrival = Endpoint("羽田", "2027-04-02", "03:30", "Asia/Tokyo")
        assertNull(transportError(origin, arrival))
        assertNotNull(transportError(origin, arrival.copy(time = "00:20")))
        assertNull(transportError(origin, origin.copy(time = "23:00", zone = "Asia/Bangkok")))
        assertNull(origin.copy(zone = "Bad/Zone").instant())
        assertNull(origin.copy(day = "2027-04-31").instant())
        val gap = origin.copy(zone = "America/New_York", day = "2027-03-14", time = "02:30")
        assertNull(gap.instant())
        val fold = gap.copy(day = "2027-11-07", time = "01:30")
        assertNull(fold.instant())
        assertNull(transportError(fold.copy(offset = "-04:00"), fold.copy(offset = "-05:00")))
    }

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
