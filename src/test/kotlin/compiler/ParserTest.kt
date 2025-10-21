package me.reckter.aoc.compiler

import me.reckter.aoc.compiler.Parser.AST.Body
import me.reckter.aoc.compiler.Parser.AST.FunctionDefinition
import me.reckter.aoc.compiler.Parser.AST.Statement.FunctionDefinitionStatement
import me.reckter.aoc.compiler.Parser.AST.Type.Primitives.NullType
import me.reckter.aoc.compiler.Tokenizer.Token.Identifier
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.util.ArrayDeque
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ParserTest {
    @Test
    fun `should build AST for variable correctly`() {
        val input = "test"

        val tokens = ArrayDeque(Tokenizer.tokenize(input))

        val ast = Parser.parseExpression(tokens)

        assertTrue("should correctly assemble ast, got $ast") {
            ast == Parser.AST.Expression.Access.Variable(
                Tokenizer.Token.Identifier("test", Tokenizer.Context(0, "test"))
            )
        }
    }

    @Test
    fun `should build AST for plus Statment correctly`() {
        val input = "test + -2"

        val tokens = ArrayDeque(Tokenizer.tokenize(input))

        val ast = Parser.parseExpression(tokens)

        assertTrue("should correctly assemble ast, got $ast") {
            ast == Parser.AST.Expression.OperationExpression(
                operation = Tokenizer.Token.ArithmeticOperator.Plus(
                    Tokenizer.Context(
                        0,
                        "test + -2"
                    )
                ),
                firstParam = Parser.AST.Expression.Access.Variable(
                    Tokenizer.Token.Identifier(
                        "test",
                        Tokenizer.Context(0, "test + -2")
                    )
                ),
                secondParam = Parser.AST.Expression.Number(
                    Tokenizer.Token.Number(
                        "-2",
                        Tokenizer.Context(0, "test + -2")
                    )
                )
            )
        }
    }

    @Test
    fun `should build AST for variable assignment correctly`() {
        val input = "foo = test + -2"

        val tokens = ArrayDeque(Tokenizer.tokenize(input))

        val ast = Parser.parseStatement(tokens)

        val context = Tokenizer.Context(0, input)
        assertTrue("should correctly assemble ast, got $ast") {
            ast == Parser.AST.Statement.Assignment.VariableAssignment(
                definesVariable = false,
                variable = Tokenizer.Token.Identifier(
                    "foo",
                    context
                ),
                expression = Parser.AST.Expression.OperationExpression(
                    operation = Tokenizer.Token.ArithmeticOperator.Plus(context),
                    firstParam = Parser.AST.Expression.Access.Variable(
                        Tokenizer.Token.Identifier(
                            "test",
                            context
                        )
                    ),
                    secondParam = Parser.AST.Expression.Number(
                        Tokenizer.Token.Number(
                            "-2",
                            context
                        )
                    )
                ),
                type = null,
                assignmentOperator = Tokenizer.Token.ArithmeticAssignmentOperator.EqualAssignment(context)
            )
        }
    }

    @Test
    fun `should build AST for assignment with function call correctly`() {
        val input = "val foo = test + bar(2, test)"

        val tokens = ArrayDeque(Tokenizer.tokenize(input))

        val ast = Parser.parseStatement(tokens)

        val context = Tokenizer.Context(0, input)
        assertTrue("should correctly assemble ast, got $ast") {
            ast == Parser.AST.Statement.Assignment.VariableAssignment(
                definesVariable = true,
                variable = Tokenizer.Token.Identifier(
                    "foo",
                    context
                ),
                expression = Parser.AST.Expression.OperationExpression(
                    operation = Tokenizer.Token.ArithmeticOperator.Plus(context),
                    firstParam = Parser.AST.Expression.Access.Variable(
                        Tokenizer.Token.Identifier(
                            "test",
                            context
                        )
                    ),
                    secondParam = Parser.AST.Expression.FunctionCallExpression(
                        function = Parser.AST.Expression.Access.Variable(Tokenizer.Token.Identifier("bar", context)),
                        arguments = listOf(
                            Parser.AST.Expression.Number(
                                Tokenizer.Token.Number(
                                    "2",
                                    context
                                )
                            ),
                            Parser.AST.Expression.Access.Variable(
                                Tokenizer.Token.Identifier(
                                    "test",
                                    context
                                )
                            )
                        )
                    )
                ),
                type = null,
                assignmentOperator = Tokenizer.Token.ArithmeticAssignmentOperator.EqualAssignment(context)
            )
        }
    }

    @Test
    fun `should build AST for multiple function calls`() {
        val input = "foo(bar(2, test), -2)"

        val tokens = ArrayDeque(Tokenizer.tokenize(input))

        val ast = Parser.parseExpression(tokens)

        val context = Tokenizer.Context(0, input)
        assertTrue("should correctly assemble ast, got $ast") {
            ast == Parser.AST.Expression.FunctionCallExpression(
                function = Parser.AST.Expression.Access.Variable(Tokenizer.Token.Identifier("foo", context)),
                arguments = listOf(
                    Parser.AST.Expression.FunctionCallExpression(
                        function = Parser.AST.Expression.Access.Variable(Tokenizer.Token.Identifier("bar", context)),
                        arguments = listOf(
                            Parser.AST.Expression.Number(
                                Tokenizer.Token.Number(
                                    "2",
                                    context
                                )
                            ),
                            Parser.AST.Expression.Access.Variable(
                                Tokenizer.Token.Identifier("test", context)
                            )
                        )
                    ),
                    Parser.AST.Expression.Number(
                        Tokenizer.Token.Number(
                            "-2",
                            context
                        )
                    )
                )
            )
        }
    }

    @Test
    fun `should correctly find missing , in function arguments`() {
        val input = "foo(2 -2)"

        val tokens = ArrayDeque(Tokenizer.tokenize(input))

        assertThrows<Tokenizer.CompilerError>("should error on missing , in function arguments") {
            Parser.parseExpression(tokens)
        }
    }

    @Test
    fun `parse arithmetic presidents correctly`() {
        val input = "a  * b < c + d * d"

        val tokens = ArrayDeque(Tokenizer.tokenize(input))

        val ast = Parser.parseExpression(tokens)

        fun line(line: Int) = input.split("\n")[line]
            .let {
                Tokenizer.Context(line, it)
            }
        assertTrue("Should correctly parse arithmetic expression, got $ast") {
            ast == Parser.AST.Expression.OperationExpression(
                operation = Tokenizer.Token.ArithmeticOperator.Comparisons.SmallerThen(line(0)),
                firstParam = Parser.AST.Expression.OperationExpression(
                    operation = Tokenizer.Token.ArithmeticOperator.Times(line(0)),
                    firstParam = Parser.AST.Expression.Access.Variable(
                        Tokenizer.Token.Identifier(
                            "a",
                            line(0)
                        )
                    ),
                    secondParam = Parser.AST.Expression.Access.Variable(
                        Tokenizer.Token.Identifier(
                            "b",
                            line(0)
                        )
                    )
                ),
                secondParam = Parser.AST.Expression.OperationExpression(
                    operation = Tokenizer.Token.ArithmeticOperator.Plus(line(0)),
                    firstParam = Parser.AST.Expression.Access.Variable(
                        Tokenizer.Token.Identifier(
                            "c",
                            line(0)
                        )
                    ),
                    secondParam = Parser.AST.Expression.OperationExpression(
                        operation = Tokenizer.Token.ArithmeticOperator.Times(line(0)),
                        firstParam = Parser.AST.Expression.Access.Variable(
                            Tokenizer.Token.Identifier(
                                "d",
                                line(0)
                            )
                        ),

                        secondParam = Parser.AST.Expression.Access.Variable(
                            Tokenizer.Token.Identifier(
                                "d",
                                line(0)
                            )
                        )
                    )
                )
            )
        }
    }

    @Test
    fun `parse arithmetic presidents with brackets correctly`() {
        val input = "a * (b < c)"

        val tokens = ArrayDeque(Tokenizer.tokenize(input))

        val ast = Parser.parseExpression(tokens)

        fun line(line: Int) = input.split("\n")[line]
            .let {
                Tokenizer.Context(line, it)
            }
        assertTrue("Should correctly parse arithmetic expression, got $ast") {
            ast == Parser.AST.Expression.OperationExpression(
                operation = Tokenizer.Token.ArithmeticOperator.Times(line(0)),
                firstParam = Parser.AST.Expression.Access.Variable(
                    Tokenizer.Token.Identifier(
                        "a",
                        line(0)
                    )
                ),
                secondParam = Parser.AST.Expression.OperationExpression(
                    operation = Tokenizer.Token.ArithmeticOperator.Comparisons.SmallerThen(line(0)),
                    firstParam = Parser.AST.Expression.Access.Variable(
                        Tokenizer.Token.Identifier(
                            "b",
                            line(0)
                        )
                    ),
                    secondParam = Parser.AST.Expression.Access.Variable(
                        Tokenizer.Token.Identifier(
                            "c",
                            line(0)
                        )
                    )
                )
            )
        }
    }

    @Test
    fun `should build AST for not unary expressions`() {
        val input = """
            |!true
            |""".trimMargin()

        val tokens = ArrayDeque(Tokenizer.tokenize(input))

        val ast = Parser.parseExpression(tokens)

        fun line(line: Int) = input.split("\n")[line]
            .let {
                Tokenizer.Context(line, it)
            }

        val shouldBe =  Parser.AST.Expression.UnaryExpression(
            operation = Tokenizer.Token.UnaryOperator.Not(
                line(0)
            ),
            param = Parser.AST.Expression.Boolean.True(
                src = Tokenizer.Token.True(line(0)),
            )
        )
        assertTrue("should correctly assemble ast, got $ast") {
            ast == shouldBe
        }
    }

    @Test
    fun `should build AST for function definition`() {
        val input = """
            |fun foo(bar, test): int {
            |    val foo2 = bar * test
            |    return foo2 + test
            |}
            |
            |""".trimMargin()

        val tokens = ArrayDeque(Tokenizer.tokenize(input))

        val ast = Parser.parseFunction(tokens)

        fun line(line: Int) = input.split("\n")[line]
            .let {
                Tokenizer.Context(line, it)
            }

        val context = Tokenizer.Context(0, input)
        val shouldBe =  Parser.AST.FunctionDefinition(
            name = Tokenizer.Token.Identifier("foo", line(0)),
            arguments = listOf(
                Parser.AST.VariableDeclaration(
                    name = Tokenizer.Token.Identifier("bar", line(0)),
                    type = Parser.AST.Type.AnyType
                ),
                Parser.AST.VariableDeclaration(
                    name = Tokenizer.Token.Identifier("test", line(0)),
                    type = Parser.AST.Type.AnyType
                )
            ),
            body = Parser.AST.Body(
                statements = listOf(
                    Parser.AST.Statement.Assignment.VariableAssignment(
                        definesVariable = true,
                        variable = Tokenizer.Token.Identifier("foo2", line(1)),
                        expression = Parser.AST.Expression.OperationExpression(
                            operation = Tokenizer.Token.ArithmeticOperator.Times(line(1)),
                            firstParam = Parser.AST.Expression.Access.Variable(
                                Tokenizer.Token.Identifier(
                                    "bar",
                                    line(1)
                                )
                            ),
                            secondParam = Parser.AST.Expression.Access.Variable(
                                Tokenizer.Token.Identifier(
                                    "test",
                                    line(1)
                                )
                            )
                        ),
                        assignmentOperator = Tokenizer.Token.ArithmeticAssignmentOperator.EqualAssignment(line(1)),
                        type = null
                    ),
                    Parser.AST.Statement.Return(
                        expression = Parser.AST.Expression.OperationExpression(
                            operation = Tokenizer.Token.ArithmeticOperator.Plus(line(2)),
                            firstParam = Parser.AST.Expression.Access.Variable(
                                Tokenizer.Token.Identifier(
                                    "foo2",
                                    line(2)
                                )
                            ),
                            secondParam = Parser.AST.Expression.Access.Variable(
                                Tokenizer.Token.Identifier(
                                    "test",
                                    line(2)
                                )
                            )
                        )
                    )
                )
            ),
            returnType = Parser.AST.Type.Primitives.IntType
        )
        assertTrue("should correctly assemble ast, got $ast") {
            ast == shouldBe
        }
    }

    @Test
    fun `should parse functions in functions correctly`() {
        val input = """
            |fun A() {
            |   fun B() {
            |       fun c() {
            |       }
            |   }
            |}
            |
            |""".trimMargin()

        val tokens = ArrayDeque(Tokenizer.tokenize(input))

        val ast = Parser.parseFunction(tokens)

        fun line(line: Int) = input.split("\n")[line]
            .let {
                Tokenizer.Context(line, it)
            }

        assertEquals(
            expected = FunctionDefinition(
                name = Identifier("A", line(0)),
                arguments = emptyList(),
                returnType = null,
                body = Body(
                    statements = listOf(
                        FunctionDefinitionStatement(
                            function = FunctionDefinition(
                                name = Identifier("B", line(1)),
                                arguments = emptyList(),
                                returnType = null,
                                body = Body(
                                    statements = listOf(
                                        FunctionDefinitionStatement(
                                            function = FunctionDefinition(
                                                name = Identifier("c", line(2)),
                                                arguments = emptyList(),
                                                returnType = null,
                                                body = Body(emptyList())
                                            )
                                        )
                                    )
                                )
                            )
                        )
                    )
                )
            ),
            actual = ast
        )
    }
}
