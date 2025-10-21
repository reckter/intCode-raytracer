package me.reckter.aoc.compiler

object Tokenizer {

	data class Context(
		val lineNumber: Int,
		val src: String,
		val ast: Parser.AST? = null,
		val assembler: String? = null,
		val functionName: String? = null
	)

	sealed class Token(val src: String, val line: Context) {
		class BlockBegin(line: Context) : Token("{", line)
		class BlockEnd(line: Context) : Token("}", line)

		class ParenthesisBegin(line: Context) : Token("(", line)
		class ParenthesiseEnd(line: Context) : Token(")", line)

		class ArrayAccessBegin(line: Context) : Token("[", line)
		class ArrayAccessEnd(line: Context) : Token("]", line)

		class Comma(line: Context) : Token(",", line)
		class Colon(line: Context) : Token(":", line)
		class Dot(line: Context) : Token(".", line)
		class Arrow(line: Context) : Token("->", line)

		class Val(line: Context) : Token("val", line)
		class If(line: Context) : Token("if", line)
		class Else(line: Context) : Token("else", line)
		class While(line: Context) : Token("while", line)
		class Break(line: Context) : Token("break", line)

		class True(line: Context) : Token("true", line)
		class False(line: Context) : Token("false", line)

		class Questionmark(line: Context) : Token("?", line)

		class StringValue(src: String, line: Context) : Token(src, line)

		sealed class ArithmeticOperator(src: String, line: Context) : Token(src, line) {
			class Plus(line: Context) : ArithmeticOperator("+", line)
			class Times(line: Context) : ArithmeticOperator("*", line)
			class Minus(line: Context) : ArithmeticOperator("-", line)
			class Dividing(line: Context) : ArithmeticOperator("/", line)
			class Modulus(line: Context) : ArithmeticOperator("%", line)
			class And(line: Context) : ArithmeticOperator("&", line)
			class Or(line: Context) : ArithmeticOperator("|", line)
			class Power(line: Context) : ArithmeticOperator("^", line)
			class Xor(line: Context) : ArithmeticOperator("~", line)

			sealed class Comparisons(src: String, line: Context) : ArithmeticOperator(src, line) {
				class EqualComparison(line: Context) : Comparisons("==", line)
				class NotEqualComparison(line: Context) : Comparisons("!=", line)
				class SmallerThen(line: Context) : Comparisons("<", line)
				class GreaterThen(line: Context) : Comparisons(">", line)
			}
		}

		sealed class UnaryOperator(src: String, line: Context) : Token(src, line) {
			class Not(line: Context) : UnaryOperator("!", line)
		}

		sealed class ArithmeticAssignmentOperator(src: String, line: Context) : Token(src, line) {
			class EqualAssignment(line: Context) : ArithmeticAssignmentOperator("=", line)
			class PlusAssignment(line: Context) : ArithmeticAssignmentOperator("+=", line)
			class TimesAssignment(line: Context) : ArithmeticAssignmentOperator("*=", line)
			class MinusAssignment(line: Context) : ArithmeticAssignmentOperator("-=", line)
			class DividingAssignment(line: Context) : ArithmeticAssignmentOperator("/=", line)
			class ModulusAssignment(line: Context) : ArithmeticAssignmentOperator("%=", line)
			class AndAssignment(line: Context) : ArithmeticAssignmentOperator("&=", line)
			class OrAssignment(line: Context) : ArithmeticAssignmentOperator("|=", line)
			class PowerAssignment(line: Context) : ArithmeticAssignmentOperator("^=", line)
		}

		class LineBreak(line: Context) : Token("\n", line)

		class Identifier(src: String, line: Context) : Token(src, line)
		class Number(src: String, line: Context) : Token(src, line)

		class FunKeyword(line: Context) : Token("fun", line)
		class Return(line: Context) : Token("return", line)
		class Struct(line: Context) : Token("struct", line)
		class Null(line: Context) : Token("null", line)

		class New(line: Context) : Token("new", line)
		class Comment(src: String, line: Context) : Token(src, line)

		class Asm(src: String, line: Context) : Token(src, line)

		override fun toString(): String {
			return "${this::class.simpleName}($src)"
		}

		override fun equals(other: Any?): Boolean {
			if (other == null) return false
			if (other::class != this::class) return false

			val token = (other as Token)
			return token.line == this.line && token.src == this.src
		}
	}

