package me.reckter.aoc.compiler

import me.reckter.aoc.compiler.Parser.AST.Body
import me.reckter.aoc.compiler.Parser.AST.Expression.Access.ArrayAccess
import me.reckter.aoc.compiler.Parser.AST.Expression.Access.StructAccess
import me.reckter.aoc.compiler.Parser.AST.Expression.Access.Variable
import me.reckter.aoc.compiler.Parser.AST.Expression.ArrayCreation
import me.reckter.aoc.compiler.Parser.AST.Expression.Boolean.False
import me.reckter.aoc.compiler.Parser.AST.Expression.Boolean.True
import me.reckter.aoc.compiler.Parser.AST.Expression.FunctionCallExpression
import me.reckter.aoc.compiler.Parser.AST.Expression.NullValue
import me.reckter.aoc.compiler.Parser.AST.Expression.Number
import me.reckter.aoc.compiler.Parser.AST.Expression.OperationExpression
import me.reckter.aoc.compiler.Parser.AST.Expression.StringValue
import me.reckter.aoc.compiler.Parser.AST.Expression.UnaryExpression
import me.reckter.aoc.compiler.Parser.AST.FunctionDefinition
import me.reckter.aoc.compiler.Parser.AST.Statement
import me.reckter.aoc.compiler.Parser.AST.Statement.Asm
import me.reckter.aoc.compiler.Parser.AST.Statement.Assignment.AccessAssignment
import me.reckter.aoc.compiler.Parser.AST.Statement.Assignment.VariableAssignment
import me.reckter.aoc.compiler.Parser.AST.Statement.FunctionCallStatement
import me.reckter.aoc.compiler.Parser.AST.Statement.FunctionDefinitionStatement
import me.reckter.aoc.compiler.Parser.AST.Statement.If
import me.reckter.aoc.compiler.Parser.AST.Statement.Loop
import me.reckter.aoc.compiler.Parser.AST.Statement.Return
import me.reckter.aoc.compiler.Parser.AST.Structure
import me.reckter.aoc.compiler.Parser.AST.TopLevel
import me.reckter.aoc.compiler.Parser.AST.Type.AnyType
import me.reckter.aoc.compiler.Parser.AST.Type.Nullable.Array
import me.reckter.aoc.compiler.Parser.AST.Type.Nullable.FunctionType
import me.reckter.aoc.compiler.Parser.AST.Type.Nullable.StringType
import me.reckter.aoc.compiler.Parser.AST.Type.Nullable.Struct
import me.reckter.aoc.compiler.Parser.AST.Type.Primitives.BooleanType
import me.reckter.aoc.compiler.Parser.AST.Type.Primitives.CharType
import me.reckter.aoc.compiler.Parser.AST.Type.Primitives.IntType
import me.reckter.aoc.compiler.Parser.AST.Type.Primitives.NullType
import me.reckter.aoc.compiler.Parser.AST.VariableDeclaration
import me.reckter.aoc.compiler.Tokenizer.Token
import me.reckter.aoc.compiler.Tokenizer.Token.Break
import me.reckter.aoc.compiler.Tokenizer.Token.UnaryOperator
import me.reckter.aoc.compiler.Tokenizer.compilerError
import java.util.ArrayDeque
import java.util.Deque
import java.util.Queue
import kotlin.reflect.KClass

object Parser {
    sealed class AST {
        fun toString(short: Boolean) = if (short) toShortString() else toString()
        open fun toShortString() = toString()

        sealed class Expression : AST() {
            data class NullValue(val nullToken: Token.Null) : Expression() {
                override fun toString(): String = nullToken.src
            }

            data class Number(val number: Token.Number) : Expression() {
                override fun toString() = number.src
            }

            data class StringValue(val src: Token.StringValue) : Expression() {
                override fun toString() = src.src
            }

            sealed class Boolean() : Expression() {
                data class True(val src: Token.True) : Expression() {
                    override fun toString(): String = src.src
                }

                data class False(val src: Token.False) : Expression() {
                    override fun toString(): String = src.src
                }
            }

            data class OperationExpression(
                val operation: Token.ArithmeticOperator,
                val firstParam: Expression,
                val secondParam: Expression
            ) : Expression() {
                override fun toString(): String = "($firstParam ${operation.src} $secondParam)"
            }

