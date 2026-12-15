# Mawaqiti engine integration — foundation stage

## Added modules
- SolarPositionEngine: NOAA solar position approximation (altitude, azimuth, declination, equation of time).
- GeoTimeEngine: geodesic distance/bearing and local-day bounds using the supplied device time zone.
- HorizonEngine: directional horizon from real DEM elevation samples, including approximate effective-Earth curvature/refraction.
- SolarEventSolver: numerical crossing search with bisection.
- PrayerEngine: configurable twilight angles, terrain-aware sunrise/sunset, Dhuhr = solar noon + five minutes, and shadow-based Asr.
- CalibrationEngine: signed bias and absolute-error statistics.
- TerrainTileStore: local DEM file cache with SHA-256 integrity checks.
- PrayerData: original annual reference timetable copied from the user's moakete1 repository.

## Scientific and implementation limits
1. NOAA is an approximation, not NREL SPA. Benchmark before claiming high-precision astronomical accuracy.
2. Default Fajr/Isha angles (17.5/15.5 degrees) are placeholders/configuration, not a globally calibrated seasonal model.
3. DEM horizon geometry does not simulate clouds, dust, atmospheric visibility, or time-varying refraction.
4. DEM input must have known CRS, horizontal units, vertical units and vertical datum. Do not mix incompatible elevation datums.
5. TerrainTileStore is storage only: no Copernicus downloader or GeoTIFF/COG decoder has been connected yet; no world DEM is packaged in the APK.
6. Device time zone is used as supplied. A reliable geographic time-zone boundary database is still required for arbitrary global coordinates.
7. The annual reference timetable is preserved as source data; its provenance must be audited before every row is described as an independent visual observation.

## Next integration work
Connect device location and a DEM tile source/decoder, implement tile coverage selection and resumable downloads, add a tested annual calculation repository, then replace placeholder values in Home and Month screens. No Actions workflow is intentionally invoked during this stage.

## External reference libraries added
- Adhan Java 1.2.1 is included in the Android app as an independent prayer-time comparison engine. It is Java 7 compatible and its API returns UTC-based instants. The adapter intentionally exposes its conventional results separately; it does not replace Mawaqiti's terrain-aware engine or local calibration policy.
- solarpositioning 3.0.1 (SPA/Grena3) is included only in JVM unit tests as a high-accuracy solar-position oracle. It is deliberately excluded from the APK: its Java 17 record-based API is not a safe choice for the project's minSdk 23 compatibility target without a separate verified Android compatibility strategy.
- External reference tests compare the existing NOAA position output against SPA with a broad sanity tolerance and verify that Adhan returns a chronologically ordered set of events. These tests have been authored but have NOT been executed yet.

## Accuracy and release gates still required
1. Run all JVM tests and fix every compile/test failure before enabling the APK build.
2. Benchmark a full year (including leap day) at the reference coordinates against the preserved annual table; report per-prayer MAE, median, bias, maximum absolute error and month-by-month distributions. Keep training/calibration dates separate from held-out validation dates.
3. Resolve the source timetable's exact event definitions and provenance (first limb appearance vs full-disc sunrise, visual vs computed, time-zone convention and rounding).
4. Replace NOAA runtime solar positions with an Android-23-safe implementation validated against SPA test vectors; do not ship the current approximation as a verified high-precision engine.
5. Implement a seasonal twilight model from traceable observations; the present fixed default angles are not final.
6. Agree and encode the exact Asr shadow rule; the Adhan adapter is a conventional Shafi/Hanafi comparison only.
7. Implement and test a real DEM acquisition/decoder pipeline with coverage, missing-data flags, vertical datum checks, cache invalidation, rate limiting and offline behavior.
8. Implement geographic time-zone lookup, location permission flows, and daylight-saving/date-line tests.
9. Connect the engines to the Compose screens and verify the APK on API 23 and representative current Android versions/devices.

**No zero-error or observational-accuracy claim is permitted until these gates pass.** GitHub Actions remains manual and has not been started by this integration work.
