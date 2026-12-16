@file:Suppress("HEADER_MISSING_IN_NON_SINGLE_CLASS_FILE", "MISSING_KDOC_TOP_LEVEL")

package com.akuleshov7.ktoml

import com.akuleshov7.ktoml.annotations.ExperimentalKtomlApi

/**
 * A config to change parsing behavior.
 * @property ignoreUnknownNames Whether to allow/prohibit unknown names during the deserialization
 * @property allowEmptyValues Whether to allow/prohibit empty values: a = # comment
 * @property allowNullValues Whether to allow/prohibit null values: a = null
 * @property allowEmptyToml Whether empty toml can be processed, if false - will throw an exception
 * @property allowEscapedQuotesInLiteralStrings Whether to allow/prohibit escaping of single quotes in literal strings
 * @property ignoreDefaultValues Whether to ignore default values
 * @property allowTableRedefinition Whether to allow redefining/duplicating tables and keys (e.g.
 *   declaring `[table]` twice or extending an already-defined table with dotted keys). The TOML
 *   spec forbids this, but ktoml has historically accepted it; set to `false` (as [compliant] does)
 *   for spec-conformant rejection.
 * @property explicitNulls Whether a nullable property must be present in the input to be decoded as `null`.
 *   TOML has no null value, so by default (`false`) a property that is nullable, has no default value and
 *   is missing from the input is decoded as `null`. This mirrors the encoder, which omits `null` properties
 *   when `TomlOutputConfig.ignoreNullValues` is enabled, so such values round-trip. Set to `true` to restore
 *   the strict behavior: every property without a default value, nullable or not, must be present, otherwise a
 *   [TomlDecodingException][com.akuleshov7.ktoml.exceptions.TomlDecodingException] reports the missing property.
 *   Declared default values are always used for missing properties; non-nullable properties without a default
 *   are always required. kotlinx.serialization does not expose `@Required` to formats, so a missing `@Required`
 *   nullable property is also decoded as `null` unless this option is enabled. When [ignoreDefaultValues] is
 *   enabled, every property is required and this option has no effect.
 */
