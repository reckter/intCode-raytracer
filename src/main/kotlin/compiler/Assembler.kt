package me.reckter.aoc.compiler

import me.reckter.aoc.compiler.Assembler.LabelReference.Offset
import me.reckter.aoc.compiler.Assembler.Token.Argument.RelativeArgument
import me.reckter.aoc.compiler.Assembler.Token.DataLineMarker


object Assembler {
	sealed class Token(open val src: String) {
		data class Operation(override val src: String) : Token(src)
		sealed class Argument(open val reference: LabelReference, override val src: String, val mode: Int) :
			Token(src) {
			data class PositionalArgument(override val reference: LabelReference, override val src: String) :
				Argument(reference, src, 0)

			data class ImmediateArgument(override val reference: LabelReference, override val src: String) :
				Argument(reference, src, 1)

			data class RelativeArgument(override val reference: LabelReference, override val src: String) :
				Argument(reference, src, 2)
		}

		data class Label(override val src: String) : Token(src)
		data class DataLineMarker(override val src: String) : Token(src)
	}

	data class OpCodeInformation(
		val arguments: Int,
		val opCode: Int
	)

	val ops = mapOf(
		"ADD" to OpCodeInformation(3, 1),
		"MUL" to OpCodeInformation(3, 2),
		"INP" to OpCodeInformation(1, 3),
		"OUT" to OpCodeInformation(1, 4),
		"JNZ" to OpCodeInformation(2, 5),
		"JEZ" to OpCodeInformation(2, 6),
		"CM<" to OpCodeInformation(3, 7),
		"CM=" to OpCodeInformation(3, 8),
		"MBP" to OpCodeInformation(1, 9),
		"HLT" to OpCodeInformation(0, 99),
		"DIV" to OpCodeInformation(3, 11),
		"MOD" to OpCodeInformation(3, 12),
		"POW" to OpCodeInformation(3, 13)
	)

	data class Line(
		val number: Int,
		val src: String,
		val context: Tokenizer.Context? = null,
		val tokens: List<Token>? = null
	)

	val argumentRegex =
		"^(?<unused>(?<immediate>[-a-zA-Z_0-9$+]*)|\\[(?<positional>[-a-zA-Z_0-9$+]*)]|\\{(?<relative>[-a-zA-Z_0-9$+]*)})$".toRegex()

	val labelRegex =
		"^[a-zA-Z0-9\$_]+:$".toRegex()

	val dataRegex =
		"^>( (.*?))+".toRegex()

	fun tokenizeLine(line: Line): Line {
		val op = ops.keys
			.find { line.src.startsWith(it) }

		if (op != null) {
			return tokenizeLineOperation(line, op)
		}

		if (labelRegex.matches(line.src)) {
			return line.copy(
				tokens = listOf(Token.Label(line.src.removeSuffix(":")))
			)
		}

		if (dataRegex.matches(line.src)) {
			val data = line.src
				.removePrefix(">")
				.trim()
				.split(" ")
				.map {
					val data = tokenizeArgument(it, line.src, line)
					if (data is RelativeArgument) compilerError(
						"Data ($it) in can not be relative, only positional ([label]) or immidiate",
						line
					)
					data
				}
			return line.copy(
				tokens = listOf(DataLineMarker(line.src)) + data
			)
		}

		compilerError("unknownLine: '${line.src}'", line)
	}

	sealed class LabelReference(open val line: Line) {

		data class Offset(
			val minus: Boolean,
			val label: String?,
			val immediate: Int?
		) {
			fun getByteOffset(map: Map<String, LabelContext>): Int {
				val value = immediate ?: map[label]?.byteOffset ?: 0
				return if (minus) -value else value
			}
		}

		data class Label(
			val src: String,
			val offset: Offset,
			override val line: Line
		) :
			LabelReference(line) {
			override fun getValue(map: Map<String, LabelContext>): Int {
				return map[src]
					?.let { it.byteOffset + offset.getByteOffset(map) }
					?: compilerError("Did not find label '$src'", line)
			}
		}

		data class Imediate(val number: Int, override val line: Line) : LabelReference(line) {
			override fun getValue(map: Map<String, LabelContext>): Int {
				return number
			}
		}

		abstract fun getValue(map: Map<String, LabelContext>): Int
	}

	private val labelReferenceRegex =
		"(?<label>[a-zA-Z_][a-zA-Z0-9\$_]*)?(?<operand>[-+]?)??((?<offset>(-?[0-9]+)|(0x[\\da-fA-F]+))|(?<labelOffset>[a-zA-Z_][a-zA-Z0-9\$_]*))?".toRegex()

