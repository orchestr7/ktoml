package com.akuleshov7.ktoml.decoders.multiline

import com.akuleshov7.ktoml.Toml
import com.akuleshov7.ktoml.TomlInputConfig
import com.akuleshov7.ktoml.decoders.structures.NestedArray
import com.akuleshov7.ktoml.exceptions.ParseException
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class MultilineArrayTest {
    private val format = Toml(TomlInputConfig.compliant())

    @Serializable
    data class SimpleStringArray(val a: List<String>)

    @Serializable
    data class SimpleArrayWithNullableValues(val a: List<Long?>)

    @Serializable
    data class ClassWithImmutableList(val field: List<Long?>? = null)

    @Test
    fun testMultilineStringArrays() {
        val expectedResult = SimpleStringArray(listOf("hey", "hi"))
        var test =
            """
                a = [
                    "hey",
                    "hi"
                ]
            """
        assertEquals(expectedResult, Toml.decodeFromString(test))

        test =
            """
                a = ["hey",
                    "hi"]
            """
        assertEquals(expectedResult, Toml.decodeFromString(test))

        test =
            """
                a = [
                            "hey",
                    "hi"            ]
            """
        assertEquals(expectedResult, Toml.decodeFromString(test))

        test =
            """
                a = ["hey",
                    "hi"]
            """
        assertEquals(expectedResult, Toml.decodeFromString(test))

        test =
            """
                a = ["hey", "hi"
                ]
            """
        assertEquals(expectedResult, Toml.decodeFromString(test))

        test =
            """
                a = ["hey", "hi", "hello"
                ]
            """
        assertEquals(SimpleStringArray(listOf("hey", "hi", "hello")), Toml.decodeFromString(test))

        test =
            """
                a = ["hey", "hi"
                ,"hello"
                ]
            """
        assertEquals(SimpleStringArray(listOf("hey", "hi", "hello")), Toml.decodeFromString(test))

        test =
            """
                a = [
                ]
            """
        assertEquals(SimpleStringArray(listOf()), Toml.decodeFromString(test))

        test =
            """
                a = [
                    "hey=hey",
                    "hi=]"
                ]
            """
        assertEquals(SimpleStringArray(listOf("hey=hey", "hi=]")), Toml.decodeFromString(test))

        test =
            """
                a = [
                    "hey=hey",
                    "hi=]"
                ]
            """
        assertEquals(SimpleStringArray(listOf("hey=hey", "hi=]")), Toml.decodeFromString(test))
    }

    @Test
    fun testMultilineLongArrays() {
        var testWithMultilineArray: ClassWithImmutableList = Toml.decodeFromString(
            """
                field = [
                    1,
                    2,
                    3
                ]
                """
        )
        assertEquals(listOf<Long?>(1, 2, 3), testWithMultilineArray.field)

        testWithMultilineArray = Toml.decodeFromString(
            """
                field = [
                    1,
                    null,
                    3
                ]
                """
        )
        assertEquals(listOf<Long?>(1, null, 3), testWithMultilineArray.field)
    }

    @Test
    fun testMultilineArraysWithComments() {
        val expectedResult = SimpleStringArray(listOf("hey", "hi"))
        var test =
            """
                a = [
                    "hey",
                    "hi" #123
                ]
            """
        assertEquals(expectedResult, Toml.decodeFromString(test))

        test =
            """
                #123
                #123
                a = [#123
                    "hey",#123
                    "hi" # 123
                ]#123
                #123
            """
        assertEquals(expectedResult, Toml.decodeFromString(test))

        test =
            """
                a = [#123
                    "hey#abc",
                    "hi#def" # 123
                ]#123
                #123
            """
        assertEquals(SimpleStringArray(listOf("hey#abc", "hi#def")), Toml.decodeFromString(test))
    }

    @Test
    fun testIncorrectMultilineArray() {
        var exception = assertFailsWith<ParseException> { Toml.decodeFromString<ClassWithImmutableList>(
            """
                field = [
                    1,
                    2,
                    3
                """
        ) }
        assertTrue(exception.message!!.contains("Line 2"))

        exception = assertFailsWith<ParseException> { Toml.decodeFromString<ClassWithImmutableList>(
            """
                field = [
                    1,
                    2,
                    3

                """
        ) }
        assertTrue(exception.message!!.contains("Line 2"))

        exception = assertFailsWith<ParseException> { Toml.decodeFromString<ClassWithImmutableList>(
            """
                field = [
                    1,
                    2,
                    3

                a = 123
                b = "abc"
                """
        ) }
        assertTrue(exception.message!!.contains("Line 2"))

        assertFailsWith<ParseException> { Toml.decodeFromString<ClassWithImmutableList>(
            """
                field = [
                    1,
                    2,
                    3

                a = 123
                ]
                """
        ) }
        assertTrue(exception.message!!.contains("Line 2"))

        assertFailsWith<ParseException> { Toml.decodeFromString<ClassWithImmutableList>(
            """
                field = [
                    1,
                    2,
                    3

                [
                a = 123
                """
        ) }
        assertTrue(exception.message!!.contains("Line 2"))

        assertFailsWith<ParseException> { Toml.decodeFromString<ClassWithImmutableList>(
            """
                field = [
                    1,
                    2,
                    3

                a = [
                    1, 2
                ]
                """
        ) }
        assertTrue(exception.message!!.contains("Line 2"))

        assertFailsWith<ParseException> { Toml.decodeFromString<ClassWithImmutableList>(
            """
                field = [
                    1,
                    2,
                    3

                [foo]
                a = 123
                """
        ) }
        assertTrue(exception.message!!.contains("Line 2"))

        assertFailsWith<ParseException> { Toml.decodeFromString<ClassWithImmutableList>(
            """
                field = [
                    1,
                    2,
                    3

                a = ']'
                """
        ) }
        assertTrue(exception.message!!.contains("Line 2"))
    }

    @Test
    fun testArrayWithTrailingComma() {
        val test = """
            a = [
                1,
                2,
                3,
            ]
            """.trimIndent()
        assertEquals(SimpleArrayWithNullableValues(listOf(1, 2, 3)), Toml.decodeFromString(test))
    }

    @Test
    fun testMultilineNestedArray() {
        var test = """
            a = [[
                1,
                2,
            ], [
                3,
                4,
            ]]
        """.trimIndent()

        assertEquals(
            NestedArray(
                listOf(
                    listOf(1, 2),
                    listOf(3, 4)
                )
            ),
            Toml.decodeFromString(test)
        )

        val expected = NestedArray(
            listOf(
                listOf(1, 2),
                listOf(3, 4)
            )
        )
        test = """
            a = [
                [1, 2],
                [3, 4]
            ]
        """.trimIndent()
        assertEquals(expected, Toml.decodeFromString(test))

        test = """
            a = [
                # comment
                [1, 2],
                # comment
                [3, 4 # comment
                ]

            ]
        """.trimIndent()

        assertEquals(expected, Toml.decodeFromString(test))
    }

    @Test
    fun trailingCommaInMultilineNestedArray() {
        var toml = """
            a = [
                [1, 2],
                [3, 4],
            ]
        """.trimIndent()
        val expected = NestedArray(
                listOf(
                    listOf(1, 2),
                    listOf(3, 4)
                )
            )

        assertEquals(expected, Toml.decodeFromString(toml))

        toml = """
            a = [
                [1, 2],
                [3, 4] ,
            ]
        """.trimIndent()
        assertEquals(expected, Toml.decodeFromString(toml))
    }

    @Test
    fun rejectsUnicodeWhitespaceBeforeArrayElementRegression() {
        assertFailsWith<ParseException> {
            format.tomlParser.parseString("a = [\n\u30001\n]")
        }
    }

    @Test
    fun preservesUnicodeWhitespaceInsideMultilineStringRegression() {
        val input = "a = [\"\"\"first\n\u3000second\"\"\"]"
        val expected = mapOf("a" to listOf("first\n\u3000second"))
        assertEquals(expected, format.decodeFromString<Map<String, List<String>>>(input))
    }

    @Test
    fun rejectsUnicodeWhitespaceAfterMultilineStringRegression() {
        for (delimiter in listOf("\"\"\"", "'".repeat(3))) {
            assertFailsWith<ParseException> {
                format.tomlParser.parseString("a = [" + delimiter + "first\n\u3000second" + delimiter + ",\n\u30001\n]")
            }
        }
    }

    @Test
    fun allowsUnicodeWhitespaceInLiteralStringsAndCommentsRegression() {
        val input = "a = ['''first\n\u3000second''', # \u3000 comment\n'''third\n# \u3000fourth''']"
        val expected = mapOf("a" to listOf("first\n\u3000second", "third\n# \u3000fourth"))
        assertEquals(expected, format.decodeFromString<Map<String, List<String>>>(input))
    }
}
