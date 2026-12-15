package com.mawaqiti.prayertimes.engine

import com.moakete.PrayerData
import java.util.Calendar
import java.util.TimeZone

data class PrayerDayResult(
    val year:Int,val month:Int,val day:Int,val calculated:PrayerTimes,
    val reference:Array<String>
)

/** Application-facing repository. Keeps the measured reference timetable separate from calculated output. */
class PrayerCalculationRepository(
    private val engine:PrayerEngine=PrayerEngine(),
    private val zone:TimeZone=TimeZone.getDefault()
) {
    fun calculateDay(year:Int,month:Int,day:Int,point:GeoPoint):PrayerDayResult {
        require(month in 1..12)
        val calculated=engine.calculate(year,month-1,day,point,zone)
        return PrayerDayResult(year,month,day,calculated,PrayerData.getTimes(month,day).copyOf())
    }
    fun calculateMonth(year:Int,month:Int,point:GeoPoint):List<PrayerDayResult> {
        require(month in 1..12)
        val cal=Calendar.getInstance(zone).apply{clear();set(year,month-1,1,12,0,0)}
        val count=cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        return (1..count).map{calculateDay(year,month,it,point)}
    }
    fun format(epochMillis:Long?):String {
        if(epochMillis==null)return "—:—"
        val c=Calendar.getInstance(zone).apply{timeInMillis=epochMillis}
        return "%02d:%02d".format(c.get(Calendar.HOUR_OF_DAY),c.get(Calendar.MINUTE))
    }
}
