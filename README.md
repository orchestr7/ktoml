 ## <img src="/ktoml.png" width="300px"/>

[![Releases](https://img.shields.io/github/v/release/orchestr7/ktoml)](https://github.com/orchestr7/ktoml/releases)
[![Maven Central](https://img.shields.io/maven-central/v/com.akuleshov7/ktoml-core)](https://search.maven.org/artifact/com.akuleshov7/ktoml-core/)
[![License](https://img.shields.io/github/license/orchestr7/ktoml)](https://github.com/orchestr7/ktoml/blob/main/LICENSE)
![Build and test](https://github.com/orchestr7/ktoml/actions/workflows/build_and_test.yml/badge.svg?branch=main)
![Lines of code](https://sloc.xyz/github/orchestr7/ktoml/?category=code)
![Hits-of-Code](https://hitsofcode.com/github/orchestr7/ktoml?branch=main)
![GitHub repo size](https://img.shields.io/github/repo-size/orchestr7/ktoml)
![Run deteKT](https://github.com/orchestr7/ktoml/actions/workflows/detekt.yml/badge.svg?branch=main)
![Run diKTat](https://github.com/orchestr7/ktoml/actions/workflows/diktat.yml/badge.svg?branch=main)

Fully Native and Multiplatform Kotlin serialization library for serialization/deserialization of [toml](https://toml.io/en/) format.
Uses native [kotlinx.serialization](https://github.com/Kotlin/kotlinx.serialization), provided by Kotlin. This library contains no Java code and no Java dependencies.
We believe that TOML is actually the most readable and user-friendly **configuration file** format.
So we decided to support this format for the `kotlinx` serialization library.

## Contribution
As this project [is needed](https://github.com/Kotlin/kotlinx.serialization/issues/1092) by the Kotlin community, we need your help.
We will be glad if you will test `ktoml` or contribute to this project.
In case you don't have much time for this - at least spend 5 seconds to give us a star to attract other contributors!

**Thanks!** :pray: :partying_face:

## Acknowledgement
Special thanks to those awesome developers who give us great suggestions, help us to maintain and improve this project:
@NightEule5, @bishiboosh, @Peanuuutz, @petertrr, @nulls, @Olivki, @edrd-f, @BOOMeranGG, @aSemy, @thomasgalvin

## Supported platforms
All the code is written in Kotlin **common** module. This means that it can be built for each and every Kotlin native platform.
However, to reduce the scope, ktoml now supports only the following platforms:
- jvm
- mingwx64
- linuxx64
- macosx64
- macosArm64 (M1)
- ios
- iosSimulatorArm64
- js (obviously only for ktoml-core). Note, that `js(LEGACY)` is [not supported](https://github.com/Kotlin/kotlinx.serialization/issues/1448)
- wasmJs (obviously only for ktoml-core)
- wasmWasi (obviously only for ktoml-core)

Other platforms could be added later on the demand (just create a corresponding issue) or easily built by users on their machines.

:globe_with_meridians: ktoml is built with Kotlin 2.4.21. JVM consumers are also tested with
Kotlin 2.3.0, including that compiler's serialization plugin. The build compiler's patch version
is not a consumer compiler requirement. See [compiler compatibility](BINARY_COMPATIBILITY.md#kotlin-compiler-compatibility).

## TOML support

The parser supports TOML 1.1, including multiline inline tables with trailing commas, `\xHH` and
`\e` string escapes, and times with omitted seconds. Use `TomlInputConfig.compliant()` for strict
TOML validation; the default configuration retains ktoml’s lenient extensions.

## Current limitations
:heavy_exclamation_mark: Please note, that TOML standard does not define Java-like types: `Char`, `Short`, etc. 
You can check types that are supported in TOML standard [here](https://toml.io/en/v1.1.0#string).
However, in Ktoml, our goal is to comprehensively support all primitive types offered by Kotlin.

**General** \
We are still developing and testing this library, so it has several limitations: \
:white_check_mark: deserialization \
:white_check_mark: serialization (with tree-related limitations)

**Parsing and decoding** \
:white_check_mark: Table sections (single and dotted) \
:white_check_mark: Key-value pairs (single and dotted) \
:white_check_mark: Long/Integer/Byte/Short types \
:white_check_mark: Unsigned integer types \
:white_check_mark: Double/Float types \
:white_check_mark: Basic Strings \
:white_check_mark: Literal Strings \
:white_check_mark: Char type \
:white_check_mark: Boolean type \
:white_check_mark: Simple Arrays \
:white_check_mark: Comments \
:white_check_mark: Inline Tables \
:white_check_mark: Offset Date-Time (to the stdlib `kotlin.time.Instant`, or `String` — no extra dependency) \
:white_check_mark: Local Date-Time (to `LocalDateTime` of [kotlinx-datetime](https://github.com/Kotlin/kotlinx-datetime), or `String`) \
:white_check_mark: Local Date (to `LocalDate` of [kotlinx-datetime](https://github.com/Kotlin/kotlinx-datetime), or `String`) \
:white_check_mark: Local Time (to `LocalTime` of [kotlinx-datetime](https://github.com/Kotlin/kotlinx-datetime), or `String`) \
:white_check_mark: Multiline Strings \
:white_check_mark: Arrays (including multiline and nested arrays) \
:white_check_mark: Maps (for anonymous key-value pairs) \
:white_check_mark: Nested Inline Tables \
:white_check_mark: Array of Tables \
:white_check_mark: Inline Array of Tables \
:white_check_mark: Arrays of Different Types (parsed fine — every element keeps its own type in the AST, e.g. `x = [1, "a", true]`; they just can't map onto a single `List<E>`, so read the parsed AST directly or supply a custom `KSerializer` — see [`MixedTypeArrayDecodeTest`](ktoml-core/src/commonTest/kotlin/com/akuleshov7/ktoml/decoders/MixedTypeArrayDecodeTest.kt))

See [API compatibility and migration](BINARY_COMPATIBILITY.md) before upgrading from 0.7.1,
especially when using the AST, custom emitters, or `kotlinx-datetime`.

## Dependency
ktoml is hosted on [Maven Central](https://central.sonatype.com/artifact/com.akuleshov7/ktoml-core)
under the `com.akuleshov7` group. Kotlin package imports remain `com.akuleshov7.ktoml.*`.
Add `ktoml-core` plus one optional I/O adapter when your application needs it:
<details>
<summary>Maven</summary>

```pom
<dependency>
  <groupId>com.akuleshov7</groupId>
  <artifactId>ktoml-core</artifactId>
  <version>&lt;version&gt;</version>
</dependency>
<dependency>
  <groupId>com.akuleshov7</groupId>
  <artifactId>ktoml-okio</artifactId>
  <version>&lt;version&gt;</version>
</dependency>
```

Use `ktoml-kotlinx-io` instead of `ktoml-okio` when your application uses kotlinx-io.
</details>

<details>
<summary>Gradle Groovy</summary>

```groovy
implementation 'com.akuleshov7:ktoml-core:<version>'
implementation 'com.akuleshov7:ktoml-okio:<version>' // optional
// implementation 'com.akuleshov7:ktoml-kotlinx-io:<version>' // optional alternative
```
</details>

<details>
<summary>Gradle Kotlin</summary>

```kotlin
implementation("com.akuleshov7:ktoml-core:<version>")
implementation("com.akuleshov7:ktoml-okio:<version>") // optional
// implementation("com.akuleshov7:ktoml-kotlinx-io:<version>") // optional alternative
```
</details>

`ktoml-core` has no Okio or kotlinx-io dependency. `ktoml-kotlinx-io` is experimental and currently uses
kotlinx-io 0.8.2. The old
`ktoml-source` and `ktoml-file` artifacts remain available as deprecated, Okio-backed compatibility APIs.

### Date-times and `kotlinx-datetime` (opt-in)

`ktoml-core` parses and validates all TOML date-times itself and does **not** depend on a date library.
Out of the box:

* **offset date-times** deserialize to the stdlib `kotlin.time.Instant`;
* **any** date-time (offset, local date-time, local date, local time) can be deserialized into a `String`.

To deserialize a **local** value into a `kotlinx.datetime` type (`LocalDate`, `LocalDateTime`,
`LocalTime`), depend on [kotlinx-datetime](https://github.com/Kotlin/kotlinx-datetime) directly (any
recent version) — ktoml bridges to its serializers automatically.

> **Migrating from earlier ktoml:** `ktoml-core` used to bring `kotlinx-datetime` in transitively;
> now you depend on it explicitly only if you need it. If you have a `LocalDate`/`LocalDateTime`/
> `LocalTime` field, your code will now fail to compile with `unresolved reference: LocalDate` until you
> add `kotlinx-datetime` to your own dependencies. Projects with no date-times (or only offset
> date-times / strings) need no changes and no longer ship `kotlinx-datetime`.

## How to use
For basic string encoding and decoding, use
[ktoml-core](https://central.sonatype.com/artifact/com.akuleshov7/ktoml-core). The optional adapters expose extensions
on the configured `Toml` instance and leave caller-provided sources and sinks open:

```kotlin
// com.akuleshov7:ktoml-okio
@file:OptIn(com.akuleshov7.ktoml.annotations.ExperimentalKtomlApi::class)

import com.akuleshov7.ktoml.okio.decodeFromBufferedSource
import com.akuleshov7.ktoml.okio.encodeToBufferedSink

val config = Toml.decodeFromBufferedSource<MyConfig>(bufferedSource)
Toml.encodeToBufferedSink(config, bufferedSink)
```

```kotlin
// com.akuleshov7:ktoml-kotlinx-io
@file:OptIn(com.akuleshov7.ktoml.annotations.ExperimentalKtomlApi::class)

import com.akuleshov7.ktoml.io.decodeFromSource
import com.akuleshov7.ktoml.io.encodeToSink

val config = Toml.decodeFromSource<MyConfig>(source)
Toml.encodeToSink(config, sink)
```

The adapters neither close nor flush handles. Open files through the `FileSystem` belonging to the I/O library your
application already uses, and manage those handles with `use`. `ktoml-file` remains an Okio-backed compatibility
convenience; it is not duplicated for kotlinx-io.

All byte-based readers, including the deprecated `ktoml-source` and `ktoml-file` APIs, decode input as strict UTF-8.
Malformed bytes are rejected with a `TomlDecodingException` that names the line, instead of being replaced with U+FFFD.

:heavy_exclamation_mark: don't forget to add the serialization plugin `kotlin("plugin.serialization")` to your project.
Otherwise, `@Serialization` annotation won't work properly.

**Deserialization:**
<details>
<summary>Straight-forward deserialization</summary>

```kotlin
// add extensions from 'kotlinx' lib to your project:
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.serializer
// add com.akuleshov7:ktoml-core to your project:
import com.akuleshov7.ktoml.deserialize

@Serializable
data class MyClass(/* your fields */)

// to deserialize toml input in a string format (separated by newlines '\n')
// no need to provide serializer() explicitly if you will use extension method from
// <kotlinx.serialization.decodeFromString>
val resultFromString = Toml.decodeFromString<MyClass>(/* string with a toml input */)
val resultFromList = Toml.decodeFromString<MyClass>(serializer(), /* sequence with lines of strings with a toml input */)
```
</details>

<details>
<summary>Partial deserialization</summary>

Partial Deserialization can be useful when you would like to deserialize only **one single** table and you do not want
to reproduce whole object structure in your code.

```kotlin
// If you need to deserialize only some part of the toml - provide the full name of the toml table. 
// The deserializer will work only with this table and it's children.
// For example if you have the following toml, but you want only to decode [c.d.e.f] table: 
// [a]
//   b = 1
// [c.d.e.f]
//   d = "5"

val result = Toml.partiallyDecodeFromString<MyClassOnlyForTable>(serializer(), /* string with a toml input */, "c.d.e.f")
val result = Toml.partiallyDecodeFromString<MyClassOnlyForTable>(serializer(), /* list with toml strings */, "c.d.e.f")
```
</details>

<details>
<summary>Decode an already-parsed document (experimental)</summary>

Parse once and decode selected tables with `TomlElement`:

```kotlin
@file:OptIn(com.akuleshov7.ktoml.annotations.ExperimentalKtomlApi::class)

import com.akuleshov7.ktoml.Toml
import com.akuleshov7.ktoml.decodeFromTomlElement
import kotlinx.serialization.Serializable

@Serializable
data class Server(val port: Int)

val document = Toml.parseToTomlElement("[server]\nport = 8080")
val server = Toml.decodeFromTomlElement<Server>(document.tables().getValue("server"))
```

See the [parsed-document guide](docs/parsed-elements.md) for traversal and lower-level AST examples.
</details>

<details>
<summary>Legacy Toml File deserialization</summary>

```kotlin
// deprecated compatibility API from com.akuleshov7:ktoml-file
import com.akuleshov7.ktoml.file.TomlFileReader

val resultFromString = TomlFileReader.decodeFromFile<MyClass>(serializer(), /* file path to toml file */)
val resultFromList = TomlFileReader.partiallyDecodeFromFile<MyClass>(serializer(),  /* file path to toml file */, /* table name */)
```

:heavy_exclamation_mark: `toml-file` is only one of the example for reading the data from source.
For your particular case you can implement your own source provider based on
[okio.Source](https://github.com/square/okio/blob/1d86391ca0ee8e5730fd0bbb6bee94c4a41ad945/okio/src/commonMain/kotlin/okio/Source.kt#L8).
For this purpose we have prepared `toml-source` module and implemented an 
[example](https://github.com/orchestr7/ktoml/blob/main/ktoml-source/src/jvmMain/kotlin/com/akuleshov7/ktoml/source/JvmStreams.kt)
with java streams for JVM target.

```kotlin
// deprecated compatibility API from com.akuleshov7:ktoml-source
import com.akuleshov7.ktoml.source.TomlSourceReader

val resultFromString = TomlSourceReader.decodeFromSource<MyClass>(serializer(), /* your source */)
val resultFromList = TomlSourceReader.partiallyDecodeFromSource<MyClass>(serializer(),  /* your source */, /* table name */)
```
</details>

<details>
<summary>Decoding a real-world config file (e.g. Gradle <code>libs.versions.toml</code>)</summary>

Any existing TOML config is just a TOML file, so ktoml can decode it straight into your own
`@Serializable` classes — no special support needed. A Gradle version catalog is a good example:
it uses maps of version / library / plugin declarations, `[bundles]`, inline `version = { ... }`
objects, and the dotted `version.ref` key.

```kotlin
@Serializable
data class GradleVersionCatalog(
    val versions: Map<String, VersionDeclaration> = emptyMap(),
    val libraries: Map<String, LibraryDeclaration> = emptyMap(),
    val bundles: Map<String, List<String>> = emptyMap(),
    val plugins: Map<String, PluginDeclaration> = emptyMap(),
)
// LibraryDeclaration has e.g. `module`, an inline `@SerialName("version")` object,
// and the dotted `@SerialName("version.ref")` key.

val catalog = Toml(inputConfig = TomlInputConfig(ignoreUnknownNames = true))
    .decodeFromString<GradleVersionCatalog>(/* contents of libs.versions.toml */)
```

See [`GradleVersionCatalogTest`](ktoml-core/src/commonTest/kotlin/com/akuleshov7/ktoml/decoders/structures/GradleVersionCatalogTest.kt)
for a complete, runnable example (including the `version.ref` and inline-table cases).
</details>

<details>
<summary>Decoding a real-world config file (e.g. Gradle <code>libs.versions.toml</code>)</summary>

Any existing TOML config is just a TOML file, so ktoml can decode it straight into your own
`@Serializable` classes — no special support needed. A Gradle version catalog is a good example:
it uses maps of version / library / plugin declarations, `[bundles]`, inline `version = { ... }`
objects, and the dotted `version.ref` key.

```kotlin
@Serializable
data class GradleVersionCatalog(
    val versions: Map<String, VersionDeclaration> = emptyMap(),
    val libraries: Map<String, LibraryDeclaration> = emptyMap(),
    val bundles: Map<String, List<String>> = emptyMap(),
    val plugins: Map<String, PluginDeclaration> = emptyMap(),
)
// LibraryDeclaration has e.g. `module`, an inline `@SerialName("version")` object,
// and the dotted `@SerialName("version.ref")` key.

val catalog = Toml(inputConfig = TomlInputConfig(ignoreUnknownNames = true))
    .decodeFromString<GradleVersionCatalog>(/* contents of libs.versions.toml */)
```

See [`GradleVersionCatalogTest`](ktoml-core/src/commonTest/kotlin/com/akuleshov7/ktoml/decoders/structures/GradleVersionCatalogTest.kt)
for a complete, runnable example (including the `version.ref` and inline-table cases).
</details>

**Serialization:**
<details>
<summary>Straight-forward serialization</summary>

```kotlin
// add extensions from 'kotlinx' lib to your project:
import kotlinx.serialization.encodeToString
// add com.akuleshov7:ktoml-core to your project:
import com.akuleshov7.ktoml.Toml

@Serializable
data class MyClass(/* your fields */)

val toml = Toml.encodeToString(MyClass(/* ... */))
```
</details>

<details>
<summary>Legacy Toml File serialization</summary>

```kotlin
// deprecated compatibility API from com.akuleshov7:ktoml-file
import com.akuleshov7.ktoml.file.TomlFileWriter

TomlFileWriter.encodeToFile(MyClass.serializer(), value, /* file path to toml file */)
```
</details>

**Parser to AST:**
<details>
<summary>Simple parser</summary>

```kotlin
import com.akuleshov7.ktoml.parsers.TomlParser
import com.akuleshov7.ktoml.TomlConfig
/* ========= */
var tomlAST = TomlParser(TomlInputConfig()).parseStringsToTomlTree(/* list with toml strings */)
tomlAST = TomlParser(TomlInputConfig()).parseString(/* the string that you want to parse */)
tomlAST.prettyPrint()
```
</details>

### Configuration
Ktoml parsing and deserialization was made configurable to fit all the requirements from users. We have created a
special configuration class that can be passed to the decoder method:

```kotlin
Toml(
    inputConfig = TomlInputConfig(
        // allow/prohibit unknown names during the deserialization, default false
        ignoreUnknownNames = false,
        // allow/prohibit empty values like "a = # comment", default true
        allowEmptyValues = true,
        // allow/prohibit null values like "a = null", default true
        allowNullValues = true,
        // allow/prohibit escaping of single quotes in literal strings, default true
        allowEscapedQuotesInLiteralStrings = true,
        // allow/prohibit processing of empty toml, if false - throws an InternalDecodingException exception, default is true
        allowEmptyToml = true,
        // allow/prohibit default values during the deserialization, default is false
        ignoreDefaultValues = false,
        // require nullable properties without a default value to be present in the input, default false
        // (a missing one is decoded as null, see "Null values" below)
        explicitNulls = false,
    ),
    outputConfig = TomlOutputConfig(
        // indentation symbols for serialization, default 4 spaces
        indentation = TomlIndentation.FOUR_SPACES,
        // omit null properties instead of writing "a = null", default true
        ignoreNullValues = true,
        // allow/prohibit writing the non-standard "null" literal (null array elements, null map values),
        // default true, false in TomlOutputConfig.compliant()
        allowNullValues = true,
    )
).decodeFromString<MyClass>(
    tomlString
)
```

#### Null values
TOML has no null value. By default, ktoml writes a null property by leaving it out (`ignoreNullValues = true`),
and reads a missing property as `null` when it is nullable and has no default value. So a class like
`data class A(val b: A?)` round-trips through `Toml.encodeToString` and `Toml.decodeFromString`, including in
compliant mode:

| Property                    | Key missing in the input                       | `a = null` in the input (lenient mode only) |
|-----------------------------|------------------------------------------------|---------------------------------------------|
| `val a: String?`            | `null`                                         | `null`                                      |
| `val a: String? = "x"`      | `"x"` (the default)                            | `null`                                      |
| `val a: String`             | error: missing required property               | error: null value for a non-null type       |
| `val a: String = "x"`       | `"x"` (the default)                            | error: null value for a non-null type       |

* Set `TomlInputConfig(explicitNulls = true)` to require every property without a default value, nullable or not.
  `ignoreDefaultValues = true` also requires every property.
* kotlinx.serialization does not tell formats about `@Required`: `@Required val a: String? = "x"` looks exactly like
  `val a: String?`, so a missing key is decoded as `null`, not as an error. Use `explicitNulls = true` if you rely
  on `@Required` for nullable properties.
* A null property with a **non-null default** does not survive a round trip: `A(a = null)` for
  `val a: String? = "x"` is written without `a` and read back as `"x"`. Prefer `= null` as the default of nullable
  properties. Outside compliant mode, `ignoreNullValues = false` writes `a = null` instead.
* A null array element or map value cannot be left out without changing the data. The default configuration writes
  `null`, which ktoml reads back (unless `allowNullValues = false` on input), but other TOML tools reject it.
  `TomlOutputConfig.compliant()` (or `allowNullValues = false`) fails with an encoding error instead of producing
  invalid TOML.

## How ktoml works: examples
:heavy_exclamation_mark: You can check how below examples work in [decoding ReadMeExampleTest](https://github.com/orchestr7/ktoml/blob/main/ktoml-core/src/commonTest/kotlin/com/akuleshov7/ktoml/decoders/ReadMeExampleTest.kt) and [encoding ReadMeExampleTest](https://github.com/orchestr7/ktoml/blob/main/ktoml-core/src/commonTest/kotlin/com/akuleshov7/ktoml/encoders/ReadMeExampleTest.kt).

<details>
<summary>Deserialization</summary>
The following example:

```toml
someBooleanProperty = true
# inline tables in gradle 'libs.versions.toml' notation
gradle-libs-like-property = { id = "org.jetbrains.kotlin.jvm", version.ref = "kotlin" }

[table1]
    # null is prohibited by the TOML spec, but allowed in ktoml for nullable types
    # so for 'property1' null value is ok. Use: property1 = null  
    property1 = 100
    property2 = 6

[myMap]
    a = "b"
    c = "d"

[table2]
    someNumber = 5
[table2."akuleshov7.com"]
    name = 'this is a "literal" string'
    # empty lists are also supported
    configurationList = ["a",  "b",  "c"]

    # such redeclaration of table2
    # is prohibited in toml specification;
    # but ktoml is allowing it in non-strict mode: 
    [table2]
        otherNumber = 5.56
        # use single quotes
        charFromString = 'a'
        charFromInteger = 123
```

can be deserialized to `MyClass`:
```kotlin
@Serializable
data class MyClass(
    val someBooleanProperty: Boolean,
    val table1: Table1,
    val table2: Table2,
    @SerialName("gradle-libs-like-property")
    val kotlinJvm: GradlePlugin,
    val myMap: Map<String, String>
)

@Serializable
data class Table1(
    // nullable property, from toml input you can pass "null"/"nil"/"empty" value (no quotes needed) to this field
    val property1: Long?,
    // please note, that according to the specification of toml integer values should be represented with Long,
    // but we allow to use Int/Short/etc. Just be careful with overflow
    val property2: Byte,
    // no need to pass this value in the input as it has the default value and so it is NOT REQUIRED
    val property3: Short = 5
)

@Serializable
data class Table2(
    val someNumber: Long,
    @SerialName("akuleshov7.com")
    val inlineTable: NestedTable,
    val otherNumber: Double,
    // Char in a manner of Java/Kotlin is not supported in TOML, because single quotes are used for literal strings.
    // However, ktoml supports reading Char from both single-char string and from it's integer code
    val charFromString: Char,
    val charFromInteger: Char
)

@Serializable
data class NestedTable(
    val name: String,
    @SerialName("configurationList")
    val overriddenName: List<String?>
)

@Serializable
data class GradlePlugin(val id: String, val version: Version)

@Serializable
data class Version(val ref: String)
```

with the following code:
```kotlin
Toml.decodeFromString<MyClass>(/* your toml string */)
```

Translation of the example above to json-terminology:

```json
{
  "someBooleanProperty": true,
  
  "gradle-libs-like-property": {
    "id": "org.jetbrains.kotlin.jvm",
    "version": {
      "ref": "kotlin"
    }
  },
  
  "table1": {
    "property1": 100,
    "property2": 5
  },
  "table2": {
    "someNumber": 5,
    
    "otherNumber": 5.56,
    "akuleshov7.com": {
      "name": "my name",
      "configurationList": [
        "a",
        "b",
        "c"
      ]
    }
  }
}
``` 
</details>

<details>
<summary>Serialization</summary>
The following example from above:

```toml
someBooleanProperty = true
# inline tables in gradle 'libs.versions.toml' notation
gradle-libs-like-property = { id = "org.jetbrains.kotlin.jvm", version.ref = "kotlin" }

[table1]
# null is prohibited by the TOML spec, but allowed in ktoml for nullable types
# so for 'property1' null value is ok. Use: property1 = null. 
# Null can also be prohibited with 'allowNullValues = false'
property1 = 100
property2 = 6

[table2]
    someNumber = 5
    [table2."akuleshov7.com"]
        name = 'this is a "literal" string'
        # empty lists are also supported
        configurationList = ["a",  "b",  "c"]

# such redeclaration of table2
# is prohibited in toml specification;
# but ktoml is allowing it in non-strict mode: 
[table2]
    otherNumber = 5.56
    # use single quotes
    charFromString = 'a'
    charFromInteger = 123
```

can be serialized from `MyClass`:

```kotlin
@Serializable
data class MyClass(
    val someBooleanProperty: Boolean,
    @TomlComments(
        "Comments can be added",
        "More comments can also be added"
    )
    val table1: Table1,
    val table2: Table2,
   @SerialName("gradle-libs-like-property")
   val kotlinJvm: GradlePlugin
)

@Serializable
data class Table1(
    @TomlComments(inline = "At the end of lines too")
    // null properties are left out by default (ignoreNullValues = true), and a missing
    // nullable property is decoded as null. Set ignoreNullValues = false to write "null".
    val property1: Long?,
    // please note, that according to the specification of toml integer values should be represented with Long
    val property2: Long,
    // Default values can be ignored with the ignoreDefaultValues config property.
    val property3: Long = 5
)

@Serializable
data class Table2(
    // Integers can be formatted in hex, binary, etc. Currently only decimal is
    // supported.
    @TomlInteger(IntegerRepresentation.DECIMAL)
    val someNumber: Long,
    @SerialName("akuleshov7.com")
    @TomlInlineTable // Can be on the property
    val inlineTable: InlineTable,
    @TomlComments(
        "Properties always appear before sub-tables, tables aren't redeclared"
    )
    val otherNumber: Double
)

@Serializable
data class InlineTable(
    @TomlLiteral
    val name: String,
    @SerialName("configurationList")
    val overriddenName: List<String?>
)

@Serializable
@TomlInlineTable // ...or the class
data class GradlePlugin(
    val id: String,
    // version is "collapsed": single member inline tables become dotted pairs.
    val version: Version
)

@Serializable
@TomlInlineTable
data class Version(val ref: String)
```

with the following code:

```kotlin
Toml.encodeToString<MyClass>(/* your encoded object */)
```
</details>

## Q&A

<details>
<summary>How can I read a single value without a data class?</summary>

`partiallyDecodeFromString` takes a table name. In this example, `content` is a table and
`version` is a key, so passing `"content.version"` would look for a missing table.

If the document contains only top-level tables with string values, decode it as nested maps.

```kotlin
import com.akuleshov7.ktoml.Toml
import kotlinx.serialization.decodeFromString

val input = "[content]\nversion = \"1.2.3\""
val tables = Toml.decodeFromString<Map<String, Map<String, String>>>(input)
val version = tables.getValue("content").getValue("version") // "1.2.3"
```

If other tables have different types, use the [parsed-document API](docs/parsed-elements.md)
to decode only the table you need. This experimental example requires string values only in `content`.

```kotlin
@file:OptIn(com.akuleshov7.ktoml.annotations.ExperimentalKtomlApi::class)

import com.akuleshov7.ktoml.Toml
import com.akuleshov7.ktoml.decodeFromTomlElement

val input = "[content]\nversion = \"1.2.3\"\n[other]\ncount = 2"
val table = Toml.parseToTomlElement(input).tables().getValue("content")
val content = Toml.decodeFromTomlElement<Map<String, String>>(table)
val version = content.getValue("version") // "1.2.3"
```
</details>

<details>
<summary>I want to catch ktoml-specific exceptions in my code, how can I do it?</summary>

Ktoml may generate various exceptions when encountering invalid input. It's important to note that certain strict checks
can be enabled or disabled (refer to the `Configuration` section in this readme). We have intentionally exposed only
two top-level exceptions, namely `TomlDecodingException` and `TomlEncodingException`, for public use. You can catch 
these exceptions in your code, as all other exceptions inherit from one of these two and will not be publicly accessible.
</details>

<details>
<summary>What if I do not know the names for keys and tables in my TOML, and therefore cannot specify a strict schema 
for decoding? Can I still decode it somehow?</summary>

Certainly. In such cases, you can decode all your key-values into a `Map`. Even though your schema isn't strictly 
defined, you need to provide type-safe structure, for example:

```toml
[a]
    b = 42
    c = "String"
    [a.innerTable]
        d = 5
    [a.otherInnerTable]
        d = "String"
```

If you try to decode it using `Toml.decodeFromString<MyClass>(data)`:

```kotlin
@Serializable
data class MyClass(
    val a: Map<String, Map<String, String>>
)
```
This will result in a `TomlDecodingException` because types of `b` and `innerTable.d` are not a `String`.

Also, it's possible to have a map of objects:
```toml
[coins.bitcoin]
    scale = 8
    default_volume = 0.1
    skip_in_orderbook = 0.00001

[coins.ethereum]
    scale = 8
    default_volume = 0.2
    skip_in_orderbook = 0.00001

[coins.tether]
    scale = 2
    default_volume = 100.0
    skip_in_orderbook = 0.0001
```
You can decode this structure using `Toml.decodeFromString<CoinsConfiguration>(data)` where:

```kotlin
@Serializable
data class Coin(
    val scale: Long,
    @SerialName("default_volume")
    val defaultVolume: Double,
    @SerialName("skip_in_orderbook")
    val skipInOrderbook: Double,
)
@Serializable
data class CoinsConfiguration(
    val coins: Map<String, Coin>
)
```


</details>

## Compliance Testing

ktoml is tested against the pinned [toml-lang/toml-test](https://github.com/toml-lang/toml-test)
TOML 1.1 suite. All cases in that suite pass with strict parsing enabled.

See [`TomlTestSuite.kt`](ktoml-core/src/jvmTest/kotlin/com/akuleshov7/ktoml/compliance/TomlTestSuite.kt)
for the suite runner and [`TomlTestBaseline.kt`](ktoml-core/src/jvmTest/kotlin/com/akuleshov7/ktoml/compliance/TomlTestBaseline.kt)
for the guard that keeps the known-failure baseline empty.
