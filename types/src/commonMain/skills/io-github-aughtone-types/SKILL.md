---
name: io-github-aughtone-types
description: >-
  Hold money without losing cents to Double: ISO 4217 currency by code or
  locale, minor units, banker's half-even rounding. Shared value types for
  Kotlin Multiplatform — JVM, Android, iOS, macOS, JS, Wasm, Linux, Windows —
  alike on each. Arbitrary-precision decimals and big integers off the JVM;
  GPS latitude and longitude, distance between two points, move a point by
  distance and bearing; distance, speed, altitude and compass heading with
  accuracy; GeoJSON points, polygons and features validated on decode, with
  winding order and bounding boxes; parse and compare URLs, URIs, URNs and
  geo URIs, build a URL with query parameters, percent-encode or URL-encode
  text; BCP 47 locales named in the reader's own language; units of measure
  and SI prefixes by symbol; a bit set and a lazy map; and Outcome, a sealed
  success-or-failure result standing in for kotlin.Result, a value class
  Swift cannot take apart. Models values; does not render them — for "1.5
  km", "$12.50" or "3 days ago" use io.github.aughtone:format-readable.
license: Apache-2.0
metadata:
  version: "4.4.0"
  repository: https://github.com/aughtone/aughtone-types
---

# Aught One Types

## What it solves

Cross-platform code needs the same handful of value types over and over: an amount of money that does not lose half a cent, a position on the earth, a length or a speed with a unit attached, a web address you can compare for equality, a language and region, a number too big for `Long`. Each one has a standard that says what it means, and each one is usually reimplemented per project with the standard half-remembered.

This library provides those types once, for every Kotlin target, with the standards actually applied: ISO 4217 for currency, BCP 47 for locales, RFC 7946 for GeoJSON, RFC 3986 for URIs, RFC 8141 for URNs, RFC 5870 for geo URIs. Arbitrary-precision arithmetic is pure Kotlin rather than a JVM shim, so `BigDecimal` means the same thing on iOS and in a browser as it does on the server.

Types are `@Serializable` with explicit `@SerialName` on every property, so the wire format is stable across renames and identical on every platform.

## How it is meant to be used

**Construct, compare and serialize.** Most callers only need the types themselves.

```kotlin
val cad = currencyFor("CAD")!!                    // by ISO 4217 code
val price = Money(BigDecimal("12.50"), cad)
val here = Coordinates(latitude = 45.42, longitude = -75.69)
val trip = Distance(meters = 1500.0)

Json.encodeToString(price)
```

`currencyFor` is overloaded: given a `String` it looks up an ISO 4217 code, and given a `Locale` it resolves the currency of that locale's country, so `en-IN` and `ta-IN` are both `INR` and a bare `en` gives `null`. `Currency.getCurrency(locale)` is the same lookup as the second, and `availableCurrencies()` lists them all.

**Parse text into a type, and get a typed failure when it is not one.** Every parser has a throwing form and an `OrNull` form; malformed input raises `UriParseException`, which extends `IllegalArgumentException`.

```kotlin
val site = url("https://example.com/a?b=c")     // throws UriParseException
val maybe = urlOrNull(userInput)                 // null instead
val geo = geoUri("geo:48.2,16.3")
```

**Carry failure as data rather than as an exception**, which is what `Outcome` is for. It is the stand-in for `kotlin.Result` in multiplatform code: `Result` is a `value class` over `Any?`, which has no stable representation outside Kotlin, so a failure returned from shared code reaches a Swift caller as an opaque box it cannot take apart. `Outcome` is a sealed class and compiles to an ordinary class hierarchy on every target, so Swift branches on the concrete type and reads the payload. Kotlin/JS and Kotlin/Wasm callers get the same benefit within Kotlin; this library exports nothing to plain JavaScript.

```kotlin
when (val result = runOutcome { url(userInput) }) {
    is Outcome.Success -> use(result.data)
    is Outcome.Failure -> report(result.message)
}
```

**Write it as you would write `Result`.** `isSuccess`, `isFailure`, `getOrNull()`, `getOrThrow()`, `exceptionOrNull()`, `fold`, `map`, `mapCatching`, `onSuccess`, `onFailure`, `recover`, `getOrElse` and `getOrDefault` all take what `Result`'s take and return what `Result`'s return, and every failure callback receives the `Throwable` itself. Two deliberate differences: a `Success` carries **`data`**, not `value`; and `Outcome.Failure.message` is a non-null convenience that `Result` has no counterpart for.

