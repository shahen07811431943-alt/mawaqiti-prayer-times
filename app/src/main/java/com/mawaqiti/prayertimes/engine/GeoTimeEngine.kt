package com.mawaqiti.prayertimes.engine
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.*

data class GeoPoint(
    val latitude: Double,
    val longitude: Double,
    val elevationMeters: Double = 0.0,
    val elevationKnown: Boolean = true
) {
 init {
        require(latitude in -90.0..90.0 && longitude in -180.0..180.0)
        require(elevationMeters.isFinite())
    }
}
object GeoTimeEngine {
 private const val R=6371008.8
 fun distanceMeters(a:GeoPoint,b:GeoPoint):Double {
  val p1=Math.toRadians(a.latitude); val p2=Math.toRadians(b.latitude)
  val dp=p2-p1; val dl=Math.toRadians(b.longitude-a.longitude)
  val h=sin(dp/2).pow(2)+cos(p1)*cos(p2)*sin(dl/2).pow(2)
  return 2*R*asin(sqrt(h.coerceIn(0.0,1.0)))
 }
 fun bearingDegrees(a:GeoPoint,b:GeoPoint):Double {
  val p1=Math.toRadians(a.latitude); val p2=Math.toRadians(b.latitude); val dl=Math.toRadians(b.longitude-a.longitude)
  return (Math.toDegrees(atan2(sin(dl)*cos(p2),cos(p1)*sin(p2)-sin(p1)*cos(p2)*cos(dl)))+360)%360
 }
 fun localDayBounds(year:Int,monthZeroBased:Int,day:Int,zone:TimeZone):LongRange {
  val start=Calendar.getInstance(zone).apply{clear();set(year,monthZeroBased,day,0,0,0)}.timeInMillis
  val end=Calendar.getInstance(zone).apply{timeInMillis=start;add(Calendar.DAY_OF_MONTH,1)}.timeInMillis
  return start until end
 }
}