package com.akuleshov7.ktoml.parsers

import com.akuleshov7.ktoml.Toml
import com.akuleshov7.ktoml.TomlElement
import com.akuleshov7.ktoml.TomlInputConfig
import com.akuleshov7.ktoml.decodeFromTomlElement
import com.akuleshov7.ktoml.exceptions.ParseException
import kotlinx.serialization.Serializable
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ReviewRegressionTest {
    private val format = Toml(TomlInputConfig.compliant())

    @Serializable
    private data class Text(val s: String)

    @Serializable
    private data class TextTable(val a: Text)

    @Serializable
    private data class Point(val x: Int)

    @Serializable
    private data class Points(val points: List<List<Point>>)

    @Test
    fun lineContinuationRejectsNonAsciiWhitespaceBeforeNewline() {
        for (space in listOf('\u00a0', '\u2003', '\u000b')) {
            assertFailsWith<ParseException> {
                format.decodeFromString(Text.serializer(), "s = \"\"\"one\\$space\ntwo\"\"\"")
            }
        }
    }

    @Test
    fun lineContinuationPreservesNonAsciiWhitespaceAfterNewline() {
        assertEquals(Text("one\u00a0two"), format.decodeFromString(Text.serializer(), "s = \"\"\"one\\\n \t\u00a0two\"\"\""))
    }

    @Test
    fun inlineTableHandlesEvenBackslashesBeforeClosingQuote() {
        for (count in listOf(2, 4, 6)) {
            val source = "a = { s = \"" + "\\".repeat(count) + "\" } # trailing comment"
            assertEquals(TextTable(Text("\\".repeat(count / 2))), format.decodeFromString(TextTable.serializer(), source))
        }
    }

    @Test
    fun inlineTableHandlesQuoteRunsAndLiteralBackslashes() {
        for (quote in listOf('"', '\'')) {
            for (extra in 0..2) {
                val source = "a = { s = " + quote.toString().repeat(6 + extra) + " }"
                assertEquals(TextTable(Text(quote.toString().repeat(extra))), format.decodeFromString(TextTable.serializer(), source))
            }
        }
        assertEquals(TextTable(Text("\\")), format.decodeFromString(TextTable.serializer(), "a = { s = '\\' }"))
    }

    @Test
    fun dottedInlineAssignmentDoesNotConflictWithUnrelatedRootKey() {
        val document = format.tomlParser.parseString("b = 1\na.b = { c = 2 }")
        assertEquals(listOf("b", "a"), document.children.map { it.name })
    }

    @Test
    fun arrayOfTablesHeaderCannotAppendToStaticInlineArray() {
        assertFailsWith<ParseException> { format.tomlParser.parseString("a = [{ x = 1 }]\n[[a]]\nx = 2") }
        format.tomlParser.parseString("[[a]]\nx = 1\n[[a]]\nx = 2")
    }

    @Test
    fun inlineTableCannotBeExtendedByAnotherInlineAssignment() {
        for (suffix in listOf("a.c = { d = 2 }", "a.b.c = { d = 2 }", "a = { c = 2 }")) {
            assertFailsWith<ParseException> { format.tomlParser.parseString("a = { b = 1 }\n$suffix") }
        }
    }

    @Test
    fun dottedParentOfInlineTableRemainsOpen() {
        format.tomlParser.parseString("a.b = { x = 1 }\na.c = 2")
        format.tomlParser.parseString("a.b = { x = 1 }\na.c = { y = 2 }")
        assertFailsWith<ParseException> { format.tomlParser.parseString("a.b = { x = 1 }\na.b.y = 2") }
    }

    @Test
    fun decodesInlineTablesInNestedArrays() {
        assertEquals(Points(listOf(listOf(Point(1)), listOf(Point(2), Point(3)))), format.decodeFromString(
            Points.serializer(), "points = [[{ x = 1 }], [{ x = 2 }, { x = 3 }]]",
        ))
    }

    @Serializable
    private data class MappedPoints(val points: List<List<Map<String, Int>>>)

    @Test
    fun decodesInlineTablesInNestedArraysAsMaps() {
        assertEquals(MappedPoints(listOf(listOf(mapOf("x" to 1)))), format.decodeFromString(
            MappedPoints.serializer(), "points = [[{ x = 1 }]]",
        ))
    }

    @Test
    fun arrayClassifierPreservesInvalidEmptyEntries() {
        for (source in listOf("items = [{s = 1},,]", "items = [{s = 1},,{s = 2}]")) {
            assertFailsWith<ParseException> { format.tomlParser.parseString(source) }
        }
    }

    @Test
    fun mixedArraysWithQuotedTablesRemainMixed() {
        for (value in listOf("\"a\\\"b\"", "\"\"\"a\"b,}\\\"c\"\"\"", "'".repeat(3) + "a\"b,}c" + "'".repeat(3), "'a\\'")) {
            format.tomlParser.parseString("items = [{s = $value}, 2]")
        }
    }

    @Serializable
    private data class Nested(val a: Point)

    @Serializable
    private data class NestedList(val b: List<Nested>)

    @Test
    fun retainedInlineTablesInArraysCanBeDecodedRepeatedly() {
        val document = format.tomlParser.parseString(
            "value = [[{ a.x = 1 }]]\nlist = [[{ b = [{ a.x = 2 }] }]]\nboth = [[{ a = { x = 3 } }]]"
        )
        val before = document.prettyStr()
        val (value, list, both) = document.children.map { TomlElement(it) }
        repeat(2) {
            assertEquals(listOf(listOf(Nested(Point(1)))), format.decodeFromTomlElement<List<List<Nested>>>(value))
            assertEquals(
                listOf(listOf(NestedList(listOf(Nested(Point(2)))))),
                format.decodeFromTomlElement<List<List<NestedList>>>(list),
            )
            assertEquals(listOf(listOf(Nested(Point(3)))), format.decodeFromTomlElement<List<List<Nested>>>(both))
        }
        // decoding must neither rewrite dotted keys nor reparent the retained nodes
        assertEquals(before, document.prettyStr())
    }

    @Test
    fun inlineValuedDottedKeyDefinesItsPrefixTables() {
        for (source in listOf(
            "[a.b.c]\n[a]\nb.x = { y = 1 }\n[a.b]",
            "[a.b]\nz = 1\n[a]\nb.x = { y = 1 }",
            "[a.b]\nz = 1\n[a]\nb.x.w = { y = 1 }",
        )) {
            assertFailsWith<ParseException>(source) { format.tomlParser.parseString(source) }
        }
        format.tomlParser.parseString("[a.b.c]\n[a]\nb.x = { y = 1 }")
        format.tomlParser.parseString("[a]\nb.x = { y = 1 }\nb.z = 2")
    }

    @Serializable
    private data class Leaf(val z: Int)

    @Serializable
    private data class Merged(val x: Int, val y: Int, val c: Leaf)

    @Serializable
    private data class MergedRoot(val a: MergedHolder)

    @Serializable
    private data class MergedHolder(val b: Merged)

    @Serializable
    private data class Elements(val a: ElementsHolder)

    @Serializable
    private data class ElementsHolder(val b: List<Point>)

    @Test
    fun lenientInlineTableRedefinitionMergesNestedTablesRecursively() {
        val source = "a = { b = { x = 1 } }\na = { b = { y = 2 } }\n[a.b.c]\nz = 3"
        assertEquals(MergedRoot(MergedHolder(Merged(1, 2, Leaf(3)))), Toml.decodeFromString(MergedRoot.serializer(), source))
        assertFailsWith<ParseException> { format.tomlParser.parseString(source) }

        // array-of-tables elements stay separate elements instead of being merged together
        assertEquals(
            Elements(ElementsHolder(listOf(Point(1), Point(2)))),
            Toml.decodeFromString(Elements.serializer(), "a = { b = [{ x = 1 }] }\na = { b = [{ x = 2 }] }"),
        )
    }
}
