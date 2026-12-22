package com.akuleshov7.ktoml.encoders

import com.akuleshov7.ktoml.Toml
import com.akuleshov7.ktoml.annotations.TomlInteger
import com.akuleshov7.ktoml.writers.IntegerRepresentation
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlin.jvm.JvmInline
import kotlin.test.Test
import kotlin.test.assertEquals

class UnsignedEncoderTest {
    @Serializable
    data class Unsigned(
        val byte: UByte,
        val short: UShort,
        val int: UInt,
        val long: ULong
    )

    @Serializable
    @JvmInline
    value class Id(val value: ULong)

    @Serializable
    data class Nested(
        val id: Id,
        val nullable: UInt?,
        val list: List<UByte>,
        val map: Map<String, ULong>
    )

    @Serializable
    data class Represented(
        @TomlInteger(IntegerRepresentation.HEX)
        val hex: UInt,
        @TomlInteger(IntegerRepresentation.HEX)
        val longHex: ULong,
        val signed: Int
    )

    private inline fun <reified T> assertRoundTrip(value: T, expectedToml: String) {
        val toml = Toml.encodeToString(value)
        assertEquals(expectedToml, toml)
        assertEquals(value, Toml.decodeFromString<T>(toml))
    }

    @Test
    fun minimum() = assertRoundTrip(
        Unsigned(0u, 0u, 0u, 0u),
        """
            byte = 0
            short = 0
            int = 0
            long = 0
        """.trimIndent()
    )

    @Test
    fun signedMaximum() = assertRoundTrip(
        Unsigned(127u, 32767u, 2147483647u, 9223372036854775807u),
        """
            byte = 127
            short = 32767
            int = 2147483647
            long = 9223372036854775807
        """.trimIndent()
    )

    @Test
    fun aboveSignedMaximum() = assertRoundTrip(
        Unsigned(128u, 32768u, 2147483648u, 9223372036854775808u),
        """
            byte = 128
            short = 32768
            int = 2147483648
            long = 9223372036854775808
        """.trimIndent()
    )

    @Test
    fun unsignedMaximum() = assertRoundTrip(
        Unsigned(UByte.MAX_VALUE, UShort.MAX_VALUE, UInt.MAX_VALUE, ULong.MAX_VALUE),
        """
            byte = 255
            short = 65535
            int = 4294967295
            long = 18446744073709551615
        """.trimIndent()
    )

    @Test
    fun nestedPositions() = assertRoundTrip(
        Nested(
            id = Id(ULong.MAX_VALUE),
            nullable = UInt.MAX_VALUE,
            list = listOf(1u, 128u, 255u),
            map = mapOf("max" to ULong.MAX_VALUE)
        ),
        """
            id = 18446744073709551615
            nullable = 4294967295
            list = [ 1, 128, 255 ]

            [map]
                max = 18446744073709551615
        """.trimIndent()
    )

    @Test
    fun integerRepresentation() = assertRoundTrip(
        Represented(UInt.MAX_VALUE, ULong.MAX_VALUE, -1),
        """
            hex = 0xffffffff
            longHex = 0xffffffffffffffff
            signed = -1
        """.trimIndent()
    )
}
