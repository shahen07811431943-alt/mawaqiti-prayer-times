package com.mawaqiti.prayertimes.engine

import android.content.Context
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

/**
 * Stores a precomputed skyline per rounded observer/settings key.
 * Binary format keeps the cache small and avoids a JSON dependency.
 */
class HorizonProfileStore(context: Context) {
    private val root = File(context.filesDir, "horizon-profiles").apply { mkdirs() }

    fun keyFor(
        observer: GeoPoint,
        eyeHeightMeters: Double,
        maxDistanceMeters: Double,
        azimuthStepDeg: Double,
        demVersion: String
    ): String {
        val raw = listOf(
            "%.5f".format(java.util.Locale.US, observer.latitude),
            "%.5f".format(java.util.Locale.US, observer.longitude),
            "%.1f".format(java.util.Locale.US, observer.elevationMeters),
            "%.1f".format(java.util.Locale.US, eyeHeightMeters),
            "%.0f".format(java.util.Locale.US, maxDistanceMeters),
            "%.2f".format(java.util.Locale.US, azimuthStepDeg),
            demVersion
        ).joinToString("_")
        return raw.replace(Regex("[^A-Za-z0-9_.-]"), "_").take(180)
    }

    fun save(key: String, profile: HorizonProfile) {
        require(validKey(key))
        val target = File(root, "$key.hzn")
        val temporary = File(root, "$key.tmp")
        val fileOutput = FileOutputStream(temporary)
        DataOutputStream(fileOutput).use { out ->
            out.writeInt(MAGIC)
            out.writeInt(VERSION)
            out.writeDouble(profile.observer.latitude)
            out.writeDouble(profile.observer.longitude)
            out.writeDouble(profile.observer.elevationMeters)
            out.writeDouble(profile.eyeHeightMeters)
            out.writeDouble(profile.maxDistanceMeters)
            out.writeDouble(profile.azimuthStepDeg)
            out.writeInt(profile.points.size)
            profile.points.forEach { point ->
                out.writeDouble(point.azimuthDeg)
                out.writeDouble(point.elevationAngleDeg)
                out.writeDouble(point.distanceMeters)
                out.writeDouble(point.terrainElevationMeters)
            }
            out.flush()
            fileOutput.fd.sync()
        }
        if (target.exists()) target.delete()
        check(temporary.renameTo(target)) { "Could not commit horizon profile cache" }
    }

    fun load(key: String): HorizonProfile? {
        if (!validKey(key)) return null
        val file = File(root, "$key.hzn")
        if (!file.isFile) return null
        return try {
            DataInputStream(FileInputStream(file).buffered()).use { input ->
                require(input.readInt() == MAGIC && input.readInt() == VERSION)
                val observer = GeoPoint(input.readDouble(), input.readDouble(), input.readDouble())
                val eyeHeight = input.readDouble()
                val maxDistance = input.readDouble()
                val azimuthStep = input.readDouble()
                val count = input.readInt()
                require(count in 1..1440)
                val points = List(count) {
                    HorizonPoint(
                        input.readDouble(),
                        input.readDouble(),
                        input.readDouble(),
                        input.readDouble()
                    )
                }
                require(input.available() == 0)
                HorizonProfile(observer, eyeHeight, maxDistance, azimuthStep, points)
            }
        } catch (_: Exception) {
            file.delete()
            null
        }
    }

    fun delete(key: String): Boolean {
        if (!validKey(key)) return false
        return File(root, "$key.hzn").delete()
    }

    private fun validKey(key: String) = key.matches(Regex("[A-Za-z0-9_.-]{1,180}"))

    private companion object {
        const val MAGIC = 0x4D415748 // MAWH
        const val VERSION = 1
    }
}
