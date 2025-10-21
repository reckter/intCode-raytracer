package me.reckter.aoc.compiler

import me.reckter.aoc.compiler.Parser.AST
import me.reckter.aoc.compiler.Parser.AST.Expression.Access
import me.reckter.aoc.compiler.Parser.AST.Expression.ArrayCreation
import me.reckter.aoc.compiler.Parser.AST.Expression.Boolean.False
import me.reckter.aoc.compiler.Parser.AST.Expression.Boolean.True
import me.reckter.aoc.compiler.Parser.AST.Expression.FunctionCallExpression
import me.reckter.aoc.compiler.Parser.AST.Expression.NullValue
import me.reckter.aoc.compiler.Parser.AST.Expression.Number
import me.reckter.aoc.compiler.Parser.AST.Expression.OperationExpression
import me.reckter.aoc.compiler.Parser.AST.Expression.StringValue
import me.reckter.aoc.compiler.Parser.AST.Expression.UnaryExpression
import me.reckter.aoc.compiler.Parser.AST.Statement.Asm
import me.reckter.aoc.compiler.Parser.AST.Statement.Assignment
import me.reckter.aoc.compiler.Parser.AST.Statement.Assignment.AccessAssignment
import me.reckter.aoc.compiler.Parser.AST.Statement.Assignment.VariableAssignment
import me.reckter.aoc.compiler.Parser.AST.Statement.Break
import me.reckter.aoc.compiler.Parser.AST.Statement.FunctionCallStatement
import me.reckter.aoc.compiler.Parser.AST.Statement.FunctionDefinitionStatement
import me.reckter.aoc.compiler.Parser.AST.Statement.If
import me.reckter.aoc.compiler.Parser.AST.Statement.Loop
import me.reckter.aoc.compiler.Parser.AST.Statement.Return
import me.reckter.aoc.compiler.Parser.parse
import me.reckter.aoc.compiler.Parser.tryFindingToken
import me.reckter.aoc.compiler.Simplifier.VariableAccessInformation
import me.reckter.aoc.compiler.Simplifier.simplify
import me.reckter.aoc.compiler.Tokenizer.Context
import me.reckter.aoc.compiler.Tokenizer.Token
import me.reckter.aoc.compiler.Tokenizer.Token.ArithmeticOperator.And
import me.reckter.aoc.compiler.Tokenizer.Token.ArithmeticOperator.Comparisons.EqualComparison
import me.reckter.aoc.compiler.Tokenizer.Token.ArithmeticOperator.Comparisons.GreaterThen
import me.reckter.aoc.compiler.Tokenizer.Token.ArithmeticOperator.Comparisons.NotEqualComparison
import me.reckter.aoc.compiler.Tokenizer.Token.ArithmeticOperator.Comparisons.SmallerThen
import me.reckter.aoc.compiler.Tokenizer.Token.ArithmeticOperator.Dividing
import me.reckter.aoc.compiler.Tokenizer.Token.ArithmeticOperator.Minus
import me.reckter.aoc.compiler.Tokenizer.Token.ArithmeticOperator.Modulus
import me.reckter.aoc.compiler.Tokenizer.Token.ArithmeticOperator.Or
import me.reckter.aoc.compiler.Tokenizer.Token.ArithmeticOperator.Plus
import me.reckter.aoc.compiler.Tokenizer.Token.ArithmeticOperator.Power
import me.reckter.aoc.compiler.Tokenizer.Token.ArithmeticOperator.Times
import me.reckter.aoc.compiler.Tokenizer.Token.ArithmeticOperator.Xor
import me.reckter.aoc.compiler.Tokenizer.compilerError
import me.reckter.aoc.compiler.Tokenizer.tokenize

typealias AsmLine = Pair<String, Context>

object Compiler {

	fun assertNumberOrVariableExpression(expression: AST.Expression): Pair<AST.Expression.Number?, AST.Expression.Access.Variable?> {
		return when (expression) {
			is AST.Expression.Number -> expression to null
			is AST.Expression.Access.Variable -> null to expression
			else -> compilerError(
				"Did expect a simple expression, but received $expression",
				tryFindingToken(expression).line
			)
		}
	}

