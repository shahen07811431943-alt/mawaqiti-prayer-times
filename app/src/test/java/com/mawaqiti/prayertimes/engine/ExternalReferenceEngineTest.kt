package com.mawaqiti.prayertimes.engine

import java.time.Instant
import java.time.ZoneOffset
import java.util.TimeZone
import kotlin.math.abs
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import net.e175.klaus.solarpositioning.DeltaT
import net.e175.klaus.solarpositioning.SolarPositions

class ExternalReferenceEngineTest {

    @Test
    fun adhanReferenceReturnsOrderedTimesForKirkukReferencePoint() {
        val times = AdhanReferenceEngine.calculate(
            year = 2024,
            month = 3,
            day = 20,
            point = GeoPoint(35.520968, 43.472522, 220.0),
            fajrAngleDeg = 17.5,
            ishaAngleDeg = 15.5,
            asrShadowFactor = 1.0
        )

        val ordered = listOf(
            times.fajr,
            times.sunrise,
            times.solarTransit,
            times.asr,
            times.sunset,
            times.isha
        )
        assertTrue("Adhan should return all six comparison events", ordered.all { it != null })
        assertTrue(
            "Adhan reference events should be chronologically ordered",
            ordered.zipWithNext().all { (a, b) -> a!! < b!! }
        )
    }

    @Test
    fun computedSolarTransitTracksIndependentAdhanTransit() {
        val point = GeoPoint(35.520968, 43.472522, 220.0)
        val ourTransit = PrayerEngine().calculate(
            2024,
            2,
            20,
            point,
            TimeZone.getTimeZone("Asia/Baghdad")
        ).solarNoon
        val referenceTransit = AdhanReferenceEngine.calculate(
            2024,
            3,
            20,
            point,
            fajrAngleDeg = 17.5,
            ishaAngleDeg = 15.5
        ).solarTransit

        assertNotNull(ourTransit)
        assertNotNull(referenceTransit)
        assertTrue(
            "Solar transit differs from the independent reference by more than two minutes",
            abs(ourTransit!! - referenceTransit!!) < 120_000L
        )
    }
    @Test
    fun spaReferenceAndNoaaPositionRemainWithinBroadSanityEnvelope() {
        val epochMillis = Instant.parse("2024-03-20T12:00:00Z").toEpochMilli()
        val latitude = 35.520968
        val longitude = 43.472522
        val ours = SolarPositionEngine.at(epochMillis, latitude, longitude)

        val instant = Instant.ofEpochMilli(epochMillis)
        val date = instant.atZone(ZoneOffset.UTC).toLocalDate()
        val reference = SolarPositions.spa().at(
            instant,
            latitude,
            longitude,
            220.0,
            DeltaT.estimate(date)
        )

        val altitudeDifference = abs(ours.altitudeDeg - reference.elevation())
        val rawAzimuthDifference = abs(ours.azimuthDeg - reference.azimuth())
        val azimuthDifference = minOf(rawAzimuthDifference, 360.0 - rawAzimuthDifference)

        assertTrue("Solar altitude disagreement is unexpectedly large: $altitudeDifference", altitudeDifference < 1.0)
        assertTrue("Solar azimuth disagreement is unexpectedly large: $azimuthDifference", azimuthDifference < 1.0)
        assertNotNull(reference)
    }
}