	private fun tokenizeLabelOrValue(label: String, line: Line): LabelReference {
		val match = labelReferenceRegex.matchEntire(label)
			?: compilerError("could not parse label reference: '$label'", line)

		val labelName = match.groups["label"]
		val operand = match.groups["operand"]
		val offset = match.groups["offset"]
		val labelOffset = match.groups["labelOffset"]

		if (labelName == null) {
			assertOrCompileError(
				operand == null && offset != null,
				"should have only found an offset, but found operand: '$operand'",
				line
			)

			val value = offset?.value?.toIntOrNull()
				?: offset?.value?.drop(2)?.lowercase()?.toIntOrNull(16)
				?: compilerError("Could not parse number value: '$offset' from label reference: '$label'", line)
			return LabelReference.Imediate(value, line)
		}

		val offsetValue = offset?.value
			?.let { it.toIntOrNull() ?: compilerError("Invalid offset: '${offset.value}'", line) }
			?: 0

		return LabelReference.Label(
			labelName?.value ?: error("should not happend"),
			Offset(
				minus = operand?.value == "-",
				label = labelOffset?.value,
				immediate = offset?.value?.toIntOrNull()
			),
			line
		)
	}

	fun tokenizeArgument(arg: String, argumentString: String, line: Line): Token.Argument {
		val match = argumentRegex.matchEntire(arg)
			?: error("non match on argument: $arg \narguments: $argumentString \n $line")
		return when {
			match.groups["immediate"] != null -> {
				val argument = match.groups["immediate"]?.value!!
				val reference = tokenizeLabelOrValue(argument, line)
				Token.Argument.ImmediateArgument(reference, argument)
			}

			match.groups["positional"] != null -> {
				val argument = match.groups["positional"]?.value!!
				val reference = tokenizeLabelOrValue(argument, line)
				Token.Argument.PositionalArgument(reference, argument)
			}

			match.groups["relative"] != null -> {
				val argument = match.groups["relative"]?.value!!
				val reference = tokenizeLabelOrValue(argument, line)
				Token.Argument.RelativeArgument(reference, argument)
			}

			else -> error("Could not parse argument mode! argument: $arg \narguments: $argumentString \n $line")
		}
	}

	private fun tokenizeLineOperation(
		line: Line,
		op: String
	): Line {
		val argumentString = line.src.removePrefix(op).trim()
		val argumentTokens = argumentString
			.split(" ")
			.filter { it != "" }
			.map {
				tokenizeArgument(it, argumentString, line)
			}

		return line.copy(
			tokens = listOf(
				Token.Operation(op)
			) + argumentTokens
		)
	}

	fun assertOrCompileError(assert: Boolean, errorMessage: String, context: Line) {
		if (!assert)
			compilerError(errorMessage, context)
	}

	class CompilerError(message: String, context: Line) : Exception(
		"""
        $message
        at line ${context.number}
        ${context.src}
        ${context.tokens?.joinToString(" ") { it::class.simpleName ?: it.toString() }}
        """
			.trimIndent()
	)

	fun compilerError(error: String, context: Line): Nothing {
		throw CompilerError(error, context)
	}

	fun checkArgumentNumber(context: Line) {
		val tokens = context.tokens ?: error("did expect there to be tokens here")
		val op = tokens.first() as? Token.Operation ?: error("did not expect a non-op item here")

		val requiredArguments =
			ops[op.src]?.arguments ?: compilerError("Not a valid opcode: ${op.src}", context)

		assertOrCompileError(
			tokens.size == requiredArguments + 1,
			"Expected $requiredArguments arguments for opcode ${op.src}, but received ${tokens.size - 1}",
			context
		)
	}

	fun checkGrammatik(context: Line) {
		val tokens = context.tokens ?: error("did expect there to be tokens here")
		when (tokens.first()) {
			is Token.Label -> assertOrCompileError(
				tokens.size == 1,
				"Labels must be on their own line (why? because!)",
				context
			)

			is Token.Operation -> checkArgumentNumber(context)
			is Token.Argument -> compilerError("Expected Operation, received an argument", context)
			is Token.DataLineMarker -> assertOrCompileError(
				tokens.drop(1).all { it is Token.Argument },
				"Expected Data line",
				context
			)
		}
	}

	fun List<String>.toLinesWithoutContext(): List<Line> {
		return this.map { it to null }
			.toLines()
	}

	fun List<Pair<String, Tokenizer.Context?>>.toLines(): List<Line> {
		return this
			.mapIndexed { index, (src, context) ->
				Line(
					number = index,
					src = src,
					context = context
				)
			}
	}

	fun List<Line>.trim(): List<Line> {
		return this
			.map { it.copy(src = it.src.substringBefore("#")) }
			.map { it.copy(src = it.src.trim()) }
			.filter { it.src.trim() != "" }
	}

