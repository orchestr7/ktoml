package com.akuleshov7.ktoml.file

import com.akuleshov7.ktoml.exceptions.TomlDecodingException
import java.io.File
import kotlinx.serialization.serializer
import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

@Suppress("DEPRECATION")
class MalformedUtf8FixturesTest {
    @Test
    fun rejectFixturesWhenDecodingFile() = MalformedUtf8Fixtures.forEach { path, file, lineNo ->
        MalformedUtf8Fixtures.assertMalformedUtf8(path, lineNo) {
            TomlFileReader.decodeFromFile(serializer<Map<String, String>>(), file.path)
        }
    }

    @Test
    fun rejectFixturesWhenPartiallyDecodingFile() = MalformedUtf8Fixtures.forEach { path, file, lineNo ->
        MalformedUtf8Fixtures.assertMalformedUtf8(path, lineNo) {
            TomlFileReader.partiallyDecodeFromFile<Map<String, String>>(file.path, "table")
        }
    }
}

internal object MalformedUtf8Fixtures {
    private val suiteDir: File = File("../toml-test/tests")

    /**
     * Every malformed UTF-8 fixture of the pinned TOML 1.1 suite, mapped to the one-based line of its first
     * malformed byte.
     */
    val expectedLines: Map<String, Int> = mapOf(
        "invalid/encoding/bad-codepoint.toml" to 1,
        "invalid/encoding/bad-utf8-at-end.toml" to 5,
        "invalid/encoding/bad-utf8-in-array.toml" to 2,
        "invalid/encoding/bad-utf8-in-comment.toml" to 1,
        "invalid/encoding/bad-utf8-in-multiline.toml" to 2,
        "invalid/encoding/bad-utf8-in-multiline-literal.toml" to 2,
        "invalid/encoding/bad-utf8-in-string.toml" to 2,
        "invalid/encoding/bad-utf8-in-string-literal.toml" to 2,
        "invalid/encoding/bom-not-at-start-01.toml" to 1,
        "invalid/encoding/bom-not-at-start-02.toml" to 1,
        "invalid/encoding/utf16-bom.toml" to 1,
    )

    fun file(path: String): File = suiteDir.resolve(path).also {
        check(it.isFile) { "Missing toml-test fixture ${it.absolutePath}. Run: git submodule update --init" }
    }

    fun forEach(action: (path: String, file: File, lineNo: Int) -> Unit) {
        expectedLines.forEach { (path, lineNo) -> action(path, file(path), lineNo) }
    }

    fun assertMalformedUtf8(path: String, lineNo: Int, block: () -> Unit) {
        val error = assertFailsWith<TomlDecodingException>("Expected a UTF-8 error for $path") { block() }
        val message = error.message.orEmpty()
        assertTrue(
            message.startsWith("Line $lineNo: Malformed UTF-8"),
            "Expected a UTF-8 error on line $lineNo for $path, got: $message",
        )
    }
}