public data class TomlInputConfig(
    public val ignoreUnknownNames: Boolean = false,
    public val allowEmptyValues: Boolean = true,
    public val allowNullValues: Boolean = true,
    public val allowEmptyToml: Boolean = true,
    public val allowEscapedQuotesInLiteralStrings: Boolean = true,
    public val ignoreDefaultValues: Boolean = false,
    @property:ExperimentalKtomlApi
    public val allowTableRedefinition: Boolean = true,
    @property:ExperimentalKtomlApi
    public val explicitNulls: Boolean = false,
) {
    /**
     * Retains the constructor and default-argument bridge used by upstream 0.7.1 binaries.
     */
    @Deprecated("Binary compatibility bridge for ktoml 0.7.1", level = DeprecationLevel.HIDDEN)
    public constructor(
        ignoreUnknownNames: Boolean = false,
        allowEmptyValues: Boolean = true,
        allowNullValues: Boolean = true,
        allowEmptyToml: Boolean = true,
        allowEscapedQuotesInLiteralStrings: Boolean = true,
        ignoreDefaultValues: Boolean = false,
    ) : this(
        ignoreUnknownNames,
        allowEmptyValues,
        allowNullValues,
        allowEmptyToml,
        allowEscapedQuotesInLiteralStrings,
        ignoreDefaultValues,
        allowTableRedefinition = true,
        explicitNulls = false,
    )

    /**
     * Retains the constructor and default-argument bridge that existed before [explicitNulls] was added.
     */
    @Deprecated("Binary compatibility bridge for configs without explicitNulls", level = DeprecationLevel.HIDDEN)
    public constructor(
        ignoreUnknownNames: Boolean = false,
        allowEmptyValues: Boolean = true,
        allowNullValues: Boolean = true,
        allowEmptyToml: Boolean = true,
        allowEscapedQuotesInLiteralStrings: Boolean = true,
        ignoreDefaultValues: Boolean = false,
        allowTableRedefinition: Boolean = true,
    ) : this(
        ignoreUnknownNames,
        allowEmptyValues,
        allowNullValues,
        allowEmptyToml,
        allowEscapedQuotesInLiteralStrings,
        ignoreDefaultValues,
        allowTableRedefinition,
        explicitNulls = false,
    )

    /**
     * Retains upstream 0.7.1 copy signatures while preserving this config's table and null policies.
     *
     * @param ignoreUnknownNames Whether to ignore unknown names during deserialization
     * @param allowEmptyValues Whether to allow empty values
     * @param allowNullValues Whether to allow null values
     * @param allowEmptyToml Whether to allow an empty document
     * @param allowEscapedQuotesInLiteralStrings Whether to allow escaped quotes in literal strings
     * @param ignoreDefaultValues Whether to ignore default values
     * @return A config with the requested values and the original table redefinition and null policies
     */
    @Suppress("TOO_MANY_PARAMETERS", "WRONG_OVERLOADING_FUNCTION_ARGUMENTS")
    @Deprecated("Binary compatibility bridge for ktoml 0.7.1", level = DeprecationLevel.HIDDEN)
    public fun copy(
        ignoreUnknownNames: Boolean = this.ignoreUnknownNames,
        allowEmptyValues: Boolean = this.allowEmptyValues,
        allowNullValues: Boolean = this.allowNullValues,
        allowEmptyToml: Boolean = this.allowEmptyToml,
        allowEscapedQuotesInLiteralStrings: Boolean = this.allowEscapedQuotesInLiteralStrings,
        ignoreDefaultValues: Boolean = this.ignoreDefaultValues,
    ): TomlInputConfig = TomlInputConfig(
        ignoreUnknownNames,
        allowEmptyValues,
        allowNullValues,
        allowEmptyToml,
        allowEscapedQuotesInLiteralStrings,
        ignoreDefaultValues,
        allowTableRedefinition = this.allowTableRedefinition,
        explicitNulls = this.explicitNulls,
    )

    /**
     * Retains the copy signature that existed before [explicitNulls] was added, preserving this config's null policy.
     *
     * @param ignoreUnknownNames Whether to ignore unknown names during deserialization
     * @param allowEmptyValues Whether to allow empty values
     * @param allowNullValues Whether to allow null values
     * @param allowEmptyToml Whether to allow an empty document
     * @param allowEscapedQuotesInLiteralStrings Whether to allow escaped quotes in literal strings
     * @param ignoreDefaultValues Whether to ignore default values
     * @param allowTableRedefinition Whether to allow redefining tables and keys
     * @return A config with the requested values and the original [explicitNulls] policy
     */
    @Suppress("TOO_MANY_PARAMETERS", "WRONG_OVERLOADING_FUNCTION_ARGUMENTS")
    @Deprecated("Binary compatibility bridge for configs without explicitNulls", level = DeprecationLevel.HIDDEN)
    public fun copy(
        ignoreUnknownNames: Boolean = this.ignoreUnknownNames,
        allowEmptyValues: Boolean = this.allowEmptyValues,
        allowNullValues: Boolean = this.allowNullValues,
        allowEmptyToml: Boolean = this.allowEmptyToml,
        allowEscapedQuotesInLiteralStrings: Boolean = this.allowEscapedQuotesInLiteralStrings,
        ignoreDefaultValues: Boolean = this.ignoreDefaultValues,
        allowTableRedefinition: Boolean = this.allowTableRedefinition,
    ): TomlInputConfig = TomlInputConfig(
        ignoreUnknownNames,
        allowEmptyValues,
        allowNullValues,
        allowEmptyToml,
        allowEscapedQuotesInLiteralStrings,
        ignoreDefaultValues,
        allowTableRedefinition,
        explicitNulls = this.explicitNulls,
    )

    public companion object {
        /**
         * Creates a config populated with values compliant with the TOML spec. A missing nullable property
         * without a default value is decoded as `null`, because omission is the only way to express null in TOML.
         *
         * @param ignoreUnknownNames Whether to allow/prohibit unknown names during the deserialization
         * @param allowEmptyToml Whether empty toml can be processed, if false - will throw an exception
         * @return A TOML spec-compliant input config
         */
        public fun compliant(
            ignoreUnknownNames: Boolean = false,
            allowEmptyToml: Boolean = true
        ): TomlInputConfig =
            TomlInputConfig(
                ignoreUnknownNames,
                allowEmptyValues = false,
                allowNullValues = false,
                allowEmptyToml,
                allowEscapedQuotesInLiteralStrings = false,
                allowTableRedefinition = false,
            )
    }
}

