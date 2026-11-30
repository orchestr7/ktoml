package com.akuleshov7.ktoml.decoders

import com.akuleshov7.ktoml.Toml
import com.akuleshov7.ktoml.TomlDecoder
import com.akuleshov7.ktoml.TomlElement
import com.akuleshov7.ktoml.TomlInputConfig
import com.akuleshov7.ktoml.annotations.InternalKtomlApi
import com.akuleshov7.ktoml.exceptions.IllegalTypeException
import com.akuleshov7.ktoml.exceptions.InternalDecodingException
import com.akuleshov7.ktoml.tree.nodes.*
import com.akuleshov7.ktoml.tree.nodes.TomlKeyValue
import com.akuleshov7.ktoml.tree.nodes.pairs.keys.TomlKey
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.StructureKind
import kotlinx.serialization.encoding.CompositeDecoder
import kotlinx.serialization.modules.SerializersModule

/**
 * Sometimes, when you do not know the names of the TOML keys and cannot create a proper class with field names for parsing,
 * it can be useful to read and parse TOML tables to a map. This is exactly what this TomlMapDecoder is used for.
 *
 * PLEASE NOTE, THAT IT IS EXTREMELY UNSAFE TO USE THIS DECODER, AS IT WILL DECODE EVERYTHING, WITHOUT ANY TYPE-CHECKING
 *
 * @param rootNode toml table that we are trying to decode
 * @param fullTableKey fullTableKey for the current table
 * @param decodingElementIndex for iterating over the TOML table we are currently reading
 * @param kotlinxIndex for iteration inside the kotlinX loop: [decodeElementIndex -> decodeSerializableElement]
 * @param config TomlInput config
 * @param exposedRootNode node exposed to a format-aware custom serializer
 * @property serializersModule
 * @property toml active TOML format
 */
