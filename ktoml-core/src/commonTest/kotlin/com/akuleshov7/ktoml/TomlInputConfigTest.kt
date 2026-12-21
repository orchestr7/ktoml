package com.akuleshov7.ktoml

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TomlInputConfigTest {
    @Test
    fun currentConstructorKeepsTableRedefinitionOption() {
        assertTrue(TomlInputConfig().allowTableRedefinition)
        assertTrue(TomlInputConfig(ignoreUnknownNames = true).allowTableRedefinition)
        assertFalse(TomlInputConfig(allowTableRedefinition = false).allowTableRedefinition)
    }

    @Test
    fun currentCopyPreservesTableRedefinitionOption() {
        val config = TomlInputConfig.compliant()

        assertEquals(config, config.copy())
        assertFalse(config.copy(ignoreUnknownNames = true).allowTableRedefinition)
        assertFalse(config.copy(false, false, false, true, false, false).allowTableRedefinition)
        assertTrue(config.copy(allowTableRedefinition = true).allowTableRedefinition)
    }

    @Test
    fun explicitNullsIsDisabledByDefaultAndInCompliantMode() {
        assertFalse(TomlInputConfig().explicitNulls)
        assertFalse(TomlInputConfig.compliant().explicitNulls)
        assertTrue(TomlInputConfig(explicitNulls = true).explicitNulls)
    }

    @Test
    fun copyPreservesExplicitNulls() {
        val config = TomlInputConfig(explicitNulls = true, allowTableRedefinition = false)

        assertEquals(config, config.copy())
        assertTrue(config.copy(ignoreUnknownNames = true).explicitNulls)
        assertTrue(config.copy(false, false, false, true, false, false).explicitNulls)
        assertTrue(config.copy(false, false, false, true, false, false, true).explicitNulls)
        assertFalse(config.copy(explicitNulls = false).explicitNulls)
    }
}
