package com.akuleshov7.ktoml.parsers

import com.akuleshov7.ktoml.Toml
import com.akuleshov7.ktoml.TomlInputConfig
import com.akuleshov7.ktoml.exceptions.ParseException
import com.akuleshov7.ktoml.tree.nodes.TableType
import com.akuleshov7.ktoml.tree.nodes.TomlTable
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class TomlTableTest {
    private val parser = TomlParser(TomlInputConfig.compliant())

    @Test
    // FixME: https://github.com/akuleshov7/ktoml/issues/30
    fun parsingRegression() {
        val string = """
            [fruits]
            name = "apple"

            [fruits]
            name = "banana"

            [fruits]
            name = "plantain"
        """.trimIndent()

        val parsedToml = Toml.tomlParser.parseString(string)
        println(parsedToml.treeDump())
        assertEquals( 3, parsedToml.children.single().children.size)
    }

    @Test
    fun nestedTomlTable() {
        val string = """
            [a]
                [a.b]
            
            [a]
            c = 3
            """.trimIndent()

        val parsedToml = Toml.tomlParser.parseString(string)
        println(parsedToml.treeDump())

        assertEquals("""
            | - TomlFile (rootNode)
            |     - TomlTable ([a])
            |         - TomlStubEmptyNode (technical_node)
            |         - TomlTable ([a.b])
            |             - TomlStubEmptyNode (technical_node)
            |         - TomlKeyValuePrimitive (c = 3)
            |
        """.trimMargin(), parsedToml.treeDump())

    }


    @Test
    fun createTomlTable() {
        val string = """
            [a]
                name = 1
            
            [a.b]
                name = 2
                
            [c.a.b]
                name = 3
            
            ["a.b.c"]
            
            a."a.b.c".d = 10
                
            [c]
                name = 5
            
            [c.a.b.a.b.c]
                test = 3
        """.trimIndent()

        val parsedToml = Toml.tomlParser.parseString(string)
        println(parsedToml.treeDump())
        assertEquals(
            """
                | - TomlFile (rootNode)
                |     - TomlTable ([a])
                |         - TomlKeyValuePrimitive (name = 1)
                |         - TomlTable ([a.b])
                |             - TomlKeyValuePrimitive (name = 2)
                |     - TomlTable ([c])
                |         - TomlTable ([c.a])
                |             - TomlTable ([c.a.b])
                |                 - TomlKeyValuePrimitive (name = 3)
                |                 - TomlTable ([c.a.b.a])
                |                     - TomlTable ([c.a.b.a.b])
                |                         - TomlTable ([c.a.b.a.b.c])
                |                             - TomlKeyValuePrimitive (test = 3)
                |         - TomlKeyValuePrimitive (name = 5)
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
    fun emptyTable() {
        val string = """
            [test]
        """.trimIndent()

        val parsedToml = Toml.tomlParser.parseString(string)
        println(parsedToml.treeDump())
    }

    @Test
    fun createSimpleTomlTable() {
        val table = TomlTable("[abcd]", 0, TableType.PRIMITIVE)
        assertEquals(table.fullTableKey.toString(), "abcd")
    }

    @Test
    fun dottedKeysInsideTable() {
        val string = """
            [table]
            simple = 1
            item.simple = 2
        """.trimIndent()
        val parsedToml = Toml.tomlParser.parseString(string)
        assertEquals(
            """
                | - TomlFile (rootNode)
                |     - TomlTable ([table])
                |         - TomlKeyValuePrimitive (simple = 1)
                |         - TomlTable ([table.item])
                |             - TomlKeyValuePrimitive (simple = 2)
                |
               """.trimMargin(),
            parsedToml.treeDump()
        )
    }

    @Test
    fun implicitParentTablesCanFollowSiblingHeadersRegression() {
        parser.parseString("[a.b.c]\n[a.b.d]\n[a]\nx = 1\n[a.b]\ny = 2")
    }

    @Test
    fun inlineTablesRejectExtensionsAndRedefinitionsRegression() {
        for (suffix in listOf("a.c = { d = 2 }", "a.b.c = { d = 2 }", "a = { c = 2 }")) {
            assertFailsWith<ParseException> { parser.parseString("a = { b = 1 }\n$suffix") }
        }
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
    private data class Point(val x: Int)

    @Serializable
    private data class Elements(val a: ElementsHolder)

    @Serializable
    private data class ElementsHolder(val b: List<Point>)

    @Test
    fun lenientRedefinitionMergesNestedTablesRecursivelyRegression() {
        val source = "a = { b = { x = 1 } }\na = { b = { y = 2 } }\n[a.b.c]\nz = 3"
        val expected = MergedRoot(MergedHolder(Merged(1, 2, Leaf(3))))
        assertEquals(expected, Toml.decodeFromString(MergedRoot.serializer(), source))
        assertFailsWith<ParseException> { parser.parseString(source) }

        // array-of-tables elements stay separate elements instead of being merged together
        assertEquals(
            Elements(ElementsHolder(listOf(Point(1), Point(2)))),
            Toml.decodeFromString(Elements.serializer(), "a = { b = [{ x = 1 }] }\na = { b = [{ x = 2 }] }"),
        )
    }

    @Serializable
    private data class RedefinedRoot<T>(val a: RedefinedTable<T>)

    @Serializable
    private data class RedefinedTable<T>(val b: T, val sibling: Int? = null)

    @Serializable
    private data class Branch(val x: Int, val c: Leaf? = null)

    @Test
    fun lenientRedefinitionKeepsTableWhenArrayFollowsRegression() {
        val source = """
            a = { b = { x = 1 } }
            a = { b = [{ y = 2 }] }
            [a.b.c]
            z = 3
        """.trimIndent()

        val expected = RedefinedRoot(RedefinedTable(Branch(1, Leaf(3))))
        assertEquals(expected, Toml.decodeFromString<RedefinedRoot<Branch>>(source))
        assertFailsWith<ParseException> {
            Toml(TomlInputConfig.compliant()).decodeFromString<RedefinedRoot<Branch>>(source)
        }
    }

    @Test
    fun lenientRedefinitionKeepsArrayWhenTableFollowsRegression() {
        val source = """
            a = { b = [{ x = 1 }, { x = 2 }] }
            a = { b = { y = 3 }, sibling = 4 }
            [a.b.c]
            z = 5
        """.trimIndent()

        val expected = RedefinedRoot(RedefinedTable(listOf(Branch(1), Branch(2, Leaf(5))), sibling = 4))
        assertEquals(expected, Toml.decodeFromString<RedefinedRoot<List<Branch>>>(source))
        assertFailsWith<ParseException> {
            Toml(TomlInputConfig.compliant()).decodeFromString<RedefinedRoot<List<Branch>>>(source)
        }
    }
}
