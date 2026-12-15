package com.mawaqiti.prayertimes.engine

import java.util.Calendar
import java.util.GregorianCalendar
import java.util.TimeZone
import kotlin.math.*

enum class SunriseDefinition {
    FIRST_LIMB_VISIBLE,
    FULL_DISK_CLEAR
}

enum class HighLatitudeRule {
    /** Portion of night is twilight angle / 60 degrees. */
    ANGLE_BASED,
    ONE_SEVENTH,
    MIDDLE_OF_NIGHT
}

data class PrayerConfig(
    val fajrAngleDeg: Double = 17.5,
    val ishaAngleDeg: Double = 15.5,
    /**
     * Additional object-shadow lengths after the noon shadow baseline.
     * 1.0 means: object's own length added to the noon shadow.
     * 2.0 means: two object lengths added to the noon shadow.
     */
    val asrShadowFactor: Double = 1.0,
    val dhuhrOffsetMinutes: Int = 5,
    val sunriseDefinition: SunriseDefinition = SunriseDefinition.FIRST_LIMB_VISIBLE,
    val highLatitudeRule: HighLatitudeRule = HighLatitudeRule.ANGLE_BASED
)

data class PrayerTimes(
    val fajr: Long?,
    val sunrise: Long?,
    val dhuhr: Long?,
    val asr: Long?,
    val maghrib: Long?,
    val isha: Long?,
    val solarNoon: Long?
)

