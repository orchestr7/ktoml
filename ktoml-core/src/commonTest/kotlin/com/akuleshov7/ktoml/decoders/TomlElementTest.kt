package com.akuleshov7.ktoml.decoders

import com.akuleshov7.ktoml.Toml
import com.akuleshov7.ktoml.TomlDecoder
import com.akuleshov7.ktoml.TomlElement
import com.akuleshov7.ktoml.TomlElementKind
import com.akuleshov7.ktoml.TomlInputConfig
import com.akuleshov7.ktoml.annotations.ExperimentalKtomlApi
import com.akuleshov7.ktoml.annotations.InternalKtomlApi
import com.akuleshov7.ktoml.decodeFromTomlElement
import com.akuleshov7.ktoml.decodeFromTomlNode
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildClassSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertEquals
import kotlin.test.assertSame

@OptIn(ExperimentalKtomlApi::class)
class TomlElementTest {
    @Serializable
    private data class Known(val host: String)

    private data class RawSection(
        val keys: Set<String>,
        val values: Map<String, String>,
        val format: Toml,
    )

    private object RawSectionSerializer : KSerializer<RawSection> {
        override val descriptor: SerialDescriptor = buildClassSerialDescriptor("RawSection")

        override fun deserialize(decoder: Decoder): RawSection {
            val input = decoder as? TomlDecoder
                ?: throw SerializationException("RawSection can only be decoded from TOML")
            val element = input.decodeTomlElement()
            return RawSection(
                element.keys(),
                input.toml.decodeFromTomlElement(element),
                input.toml,
            )
        }

        override fun serialize(encoder: Encoder, value: RawSection): Nothing =
            error("Decode-only test serializer")
    }

    @Serializable
    private data class Document(
        val known: Known,
        @Serializable(with = RawSectionSerializer::class)
        val unknown: RawSection,
    )

    @Test
    fun exposesCurrentNestedTableAndActiveFormat() {
        val format = Toml(inputConfig = TomlInputConfig(ignoreUnknownNames = true))
        val decoded = format.decodeFromString(
            Document.serializer(),
            """
                [known]
                host = "localhost"

                [unknown]
                first = "one"
                second = "two"
            """.trimIndent(),
        )

        assertEquals(Known("localhost"), decoded.known)
        assertEquals(setOf("first", "second"), decoded.unknown.keys)
        assertEquals(mapOf("first" to "one", "second" to "two"), decoded.unknown.values)
        assertSame(format, decoded.unknown.format)
    }

    private data class TableNames(val names: Set<String>)

    private object TableNamesSerializer : KSerializer<TableNames> {
        override val descriptor: SerialDescriptor = buildClassSerialDescriptor("TableNames")

        override fun deserialize(decoder: Decoder): TableNames = TableNames(
            (decoder as TomlDecoder).decodeTomlElement().tables().keys
        )

        override fun serialize(encoder: Encoder, value: TableNames): Nothing =
            error("Decode-only test serializer")
    }

    @Test
    fun exposesDocumentTablesToTopLevelSerializer() {
        val result = Toml.decodeFromString(
            TableNamesSerializer,
            """
                [server]
                host = "localhost"

                [cache]
                url = "redis://localhost"
            """.trimIndent(),
        )

        assertEquals(setOf("server", "cache"), result.names)
    }

    private data class RawString(val value: String)

    private object RawStringSerializer : KSerializer<RawString> {
        override val descriptor: SerialDescriptor =
            PrimitiveSerialDescriptor("RawString", PrimitiveKind.STRING)

        override fun deserialize(decoder: Decoder): RawString {
            val input = decoder as TomlDecoder
            return RawString(input.toml.decodeFromTomlElement(input.decodeTomlElement()))
        }

        override fun serialize(encoder: Encoder, value: RawString): Nothing =
            error("Decode-only test serializer")
    }

    @Serializable
    private data class StringList(
        @Serializable(with = RawStringListSerializer::class)
        val values: List<RawString>,
    )

    private object RawStringListSerializer : KSerializer<List<RawString>> by
        ListSerializer(RawStringSerializer)