            data class UnaryExpression(
                val operation: Token.UnaryOperator,
                val param: Expression
            ): Expression() {
                override fun toString(): String = "${operation.src}$param"
            }

            data class FunctionCallExpression(
                val function: Access,
                val arguments: List<Expression>
            ) : Expression() {
                override fun toString(): String = "$function(${arguments.joinToString(", ")})"
            }

            data class ArrayCreation(
                val type: Type,
                val expression: Expression
            ) : Expression() {
                override fun toString(): String = "new $type($expression)"
            }

            sealed class Access : Expression() {
                data class Variable(val identifier: Token.Identifier) : Access() {
                    override fun toString() = identifier.src
                }

                data class StructAccess(
                    val base: Access,
                    val field: Token.Identifier
                ) : Access() {
                    override fun toString(): String = "$base.${field.src}"
                }

                data class ArrayAccess(
                    val identifier: Access,
                    val expression: Expression
                ) : Access() {
                    override fun toString(): String = "$identifier[$expression]"
                }
            }
        }

        data class Body(val statements: List<Statement>) : AST() {
            override fun toString(): String = "{\n${statements.joinToString("\n")}\n}"
        }

        data class Structure(
            val name: Token.Identifier,
            val fields: List<VariableDeclaration>
        ) : AST() {
            override fun toString(): String =
                "struct ${name.src} {\n${fields.joinToString("\n") { it.toString() }}\n}"
        }

        sealed class Statement : AST() {
            data class FunctionCallStatement(
                val expression: Expression.FunctionCallExpression
            ) : Statement() {
                override fun toString(): String = expression.toString()
            }

            data class FunctionDefinitionStatement(
                val function: FunctionDefinition
            ): Statement() {
                override fun toString() = function.toString()
            }

            sealed class Assignment(
                open val expression: Expression,
                open val assignmentOperator: Token.ArithmeticAssignmentOperator
            ) : Statement() {
                data class VariableAssignment(
                    val definesVariable: Boolean,
                    val type: Type?,
                    val variable: Token.Identifier,
                    override val expression: Expression,
                    override val assignmentOperator: Token.ArithmeticAssignmentOperator
                ) : Assignment(expression, assignmentOperator) {
                    override fun toString(): String =
                        "${if (definesVariable) "val " else ""}${variable.src}${if (type != null) ": $type" else ""} ${assignmentOperator.src} $expression"
                }

                data class AccessAssignment(
                    val access: Expression.Access,
                    override val expression: Expression,
                    override val assignmentOperator: Token.ArithmeticAssignmentOperator
                ) : Assignment(expression, assignmentOperator) {
                    override fun toString(): String =
                        "$access ${assignmentOperator.src} $expression"
                }
            }

            data class Loop(val condition: Expression, val body: Body) : Statement() {
                override fun toString(): String = "while ($condition) $body"
                override fun toShortString(): String = "while ($condition)"
            }

            data class If(val condition: Expression, val ifBody: Body?, val elseBody: Body?) :
                Statement() {
                override fun toString(): String = "if ($condition) ${ifBody?.toString()
                    ?: ""}${if (elseBody != null) " else $elseBody" else ""}"

                override fun toShortString(): String =
                    "If ($condition) ${"ifBody".takeIf { ifBody != null }
                        ?: ""} ${"elseBody".takeIf { elseBody != null } ?: ""}"
            }

            data class Return(val expression: Expression?) : Statement() {
                override fun toString(): String = "return ${expression ?: ""}"
            }

