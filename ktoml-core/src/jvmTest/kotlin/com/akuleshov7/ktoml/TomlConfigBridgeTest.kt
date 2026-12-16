package com.akuleshov7.ktoml

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Hidden constructor and `copy` bridges keep binaries compiled before `TomlInputConfig.explicitNulls` and
 * `TomlOutputConfig.allowNullValues` were added linking. Hidden declarations are invisible to Kotlin sources,
 * so they are invoked through their JVM signatures, including the default-argument entry points.
 */
class TomlConfigBridgeTest {
    private val boolean = Boolean::class.javaPrimitiveType!!
    private val int = Int::class.javaPrimitiveType!!
    private val defaultMarker = Class.forName("kotlin.jvm.internal.DefaultConstructorMarker")

    @Test
    fun inputConfigWithoutExplicitNulls() {
        val type = TomlInputConfig::class.java
        val sevenBooleans = Array(7) { boolean }
        val expected = TomlInputConfig(true, false, true, false, true, false, allowTableRedefinition = false)

        assertEquals(expected, type.getConstructor(*sevenBooleans).newInstance(true, false, true, false, true, false, false))
        assertEquals(
            TomlInputConfig(ignoreUnknownNames = true),
            type.getConstructor(*sevenBooleans, int, defaultMarker)
                .newInstance(true, false, false, false, false, false, false, 0b1111110, null),
        )

        val strict = TomlInputConfig(explicitNulls = true)
        val copy = type.getMethod("copy", *sevenBooleans)
        assertEquals(strict.copy(allowTableRedefinition = false), copy.invoke(strict, false, true, true, true, true, false, false))
        val copyDefault = type.getMethod("copy\$default", type, *sevenBooleans, int, Any::class.java)
        assertEquals(
            strict.copy(ignoreUnknownNames = true),
            copyDefault.invoke(null, strict, true, false, false, false, false, false, false, 0b1111110, null),
        )
    }

    @Test
    fun outputConfigFromUpstream071() {
        val type = TomlOutputConfig::class.java
        val indentation = TomlIndentation::class.java
        val fourBooleans = Array(4) { boolean }

        assertEquals(
            TomlOutputConfig(TomlIndentation.TAB, false, false, true, true),
            type.getConstructor(indentation, *fourBooleans).newInstance(TomlIndentation.TAB, false, false, true, true),
        )
        assertEquals(
            TomlOutputConfig(ignoreDefaultValues = true),
            type.getConstructor(indentation, *fourBooleans, int, defaultMarker)
                .newInstance(null, false, false, true, false, 0b10111, null),
        )

        val compliant = TomlOutputConfig.compliant()
        val copy = type.getMethod("copy", indentation, *fourBooleans)
        assertEquals(
            compliant.copy(indentation = TomlIndentation.TAB, explicitTables = true),
            copy.invoke(compliant, TomlIndentation.TAB, false, true, false, true),
        )
        val copyDefault = type.getMethod("copy\$default", type, indentation, *fourBooleans, int, Any::class.java)
        assertEquals(
            compliant.copy(explicitTables = true),
            copyDefault.invoke(null, compliant, null, false, false, false, true, 0b01111, null),
        )
    }
}
