package com.mawaqiti.prayertimes.engine
import kotlin.math.*

fun interface ElevationSampler { fun elevationMeters(latitude:Double,longitude:Double):Double? }
data class HorizonPoint(val azimuthDeg:Double,val elevationAngleDeg:Double,val distanceMeters:Double,val terrainElevationMeters:Double)

/** Directional terrain horizon from DEM samples; it does not simulate atmospheric visibility. */
class HorizonEngine(private val sampler:ElevationSampler,private val earthRadiusMeters:Double=6371008.8,private val refractionFactor:Double=7.0/6.0) {
 fun horizonAt(observer:GeoPoint,eyeHeightMeters:Double,azimuthDeg:Double,maxDistanceMeters:Double,stepMeters:Double=90.0):HorizonPoint {
  require(eyeHeightMeters>=0 && maxDistanceMeters>0 && stepMeters>0)
  var best=HorizonPoint(azimuthDeg,-90.0,0.0,observer.elevationMeters)
  var d=stepMeters
  while(d<=maxDistanceMeters) {
   val p=destination(observer,azimuthDeg,d); val z=sampler.elevationMeters(p.latitude,p.longitude)
   if(z!=null && z.isFinite()) {
    val curvature=d*d/(2.0*earthRadiusMeters*refractionFactor)
    val relative=z-(observer.elevationMeters+eyeHeightMeters)-curvature
    val angle=Math.toDegrees(atan2(relative,d))
    if(angle>best.elevationAngleDeg) best=HorizonPoint(azimuthDeg,angle,d,z)
   }
   d+=stepMeters
  }
  return best
 }
 fun profile(observer:GeoPoint,eyeHeightMeters:Double,maxDistanceMeters:Double,azimuthStepDeg:Int=5,stepMeters:Double=90.0):List<HorizonPoint> {
  require(azimuthStepDeg in 1..90)
  return (0 until 360 step azimuthStepDeg).map{horizonAt(observer,eyeHeightMeters,it.toDouble(),maxDistanceMeters,stepMeters)}
 }
 private fun destination(o:GeoPoint,bearing:Double,distance:Double):GeoPoint {
  val a=distance/earthRadiusMeters; val b=Math.toRadians(bearing); val lat1=Math.toRadians(o.latitude); val lon1=Math.toRadians(o.longitude)
  val lat2=asin(sin(lat1)*cos(a)+cos(lat1)*sin(a)*cos(b))
  val lon2=lon1+atan2(sin(b)*sin(a)*cos(lat1),cos(a)-sin(lat1)*sin(lat2))
  return GeoPoint(Math.toDegrees(lat2),((Math.toDegrees(lon2)+540)%360)-180,o.elevationMeters)
 }
}