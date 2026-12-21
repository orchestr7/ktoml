package com.akuleshov7.ktoml.encoders

import com.akuleshov7.ktoml.Toml
import com.akuleshov7.ktoml.TomlInputConfig
import com.akuleshov7.ktoml.TomlOutputConfig
import com.akuleshov7.ktoml.annotations.TomlInlineTable
import com.akuleshov7.ktoml.exceptions.ParseException
import com.akuleshov7.ktoml.exceptions.TomlEncodingException
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/**
 * TOML has no null value. Compliant output omits null properties and rejects nulls that cannot be omitted (array
 * elements and map values) instead of writing an invalid `null` literal or silently dropping data.
 */
class NullLiteralEncoderTest {
    @Serializable
    data class NullableList(val xs: List<String?>)

    @Serializable
    data class NestedNullableList(val xs: List<List<Long?>>)

    @Serializable
    data class NullableMap(val m: Map<String, String?>)

    @Serializable
    data class InlineNullableMap(@TomlInlineTable val m: Map<String, String?>)

    @Serializable
    data class Property(val x: String?)

    @Serializable
    data class Element(val name: String, val v: Long?)

    @Serializable
    data class Elements(val items: List<Element>)

    private val compliant = Toml(TomlInputConfig.compliant(), TomlOutputConfig.compliant())

    private fun assertNullRejected(expectedPosition: String, encode: () -> String) {
        val error = assertFailsWith<TomlEncodingException> { encode() }
        assertTrue(error.message!!.contains(expectedPosition), error.message)
    }

    @Test
    fun compliantRejectsNullArrayElements() {
        assertNullRejected("<xs>") { compliant.encodeToString(NullableList(listOf("a", null))) }
        assertNullRejected("<xs>") { compliant.encodeToString(NestedNullableList(listOf(listOf(1, null)))) }
    }

    @Test
    fun compliantRejectsNullMapValues() {
        assertNullRejected("<k>") { compliant.encodeToString(NullableMap(mapOf("a" to "b", "k" to null))) }
        assertNullRejected("<k>") { compliant.encodeToString(InlineNullableMap(mapOf("k" to null))) }
    }

    @Test
    fun compliantRejectsNullPropertiesWhenTheyAreNotIgnored() {
        val format = Toml(outputConfig = TomlOutputConfig(ignoreNullValues = false, allowNullValues = false))
        assertNullRejected("<x>") { format.encodeToString(Property(null)) }
    }

    @Test
    fun compliantEncodesNonNullCollectionsAndOmitsNullProperties() {
        val list = NullableList(listOf("a", "b"))
        assertEquals(list, compliant.decodeFromString(compliant.encodeToString(list)))
        val map = NullableMap(mapOf("a" to "b"))
        assertEquals(map, compliant.decodeFromString(compliant.encodeToString(map)))
        assertEquals("", compliant.encodeToString(Property(null)).trim())
        val elements = Elements(listOf(Element("a", null), Element("b", 1)))
        assertEquals(elements, compliant.decodeFromString(compliant.encodeToString(elements)))
    }

    @Test
    fun defaultOutputKeepsWritingNullLiteralsThatLenientInputAccepts() {
        val list = NullableList(listOf("a", null))
        val encodedList = Toml.encodeToString(list)
        assertEquals("xs = [ \"a\", null ]", encodedList.trim())
        assertEquals(list, Toml.decodeFromString(encodedList))
        assertFailsWith<ParseException> { compliant.decodeFromString<NullableList>(encodedList) }

        val map = NullableMap(mapOf("a" to "b", "k" to null))
        val encodedMap = Toml.encodeToString(map)
        assertTrue(encodedMap.contains("k = null"), encodedMap)
        assertEquals(map, Toml.decodeFromString(encodedMap))

        val lenient = Toml(outputConfig = TomlOutputConfig(ignoreNullValues = false))
        assertEquals("x = null", lenient.encodeToString(Property(null)).trim())
    }
}
