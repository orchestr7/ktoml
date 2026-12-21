package com.akuleshov7.ktoml.okio

import com.akuleshov7.ktoml.Toml
import com.akuleshov7.ktoml.annotations.ExperimentalKtomlApi
import com.akuleshov7.ktoml.exceptions.TomlDecodingException

import okio.Buffer
import okio.BufferedSource
import okio.Source
import okio.Timeout
import okio.buffer

import kotlinx.serialization.Serializable
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

@OptIn(ExperimentalKtomlApi::class)
class OkioStrictUtf8Test {
    @Test
    fun rejectMalformedValue() {
        assertMalformedUtf8(2, "a = \"ok\"\nb = \"\u0000\"\n".withByteAt('\u0000', 0xC3))
    }

    @Test
    fun rejectMalformedComment() {
        assertMalformedUtf8(2, "a = \"ok\"\n# \u0000\nb = \"ok\"\n".withByteAt('\u0000', 0xC3))
    }

    @Test
    fun rejectMalformedUnterminatedFinalLine() {
        assertMalformedUtf8(3, "a = \"ok\"\r\nb = \"ok\"\r\nc = \"\u0000\"".withByteAt('\u0000', 0xFF))
    }

    @Test
    fun rejectTruncatedSequenceAtEndOfInput() {
        assertMalformedUtf8(1, byteArrayOf('#'.code.toByte(), ' '.code.toByte(), 0xE2.toByte(), 0x82.toByte()))
    }

    @Test
    fun rejectEncodedSurrogate() {
        assertMalformedUtf8(1, "# \u0000\u0000\u0000\n".withBytesAt('\u0000', 0xED, 0xA0, 0x80))
    }

    @Test
    fun rejectOverlongEncoding() {
        assertMalformedUtf8(1, "# \u0000\u0000\n".withBytesAt('\u0000', 0xC0, 0xAF))
    }

    @Test
    fun rejectMalformedInPartialDecoding() {
        val bytes = "[x]\ncount = 1\n[y]\nname = \"\u0000\"\n".withByteAt('\u0000', 0x80)
        val error = assertFailsWith<TomlDecodingException> {
            Toml.partiallyDecodeFromBufferedSource<Nested>(Buffer().write(bytes), "x")
        }
        assertMalformedUtf8Message(4, error)
    }

    @Test
    fun preserveValidReplacementCharacterAndMultibyteText() {
        val text = "name = \"� é ✓ 😀\"\n"
        assertEquals(Named("� é ✓ 😀"), Toml.decodeFromBufferedSource(Buffer().writeUtf8(text)))
    }

    @Test
    fun decodeMultibyteCharactersSplitAcrossReads() {
        val text = "# ✓ comment 😀\r\nname = \"é✓😀�\"\r\n\r\n[nested]\ncount = 7"
        val source = OneByteAtATimeSource(text.encodeToByteArray()).buffer()

        assertEquals(Document("é✓😀�", Nested(7)), Toml.decodeFromBufferedSource(source))
    }

    @Test
    fun readLinesLikeReadUtf8Line() {
        val text = "a\r\nb\n\nc\rd\r\né\n\r\nlast\r"
        assertEquals(readUtf8Lines(Buffer().writeUtf8(text)), Buffer().writeUtf8(text).readTomlLines().toList())
        assertEquals(
            readUtf8Lines(Buffer().writeUtf8(text)),
            OneByteAtATimeSource(text.encodeToByteArray()).buffer().readTomlLines().toList(),
        )
        assertEquals(emptyList(), Buffer().readTomlLines().toList())
        assertEquals(listOf(""), Buffer().writeUtf8("\n").readTomlLines().toList())
    }

    @Test
    fun readLinesLazily() {
        val source = Buffer().write("first = 1\nsecond = \"\u0000\"\n".withByteAt('\u0000', 0xC3))
        val lines = source.readTomlLines().iterator()

        assertEquals("first = 1", lines.next())
        assertTrue(source.size > 0)
        assertFailsWith<TomlDecodingException> { lines.next() }
    }

    private fun assertMalformedUtf8(lineNo: Int, bytes: ByteArray) {
        val error = assertFailsWith<TomlDecodingException> {
            Toml.decodeFromBufferedSource<Map<String, String>>(Buffer().write(bytes))
        }
        assertMalformedUtf8Message(lineNo, error)
    }

    private fun readUtf8Lines(source: BufferedSource): List<String> = generateSequence(source::readUtf8Line).toList()

    @Serializable
    private data class Named(val name: String)

    @Serializable
    private data class Document(val name: String, val nested: Nested)

    @Serializable
    private data class Nested(val count: Int)

    private class OneByteAtATimeSource(private val bytes: ByteArray) : Source {
        private var position = 0

        override fun read(sink: Buffer, byteCount: Long): Long {
            if (position == bytes.size) {
                return -1
            }
            sink.writeByte(bytes[position++].toInt())
            return 1
        }

        override fun timeout(): Timeout = Timeout.NONE

        override fun close(): Unit = Unit
    }
}

internal fun assertMalformedUtf8Message(lineNo: Int, error: TomlDecodingException) {
    val message = error.message.orEmpty()
    assertTrue(message.startsWith("Line $lineNo: Malformed UTF-8"), "Unexpected error: $message")
}

private fun String.withByteAt(placeholder: Char, byte: Int): ByteArray = withBytesAt(placeholder, byte)

private fun String.withBytesAt(placeholder: Char, vararg bytes: Int): ByteArray {
    val replacements = bytes.iterator()
    return encodeToByteArray()
        .map { if (it == placeholder.code.toByte()) replacements.next().toByte() else it }
        .toByteArray()
}
