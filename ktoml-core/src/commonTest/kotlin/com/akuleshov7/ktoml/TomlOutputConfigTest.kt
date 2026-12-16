package com.akuleshov7.ktoml

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TomlOutputConfigTest {
    @Test
    fun nullLiteralsAreAllowedByDefaultButNotInCompliantMode() {
        assertTrue(TomlOutputConfig().allowNullValues)
        assertTrue(TomlOutputConfig(TomlIndentation.TAB, false, true, false, false).allowNullValues)
        assertFalse(TomlOutputConfig.compliant().allowNullValues)
        assertTrue(TomlOutputConfig.compliant().ignoreNullValues)
    }

    @Test
    fun copyPreservesNullLiteralPolicy() {
        val config = TomlOutputConfig.compliant()

        assertEquals(config, config.copy())
        assertFalse(config.copy(indentation = TomlIndentation.TAB).allowNullValues)
        assertFalse(config.copy(TomlIndentation.TAB, false, true, false, false).allowNullValues)
        assertTrue(config.copy(allowNullValues = true).allowNullValues)
    }
}
