package com.akuleshov7.ktoml.parsers

import com.akuleshov7.ktoml.Toml
import com.akuleshov7.ktoml.tree.nodes.TomlFile
import com.akuleshov7.ktoml.tree.nodes.TomlInlineTable
import com.akuleshov7.ktoml.tree.nodes.TomlKeyValueArray
import com.akuleshov7.ktoml.tree.nodes.TomlKeyValuePrimitive
import com.akuleshov7.ktoml.tree.nodes.TomlNode
import kotlinx.serialization.Serializable
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/**
 * Regression tests for https://github.com/orchestr7/ktoml/issues/75:
 * [TomlNode.toString] (and therefore `treeDump`) must render a node exactly as the
 * TOML writer does, without rewriting `" = "` sequences that belong to keys or values.
 */
class NodeToStringTest {
    private fun parse(toml: String): TomlFile = Toml.tomlParser.parseString(toml)

    private fun singleNode(toml: String): TomlNode = parse(toml).children.single()

    @Test
    fun basicStringValueContainingSeparator() {
        val node = singleNode("x = \"a = b\"")
        assertIs<TomlKeyValuePrimitive>(node)
        assertEquals("x = \"a = b\"", node.toString())
    }

    @Test
    fun literalStringValueContainingSeparator() {
        val node = singleNode("x = 'a = b'")
        assertEquals("x = 'a = b'", node.toString())
    }

    @Test
    fun repeatedAndUnspacedSeparatorsArePreserved() {
        assertEquals("x = \"a = b = c\"", singleNode("x = \"a = b = c\"").toString())
        assertEquals("x = \" = = \"", singleNode("x = \" = = \"").toString())
        assertEquals("x = \"a=b\"", singleNode("x = \"a=b\"").toString())
        assertEquals("x = \"\"", singleNode("x = \"\"").toString())
        assertEquals("x = 1", singleNode("x=1").toString())
    }

    @Test
    fun quotedKeysContainingSeparator() {
        assertEquals("\"k = v\" = \"a = b\"", singleNode("\"k = v\" = \"a = b\"").toString())
        assertEquals("'k = v' = 1", singleNode("'k = v' = 1").toString())
    }

    @Test
    fun arraysContainingSeparator() {
        val node = singleNode("arr = [\"a = b\", 'c = d', [\"e = f\"]]")
        assertIs<TomlKeyValueArray>(node)
        assertEquals("arr = [ \"a = b\", 'c = d', [ \"e = f\" ] ]", node.toString())
    }

    @Test
    fun inlineTableContainingSeparator() {
        val node = TomlInlineTable("t" to "{ k = \"v = w\", \"q = r\" = 'x = y', n = { m = 1 } }", 1)
        assertEquals("t = { k = \"v = w\", \"q = r\" = 'x = y', n = { m = 1 } }", node.toString())
    }

    @Test
    fun nodeToStringMatchesWriterOutput() {
        val toml = """
            x = "a = b"
            'k = v' = 'c = d'
            arr = [ "e = f", [ 'g = h' ] ]
        """.trimIndent()
        val file = parse(toml)

        assertEquals(toml, Toml.tomlWriter.writeToString(file))
        assertEquals(toml.lines(), file.children.map { it.toString() })
    }

    @Test
    fun treeDumpOfNestedTreeWithLineNumbers() {
        val file = parse(
            """
                x = "a = b"
                "k = v" = 'c = d'

                [a."b = c"]
                y = "1 = 2"
                arr = [ "e = f" ]

                [a.d]
                t = { k = "v = w", "q = r" = 'x = y' }

                [[p]]
                z = 'g = h'
            """.trimIndent()
        )

        assertEquals(
            """
                | - TomlFile (rootNode)[line:0]
                |     - TomlKeyValuePrimitive (x = "a = b")[line:1]
                |     - TomlKeyValuePrimitive ("k = v" = 'c = d')[line:2]
                |     - TomlTable ([a])[line:0]
                |         - TomlTable ([a."b = c"])[line:4]
                |             - TomlKeyValuePrimitive (y = "1 = 2")[line:5]
                |             - TomlKeyValueArray (arr = [ "e = f" ])[line:6]
                |         - TomlTable ([a.d])[line:8]
                |             - TomlTable ([a.d.t])[line:9]
                |                 - TomlKeyValuePrimitive (k = "v = w")[line:9]
                |                 - TomlKeyValuePrimitive ("q = r" = 'x = y')[line:9]
                |     - TomlTable ([[p]])[line:11]
                |         - TomlArrayOfTablesElement (technical_node)[line:11]
                |             - TomlKeyValuePrimitive (z = 'g = h')[line:12]
                |
            """.trimMargin(),
            file.treeDump(emitLine = true)
        )
    }

    @Test
    fun treeDumpWithoutLineNumbers() {
        val file = parse("[a]\nx = \"a = b\"")

        assertEquals(
            """
                | - TomlFile (rootNode)
                |     - TomlTable ([a])
                |         - TomlKeyValuePrimitive (x = "a = b")
                |
            """.trimMargin(),
            file.treeDump()
        )
        // a subtree is rendered with the same format, starting at indentation level 0
        assertEquals(
            """
                | - TomlTable ([a])
                |     - TomlKeyValuePrimitive (x = "a = b")
                |
            """.trimMargin(),
            file.children.single().treeDump()
        )
    }

    @Test
    fun treeDumpKeepsMultilineValuesInsideTheTree() {
        val file = parse("[a]\nm = '''\n  x = 1\n\n  y'''\nn = 2")
        val multiline = file.children.single().children.first()

        // toString() is the writer's TOML text, without any tree decoration
        // (the writer currently puts the closing delimiter on its own line)
        assertEquals("m = '''\n  x = 1\n\n  y\n'''", multiline.toString())
        // in the tree, every continuation line is placed after a gutter under the node's marker
        assertEquals(
            """
                | - TomlFile (rootNode)[line:0]
                |     - TomlTable ([a])[line:1]
                |         - TomlKeyValuePrimitive (m = '''
                |         |   x = 1
                |         |
                |         |   y
                |         | ''')[line:2]
                |         - TomlKeyValuePrimitive (n = 2)[line:6]
                |
            """.trimMargin(),
            file.treeDump(emitLine = true)
        )
    }

    @Test
    @Suppress("DEPRECATION")
    fun deprecatedNamesRenderTheSameTree() {
        val file = parse("[a]\nx = \"a = b\"")

        assertEquals(file.treeDump(), file.prettyStr())
        assertEquals(file.treeDump(emitLine = true), file.prettyStr(emitLine = true))
        assertEquals(
            file.treeDump(emitLine = true),
            StringBuilder().also { TomlNode.prettyPrint(file, it, emitLine = true) }.toString()
        )
    }

    @Serializable
    data class Values(
        val x: String,
        val list: List<String>,
        val map: Map<String, String>,
    )

    @Test
    fun ordinaryEncodingIsUnchanged() {
        val encoded = Toml.encodeToString(
            Values.serializer(),
            Values(x = "a = b", list = listOf("c = d"), map = mapOf("k" to "e = f"))
        )

        assertEquals(
            """
                x = "a = b"
                list = [ "c = d" ]

                [map]
                    k = "e = f"
            """.trimIndent(),
            encoded
        )
    }
}
