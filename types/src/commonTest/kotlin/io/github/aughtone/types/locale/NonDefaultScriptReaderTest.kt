package io.github.aughtone.types.locale

import kotlin.test.Test
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * A reader in a language's non-default script gets names in that script on every target: Linux and
 * Windows from the bundled table, the rest from the platform. Never the default script's names, and
 * never English.
 */
class NonDefaultScriptReaderTest {

    private val german = localeFor("de")!!

    @Test
    fun `a Traditional Chinese reader gets a Traditional name`() {
        for (reader in listOf("zh-Hant", "zh-TW")) {
            val name = assertNotNull(german.localizedDisplayNameOrNull(displayIn = localeFor(reader)!!), reader)
            assertNotEquals("德语", name, reader) // Simplified
            assertTrue(name.startsWith("德"), "$reader: $name")
        }
    }

    @Test
    fun `a Latin Serbian reader gets a Latin name`() {
        for (reader in listOf("sr-Latn", "sr-Latn-RS")) {
            val name = assertNotNull(german.localizedDisplayNameOrNull(displayIn = localeFor(reader)!!), reader)
            assertTrue(name.none { it in 'Ѐ'..'ӿ' }, "$reader got Cyrillic: $name")
            assertTrue(name.startsWith("nema", ignoreCase = true), "$reader: $name")
        }
    }
}
