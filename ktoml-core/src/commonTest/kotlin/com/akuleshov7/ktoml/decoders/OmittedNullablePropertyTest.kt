package com.akuleshov7.ktoml.decoders

import com.akuleshov7.ktoml.Toml
import com.akuleshov7.ktoml.TomlInputConfig
import com.akuleshov7.ktoml.annotations.TomlInlineTable
import com.akuleshov7.ktoml.exceptions.IllegalTypeException
import com.akuleshov7.ktoml.exceptions.MissingRequiredPropertyException
import com.akuleshov7.ktoml.exceptions.NullValueException
import com.akuleshov7.ktoml.exceptions.ParseException
import com.akuleshov7.ktoml.exceptions.TomlDecodingException
import com.akuleshov7.ktoml.exceptions.UnknownNameException
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Required
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.nullable
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlin.jvm.JvmInline
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/**
 * TOML has no null value. A nullable property without a default value is therefore decoded as `null` when it is
 * omitted, unless [TomlInputConfig.explicitNulls] is enabled.
 */
class OmittedNullablePropertyTest {
    @Serializable
    data class NoDefault(val x: String?)

    @Serializable
    data class WithNullDefault(val x: String? = null)

    @Serializable
    data class WithValueDefault(val x: String? = "d")

    @Serializable
    data class RequiredNonNull(val a: String, val x: String?)

    @Serializable
    data class RequiredNullable(@Required val x: String? = "d")

    @Serializable
    data class Inner(val v: Long?)

    @Serializable
    data class Outer(val name: String, val inner: Inner)

    @Serializable
    data class OuterNullable(val name: String, val inner: Inner?)

    @Serializable
    data class InlineOuter(@TomlInlineTable val inner: Inner)

    @Serializable
    data class Items(val items: List<Inner>)

    @JvmInline
    @Serializable
    value class Port(val value: Long)

    @Serializable
    data class Collections(
        val list: List<String>?,
        val map: Map<String, String>?,
        val port: Port?,
        val number: Long?,
    )

    @Serializable
    data class Mixed(val a: Long, val x: String?, val b: Boolean?, val c: String? = "c")

    @Serializable
    sealed class Shape {
        @Serializable
        @SerialName("circle")
        data class Circle(val radius: Long, val label: String?) : Shape()
    }

    @Serializable
    data class Shapes(val shapes: List<Shape>)

    @Serializable
    data class UncheckedCustom(@Serializable(with = NullUnawareSerializer::class) val x: String?)

    /**
     * A misbehaving serializer: it declares a nullable descriptor, but reads a value without checking for null.
     */
    object NullUnawareSerializer : KSerializer<String?> {
        override val descriptor: SerialDescriptor = String.serializer().nullable.descriptor
        override fun deserialize(decoder: Decoder): String = decoder.decodeString()
        override fun serialize(encoder: Encoder, value: String?) {
            encoder.encodeString(value ?: "")
        }
    }

    private val strict = Toml(inputConfig = TomlInputConfig(explicitNulls = true))
    private val compliant = Toml(inputConfig = TomlInputConfig.compliant())
    private val lenientFormats = listOf(Toml, compliant)

    @Test
    fun omittedNullablePropertyIsNull() {
        lenientFormats.forEach { format ->
            assertEquals(NoDefault(null), format.decodeFromString(""))
            assertEquals(NoDefault("v"), format.decodeFromString("x = \"v\""))
            assertEquals(RequiredNonNull("a", null), format.decodeFromString("a = \"a\""))
        }
    }

    @Test
    fun declaredDefaultsAreKept() {
        lenientFormats.forEach { format ->
            assertEquals(WithNullDefault(null), format.decodeFromString(""))
            assertEquals(WithValueDefault("d"), format.decodeFromString(""))
            assertEquals(Mixed(1, null, null, "c"), format.decodeFromString("a = 1"))
        }
    }

    @Test
    fun explicitNullsRestoresMissingPropertyErrors() {
        assertFailsWith<MissingRequiredPropertyException> { strict.decodeFromString<NoDefault>("") }
        assertFailsWith<MissingRequiredPropertyException> { strict.decodeFromString<RequiredNonNull>("a = \"a\"") }
        assertFailsWith<MissingRequiredPropertyException> { strict.decodeFromString<Outer>("name = \"n\"\n[inner]") }
        assertEquals(NoDefault(null), strict.decodeFromString("x = null"))
        assertEquals(WithValueDefault("d"), strict.decodeFromString(""))
        assertFailsWith<MissingRequiredPropertyException> {
            Toml(inputConfig = TomlInputConfig.compliant().copy(explicitNulls = true)).decodeFromString<NoDefault>("")
        }
    }