	fun Pair<AST.Expression.Number?, AST.Expression.Access.Variable?>.toAssembler(variableMap: Map<String, String>): AsmLine {
		val (number, variable) = this
		return when {
			number != null -> number.number.src to number.number.line.copy(ast = number)
			variable != null -> {
				val variableName = variable.identifier.src
				variableMap[variableName]
					?.let { it to variable.identifier.line.copy(ast = variable) }
					?: compilerError(
						"could not resolve variable $variableName",
						tryFindingToken(variable).line
					)
			}

			else -> compilerError(
				"Did expect number or variable to be not null, got $this",
				tryFindingToken(
					listOfNotNull(number, variable)
				).line
			)
		}
	}

	data class AssemblerContext(
		val variableMap: Map<String, String>,
		val typeContext: TypeChecker.TypeContext,
		val currentLoopEndLabel: String? = null,
		val stackSize: Int? = null,
		val tmpPrefix: String = "global",
		var tmpLabelCounter: Int = 0,
		var stringValues: MutableMap<String, String> = mutableMapOf()
	) {
		fun getReturnLabel(): String =
			"${tmpPrefix}_return_label_${tmpLabelCounter++}"

		fun getJumpLabel(category: String = "jump"): String =
			"${tmpPrefix}_${category}_jump_label_${tmpLabelCounter++}"

		fun getTmpLabel(category: String = "tmp"): String =
			"${tmpPrefix}_${category}_label_${tmpLabelCounter++}"

		fun extractStringValue(string: String): String {
			if (!stringValues.containsKey(string)) {
				stringValues[string] = getTmpLabel("strings")
			}
			return stringValues[string] ?: error("Could not get string value label")
		}
	}

	fun AssemblerContext.addNullPointerHandler(): List<AsmLine> {
		val context = Context(-1, "null pointer interupt")
		return listOf(
			"NULL_POINTER_ERROR:",
			"OUT -99000",
			"HLT"
		)
			.map { it to context }
	}

	fun AssemblerContext.toAssembler(functionCall: AST.Expression.FunctionCallExpression): List<AsmLine> {
		val functionContext = tryFindingToken(functionCall.function).line
		when ((functionCall.function as? AST.Expression.Access.Variable)?.identifier?.src) {
			"input" -> {
				return listOf("INP {1}" to functionContext.copy(ast = functionCall))
			}

			"output" -> {
				val access = resolveAccessOrImmediate(functionCall.arguments.first(), 1)

				return access.preStatements +
					listOfNotNull(
						access.labelStatement,
						"OUT ${access.access}" to tryFindingToken(functionCall).line
					)
			}
		}

		val arguments = functionCall.arguments
			.map {
				resolveAccessOrImmediate(it, 1) to it
			}
			.mapIndexed { index, (access, context) ->
				access.preStatements +
					listOfNotNull(access.labelStatement) +
					("ADD ${access.access} 0 {${index + 1}}" to tryFindingToken(context).line)
			}
			.flatten()

		val functionToCall = resolveAccess(functionCall.function, 2)

		val returnLabel = getReturnLabel()

		return arguments +
			functionToCall.preStatements +
			("ADD $returnLabel 0 {0}" to functionContext.copy(ast = functionCall)) +
			listOfNotNull(functionToCall.labelStatement) +
			listOf(
				"JEZ 0 ${functionToCall.access}" to functionContext.copy(ast = functionCall),
				"$returnLabel:" to functionContext.copy(ast = functionCall)
			)
	}

	fun AssemblerContext.resolveIdentifier(identifier: Token.Identifier, ast: AST): String {
		return resolveIdentifier(identifier.src, ast)
	}

	fun AssemblerContext.resolveIdentifier(name: String, ast: AST): String {
		return variableMap[name] ?: compilerError(
			"Could not resolve variable $name",
			tryFindingToken(ast).line
		)
	}

	data class AccessResolve(
		val preStatements: List<AsmLine>,
		val labelStatement: AsmLine?,
		val access: String
	)

