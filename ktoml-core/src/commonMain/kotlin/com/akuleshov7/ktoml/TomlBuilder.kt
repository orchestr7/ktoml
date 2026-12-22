/**
 * Builder DSL for creating configured [Toml] instances.
 */

package com.akuleshov7.ktoml

import com.akuleshov7.ktoml.annotations.ExperimentalKtomlApi
import kotlinx.serialization.modules.SerializersModule

/**
 * Builder of a [Toml] instance, used by the `Toml { }` factory function.
 * Its initial state is copied from the `from` instance.
 *
 * @param from instance whose settings are copied
 */
@ExperimentalKtomlApi
public class TomlBuilder internal constructor(from: Toml) {
    /**
     * Module with contextual and polymorphic serializers.
     */
    public var serializersModule: SerializersModule = from.serializersModule
    private val inputBuilder = TomlInputConfigBuilder(from.currentInputConfig)
    private val outputBuilder = TomlOutputConfigBuilder(from.currentOutputConfig)

    /**
     * Changes the settings used for decoding (parsing) TOML.
     *
     * @param block changes applied to the input config
     */
    public fun input(block: TomlInputConfigBuilder.() -> Unit) {
        inputBuilder.block()
    }

    /**
     * Changes the settings used for encoding (writing) TOML.
     *
     * @param block changes applied to the output config
     */
    public fun output(block: TomlOutputConfigBuilder.() -> Unit) {
        outputBuilder.block()
    }

    internal fun build(): Toml = Toml(
        inputConfig = inputBuilder.build(),
        outputConfig = outputBuilder.build(),
        serializersModule = serializersModule,
    )
}

/**
 * Mutable view of [TomlInputConfig] used inside `Toml { input { } }`.
 * See [TomlInputConfig] for the meaning of each option.
 *
 * @param from config whose values are copied
 */
@ExperimentalKtomlApi
public class TomlInputConfigBuilder internal constructor(from: TomlInputConfig) {
    /** See [TomlInputConfig.ignoreUnknownNames]. */
    public var ignoreUnknownNames: Boolean = from.ignoreUnknownNames

    /** See [TomlInputConfig.allowEmptyValues]. */
    public var allowEmptyValues: Boolean = from.allowEmptyValues

    /** See [TomlInputConfig.allowNullValues]. */
    public var allowNullValues: Boolean = from.allowNullValues

    /** See [TomlInputConfig.allowEmptyToml]. */
    public var allowEmptyToml: Boolean = from.allowEmptyToml

    /** See [TomlInputConfig.allowEscapedQuotesInLiteralStrings]. */
    public var allowEscapedQuotesInLiteralStrings: Boolean = from.allowEscapedQuotesInLiteralStrings

    /** See [TomlInputConfig.ignoreDefaultValues]. */
    public var ignoreDefaultValues: Boolean = from.ignoreDefaultValues

    /** See [TomlInputConfig.allowTableRedefinition]. */
    public var allowTableRedefinition: Boolean = from.allowTableRedefinition

    /** See [TomlInputConfig.explicitNulls]. */
    public var explicitNulls: Boolean = from.explicitNulls

    internal fun build(): TomlInputConfig = TomlInputConfig(
        ignoreUnknownNames = ignoreUnknownNames,
        allowEmptyValues = allowEmptyValues,
        allowNullValues = allowNullValues,
        allowEmptyToml = allowEmptyToml,
        allowEscapedQuotesInLiteralStrings = allowEscapedQuotesInLiteralStrings,
        ignoreDefaultValues = ignoreDefaultValues,
        allowTableRedefinition = allowTableRedefinition,
        explicitNulls = explicitNulls,
    )
}

/**
 * Mutable view of [TomlOutputConfig] used inside `Toml { output { } }`.
 * See [TomlOutputConfig] for the meaning of each option.
 *
 * @param from config whose values are copied
 */
@ExperimentalKtomlApi
public class TomlOutputConfigBuilder internal constructor(from: TomlOutputConfig) {
    /** See [TomlOutputConfig.indentation]. */
    public var indentation: TomlIndentation = from.indentation

    /** See [TomlOutputConfig.allowEscapedQuotesInLiteralStrings]. */
    public var allowEscapedQuotesInLiteralStrings: Boolean = from.allowEscapedQuotesInLiteralStrings

    /** See [TomlOutputConfig.ignoreNullValues]. */
    public var ignoreNullValues: Boolean = from.ignoreNullValues

    /** See [TomlOutputConfig.ignoreDefaultValues]. */
    public var ignoreDefaultValues: Boolean = from.ignoreDefaultValues

    /** See [TomlOutputConfig.explicitTables]. */
    public var explicitTables: Boolean = from.explicitTables

    /** See [TomlOutputConfig.allowNullValues]. */
    public var allowNullValues: Boolean = from.allowNullValues

    internal fun build(): TomlOutputConfig = TomlOutputConfig(
        indentation = indentation,
        allowEscapedQuotesInLiteralStrings = allowEscapedQuotesInLiteralStrings,
        ignoreNullValues = ignoreNullValues,
        ignoreDefaultValues = ignoreDefaultValues,
        explicitTables = explicitTables,
        allowNullValues = allowNullValues,
    )
}

/**
 * Creates a [Toml] instance configured by [builderAction], starting from the settings of [from].
 *
 * ```kotlin
 * val toml = Toml {
 *     input { ignoreUnknownNames = true }
 *     output { indentation = TomlIndentation.TWO_SPACES }
 * }
 * val strict = Toml(from = toml) {
 *     input { allowTableRedefinition = false }
 * }
 * ```
 *
 * The returned instance is always a plain [Toml], even when [from] is a subclass.
 *
 * @param from instance whose input config, output config and serializers module are copied
 * @param builderAction changes applied on top of the settings copied from [from]
 * @return a new [Toml] instance with the resulting configuration
 */
@ExperimentalKtomlApi
@Suppress("FUNCTION_NAME_INCORRECT_CASE")
public fun Toml(from: Toml = Toml.Default, builderAction: TomlBuilder.() -> Unit): Toml {
    val builder = TomlBuilder(from)
    builder.builderAction()
    return builder.build()
}