            data class Break(val token: Token.Break): Statement() {
                override fun toString(): String = "break"
            }
            data class Asm(val token: Token.Asm) : Statement() {
                override fun toString(): String = "> ${token.src}"
            }
        }

        sealed class Type : AST() {
            object AnyType: Type() {
                override fun toString(): String = "any"
            }
            sealed class Primitives : Type() {
                object CharType : Primitives() {
                    override fun toString(): String = "char"
                }
                object IntType : Primitives() {
                    override fun toString(): String = "int"
                }

                object BooleanType : Primitives() {
                    override fun toString(): String = "bool"
                }

                object NullType : Primitives() {
                    override fun toString(): String = "null"
                }
            }

            sealed class Nullable(
                open val canBeNull: Boolean
            ) : Type() {
                data class StringType(
                    override val canBeNull: Boolean
                ) : Nullable(canBeNull) {
                    override fun toString(): String = "string${if (canBeNull) "?" else ""}"
                }

                data class Struct(
                    val identifier: Token.Identifier,
                    override val canBeNull: Boolean
                ) : Nullable(canBeNull) {
                    override fun toString(): String =
                        "${identifier.src}${if (canBeNull) "?" else ""}"

                    override fun equals(other: Any?): Boolean {
                        if (other !is Struct) return false
                        return other.identifier.src == this.identifier.src
                    }
                }

                data class Array(
                    val innerType: Type,
                    override val canBeNull: Boolean
                ) : Nullable(canBeNull) {
                    override fun toString(): String = "$innerType[]${if (canBeNull) "?" else ""}"
                }

                data class FunctionType(
                    val arguments: List<Type>,
                    val returnType: Type?,
                    override val canBeNull: Boolean
                ) : Nullable(canBeNull) {
                    override fun toString(): String =
                        "(${arguments.joinToString(",")}) -> $returnType"
                }
            }
        }

        data class VariableDeclaration(
            val name: Token.Identifier,
            val type: Type
        ) : AST() {
            override fun toString(): String = "${name.src}: $type"
        }

        data class FunctionDefinition(
            val name: Token.Identifier,
            val arguments: List<VariableDeclaration>,
            val body: Body,
            val returnType: Type?
        ) : AST() {
            override fun toString(): String =
                "fun ${name.src}(${arguments.joinToString(", ")}): $returnType $body"
        }

        data class TopLevel(
            val structures: List<Structure>,
            val functions: List<FunctionDefinition>,
            val main: Body
        ) : AST() {
            override fun toString(): String =
                "${structures.joinToString("\n")}\n\n${functions.joinToString("\n")}\n\n$main"
        }
    }

    fun eof(): Nothing {
        error("Did not expect EOF")
    }

    fun assertNextToken(
        tokens: Queue<Token>,
        errorMessage: (Token) -> String,
        predicate: (Token) -> Boolean
    ): Token {

        val token =
            try {
                tokens.remove()
            } catch (e: NoSuchElementException) {
                eof()
            }

        if (!predicate(token))
            compilerError(errorMessage(token), token.line)

        return token
    }

    fun Queue<Token>.assertNextIsOneOf(vararg clazzes: KClass<*>): Token {
        return assertNextToken(
            this,
            { was ->
                "expected one of  ${clazzes.joinToString(", ") {
                    it.simpleName ?: ""
                }}, got $was"
            }
        ) { token -> clazzes.any { token::class == it } }
    }

    fun Queue<Token>.ignoreLineBreak() {
        var next = this.peek()
        while (next is Token.LineBreak) {
            this.remove()
            next = this.peek()
        }
    }

    inline fun <reified T : Token> Queue<Token>.assertNextIs(): T {
        return assertNextToken(
            this,
            { was -> "expected ${T::class.simpleName}, got $was" }
        ) { token -> token is T } as? T ?: error("cast not succesfull after check")
    }

    fun parseFunctionInvocation(
        access: AST.Expression.Access,
        tokens: Deque<Token>
    ): AST.Expression.FunctionCallExpression {
        tokens.assertNextIs<Token.ParenthesisBegin>()

        tokens.ignoreLineBreak()
        var nextToken = tokens.peek()
        val arguments = mutableListOf<AST.Expression>()

        while (nextToken !is Token.ParenthesiseEnd) {
            tokens.ignoreLineBreak()
            arguments.add(parseExpression(tokens))

            tokens.ignoreLineBreak()
            nextToken = tokens.assertNextIsOneOf(Token.ParenthesiseEnd::class, Token.Comma::class)
        }

        if (arguments.isEmpty()) {
            tokens.remove()
        }

        return AST.Expression.FunctionCallExpression(
            function = access,
            arguments = arguments
        )
    }

    fun parseAccessExpression(tokens: Deque<Token>): AST.Expression.Access {
        val initialIdentifier = tokens.assertNextIs<Token.Identifier>()

        return generateSequence(AST.Expression.Access.Variable(initialIdentifier) as AST.Expression.Access) { base ->
            when (tokens.peek()) {
                is Token.Dot -> {
                    tokens.removeFirst()
                    val field = tokens.assertNextIs<Token.Identifier>()
                    AST.Expression.Access.StructAccess(
                        base = base,
                        field = field
                    )
                }
                is Token.ArrayAccessBegin -> {
                    tokens.remove()
                    val expression = parseExpression(tokens)
                    tokens.assertNextIs<Token.ArrayAccessEnd>()
                    AST.Expression.Access.ArrayAccess(
                        identifier = base,
                        expression = expression
                    )
                }
                else -> null
            }
        }
            .toList()
            .last()
    }

    fun parseSimpleExpression(tokens: Deque<Token>): AST.Expression {
        val first = tokens.peek()

        if (first is Token.ParenthesisBegin) {
            tokens.assertNextIs<Token.ParenthesisBegin>()
            val ret = parseExpression(tokens)
            tokens.assertNextIs<Token.ParenthesiseEnd>()
            return ret
        }

        return when (first) {
            is Token.New -> {
                tokens.remove()
                val type = parseType(tokens)
                    ?: compilerError("Could not parse type for array creation", first.line)
                tokens.assertNextIs<Token.ParenthesisBegin>()
                val expression = parseExpression(tokens)
                tokens.assertNextIs<Token.ParenthesiseEnd>()
                AST.Expression.ArrayCreation(
                    type = type,
                    expression = expression
                )
            }
            is Token.StringValue -> {
                tokens.remove()
                AST.Expression.StringValue(first)
            }
            is Token.True -> {
                tokens.remove()
                AST.Expression.Boolean.True(first)
            }
            is Token.False -> {
                tokens.remove()
                AST.Expression.Boolean.False(first)
            }
            is Token.Number -> {
                tokens.remove()
                AST.Expression.Number(first)
            }
            is Token.Null -> {
                tokens.remove()
                AST.Expression.NullValue(first)
            }
            is Token.Identifier -> {
                val access = parseAccessExpression(tokens)
                if (tokens.peek() is Token.ParenthesisBegin)
                    parseFunctionInvocation(access, tokens)
                else
                    access
            }
            is Token.UnaryOperator -> {
                val operator = tokens.assertNextIs<UnaryOperator>()
                val inner = parseExpression(tokens)

                UnaryExpression(
                    operator,
                    inner
                )
            }
            else -> compilerError("tried to parse simple expression, but got $first", first.line)
        }
    }

    fun tryFindingToken(it: AST): Token =
        when (it) {
            is FunctionCallStatement -> tryFindingToken(it.expression)
            is Number -> it.number
            is OperationExpression -> it.operation
            is FunctionCallExpression -> tryFindingToken(it.function)
            is Body -> tryFindingToken(it.statements)
            is Loop -> tryFindingToken(listOf(it.condition))
            is If -> tryFindingToken(listOf(it.condition))
            is Return -> tryFindingToken(listOfNotNull(it.expression))
            is Asm -> it.token
            is FunctionDefinition -> it.name
            is TopLevel -> tryFindingToken(it.functions)
            is VariableAssignment -> it.variable
            is AccessAssignment -> tryFindingToken(it.access)
            is VariableDeclaration -> it.name
            is True -> it.src
            is False -> it.src
            is Structure -> it.name
            is Variable -> it.identifier
            is StructAccess -> tryFindingToken(it.base)
            is ArrayAccess -> tryFindingToken(it.identifier)
            is ArrayCreation -> tryFindingToken(it.expression)
            is Struct -> it.identifier
            is Array -> tryFindingToken(it.innerType)
            is FunctionType -> try {
                tryFindingToken(it.arguments)
            } catch (e: Exception) {
                tryFindingToken(listOfNotNull(it.returnType))
            }
            is StringType -> TODO()
            IntType -> TODO()
            CharType -> TODO()
            BooleanType -> TODO()
            is NullValue -> it.nullToken
            NullType -> TODO()
            is StringValue -> it.src
            is AnyType -> TODO()
            is UnaryExpression -> it.operation
            is FunctionDefinitionStatement -> tryFindingToken(it.function)
            is Statement.Break -> it.token
        }

    fun tryFindingToken(list: List<AST>): Token {
        return list
            .asSequence()
            .map { tryFindingToken(it) }
            .first()
    }

    fun extractArithmeticExpression(
        parts: List<AST.Expression>,
        operators: List<Token.ArithmeticOperator>
    ): AST.Expression {
        if (parts.size == 1) return parts.single()

        val index = listOf(
            Token.ArithmeticOperator.And::class,
            Token.ArithmeticOperator.Or::class,
            Token.ArithmeticOperator.Comparisons.SmallerThen::class,
            Token.ArithmeticOperator.Comparisons.GreaterThen::class,
            Token.ArithmeticOperator.Comparisons.EqualComparison::class,
            Token.ArithmeticOperator.Comparisons.NotEqualComparison::class,
            Token.ArithmeticOperator.Plus::class,
            Token.ArithmeticOperator.Minus::class,
            Token.ArithmeticOperator.Times::class,
            Token.ArithmeticOperator.Dividing::class,
            Token.ArithmeticOperator.Power::class,
            Token.ArithmeticOperator.Modulus::class,
            Token.ArithmeticOperator.Xor::class,
        )
            .map { operatorClass ->
                operators
                    .indexOfFirst { it::class == operatorClass }
            }
            .firstOrNull { it != -1 }
            ?: compilerError(
                "Could not find any arithmetic parameter, while extracting arithmetic expression!",
                tryFindingToken(parts).line
            )

        val firstPart = extractArithmeticExpression(
            parts.subList(0, index + 1),
            operators.subList(0, index)
        )

        val secondPart = extractArithmeticExpression(
            parts.subList(index + 1, parts.size),
            operators.subList(index + 1, operators.size)
        )

        val operation = operators[index]

        return AST.Expression.OperationExpression(
            operation = operation,
            firstParam = firstPart,
            secondParam = secondPart
        )
    }

    fun parseExpression(tokens: Deque<Token>): AST.Expression {
        val expressions = mutableListOf<AST.Expression>()
        expressions.add(parseSimpleExpression(tokens))

        val operators = mutableListOf<Token.ArithmeticOperator>()
        var next = tokens.peek()
        while (next is Token.ArithmeticOperator) {
            tokens.assertNextIs<Token.ArithmeticOperator>()
            tokens.ignoreLineBreak()
            operators.add(next)
            expressions.add(parseSimpleExpression(tokens))
            next = tokens.peek()
        }

        return extractArithmeticExpression(expressions, operators)
    }

    fun parseVariableDefinition(tokens: Deque<Token>): AST.Statement.Assignment {
        tokens.assertNextIs<Token.Val>()
        val access = parseAccessExpression(tokens)
        return parseAssignment(access, tokens, true)
    }

    fun parseAssignment(
        access: AST.Expression.Access,
        tokens: Deque<Token>,
        definesVariable: Boolean = false
    ): AST.Statement.Assignment {
        if (access is AST.Expression.Access.Variable) {
            val type = parseTypeDefintion(tokens)
            tokens.ignoreLineBreak()
            val assignmentOperator = tokens.assertNextIs<Token.ArithmeticAssignmentOperator>()
            tokens.ignoreLineBreak()
            val expression = parseExpression(tokens)

            return AST.Statement.Assignment.VariableAssignment(
                definesVariable = definesVariable,
                variable = access.identifier,
                expression = expression,
                type = type,
                assignmentOperator = assignmentOperator
            )
        }

        tokens.ignoreLineBreak()
        val assignmentOperator = tokens.assertNextIs<Token.ArithmeticAssignmentOperator>()
        tokens.ignoreLineBreak()

        val expression = parseExpression(tokens)
        return AST.Statement.Assignment.AccessAssignment(
            access = access,
            expression = expression,
            assignmentOperator = assignmentOperator
        )
    }

    fun parseIfStatement(tokens: Deque<Token>): AST.Statement.If {
        tokens.assertNextIs<Token.If>()
        tokens.assertNextIs<Token.ParenthesisBegin>()

        tokens.ignoreLineBreak()
        val condition = parseExpression(tokens)
        tokens.ignoreLineBreak()
        tokens.assertNextIs<Token.ParenthesiseEnd>()

        val ifBody = parseBody(tokens)

        tokens.ignoreLineBreak()

        val next = tokens.peek()
        val elseBody = if (next is Token.Else) {
            tokens.remove()
            parseBody(tokens)
        } else {
            null
        }

        tokens.ignoreLineBreak()

        return AST.Statement.If(
            condition = condition,
            ifBody = ifBody,
            elseBody = elseBody
        )
    }

    fun parseLoopStatement(tokens: Deque<Token>): AST.Statement.Loop {
        tokens.assertNextIs<Token.While>()
        tokens.assertNextIs<Token.ParenthesisBegin>()

        tokens.ignoreLineBreak()
        val condition = parseExpression(tokens)
        tokens.ignoreLineBreak()
        tokens.assertNextIs<Token.ParenthesiseEnd>()

        val body = parseBody(tokens)

        return AST.Statement.Loop(
            condition = condition,
            body = body
        )
    }

    fun parseFunctionInvocationStatement(
        access: AST.Expression.Access,
        tokens: Deque<Token>
    ): AST.Statement.FunctionCallStatement {
        return AST.Statement.FunctionCallStatement(parseFunctionInvocation(access, tokens))
    }

    fun parseReturnStatement(tokens: Deque<Token>): AST.Statement.Return {
        tokens.assertNextIs<Token.Return>()
        val next = tokens.peek()
        if (next is Token.LineBreak)
            return AST.Statement.Return(null)

        return AST.Statement.Return(
            expression = parseExpression(tokens)
        )
    }

    fun parseStatement(tokens: Deque<Token>): AST.Statement {
        return when (val first = tokens.peek()) {
            is Token.Asm -> {
                tokens.remove()
                AST.Statement.Asm(first)
            }
            is Token.If -> parseIfStatement(tokens)
            is Token.While -> parseLoopStatement(tokens)
            is Token.Return -> parseReturnStatement(tokens)
            is Token.Identifier -> {
                val access = parseAccessExpression(tokens)
                when (tokens.peek()) {
                    is Token.ParenthesisBegin -> parseFunctionInvocationStatement(access, tokens)
                    is Token.ArithmeticAssignmentOperator -> parseAssignment(access, tokens)
                    else -> compilerError(
                        "Expected a statement, but got ${first.line.src}",
                        first.line
                    )
                }
            }
            is Token.Val ->
                parseVariableDefinition(tokens)
            is Token.FunKeyword -> {
                val function = parseFunction(tokens)

                FunctionDefinitionStatement(function)
            }
            is Token.Break -> {
                Statement.Break(tokens.assertNextIs<Token.Break>())
            }
            else -> compilerError("Expected a statement, got $first", first.line)
        }
    }

    fun parseBody(tokens: Deque<Token>): AST.Body {
        tokens.assertNextIs<Token.BlockBegin>()
        tokens.ignoreLineBreak()
        val statements = mutableListOf<AST.Statement>()
        var next = tokens.peek()
        while (next !is Token.BlockEnd) {
            tokens.ignoreLineBreak()
            val statement = parseStatement(tokens)
            statements.add(statement)
            tokens.ignoreLineBreak()
            next = tokens.peek()
        }
        tokens.assertNextIs<Token.BlockEnd>()
        return AST.Body(
            statements = statements
        )
    }

    fun parseFunction(tokens: Deque<Token>): AST.FunctionDefinition {
        tokens.assertNextIs<Token.FunKeyword>()
        val name = tokens.assertNextIs<Token.Identifier>()
        tokens.assertNextIs<Token.ParenthesisBegin>()
        tokens.ignoreLineBreak()

        val arguments = mutableListOf<AST.VariableDeclaration>()
        var next = tokens.peek()
        while (next !is Token.ParenthesiseEnd) {
            tokens.ignoreLineBreak()
            val argument = tokens.assertNextIs<Token.Identifier>()

            val type = parseTypeDefintion(tokens) ?: AST.Type.AnyType

            arguments.add(
                AST.VariableDeclaration(
                    name = argument,
                    type = type
                )
            )

            tokens.ignoreLineBreak()
            next = tokens.assertNextIsOneOf(Token.Comma::class, Token.ParenthesiseEnd::class)
        }

        if (arguments.isEmpty()) tokens.remove()

        val type = parseTypeDefintion(tokens)

        val body = parseBody(tokens)

        return AST.FunctionDefinition(
            name = name,
            arguments = arguments,
            body = body,
            returnType = type
        )
    }

    fun parseStruct(tokens: Deque<Token>): AST.Structure {
        tokens.assertNextIs<Token.Struct>()
        val structName = tokens.assertNextIs<Token.Identifier>()
        tokens.ignoreLineBreak()
        tokens.assertNextIs<Token.BlockBegin>()

        val fields = generateSequence {
            tokens.ignoreLineBreak()
            val next = tokens.peek()
            if (tokens.peek() is Token.BlockEnd) {
                null
            } else {
                val name = tokens.assertNextIs<Token.Identifier>()
                val type = parseTypeDefintion(tokens)
                    ?: compilerError(
                        "Could not parse for field ${name.src} for struct ${structName.src}",
                        name.line
                    )

                AST.VariableDeclaration(
                    name = name,
                    type = type
                )
            }
        }
            .toList()

        tokens.ignoreLineBreak()
        tokens.assertNextIs<Token.BlockEnd>()
        return AST.Structure(
            name = structName,
            fields = fields
        )
    }

    private fun parseNullable(tokens: Deque<Token>): Boolean {
        if (tokens.peek() is Token.Questionmark) {
            tokens.removeFirst()
            return true
        }

        return false
    }

    private fun parseType(tokens: Deque<Token>): AST.Type? {
        val first = tokens.remove()

        var type: AST.Type = when (first) {
            is Token.Identifier -> {
                when (first.src) {
                    "any" -> AST.Type.AnyType
                    "int" -> AST.Type.Primitives.IntType
                    "char" -> AST.Type.Primitives.CharType
                    "bool" -> AST.Type.Primitives.BooleanType
                    "string" -> AST.Type.Nullable.StringType(canBeNull = parseNullable(tokens))
                    else -> AST.Type.Nullable.Struct(first, canBeNull = parseNullable(tokens))
                }
            }
            is Token.ParenthesisBegin -> {
                tokens.ignoreLineBreak()
                val arguments = generateSequence {
                    val next = tokens.peek()
                    if (next is Token.ParenthesiseEnd) {
                        null
                    } else {
                        val type = parseType(tokens)
                        tokens.ignoreLineBreak()

                        if (tokens.peek() is Token.Comma) tokens.remove()
                        tokens.ignoreLineBreak()
                        type
                    }
                }.toList()
                tokens.assertNextIs<Token.ParenthesiseEnd>()
                tokens.ignoreLineBreak()
                tokens.assertNextIs<Token.Arrow>()
                tokens.ignoreLineBreak()

                val returnType = parseType(tokens)

                AST.Type.Nullable.FunctionType(
                    arguments = arguments,
                    returnType = returnType,
                    canBeNull = parseNullable(tokens)
                )
            }
            else -> compilerError("Could not parse type, got $first", first.line)
        }

        var next = tokens.peek()
        while (next is Token.ArrayAccessBegin) {
            tokens.assertNextIs<Token.ArrayAccessBegin>()
            tokens.assertNextIs<Token.ArrayAccessEnd>()
            type = AST.Type.Nullable.Array(type, canBeNull = parseNullable(tokens))
            next = tokens.peek()
        }

        if (type is AST.Type.Primitives && parseNullable(tokens)) {
            compilerError("Primitives can not be nullable!", first.line)
        }
        return type
    }

    private fun parseTypeDefintion(tokens: Deque<Token>): AST.Type? {
        if (tokens.peek() !is Token.Colon)
            return null
        else
            tokens.remove()
        return parseType(tokens)
    }

    fun parse(tokens: List<Token>): AST.TopLevel = parse(ArrayDeque(tokens))

    fun parse(tokens: Deque<Token>): AST.TopLevel {
        val functions = mutableListOf<AST.FunctionDefinition>()
        val mainStatements = mutableListOf<AST.Statement>()
        val structures = mutableListOf<AST.Structure>()

        tokens.ignoreLineBreak()
        while (tokens.isNotEmpty()) {
            when (tokens.peek()) {
                is Token.FunKeyword -> functions.add(parseFunction(tokens))
                is Token.Struct -> structures.add(parseStruct(tokens))
                else -> mainStatements.add(parseStatement(tokens))
            }
            tokens.ignoreLineBreak()
        }

        return AST.TopLevel(
            structures = structures,
            functions = functions,
            main = AST.Body(
                statements = mainStatements
            )
        )
    }
}