	fun simpleAccess(expression: String) = AccessResolve(
		preStatements = emptyList(),
		labelStatement = null,
		access = expression
	)

	fun AssemblerContext.resolveAccessOrImmediate(
		expression: AST.Expression,
		offset: Int
	): AccessResolve {
		return when (expression) {
			is AST.Expression.StringValue -> simpleAccess(extractStringValue(expression.src.src))
			is AST.Expression.Access -> resolveAccess(expression, offset)
			is AST.Expression.Number -> simpleAccess(expression.number.src)
			is AST.Expression.Boolean.True -> simpleAccess("1")
			is AST.Expression.Boolean.False -> simpleAccess("0")
			is AST.Expression.NullValue -> simpleAccess("0")
			else -> compilerError(
				"Expected Access, got ${expression::class.simpleName} in expression '$expression'",
				tryFindingToken(expression).line
			)
		}
	}

	fun AssemblerContext.resolveAccess(
		access: AST.Expression.Access,
		offset: Int
	): AccessResolve {
		return when (access) {
			is AST.Expression.Access.Variable -> simpleAccess(
				resolveIdentifier(
					access.identifier,
					access
				)
			)

			is AST.Expression.Access.StructAccess -> {
				val preResolve = resolveAccess(access.base, 1)

				val label = getTmpLabel("access")

				val type = TypeChecker.getType(access.base, typeContext)
					?: compilerError(
						"Could not get type for StructAccess",
						tryFindingToken(access).line
					)

				if (type !is AST.Type.Nullable.Struct)
					compilerError(
						"Did find $type, but expected a struct type",
						tryFindingToken(access).line
					)

				val struct = typeContext.structs[type.identifier.src] ?: compilerError(
					"no struct '${type.identifier.src} found",
					tryFindingToken(access).line
				)

				val accessOffset = struct.fields
					.indexOfFirst { it.name.src == access.field.src }

				if (accessOffset == -1)
					compilerError(
						"Did not find field '${access.field.src}' on struct ${struct.name.src}",
						tryFindingToken(access).line
					)

				val nullPointerLabel = getTmpLabel("null_pointer")
				val context = access.field.line.copy(
					ast = access
				)
				AccessResolve(
					preStatements = preResolve.preStatements +
						listOfNotNull(preResolve.labelStatement) +
						listOf(
							"ADD ${preResolve.access} $accessOffset [$label+$offset]" to context,
							"CM< [$label+$offset] global [$nullPointerLabel+1]" to context,
							"$nullPointerLabel:" to context,
							"JNZ 1 NULL_POINTER_ERROR" to context
						),
					labelStatement = ("$label:" to access.field.line),
					access = "[-1]"
				)
			}

			is AST.Expression.Access.ArrayAccess -> {
				val label = getTmpLabel("access_array")

				val preResolve = resolveAccess(access.identifier, 1)
				val (item, itemContext) = assertNumberOrVariableExpression(access.expression)
					.toAssembler(variableMap)

				AccessResolve(
					preStatements = preResolve.preStatements +
						listOfNotNull(preResolve.labelStatement) +
						(
							"ADD ${preResolve.access} $item [$label+$offset]" to itemContext.copy(
								ast = access
							)
							),
					labelStatement = ("$label:" to itemContext),
					access = "[-1]"
				)
			}
		}
	}

