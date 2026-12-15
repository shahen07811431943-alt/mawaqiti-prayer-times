package com.mawaqiti.prayertimes.engine
import java.util.TimeZone
import kotlin.math.*

data class PrayerConfig(val fajrAngleDeg:Double=17.5,val ishaAngleDeg:Double=15.5,val asrShadowFactor:Double=1.0,val dhuhrOffsetMinutes:Int=5)
data class PrayerTimes(val fajr:Long?,val sunrise:Long?,val dhuhr:Long?,val asr:Long?,val maghrib:Long?,val isha:Long?,val solarNoon:Long?)
class PrayerEngine(private val config:PrayerConfig=PrayerConfig(),private val horizonAngle:(Double)->Double={0.0}) {
 companion object {
  /** Creates a calculation engine backed by a previously computed local skyline. */
  fun usingProfile(profile:HorizonProfile,config:PrayerConfig=PrayerConfig()):PrayerEngine {
   require(profile.missingDirectionCount == 0) {
    "Cannot use an incomplete horizon profile: one or more azimuth directions have no DEM samples"
   }
   return PrayerEngine(config,profile::elevationAt)
  }
 }
 fun calculate(year:Int,monthZeroBased:Int,day:Int,point:GeoPoint,zone:TimeZone):PrayerTimes {
  require(config.fajrAngleDeg in 0.0..30.0 && config.ishaAngleDeg in 0.0..30.0 && config.asrShadowFactor>0)
  val bounds=GeoTimeEngine.localDayBounds(year,monthZeroBased,day,zone); val start=bounds.first; val end=bounds.last
  val noon=findSolarNoon(start,end,point)
  val sunrise=SolarEventSolver.crossing(start,end,point.latitude,point.longitude,{p->horizonAngle(p.azimuthDeg)-0.833},Crossing.RISING)
  val sunset=SolarEventSolver.crossing(start,end,point.latitude,point.longitude,{p->horizonAngle(p.azimuthDeg)-0.833},Crossing.SETTING)
  val fajr=SolarEventSolver.crossing(start,noon?:end,point.latitude,point.longitude,{-config.fajrAngleDeg},Crossing.RISING)
  val isha=SolarEventSolver.crossing(noon?:start,end,point.latitude,point.longitude,{-config.ishaAngleDeg},Crossing.SETTING)
  val decl=noon?.let{SolarPositionEngine.at(it,point.latitude,point.longitude).declinationDeg}
  val asr=if(noon!=null && decl!=null) {
   val lat=Math.toRadians(point.latitude); val dec=Math.toRadians(decl)
   val target=Math.toDegrees(atan(1.0/(config.asrShadowFactor+tan(abs(lat-dec)))))
   SolarEventSolver.crossing(noon,end,point.latitude,point.longitude,{target},Crossing.SETTING)
  } else null
  return PrayerTimes(fajr,sunrise,noon?.plus(config.dhuhrOffsetMinutes*60_000L),asr,sunset,isha,noon)
 }
 private fun findSolarNoon(start:Long,end:Long,p:GeoPoint):Long? {
  fun altitude(time:Long)=SolarPositionEngine.at(time,p.latitude,p.longitude).altitudeDeg
  var bestTime=start
  var maximumAltitude=-90.0
  var time=start
  while(time<end) {
   val currentAltitude=altitude(time)
   if(currentAltitude>maximumAltitude) {
    maximumAltitude=currentAltitude
    bestTime=time
   }
   time=minOf(time+60_000L,end)
  }
  if(maximumAltitude<=-5.0 || bestTime == start || bestTime == end) return null

  // Refine the maximum inside the one-minute scan bracket instead of returning
  // a value quantized to whole minutes.
  var low=maxOf(start,bestTime-60_000L)
  var high=minOf(end,bestTime+60_000L)
  repeat(32) {
   val third=(high-low)/3L
   val first=low+third
   val second=high-third
   if(altitude(first)<altitude(second)) low=first else high=second
  }
  return low+(high-low)/2L
 }
}