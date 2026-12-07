# API and binary compatibility

## Kotlin 2.5 migration

Kotlin 2.5 rejects the deprecated `macosX64` target. All published ktoml modules therefore stop
producing Native artifacts for Intel Macs. Native macOS builds use `macosArm64` for Apple Silicon.
Use the JVM artifacts on Intel Macs, or a previous release that still publishes the `macosX64`
Native variant. The `iosX64` simulator target remains available.

The `ktoml-core` WASI target now uses Wasmtime instead of the deprecated Node.js environment.

## Integration and migration

This TOML 1.1 integration retains the `com.akuleshov7` Maven group and Kotlin packages. It includes
API and dependency changes; it is not a drop-in binary replacement for published upstream 0.7.1.
Recompile consumers, including libraries that expose or use ktoml types, and review these changes:

* `ktoml-core` no longer brings in `kotlinx-datetime`. Add it explicitly when using
  `kotlinx.datetime.LocalDate`, `LocalDateTime` or `LocalTime`. Offset date-times use
  `kotlin.time.Instant`; strings can represent all four TOML date-time kinds.
* The AST preserves date-time text in `TomlOffsetDateTime`, `TomlLocalDateTime`, `TomlLocalDate`
  and `TomlLocalTime`. `TomlDateTime.content` and `TomlEmitter.emitValue` use these representations.
  Emitter overloads accepting concrete date/time types are replaced by these wrappers, including
  the `kotlin.time.Instant` overload present on current upstream main.
* AST/parser/encoder utilities marked `@InternalKtomlApi` now require explicit opt-in. These
  signatures are not stable contracts. Subclassing `Toml`, `TomlEmitter` or `TomlWriter` also
  requires internal opt-in. `TomlElement`, node/element decoding and the new I/O
  adapters are experimental and require `@OptIn(ExperimentalKtomlApi::class)`.
* AST insertion and inline-table helpers changed signatures. Recompile custom AST consumers
  and adapt calls to the current declarations. Prefer `Toml.parseToTomlElement` and
  `decodeFromTomlElement` for new tree consumers.
* `ktoml-file` and `ktoml-source` remain available as deprecated compatibility adapters. New
  applications can use `ktoml-okio` or `ktoml-kotlinx-io`. Caller-owned streams remain open;
  adapters do not flush them.

The six-Boolean `TomlInputConfig` constructor, `copy` and their default-argument JVM entry points
are retained with hidden bridges. Five tests execute Java/Kotlin bytecode compiled against the
published 0.7.1 jar, without recompiling it against this source. They cover those configuration
entry points only. Hidden/synthetic methods can be absent from API dumps, so the consumer tests
complement the checks below.

