package com.mawaqiti.prayertimes.engine

import com.batoulapps.adhan.CalculationParameters
import com.batoulapps.adhan.Coordinates
import com.batoulapps.adhan.HighLatitudeRule
import com.batoulapps.adhan.Madhab
import com.batoulapps.adhan.PrayerTimes
import com.batoulapps.adhan.data.DateComponents

/**
 * Independent prayer-time reference based on the MIT-licensed Adhan Java library.
 *
 * This is a comparison/reference engine, not the authority for Mawaqiti's final times:
 * it does not use our local terrain skyline, observed seasonal twilight calibration,
 * measured reference table, or the requested +5 minute Dhuhr policy.
 *
 * Adhan returns UTC instants. Format them with the location's time zone at the UI layer.
 * Its API accepts only the two conventional Asr madhabs (shadow factor 1 or 2).
 */
data class AdhanReferenceTimes(
    val fajr: Long?,
    val sunrise: Long?,
    val solarTransit: Long?,
    val asr: Long?,
    val sunset: Long?,
    val isha: Long?
)

object AdhanReferenceEngine {

    fun calculate(
        year: Int,
        month: Int,
        day: Int,
        point: GeoPoint,
        fajrAngleDeg: Double,
        ishaAngleDeg: Double,
        asrShadowFactor: Double = 1.0
    ): AdhanReferenceTimes {
        require(month in 1..12) { "Month must be 1..12" }
        require(day in 1..31) { "Day must be 1..31" }
        require(fajrAngleDeg.isFinite() && fajrAngleDeg in 0.0..30.0)
        require(ishaAngleDeg.isFinite() && ishaAngleDeg in 0.0..30.0)
        require(asrShadowFactor == 1.0 || asrShadowFactor == 2.0) {
            "Adhan reference supports Asr shadow factor 1.0 (Shafi) or 2.0 (Hanafi)"
        }

        val coordinates = Coordinates(point.latitude, point.longitude)
        val date = DateComponents(year, month, day)
        val parameters = CalculationParameters(fajrAngleDeg, ishaAngleDeg).apply {
            madhab = if (asrShadowFactor == 2.0) Madhab.HANAFI else Madhab.SHAFI
            highLatitudeRule = HighLatitudeRule.MIDDLE_OF_THE_NIGHT
        }
        val result = PrayerTimes(coordinates, date, parameters)

        return AdhanReferenceTimes(
            fajr = result.fajr?.time,
            sunrise = result.sunrise?.time,
            solarTransit = result.dhuhr?.time,
            asr = result.asr?.time,
            sunset = result.maghrib?.time,
            isha = result.isha?.time
        )
    }
}
