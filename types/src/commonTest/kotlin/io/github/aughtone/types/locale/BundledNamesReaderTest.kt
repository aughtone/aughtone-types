package io.github.aughtone.types.locale

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The bundled names serve a reader only in the script they are written in, looking a reader in a
 * non-default script up under its own script, reading the script a region implies as [resolveLocale] does, and find a locale however its tag was spelled.
 */
class BundledNamesReaderTest {

    @Test
    fun `a reader whose region implies another script is looked up under that script`() {
        assertEquals("sr-Latn", bundledNamesLanguage(parseLocale("sr-ME")))
        assertEquals("zh-Hant", bundledNamesLanguage(parseLocale("zh-MO")))
        assertEquals("zh-Hant", bundledNamesLanguage(Locale("zh", "TW", displayName = "x")))
        assertEquals("pa-Arab", bundledNamesLanguage(parseLocale("pa-PK")))
        assertEquals("sr", bundledNamesLanguage(localeFor("sr-RS")!!))
        assertEquals("zh", bundledNamesLanguage(parseLocale("zh-SG")))
    }

    @Test
    fun `a locale built without its script finds the bundled names of the shipped one`() {
        val bare = Locale("zh", "TW", displayName = "Chinese (Taiwan)")
        val afrikaans = localeFor("af")!!
        assertEquals(
            localeFor("zh-TW")!!.localizedDisplayNameOrNull(displayIn = afrikaans),
            bare.localizedDisplayNameOrNull(displayIn = afrikaans),
        )
    }
}