/**
 * A config to change writing behavior.
 *
 * @property indentation The number of spaces in the indents for the serialization
 * @property allowEscapedQuotesInLiteralStrings Whether to allow/prohibit escaping of single quotes in literal strings
 * @property ignoreNullValues Whether to ignore null values
 * @property ignoreDefaultValues Whether to ignore default values
 * @property explicitTables Whether to explicitly define parent tables
 * @property allowNullValues Whether a `null` literal may be written. TOML has no null value. Null class properties
 *   are omitted when [ignoreNullValues] is enabled, but a null array element or map value cannot be omitted without
 *   changing the data. When this option is `false` (as in [compliant]), encoding such a value, or a null property
 *   while [ignoreNullValues] is disabled, throws a
 *   [TomlEncodingException][com.akuleshov7.ktoml.exceptions.TomlEncodingException] instead of producing invalid
 *   TOML. The default `true` keeps writing ktoml's non-standard `null` literal, which [TomlInputConfig] accepts
 *   unless its `allowNullValues` is disabled.
 */
public data class TomlOutputConfig(
    public val indentation: TomlIndentation = TomlIndentation.FOUR_SPACES,
    public val allowEscapedQuotesInLiteralStrings: Boolean = true,
    public val ignoreNullValues: Boolean = true,
    public val ignoreDefaultValues: Boolean = false,
    public val explicitTables: Boolean = false,
    @property:ExperimentalKtomlApi
    public val allowNullValues: Boolean = true,
) {
    /**
     * Retains the constructor and default-argument bridge used by upstream 0.7.1 binaries.
     */
    @Deprecated("Binary compatibility bridge for ktoml 0.7.1", level = DeprecationLevel.HIDDEN)
    public constructor(
        indentation: TomlIndentation = TomlIndentation.FOUR_SPACES,
        allowEscapedQuotesInLiteralStrings: Boolean = true,
        ignoreNullValues: Boolean = true,
        ignoreDefaultValues: Boolean = false,
        explicitTables: Boolean = false,
    ) : this(
        indentation,
        allowEscapedQuotesInLiteralStrings,
        ignoreNullValues,
        ignoreDefaultValues,
        explicitTables,
        allowNullValues = true,
    )

    /**
     * Retains upstream 0.7.1 copy signatures while preserving this config's null policy.
     *
     * @param indentation The number of spaces in the indents for the serialization
     * @param allowEscapedQuotesInLiteralStrings Whether to allow/prohibit escaping of single quotes in literal strings
     * @param ignoreNullValues Whether to ignore null values
     * @param ignoreDefaultValues Whether to ignore default values
     * @param explicitTables Whether to explicitly define parent tables
     * @return A config with the requested values and the original [allowNullValues] policy
     */
    @Deprecated("Binary compatibility bridge for ktoml 0.7.1", level = DeprecationLevel.HIDDEN)
    public fun copy(
        indentation: TomlIndentation = this.indentation,
        allowEscapedQuotesInLiteralStrings: Boolean = this.allowEscapedQuotesInLiteralStrings,
        ignoreNullValues: Boolean = this.ignoreNullValues,
        ignoreDefaultValues: Boolean = this.ignoreDefaultValues,
        explicitTables: Boolean = this.explicitTables,
    ): TomlOutputConfig = TomlOutputConfig(
        indentation,
        allowEscapedQuotesInLiteralStrings,
        ignoreNullValues,
        ignoreDefaultValues,
        explicitTables,
        allowNullValues = this.allowNullValues,
    )

    public companion object {
        /**
         * Creates a config populated with values compliant with the TOML spec. Null class properties are
         * omitted; a null list element or map value has no TOML representation and fails encoding.
         *
         * @param indentation The number of spaces in the indents for the serialization
         * @param ignoreDefaultValues Whether to ignore default values
         * @param explicitTables Whether to explicitly define parent tables
         * @return A TOML spec-compliant output config
         */
        public fun compliant(
            indentation: TomlIndentation = TomlIndentation.FOUR_SPACES,
            ignoreDefaultValues: Boolean = false,
            explicitTables: Boolean = false,
        ): TomlOutputConfig =
            TomlOutputConfig(
                indentation,
                allowEscapedQuotesInLiteralStrings = false,
                ignoreNullValues = true,
                ignoreDefaultValues,
                explicitTables,
                allowNullValues = false,
            )
    }
}

/**
 * @property value The indent string, used for the formatting during serialization
 */
public enum class TomlIndentation(public val value: String) {
    FOUR_SPACES("    "),
    NONE(""),
    TAB("\t"),
    TWO_SPACES("  "),
    ;
}
