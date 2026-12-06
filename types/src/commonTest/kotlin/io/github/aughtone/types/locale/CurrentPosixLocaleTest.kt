package io.github.aughtone.types.locale

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The Linux current locale, from the environment it is given. An environment naming no locale gives
 * `en-US`, as the JVM does on Linux, unless the caller supplies a fallback.
 */
class CurrentPosixLocaleTest {

    private fun current(lcAll: String? = null, lcMessages: String? = null, lang: String? = null, fallbackTag: String? = null) =
        currentPosixLocale(lcAll, lcMessages, lang, fallbackTag)?.languageTag

    @Test
    fun `the environment's locale wins`() {
        assertEquals("fr-CA", current(lang = "fr_CA.UTF-8"))
        assertEquals("de-DE", current(lang = "fr_CA.UTF-8", fallbackTag = "en-GB", lcMessages = "de_DE.UTF-8"))
    }

    @Test
    fun `nothing set gives en-US`() {
        assertEquals("en-US", current())
    }

    @Test
    fun `the C and POSIX locales give en-US`() {
        assertEquals("en-US", current(lang = "C"))
        assertEquals("en-US", current(lang = "C.UTF-8"))
        assertEquals("en-US", current(lang = "POSIX"))
        assertEquals("en-US", current(lcAll = "C", lang = "fr_CA.UTF-8"))
    }

    @Test
    fun `a malformed locale gives en-US`() {
        assertEquals("en-US", current(lang = "not a locale"))
    }

    @Test
    fun `the caller's fallback wins over the default`() {
        assertEquals("en-GB", current(fallbackTag = "en-GB"))
        assertEquals("fr-CA", current(lang = "C", fallbackTag = "fr-CA"))
    }

    @Test
    fun `the default is the shipped en-US locale`() {
        assertEquals(localeFor("en-US"), currentPosixLocale(null, null, null, null))
    }
}
