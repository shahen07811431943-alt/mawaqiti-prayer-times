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
