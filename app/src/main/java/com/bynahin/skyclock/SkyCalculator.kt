package com.bynahin.skyclock

import io.github.cosinekitty.astronomy.Body
import io.github.cosinekitty.astronomy.Direction
import io.github.cosinekitty.astronomy.Observer
import io.github.cosinekitty.astronomy.Time
import io.github.cosinekitty.astronomy.searchRiseSet
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToLong

internal data class Site(val latitude: Double, val longitude: Double, val label: String) {
    init { require(latitude.isFinite() && latitude in -90.0..90.0 && longitude.isFinite() && longitude in -180.0..180.0) }
}
internal data class SkyDay(val date: LocalDate, val zone: ZoneId, val sunrise: Instant?, val sunset: Instant?, val moonrise: Instant?, val moonset: Instant?)
internal object SkyCalculator {
    private const val J2000_MILLIS = 946728000000L
    fun calculate(date: LocalDate, zone: ZoneId, site: Site): SkyDay {
        val start = date.atStartOfDay(zone).toInstant()
        val end = date.plusDays(1).atStartOfDay(zone).toInstant()
        val observer = Observer(site.latitude, site.longitude, 0.0)
        fun event(body: Body, direction: Direction): Instant? {
            val time = Time.fromMillisecondsSince1970(start.toEpochMilli())
            val days = (end.toEpochMilli() - start.toEpochMilli()) / 86400000.0
            val result = searchRiseSet(body, observer, direction, time, days) ?: return null
            val instant = Instant.ofEpochMilli(J2000_MILLIS + (result.ut * 86400000.0).roundToLong())
            return instant.takeIf { !it.isBefore(start) && it.isBefore(end) }
        }
        return SkyDay(date, zone, event(Body.Sun, Direction.Rise), event(Body.Sun, Direction.Set), event(Body.Moon, Direction.Rise), event(Body.Moon, Direction.Set))
    }
}
