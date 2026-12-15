package com.mawaqiti.prayertimes.engine

import com.moakete.PrayerData
import java.util.Calendar
import java.util.GregorianCalendar
import java.util.TimeZone

data class PrayerDayResult(
    val year: Int,
    val month: Int,
    val day: Int,
    val calculated: PrayerTimes,
    val reference: Array<String>
)

/**
 * App-facing calculation and validation repository.
 * The preserved annual table is read-only reference data, never silently used
 * as the live result for another location.
 */
class PrayerCalculationRepository(
    private val engine: PrayerEngine = PrayerEngine(),
    private val zone: TimeZone = TimeZone.getDefault()
) {
    private val referenceZone = TimeZone.getTimeZone("Asia/Baghdad")

    companion object {
        val REFERENCE_POINT = GeoPoint(35.520968, 43.472522, 220.0)
        const val REFERENCE_RADIUS_METERS = 2_500.0
    }

    fun isWithinReferenceArea(point: GeoPoint): Boolean =
        GeoTimeEngine.distanceMeters(REFERENCE_POINT, point) <= REFERENCE_RADIUS_METERS

    fun calculateDay(year: Int, month: Int, day: Int, point: GeoPoint): PrayerDayResult =
        calculateDayInZone(year, month, day, point, zone)

    private fun calculateDayInZone(
        year: Int, month: Int, day: Int, point: GeoPoint, calculationZone: TimeZone
    ): PrayerDayResult {
        validateDate(year, month, day, calculationZone)
        val calculated = engine.calculate(year, month - 1, day, point, calculationZone)
        return PrayerDayResult(year, month, day, calculated, PrayerData.getTimes(month, day).copyOf())
    }

    fun calculateMonth(year: Int, month: Int, point: GeoPoint): List<PrayerDayResult> {
        require(month in 1..12) { "Month must be 1..12" }
        val calendar = GregorianCalendar(zone).apply {
            isLenient = false
            clear()
            set(year, month - 1, 1, 12, 0, 0)
        }
        val count = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
        return (1..count).map { calculateDay(year, month, it, point) }
    }

    /**
     * Compares a complete calendar year with the preserved local reference table.
     * Table values use 12-hour clock notation for afternoon events; event-specific
     * conversion is explicit so 02:50 Asr is interpreted as 14:50, not 02:50.
     */
    fun compareYearToReference(year: Int, point: GeoPoint, validationDayParity: Int = 1): YearCalibrationReport {
        require(year in 1900..2200) { "Year is outside the supported validation range" }
        require(validationDayParity in 0..1) { "Validation day parity must be 0 (even) or 1 (odd)" }
        require(isWithinReferenceArea(point)) { "The preserved timetable is only valid within 2.5 km of its source location" }
        val validationDayCount = (1..12).sumOf { month ->
            val calendar = GregorianCalendar(referenceZone).apply {
                isLenient = false
                clear()
                set(year, month - 1, 1, 12, 0, 0)
            }
            (1..calendar.getActualMaximum(Calendar.DAY_OF_MONTH)).count {
                it % 2 == validationDayParity
            }
        }
        val totalDayCount = (1..12).sumOf { month ->
            val calendar = GregorianCalendar(referenceZone).apply {
                isLenient = false
                clear()
                set(year, month - 1, 1, 12, 0, 0)
            }
            calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
        }
        val trainingDayCount = totalDayCount - validationDayCount
        val rows = ArrayList<TimeObservation>(validationDayCount * 6)
        val trainingRows = ArrayList<TimeObservation>(trainingDayCount * 6)
        var missingCalculated = 0
        var missingReference = 0

        for (month in 1..12) {
            val monthCalendar = GregorianCalendar(referenceZone).apply {
                isLenient = false
                clear()
                set(year, month - 1, 1, 12, 0, 0)
            }
            val dayCount = monthCalendar.getActualMaximum(Calendar.DAY_OF_MONTH)
            for (day in 1..dayCount) {
                val isValidationDay = day % 2 == validationDayParity
                val result = calculateDayInZone(year, month, day, point, referenceZone)
                val calculated = listOf(
                    result.calculated.fajr,
                    result.calculated.sunrise,
                    result.calculated.dhuhr,
                    result.calculated.asr,
                    result.calculated.maghrib,
                    result.calculated.isha
                )
                val names = listOf("fajr", "sunrise", "dhuhr", "asr", "maghrib", "isha")
                for (index in names.indices) {
                    val predicted = calculated[index]
                    val observed = parseReferenceTime(
                        year, month, day, result.reference.getOrNull(index), index
                    )
                    if (isValidationDay) {
                        if (predicted == null) missingCalculated++
                        if (observed == null) missingReference++
                    }
                    if (predicted != null && observed != null) {
                        val observation = TimeObservation(names[index], predicted, observed, month)
                        if (isValidationDay) rows += observation else trainingRows += observation
                    }
                }
            }
        }

        return YearCalibrationReport(
            year = year,
            expectedObservationCount = totalDayCount * 6,
            totalDayCount = totalDayCount,
            trainingDayCount = trainingDayCount,
            validationDayCount = validationDayCount,
            validationDayParity = validationDayParity,
            trainingComparedObservationCount = trainingRows.size,
            comparedObservationCount = rows.size,
            missingCalculatedCount = missingCalculated,
            missingReferenceCount = missingReference,
            training = trainingRows.takeIf { it.isNotEmpty() }?.let(CalibrationEngine::evaluate),
            overall = rows.takeIf { it.isNotEmpty() }?.let(CalibrationEngine::evaluate),
            byEvent = CalibrationEngine.byEvent(rows),
            byMonth = CalibrationEngine.byMonth(rows)
        )
    }

    fun formatReferenceTime(year: Int, month: Int, day: Int, raw: String?, eventIndex: Int): String {
        val instant = parseReferenceTime(year, month, day, raw, eventIndex) ?: return "—:—"
        val calendar = Calendar.getInstance(referenceZone).apply { timeInMillis = instant }
        return "%02d:%02d".format(calendar.get(Calendar.HOUR_OF_DAY), calendar.get(Calendar.MINUTE))
    }

    fun format(epochMillis: Long?): String {
        if (epochMillis == null) return "—:—"
        val calendar = Calendar.getInstance(zone).apply { timeInMillis = epochMillis }
        return "%02d:%02d".format(
            calendar.get(Calendar.HOUR_OF_DAY),
            calendar.get(Calendar.MINUTE)
        )
    }

    private fun parseReferenceTime(
        year: Int,
        month: Int,
        day: Int,
        raw: String?,
        eventIndex: Int
    ): Long? {
        if (raw == null || !raw.matches(Regex("\\d{2}:\\d{2}"))) return null
        val hour = raw.substringBefore(':').toIntOrNull() ?: return null
        val minute = raw.substringAfter(':').toIntOrNull() ?: return null
        if (hour !in 0..23 || minute !in 0..59) return null

        val localHour = when (eventIndex) {
            0, 1 -> hour // Fajr and sunrise are morning values.
            2 -> hour // Dhuhr is already represented around noon in this table.
            3, 4, 5 -> if (hour in 1..11) hour + 12 else hour
            else -> return null
        }
        return try {
            GregorianCalendar(referenceZone).apply {
                isLenient = false
                clear()
                set(year, month - 1, day, localHour, minute, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    private fun validateDate(year: Int, month: Int, day: Int, validationZone: TimeZone = zone) {
        require(month in 1..12) { "Month must be 1..12" }
        require(day >= 1) { "Day must be positive" }
        GregorianCalendar(validationZone).apply {
            isLenient = false
            clear()
            set(year, month - 1, day, 12, 0, 0)
            timeInMillis
        }
    }
}