`runOutcome` is the `runCatching` of this package, with the trap fixed: it re-throws `CancellationException` rather than capturing it, so wrapping suspending work never swallows coroutine cancellation. It is `inline` and not `suspend`, so it carries no coroutines dependency. `mapCatching` behaves the same way.

`Outcome` is the one type here that is **not** `@Serializable` — it holds a live `Throwable`. Collapse it with `fold` before persisting or sending it.

## Invariants and traps

**`Coordinates` and `GeoPoint` take their arguments in opposite orders.** `Coordinates(latitude, longitude)` follows the conversational order; `GeoPoint(longitude, latitude)` follows RFC 7946, which puts longitude first. Both parameters are `Double`, so swapping them compiles and puts the point in the wrong hemisphere. Use **`Coordinates.toGeoPoint()`** to convert between them rather than reordering by hand, use named arguments when constructing either, and remember that anything GeoJSON is longitude-first. The symptom of getting it wrong is a point that serializes and validates cleanly and plots in the sea.

**`Money` equality ignores scale, but serialization preserves it.** `Money(5.1, usd) == Money(5.10, usd)` is `true`, because no arithmetic here can make two spellings of one amount differ in value. The stored scale is untouched and still serialized, so **two equal amounts can serialize differently**. Compare `value.scale` explicitly to ask whether two amounts were *written* the same way. `BigDecimal` is unaffected and keeps JDK-style scale-sensitive equality. `BigDecimal.toString()` writes what `java.math.BigDecimal` does, so a negative scale or a value below `0.000001` prints in scientific notation, `"1.23E+4"` or `"1E-7"`; `toPlainString()` never uses an exponent.

**Every `Money` operation across two currencies throws.** `plus`, `minus`, `times`, `div` and `compareTo` all raise `IllegalArgumentException` rather than inventing an answer, so **sorting or summing a mixed-currency list is a runtime failure, not a compile error**. The symptom is an exception from `sorted()`, `max()`, `sum()` or a `TreeMap` on a collection that looked homogeneous.

**`Currency` equality is its ISO 4217 code, and nothing else.** `name`, `symbol`, `number`, `digits`, `obsolete` and `replacedBy` take no part, so two instances describing one currency are one value however they were built — the bundled map, a platform lookup, a decoded payload with a different `name`. The symptoms to expect: a `Set` or `distinct()` over currencies collapses entries you can see are textually different, `Currency("USD", 840, 2, "Dollar", "US$") == usd` is `true`, and a map keyed by `Currency` finds a value under an instance you did not put there. Compare the individual properties where presentation is what you care about. Every `Money` operation defers to this, `equals` and `compareTo` included. Before 4.1.0 `Currency` compared all seven fields, so amounts from different sources added fine and then threw from `sorted()`.

**`Locale` equality is its `languageTag`, and `displayName` takes no part.** A locale from the shipped table and one decoded from a payload that named it in French are the same value in a `Set` and as a map key; compare `displayName` explicitly where the name matters. Codes are case-normalized however a `Locale` is made, decoding included, so `Locale("EN", "us", displayName = ...)` is `en-US`, and a blank region, script or variant counts as absent.

**Neither `Locale` nor `Currency` is a data class, so neither has `copy` or `componentN`.** Code written against an earlier release that calls `locale.copy(regionCode = "FR")` or destructures a `Currency` no longer compiles. `copy` was removed on purpose: changing a code kept a name or symbol that described something else, so `enUs.copy(regionCode = "FR")` was `en-FR` named "English (United States)". Build a new value with `Locale(...)` or `Currency(...)` — the companion's `invoke`, which reads like a constructor call — or look one up with `localeFor`, `parseLocale` or `currencyFor`. Both print as their tag or code, so `toString()` is `"en-US"` or `"USD"`.

**`displayName` is in the user's current language, and changes with it.** It reads `Locale.currentOrNull` each time, so on a French device `localeFor("de-DE")!!.displayName` is "allemand (Allemagne)", not "German (Germany)". It is this library's own name first — the shipped table's in English, the bundled translations otherwise — then the platform's, then English, and the bare codes only for a subtag nothing can name. The symptom of assuming English is a test or a log that passes on one machine and fails on another. Pass `displayIn` to `localizedDisplayName` for a fixed language, English included, and never compare, key on or snapshot a name: compare locales, which are equal by tag.

**A locale this library does not ship keeps its codes and still gets a name.** `parseLocale("kok-IN")`, and `Locale.current` on a device set to Konkani, is `kok-IN`: "Konkani (India)" to an English reader on every target, from CLDR's English names bundled here, and "कोंकणी (भारत)" to a Konkani reader wherever the platform has that data.

