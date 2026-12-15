package com.mawaqiti.prayertimes.engine

import com.moakete.PrayerData
import java.util.TimeZone
import org.junit.Assert.*
import org.junit.Test

class EngineIntegrationTest {
    @Test
    fun referenceTableContainsLeapDayAndYearEnd() {
        assertEquals(6, PrayerData.getTimes(2, 29).size)
        assertEquals(6, PrayerData.getTimes(12, 31).size)
    }

    @Test
    fun equatorialEquinoxHasSunriseAndSunset() {
        val zone = TimeZone.getTimeZone("UTC")
        val bounds = GeoTimeEngine.localDayBounds(2024, 2, 20, zone)
        val point = GeoPoint(0.0, 0.0)
        val sunrise = SolarEventSolver.crossing(
            bounds.first, bounds.last + 1L, point.latitude, point.longitude,
            { -0.833 }, Crossing.RISING
        )
        val sunset = SolarEventSolver.crossing(
            bounds.first, bounds.last + 1L, point.latitude, point.longitude,
            { -0.833 }, Crossing.SETTING
        )
        assertNotNull(sunrise)
        assertNotNull(sunset)
        assertTrue(sunrise!! < sunset!!)
    }

    @Test
    fun dhuhrIsFiveMinutesAfterComputedSolarNoon() {
        val result = PrayerEngine().calculate(
            2024, 2, 20,
            GeoPoint(35.520968, 43.472522, 220.0),
            TimeZone.getTimeZone("Asia/Baghdad")
        )
        assertNotNull(result.solarNoon)
        assertNotNull(result.dhuhr)
        assertEquals(300_000L, result.dhuhr!! - result.solarNoon!!)
        assertNotNull(result.sunrise)
        assertNotNull(result.maghrib)
    }

    @Test
    fun oneAdditionalObjectLengthAsrStartsBeforeTwoAdditionalLengths() {
        val point = GeoPoint(35.520968, 43.472522, 220.0)
        val zone = TimeZone.getTimeZone("Asia/Baghdad")
        val oneLength = PrayerEngine(PrayerConfig(asrShadowFactor = 1.0))
            .calculate(2024, 2, 20, point, zone).asr
        val twoLengths = PrayerEngine(PrayerConfig(asrShadowFactor = 2.0))
            .calculate(2024, 2, 20, point, zone).asr
        assertNotNull(oneLength)
        assertNotNull(twoLengths)
        assertTrue(oneLength!! < twoLengths!!)
    }

    @Test
    fun fullDiscClearSunriseOccursAfterFirstLimbVisibility() {
        val zone = TimeZone.getTimeZone("UTC")
        val point = GeoPoint(0.0, 0.0)
        val firstLimb = PrayerEngine().calculate(2024, 2, 20, point, zone)
        val fullDisc = PrayerEngine(
            PrayerConfig(sunriseDefinition = SunriseDefinition.FULL_DISK_CLEAR)
        ).calculate(2024, 2, 20, point, zone)
        assertNotNull(firstLimb.sunrise)
        assertNotNull(fullDisc.sunrise)
        assertTrue(fullDisc.sunrise!! > firstLimb.sunrise!!)
        assertEquals(firstLimb.maghrib, fullDisc.maghrib)
    }

    @Test
    fun highLatitudeTwilightUsesDocumentedNightPortionWhenAngleIsUnreachable() {
        val result = PrayerEngine(
            PrayerConfig(
                fajrAngleDeg = 17.5,
                ishaAngleDeg = 17.5,
                highLatitudeRule = HighLatitudeRule.ANGLE_BASED
            )
        ).calculate(
            2024, 5, 21,
            GeoPoint(60.0, 0.0, 0.0),
            TimeZone.getTimeZone("UTC")
        )
        assertNotNull(result.sunrise)
        assertNotNull(result.maghrib)
        assertNotNull(result.fajr)
        assertNotNull(result.isha)
        assertTrue(result.fajr!! < result.sunrise!!)
        assertTrue(result.isha!! > result.maghrib!!)
    }

    @Test
    fun seasonalTwilightProfileIsDerivedAndRestrictedToReferenceArea() {
        val profile = SeasonalTwilightCalibrator.fromReferenceTable(2024)
        assertTrue(profile.monthlyAngles.isNotEmpty())
        val local = GeoPoint(35.520968, 43.472522, 220.0)
        assertNotNull(profile.anglesFor(6, local))
        assertNull(profile.anglesFor(6, GeoPoint(40.0, 44.0, 0.0)))
        val june = profile.anglesFor(6, local)!!
        assertTrue(june.fajrAngleDeg in 0.5..30.0)
        assertTrue(june.ishaAngleDeg in 0.5..30.0)
        assertTrue(june.fajrSampleCount in 1..15)
        assertTrue(june.ishaSampleCount in 1..15)
        assertEquals(0, profile.trainingDayParity)
    }

    @Test
    fun referenceComparisonIsLimitedToItsSourceRegion() {
        val repository = PrayerCalculationRepository()
        assertTrue(repository.isWithinReferenceArea(GeoPoint(35.520968, 43.472522, 220.0)))
        assertFalse(repository.isWithinReferenceArea(GeoPoint(40.0, 44.0, 0.0)))
    }

    @Test
    fun repositoryReturnsReferenceAndCalculatedEventsSeparately() {
        val repository = PrayerCalculationRepository(
            zone = TimeZone.getTimeZone("UTC")
        )
        val result = repository.calculateDay(
            2024, 1, 1,
            GeoPoint(35.520968, 43.472522, 220.0)
        )
        assertEquals("05:50", result.reference[0])
        assertEquals("14:50", repository.formatReferenceTime(2024, 1, 1, "02:50", 3))
        assertNotNull(result.calculated.solarNoon)
        assertEquals("—:—", repository.format(null))
    }
}
