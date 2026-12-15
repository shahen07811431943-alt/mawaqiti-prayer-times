package com.mawaqiti.prayertimes.engine

import kotlin.math.*

fun interface ElevationSampler {
    fun elevationMeters(latitude: Double, longitude: Double): Double?
}

data class HorizonPoint(
    val azimuthDeg: Double,
    val elevationAngleDeg: Double,
    val distanceMeters: Double,
    val terrainElevationMeters: Double,
    val validSampleCount: Int = 0,
    val attemptedSampleCount: Int = 0
)

/**
 * Computes the geometric terrain skyline from DEM samples.
 *
 * The sampler must return elevations in metres in the same vertical datum as
 * observer.elevationMeters. Refraction is represented once by the effective
 * Earth radius (7/6 Earth by default); do not pre-correct DEM heights.
 */
class HorizonEngine(
    private val sampler: ElevationSampler,
    private val earthRadiusMeters: Double = 6371008.8,
    private val refractionFactor: Double = 7.0 / 6.0
) {
    init {
        require(earthRadiusMeters.isFinite() && refractionFactor.isFinite())
        require(earthRadiusMeters > 0.0 && refractionFactor > 0.0)
    }

    fun horizonAt(
        observer: GeoPoint,
        eyeHeightMeters: Double,
        azimuthDeg: Double,
        maxDistanceMeters: Double,
        stepMeters: Double = 90.0
    ): HorizonPoint {
        require(observer.elevationMeters.isFinite() && observer.elevationKnown) {
            "Observer elevation must be known before building a terrain horizon"
        }
        require(eyeHeightMeters.isFinite() && maxDistanceMeters.isFinite() && stepMeters.isFinite())
        require(eyeHeightMeters >= 0.0 && maxDistanceMeters > 0.0 && stepMeters > 0.0)
        require(azimuthDeg.isFinite())

        val azimuth = normalizeAzimuth(azimuthDeg)
        var best = HorizonPoint(azimuth, -90.0, 0.0, observer.elevationMeters)
        var distance = min(stepMeters, maxDistanceMeters)
        var validSamples = 0
        var attemptedSamples = 0

        while (distance <= maxDistanceMeters + 0.001) {
            attemptedSamples++
            val coordinate = destination(observer, azimuth, distance)
            val terrain = sampler.elevationMeters(coordinate.latitude, coordinate.longitude)
            if (terrain != null && terrain.isFinite()) {
                validSamples++
                val curvatureDrop = distance * distance /
                    (2.0 * earthRadiusMeters * refractionFactor)
                val relativeHeight = terrain - (observer.elevationMeters + eyeHeightMeters) - curvatureDrop
                val angle = Math.toDegrees(atan2(relativeHeight, distance))
                if (angle > best.elevationAngleDeg) {
                    best = HorizonPoint(azimuth, angle, distance, terrain)
                }
            }
            if (distance >= maxDistanceMeters) break
            distance = nextSampleDistance(distance, stepMeters, maxDistanceMeters)
        }
        return best.copy(
            validSampleCount = validSamples,
            attemptedSampleCount = attemptedSamples
        )
    }

    /**
     * A full local skyline is computed once and can then be cached.
     * Default 1-degree bins are adequate for a fast first pass; use 0.5-degree
     * bins only when the DEM and the observation accuracy justify the cost.
     */
    fun buildProfile(
        observer: GeoPoint,
        eyeHeightMeters: Double = 1.7,
        maxDistanceMeters: Double = 100_000.0,
        azimuthStepDeg: Double = 1.0,
        nearStepMeters: Double = 90.0
    ): HorizonProfile {
        require(azimuthStepDeg in 0.25..10.0)
        val rayCount = 360.0 / azimuthStepDeg
        require(kotlin.math.abs(rayCount - rayCount.roundToInt()) < 1e-9) {
            "Azimuth step must divide 360 degrees evenly"
        }
        val count = rayCount.roundToInt()
        val points = (0 until count).map { index ->
            horizonAt(
                observer = observer,
                eyeHeightMeters = eyeHeightMeters,
                azimuthDeg = index * azimuthStepDeg,
                maxDistanceMeters = maxDistanceMeters,
                stepMeters = nearStepMeters
            )
        }
        return HorizonProfile(
            observer = observer,
            eyeHeightMeters = eyeHeightMeters,
            maxDistanceMeters = maxDistanceMeters,
            azimuthStepDeg = azimuthStepDeg,
            points = points
        )
    }

    private fun nextSampleDistance(current: Double, nearStep: Double, maximum: Double): Double {
        // Dense near the observer, progressively lighter farther away.
        val step = when {
            current < 5_000.0 -> nearStep
            current < 20_000.0 -> max(nearStep, 250.0)
            else -> max(nearStep, 500.0)
        }
        return min(current + step, maximum)
    }

    private fun destination(observer: GeoPoint, bearingDeg: Double, distance: Double): GeoPoint {
        val angularDistance = distance / earthRadiusMeters
        val bearing = Math.toRadians(bearingDeg)
        val lat1 = Math.toRadians(observer.latitude)
        val lon1 = Math.toRadians(observer.longitude)
        val lat2 = asin(
            sin(lat1) * cos(angularDistance) +
                cos(lat1) * sin(angularDistance) * cos(bearing)
        )
        val lon2 = lon1 + atan2(
            sin(bearing) * sin(angularDistance) * cos(lat1),
            cos(angularDistance) - sin(lat1) * sin(lat2)
        )
        return GeoPoint(
            Math.toDegrees(lat2),
            normalizeLongitude(Math.toDegrees(lon2)),
            observer.elevationMeters
        )
    }

    private fun normalizeAzimuth(value: Double) = ((value % 360.0) + 360.0) % 360.0
    private fun normalizeLongitude(value: Double) = ((value + 540.0) % 360.0) - 180.0
}