	fun AssemblerContext.toAssembler(assignment: AST.Statement.Assignment): List<AsmLine> {

		if (assignment.assignmentOperator !is Token.ArithmeticAssignmentOperator.EqualAssignment)
			compilerError(
				"Did receive an assignment with a ${assignment.assignmentOperator::class.simpleName}. This should have been simplified to an equal assignment",
				assignment.assignmentOperator.line
			)

		val (prefix, labelStatement, variable) = when (assignment) {
			is AST.Statement.Assignment.AccessAssignment -> resolveAccess(assignment.access, 3)
			is VariableAssignment -> simpleAccess(
				resolveIdentifier(
					assignment.variable,
					assignment
				)
			)
		}

		val labelLine = listOfNotNull(labelStatement)
		val context = tryFindingToken(assignment).line

		return when (val expression = assignment.expression) {
			is OperationExpression -> {
				val exp = when (expression.operation) {

					is Plus -> "ADD"
					is Times -> "MUL"
					is EqualComparison -> "CM="
					is NotEqualComparison -> compilerError(
						"Should not encounter Not Comparison after simplification",
						tryFindingToken(assignment).line
					)

					is SmallerThen -> "CM<"
					is GreaterThen -> compilerError(
						"Should not encounter Greater than after simplification",
						tryFindingToken(assignment).line
					)

					is Minus -> compilerError(
						"Should not encounter an minus here",
						tryFindingToken(assignment).line
					)

					is Dividing -> "DIV"
					is And -> "MUL" // because 0 = false, and everything else equals true
					is Or -> "ADD"
					is Modulus -> "MOD"
					is Power -> "POW"
					is Xor -> compilerError(
						"Should not encounter Xor after simplification",
						tryFindingToken(assignment).line
					)

				}

				val firstParam =
					resolveAccessOrImmediate(expression.firstParam, 1)

				val secondParam =
					resolveAccessOrImmediate(expression.secondParam, 2)

				prefix +
					firstParam.preStatements +
					secondParam.preStatements +
					labelLine +
					listOfNotNull(firstParam.labelStatement, secondParam.labelStatement) +
					("$exp ${firstParam.access} ${secondParam.access} $variable" to context)
			}

			is FunctionCallExpression -> {
				val call = toAssembler(expression)
				call + prefix + labelLine + ("ADD {1} 0 $variable" to context)
			}

			is Access, is StringValue, is Number, is True, is False, is NullValue -> {
				val access = resolveAccessOrImmediate(expression, 1)

				prefix +
					access.preStatements +
					labelLine +
					listOfNotNull(access.labelStatement) +
					("ADD ${access.access} 0 $variable" to context)
			}

			is ArrayCreation -> compilerError(
				"Should not encounter an ArrayCreation Expression here",
				tryFindingToken(expression).line
			)

			is UnaryExpression -> compilerError(
				"Should not encounter UnaryyExpressions here!",
				tryFindingToken(expression).line
			)
		}
	}