**`Distance` and `Speed` reject negative results instead of clamping them.** `Distance(3.0) - Distance(5.0)` throws; it does not return zero. The same applies to negative scalars in `Speed.times` and `Speed.div`, and to a negative divisor on `Distance`. Guard the call, or compare first, when operands may arrive in either order. A zero distance or speed is perfectly valid — only going below zero is refused.

**`Locale.current` keeps the device's region even where no shipped locale has it.** A device set to `en-ZW` gets English in Zimbabwe, `en-ZW`, not plain `en`, so `Currency.current` finds its currency; the locale is then not one `availableLocales()` lists, though it equals `localeFor` of its tag whenever that tag is shipped.

**`Locale.current` and `Currency.current` throw when the platform cannot say.** Both are `requireNotNull` over a platform lookup, so they raise `IllegalArgumentException` rather than defaulting to English or USD. The exception is Linux, the one platform where an ordinary environment names no locale: there, nothing set, `C` or `POSIX` gives `en-US`, and so `USD`, as the JVM does on Linux, and `currentOrNull` is never `null` — so it cannot detect an unset environment; read `LANG` for that. `Currency.current` also throws when the locale has no country, such as a bare `en`, because the currency comes from the country alone. That makes them a poor default argument, a poor property initialiser and a poor thing to read during composition. Use `Locale.currentOrNull` and `Currency.currentOrNull` where a sensible fallback exists, and keep the throwing form where none does — failing loudly beats silently rendering someone else's language.

**`UnitOfMeasure.findFirst` returns `null` for an ambiguous symbol** rather than guessing by declaration order. `findFirst("gal")` is `null`, because `Gallon` and `GallonImperial` both claim it and picking one silently is a twenty-percent error. The symptom is a `null` that reads as "unknown unit" when the truth is "more than one unit". Use `findAll(symbol)`, which returns every candidate — empty for unknown, more than one for ambiguous, so the two cases stay distinguishable. **Symbol lookup is case-sensitive**, which is how `GB` (gigabyte) and `Gb` (gigabit) name different units — so never lowercase a symbol before looking it up, or you get an empty list rather than a match.

**Invalid GeoJSON is rejected on construction *and* on deserialization.** Minimum position counts, positions of at least two elements, and closed linear rings of at least four positions are all enforced, so a payload that used to decode into a structurally invalid value now throws. Winding order is deliberately **not** enforced: RFC 7946 §3.1.6 tells parsers not to reject polygons that break the right-hand rule, so a clockwise exterior ring round-trips unchanged. Use `GeoPolygon.windingOf()` to inspect it and `rewound()` to correct it, or the `geoPolygon(...)` factory, which refuses bad winding at construction.

**URI types compare by the equivalence their specification defines, not member by member.** A `Urn`'s r-, q- and f-components take no part in equality, because RFC 8141 §3.1 requires they be ignored. `Uri` and `Url` treat scheme and host as case-insensitive and everything else as case-sensitive, per RFC 3986 §6.2.2.1. A `GeoUri` with no `crs` equals one with `"WGS84"`, per RFC 5870. The symptom is a count that comes out lower than expected: `distinct()`, a `Set` or a map key collapses values you can see are textually different, and two URNs differing only after `?+` or `#` become one entry. The value you supplied is preserved and serialized unchanged — only the comparison is normalized. A `Url` also refuses what `url()` would — an invalid scheme, an empty host, an unclosed IPv6 host, a port outside 0..65535 — when constructed and when decoded, so a payload carrying one fails to decode.

**`localizedDisplayName` and `displayName` fall back to English, silently.** Names come from this library's bundled names first and the platform's own CLDR after them — on Linux, which has no system CLDR, and Windows, which names a locale only in the user's interface language, both answer entirely from the bundled matrix. When neither can supply one the English name comes back with nothing marking it, so **the symptom is an English word appearing mid-sentence in an otherwise translated UI**, which looks like a missing translation in your own resources rather than in the platform's. Use **`localizedDisplayNameOrNull`** where showing the wrong language is worse than showing nothing: it returns `null` instead of English, so the choice is yours.

**The dialect form is opt-in.** `localizedDisplayName(displayIn, LanguageDisplay.Dialect)` gives CLDR's dedicated name where one exists, "Canadian French" or "Flemish", and the standard "French (France)" form otherwise; only 15 shipped locales have one, so a list mixes the two shapes and a variant sorts under its dialect name. `displayName` is always the standard form.

