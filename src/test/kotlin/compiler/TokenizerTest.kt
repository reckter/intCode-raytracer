package me.reckter.aoc.compiler

import org.junit.jupiter.api.Test
import kotlin.test.assertTrue

class TokenizerTest {

    @Test
    fun `should tokenize expression correctly`() {
        val input = "i = 1 + -2"

        val tokens = Tokenizer.tokenize(input)

        assertTrue("Should have correctly tokenized, got $tokens") {
            tokens.map { it::class } == listOf(
                Tokenizer.Token.Identifier::class,
                Tokenizer.Token.ArithmeticAssignmentOperator.EqualAssignment::class,
                Tokenizer.Token.Number::class,
                Tokenizer.Token.ArithmeticOperator.Plus::class,
                Tokenizer.Token.Number::class,
                Tokenizer.Token.LineBreak::class
            )
        }
    }

    @Test
    fun `should tokenize functions definition correctly`() {
        val input = """
            fun test(a, b) {
                return a + b
            }
        """.trimIndent()

        val tokens = Tokenizer.tokenize(input)

        assertTrue("Should have correctly tokenized, got $tokens") {
            tokens.map { it::class } == listOf(
                Tokenizer.Token.FunKeyword::class,
                Tokenizer.Token.Identifier::class,
                Tokenizer.Token.ParenthesisBegin::class,
                Tokenizer.Token.Identifier::class,
                Tokenizer.Token.Comma::class,
                Tokenizer.Token.Identifier::class,
                Tokenizer.Token.ParenthesiseEnd::class,
                Tokenizer.Token.BlockBegin::class,
                Tokenizer.Token.LineBreak::class,

                Tokenizer.Token.Return::class,
                Tokenizer.Token.Identifier::class,
                Tokenizer.Token.ArithmeticOperator.Plus::class,
                Tokenizer.Token.Identifier::class,
                Tokenizer.Token.LineBreak::class,

                Tokenizer.Token.BlockEnd::class,
                Tokenizer.Token.LineBreak::class
            )
        }
    }

    @Test
    fun `should tokenize functions calls correctly`() {
        val input = """
            s = test(a, 3)
        """.trimIndent()

        val tokens = Tokenizer.tokenize(input)

        assertTrue("Should have correctly tokenized, got $tokens") {
            tokens.map { it::class } == listOf(
                Tokenizer.Token.Identifier::class,
                Tokenizer.Token.ArithmeticAssignmentOperator.EqualAssignment::class,
                Tokenizer.Token.Identifier::class,
                Tokenizer.Token.ParenthesisBegin::class,
                Tokenizer.Token.Identifier::class,
                Tokenizer.Token.Comma::class,
                Tokenizer.Token.Number::class,
                Tokenizer.Token.ParenthesiseEnd::class,
                Tokenizer.Token.LineBreak::class
            )
        }
    }

    @Test
    fun `should tokenize while loops correctly`() {
        val input = """
            while(a < 3) {
                a /= a * 1
            }
        """.trimIndent()

        val tokens = Tokenizer.tokenize(input)

        assertTrue("Should have correctly tokenized, got $tokens") {
            tokens.map { it::class } == listOf(
                Tokenizer.Token.While::class,
                Tokenizer.Token.ParenthesisBegin::class,
                Tokenizer.Token.Identifier::class,
                Tokenizer.Token.ArithmeticOperator.Comparisons.SmallerThen::class,
                Tokenizer.Token.Number::class,
                Tokenizer.Token.ParenthesiseEnd::class,
                Tokenizer.Token.BlockBegin::class,
                Tokenizer.Token.LineBreak::class,

                Tokenizer.Token.Identifier::class,
                Tokenizer.Token.ArithmeticAssignmentOperator.DividingAssignment::class,
                Tokenizer.Token.Identifier::class,
                Tokenizer.Token.ArithmeticOperator.Times::class,
                Tokenizer.Token.Number::class,
                Tokenizer.Token.LineBreak::class,

                Tokenizer.Token.BlockEnd::class,
                Tokenizer.Token.LineBreak::class
            )
        }
    }

    @Test
    fun `should tokenize if statements correctly`() {
        val input = """
            if (a == 3) {
                print(1)
            } else {
                a = 3
            }
        """.trimIndent()

        val tokens = Tokenizer.tokenize(input)

        assertTrue("Should have correctly tokenized, got $tokens") {
            tokens.map { it::class } == listOf(
                Tokenizer.Token.If::class,
                Tokenizer.Token.ParenthesisBegin::class,
                Tokenizer.Token.Identifier::class,
                Tokenizer.Token.ArithmeticOperator.Comparisons.EqualComparison::class,
                Tokenizer.Token.Number::class,
                Tokenizer.Token.ParenthesiseEnd::class,
                Tokenizer.Token.BlockBegin::class,
                Tokenizer.Token.LineBreak::class,

                Tokenizer.Token.Identifier::class,
                Tokenizer.Token.ParenthesisBegin::class,
                Tokenizer.Token.Number::class,
                Tokenizer.Token.ParenthesiseEnd::class,
                Tokenizer.Token.LineBreak::class,

                Tokenizer.Token.BlockEnd::class,
                Tokenizer.Token.Else::class,
                Tokenizer.Token.BlockBegin::class,
                Tokenizer.Token.LineBreak::class,

                Tokenizer.Token.Identifier::class,
                Tokenizer.Token.ArithmeticAssignmentOperator.EqualAssignment::class,
                Tokenizer.Token.Number::class,
                Tokenizer.Token.LineBreak::class,

                Tokenizer.Token.BlockEnd::class,
                Tokenizer.Token.LineBreak::class
            )
        }
    }
}
