package com.akuleshov7.ktoml.decoders

import com.akuleshov7.ktoml.Toml
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlin.test.Test
import kotlin.test.assertEquals

class QuotedMapKeysDecoderTest {
    @Serializable
    private data class Libs(val libs: Map<String, String>)

    @Serializable
    private data class Lists(val libs: Map<String, List<String>>)

    @Test
    fun quotedKeysAreUnquoted() {
        val toml = """
            [libs]
            plain = "1"
            "com.example:lib" = "2"
            'a b' = "3"
            "tab\there" = "4"
        """.trimIndent()

        assertEquals(
            Libs(mapOf("plain" to "1", "com.example:lib" to "2", "a b" to "3", "tab\there" to "4")),
            Toml.decodeFromString<Libs>(toml)
        )
    }

    @Test
    fun quotedKeysOfArraysAreUnquoted() {
        val toml = """
            [libs]
            "a.b" = ["1"]
        """.trimIndent()

        assertEquals(Lists(mapOf("a.b" to listOf("1"))), Toml.decodeFromString<Lists>(toml))
    }
}
