package com.mawaqiti.prayertimes.engine
import kotlin.math.abs
data class TimeObservation(val event:String,val predictedMillis:Long,val observedMillis:Long)
data class CalibrationReport(val count:Int,val meanErrorSeconds:Double,val meanAbsoluteErrorSeconds:Double,val medianAbsoluteErrorSeconds:Double,val maxAbsoluteErrorSeconds:Double,val signedBiasSeconds:Double)
object CalibrationEngine {
 fun evaluate(rows:List<TimeObservation>):CalibrationReport {
  require(rows.isNotEmpty())
  val e=rows.map{(it.predictedMillis-it.observedMillis)/1000.0}; val a=e.map(::abs).sorted()
  val med=if(a.size%2==1)a[a.size/2] else (a[a.size/2-1]+a[a.size/2])/2.0
  return CalibrationReport(e.size,e.average(),a.average(),med,a.last(),e.average())
 }
 fun monthly(rows:List<TimeObservation>,monthOf:(TimeObservation)->Int):Map<Int,CalibrationReport> = rows.groupBy(monthOf).mapValues{evaluate(it.value)}
}