**Plain `sr` is Serbian in Cyrillic, as in CLDR.** Latin Serbian is `sr-Latn` and `sr-Latn-RS`, and `sh`, `hbs` and `sr-ME` resolve to it. Before 4.3.0 `sr` and `sr-RS` were Latin, so code or stored tags that meant Latin by `sr` now get Cyrillic: write `sr-Latn`.

**A three-letter language code becomes the two-letter one.** `parseLocale("eng-US").languageTag` is `"en-US"`, and `fre`, `ger` or `cre` come back as `fr`, `de` or `cr`, because BCP 47 requires the shortest code. The symptom is a tag you stored as text no longer matching the one you get back, so compare `Locale` values or normalize both sides through `parseLocale`. A language with only a three-letter code, such as `hur` or `moh`, keeps it.

**Never depend on the exact name.** Platforms disagree about wording on a large share of the names they all know — a browser and a native platform differ on roughly 40% — so `nl-BE` may be "Nederlands (België)" or "Vlaams" depending on where your code runs. Compare locales, never their rendered names, and keep them out of cache keys and snapshot tests.

**A `LazyMap` value function must be pure.** The cache is an immutable map behind an atomic reference, and under contention a value function may run more than once for the same key — the losing caller discards its own result and returns the winner's. Every caller observes the same value, so the symptom is never a wrong lookup: it is the side effect happening twice, a duplicate log line, a counter that over-counts, or work done and thrown away.

## What moved, and what it used to be called

**Removed in 4.0.0**, having been deprecated earlier:

- `Outcome.Error` and `Outcome.error(...)` are gone. They became `Outcome.Failure` and `Outcome.failure(...)` in 3.4.0, where the old names survived as deprecated aliases. `Outcome$Error` no longer exists as a class, so upgrading from 3.3.0 needs a clean rebuild rather than a code change.
- `Locale.toLanguageTag()` is gone; it has been the `Locale.languageTag` property since 2.2.0.
- `UnitOfMeasure.FoodCalorie` is gone. A food calorie *is* a kilocalorie — use `UnitOfMeasure.Kilocalorie`.
- `Distance.times(Distance)` is gone. Metres times metres is an area, and there is no area type.
- `LazyMap`'s `cache` constructor parameter is gone; the cache is internal.

**Changed shape in 4.0.0**, where old code may still compile:

- `Money` equality became numeric, so `5.1` now equals `5.10` where it did not before.
- `Distance` and `Speed` operators throw where they previously floored at zero. This reverses the 3.4.0 change, which had replaced throwing with clamping.
- `Distance.div(Distance)` now returns `Double` rather than `Distance`, because a ratio of two lengths is dimensionless. Call sites that store the result in a `Distance` stop compiling.
- `GeoBoundingBox` is no longer a `GeoGeometry`; RFC 7946 makes a bounding box a `bbox` member rather than a geometry. Use `toBbox()` for the RFC form. Exhaustive `when` expressions over `GeoGeometry` fail to compile.
- `GeoFeature.properties` is `JsonObject?`, was `Map<String, String>?`; `GeoFeature.id` is `JsonPrimitive?`, was `String?`. Read values with the accessors: `feature.stringProperty("name")`, and the `intProperty`, `doubleProperty`, `booleanProperty`, `objectProperty` and `arrayProperty` beside it.
- `Gallon.symbol` is `"US gal"`, was `"gal"`; `Calorie.symbol` is `"cal"` and `Kilocalorie.symbol` is `"kcal"`. Anything rendering `.symbol` produces different output, with no compile error.
- `UnitOfMeasure.findFirst` returns `null` on an ambiguous symbol, where it previously returned the first match by declaration order.

**Changed shape in 4.1.0**, breaking source compatibility. `Outcome` is aligned with `kotlin.Result`. Read this before the rename list, because **everything else here fails to compile and this one does not**:

- **A failure callback's `it.message` was a non-null `String` and is now the nullable `Throwable.message`.** The callbacks handed to `onFailure`, `fold`, `recover` and `getOrElse` now receive the `Throwable` itself rather than the `Outcome.Failure` wrapper, and `Outcome.Failure.message` — which still exists, and is still non-null — is no longer what `it` refers to. Inside a string template the old code keeps compiling and silently renders the text `null` for an exception carrying no message. `it.message ?: it.toString()` is the non-null equivalent, and is exactly what `Outcome.Failure.message` does. This is the entire silent-breakage surface of the change, and a list of renamed methods does not show it.

