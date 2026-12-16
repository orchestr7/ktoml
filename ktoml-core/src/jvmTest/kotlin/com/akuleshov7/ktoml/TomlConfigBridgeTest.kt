package com.akuleshov7.ktoml

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Hidden constructor and `copy` bridges keep binaries compiled before `TomlInputConfig.explicitNulls` was added
 * linking. Hidden declarations are invisible to Kotlin sources,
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

}
