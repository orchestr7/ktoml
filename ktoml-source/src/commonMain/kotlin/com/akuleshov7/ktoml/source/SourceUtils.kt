/**
 * Utility methods for the ktoml-source module
 */

package com.akuleshov7.ktoml.source

import com.akuleshov7.ktoml.annotations.InternalKtomlApi
import com.akuleshov7.ktoml.okio.readTomlLines

import okio.BufferedSource
import okio.Source
import okio.buffer
import okio.use

/**
 * Read from source one line at a time and passes the lines to the [decoder] function.
 * Malformed UTF-8 is rejected with a [com.akuleshov7.ktoml.exceptions.TomlDecodingException].
 *
 * @param decoder
 * @return decoded lines
 */
@Deprecated(
    "Use a BufferedSource with the ktoml-okio extensions. " +
            "This compatibility helper closes the source after decoding."
)
@InternalKtomlApi
public inline fun <T> Source.useLines(decoder: (Sequence<String>) -> T): T = buffer().use { source ->
    decoder(source.tomlLines())
}

/**
 * @return lazily decoded lines of a UTF-8 TOML document
 */
@PublishedApi
internal fun BufferedSource.tomlLines(): Sequence<String> = readTomlLines()
