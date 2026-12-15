# Mawaqiti — engine integration status

## Implemented in this branch
- `SolarPositionEngine`: NOAA solar-position approximation (altitude, azimuth, declination and equation of time). It is not yet the verified high-precision runtime model.
- `GeoTimeEngine`: geodesic distance/bearing and local-day boundaries using an explicitly supplied time zone.
- `SolarEventSolver`: sampled crossing search with bisection refinement.
- `PrayerEngine`: terrain-aware sunrise/sunset callback, selectable first-limb (`-0.833°`) or full-disc-clear (`+0.833°` rising) sunrise definition, solar transit refined beyond minute resolution, Dhuhr = transit + 5 minutes, and Asr shadow rule expressed as additional object-lengths beyond the noon-shadow baseline.
- High-latitude Fajr/Isha fallback: angle-based night portion, one-seventh, or middle-of-night; fallback is only produced when the adjacent sunrise/sunset anchors exist. It deliberately returns null when polar conditions do not provide enough anchors.
- `SeasonalTwilightCalibrator`: derives monthly median solar-depression angles from the saved table at the reference coordinates (35.520968, 43.472522), interpreted in Asia/Baghdad. Even-numbered calendar days are used for calibration; odd-numbered days are held out for validation. These are table-derived proxy angles, not independently measured astronomical angles, and are restricted to 2.5 km from the reference point.
- `CalibrationEngine`: signed bias, MAE, median absolute error, RMSE, 95th-percentile and maximum absolute error, grouped by event and month.
- `PrayerCalculationRepository`: day/month calculations and a full-year comparison split into even-day training and odd-day held-out validation. Reference rows are parsed in `Asia/Baghdad` regardless of device zone, and comparisons are rejected outside 2.5 km of the source site. The timetable has no explicit source-year metadata in the code; selecting a validation year is therefore an assumption that must be confirmed from the original source.
- `HorizonEngine` and `HorizonProfileStore`: 360-degree skyline calculation, curvature/refraction approximation, persistent cache, and per-ray attempted/valid DEM sample counts. A profile is rejected if any DEM samples are missing.
- `TerrainTileStore`: local file cache with SHA-256 integrity verification. It is not a DEM downloader or decoder.
- Android location permission flow and GPS/network-provider updates are connected to the Compose Today, Month and Validation screens. Calculations run on a background dispatcher.
- `PrayerData.kt`: source timetable preserved; invalid dates are rejected and returned rows are defensive copies.

## External reference dependencies
- Adhan Java 1.2.1 is packaged in the Android app as an independent prayer-time comparison adapter. It does not replace the Mawaqiti engine or local calibration.
- solarpositioning 3.0.1 is test-only as an SPA reference oracle. It requires Java 17 records/APIs and is deliberately not packaged in the minSdk 23 APK.
- Dependency licenses and scope are recorded in `THIRD_PARTY_NOTICES.md`.

## Not implemented / release blockers
1. Runtime solar positions still use NOAA. The SPA library is not yet ported or proven safe for Android API 23–25.
2. No Copernicus GLO-90/GLO-30 downloader, GeoTIFF/COG decoder, CRS/georeferencing reader, or vertical-datum validation is connected. No DEM is bundled in the APK. Consequently, terrain correction is an engine capability only when a complete external ElevationSampler is supplied; the current app does not yet supply one.
3. Geographic time-zone lookup from coordinates is not integrated. The app uses the device's configured time zone; this can be wrong if the device time zone does not match the selected location.
4. The table-derived twilight profile is local to the reference area. Other locations use configurable fallback angles; no globally validated seasonal twilight model exists.
5. The source timetable's provenance, exact sunrise definition (first limb vs full-disc), observation method, original year, and rounding convention still require confirmation.
6. The exact user-requested Asr definition is represented as one extra object-length beyond the noon shadow baseline (factor 1.0); this needs comparison with the original source table before it is declared matched.
7. Qibla, Hijri calendar, widgets, Adhan audio, notification scheduling, offline DEM management, accessibility, full Arabic/English localization and Play release requirements are not yet wired as production features. The previous gallery screens remain prototypes.
8. No JVM tests or APK build have been executed in this development pass. All new tests are authored but unverified.

## Verification gates before manual GitHub Actions
- Verify Gradle dependency resolution and compile all Kotlin sources.
- Run unit/integration tests; fix every compile and runtime failure.
- Run the odd-day holdout report at the confirmed reference year/location; publish per-prayer and per-month statistics with missing counts.
- Validate against an independent SPA test-vector set and, separately, real field observations.
- Implement the DEM acquisition/decoder and timezone lookup before claiming terrain-aware global operation.
- Test API 23 and current Android devices, including approximate-only location permission and devices without GPS.
- Only after these gates pass should the user manually run the workflow.

**No zero-error claim is scientifically supportable. A successful APK build proves packaging, not observational accuracy. GitHub Actions has not been started by this work.**
