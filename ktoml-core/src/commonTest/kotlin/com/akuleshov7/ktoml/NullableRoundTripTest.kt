package com.akuleshov7.ktoml

import com.akuleshov7.ktoml.annotations.TomlInlineTable
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.serializer
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * `decodeFromString(encodeToString(value)) == value` for nullable properties under the default, compliant and
 * lenient (`ignoreNullValues = false`) configurations.
 */
class NullableRoundTripTest {
    @Serializable
    data class Scalar(val x: String?)

    @Serializable
    data class WithNullDefault(val x: String? = null)

    @Serializable
    data class Recursive(val b: Recursive?)

    @Serializable
    data class Inner(val v: Long?)

    @Serializable
    data class Outer(val name: String, val inner: Inner?)

    @Serializable
    data class InlineOuter(@TomlInlineTable val inner: Inner?)

    @Serializable
    data class Items(val items: List<Inner>)

    @Serializable
    data class NestedRecursive(val name: String, val root: Recursive)

    @Serializable
    data class WithValueDefault(val x: String? = "d")

    private val formats = mapOf(
        "default" to Toml,
        "compliant" to Toml(TomlInputConfig.compliant(), TomlOutputConfig.compliant()),
        "lenient" to Toml(outputConfig = TomlOutputConfig(ignoreNullValues = false)),
    )

    private inline fun <reified T> assertRoundTrips(vararg values: T) {
        val serializer: KSerializer<T> = serializer()
        formats.forEach { (name, format) ->
            values.forEach { value ->
                val encoded = format.encodeToString(serializer, value)
                assertEquals(value, format.decodeFromString(serializer, encoded), "$name: $value encoded as <$encoded>")
            }
        }
    }

    @Test
    fun scalarProperties() {
        assertRoundTrips(Scalar(null), Scalar("v"))
        assertRoundTrips(WithNullDefault(null), WithNullDefault("v"))
    }

    @Test
    fun finiteRecursion() {
        assertRoundTrips(
            Recursive(null),
            Recursive(Recursive(null)),
            Recursive(Recursive(Recursive(null))),
            Recursive(Recursive(Recursive(Recursive(null)))),
        )
        assertRoundTrips(NestedRecursive("n", Recursive(Recursive(null))))
    }

    @Test
    fun recursiveEncodingOmitsTheInnermostNull() {
        assertEquals("", Toml.encodeToString(serializer<Recursive>(), Recursive(null)).trim())
        assertEquals("[b]", Toml.encodeToString(serializer<Recursive>(), Recursive(Recursive(null))).trim())
        assertEquals(Recursive(Recursive(null)), Toml.decodeFromString(serializer<Recursive>(), "[b]"))
        assertEquals(Recursive(Recursive(Recursive(null))), Toml.decodeFromString(serializer<Recursive>(), "[b.b]"))
    }

    @Test
    fun nestedTables() {
        assertRoundTrips(Outer("n", null), Outer("n", Inner(null)), Outer("n", Inner(1)))
        assertRoundTrips(InlineOuter(null), InlineOuter(Inner(null)), InlineOuter(Inner(1)))
        assertRoundTrips(Items(listOf(Inner(null), Inner(1), Inner(null))))
    }

    /**
     * Known, documented limitation: a null property with a non-null default is omitted when nulls are ignored,
     * so decoding yields the default. Only `ignoreNullValues = false` (non-compliant output) preserves the null.
     */
    @Test
    fun omittedNullWithNonNullDefaultDecodesAsTheDefault() {
        val value = WithValueDefault(null)
        val defaultFormats = listOf(Toml, Toml(TomlInputConfig.compliant(), TomlOutputConfig.compliant()))
        defaultFormats.forEach { format ->
            val encoded = format.encodeToString(serializer<WithValueDefault>(), value)
            assertEquals("", encoded.trim())
            assertEquals(WithValueDefault("d"), format.decodeFromString(serializer<WithValueDefault>(), encoded))
        }

        val lenient = formats.getValue("lenient")
        val encoded = lenient.encodeToString(serializer<WithValueDefault>(), value)
        assertEquals("x = null", encoded.trim())
        assertEquals(value, lenient.decodeFromString(serializer<WithValueDefault>(), encoded))
    }
}
