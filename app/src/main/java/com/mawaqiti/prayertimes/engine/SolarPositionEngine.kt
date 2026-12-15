package com.mawaqiti.prayertimes.engine
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.*

data class SolarPosition(val altitudeDeg:Double,val azimuthDeg:Double,val declinationDeg:Double,val equationOfTimeMinutes:Double)

/** NOAA solar-position approximation. Azimuth is clockwise from true north. */
object SolarPositionEngine {
 fun at(epochMillis:Long,latitudeDeg:Double,longitudeDeg:Double):SolarPosition {
  require(latitudeDeg in -90.0..90.0 && longitudeDeg in -180.0..180.0)
  val utc=Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply{timeInMillis=epochMillis}
  val day=utc.get(Calendar.DAY_OF_YEAR)
  val hour=utc.get(Calendar.HOUR_OF_DAY)+utc.get(Calendar.MINUTE)/60.0+(utc.get(Calendar.SECOND)+utc.get(Calendar.MILLISECOND)/1000.0)/3600.0
  val yearLength=if(utc.getActualMaximum(Calendar.DAY_OF_YEAR)==366)366.0 else 365.0
  val g=2.0*PI/yearLength*(day-1+(hour-12.0)/24.0)
  val eot=229.18*(0.000075+0.001868*cos(g)-0.032077*sin(g)-0.014615*cos(2*g)-0.040849*sin(2*g))
  val dec=0.006918-0.399912*cos(g)+0.070257*sin(g)-0.006758*cos(2*g)+0.000907*sin(2*g)-0.002697*cos(3*g)+0.00148*sin(3*g)
  val solar=((hour*60.0+eot+4.0*longitudeDeg)%1440.0+1440.0)%1440.0
  var ha=solar/4.0-180.0
  if(ha < -180.0) ha+=360.0
  val lat=Math.toRadians(latitudeDeg); val h=Math.toRadians(ha)
  val cosZ=(sin(lat)*sin(dec)+cos(lat)*cos(dec)*cos(h)).coerceIn(-1.0,1.0)
  val altitude=90.0-Math.toDegrees(acos(cosZ))
  val azimuth=(Math.toDegrees(atan2(sin(h),cos(h)*sin(lat)-tan(dec)*cos(lat)))+180.0+360.0)%360.0
  return SolarPosition(altitude,azimuth,Math.toDegrees(dec),eot)
 }
}