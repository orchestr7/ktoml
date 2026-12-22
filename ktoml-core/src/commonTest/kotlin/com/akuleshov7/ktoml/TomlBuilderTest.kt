package com.akuleshov7.ktoml

import com.akuleshov7.ktoml.exceptions.TomlDecodingException
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.modules.SerializersModule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotSame
import kotlin.test.assertSame

class TomlBuilderTest {
    @Serializable
    data class Owner(val name: String)

    @Serializable
    data class Config(val title: String, val owner: Owner)

    @Test
    fun emptyBuilderCopiesDefaults() {
        val toml = Toml {}

        assertNotSame(Toml.Default, toml)
        assertEquals(TomlInputConfig(), toml.currentInputConfig)
        assertEquals(TomlOutputConfig(), toml.currentOutputConfig)
        assertSame(Toml.Default.serializersModule, toml.serializersModule)
    }

    @Test
    fun builderSetsEveryInputOption() {
        val toml = Toml {
            input {
                ignoreUnknownNames = true
                allowEmptyValues = false
                allowNullValues = false
                allowEmptyToml = false
                allowEscapedQuotesInLiteralStrings = false
                ignoreDefaultValues = true
                allowTableRedefinition = false
                explicitNulls = true
            }
        }

        assertEquals(
            TomlInputConfig(
                ignoreUnknownNames = true,
                allowEmptyValues = false,
                allowNullValues = false,
                allowEmptyToml = false,
                allowEscapedQuotesInLiteralStrings = false,
                ignoreDefaultValues = true,
                allowTableRedefinition = false,
                explicitNulls = true,
            ),
            toml.currentInputConfig,
        )
        assertEquals(TomlOutputConfig(), toml.currentOutputConfig)
    }

    @Test
    fun builderSetsEveryOutputOption() {
        val toml = Toml {
            output {
                indentation = TomlIndentation.TWO_SPACES
                allowEscapedQuotesInLiteralStrings = false
                ignoreNullValues = false
                ignoreDefaultValues = true
                explicitTables = true
                allowNullValues = false
            }
        }

        assertEquals(
            TomlOutputConfig(
                indentation = TomlIndentation.TWO_SPACES,
                allowEscapedQuotesInLiteralStrings = false,
                ignoreNullValues = false,
                ignoreDefaultValues = true,
                explicitTables = true,
                allowNullValues = false,
            ),
            toml.currentOutputConfig,
        )
        assertEquals(TomlInputConfig(), toml.currentInputConfig)
    }

    @Test
    fun builderStartsFromAnotherInstance() {
        val module = SerializersModule {}
        val base = Toml(
            inputConfig = TomlInputConfig.compliant(ignoreUnknownNames = true),
            outputConfig = TomlOutputConfig.compliant(explicitTables = true),
            serializersModule = module,
        )

        val derived = Toml(from = base) {
            input { allowEmptyToml = false }
            output { indentation = TomlIndentation.NONE }
        }

        assertEquals(
            TomlInputConfig.compliant(ignoreUnknownNames = true, allowEmptyToml = false),
            derived.currentInputConfig,
        )
        assertEquals(
            TomlOutputConfig.compliant(indentation = TomlIndentation.NONE, explicitTables = true),
            derived.currentOutputConfig,
        )
        assertSame(module, derived.serializersModule)

        // the source instance is not modified
        assertEquals(TomlInputConfig.compliant(ignoreUnknownNames = true), base.currentInputConfig)
        assertEquals(TomlOutputConfig.compliant(explicitTables = true), base.currentOutputConfig)
    }

    @Test
    fun builderReplacesSerializersModule() {
        val module = SerializersModule {}
        val toml = Toml { serializersModule = module }

        assertSame(module, toml.serializersModule)
    }

    @Test
    fun repeatedBlocksAccumulate() {
        val toml = Toml {
            input { ignoreUnknownNames = true }
            input { allowEmptyToml = false }
        }

        assertEquals(TomlInputConfig(ignoreUnknownNames = true, allowEmptyToml = false), toml.currentInputConfig)
    }

    @Test
    fun builtInstanceUsesInputConfigWhenDecoding() {
        val input = """
            title = "TOML"
            unknown = 1

            [owner]
            name = "Tom"
        """.trimIndent()

        assertFailsWith<TomlDecodingException> { Toml.decodeFromString<Config>(input) }
        assertEquals(
            Config("TOML", Owner("Tom")),
            Toml { input { ignoreUnknownNames = true } }.decodeFromString<Config>(input),
        )
    }

    @Test
    fun builtInstanceUsesOutputConfigWhenEncoding() {
        val toml = Toml {
            output {
                indentation = TomlIndentation.TWO_SPACES
                explicitTables = true
            }
        }

        assertEquals(
            Toml(outputConfig = TomlOutputConfig(indentation = TomlIndentation.TWO_SPACES, explicitTables = true))
                .encodeToString(Config("TOML", Owner("Tom"))),
            toml.encodeToString(Config("TOML", Owner("Tom"))),
        )
    }
}