	fun AssemblerContext.toAssembler(statement: AST.Statement): List<AsmLine> {
		return when (statement) {
			is Asm -> listOf(statement.token.src.removePrefix("asm:") to statement.token.line)
			is Assignment -> toAssembler(statement)
			is FunctionCallStatement -> toAssembler(statement.expression)
			is Loop -> {
				val startLabel = getJumpLabel("loop_start")
				val endLabel = getJumpLabel("loop_start")

				val (condition, context) = assertNumberOrVariableExpression(statement.condition)
					.toAssembler(variableMap)

				val subContext = this.copy(currentLoopEndLabel = endLabel)
				val ret =  listOf(
					"JEZ $condition $endLabel" to context.copy(ast = statement),
					"$startLabel:" to context
				) +
					subContext.toAssembler(statement.body) +
					listOf(
						"JNZ $condition $startLabel" to tryFindingToken(statement.condition).line.copy(
							ast = statement
						),
						"$endLabel:" to tryFindingToken(statement.condition).line.copy(ast = statement)
					)

				this.tmpLabelCounter = subContext.tmpLabelCounter
				return ret
			}

			is Break -> {
				return listOf(
					"JEZ 0 ${
						this.currentLoopEndLabel ?: compilerError(
							"Cannot have break outside of a loop",
							statement.token.line
						)
					}" to statement.token.line
				)

			}

			is If -> {
				val elseLabel = getJumpLabel("else")

				val (condition, context) = assertNumberOrVariableExpression(statement.condition)
					.toAssembler(variableMap)

				when {
					statement.ifBody != null && statement.elseBody != null -> {
						val endLabel = getJumpLabel("if_end")

						return listOf("JEZ $condition $elseLabel" to context) +
							toAssembler(statement.ifBody) +
							listOf(
								"JEZ 0 $endLabel" to tryFindingToken(statement.condition).line.copy(
									ast = statement
								),
								"$elseLabel:" to tryFindingToken(statement.condition).line.copy(
									ast = statement
								)
							) +
							toAssembler(statement.elseBody) +
							listOf(
								"$endLabel:" to tryFindingToken(statement.condition).line.copy(
									ast = statement
								)
							)
					}

					statement.ifBody != null -> {
						return listOf("JEZ $condition $elseLabel" to context.copy(ast = statement)) +
							toAssembler(statement.ifBody) +
							listOf(
								"$elseLabel:" to tryFindingToken(statement.condition).line.copy(
									ast = statement
								)
							)
					}

					statement.elseBody != null -> {
						return listOf("JNZ $condition $elseLabel" to context.copy(ast = statement)) +
							toAssembler(statement.elseBody) +
							listOf(
								"$elseLabel:" to tryFindingToken(statement.condition).line.copy(
									ast = statement
								)
							)
					}

					else -> {
						println("[compiler] WARNING, empty if statement! ${tryFindingToken(statement).line}")
						// empty if, soooo nothing?
						return emptyList()
					}
				}
			}

			is Return -> {
				if (statement.expression == null) {
					listOf(
						"MBP -$stackSize" to Context(-1, "return"),
						"JNZ 1 {0}" to Context(-1, "return")
					)
				} else {
					val access = resolveAccessOrImmediate(statement.expression, 1)

					if (stackSize == null) compilerError(
						"return is only allowed in function scopes!",
						tryFindingToken(statement).line
					)

					access.preStatements +
						listOfNotNull(access.labelStatement) +
						listOf(
							"ADD ${access.access} 0 {-${stackSize - 1}}" to tryFindingToken(
								statement.expression
							).line,
							"MBP -$stackSize" to tryFindingToken(statement.expression).line,
							"JNZ 1 {0}" to tryFindingToken(statement.expression).line
						)
				}
			}

			is FunctionDefinitionStatement -> TODO()
		}
	}

	fun findVariables(statement: AST.Statement): List<String> {
		return when (statement) {
			is Asm -> emptyList()
			is VariableAssignment -> if (statement.definesVariable)
				listOf(statement.variable.src)
			else
				emptyList()

			is AccessAssignment -> emptyList()
			is If ->
				listOfNotNull(statement.ifBody, statement.elseBody)
					.flatMap { findVariables(it) }

			is FunctionCallStatement -> emptyList()
			is Loop -> findVariables(statement.body)
			is Return -> emptyList()
			is FunctionDefinitionStatement -> listOf(statement.function.name.src)
			is Break -> emptyList()
		}
	}


	fun findVariables(body: AST.Body): List<String> {
		return body
			.statements
			.flatMap { findVariables(it) }
			.distinct()
	}

	fun AssemblerContext.toAssembler(body: AST.Body): List<AsmLine> {
		val (bodyContext, assembler) = body.statements.fold(this to emptyList<AsmLine>()) { (context, lines), statement ->
			val assembler = context.toAssembler(statement)

			if (statement is VariableAssignment &&
				statement.definesVariable
			) {
				val type = statement.type
					?: TypeChecker.getType(statement.expression, context.typeContext)
					?: TypeChecker.typeError(
						"Received 'void' type in variable type defintion",
						statement.variable.line
					)
				val newTypeContext = context.typeContext.copy(
					variableTypes = context.typeContext.variableTypes + (statement.variable.src to type)
				)

				val newContext = context.copy(
					typeContext = newTypeContext
				)
				newContext to lines + assembler
			} else
				context to lines + assembler
		}

		this.tmpLabelCounter = bodyContext.tmpLabelCounter
		this.stringValues = bodyContext.stringValues

		return assembler
	}

	fun AssemblerContext.toAssembler(function: AST.FunctionDefinition): List<AsmLine> {
		val variableInformation = Simplifier.getVariableAccessInformation(
			function, VariableAccessInformation(
				defined = function.arguments.map { it.name.src }
			))

		// TODO: we are shadowing tmp variables here, that we dont want (simplication adds "tmp_0", and if that exists in the
		// parent scope, this just uses the parent scope, instead of creating a new one
		//
//		jksagsdja
		val nonGlobalUsedVariables = variableInformation.defined - function.arguments.map { it.name.src }

		val stackElements =
			function.arguments.map { it.name.src } +
				(nonGlobalUsedVariables - variableInformation.captured).distinct().sorted()

		val stackSize = stackElements.size + 1
		val functionVariableMap = stackElements
			.mapIndexed { index, argument ->
				argument to "{-${stackSize - 1 - index}}"
			}
			.toMap() + variableInformation.captured.map { it to (variableMap[it] ?: error("Undefined variable $it")) }

		val argumentTypes = function.arguments.map { it.name.src to it.type }

		val bodyAssembler = this.copy(
			variableMap = this.variableMap + functionVariableMap,
			typeContext = this.typeContext.copy(variableTypes = this.typeContext.variableTypes + argumentTypes),
			stackSize = stackSize,
			tmpPrefix = function.name.src,
			tmpLabelCounter = 0
		)
		val body = bodyAssembler
			.toAssembler(function.body)

		this.stringValues = bodyAssembler.stringValues

		// todo add no return functions!
		val statements = listOf(
			"> [${function.name.src}_end-${function.name.src}]" to function.name.line.copy(ast = function),
			"${function.name.src}:" to function.name.line.copy(ast = function),
			"MBP $stackSize" to function.name.line
		) + body + listOf("${function.name.src}_end:" to function.name.line.copy(ast = function))

		return statements
			.map { it.first to it.second.copy(functionName = function.name.src) }
	}

	fun toAssembler(
		topLevel: AST.TopLevel,
		typeContext: TypeChecker.TypeContext
	): List<AsmLine> {
		val globalVariables = findVariables(topLevel.main)

		val globalVariableMap = globalVariables
			.mapIndexed { index, it -> it to "[global+$index]" }
			.toMap()

		val functionReferences = topLevel.functions.map { it.name.src to it.name.src }
			.toMap()

		val context = AssemblerContext(globalVariableMap + functionReferences, typeContext)

		val mainBodyAssembler = context.toAssembler(topLevel.main)

		val functionAssembler = topLevel
			.functions
			.flatMap { context.toAssembler(it) }

		val globalAssembler =
			if (globalVariables.isNotEmpty())
				listOf(
					"global:" to Context(-1, "global variables"),
					"> ${
						globalVariables
							.joinToString(" ") { "0" }
					}" to Context(-1, "global variables")
				)
			else
				listOf(
					"global:" to Context(-1, "global Variables"),
					"> 0" to Context(-1, "global Variables")
				)

		val stringCache =
			context
				.stringValues
				.flatMap {
					val str = it.key
						.removePrefix("\"")
						.removeSuffix("\"")

					listOfNotNull(
						"> -2 ${str.length}" to Context(-1, "string cache"),
						"${it.value}:" to Context(-1, "string cache"),
						("> " + str
							.toList()
							.joinToString(" ") {
								it.toInt().toString()
							} to Context(-1, "string cache")).takeIf { str.isNotEmpty() }
					)
				}

		val setup = listOf(
			"MBP global+${globalVariables.size}" to Context(-1, "setup")
		)

		val halt = listOf(
			"HLT" to Context(-1, "halt")
		)

		val errorHandlers =
			listOf(
				context.addNullPointerHandler()
			)
				.flatten()

		val program =
			setup +
				mainBodyAssembler +
				halt +
				errorHandlers +
				functionAssembler +
				stringCache +
				globalAssembler

		return program.map { (assembler, context) ->
			assembler to context.copy(assembler = assembler)
		}
	}

	fun compile(code: String, extendedInstructionSet: Boolean = true): Assembler.Program {
		val tokens = tokenize(code)

		val ast = parse(tokens)

		val typeContext = TypeChecker.checkType(ast)
		val simple = simplify(ast, extendedInstructionSet = extendedInstructionSet, typeContext = typeContext)

		TypeChecker.checkType(ast)
		val assembler = toAssembler(simple, typeContext)

		return Assembler.assemble(assembler)
	}
}
