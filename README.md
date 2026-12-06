# Aughtone Types

A Kotlin Multiplatform library of strongly-typed, shareable data types — money and currency, locales, coordinates and telemetry, GeoJSON geometry, RFC-compliant identifiers, and arbitrary-precision math. It exists because KMP projects kept redefining the same types incompatibly; these are the shared ones, with no platform-specific API leaking through.

Targets: Android, JVM, iOS, macOS (arm64), JS, Wasm, Linux (x64 and arm64) and Windows (x64).

Toolchain: Kotlin 2.5.0, Android Gradle Plugin 9.5.3 compiling against API 37.2, Gradle 9.9.3.

## 📥 Installation

Published to Maven Central as `io.github.aughtone:types`.

```kotlin
// build.gradle.kts
implementation("io.github.aughtone:types:4.4.0")
```

Or through a version catalog:

```toml
# gradle/libs.versions.toml
[versions]
aughtone-types = "4.4.0"

[libraries]
aughtone-types = { module = "io.github.aughtone:types", version.ref = "aughtone-types" }
```

```kotlin
// build.gradle.kts
implementation(libs.aughtone.types)
```

> [!IMPORTANT]
> **v4.4.0 Behaviour Changes**: No API is renamed or removed, but some results change without a compile error. On Linux, `Locale.current` is now `en-US` when the environment names no locale (nothing set, `C` or `POSIX`) rather than throwing, reversing 4.2.0, so `currentOrNull` is never `null` there. Bundled locale names follow Unicode CLDR 49.0.0: about 230 names and 44 dialect names change wording, and Traditional Chinese and Latin-script Serbian readers now get names on Linux and Windows. Built with Kotlin 2.5.0, and depends on kotlinx-serialization 1.13.0. See the [changelog](CHANGELOG.md).
>
> **v4.3.0 Breaking Changes**: A minor release that breaks source compatibility, so read the [changelog](CHANGELOG.md) before upgrading. `Locale` and `Currency` are no longer data classes: `copy` and `componentN` are gone, and `Locale(...)` and `Currency(...)` still compile through their companions. Code already compiled against 4.2 keeps working unless it calls `copy` or `componentN`. Several results change **without a compile error**. `Locale.displayName` is now in the user's current language, not English, so tests, logs and snapshots that read it vary by device: use `localizedDisplayName(displayIn = …)` for a fixed language. `Locale` equality is the language tag alone, and codes are case-normalized. Plain `sr` is now Serbian in Cyrillic, with Latin as `sr-Latn`. `Locale.current` keeps the device's region, so it may be a locale `availableLocales()` does not list. A language-region tag resolves in its region's script, so `zh-MO` and `zh-US` give Traditional Chinese. `BigDecimal.toString()` writes what `java.math.BigDecimal` does, and `Url` refuses an invalid port or empty host when constructed or decoded. In Swift, throwing calls are now `throws`, and the number overloads have new labels. Also new: macOS arm64, Linux arm64 and Windows targets, and the dialect form of a locale's name.
>
> **v4.2.0 Behaviour Changes**: No API is renamed or removed, but some results change without a compile error. A locale's currency now comes from its country, so `en-IN` is `INR` where it was `null`, and `bg-BG` is `EUR`. A three-letter language code now normalizes to the two-letter one, so `parseLocale("eng-US").languageTag` is `"en-US"`: compare locales, not their tags as text. A shipped locale is now found by its own tag, so `localeFor("zh-Hant-TW")` is no longer `null`. On Linux, `Locale.current` throws under `LANG=C` rather than inventing a locale. See the [changelog](CHANGELOG.md).
>
> **v4.1.0 Breaking Changes**: `Outcome` is aligned with `kotlin.Result`. `dataOrNull`, `dataOrThrow` and `dataOrElse` are renamed `getOrNull`, `getOrThrow` and `getOrElse`, with no deprecated aliases, and the callbacks handed to `onFailure`, `fold`, `recover` and `getOrElse` now receive the `Throwable` rather than the `Outcome.Failure`. **Check the callbacks first: they still compile.** A body reading `it.message` keeps building but now gets the nullable `Throwable.message` instead of the non-null `Outcome.Failure.message`, so an exception with no message renders the text `null`. Use `it.message ?: it.toString()`. `isSuccess`, `isFailure`, `exceptionOrNull()` and `getOrDefault` are new. **`Currency` now compares by its ISO 4217 code alone**, so a `Set` or map keyed by `Currency` may hold one entry where it held two, and `Money` amounts from different sources sort instead of throwing. **`Gigabyte` is now `GiB` and `Gigabit` `Gbit`**, keeping `GB` and `Gb` as alternatives, so rendering `.symbol` changes for those two. Also: `localizedDisplayName` returned English for every locale on the JS and Wasm targets in 3.4.0 and 4.0.0 and now returns real translations, so anything rendering locale names on web changes output.
>
> **v4.0.0 Breaking Changes**: A breaking release. `Outcome.Error` and `Locale.toLanguageTag()` are removed; `Money` equality is now numeric so `5.1` equals `5.10`; `Distance` and `Speed` throw instead of clamping to zero; `GeoBoundingBox` leaves the geometry hierarchy; `GeoFeature.properties` becomes `JsonObject`; invalid GeoJSON is now rejected; and `UnitOfMeasure.findFirst` refuses ambiguous symbols rather than guessing. Several change behaviour **without a compile error** — see the [changelog](CHANGELOG.md) before upgrading.
>
> **v3.4.0 `Outcome.Error` renamed**: The failure case of `Outcome` is now `Outcome.Failure`, and the factory is `Outcome.failure(...)`. The old names shipped as deprecated aliases in 3.4.0 and are removed in 4.0.0. `Outcome$Error` no longer exists as a class, so upgrading from 3.3.0 needs a clean and rebuild rather than a code change.
>
> **v3.3.0 Locale Display Names**: Eleven locale `displayName` values are corrected — renamed countries (`Czechia`, `North Macedonia`, `Türkiye`), incomplete or abbreviated country names, and dated language exonyms (`Farsi` → `Persian`, `Azeri` → `Azerbaijani`). No API changed, but snapshot tests and cached UI strings holding the old names will need updating. See the [changelog](CHANGELOG.md) for the full table.
>
> **v3.2.0 Behavioral Fixes**: Still worth reading if you are coming from 3.1.x — that release corrected long-standing bugs whose output or validation changes for existing code. `UrlEncoder.encode` is now true RFC 3986 percent-encoding — use `encodeFormData` for the previous `application/x-www-form-urlencoded` behavior. `Url`/`Uri`/`Urn`/`GeoUri` string output is now well-formed, and `Urn`/`GeoUri` construction now rejects invalid input. Critical arbitrary-precision fixes also land in `BigInteger`/`BigDecimal` division and `BankersValue`. See the [changelog](CHANGELOG.md) for the full list.
>
> **v3.0.0 Breaking Change**: All GeoJSON geometry types (e.g., `Point`, `Polygon`) have been renamed with a **`Geo` prefix** (e.g., `GeoPoint`, `GeoPolygon`). `Money` now uses `BigDecimal` for its internal value to support sub-minor units, and `Telemetry` has moved to the `quantitative` package.

