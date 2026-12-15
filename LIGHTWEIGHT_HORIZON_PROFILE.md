# Lightweight Horizon Profile

## Purpose
Build a compact terrain skyline once for a fixed observer and DEM version, then reuse it for daily sunrise/sunset calculations. This is a geometric DEM analysis, not a camera, 3D terrain renderer, or atmospheric-visibility simulation.

## Runtime flow
1. Obtain observer latitude, longitude, elevation and eye height.
2. Obtain DEM samples through the ElevationSampler interface. Samples must use metres and the same vertical datum as the observer elevation. The observer's elevation must be known; missing GPS altitude must not be silently treated as sea level.
3. Build a 360-degree skyline profile (default 1-degree bins). Sampling is dense near the observer and progressively coarser at long range.
4. Persist the profile with HorizonProfileStore. Include DEM/version and observer settings in the cache key; rebuild after location, observer height, distance, resolution, or DEM changes.
5. Supply the cached profile through `PrayerEngine.usingProfile(profile)`. The engine refuses a profile with any missing DEM samples.
6. The solver evaluates the skyline at the Sun's current azimuth, so the terrain correction follows the Sun's direction.

## Important limitations
- This commit adds the profile algorithm and local binary cache, not a DEM decoder or tile-download service. No terrain dataset is bundled in the APK.
- A 90 m DEM cannot reliably represent narrow ridges smaller than its cell size. Coarse long-distance sampling can also miss narrow peaks; refine candidate ridges when higher-resolution DEM data is available.
- Copernicus GLO-90 is a DSM and can include buildings/vegetation. The selected dataset's vertical datum, resolution, attribution and license must be verified before release.
- Refraction is approximated once using an effective Earth radius of 7/6. Real refraction varies with weather and near-horizon atmospheric layers.
- Each ray records attempted and valid DEM sample counts. The profile exposes total sample coverage, missing directions and incomplete directions. PrayerEngine refuses to use the profile if any attempted DEM sample is missing; this is intentionally strict and may prevent use near water or outside the DEM's coverage.
- The current sunrise/sunset target still uses the existing -0.833-degree convention. A later calibration step must explicitly distinguish first limb appearance from full-disc emergence.
- No GitHub Actions workflow or build was run as part of this work.

## Cache integrity
- Cache keys retain a SHA-256 suffix so long DEM-version labels cannot collide merely because their readable prefixes were truncated.
- Profile writes stage the previous cache and restore it if the replacement cannot be committed.
- Profile loading validates point count, finite numeric samples and DEM coverage counters; malformed or older cache files are discarded. The binary format is version 3.