Then the renames, all of which the compiler finds, because the old names cease to exist rather than changing meaning:

- **`Outcome`'s accessors are renamed to `kotlin.Result`'s.** `dataOrNull` is now `getOrNull`, `dataOrThrow` is `getOrThrow`, and `dataOrElse` is `getOrElse`. There are no deprecated aliases — the old names are gone. `Success.data` is unchanged and is still `data`, not `value`.
- **A callback body reading `it.exception` becomes just `it`.** A read of `.exception` on an `Outcome.Failure` you reached by a type check or smart cast needs no change at all: `Failure.exception` is untouched. Only the callback parameter changed.
- **`Outcome.isSuccess`, `Outcome.isFailure`, `exceptionOrNull()` and `getOrDefault(default)`** are new, and match `kotlin.Result`.

**Grep your doc comments, not only your source.** A KDoc sample using the old API compiles nowhere, so nothing flags it, and it is the first thing the next reader copies. The first consumer to migrate found ten such samples against four genuine source breakages of the same shape.

**Changed behaviour in 4.1.0**, with no signature change:

- **`localizedDisplayName` was returning English for every locale on the JS target**, in 3.4.0 and 4.0.0, and now returns real translations. Anything rendering locale names on web will change output. The other targets are unaffected in kind, though a few names change where the JVM had been discarding script subtags.
- **`localizedDisplayNameOrNull`, `Locale.currentOrNull` and `Currency.currentOrNull`** are new. Nothing is removed and nothing is renamed.

**Changed behaviour in 4.2.0**, with no signature change:

- **A locale's currency comes from its country.** It used to match the whole tag against a short table, so `en-IN` or `fil-PH` gave `null` and `Currency.current` threw for them; now they give `INR` and `PHP`. `bg-BG` is `EUR`, and `BGN` is marked obsolete with `replacedBy` `EUR`.
- **A three-letter or deprecated language code normalizes to the two-letter one** in every lookup and in `parseLocale`: `eng-US` comes back as `en-US`, `mo` as `ro`, and `sh` as Serbian. A tag compared as text against one stored earlier may stop matching.
- **A shipped locale is found by its own `languageTag`.** `localeFor("zh-Hant-TW")` and `localeFor("sr-Latn-RS")` were `null`, and `resolveLocale` dropped the region from them; both now return the shipped locale.
- **Some display names that were English now report `null`** from `localizedDisplayNameOrNull`, where a platform had no name of its own in Tibetan, Inuktitut, Sundanese, Tajik or Javanese.
- **On Linux, `Locale.current` reads `LC_ALL`, `LC_MESSAGES` and `LANG`**, in that order, and throws under `LANG=C` or `POSIX`, where it used to return a locale with the language `c`.
- **Cree, Ojibwe, Inupiaq and 22 three-letter-only Canadian Indigenous languages** are new locales. Nothing is removed and nothing is renamed.

**Changed shape in 4.3.0**, which the compiler finds, except where marked:

- **`Locale` and `Currency` are not data classes.** `copy` and `componentN` are gone; build a new value with `Locale(...)` or `Currency(...)`, which call the companion's `invoke` and take the same arguments. Code already compiled against 4.2 keeps linking unless it calls `copy` or `componentN`. In Swift, construction is `Locale.Companion.shared.invoke(...)`.
- **In Swift, throwing calls are `throws`**, so a call to `url(value:)`, `Money.plus(other:)` or a validating constructor needs `try`. The number overloads lost their trailing underscores: `div(scalar_:)` is `div(count:)`, `plus(scalar_:)` is `plus(minorUnits:)`, and the `Int` and `Long` forms of `toDistance` and its siblings are not exported.
- **`localizedDisplayName` and `localizedDisplayNameOrNull` take a `languageDisplay` argument**, defaulting to the standard form, so Kotlin calls are unchanged and Swift calls pass it.

**Changed behaviour in 4.3.0**, with no compile error:

