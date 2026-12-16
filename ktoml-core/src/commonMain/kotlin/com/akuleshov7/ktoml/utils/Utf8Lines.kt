/**
 * Strict UTF-8 decoding of TOML lines read from byte-based sources
 */

package com.akuleshov7.ktoml.utils

import com.akuleshov7.ktoml.annotations.InternalKtomlApi
import com.akuleshov7.ktoml.exceptions.MalformedUtf8Exception

private const val CARRIAGE_RETURN = '\r'.code.toByte()
private const val LINE_FEED = '\n'.code.toByte()

private fun ByteArray.decodeStrictUtf8Line(lineNo: Int): String {
    var end = size
    if (end > 0 && this[end - 1] == LINE_FEED) {
        end--
        if (end > 0 && this[end - 1] == CARRIAGE_RETURN) {
            end--
        }
    }
    // ASCII-only lines are always valid; skip the strict decoder and its allocations for them
    if (isAscii(end)) {
        return decodeToString(0, end)
    }
    return try {
        decodeToString(0, end, throwOnInvalidSequence = true)
    } catch (e: CharacterCodingException) {
        throw MalformedUtf8Exception(lineNo)
    }
}

private fun ByteArray.isAscii(end: Int): Boolean {
    for (index in 0 until end) {
        // bytes of multibyte sequences have the high bit set, so they are negative
        if (this[index] < 0) {
            return false
        }
    }
    return true
}

/**
 * Lazily decodes lines of a UTF-8 TOML document.
 *
 * [readLineBytes] must return the bytes of the next line including its terminating `\n`, the
 * remaining bytes of an unterminated final line, or `null` when the input is exhausted. Lines are
 * split and stripped of the `\n` or `\r\n` terminator in the same way as okio's `readUtf8Line`.
 *
 * Unlike lenient decoders, malformed UTF-8 is not replaced with U+FFFD: decoding fails with a
 * [com.akuleshov7.ktoml.exceptions.TomlDecodingException] that names the one-based line number.
 *
 * @param readLineBytes reads the raw bytes of the next line
 * @return sequence of decoded lines that can be iterated only once
 */
@InternalKtomlApi
public fun strictUtf8Lines(readLineBytes: () -> ByteArray?): Sequence<String> {
    var lineNo = 0
    return generateSequence {
        readLineBytes()?.decodeStrictUtf8Line(++lineNo)
    }
}