@ExperimentalSerializationApi
@InternalKtomlApi
public class TomlMapDecoder private constructor(
    private val rootNode: TomlNode,
    private val fullTableKey: TomlKey,
    private val config: TomlInputConfig,
    private var decodingElementIndex: Int = 0,
    private var kotlinxIndex: Int = 0,
    override val serializersModule: SerializersModule,
    final override val toml: Toml,
    private val exposedRootNode: TomlNode = rootNode,
) : TomlAbstractDecoder(), TomlDecoder {
    public constructor(
        rootNode: TomlTable,
        config: TomlInputConfig,
        decodingElementIndex: Int = 0,
        kotlinxIndex: Int = 0,
        serializersModule: SerializersModule,
    ) : this(
        rootNode,
        config,
        decodingElementIndex,
        kotlinxIndex,
        serializersModule,
        Toml(inputConfig = config, serializersModule = serializersModule),
    )

    internal constructor(
        rootNode: TomlTable,
        config: TomlInputConfig,
        decodingElementIndex: Int = 0,
        kotlinxIndex: Int = 0,
        serializersModule: SerializersModule,
        toml: Toml,
    ) : this(
        rootNode = rootNode,
        fullTableKey = rootNode.fullTableKey,
        config = config,
        decodingElementIndex = decodingElementIndex,
        kotlinxIndex = kotlinxIndex,
        serializersModule = serializersModule,
        toml = toml,
    )

    public constructor(
        rootNode: TomlFile,
        config: TomlInputConfig,
        decodingElementIndex: Int = 0,
        kotlinxIndex: Int = 0,
        serializersModule: SerializersModule,
    ) : this(
        rootNode,
        config,
        decodingElementIndex,
        kotlinxIndex,
        serializersModule,
        Toml(inputConfig = config, serializersModule = serializersModule),
    )

    internal constructor(
        rootNode: TomlFile,
        config: TomlInputConfig,
        decodingElementIndex: Int = 0,
        kotlinxIndex: Int = 0,
        serializersModule: SerializersModule,
        toml: Toml,
        exposedRootNode: TomlNode = rootNode,
    ) : this(
        rootNode = rootNode,
        fullTableKey = TomlKey(listOf("")),
        config = config,
        decodingElementIndex = decodingElementIndex,
        kotlinxIndex = kotlinxIndex,
        serializersModule = serializersModule,
        toml = toml,
        exposedRootNode = exposedRootNode,
    )

    override fun decodeTomlElement(): TomlElement = TomlElement(exposedRootNode)

    override fun decodeElementIndex(descriptor: SerialDescriptor): Int {
        // stubs are internal technical nodes that are not needed in this scenario
        if (rootNode.children.getOrNull(decodingElementIndex) is TomlStubEmptyNode) {
            skipStubs()
        } else {
            // we will iterate in the following way:
            // for [map]
            // a = 1
            // b = 2
            // kotlinxIndex will be (0, 1), (2 ,3)
            // and decodingElementIndex will be 0, 1 (as there are only two elements in the table: 'a' and 'b')
            decodingElementIndex = kotlinxIndex / 2
        }

        if (decodingElementIndex == rootNode.children.size) {
            return CompositeDecoder.DECODE_DONE
        }

        return kotlinxIndex++
    }

    override fun <T> decodeSerializableElement(
        descriptor: SerialDescriptor,
        index: Int,
        deserializer: DeserializationStrategy<T>,
        previousValue: T?
    ): T {
        // stubs are internal technical nodes that are not needed in this scenario
        skipStubs()
        return when (val processedNode = rootNode.children[decodingElementIndex]) {
            is TomlKeyValueArray -> if (index % 2 == 0) {
                processedNode.key.toString() as T
            } else {
                decodeTomlKeyValueArray(processedNode, deserializer)
            }
            is TomlKeyValue -> if (index % 2 == 0) {
                processedNode.key.toString() as T
            } else {
                decodeTomlKeyValue(processedNode, deserializer)
            }
            is TomlTable -> if (index % 2 == 0) {
                processedNode.name as T
            } else {
                decodeTomlTable(processedNode, deserializer)
            }
            else -> throw InternalDecodingException("Trying to decode ${processedNode.prettyStr()} with TomlMapDecoder, " +
                    "but faced an unknown type of Node")
        }
    }

    override fun decodeKeyValue(): TomlKeyValue {
        throw IllegalTypeException("""
            You are trying to decode a nested Table $fullTableKey with a <Map> type to some primitive type.
            For example: 
            [a]
              [a.b]
                  a = 2
                  
            should be decoded to Map<String, Map<String, Long>>, but not to Map<String, Long>
            """, rootNode.lineNo)
    }

    /**
     * TomlStubs are internal technical nodes that should be skipped during the decoding process.
     * And so we need to skip them with our iteration indices:
     * decodingElementIndex had step equals to 1
     * kotlinxIndex has step equals to 2 (because in kotlinx.serialization Maps have x2 index: one for key and one for value)
     */
    private fun skipStubs() {
        if (rootNode.children[decodingElementIndex] is TomlStubEmptyNode) {
            ++decodingElementIndex
            kotlinxIndex += 2
        }
    }

    private fun <T> decodeTomlKeyValue(
        processedNode: TomlNode,
        deserializer: DeserializationStrategy<T>
    ): T = if (deserializer.descriptor.kind == StructureKind.MAP) {
        decodeSerializableValue(deserializer)
    } else {
        // To have a type check, delegate decoding to TomlMainDecoder
        val rootNode = TomlElement(processedNode).asFileNode()
        TomlMainDecoder.decode(deserializer, rootNode, config, toml, processedNode)
    }

    private fun <T> decodeTomlKeyValueArray(
        processedNode: TomlKeyValueArray,
        deserializer: DeserializationStrategy<T>
    ): T = TomlArrayDecoder.decode(deserializer, processedNode, config, toml)

    private fun <T> decodeTomlTable(
        processedNode: TomlTable,
        deserializer: DeserializationStrategy<T>
    ): T = if (deserializer.descriptor.kind == StructureKind.CLASS) {
        var rootNode = TomlFile()
        rootNode.children.addAll(processedNode.children)
        TomlMainDecoder.decode(deserializer, rootNode, config, toml, processedNode)
    } else {
        TomlMapDecoder(
            processedNode,
            config,
            serializersModule = serializersModule,
            toml = toml,
        ).decodeSerializableValue(deserializer)
    }

    public companion object {
        /**
         * @param deserializer - deserializer provided by Kotlin compiler
         * @param rootNode - root node for decoding (created after parsing)
         * @param config - decoding configuration for parsing and serialization
         * @return decoded (deserialized) object of type T
         */
        public fun <T> decode(
            deserializer: DeserializationStrategy<T>,
            rootNode: TomlFile,
            config: TomlInputConfig = TomlInputConfig(),
        ): T = decode(deserializer, rootNode, config, Toml(inputConfig = config))

        internal fun <T> decode(
            deserializer: DeserializationStrategy<T>,
            rootNode: TomlFile,
            config: TomlInputConfig,
            toml: Toml,
            exposedRootNode: TomlNode = rootNode,
        ): T {
            val decoder = TomlMapDecoder(
                rootNode,
                config,
                serializersModule = toml.serializersModule,
                toml = toml,
                exposedRootNode = exposedRootNode,
            )
            return decoder.decodeSerializableValue(deserializer)
        }
    }
}
