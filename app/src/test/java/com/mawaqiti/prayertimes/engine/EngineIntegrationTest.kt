package com.mawaqiti.prayertimes.engine

import com.moakete.PrayerData
import java.util.TimeZone
import org.junit.Assert.*
import org.junit.Test

class EngineIntegrationTest {
 @Test fun referenceTableHasLeapDay() {
  assertEquals(6,PrayerData.getTimes(2,29).size)
  assertEquals(6,PrayerData.getTimes(12,31).size)
 }
 @Test fun equatorialEquinoxHasSunriseAndSunset() {
  val zone=TimeZone.getTimeZone("UTC")
  val bounds=GeoTimeEngine.localDayBounds(2024,2,20,zone)
  val p=GeoPoint(0.0,0.0)
  val events=SolarEventSolver.crossing(bounds.first,bounds.last,p.latitude,p.longitude,{-0.833},Crossing.RISING) to
   SolarEventSolver.crossing(bounds.first,bounds.last,p.latitude,p.longitude,{-0.833},Crossing.SETTING)
  assertNotNull(events.first); assertNotNull(events.second)
  assertTrue(events.first!! < events.second!!)
 }
 @Test fun dhuhrIsFiveMinutesAfterComputedSolarNoon() {
  val result=PrayerEngine().calculate(2024,2,20,GeoPoint(35.520968,43.472522,220.0),TimeZone.getTimeZone("Asia/Baghdad"))
  assertNotNull(result.solarNoon); assertNotNull(result.dhuhr)
  assertEquals(300000L,result.dhuhr!!-result.solarNoon!!)
  assertNotNull(result.sunrise); assertNotNull(result.maghrib)
 }
}