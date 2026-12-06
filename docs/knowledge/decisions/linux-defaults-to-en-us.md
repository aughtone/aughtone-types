# Linux Defaults To en-US When The Environment Names No Locale

ADR-0009 · 2026-12-06 · Status: accepted
Keywords: Locale.current throws on Linux, currentOrNull null on Linux, LANG=C, POSIX locale, unset LANG
          in a container, CI, systemd, cron, why en-US on Linux, Currency.current USD on Linux,
          inventing a locale
Measured against: eclipse-temurin 21 JRE on Debian, linux/amd64, in Docker, 2026-12-06.

## Context

Linux reads its current locale from `LC_ALL`, `LC_MESSAGES` and `LANG`. Since 4.2.0 (#46) an environment that names none — nothing set, `C` or `POSIX` — gave no locale, so `Locale.current` threw and `currentOrNull` was `null`. That replaced a worse answer, a locale with the language `c`, and the stated principle was not to invent a locale.

Two facts weighed against keeping it:

- **Linux was the only platform that ever reported nothing.** Apple, Android, Windows and the browsers always report a locale. The JVM on Linux, in the same environment, reports `en-US` for nothing set, `C` and `POSIX` (and `en` for `C.UTF-8`), measured; ICU maps `C` and `POSIX` to `en-US-POSIX`.
- **An environment naming no locale is ordinary on Linux.** Containers, CI runners, services and scheduled jobs commonly run that way. In all of them `Locale.current`, and every `displayName` read through it, threw on Linux and worked on every other target.

The `C` locale is not languageless in practice either: glibc's messages and formats in it are English.

## Decision

**On Linux, an environment that names no locale gives `en-US`.** The order is the environment's locale, then a fallback the caller passes to `currentNativeLocale`, then `en-US`. A variable naming a malformed tag counts as naming none. `Locale.current` therefore no longer throws on Linux, `currentOrNull` is never `null` there, and `Currency.current` gives `USD` in such an environment.

The principle "do not invent a locale" still holds where a user's setting exists and cannot be read. It was never meant for an environment that set none, where every other runtime, including the JVM on the same machine, already answers `en-US`.

## Alternatives that lost

- **Keep throwing.** Honest about the environment, but it makes Linux the one target where ordinary deployments fail, and consumers each paper over it with their own default, differently.
- **Default to `en`, without a region.** Matches the JVM's `C.UTF-8` answer, but `Currency.current` would still throw for want of a country, and `en-US` is what the JVM, ICU and every other platform fall back to.
- **Read the system-wide default, `/etc/default/locale` or `localectl`.** It describes the machine, not the process, is absent in most containers, and is not what any other runtime consults.

## Consequences

**Easier.** Code that reads the current locale behaves on Linux as it does everywhere else, in containers and CI included.

**Harder.** On Linux, `null` from `currentOrNull` can no longer detect an unset environment, and an unset environment cannot be told from a user who chose `en-US`; code that needs to know reads `LANG` itself. It is a behaviour change with no compile error, reversing the 4.2.0 behaviour, and the changelog says so.

## Corrections