- **`Locale.displayName` is in the user's current language**, not English, and follows it when it changes. Code, tests or snapshots expecting English need `localizedDisplayName(displayIn = …)` with a fixed language.
- **`Locale` equality is the language tag alone**, so two locales named differently are one value. Codes are case-normalized on construction and decoding: `Locale("EN", "us", …)` is `en-US`, and a blank region, script or variant is absent. `toString()` is the tag, and `Currency.toString()` the code.
- **Plain `sr` and `sr-RS` are Serbian in Cyrillic**, where they were Latin; Latin Serbian is `sr-Latn` and `sr-Latn-RS`, and `sh`, `hbs` and `sr-ME` resolve to it.
- **A language-region tag resolves in its region's script**: `zh-MO`, and `zh-US`, `zh-GB` and `zh-AU`, give Traditional `zh-Hant`; `pa-PK` is Arabic-script Punjabi.
- **`Locale.current` keeps the device's region**, so `en-ZW` is English in Zimbabwe with its currency, not plain `en`, and may be a locale `availableLocales()` does not list. A locale the library does not ship keeps its codes and gets a real English name, "Konkani (India)", rather than its tag.
- **`BigDecimal.toString()` writes what `java.math.BigDecimal` does**, so a negative scale or a value below `0.000001` prints in scientific notation; `toPlainString()` is new.
- **`Url` refuses an invalid scheme, an empty host or a port outside 0..65535** when constructed and when decoded, so a payload carrying one fails to decode. `Distance` refuses a negative accuracy.

**Added in 4.3.0:** macOS arm64, Linux arm64 and Windows targets; `zh-Hant`, `sr-Latn`, `sr-Latn-RS`, `iu-Latn` and `iu-Latn-CA` locales; `LanguageDisplay` for the dialect form; `BigDecimal.toPlainString()`.

**Changed behaviour in 4.4.0**, with no compile error:

- **On Linux, `Locale.current` is `en-US` when the environment names no locale** — nothing set, or `LANG` or `LC_ALL` set to `C` or `POSIX` — where 4.2.0 and 4.3.0 threw. `currentOrNull` is never `null` on Linux, so it cannot detect an unset environment, and `Currency.current` there is `USD`.
- **Bundled locale names follow CLDR 49.0.0.** About 230 bundled names and 44 dialect names change wording, mostly spelling and capitalisation; 24 names now fall back to English and 81 pairs gain one. Off Linux and Windows most names still come from the platform, so a name compared as text can differ by target and by release: compare locales, never names.
- **A Traditional Chinese or Latin-script Serbian reader gets names on Linux and Windows**, including `zh-TW`, `zh-MO` and `sr-ME`, where it got English.
- **Built with Kotlin 2.5.0, and depends on kotlinx-serialization 1.13.0**, which a consumer receives through the API dependency.

**Earlier renames still worth knowing**, because code and training data predate them:

- GeoJSON types gained a `Geo` prefix in 3.0.0: `Point` is `GeoPoint`, `Polygon` is `GeoPolygon`, `Feature` is `GeoFeature`, and so on.
- `UnitOfMeasure` and `MetricPrefix` constants became PascalCase in 2.0.0: `KILOBYTE` is `Kilobyte`.
- The Apple framework is `AOTypesKit`; it was `AughtoneTypesKit` before 3.3.0.
- `localeFor(tag)` became a strict exact-match lookup in 2.2.0. For the BCP 47 fallback behaviour it used to have, use `resolveLocale(tag)`.

## What it is not for

This library models values. It does not format them for display, and it has no opinion about how a date, an amount or a distance should read in a sentence — that belongs in a formatting library.

It is not a datetime library. `kotlinx-datetime` is an `api` dependency and is exposed deliberately; instants, durations and time zones come from there.

It is not an internationalization framework. It carries locale and currency identity and can name a locale in the reader's language, but it does not translate anything else, and it does not promise the same wording on every platform.

It does no I/O, has no networking, and reads no files or resources at runtime.

## Calling it from other languages

**Kotlin is the consumer surface, on every target.** Kotlin callers need nothing beyond this file, whether they are on the JVM, Android, Kotlin/JS, Kotlin/Wasm, a native Apple target, Linux or Windows.

**Swift callers need one more page,** because the export renames and reshapes things. Every throwing function and constructor is annotated `@Throws`, so it is `throws` in Swift; the exceptions are `Locale.current` and `Currency.current`, which are properties and still terminate the process on failure, so use `currentOrNull`:

- [Calling it from Swift](references/swift.md)

**There is no hand-written-JavaScript surface.** No declaration carries `@JsExport`, so nothing in this library is reachable from plain JavaScript or TypeScript by name, and the generated type definitions do not describe it. The `js` and `wasmJs` targets are for **Kotlin** code compiled to those platforms, which sees the ordinary Kotlin API. That is also the sense in which `Outcome` helps a browser: Kotlin/JS code reads the sealed hierarchy, where a `kotlin.Result` would arrive as an opaque box.
