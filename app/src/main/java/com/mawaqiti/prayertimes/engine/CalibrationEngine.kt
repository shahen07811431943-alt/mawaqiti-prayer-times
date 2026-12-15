package com.mawaqiti.prayertimes.engine

import kotlin.math.abs
import kotlin.math.sqrt

data class TimeObservation(
    val event: String,
    val predictedMillis: Long,
    val observedMillis: Long,
    /** Calendar month 1..12; zero means month is not supplied. */
    val month: Int = 0
)

data class CalibrationReport(
    val count: Int,
    /** Signed mean (predicted - observed), seconds. */
    val meanErrorSeconds: Double,
    val meanAbsoluteErrorSeconds: Double,
    val medianAbsoluteErrorSeconds: Double,
    val maxAbsoluteErrorSeconds: Double,
    val signedBiasSeconds: Double,
    val rootMeanSquareErrorSeconds: Double,
    val percentile95AbsoluteErrorSeconds: Double
)

data class YearCalibrationReport(
    val year: Int,
    val expectedObservationCount: Int,
    val totalDayCount: Int,
    val trainingDayCount: Int,
    val validationDayCount: Int,
    val validationDayParity: Int,
    val trainingComparedObservationCount: Int,
    val comparedObservationCount: Int,
    val missingCalculatedCount: Int,
    val missingReferenceCount: Int,
    val training: CalibrationReport?,
    val overall: CalibrationReport?,
    val byEvent: Map<String, CalibrationReport>,
    val byMonth: Map<Int, CalibrationReport>
)

object CalibrationEngine {
    fun evaluate(rows: List<TimeObservation>): CalibrationReport {
        require(rows.isNotEmpty()) { "At least one valid observation is required" }
        val signed = rows.map { (it.predictedMillis - it.observedMillis) / 1000.0 }
        val absolute = signed.map(::abs).sorted()
        val median = if (absolute.size % 2 == 1) {
            absolute[absolute.size / 2]
        } else {
            (absolute[absolute.size / 2 - 1] + absolute[absolute.size / 2]) / 2.0
        }
        val p95Index = kotlin.math.ceil(absolute.size * 0.95).toInt().coerceAtMost(absolute.size) - 1
        val bias = signed.average()
        return CalibrationReport(
            count = signed.size,
            meanErrorSeconds = bias,
            meanAbsoluteErrorSeconds = absolute.average(),
            medianAbsoluteErrorSeconds = median,
            maxAbsoluteErrorSeconds = absolute.last(),
            signedBiasSeconds = bias,
            rootMeanSquareErrorSeconds = sqrt(signed.map { it * it }.average()),
            percentile95AbsoluteErrorSeconds = absolute[p95Index]
        )
    }

    fun monthly(
        rows: List<TimeObservation>,
        monthOf: (TimeObservation) -> Int
    ): Map<Int, CalibrationReport> =
        rows.groupBy(monthOf).mapValues { evaluate(it.value) }.toSortedMap()

    fun byEvent(rows: List<TimeObservation>): Map<String, CalibrationReport> =
        rows.groupBy { it.event }.mapValues { evaluate(it.value) }.toSortedMap()

    fun byMonth(rows: List<TimeObservation>): Map<Int, CalibrationReport> =
        monthly(rows) { it.month }
}
