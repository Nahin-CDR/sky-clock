package com.bynahin.skyclock

import org.junit.Assert.*
import org.junit.Test
import java.time.*

class SkyCalculatorTest {
    private val site = Site(24.75636, 90.40646, "Mymensingh")
    private val zone = ZoneId.of("Asia/Dhaka")
    @Test fun banglaDigitsAndTime() {
        assertEquals("১৩ ডিসেম্বর ২০২৬ · রবিবার", Bangla.date(LocalDate.of(2026, 12, 13)))
        assertEquals("সকাল ০৬:৩০", Bangla.time(Instant.parse("2026-12-13T00:30:00Z"), zone))
        assertEquals("আজ নেই", Bangla.time(null, zone))
    }
    @Test fun mymensinghWinterEventsAreWithinLocalDay() {
        val date = LocalDate.of(2026, 12, 13)
        val day = SkyCalculator.calculate(date, zone, site)
        val events = listOf(day.sunrise, day.sunset, day.moonrise, day.moonset)
        events.forEach { assertNotNull(it); assertEquals(date, it!!.atZone(zone).toLocalDate()) }
        assertTrue(day.sunrise!!.atZone(zone).hour in 6..7)
        assertTrue(day.sunset!!.atZone(zone).hour in 16..17)
        assertTrue(day.sunrise!!.isBefore(day.sunset!!))
    }
    @Test fun noSunriseOrSunsetDuringPolarDay() {
        val day = SkyCalculator.calculate(LocalDate.of(2026, 6, 21), ZoneId.of("Arctic/Longyearbyen"), Site(78.22, 15.65, "Svalbard"))
        assertNull(day.sunrise); assertNull(day.sunset)
    }
    @Test fun daylightSavingDayDoesNotLeakEventsIntoTomorrow() {
        val z = ZoneId.of("America/New_York"); val d = LocalDate.of(2026, 3, 8)
        val day = SkyCalculator.calculate(d, z, Site(40.71, -74.0, "New York"))
        listOfNotNull(day.sunrise, day.sunset, day.moonrise, day.moonset).forEach { assertEquals(d, it.atZone(z).toLocalDate()) }
    }
}