class PrayerEngine(
    private val config: PrayerConfig = PrayerConfig(),
    private val horizonAngle: (Double) -> Double = { 0.0 },
    private val seasonalTwilightProfile: SeasonalTwilightProfile? = null
) {
    companion object {
        /** Creates a calculation engine backed by a previously computed local skyline. */
        fun usingProfile(
            profile: HorizonProfile,
            config: PrayerConfig = PrayerConfig(),
            seasonalTwilightProfile: SeasonalTwilightProfile? = null
        ): PrayerEngine {
            require(profile.missingDirectionCount == 0 && profile.incompleteDirectionCount == 0) {
                "Cannot use an incomplete horizon profile: one or more DEM samples are missing"
            }
            return PrayerEngine(config, profile::elevationAt, seasonalTwilightProfile)
        }
    }

    fun calculate(
        year: Int,
        monthZeroBased: Int,
        day: Int,
        point: GeoPoint,
        zone: TimeZone
    ): PrayerTimes {
        require(monthZeroBased in 0..11)
        GregorianCalendar(zone).apply {
            isLenient = false
            clear()
            set(year, monthZeroBased, day, 12, 0, 0)
            timeInMillis
        }
        require(config.fajrAngleDeg.isFinite() && config.fajrAngleDeg in 0.0..30.0)
        require(config.ishaAngleDeg.isFinite() && config.ishaAngleDeg in 0.0..30.0)
        require(config.asrShadowFactor.isFinite() && config.asrShadowFactor > 0.0)
        require(config.dhuhrOffsetMinutes in 0..60)

        val bounds = GeoTimeEngine.localDayBounds(year, monthZeroBased, day, zone)
        val start = bounds.first
        val endExclusive = bounds.last + 1L
        val noon = findSolarNoon(start, endExclusive, point)
        val seasonalAngles = seasonalTwilightProfile?.anglesFor(monthZeroBased + 1, point)
        val fajrAngle = seasonalAngles?.fajrAngleDeg ?: config.fajrAngleDeg
        val ishaAngle = seasonalAngles?.ishaAngleDeg ?: config.ishaAngleDeg

        val sunrise = solarCrossing(start, endExclusive, point, Crossing.RISING)
        val sunset = solarCrossing(start, endExclusive, point, Crossing.SETTING)

        val rawFajr = SolarEventSolver.crossing(
            start, noon ?: endExclusive, point.latitude, point.longitude,
            { -fajrAngle }, Crossing.RISING
        )
        val rawIsha = SolarEventSolver.crossing(
            noon ?: start, endExclusive, point.latitude, point.longitude,
            { -ishaAngle }, Crossing.SETTING
        )

        val fajr = rawFajr ?: highLatitudeFajr(point, zone, sunrise, fajrAngle)
        val isha = rawIsha ?: highLatitudeIsha(point, zone, sunset, ishaAngle)

        val declination = noon?.let {
            SolarPositionEngine.at(it, point.latitude, point.longitude).declinationDeg
        }
        val asr = if (noon != null && declination != null) {
            val latitudeRad = Math.toRadians(point.latitude)
            val declinationRad = Math.toRadians(declination)
            val noonZenithDistance = abs(latitudeRad - declinationRad)
            if (noonZenithDistance < PI / 2.0) {
                // At noon, shadow / object-height = tan(zenith distance).
                // Asr begins when the shadow exceeds that baseline by the configured
                // number of object lengths.
                val targetAltitude = Math.toDegrees(
                    atan(1.0 / (config.asrShadowFactor + tan(noonZenithDistance)))
                )
                SolarEventSolver.crossing(
                    noon, endExclusive, point.latitude, point.longitude,
                    { targetAltitude }, Crossing.SETTING
                )
            } else null
        } else null

        return PrayerTimes(
            fajr = fajr,
            sunrise = sunrise,
            dhuhr = noon?.plus(config.dhuhrOffsetMinutes * 60_000L),
            asr = asr,
            maghrib = sunset,
            isha = isha,
            solarNoon = noon
        )
    }

    private fun solarCrossing(
        start: Long,
        end: Long,
        point: GeoPoint,
        crossing: Crossing
    ): Long? {
        val solarCentreOffset = if (
            crossing == Crossing.RISING &&
            config.sunriseDefinition == SunriseDefinition.FULL_DISK_CLEAR
        ) 0.833 else -0.833
        return SolarEventSolver.crossing(
            start, end, point.latitude, point.longitude,
            { solar -> horizonAngle(solar.azimuthDeg) + solarCentreOffset },
            crossing
        )
    }

    private fun highLatitudeFajr(
        point: GeoPoint,
        zone: TimeZone,
        sunrise: Long?,
        angle: Double
    ): Long? {
        if (sunrise == null) return null
        val previous = Calendar.getInstance(zone).apply {
            timeInMillis = sunrise
            add(Calendar.DAY_OF_MONTH, -1)
        }
        val previousBounds = GeoTimeEngine.localDayBounds(
            previous.get(Calendar.YEAR),
            previous.get(Calendar.MONTH),
            previous.get(Calendar.DAY_OF_MONTH),
            zone
        )
        val previousSunset = solarCrossing(
            previousBounds.first, previousBounds.last + 1L, point, Crossing.SETTING
        ) ?: return null
        val nightLength = sunrise - previousSunset
        if (nightLength <= 0L) return null
        return sunrise - (nightLength * nightPortion(angle)).toLong()
    }

    private fun highLatitudeIsha(
        point: GeoPoint,
        zone: TimeZone,
        sunset: Long?,
        angle: Double
    ): Long? {
        if (sunset == null) return null
        val next = Calendar.getInstance(zone).apply {
            timeInMillis = sunset
            add(Calendar.DAY_OF_MONTH, 1)
        }
        val nextBounds = GeoTimeEngine.localDayBounds(
            next.get(Calendar.YEAR),
            next.get(Calendar.MONTH),
            next.get(Calendar.DAY_OF_MONTH),
            zone
        )
        val nextSunrise = solarCrossing(
            nextBounds.first, nextBounds.last + 1L, point, Crossing.RISING
        ) ?: return null
        val nightLength = nextSunrise - sunset
        if (nightLength <= 0L) return null
        return sunset + (nightLength * nightPortion(angle)).toLong()
    }

    private fun nightPortion(angle: Double): Double = when (config.highLatitudeRule) {
        HighLatitudeRule.ANGLE_BASED -> (angle / 60.0).coerceIn(0.0, 0.5)
        HighLatitudeRule.ONE_SEVENTH -> 1.0 / 7.0
        HighLatitudeRule.MIDDLE_OF_NIGHT -> 0.5
    }

    private fun findSolarNoon(start: Long, end: Long, point: GeoPoint): Long? {
        fun altitude(time: Long) =
            SolarPositionEngine.at(time, point.latitude, point.longitude).altitudeDeg

        var bestTime = start
        var maximumAltitude = -90.0
        var time = start
        while (time < end) {
            val currentAltitude = altitude(time)
            if (currentAltitude > maximumAltitude) {
                maximumAltitude = currentAltitude
                bestTime = time
            }
            time = minOf(time + 60_000L, end)
        }
        if (maximumAltitude <= -5.0 || bestTime == start || bestTime == end) return null

        // Refine the maximum inside the one-minute scan bracket.
        var low = maxOf(start, bestTime - 60_000L)
        var high = minOf(end, bestTime + 60_000L)
        repeat(32) {
            val third = (high - low) / 3L
            val first = low + third
            val second = high - third
            if (altitude(first) < altitude(second)) low = first else high = second
        }
        return low + (high - low) / 2L
    }
}
