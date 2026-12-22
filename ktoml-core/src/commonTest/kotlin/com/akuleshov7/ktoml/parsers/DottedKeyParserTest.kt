package com.akuleshov7.ktoml.parsers

import com.akuleshov7.ktoml.Toml
import com.akuleshov7.ktoml.TomlInputConfig
import com.akuleshov7.ktoml.exceptions.ParseException
import com.akuleshov7.ktoml.tree.nodes.TomlFile
import com.akuleshov7.ktoml.tree.nodes.TomlKeyValuePrimitive
import com.akuleshov7.ktoml.tree.nodes.pairs.keys.TomlKey
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class DottedKeyParserTest {
    private val parser = TomlParser(TomlInputConfig.compliant())

    @Test
    fun positiveParsingTest() {
        var test = TomlKey("\"a.b.c\"", 0)
        assertEquals("a.b.c", test.last())
        assertEquals(false, test.isDotted)

        test = TomlKey("\"a.b.c\".b.c", 0)
        assertEquals("c", test.last())
        assertEquals(listOf("\"a.b.c\"", "b", "c"), test.keyParts)
        assertEquals(true, test.isDotted)

        test = TomlKey("\"a\".b.c", 0)
        assertEquals("c", test.last())
        assertEquals(listOf("\"a\"", "b", "c"), test.keyParts)
        assertEquals(true, test.isDotted)

        test = TomlKey("\"  a  \"", 0)
        assertEquals("  a  ", test.last())
        assertEquals(false, test.isDotted)

        test = TomlKey("\"\\ttab\\ttab\\t\"", 0)
        assertEquals("\ttab\ttab\t", test.last())
        assertEquals(false, test.isDotted)

        test = TomlKey("a.b.c", 0)
        assertEquals("c", test.last())
        assertEquals(true, test.isDotted)

        test = TomlKey("a.\"  b  .c \"", 0)
        assertEquals("  b  .c ", test.last())
        assertEquals(true, test.isDotted)

        test = TomlKey("a  .  b .  c ", 0)
        assertEquals("c", test.last())
        assertEquals(true, test.isDotted)

        assertFailsWith<ParseException> { TomlKey("SPACE AND SPACE", 0) }
    }

    @Test
    fun createTable() {
        var test = TomlKeyValuePrimitive(Pair("google.com","5"), 0).createTomlTableFromDottedKey(TomlFile())
        assertEquals("google", test.fullTableKey.toString())

        test = TomlKeyValuePrimitive(Pair("a.b.c.d", "5"), 0).createTomlTableFromDottedKey(TomlFile())
        assertEquals("a.b.c", test.fullTableKey.toString())

        val testKeyValue = TomlKeyValuePrimitive(Pair("a.b.c", "5"), 0)
        assertEquals("c", testKeyValue.key.last())
    }

    @Test
    fun parseDottedKey1() {
        val string = """
            ["a.b.c"]
            f.e.g."a.b.c".d = 10
        """.trimIndent()

        val parsedToml = Toml.tomlParser.parseString(string)
        println(parsedToml.treeDump())
        assertEquals(
            """
                | - TomlFile (rootNode)
                |     - TomlTable (["a.b.c"])
                |         - TomlTable (["a.b.c".f])
                |             - TomlTable (["a.b.c".f.e])
                |                 - TomlTable (["a.b.c".f.e.g])
                |                     - TomlTable (["a.b.c".f.e.g."a.b.c"])
                |                         - TomlKeyValuePrimitive (d = 10)
                |
        """.trimMargin(),
            parsedToml.treeDump()
        )
    }

    @Test
    fun parseDottedKey2() {
        val string = """
            a."a.b.c".d = 10
            ["a.b.c"]
        """.trimIndent()

        val parsedToml = Toml.tomlParser.parseString(string)
        println(parsedToml.treeDump())
        assertEquals(
            """
                 | - TomlFile (rootNode)
                 |     - TomlTable ([a])
                 |         - TomlTable ([a."a.b.c"])
                 |             - TomlKeyValuePrimitive (d = 10)
                 |     - TomlTable (["a.b.c"])
                 |         - TomlStubEmptyNode (technical_node)
                 |
        """.trimMargin(),
            parsedToml.treeDump()
        )
    }

    @Test
    fun parseSimpleDottedKey() {
        val string = """
            ["a.b.c"]
                a."a.b.c".d = 10
        """.trimIndent()

        val parsedToml = Toml.tomlParser.parseString(string)
        println(parsedToml.treeDump())
        assertEquals(
            """
                 | - TomlFile (rootNode)
                 |     - TomlTable (["a.b.c"])
                 |         - TomlTable (["a.b.c".a])
                 |             - TomlTable (["a.b.c".a."a.b.c"])
                 |                 - TomlKeyValuePrimitive (d = 10)
                 |
        """.trimMargin(),
            parsedToml.treeDump()
        )
    }

    @Test
    fun invalidEmptyDottedKeyPartsAreRejected() {
        listOf(
            ". = 1",
            ".. = 1",
            ".key = 1",
            "[.]\nk = 1",
            "[..]\nk = 1",
            "[a.]",
            "[naughty..naughty]",
        ).forEach { toml ->
            assertFailsWith<ParseException> { Toml.tomlParser.parseString(toml) }
        }
    }

    @Test
    fun invalidQuotedKeySyntaxIsRejected() {
        listOf(
            "\"\"\"key\"\"\" = 1",
            "'''key''' = 1",
            "partial\"quoted\" = 5",
            "[\"\"\"tbl\"\"\"]\nk = 1",
            "['''tbl''']\nk = 1",
        ).forEach { toml ->
            assertFailsWith<ParseException> { Toml.tomlParser.parseString(toml) }
        }
    }

    @Test
    fun compliantParserRejectsDuplicateKeysAtSameLevel() {
        listOf(
            "name = \"Tom\"\nname = \"Pradyun\"",
            "spelling = \"favorite\"\n\"spelling\" = \"favourite\"",
            "a = 1\n\"\\u0061\" = 1",
            "tbl = {k = 1}\ntbl = {kk = 2}",
            "a = {k1 = 1, k1.name = \"joe\"}",
        ).forEach { toml ->
            assertFailsWith<ParseException> { parser.parseString(toml) }
        }
    }

    @Test
    fun compliantParserKeepsValidKeyAndTableForms() {
        val toml = """
            bare = 1
            "quoted.key".literal = "ok"
            'literal.key'.value = 2
            [nested.table]
            key = "value"
            [[items]]
            name = "a"
            [[items]]
            name = "b"
        """.trimIndent()

        parser.parseString(toml)
    }

    @Test
    fun dottedInlineKeyCanShareNameWithRootKeyRegression() {
        val document = parser.parseString("b = 1\na.b = { c = 2 }")
        assertEquals(listOf("b", "a"), document.children.map { it.name })
    }

    @Test
    fun dottedParentOfInlineTableStaysOpenRegression() {
        parser.parseString("a.b = { x = 1 }\na.c = 2")
        parser.parseString("a.b = { x = 1 }\na.c = { y = 2 }")
        assertFailsWith<ParseException> { parser.parseString("a.b = { x = 1 }\na.b.y = 2") }
    }

    @Test
    fun inlineTableAtDottedKeyDefinesItsPrefixesRegression() {
        for (source in listOf(
            "[a.b.c]\n[a]\nb.x = { y = 1 }\n[a.b]",
            "[a.b]\nz = 1\n[a]\nb.x = { y = 1 }",
            "[a.b]\nz = 1\n[a]\nb.x.w = { y = 1 }",
        )) {
            assertFailsWith<ParseException>(source) { parser.parseString(source) }
        }
        parser.parseString("[a.b.c]\n[a]\nb.x = { y = 1 }")
        parser.parseString("[a]\nb.x = { y = 1 }\nb.z = 2")
    }

    @Test
    fun dottedKeyTargetCannotBeRedefinedByHeaderRegression() {
        assertFailsWith<ParseException> {
            parser.parseString("[a.b.c]\n[a]\nb.x = 1\n[a.b]")
        }
    }

    @Test
    fun dottedKeyPrefixCannotBeRedefinedByHeaderRegression() {
        assertFailsWith<ParseException> {
            parser.parseString("[a.b.c.d]\n[a]\nb.c.x = 1\n[a.b]")
        }
    }

    @Test
    fun dottedTablesRemainExtensibleWithinSectionRegression() {
        parser.parseString("[a.b.c]\n[a]\nb.x = 1\nb.y = 2\n[a.b.d]\nz = 3")
    }
}
