# RoadSense-CoreLib

The public core of **RoadSense**, a map for drivers in Los Angeles (delivery drivers first) that puts
road condition, crashes and crime on one map. Phase 1 uses public data only. The app itself is
private (tjmtic/RoadSense) and consumes this library.

| Module | What |
|---|---|
| `core-lib` | Pure Kotlin Multiplatform (Android, JVM, iOS): parsing the public sources, matching crashes to streets, attaching points to street sections, building map layers. No I/O. |
| `datajob` | The nightly job (JVM): downloads each source, calls the core, writes the map files the app downloads. The only place with I/O. |

## Sources (checked 2026-12-14)

| Source | Publisher | Used for |
|---|---|---|
| [StreetsLA street inventory](https://geohub.lacity.org) | City of Los Angeles | street sections, pavement grade, street names |
| [California Crash Reporting System](https://data.ca.gov/dataset/ccrs) | CHP | crashes (LAPD's have street names, rarely coordinates) |
| [High Injury Network 2024](https://geohub.lacity.org) | LADOT Vision Zero | the streets with the most deaths and serious injuries |
| [LAPD offenses](https://data.lacity.org/d/k7nn-b2ep) | LAPD | crime, to the hundred-block |

Licence terms are checked before release (P1.0).

## Checks

```bash
./gradlew ktfmtCheck :detekt-rules:test detekt :core-lib:jvmTest :datajob:test :core-lib:testDebugUnitTest
```

```bash
./gradlew :core-lib:iosSimulatorArm64Test
```

## Consuming it

`com.abyxcz.roadsense.core:core-lib` is published to GitHub Packages on a `v*` tag. A sibling
checkout at `../RoadSense-CoreLib` is compiled in as a composite build instead.
