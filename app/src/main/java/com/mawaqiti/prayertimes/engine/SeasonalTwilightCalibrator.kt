package com.mawaqiti.prayertimes.engine

import com.moakete.PrayerData
import java.util.GregorianCalendar
import java.util.TimeZone

data class MonthlyTwilightAngle(
    val month: Int,
    val fajrAngleDeg: Double,
    val ishaAngleDeg: Double,
    val fajrSampleCount: Int,
    val ishaSampleCount: Int
)

/**
 * Site-limited twilight calibration inferred from the saved monthly timetable.
 * These are derived solar depressions at the table's listed clock times, not
 * independently observed astronomical angles and must not be generalized worldwide.
 */
data class SeasonalTwilightProfile(
    val referencePoint: GeoPoint,
    val maxDistanceMeters: Double,
    val sourceYear: Int,
    val sourceTimeZoneId: String,
    val trainingDayParity: Int,
    val monthlyAngles: Map<Int, MonthlyTwilightAngle>
) {
    fun anglesFor(month: Int, point: GeoPoint): MonthlyTwilightAngle? {
        if (month !in 1..12) return null
        if (GeoTimeEngine.distanceMeters(referencePoint, point) > maxDistanceMeters) return null
        return monthlyAngles[month]
    }
}

object SeasonalTwilightCalibrator {
    private const val FAJR_INDEX = 0
    private const val ISHA_INDEX = 5

    /**
     * Derives monthly median angles from the immutable timetable at its known
     * Kirkuk-area reference point. The timetable is interpreted in Asia/Baghdad.
     */
    fun fromReferenceTable(
        year: Int,
        referencePoint: GeoPoint = PrayerCalculationRepository.REFERENCE_POINT,
        maxDistanceMeters: Double = PrayerCalculationRepository.REFERENCE_RADIUS_METERS,
        zone: TimeZone = TimeZone.getTimeZone("Asia/Baghdad"),
        trainingDayParity: Int = 0
    ): SeasonalTwilightProfile {
        require(year in 1900..2200)
        require(maxDistanceMeters > 0.0)
        require(trainingDayParity in 0..1)

        val fajrByMonth = mutableMapOf<Int, MutableList<Double>>()
        val ishaByMonth = mutableMapOf<Int, MutableList<Double>>()

        for (month in 1..12) {
            val monthCalendar = GregorianCalendar(zone).apply {
                isLenient = false
                clear()
                set(year, month - 1, 1, 12, 0, 0)
            }
            val dayCount = monthCalendar.getActualMaximum(GregorianCalendar.DAY_OF_MONTH)
            for (day in 1..dayCount) {
                if (day % 2 != trainingDayParity) continue
                val row = PrayerData.getTimes(month, day)
                collectAngle(
                    year, month, day, row.getOrNull(FAJR_INDEX), FAJR_INDEX,
                    referencePoint, zone
                )?.let { fajrByMonth.getOrPut(month) { mutableListOf() }.add(it) }
                collectAngle(
                    year, month, day, row.getOrNull(ISHA_INDEX), ISHA_INDEX,
                    referencePoint, zone
                )?.let { ishaByMonth.getOrPut(month) { mutableListOf() }.add(it) }
            }
        }

        val monthly = (1..12).mapNotNull { month ->
            val fajr = fajrByMonth[month].orEmpty()
            val isha = ishaByMonth[month].orEmpty()
            if (fajr.isEmpty() || isha.isEmpty()) return@mapNotNull null
            month to MonthlyTwilightAngle(
                month = month,
                fajrAngleDeg = median(fajr),
                ishaAngleDeg = median(isha),
                fajrSampleCount = fajr.size,
                ishaSampleCount = isha.size
            )
        }.toMap()

        return SeasonalTwilightProfile(
            referencePoint = referencePoint,
            maxDistanceMeters = maxDistanceMeters,
            sourceYear = year,
            sourceTimeZoneId = zone.id,
            trainingDayParity = trainingDayParity,
            monthlyAngles = monthly
        )
    }

    private fun collectAngle(
        year: Int,
        month: Int,
        day: Int,
        rawTime: String?,
        eventIndex: Int,
        point: GeoPoint,
        zone: TimeZone
    ): Double? {
        if (rawTime == null || !rawTime.matches(Regex("\\d{2}:\\d{2}"))) return null
        val hour = rawTime.substringBefore(':').toIntOrNull() ?: return null
        val minute = rawTime.substringAfter(':').toIntOrNull() ?: return null
        if (hour !in 0..23 || minute !in 0..59) return null
        val localHour = when (eventIndex) {
            FAJR_INDEX -> hour
            ISHA_INDEX -> if (hour in 1..11) hour + 12 else hour
            else -> return null
        }
        val instant = try {
            GregorianCalendar(zone).apply {
                isLenient = false
                clear()
                set(year, month - 1, day, localHour, minute, 0)
            }.timeInMillis
        } catch (_: IllegalArgumentException) {
            return null
        }
        val solarAltitude = SolarPositionEngine.at(
            instant, point.latitude, point.longitude
        ).altitudeDeg
        val depression = -solarAltitude
        return depression.takeIf { it in 0.5..30.0 }
    }

    private fun median(values: List<Double>): Double {
        val sorted = values.sorted()
        val middle = sorted.size / 2
        return if (sorted.size % 2 == 1) sorted[middle]
        else (sorted[middle - 1] + sorted[middle]) / 2.0
    }
}