    @Test
    fun ignoreDefaultValuesStillRequiresEveryProperty() {
        val format = Toml(inputConfig = TomlInputConfig(ignoreDefaultValues = true))
        assertFailsWith<MissingRequiredPropertyException> { format.decodeFromString<NoDefault>("") }
        assertFailsWith<MissingRequiredPropertyException> { format.decodeFromString<WithNullDefault>("") }
    }

    @Test
    fun nonNullPropertiesAndInvalidValuesStillFail() {
        lenientFormats.forEach { format ->
            assertFailsWith<MissingRequiredPropertyException> { format.decodeFromString<RequiredNonNull>("x = \"x\"") }
            assertFailsWith<MissingRequiredPropertyException> { format.decodeFromString<Outer>("[inner]\nv = 1") }
            assertFailsWith<IllegalTypeException> { format.decodeFromString<NoDefault>("x = 1") }
            assertFailsWith<IllegalTypeException> { format.decodeFromString<Inner>("v = \"one\"") }
        }
        assertFailsWith<NullValueException> { Toml.decodeFromString<RequiredNonNull>("a = null") }
        assertFailsWith<ParseException> { compliant.decodeFromString<RequiredNonNull>("a = null") }
        assertFailsWith<ParseException> { compliant.decodeFromString<NoDefault>("x = null") }
    }

    @Test
    fun misspelledKeysAreStillReported() {
        lenientFormats.forEach { format ->
            assertFailsWith<UnknownNameException> { format.decodeFromString<NoDefault>("y = \"v\"") }
        }
        val ignoringUnknown = Toml(inputConfig = TomlInputConfig(ignoreUnknownNames = true))
        assertEquals(NoDefault(null), ignoringUnknown.decodeFromString("y = \"v\""))
    }

    @Test
    fun nestedTablesInlineTablesAndArraysOfTables() {
        lenientFormats.forEach { format ->
            assertEquals(Outer("n", Inner(null)), format.decodeFromString("name = \"n\"\n[inner]"))
            assertEquals(OuterNullable("n", null), format.decodeFromString("name = \"n\""))
            assertEquals(OuterNullable("n", Inner(null)), format.decodeFromString("name = \"n\"\n[inner]"))
            assertEquals(InlineOuter(Inner(null)), format.decodeFromString("inner = { }"))
            assertEquals(InlineOuter(Inner(2)), format.decodeFromString("inner = { v = 2 }"))
            assertEquals(
                Items(listOf(Inner(null), Inner(1), Inner(null))),
                format.decodeFromString("[[items]]\n[[items]]\nv = 1\n[[items]]"),
            )
        }
    }

    @Test
    fun omittedNullableCollectionsAndValueClasses() {
        lenientFormats.forEach { format ->
            assertEquals(Collections(null, null, null, null), format.decodeFromString(""))
            assertEquals(
                Collections(listOf("a"), mapOf("k" to "v"), Port(80), 1),
                format.decodeFromString("list = [\"a\"]\nport = 80\nnumber = 1\n[map]\nk = \"v\""),
            )
        }
    }

    @Test
    fun omittedPropertiesFollowPresentOnesInAnyOrder() {
        assertEquals(Mixed(1, null, true, "c"), Toml.decodeFromString("b = true\na = 1"))
        assertEquals(Mixed(1, "x", null, null), Toml.decodeFromString("c = null\nx = \"x\"\na = 1"))
    }

    /**
     * kotlinx.serialization does not expose `@Required` to formats: such a property looks exactly like one without a
     * default value. A missing `@Required` nullable property is therefore decoded as `null` (as with kotlinx JSON's
     * `explicitNulls = false`), not as its declared default and not as an error. Use [TomlInputConfig.explicitNulls]
     * to make it required.
     */
    @Test
    fun requiredNullablePropertyLimitation() {
        lenientFormats.forEach { format ->
            assertEquals(RequiredNullable(null), format.decodeFromString(""))
        }
        assertFailsWith<MissingRequiredPropertyException> { strict.decodeFromString<RequiredNullable>("") }
    }

    @Test
    fun polymorphicSubclasses() {
        val shapes = Shapes(listOf(Shape.Circle(1, null), Shape.Circle(2, "two")))
        lenientFormats.forEach { format ->
            assertEquals(
                shapes,
                format.decodeFromString(
                    "[[shapes]]\ntype = \"circle\"\n[shapes.value]\nradius = 1\n" +
                            "[[shapes]]\ntype = \"circle\"\n[shapes.value]\nradius = 2\nlabel = \"two\"",
                ),
            )
            assertEquals(shapes, format.decodeFromString(format.encodeToString(shapes)))
        }
    }

    @Test
    fun serializerReadingAnOmittedValueGetsAMissingPropertyError() {
        assertEquals(UncheckedCustom("v"), Toml.decodeFromString("x = \"v\""))
        val error = assertFailsWith<TomlDecodingException> { Toml.decodeFromString<UncheckedCustom>("") }
        assertEquals(true, error.message!!.contains("<x>"), error.message)
    }
}
