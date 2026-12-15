package com.mawaqiti.prayertimes.engine

import com.moakete.PrayerData
import org.junit.Assert.*
import org.junit.Test

class EngineUnitTest {
    @Test
    fun haversineIsSymmetric() {
        val a = GeoPoint(35.520968, 43.472522)
        val b = GeoPoint(35.519485, 43.472756)
        assertEquals(
            GeoTimeEngine.distanceMeters(a, b),
            GeoTimeEngine.distanceMeters(b, a),
            0.001
        )
        assertTrue(GeoTimeEngine.distanceMeters(a, b) > 0.0)
    }

    @Test
    fun northBearingIsZero() {
        assertEquals(
            0.0,
            GeoTimeEngine.bearingDegrees(GeoPoint(0.0, 0.0), GeoPoint(1.0, 0.0)),
            0.01
        )
    }

    @Test
    fun flatHorizonIsBelowEyeLevel() {
        val engine = HorizonEngine(ElevationSampler { _, _ -> 0.0 })
        val horizon = engine.horizonAt(GeoPoint(0.0, 0.0), 1.7, 90.0, 1000.0, 100.0)
        assertTrue(horizon.elevationAngleDeg < 0.0)
    }

    @Test
    fun horizonProfileInterpolatesAcrossNorth() {
        val profile = HorizonProfile(
            GeoPoint(0.0, 0.0), 1.7, 1000.0, 90.0,
            listOf(0, 1, 2, 3).map {
                HorizonPoint(it * 90.0, it * 10.0, 100.0, 10.0)
            }
        )
        assertEquals(5.0, profile.elevationAt(45.0), 0.001)
        assertEquals(15.0, profile.elevationAt(315.0), 0.001)
    }

    @Test
    fun incompleteHorizonProfileReportsMissingDirections() {
        val points = listOf(
            HorizonPoint(0.0, -1.0, 100.0, 10.0, 10, 10),
            HorizonPoint(90.0, -90.0, 0.0, 0.0, 0, 10),
            HorizonPoint(180.0, -2.0, 200.0, 5.0, 10, 10),
            HorizonPoint(270.0, -90.0, 0.0, 0.0, 0, 10)
        )
        val profile = HorizonProfile(GeoPoint(0.0, 0.0), 1.7, 1000.0, 90.0, points)
        assertEquals(0.5, profile.directionalCoverageRatio, 0.0001)
        assertEquals(2, profile.missingDirectionCount)
        assertEquals(2, profile.incompleteDirectionCount)
    }

    @Test
    fun engineRejectsHorizonProfileWithMissingDirections() {
        val profile = HorizonEngine(ElevationSampler { _, _ -> null }).buildProfile(
            GeoPoint(0.0, 0.0),
            maxDistanceMeters = 90.0,
            azimuthStepDeg = 1.0,
            nearStepMeters = 90.0
        )
        assertEquals(0.0, profile.directionalCoverageRatio, 0.0001)
        assertEquals(360, profile.missingDirectionCount)
        assertEquals(360, profile.incompleteDirectionCount)
        try {
            PrayerEngine.usingProfile(profile)
            fail("Incomplete profile must be rejected")
        } catch (_: IllegalArgumentException) {
            // Expected: no missing direction may be silently treated as a real horizon.
        }
    }

    @Test
    fun calibrationIncludesBiasRmseAndPercentile() {
        val report = CalibrationEngine.evaluate(
            listOf(
                TimeObservation("rise", 120_000L, 60_000L, 1),
                TimeObservation("set", 60_000L, 120_000L, 1)
            )
        )
        assertEquals(0.0, report.meanErrorSeconds, 0.001)
        assertEquals(60.0, report.meanAbsoluteErrorSeconds, 0.001)
        assertEquals(60.0, report.maxAbsoluteErrorSeconds, 0.001)
        assertEquals(60.0, report.rootMeanSquareErrorSeconds, 0.001)
        assertEquals(60.0, report.percentile95AbsoluteErrorSeconds, 0.001)
    }

    @Test
    fun timetableRejectsInvalidDateAndReturnsDefensiveCopy() {
        val first = PrayerData.getTimes(1, 1)
        first[0] = "00:00"
        assertEquals("05:50", PrayerData.getTimes(1, 1)[0])
        try {
            PrayerData.getTimes(13, 1)
            fail("Invalid month must not silently return January")
        } catch (_: IllegalArgumentException) {
            // Expected.
        }
        try {
            PrayerData.getTimes(2, 30)
            fail("Invalid February day must not silently reuse day 29")
        } catch (_: IllegalArgumentException) {
            // Expected.
        }
    }

    @Test
    fun solarPositionIsFinite() {
        val position = SolarPositionEngine.at(1710936000000L, 0.0, 0.0)
        assertTrue(position.altitudeDeg.isFinite())
        assertTrue(position.azimuthDeg in 0.0..360.0)
    }
}
