package com.mawaqiti.prayertimes.engine
enum class Crossing { RISING, SETTING }
object SolarEventSolver {
 fun crossing(startMillis:Long,endMillis:Long,latitude:Double,longitude:Double,targetAltitude:(SolarPosition)->Double,crossing:Crossing,sampleMinutes:Int=2):Long? {
  require(endMillis>startMillis && sampleMinutes in 1..30)
  fun f(t:Long):Double { val p=SolarPositionEngine.at(t,latitude,longitude); return p.altitudeDeg-targetAltitude(p) }
  var left=startMillis; var fl=f(left); val step=sampleMinutes*60_000L
  while(left<endMillis) {
   val right=minOf(left+step,endMillis); val fr=f(right)
   val found=if(crossing==Crossing.RISING) fl<=0 && fr>=0 else fl>=0 && fr<=0
   if(found) {
    var lo=left; var hi=right
    repeat(32) { val mid=lo+(hi-lo)/2; val fm=f(mid)
     if(crossing==Crossing.RISING) {if(fm>=0)hi=mid else lo=mid} else {if(fm<=0)hi=mid else lo=mid}
    }
    return lo+(hi-lo)/2
   }
   left=right; fl=fr
  }
  return null
 }
}