/** Compact directional skyline. Angles are interpolated circularly across north. */
data class HorizonProfile(
    val observer: GeoPoint,
    val eyeHeightMeters: Double,
    val maxDistanceMeters: Double,
    val azimuthStepDeg: Double,
    val points: List<HorizonPoint>
) {
    init {
        require(eyeHeightMeters.isFinite() && maxDistanceMeters.isFinite() && azimuthStepDeg.isFinite())
        require(observer.elevationMeters.isFinite() && observer.elevationKnown)
        require(eyeHeightMeters >= 0.0 && maxDistanceMeters > 0.0 && azimuthStepDeg > 0.0)
        require(points.isNotEmpty())
        require(kotlin.math.abs(360.0 / azimuthStepDeg - points.size) < 1e-6) {
            "Horizon profile point count must match its azimuth step"
        }
        require(points.withIndex().all { (index, point) ->
            point.azimuthDeg.isFinite() &&
                kotlin.math.abs(point.azimuthDeg - index * azimuthStepDeg) < 1e-6 &&
                point.elevationAngleDeg.isFinite() &&
                point.distanceMeters.isFinite() && point.distanceMeters >= 0.0 &&
                point.terrainElevationMeters.isFinite() &&
                point.validSampleCount >= 0 && point.attemptedSampleCount >= point.validSampleCount
        }) { "Horizon profile contains invalid numeric samples" }
    }

    /** Fraction of all attempted DEM samples that returned valid elevations. */
    val directionalCoverageRatio: Double
        get() {
            val attempted = points.sumOf { it.attemptedSampleCount }
            return if (attempted == 0) 0.0 else points.sumOf { it.validSampleCount }.toDouble() / attempted
        }

    /** Directions with no usable DEM sample at all. */
    val missingDirectionCount: Int
        get() = points.count { it.validSampleCount == 0 || it.attemptedSampleCount == 0 }

    /** Directions where at least one DEM query failed; these rays are not safe for precision timing. */
    val incompleteDirectionCount: Int
        get() = points.count { it.validSampleCount < it.attemptedSampleCount }

    fun elevationAt(azimuthDeg: Double): Double {
        require(azimuthDeg.isFinite())
        val normalized = ((azimuthDeg % 360.0) + 360.0) % 360.0
        val position = normalized / azimuthStepDeg
        val lowerIndex = floor(position).toInt().floorMod(points.size)
        val upperIndex = (lowerIndex + 1) % points.size
        val fraction = position - floor(position)
        return points[lowerIndex].elevationAngleDeg * (1.0 - fraction) +
            points[upperIndex].elevationAngleDeg * fraction
    }

    private fun Int.floorMod(modulus: Int): Int = ((this % modulus) + modulus) % modulus
}