	val matchers = listOf<Pair<Regex, (MatchResult, Context) -> Token>>(
		"^//.*$".toRegex() to { match, line -> Token.Comment(match.value, line) },
		"^\\{".toRegex() to { _, line -> Token.BlockBegin(line) },
		"^}".toRegex() to { _, line -> Token.BlockEnd(line) },

		"^\\(".toRegex() to { _, line -> Token.ParenthesisBegin(line) },
		"^\\)".toRegex() to { _, line -> Token.ParenthesiseEnd(line) },

		"^\\[".toRegex() to { _, line -> Token.ArrayAccessBegin(line) },
		"^]".toRegex() to { _, line -> Token.ArrayAccessEnd(line) },

		"^:".toRegex() to { _, line -> Token.Colon(line) },
		"^\\.".toRegex() to { _, line -> Token.Dot(line) },

		"^,".toRegex() to { _, line -> Token.Comma(line) },

		"^->".toRegex() to { _, line -> Token.Arrow(line) },

		"^==".toRegex() to { _, line -> Token.ArithmeticOperator.Comparisons.EqualComparison(line) },
		"^!=".toRegex() to { _, line -> Token.ArithmeticOperator.Comparisons.NotEqualComparison(line) },

		"^\\+=".toRegex() to { _, line -> Token.ArithmeticAssignmentOperator.PlusAssignment(line) },
		"^\\*=".toRegex() to { _, line -> Token.ArithmeticAssignmentOperator.TimesAssignment(line) },
		"^-=".toRegex() to { _, line -> Token.ArithmeticAssignmentOperator.MinusAssignment(line) },
		"^/=".toRegex() to { _, line -> Token.ArithmeticAssignmentOperator.DividingAssignment(line) },
		"^%=".toRegex() to { _, line -> Token.ArithmeticAssignmentOperator.ModulusAssignment(line) },
		"^&=".toRegex() to { _, line -> Token.ArithmeticAssignmentOperator.AndAssignment(line) },
		"^\\|=".toRegex() to { _, line -> Token.ArithmeticAssignmentOperator.OrAssignment(line) },
		"^\\^=".toRegex() to { _, line -> Token.ArithmeticAssignmentOperator.PowerAssignment(line) },

		"^(?<value>\".*?(?<!\\\\)\")".toRegex() to { match, line ->
			Token.StringValue(
				match.groups["value"]?.value ?: TODO(),
				line
			)
		},
		"^\\?".toRegex() to { _, line -> Token.Questionmark(line) },

		"^=".toRegex() to { _, line -> Token.ArithmeticAssignmentOperator.EqualAssignment(line) },

		"^<".toRegex() to { _, line -> Token.ArithmeticOperator.Comparisons.SmallerThen(line) },
		"^>".toRegex() to { _, line -> Token.ArithmeticOperator.Comparisons.GreaterThen(line) },

		"^true".toRegex() to { _, line -> Token.True(line) },
		"^false".toRegex() to { _, line -> Token.False(line) },
		"^!".toRegex() to { _, line -> Token.UnaryOperator.Not(line) },

		"^(?<number>0x[\\da-fA-F]+)".toRegex() to { match, line ->
			Token.Number(
				match.groups["number"]?.value ?: TODO(),
				line
			)
		},
		"^(?<number>-?\\d+)".toRegex() to { match, line ->
			Token.Number(
				match.groups["number"]?.value ?: TODO(),
				line
			)
		},

		"^&".toRegex() to { _, line -> Token.ArithmeticOperator.And(line) },
		"^\\|".toRegex() to { _, line -> Token.ArithmeticOperator.Or(line) },
		"^\\+".toRegex() to { _, line -> Token.ArithmeticOperator.Plus(line) },
		"^-".toRegex() to { _, line -> Token.ArithmeticOperator.Minus(line) },
		"^/".toRegex() to { _, line -> Token.ArithmeticOperator.Dividing(line) },
		"^%".toRegex() to { _, line -> Token.ArithmeticOperator.Modulus(line) },
		"^\\*".toRegex() to { _, line -> Token.ArithmeticOperator.Times(line) },
		"^\\^".toRegex() to { _, line -> Token.ArithmeticOperator.Power(line) },
		"^~".toRegex() to { _, line -> Token.ArithmeticOperator.Xor(line) },

		"^val ".toRegex() to { _, line -> Token.Val(line) },
		"^if".toRegex() to { _, line -> Token.If(line) },
		"^else".toRegex() to { _, line -> Token.Else(line) },
		"^while".toRegex() to { _, line -> Token.While(line) },
		"^break".toRegex() to { _, line -> Token.Break(line) },

		"^fun ".toRegex() to { _, line -> Token.FunKeyword(line) },
		"^return".toRegex() to { _, line -> Token.Return(line) },
		"^struct".toRegex() to { _, line -> Token.Struct(line) },
		"^new".toRegex() to { _, line -> Token.New(line) },
		"^null".toRegex() to { _, line -> Token.Null(line) },

		"^asm:(.*)*".toRegex() to { src, line -> Token.Asm(src.value, line) },
		"^(?<comment>\\\\.*?)$".toRegex() to { match, line ->
			Token.Comment(
				match.groups["comment"]?.value ?: TODO(),
				line
			)
		},
		"^$".toRegex() to { _, line -> Token.LineBreak(line) },
		"^(?<name>[a-zA-Z_][a-zA-Z0-9_$]*)".toRegex() to { match, line ->
			Token.Identifier(
				match.groups["name"]?.value ?: TODO(),
				line
			)
		}
	)

	class CompilerError(message: String, context: Context) : Exception(
		"""
            $message
            at line ${context.lineNumber}
            ${context.src}
            ?: ""}
        """.trimIndent()
	)

	fun compilerError(message: String, context: Context): Nothing {
		throw CompilerError(message, context)
	}

	fun Pair<String, Context>.tokenize(): List<Token> {
		val (src, context) = this

		return generateSequence(Pair<String, Token?>(src, null)) { (src, token) ->
			if (token is Token.LineBreak) return@generateSequence null
			if (src.isEmpty()) return@generateSequence "" to Token.LineBreak(context)

			val (regex, tokenCreator) = matchers
				.find { it.first.containsMatchIn(src) }
				?: compilerError("Unexpected token at: '$src'", context)

			val match =
				regex.find(src) ?: compilerError("Could not match $regex against '$src'", context)

			val token = tokenCreator(match, context)
			val next = src.removePrefix(token.src)
			if (next == src)
				error("removing token $token did nothing to string '$src'")
			next.trim() to token
		}
			.map { it.second }
			.filterNotNull()
			.toList()
	}

	fun List<Pair<String, Context>>.tokenize(): List<Token> {
		return this.flatMap { it.tokenize() }.filter { it !is Token.Comment }
	}

	fun tokenize(input: String): List<Token> {
		val trimmed = input
			.lines()
			.mapIndexed { index, it -> it.trim() to Context(index, it) }
			.filter { it.first.isNotEmpty() }

		return trimmed.tokenize()
	}
}
