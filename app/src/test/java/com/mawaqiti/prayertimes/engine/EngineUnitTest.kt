package com.mawaqiti.prayertimes.engine
import org.junit.Assert.*
import org.junit.Test
class EngineUnitTest {
 @Test fun haversineIsSymmetric(){val a=GeoPoint(35.520968,43.472522);val b=GeoPoint(35.519485,43.472756);assertEquals(GeoTimeEngine.distanceMeters(a,b),GeoTimeEngine.distanceMeters(b,a),0.001);assertTrue(GeoTimeEngine.distanceMeters(a,b)>0)}
 @Test fun northBearingIsZero(){assertEquals(0.0,GeoTimeEngine.bearingDegrees(GeoPoint(0.0,0.0),GeoPoint(1.0,0.0)),0.01)}
 @Test fun flatHorizonBelowEyeLevel(){val e=HorizonEngine(ElevationSampler{_,_->0.0});val h=e.horizonAt(GeoPoint(0.0,0.0),1.7,90.0,1000.0,100.0);assertTrue(h.elevationAngleDeg<0.0)}
 @Test fun horizonProfileInterpolatesAcrossNorth(){val profile=HorizonProfile(GeoPoint(0.0,0.0),1.7,1000.0,90.0,listOf(0,1,2,3).map{HorizonPoint(it*90.0,it*10.0,100.0,10.0)});assertEquals(5.0,profile.elevationAt(45.0),0.001);assertEquals(15.0,profile.elevationAt(315.0),0.001)}
 @Test fun calibrationReportsSignedAndAbsoluteError(){val r=CalibrationEngine.evaluate(listOf(TimeObservation("rise",120000,60000),TimeObservation("set",60000,120000)));assertEquals(0.0,r.meanErrorSeconds,0.001);assertEquals(60.0,r.meanAbsoluteErrorSeconds,0.001);assertEquals(60.0,r.maxAbsoluteErrorSeconds,0.001)}
 @Test fun incompleteHorizonProfileReportsMissingDirections(){val points=listOf(HorizonPoint(0.0,-1.0,100.0,10.0),HorizonPoint(90.0,-90.0,0.0,0.0),HorizonPoint(180.0,-2.0,200.0,5.0),HorizonPoint(270.0,-90.0,0.0,0.0));val profile=HorizonProfile(GeoPoint(0.0,0.0),1.7,1000.0,90.0,points);assertEquals(0.5,profile.directionalCoverageRatio,0.0001);assertEquals(2,profile.missingDirectionCount)}
 @Test fun engineRejectsHorizonProfileWithMissingDirections(){val profile=HorizonEngine(ElevationSampler{_,_->null}).buildProfile(GeoPoint(0.0,0.0),maxDistanceMeters=90.0,azimuthStepDeg=90.0,nearStepMeters=90.0);assertEquals(0.0,profile.directionalCoverageRatio,0.0001);assertEquals(4,profile.missingDirectionCount);try{PrayerEngine.usingProfile(profile);fail("Incomplete profile must be rejected")}catch(_:IllegalArgumentException){}}
 @Test fun solarPositionFinite(){val p=SolarPositionEngine.at(1710936000000L,0.0,0.0);assertTrue(p.altitudeDeg.isFinite());assertTrue(p.azimuthDeg in 0.0..360.0)}
}