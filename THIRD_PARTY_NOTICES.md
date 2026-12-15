# Third-party software notices

Mawaqiti uses the following external calculation projects as pinned Gradle dependencies.

## Adhan Java 1.2.1
- Maven coordinate: com.batoulapps.adhan:adhan:1.2.1
- Upstream: https://github.com/batoulapps/adhan-kotlin/tree/java
- License: MIT
- Usage: bundled into the Android app as an independent prayer-time reference/comparison engine.
- Compatibility: upstream Java branch states Java 7 compatibility and no external runtime dependencies.
- Mawaqiti adapter: AdhanReferenceEngine.kt
- Important scope: Adhan uses conventional calculation parameters and Shafi/Hanafi Asr rules. It does not implement Mawaqiti's local skyline, observed seasonal twilight calibration, source-table matching, or the +5 minute Dhuhr policy. Its results must remain separately labelled as reference values.

The upstream MIT copyright and permission notice is available in the upstream LICENSE file and must accompany any redistribution of copied source portions.

## solarpositioning 3.0.1
- Maven coordinate: net.e175.klaus:solarpositioning:3.0.1
- Upstream: https://github.com/klausbrunner/solarpositioning/tree/v3.0.1
- License: MIT
- Usage: JVM unit tests only, as an SPA/Grena3 reference oracle.
- Compatibility decision: intentionally excluded from the Android APK. This release uses Java 17 records and APIs; it must not be added to the minSdk 23 runtime without a separately verified compatibility solution.
- Accuracy note: the library's numerical event resolution is not equivalent to real-world visual sunrise accuracy. Atmospheric conditions and local terrain can shift observed events.

The upstream MIT copyright and permission notice is available in the upstream LICENSE file and must accompany any redistribution of copied source portions.

## Dependency policy
- Versions are pinned; do not use dynamic versions.
- External libraries provide comparison baselines, not proof that Mawaqiti's own times are correct.
- Preserve the user's original annual reference data unchanged and record its provenance separately.
- No third-party source code has been copied wholesale into this repository; Gradle resolves the published artifacts from Maven Central.
