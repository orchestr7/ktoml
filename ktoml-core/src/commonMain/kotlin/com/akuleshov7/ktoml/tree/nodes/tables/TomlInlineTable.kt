package com.akuleshov7.ktoml.tree.nodes

import com.akuleshov7.ktoml.TomlInputConfig
import com.akuleshov7.ktoml.TomlOutputConfig
import com.akuleshov7.ktoml.annotations.InternalKtomlApi
import com.akuleshov7.ktoml.exceptions.ParseException
import com.akuleshov7.ktoml.parsers.*
import com.akuleshov7.ktoml.tree.nodes.pairs.keys.TomlKey
import com.akuleshov7.ktoml.tree.nodes.tables.InlineTableType
import com.akuleshov7.ktoml.writers.TomlEmitter

/**
 * Class for parsing and representing of inline tables: inline = { a = 5, b = 6 , c = 7 }
 *
 * @param lineNo
 * @param comments
 * @param inlineComment
 * @param validate whether to reject duplicate or overwritten inline-table keys
 * @param inlineTableType type of inline table (primitive or array)
 * @property tomlKeyValues The key-value pairs in the inline table
 * @property multiline whether the inline table should be written in multiple lines
 * @property key null when this inline table is part of array of tables
 */
@InternalKtomlApi
public class TomlInlineTable internal constructor(
    public val key: TomlKey?,
    internal val tomlKeyValues: List<TomlNode>,
    private val inlineTableType: InlineTableType,
    public val multiline: Boolean = false,
    lineNo: Int,
    comments: List<String> = emptyList(),
    inlineComment: String = "",
    validate: Boolean = false,
) : TomlNode(
    lineNo,
    comments,
    inlineComment
) {
    @Suppress("CUSTOM_GETTERS_SETTERS")
    override val name: String get() = key.toString()

    init {
        if (validate) {
            tomlKeyValues.validateInlineTableDefinitions(lineNo)
        }
    }

    public constructor(
        keyValuePair: Pair<String, String>,
        lineNo: Int,
        comments: List<String> = emptyList(),
        inlineComment: String = "",
        config: TomlInputConfig = TomlInputConfig(),
        inlineTableType: InlineTableType = InlineTableType.PRIMITIVE,
        multiline: Boolean = false,
    ) : this(
        TomlKey(keyValuePair.first, lineNo),
        keyValuePair.second.parseInlineTableValue(keyValuePair, lineNo, config),
        inlineTableType,
        multiline,
        lineNo,
        comments,
        inlineComment,
        validate = !config.allowTableRedefinition,
    )

    public fun returnTable(
        tomlFileHead: TomlFile,
        currentParentalNode: TomlNode,
        validate: Boolean = false
    ): TomlTable {
        val tomlTable = createTableRoot(currentParentalNode)
        // Build the complete value before attaching it to the document. Nested dotted keys
        // must not make an already-closed inline table look like one still under construction.
        val valueRoot = TomlFile()
        valueRoot.insertTableToTree(tomlTable, insertionType = TableInsertionType.INLINE_TABLE)

        // FixMe: this code duplication can be unified with the logic in TomlParser
        // The expansion never mutates or reparents this inline table's own nodes: retained values
        // (e.g. inline tables inside arrays) are expanded again on every decode.
        tomlKeyValues.forEach { keyValue ->
            when {
                keyValue is TomlKeyValue && keyValue.key.isDotted -> {
                    // in case parser has faced dot-separated complex key (a.b.c) it should create proper table [a.b],
                    // because table is the same as dotted key. Dotted keys inside an inline table live
                    // in the inline table's own section, so the table's own depth is the container.
                    val newTableSection = keyValue.tableForDottedKey(tomlTable)

                    valueRoot
                        .insertTableToTree(
                            newTableSection,
                            insertionType = TableInsertionType.DOTTED_KEY,
                            containerDepth = tomlTable.tablesList.size,
                            validate = validate
                        )
                        .appendChild(keyValue.copyWithKey(keyValue.keyWithoutDottedPrefix()))
                }

                keyValue is TomlInlineTable -> valueRoot.insertTableToTree(
                    keyValue.returnTable(valueRoot, tomlTable, validate),
                    insertionType = TableInsertionType.INLINE_TABLE,
                    containerDepth = tomlTable.tablesList.size,
                    validate = validate
                )

                keyValue is TomlArrayOfTablesElement -> {
                    val element = TomlArrayOfTablesElement(keyValue.lineNo, keyValue.comments, keyValue.inlineComment)
                    tomlTable.appendChild(element)
                    element.expandInlineElementChildren(keyValue.children, valueRoot, validate)
                }

                // otherwise, it should simply append the keyValue to the parent
                else -> tomlTable.appendChild(keyValue.detachedCopy())
            }
        }
        return tomlTable
    }

    /**
     * Fills this freshly created array-of-tables element from [source], expanding dotted keys and
     * nested inline values. The temporary value tree preserves each prefix and the element that owns it.
     */
    private fun TomlArrayOfTablesElement.expandInlineElementChildren(
        source: List<TomlNode>,
        tomlFileHead: TomlFile,
        validate: Boolean
    ) {
        val containerDepth = (parent as TomlTable).fullTableKey.keyParts.size
        // plain pairs come first, followed by the tables expanded from dotted keys and inline values
        val (expandable, plain) = source.partition {
            (it is TomlKeyValue && it.key.isDotted) || it is TomlInlineTable
        }
        plain.forEach { appendChild(it.detachedCopy()) }
        expandable.forEach { child ->
            when {
                child is TomlKeyValue && child.key.isDotted ->
                    tomlFileHead.insertTableToTree(
                        child.tableForDottedKey(this),
                        insertionType = TableInsertionType.DOTTED_KEY,
                        containerDepth = containerDepth,
                        validate = validate
                    ).appendChild(child.copyWithKey(child.keyWithoutDottedPrefix()))
                child is TomlInlineTable ->
                    tomlFileHead.insertTableToTree(
                        child.returnTable(tomlFileHead, this, validate),
                        insertionType = TableInsertionType.INLINE_TABLE,
                        containerDepth = containerDepth,
                        validate = validate
                    )
            }
        }
    }

    private fun TomlNode.detachedCopy(): TomlNode = when (this) {
        is TomlKeyValue -> copyWithKey()
        is TomlStubEmptyNode -> TomlStubEmptyNode(lineNo)
        else -> this
    }

    public override fun write(
        emitter: TomlEmitter,
        config: TomlOutputConfig
    ) {
        key?.let {
            it.write(emitter)
            emitter.emitPairDelimiter()
        }

        when (inlineTableType) {
            InlineTableType.PRIMITIVE -> emitter.startInlineTable()
            InlineTableType.ARRAY -> emitter.startArray()
        }

        val isMultiline = multiline && inlineTableType == InlineTableType.ARRAY
        if (isMultiline) {
            emitter.indent()
        }
        tomlKeyValues.forEachIndexed { i, pair ->
            if (i > 0) {
                emitter.emitElementDelimiter()
            }
            if (isMultiline) {
                emitter.emitNewLine()
            } else {
                emitter.emitWhitespace()
            }

            pair.write(emitter, config)
        }
        if (isMultiline) {
            emitter.dedent()
        }

        if (!isMultiline) {
            emitter.emitWhitespace()
        }

        writeEnding(emitter, isMultiline)
    }

    private fun writeEnding(emitter: TomlEmitter, isMultiline: Boolean) {
        when (inlineTableType) {
            InlineTableType.PRIMITIVE -> emitter.endInlineTable()
            InlineTableType.ARRAY -> {
                if (isMultiline) {
                    emitter.emitNewLine()
                }
                emitter.emitIndent()
                    .endArray()
            }
        }
    }

    private fun createTableRoot(currentParentalNode: TomlNode): TomlTable = TomlTable(
        TomlKey(
            when (currentParentalNode) {
                is TomlTable -> currentParentalNode.fullTableKey.keyParts + key!!.keyParts
                is TomlArrayOfTablesElement -> (currentParentalNode.parent as TomlTable)
                    .fullTableKey.keyParts + key!!.keyParts
                // use the split key parts (a.b.c -> [a, b, c]) so that dotted inline-table keys
                // expand into nested tables; `name` would be the joined "a.b.c" single token.
                else -> key?.keyParts ?: listOf(name)
            },
        ),
        lineNo,
        type = if (this.isInlineArrayOfTables()) {
            TableType.ARRAY
        } else {
            TableType.PRIMITIVE
        },
        comments,
        inlineComment
    )

    private fun isInlineArrayOfTables(): Boolean = tomlKeyValues.any { it is TomlArrayOfTablesElement }

    public companion object {
        /**
         * Builds an inline table that is an element of an array of values (e.g. `[ {a = 1}, "b" ]`).
         * Such an element has no key of its own; its dotted keys are still expanded into nested
         * tables when the AST is converted/decoded.
         *
         * @param rawInlineTable the raw `{ ... }` string of the element
         * @param lineNo
         * @param config
         * @return a keyless [TomlInlineTable] for use inside a [com.akuleshov7.ktoml.tree.nodes.pairs.values.TomlArray]
         */
        internal fun parseArrayElement(
            rawInlineTable: String,
            lineNo: Int,
            config: TomlInputConfig
        ): TomlInlineTable = TomlInlineTable(
            key = null,
            tomlKeyValues = rawInlineTable.parseInlineTableValue("" to rawInlineTable, lineNo, config),
            inlineTableType = InlineTableType.PRIMITIVE,
            lineNo = lineNo,
            validate = !config.allowTableRedefinition,
        )

        private fun String.parseInlineTableValue(
            keyValuePair: Pair<String, String>,
            lineNo: Int,
            config: TomlInputConfig
        ): List<TomlNode> {
            if (this.startsWithIgnoreAllWhitespaces("[{")) {
                return parseInlineArrayOfTables(keyValuePair, lineNo, config)
            }

            val inlineTableContent = this.trimCurlyBraces().trim()
            // An empty inline table `{}` is valid, but a lone comma `{,}` is not — so only treat a
            // truly empty body as the empty table, before stripping the (TOML 1.1) trailing comma.
            // A stray comma elsewhere (e.g. `x=3,,y=4`) still leaves an empty element that fails.
            if (inlineTableContent.isEmpty()) {
                return listOf(TomlStubEmptyNode(lineNo))
            }
            val parsedList = inlineTableContent
                .removeTrailingComma()
                .trim()
                .splitInlineTableToKeyValue(config.allowEscapedQuotesInLiteralStrings)
                .map {
                    it.parseTomlKeyValue(lineNo, comments = emptyList(), inlineComment = "", config)
                }

            return parsedList
        }

        /**
         * Returns true when this `[ ... ]` array is a pure array of inline tables (`[{..}, {..}]`),
         * as opposed to a mixed array that merely starts with an inline table (`[{..}, "b", 1]`).
         * Only the former is modelled as an array-of-tables; the latter is a normal array whose
         * elements happen to include inline tables.
         *
         * @param allowEscapedQuotesInLiteralStrings legacy literal-string escape mode
         * @return true if every top-level element of this array is an inline table
         */
        internal fun String.isArrayOfInlineTables(allowEscapedQuotesInLiteralStrings: Boolean = false): Boolean {
            val elements = this.trim().splitInlineArrayOfTables(allowEscapedQuotesInLiteralStrings)
            return elements.isNotEmpty() && elements.all { it.startsWithIgnoreAllWhitespaces("{") }
        }

        private fun String.parseInlineArrayOfTables(
            keyValuePair: Pair<String, String>,
            lineNo: Int,
            config: TomlInputConfig
        ): List<TomlNode> {
            val inlineTableValues = this.splitInlineArrayOfTables(config.allowEscapedQuotesInLiteralStrings)

            return inlineTableValues.map { tableValue ->
                val inlineTableValues = tableValue.parseInlineTableValue(
                    keyValuePair.first to tableValue.trim(),
                    lineNo,
                    config,
                )

                TomlArrayOfTablesElement(lineNo, emptyList(), "").also { arrayOfTableElement ->
                    inlineTableValues.forEach { value ->
                        arrayOfTableElement.appendChild(value)
                    }
                }
            }
        }

        /**
         * Splits a `[ {..}, {..} ]` array of inline tables into its top-level `{..}` elements.
         *
         * A comma only separates elements when it sits at nesting depth zero (outside every `{}`,
         * `[]` and string). This is depth-aware, so an element may itself contain nested arrays or
         * inline tables (e.g. `{a.b = [{c.d = 1}]}`) without the inner `}`/`]` being mistaken for
         * an element boundary.
         */
        private fun String.splitInlineArrayOfTables(allowEscapedQuotesInLiteralStrings: Boolean): List<String> {
            val elements = removePrefix("[").removeSuffix("]")
                .splitInlineTableToKeyValue(allowEscapedQuotesInLiteralStrings)
            // Only a single trailing comma is optional; interior empty entries are invalid.
            return if (elements.last().isBlank()) elements.dropLast(1) else elements
        }

        /**
         * Splits only on commas outside strings, nested arrays and nested inline tables.
         *
         * @param allowEscapedQuotesInLiteralStrings legacy literal-string escape mode
         * @return top-level entries
         */
        private fun String.splitInlineTableToKeyValue(
            allowEscapedQuotesInLiteralStrings: Boolean,
        ): List<String> {
            val entries: MutableList<String> = mutableListOf()
            var depth = 0
            var start = 0
            indicesOutsideQuotes(allowEscapedQuotesInLiteralStrings).forEach { index ->
                when (this[index]) {
                    '[', '{' -> depth++
                    ']', '}' -> depth--
                    ',' -> if (depth == 0) {
                        entries.add(substring(start, index).trim())
                        start = index + 1
                    }
                }
            }
            entries.add(substring(start).trim())
            return entries
        }
    }
}