    @Test
    fun exposesCurrentArrayElement() {
        val result = Toml.decodeFromString(StringList.serializer(), "values = [\"one\", \"two\"]")

        assertEquals(listOf(RawString("one"), RawString("two")), result.values)
    }

    @Test
    fun parsesOnceAndDecodesTablesOnDemand() {
        val document: TomlElement = Toml.parseToTomlElement(
            """
                title = "example"
                [server]
                host = "localhost"
            """.trimIndent()
        )

        assertEquals(setOf("title", "server"), document.keys())
        assertEquals(Known("localhost"), Toml.decodeFromTomlElement(document.tables().getValue("server")))
    }

    @Test
    fun decodesArrayOfTablesElement() {
        val document = Toml.parseToTomlElement(
            """
                [[server]]
                host = "first"

                [[server]]
                host = "second"
            """.trimIndent()
        )
        val servers = document.tables().getValue("server")

        assertEquals(TomlElementKind.ARRAY, servers.kind)
        assertEquals(
            listOf(Known("first"), Known("second")),
            Toml.decodeFromTomlElement<List<Known>>(servers),
        )
    }

    private object RetainedElementSerializer : KSerializer<TomlElement> {
        override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("RetainedElement", PrimitiveKind.STRING)

        override fun deserialize(decoder: Decoder): TomlElement = (decoder as TomlDecoder).decodeTomlElement()

        override fun serialize(encoder: Encoder, value: TomlElement): Nothing = error("Decode-only test serializer")
    }

    private object ElementKindSerializer : KSerializer<TomlElementKind> {
        override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("ElementKind", PrimitiveKind.STRING)

        override fun deserialize(decoder: Decoder): TomlElementKind = (decoder as TomlDecoder).decodeTomlElement().kind

        override fun serialize(encoder: Encoder, value: TomlElementKind): Nothing = error("Decode-only test serializer")
    }

    private object ClassElementKindSerializer : KSerializer<TomlElementKind> by ElementKindSerializer {
        override val descriptor: SerialDescriptor = buildClassSerialDescriptor("ClassElementKind")
    }

    private object MapElementKindSerializer : KSerializer<TomlElementKind> by ElementKindSerializer {
        override val descriptor: SerialDescriptor = MapSerializer(String.serializer(), Int.serializer()).descriptor
    }

    @Serializable
    private data class RetainedValue(@Serializable(with = RetainedElementSerializer::class) val value: TomlElement)

    @Test
    fun preservesRetainedValueKindForCustomSerializers() {
        val values = mapOf(
            "\"one\"" to TomlElementKind.STRING,
            "42" to TomlElementKind.INTEGER,
            "1.5" to TomlElementKind.FLOAT,
            "true" to TomlElementKind.BOOLEAN,
            "1979-05-27" to TomlElementKind.DATE_TIME,
            "[1, 2]" to TomlElementKind.ARRAY,
        )
        for ((source, kind) in values) {
            val retained = Toml.decodeFromString(RetainedValue.serializer(), "value = $source").value
            assertEquals(kind, retained.kind)
            assertEquals(kind, Toml.decodeFromTomlElement(ElementKindSerializer, retained))
            assertEquals(kind, Toml.decodeFromTomlElement(ClassElementKindSerializer, retained))
        }
    }

    @Test
    fun preservesRetainedArrayKindForMapSerializer() {
        val ordinaryArray = Toml.decodeFromString(RetainedValue.serializer(), "value = [1, 2]").value
        val tableArray = Toml.parseToTomlElement("[[items]]\nx = 1").tables().getValue("items")

        for (array in listOf(ordinaryArray, tableArray)) {
            assertEquals(TomlElementKind.ARRAY, Toml.decodeFromTomlElement(MapElementKindSerializer, array))
        }
    }

