package io.github.aughtone.types.locale

/**
 * The language tag a POSIX environment names for messages, or `null` if it names none.
 *
 * The variables are taken in POSIX precedence: the first of [lcAll], [lcMessages] and [lang] that is
 * set and not empty decides, and the ones behind it are not consulted. A value such as
 * `de_DE.ISO-8859-15@euro` loses its codeset and modifier and becomes `de-DE`. The `C` and `POSIX`
 * locales, with or without a codeset, name no language and give `null`, as does nothing being set.
 *
 * Pure, so it is shared here and tested on every target; [currentPosixLocale] builds the Linux
 * current locale on it.
 */
internal fun posixLocaleTag(lcAll: String?, lcMessages: String?, lang: String?): String? {
    val value = listOf(lcAll, lcMessages, lang).firstOrNull { !it.isNullOrEmpty() } ?: return null
    val name = value.substringBefore('.').substringBefore('@')
    if (name.isEmpty() || name == "C" || name == "POSIX") return null
    return name.replace('_', '-')
}

/**
 * The locale a POSIX environment stands for when it names none: nothing set, `C` or `POSIX`.
 *
 * `en-US`, which is what the JVM reports on Linux in the same environment and what ICU maps `C` and
 * `POSIX` to. Every other platform always reports a locale, so without this default Linux would be
 * the one target where [Locale.current] throws in an ordinary container, CI job or service.
 */
internal const val POSIX_DEFAULT_LOCALE_TAG = "en-US"

/**
 * The current locale of a POSIX environment: the one [posixLocaleTag] names, else the caller's
 * [fallbackTag], else [POSIX_DEFAULT_LOCALE_TAG]. A variable naming a malformed tag counts as naming
 * nothing.
 *
 * Pure, so it is shared here and tested on every target; the Linux `currentNativeLocale` feeds it
 * the environment.
 */
internal fun currentPosixLocale(lcAll: String?, lcMessages: String?, lang: String?, fallbackTag: String?): Locale? =
    currentLocaleFrom(
        deviceTag = posixLocaleTag(lcAll, lcMessages, lang),
        fallbackTag = fallbackTag ?: POSIX_DEFAULT_LOCALE_TAG,
    )
