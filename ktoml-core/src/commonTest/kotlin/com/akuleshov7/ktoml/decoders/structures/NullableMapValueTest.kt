package com.akuleshov7.ktoml.decoders.structures

import com.akuleshov7.ktoml.Toml
import com.akuleshov7.ktoml.TomlInputConfig
import com.akuleshov7.ktoml.exceptions.ParseException
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/**
 * Maps with nullable values used to fail with an internal AST error, even when every value was non-null.
 */
class NullableMapValueTest {
    @Serializable
    data class Strings(val m: Map<String, String?>)

    @Serializable
    data class Inner(val v: Long)

    @Serializable
    data class Tables(val m: Map<String, Inner?>)

    @Serializable
    data class Lists(val m: Map<String, List<String>?>)

    @Serializable
    data class Wrapper(val a: Long, val m: Map<String, Long?>)

    private val compliant = Toml(inputConfig = TomlInputConfig.compliant())

    @Test
    fun nonNullValues() {
        listOf(Toml, compliant).forEach { format ->
            assertEquals(Strings(mapOf("k" to "v", "j" to "w")), format.decodeFromString("[m]\nk = \"v\"\nj = \"w\""))
            assertEquals(Tables(mapOf("a" to Inner(1))), format.decodeFromString("[m.a]\nv = 1"))
            assertEquals(Lists(mapOf("a" to listOf("x"))), format.decodeFromString("[m]\na = [\"x\"]"))
            assertEquals(mapOf("a" to "x"), format.decodeFromString<Map<String, String?>>("a = \"x\""))
        }
    }

    @Test
    fun nullValuesInLenientMode() {
        assertEquals(Strings(mapOf("k" to null, "j" to "x")), Toml.decodeFromString("[m]\nk = null\nj = \"x\""))
        assertEquals(Strings(mapOf("k" to null)), Toml.decodeFromString("[m]\nk = "))
        assertEquals(Lists(mapOf("a" to listOf("x"), "b" to null)), Toml.decodeFromString("[m]\na = [\"x\"]\nb = null"))
        assertEquals(mapOf("a" to "x", "b" to null), Toml.decodeFromString<Map<String, String?>>("a = \"x\"\nb = null"))
        assertFailsWith<ParseException> { compliant.decodeFromString<Strings>("[m]\nk = null") }
    }

    @Test
    fun roundTrip() {
        listOf(
            Wrapper(1, mapOf("x" to 2, "y" to null)),
            Wrapper(1, emptyMap()),
        ).forEach { value ->
            assertEquals(value, Toml.decodeFromString(Toml.encodeToString(value)))
        }
        val nonNull = Wrapper(1, mapOf("x" to 2))
        assertEquals(nonNull, compliant.decodeFromString(Toml.encodeToString(nonNull)))
    }
}
