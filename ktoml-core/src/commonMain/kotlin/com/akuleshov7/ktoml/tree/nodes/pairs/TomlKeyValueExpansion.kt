/**
 * Non-mutating helpers used to expand dotted keys of retained key-value nodes into tables
 */

package com.akuleshov7.ktoml.tree.nodes

import com.akuleshov7.ktoml.tree.nodes.pairs.keys.TomlKey

/**
 * Same as [TomlKeyValue.createTomlTableFromDottedKey], but leaves this node untouched, so a retained
 * AST (for example an inline table inside an array value) can be expanded more than once.
 *
 * @param parentNode
 * @return the table that is parsed from a dotted key
 */
internal fun TomlKeyValue.tableForDottedKey(parentNode: TomlNode): TomlTable {
    // for a key: a.b.c it will be [a, b]
    val syntheticTablePrefix = key.keyParts.dropLast(1)
    // tables should contain fully qualified name, so we need to add parental name
    val parentalPrefix = when (parentNode) {
        is TomlTable -> parentNode.fullTableKey.keyParts
        is TomlArrayOfTablesElement -> (parentNode.parent as TomlTable).fullTableKey.keyParts
        else -> emptyList()
    }
    // and creating a new table that will be created from dotted key
    return TomlTable(
        TomlKey(parentalPrefix + syntheticTablePrefix),
        lineNo,
        type = TableType.PRIMITIVE,
        comments,
        inlineComment,
        true
    )
}

/**
 * Creates new key from the last dot-separated fragment. We reuse the original raw token
 * (e.g. the quoted "google.com") instead of re-parsing key.last(), which would unquote and
 * then wrongly re-split a quoted dot back into several tokens.
 *
 * @return the key without its dotted prefix
 */
internal fun TomlKeyValue.keyWithoutDottedPrefix(): TomlKey = TomlKey(listOf(key.keyParts.last()))

/**
 * @param newKey key of the copy
 * @return a detached copy of this key-value pair that shares its immutable value
 */
internal fun TomlKeyValue.copyWithKey(newKey: TomlKey = key): TomlNode = when (this) {
    is TomlKeyValuePrimitive -> TomlKeyValuePrimitive(newKey, value, lineNo, comments, inlineComment)
    is TomlKeyValueArray -> TomlKeyValueArray(newKey, value, lineNo, comments, inlineComment)
    else -> throw IllegalStateException("Unsupported key-value node: $this")
}
