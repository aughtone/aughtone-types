package io.github.aughtone.types.locale

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.toKString
import platform.posix.getenv

/**
 * The locale `LC_ALL`, `LC_MESSAGES` or `LANG` names, else [fallbackTag], else `en-US` when the
 * environment names none, as the JVM does on Linux. See [currentPosixLocale].
 */
@OptIn(ExperimentalForeignApi::class)
actual fun currentNativeLocale(fallbackTag: String?): Locale? = currentPosixLocale(
    lcAll = getenv("LC_ALL")?.toKString(),
    lcMessages = getenv("LC_MESSAGES")?.toKString(),
    lang = getenv("LANG")?.toKString(),
    fallbackTag = fallbackTag,
)

actual fun localeForNative(languageTag: String): Locale? {
    // Linux does not provide a standard native API to look up arbitrary locale data without side effects.
    // We fall back to the shared resource map.
    return localeFor(languageTag)
}