private fun List<TomlNode>.validateInlineTableDefinitions(lineNo: Int) {
    val definedPaths: MutableSet<List<String>> = mutableSetOf()
    forEach { node ->
        when (node) {
            is TomlKeyValue -> node.key.keyPartNames(lineNo).registerInlineTablePath(definedPaths, lineNo)
            is TomlInlineTable -> {
                node.key?.keyPartNames(lineNo)?.registerInlineTablePath(definedPaths, lineNo)
                node.tomlKeyValues.validateInlineTableDefinitions(node.lineNo)
            }
            is TomlArrayOfTablesElement -> node.children.validateInlineTableDefinitions(node.lineNo)
            else -> {}
        }
    }
}

private fun TomlKey.keyPartNames(lineNo: Int): List<String> = keyParts.map { it.parseKeyName(lineNo) }

private fun List<String>.registerInlineTablePath(
    definedPaths: MutableSet<List<String>>,
    lineNo: Int,
) {
    definedPaths.firstOrNull { it == this }?.let {
        throw ParseException("Duplicate inline table key '${displayPath()}'", lineNo)
    }

    parentPaths().firstOrNull { it in definedPaths }?.let { ancestor ->
        throw ParseException(
            "Cannot extend inline table key '${ancestor.displayPath()}' with '${displayPath()}'",
            lineNo,
        )
    }

    definedPaths.firstOrNull { it.size > size && it.take(size) == this }?.let { descendant ->
        throw ParseException(
            "Cannot overwrite inline table key '${displayPath()}' that already contains '${descendant.displayPath()}'",
            lineNo,
        )
    }

    definedPaths += this
}

private fun List<String>.parentPaths(): List<List<String>> = (1 until size).map { take(it) }

private fun List<String>.displayPath(): String = joinToString(".")