	fun List<Line>.tokenize(): List<Line> {
		return this
			.map { tokenizeLine(it) }
			.also { it.forEach(::checkGrammatik) }
	}

	data class LabelContext(
		val name: String,
		val byteOffset: Int,
		val line: Int
	)

	fun List<Line>.findLabels(): Map<String, LabelContext> {
		val ret = mutableMapOf<String, LabelContext>()
		this.fold(0) { offset, it ->
			val tokens = it.tokens ?: error("expect there to be tokens here")
			val labelToken = tokens.first() as? Token.Label

			if (labelToken != null) {
				if (ret.containsKey(labelToken.src)) compilerError(
					"Found label '${labelToken.src} more then once!: line ${it.number} and ${ret[labelToken.src]?.line}",
					it
				)
				ret[labelToken.src] = LabelContext(
					labelToken.src,
					byteOffset = offset,
					line = it.number
				)
				// this is a label, no offset to apply!
				offset
			} else {
				offset + tokens.count { it !is DataLineMarker }
			}
		}

		return ret
	}

	fun getArgumentModeOpcodeModifier(arguments: List<Token.Argument>, line: Line): Int {
		val modes = arguments
			.reversed()
			.map { it.mode }
			.joinToString("") { it.toString() }
			.toIntOrNull() ?: 0
		return modes * 100
	}

	fun translateArgument(
		arg: Token.Argument,
		labelMap: Map<String, LabelContext>
	): Int {
		return arg.reference.getValue(labelMap)
	}

	fun Line.translate(labelMap: Map<String, LabelContext>): Pair<List<Int>, Line> {
		val tokens = this.tokens ?: error("expected there to be tokens here")
		return when (tokens.first()) {
			is Token.Operation -> this.translateOperation(labelMap) to this
			is Token.DataLineMarker -> this.translateDataLine(labelMap) to this
			else -> compilerError("Unexpected Token while translating ${tokens.first()}", this)
		}
	}

	private fun Line.translateDataLine(labelMap: Map<String, LabelContext>): List<Int> {
		val tokens = this.tokens?.drop(1) ?: error("expected there to be tokens here")

		assertOrCompileError(tokens.all { it is Token.Argument }, "Data line with invalid token", this)

		return tokens
			.map { it as Token.Argument }
			.map { translateArgument(it, labelMap) }
	}

	private fun Line.translateOperation(
		labelMap: Map<String, LabelContext>
	): List<Int> {
		val tokens = this.tokens ?: error("expected there to be tokens here")
		val op = tokens.first() as? Token.Operation
			?: compilerError("There should only be operations left", this)
		val opDetails = ops[op.src] ?: compilerError("invalid instruction", this)

		val argumentTokens = tokens
			.drop(1)
			.map {
				it as? Token.Argument ?: compilerError(
					"did not receive an Argument token but ${it::class.simpleName}",
					this
				)
			}

		val translatedArguments = argumentTokens
			.map { translateArgument(it, labelMap) }

		val modes = getArgumentModeOpcodeModifier(argumentTokens, this)
		return listOf(
			modes + opDetails.opCode
		) + translatedArguments
	}

	fun List<Line>.translate(labelMap: Map<String, LabelContext>): Program {
		return this
			.filter { it.tokens?.first() !is Token.Label } // at this point labels are not needed anymore in code
			.map { line -> line.translate(labelMap) }
			.let {
				val code = it.flatMap { it.first }

				val metaInformation = it.fold(0 to emptyMap<Int, Line>()) { (offset, map), line ->
					val next = offset + line.first.size

					next to (map + (offset..next).map { it to line.second })
				}
					.second
					.toMap()

				Program(
					code = code,
					metaInformation = metaInformation,
					assembler = this
				)
			}
	}

	data class Program(
		val code: List<Int>,
		val assembler: List<Line>,
		val metaInformation: Map<Int, Line>
	)

	fun assemble(lines: List<Pair<String, Tokenizer.Context>>): Program {
		val tokenizedLines = lines
			.toLines()
			.trim()
			.tokenize()

		return assembleTokenizedLines(tokenizedLines)
	}

	private fun assembleTokenizedLines(tokenizedLines: List<Line>): Program {
		val labels = tokenizedLines.findLabels()

		return tokenizedLines.translate(labels)
	}

	fun assembleWithoutContext(lines: List<String>): Program {
		val tokenizedLines = lines
			.toLinesWithoutContext()
			.trim()
			.tokenize()

		return assembleTokenizedLines(tokenizedLines)
	}

	fun assembleWithMeta(input: String): Program {
		return assembleWithoutContext(input.split("\n"))
	}

	fun assemble(input: String): List<Int> {
		return assembleWithMeta(input).code
	}
}