## 📚 Documentation
- 📖 [Developer Guide](docs/knowledge/guides/developer-guide.md): Building, testing, publishing.
- ⚖️ [Architecture Decision Records](docs/knowledge/decisions/): Why the library is shaped this way, and what was rejected.
- 📜 [Changelog](CHANGELOG.md): History of changes and release notes.
- 🗺️ [How the docs work](docs/README.md): The whole system — knowledge in `docs/knowledge/`, work in [Issues](https://github.com/aughtone/aughtone-types/issues).

## 📦 Core Data Types

| Category | Type | Standard / Compliance | Description |
| :--- | :--- | :--- | :--- |
| **Financial** | `Money` | Banker's Rounding | Arbitrary-precision monetary values with `BigDecimal` storage. |
| | `Currency` | **ISO 4217** | Global currency definitions with scale factors. |
| **Localization** | `Locale` | **BCP 47** | Universal language, region, and script identifiers. |
| **Quantitative** | `Coordinates` | WGS84 | Geodetic latitude and longitude degrees. |
| | `Distance` | SI (Meters) | Linear distance with accuracy support. |
| | `Speed` | SI (mps) | Rate of motion in meters per second. |
| | `Altitude` | SI (Meters) | Vertical distance above/below reference. |
| | `Azimuth` | Degrees | Compass bearing (0-360°). |
| | `Telemetry` | Unified Domain | Comprehensive model with coordinates, azimuth, speed, and altitude. |
| **Geospatial** | `GeoJson` | **RFC 7946** | `GeoPoint`, `GeoFeature`, and `GeoFeatureCollection` models. `Coordinates.toGeoPoint()` reorders to GeoJSON's longitude-first position. |
| **SI Units** | `UnitOfMeasure` | SI / Imperial | Definitions for meters, liters, bytes, etc. |
| | `MetricPrefix` | SI Prefixes | Scaling factors from `Quetta` to `Quecto`. |
| **Identifiers** | `Url` | **RFC 3986** | Uniform Resource Locators (Web). |
| | `Urn` | **RFC 8141** | Uniform Resource Names (Persistent IDs). |
| | `GeoUri` | **RFC 5870** | Geographic 'geo' URI scheme. |
| **Mathematics** | `BigInteger` | Pure Kotlin | Arbitrary-precision integer math support. |
| | `BigDecimal` | Pure Kotlin | Arbitrary-precision decimal math with rounding support. |
| **Utilities** | `BitSet` | Multiplatform | Space-efficient storage for bit-level flags. |
| | `BankersValue` | Half-to-Even | Precision math with bias-free rounding rules. |
| **Control Flow** | `Outcome` | Sealed (KMP-safe) | Success-or-failure result Swift can read as data, unlike `kotlin.Result`. Reads like `Result`: `getOrNull`, `getOrThrow`, `getOrElse`, `fold`, `map`, `recover`. |

## 🚀 Quick Usage

### 🌎 Domain Fundamentals
- **Locales**: `Locale.current` or `localeFor("fr-CH")`. Three-letter codes normalize to the two-letter form where one exists (`eng-CA` is `en-CA`), and languages with only a three-letter code keep it (`hur-CA`, `moh-CA`).
- **Money**: `Money(12.50, Currency.Usd)` or `Money(BigDecimal("1.23456"), Currency.Eur)`.
- **Telemetry**: `Telemetry(coords, speed = 2.5.mps, azimuth = 90.degrees)`.

### 📏 Quantitative & SI
- **Distance**: `100.meters` or `5.kilometers`.
- **Units**: `UnitOfMeasure.Litre.symbol` ("L"), `MetricPrefix.Kilo`.

### 🔗 RFC Compliant Identifiers
- **Identifiers**: `Url("https://pkg.dev")`, `Urn("urn:uuid:...")`.
- **Geo**: `GeoUri(45.5, -122.6)` (**RFC 5870**).

### 🔢 Precision Math
- **Arbitrary Precision**: `BigInteger("999999999999999999999999")` or `BigDecimal("123.456")`.
- **Rounding**: `BigDecimal("1.255").setScale(2, RoundingMode.HALF_EVEN)` -> `1.26`.

### ✅ Success or Failure
- **Outcome**: `runOutcome { parse(input) }` returns `Outcome.Success` or `Outcome.Failure`; `when` over the two, or use `fold`, `map`, `recover`, `getOrNull`, `getOrElse`.
- Unlike `kotlin.Result` it is a sealed class, so Swift and JavaScript callers can read the failure as data. It otherwise reads as `Result` does — same members, same callback arguments — so it stands in for one where `Result` cannot cross the language boundary. See [ADR-0004](docs/knowledge/decisions/outcome-over-kotlin-result.md).

### 🗺️ GeoJSON
- **GeoJSON**: `GeoPoint(45.5, -122.6, 100.0).toGeoJson()` (**RFC 7946**).

---
## 🌐 Localized Display Names

`Locale.displayName` from the bundled resource data is always **English**. To show a locale's name in the end user's own language:

```kotlin
localeFor("bn")?.localizedDisplayName() // "bengali" for a French user, "ベンガル語" for a Japanese user
```

Rather than bundling a full translation matrix (~90 × 90 names) into every app, this delegates to the CLDR data each platform already ships — `java.util.Locale` (JVM/Android), `NSLocale` (Apple), `Intl.DisplayNames` (JS/Wasm). Bundled resource files aren't viable everywhere: browsers can't read files synchronously, and klibs can't deliver resources into an iOS app bundle.

### Completeness, not consistency

This is the one place the library does **not** promise every platform the same answer, and the reason is measured rather than assumed. Of the locale names that the JVM, Apple and a browser can all produce, they disagree on **40.8%** between Apple and the browser, and **9.6%** between the JVM and Apple. Not near-misses: `nl-BE` is "Nederlands (België)" on two platforms and "Vlaams" on the third. That is CLDR version skew between operating systems and browsers, and delegation cannot remove it.

So the goal here is **completeness** — every locale gets a name in the reader's language — and not **consistency**, which would mean bundling the full translation matrix into every artifact. That costs roughly 107 KB gzipped on web and mobile to fix a problem those platforms do not have, since they already ship the data. Elsewhere in this library identical behaviour everywhere is the point; for display names the price was judged wrong, deliberately.

**What that means for you:**
- **Never depend on the exact string.** Compare locales, not their rendered names. A snapshot test or a cache key built on one will differ across targets.
- **`localizedDisplayName` never returns `null`** — the worst case is the English `displayName`. That fallback is silent, so use **`localizedDisplayNameOrNull`** when showing the wrong language matters more than showing nothing: it returns `null` where the platform has no data, instead of quietly handing back English.
- **Coverage varies by platform and the holes differ.** The platforms lack different pairs — the JVM has no Inuktitut, Apple has some; Apple is thin on Igbo where the JVM is not — and a bundled table fills what one platform has and another lacks.
- **Some languages cannot be a display language yet.** No platform and no CLDR release has display data in most Canadian Indigenous languages, so a name rendered *in* Halkomelem or Mohawk is almost always the English one. Names *of* them in other languages are available.
- **Linux has no system CLDR at all, and Windows names a locale only in the user's interface language**, so both answer from a bundled copy of the whole matrix.
- **Browsers need `Intl.DisplayNames`**, available since roughly 2020; older environments fall back to English.

See [ADR-0005](docs/knowledge/decisions/completeness-over-consistency-for-display-names.md) for the decision and the measurements, [ADR-0003](docs/knowledge/decisions/localized-display-names-via-platform-cldr.md) for the original delegation rationale, and issue [#20](https://github.com/aughtone/aughtone-types/issues/20) for gap-filling work.

---
## 🧪 Verification & Parity

To ensure mathematical precision and behavior consistency, this library employs rigorous **Differential Parity Testing** against standard baseline libraries:

- **JVM Baseline**: Parity verified against standard JDK types (`java.math.BigInteger` and `java.math.BigDecimal`).
- **KMP Baseline**: Parity verified against the official Multiplatform [Ionspin BigNum](https://github.com/ionspin/kotlin-multiplatform-bignum) library.

### ⚡ Performance

`BigInteger` and `BigDecimal` are benchmarked against the JDK types. Figures are relative to `java.math`, so **1.0x is parity and below 1.0x is faster than the JDK**.

| Values of 40 digits or more | vs `java.math` |
|---|---|
| Division, remainder, modulo | **0.5x – 0.8x** |
| Bitwise operations | **0.5x – 0.8x** |
| Text conversion (`toString`, parsing) | **0.8x** – 3.4x |
| Scaling, rounding, `BigDecimal` division | **0.9x** – 1.2x |
| Add, subtract, multiply, shifts | 1.2x – 2.9x |

Small values are the exception, and deliberately so: the JDK keeps any `BigDecimal` under 19 digits in a `long`, so it answers `toDouble` on one by reading a field. There is no equivalent fast path here, and short-value operations run from several times to two orders of magnitude slower as a result. Two other costs are worth knowing: `modPow` is around 5x, lacking Montgomery reduction, and comparing two `BigDecimal` values of *different* scale is quick only when their magnitudes differ enough to settle it without aligning them — equal scales, the common case, beat the JDK.

Run them yourself with `./gradlew :benchmarks:benchmark`. Ratios hold reasonably across machines; absolute throughput does not, so the benchmarks report both.