    @Test
    fun decodesArrayOfTablesAsListOfMaps() {
        val source = """
            [[items]]
            x = 1
            y = 2

            [[items]]
            z = 3

            [[items]]
        """.trimIndent()
        val array = Toml.parseToTomlElement(source).tables().getValue("items")

        assertEquals(
            listOf(mapOf("x" to 1, "y" to 2), mapOf("z" to 3), emptyMap()),
            Toml.decodeFromTomlElement<List<Map<String, Int>>>(array),
        )
    }

    @OptIn(InternalKtomlApi::class)
    @Test
    fun decodedTablesCanBeLookedUpByFullPath() {
        val file = Toml.tomlParser.parseString("[a]\nhost = \"first\"\n[b.a]\nhost = \"second\"")
        val byPath = file.getRealTomlTables().associate {
            it.fullTableKey.toString() to Toml.decodeFromTomlNode<Known>(it)
        }

        assertEquals(Known("first"), byPath.getValue("a"))
        assertEquals(Known("second"), byPath.getValue("b.a"))
    }

    @Serializable
    private data class TwoFields(val first: String, val second: String)

    @Test
    fun repeatedlyDecodesRetainedTablesAsMapsAndClasses() {
        val source = "first = \"one\"\nsecond = \"two\""
        val elements = listOf(
            Toml.parseToTomlElement(source),
            Toml.parseToTomlElement("[section]\n$source").tables().getValue("section"),
        )
        for (element in elements) {
            repeat(3) {
                assertEquals(mapOf("first" to "one", "second" to "two"), Toml.decodeFromTomlElement(element))
                assertEquals(TwoFields("one", "two"), Toml.decodeFromTomlElement(element))
                assertEquals(setOf("first", "second"), element.keys())
            }
        }
    }

    @Serializable
    private data class Point(val x: Int)

    @Serializable
    private data class Nested(val a: Point)

    @Serializable
    private data class NestedList(val b: List<Nested>)

    @Test
    fun repeatedDecodingPreservesRetainedInlineTablesInArraysRegression() {
        val format = Toml(TomlInputConfig.compliant())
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
    fun decodesNullableRetainedValuesWithoutIteration() {
        for ((source, expected) in listOf("42" to 42, "null" to null)) {
            val format = Toml(inputConfig = TomlInputConfig(allowNullValues = true))
            val element = TomlElement(format.tomlParser.parseString("value = $source").children.single())
            assertEquals(expected, format.decodeFromTomlElement<Int?>(element))
        }
        val array = Toml.decodeFromString(RetainedValue.serializer(), "value = [1, 2]").value
        assertEquals(listOf(1, 2), Toml.decodeFromTomlElement<List<Int>?>(array))
        val table = Toml.parseToTomlElement("[server]\nhost = \"localhost\"").tables().getValue("server")
        assertEquals(Known("localhost"), Toml.decodeFromTomlElement<Known?>(table))
    }

    @Serializable
    private data class BooleanValue(val value: Boolean)

    @Test
    fun scalarElementCannotDecodeAsObjectOrMapWithMatchingKey() {
        val element = Toml.decodeFromString(RetainedValue.serializer(), "value = true").value
        assertFailsWith<SerializationException> { Toml.decodeFromTomlElement<BooleanValue>(element) }
        assertFailsWith<SerializationException> { Toml.decodeFromTomlElement<Map<String, Boolean>>(element) }
        assertEquals(true, Toml.decodeFromTomlElement<Boolean>(element))
    }

    @Test
    fun internalNodeBridgeDecodesLeavesArraysAndTablesWithoutReparenting() {
        val document = Toml.tomlParser.parseString("value = true\narray = [1, 2]\n[[server]]\nhost = \"localhost\"")
        val parents = document.children.map { it.parent }
        assertEquals(true, Toml.decodeFromTomlNode(Boolean.serializer(), document.children[0]))
        assertEquals(
            listOf(1, 2),
            Toml.decodeFromTomlNode(ListSerializer(Int.serializer()), document.children[1]),
        )
        assertEquals(
            listOf(Known("localhost")),
            Toml.decodeFromTomlNode(ListSerializer(Known.serializer()), document.children[2]),
        )
        assertEquals(parents, document.children.map { it.parent })
    }
}
