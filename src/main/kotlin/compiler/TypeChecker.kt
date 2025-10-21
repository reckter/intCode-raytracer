package me.reckter.aoc.compiler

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
import me.reckter.aoc.compiler.Parser.AST.Statement.Asm
import me.reckter.aoc.compiler.Parser.AST.Statement.Assignment.AccessAssignment
import me.reckter.aoc.compiler.Parser.AST.Statement.Assignment.VariableAssignment
import me.reckter.aoc.compiler.Parser.AST.Statement.Break
import me.reckter.aoc.compiler.Parser.AST.Statement.FunctionCallStatement
import me.reckter.aoc.compiler.Parser.AST.Statement.FunctionDefinitionStatement
import me.reckter.aoc.compiler.Parser.AST.Statement.If
import me.reckter.aoc.compiler.Parser.AST.Statement.Loop
import me.reckter.aoc.compiler.Parser.AST.Statement.Return
import me.reckter.aoc.compiler.Parser.AST.Type.AnyType
import me.reckter.aoc.compiler.Parser.AST.Type.Nullable
import me.reckter.aoc.compiler.Parser.AST.Type.Nullable.Array
import me.reckter.aoc.compiler.Parser.AST.Type.Nullable.StringType
import me.reckter.aoc.compiler.Parser.AST.Type.Nullable.Struct
import me.reckter.aoc.compiler.Parser.AST.Type.Primitives
import me.reckter.aoc.compiler.Parser.AST.Type.Primitives.BooleanType
import me.reckter.aoc.compiler.Parser.AST.Type.Primitives.CharType
import me.reckter.aoc.compiler.Parser.AST.Type.Primitives.IntType
import me.reckter.aoc.compiler.Parser.AST.Type.Primitives.NullType
import me.reckter.aoc.compiler.Parser.tryFindingToken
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
import me.reckter.aoc.compiler.Tokenizer.Token.UnaryOperator.Not

object TypeChecker {

	val buildInVariables = mapOf(
		"__heapPointer" to IntType,
		"__freeHeap" to Array(IntType, false)
	)
	val buildinFunctionTypes = mapOf(
		"input" to Parser.AST.Type.Nullable.FunctionType(
			arguments = emptyList(),
			returnType = IntType,
			canBeNull = false
		),
		"output" to Parser.AST.Type.Nullable.FunctionType(
			arguments = listOf(Parser.AST.Type.AnyType),
			returnType = null,

			canBeNull = false
		),
		"Array" to Parser.AST.Type.Nullable.FunctionType(
			arguments = listOf(IntType),
			returnType = Array(IntType, false), // TODO add arrays of other types
			canBeNull = false
		),
		"String" to Parser.AST.Type.Nullable.FunctionType(
			arguments = listOf(IntType),
			returnType = Parser.AST.Type.Nullable.StringType(false), // TODO add arrays of other types
			canBeNull = false
		),
		"int" to Parser.AST.Type.Nullable.FunctionType(
			arguments = listOf(BooleanType),
			returnType = IntType,
			canBeNull = false
		),
		"bool" to Parser.AST.Type.Nullable.FunctionType(
			arguments = listOf(IntType),
			returnType = BooleanType,
			canBeNull = false
		),
		"any" to Parser.AST.Type.Nullable.FunctionType(
			arguments = listOf(AnyType),
			returnType = AnyType,
			canBeNull = false
		),
		"_dividing" to Parser.AST.Type.Nullable.FunctionType(
			arguments = listOf(IntType, IntType),
			returnType = IntType,
			canBeNull = false
		),
		"lengthOfArray" to Parser.AST.Type.Nullable.FunctionType(
			arguments = listOf(Array(IntType, false)),
			returnType = IntType,
			canBeNull = false
		),
		"_modulus" to Parser.AST.Type.Nullable.FunctionType(
			arguments = listOf(IntType, IntType),
			returnType = IntType,
			canBeNull = false
		),
		"_power" to Parser.AST.Type.Nullable.FunctionType(
			arguments = listOf(IntType, IntType),
			returnType = IntType,
			canBeNull = false
		),
		"_not" to Parser.AST.Type.Nullable.FunctionType(
			arguments = listOf(BooleanType),
			returnType = BooleanType,
			canBeNull = false
		),
		"_xor" to Parser.AST.Type.Nullable.FunctionType(
			arguments = listOf(BooleanType, BooleanType),
			returnType = BooleanType,
			canBeNull = false
		),
		"print" to Parser.AST.Type.Nullable.FunctionType(
			arguments = listOf(Parser.AST.Type.Nullable.StringType(false)),
			returnType = null,
			canBeNull = false
		),
		"concatStrings" to Parser.AST.Type.Nullable.FunctionType(
			arguments = listOf(
				Parser.AST.Type.Nullable.StringType(false),
				Parser.AST.Type.Nullable.StringType(false)
			),
			returnType = Parser.AST.Type.Nullable.StringType(canBeNull = false),
			canBeNull = false
		),
		"stringEquality" to Parser.AST.Type.Nullable.FunctionType(
			arguments = listOf(
				Parser.AST.Type.Nullable.StringType(false),
				Parser.AST.Type.Nullable.StringType(false)
			),
			returnType = Parser.AST.Type.Primitives.BooleanType,
			canBeNull = false
		),
		"_allocateHeap" to Parser.AST.Type.Nullable.FunctionType(
			arguments = listOf(
				Parser.AST.Type.Primitives.IntType,
				Parser.AST.Type.Primitives.IntType,

				),
			returnType = Parser.AST.Type.AnyType,
			canBeNull = false
		),
		"_cleanHeap" to Parser.AST.Type.Nullable.FunctionType(
			arguments = listOf(),
			returnType = Parser.AST.Type.AnyType,
			canBeNull = false
		),
		"free" to Parser.AST.Type.Nullable.FunctionType(
			arguments = listOf(
				Parser.AST.Type.AnyType,
			),
			returnType = Parser.AST.Type.AnyType,
			canBeNull = false
		),
		"debugOutput" to Parser.AST.Type.Nullable.FunctionType(
			arguments = listOf(
				Parser.AST.Type.Primitives.IntType,
			),
			returnType = Parser.AST.Type.AnyType,
			canBeNull = false
		)

		)

	data class TypeContext(
		val variableTypes: Map<String, Parser.AST.Type>,
		val functionTypes: Map<String, Parser.AST.Type.Nullable.FunctionType>,
		val structs: Map<String, Parser.AST.Structure>,
		val functionReturnType: Parser.AST.Type?
	)

	class TypeException(message: String, context: Tokenizer.Context) : Exception(
		"""
            Type Error!
            $message
            at line ${context.lineNumber}
            ${context.src}
            ?: ""}
        """.trimIndent()
	)

	fun typeError(message: String, context: Tokenizer.Context): Nothing =
		throw TypeException(message, context)

	fun TypeContext.checkAssignmmentType(
		left: Parser.AST.Expression.Access,
		right: Parser.AST.Expression
	) {
		val leftType =
			getType(left) ?: typeError("Could not find type for $left", tryFindingToken(left).line)
		val rightType = getType(right) ?: typeError(
			"Could not find type for $right",
			tryFindingToken(right).line
		)

		if (leftType is Parser.AST.Type.Nullable && rightType is Parser.AST.Type.Nullable) {
			if (!leftType.canBeNull)
				if (rightType.canBeNull)
					typeError(
						"Can not assign nullable type $left to non-nullable type $right",
						tryFindingToken(right).line
					)
			val equal = when (leftType) {
				is Parser.AST.Type.Nullable.StringType -> leftType.copy(canBeNull = rightType.canBeNull) == rightType
				is Parser.AST.Type.Nullable.Struct -> leftType.copy(canBeNull = rightType.canBeNull) == rightType
				is Parser.AST.Type.Nullable.Array -> leftType.copy(canBeNull = rightType.canBeNull) == rightType
				is Parser.AST.Type.Nullable.FunctionType -> leftType.copy(canBeNull = rightType.canBeNull) == rightType
			}

			if (!equal)
				typeError(
					"Unmatched Types, '$left'($leftType) and '$right'($rightType)",
					tryFindingToken(left).line
				)
		}

		checkTypeEquality(left, right)
	}

	fun TypeContext.checkTypeEquality(
		left: Parser.AST.Expression,
		right: Parser.AST.Expression
	) = checkTypeEquality(
		getType(left),
		tryFindingToken(left).line,
		getType(right),
		tryFindingToken(right).line
	)

	fun checkTypeEquality(
		left: Parser.AST.Type?,
		leftContext: Tokenizer.Context,
		right: Parser.AST.Type?,
		rightContext: Tokenizer.Context
	) {
		if (left == Parser.AST.Type.AnyType) return
		if (left == right) return
		if (left == Parser.AST.Type.Primitives.CharType && right == IntType) return
		if (left == IntType && right == Parser.AST.Type.Primitives.CharType) return

		typeError(
			"Unmatched Types, '$left' and '$right' at '$leftContext' and '$rightContext'",
			leftContext
		)
	}

	fun getType(expression: Parser.AST.Expression, context: TypeContext): Parser.AST.Type? {
		return context.getType(expression)
	}

	fun TypeContext.getType(expression: Parser.AST.Expression): Parser.AST.Type? {
		return when (expression) {
			is Variable -> variableTypes[expression.identifier.src]
				?: functionTypes[expression.identifier.src]
				?: structs[expression.identifier.src]?.let {
					Struct(
						it.name,
						canBeNull = false
					)
				}
				?: variableTypes[expression.identifier.src]
				?: buildinFunctionTypes[expression.identifier.src]
				?: typeError(
					"Could not resolve type for variable '${expression.identifier.src}'",
					expression.identifier.line
				)

			is Number -> IntType
			is OperationExpression ->
				when (expression.operation) {
					is Plus -> {
						val firstType = getType(expression.firstParam)
						val secondType = getType(expression.firstParam)
						if (firstType != secondType) {
							typeError(
								"'+' Operation, with mismatching types!, got: $firstType + $secondType",
								expression.operation.line
							)
						}

						firstType
					}

					is Times -> IntType
					is Minus -> IntType
					is Dividing -> IntType
					is And -> BooleanType
					is Or -> BooleanType
					is EqualComparison -> BooleanType
					is NotEqualComparison -> BooleanType
					is SmallerThen -> BooleanType
					is GreaterThen -> BooleanType
					is Modulus -> IntType
					is Power -> IntType
					is Xor -> BooleanType
				}

			is FunctionCallExpression -> {
				val baseType = getFunctionType(expression)

				baseType.returnType
			}

			is ArrayAccess -> {
				val baseType = getType(expression.identifier)
					?: typeError(
						"Could not get Type for ${expression.identifier}",
						tryFindingToken(expression).line
					)

				return when (baseType) {
					AnyType -> AnyType
					is Array -> baseType.innerType
					is StringType -> CharType
					else -> typeError(
						"${expression.identifier} of type $baseType is not an array",
						tryFindingToken(expression).line
					)
				}
			}

			is True -> BooleanType
			is False -> BooleanType
			is StructAccess -> {
				val baseType = getType(expression.base)
					?: typeError(
						"Could not get Type for ${expression.base}",
						tryFindingToken(expression).line
					)

				if (baseType !is Struct) {
					typeError(
						"Can not access ${expression.field} on ${expression.base}, because base type ($baseType) is not a structure",
						tryFindingToken(expression).line
					)
				}

				val structure = structs[baseType.identifier.src]
					?: typeError(
						"Could not get struct informaton for struct '${baseType.identifier.src}'",
						tryFindingToken(expression).line
					)

				structure.fields
					.find { it.name.src == expression.field.src }
					?.type
					?: typeError(
						"no field '${expression.field}' on struct ${structure.name.src}",
						tryFindingToken(expression).line
					)
			}

			is ArrayCreation -> Array(expression.type, false)
			is NullValue -> NullType
			is StringValue -> StringType(false)
			is UnaryExpression -> when (expression.operation) {
				is Not -> BooleanType
			}
		}
	}

	private fun TypeContext.getFunctionType(expression: Parser.AST.Expression.FunctionCallExpression): Parser.AST.Type.Nullable.FunctionType {
		val baseType = getType(expression.function)
			?.let {
				if (it is Parser.AST.Type.Nullable.Struct) {
					val struct = structs[it.identifier.src]
						?: typeError(
							"Got struct as call function, but could not find structinformation for struct ${it.identifier}",
							it.identifier.line
						)
					Parser.AST.Type.Nullable.FunctionType(
						arguments = struct
							.fields
							.map { it.type },
						returnType = it,
						canBeNull = false
					)
				} else it
			}
			?: typeError(
				"Could not get Type for ${expression.function}",
				tryFindingToken(expression).line
			)
		if (baseType !is Parser.AST.Type.Nullable.FunctionType)
			typeError(
				"${expression.function} of type $baseType is not a function that can be called",
				tryFindingToken(expression).line
			)
		return baseType
	}

	fun TypeContext.checkOperationForTypes(
		operation: Parser.AST.Expression.OperationExpression,
		leftExpectedType: Parser.AST.Type,
		rightExpectedType: Parser.AST.Type
	) {
		assertType(operation.firstParam, leftExpectedType)
		assertType(operation.secondParam, rightExpectedType)
	}

	private fun TypeContext.assertType(
		expression: Parser.AST.Expression,
		expected: Parser.AST.Type
	) {
		val type = getType(expression)
		if (type == NullType) {
			when (expected) {
				is Nullable -> {
					if (!expected.canBeNull) {
						typeError(
							"Trying to use a null value for a not-nullable type $expected",
							tryFindingToken(expression).line
						)
					}
					return
				}

				is Primitives -> {
					typeError(
						"Can not assign null values to primitves",
						tryFindingToken(expression).line
					)
				}

				AnyType -> {}
			}
		}

		if (expected == Parser.AST.Type.Primitives.CharType && type == IntType) return
		if (expected == IntType && type == Parser.AST.Type.Primitives.CharType) return

		if (type == Parser.AST.Type.AnyType || expected == Parser.AST.Type.AnyType) {
			return
		}

		if (expected is Parser.AST.Type.Nullable.StringType || (expected is Array && expected.innerType == Parser.AST.Type.Primitives.CharType)) {
			if (type is Parser.AST.Type.Nullable.StringType) {
				return
			}
			if (type is Array && type.innerType == Parser.AST.Type.Primitives.CharType) {
				return
			}

			typeError(
				"Expected $expected, but got $type from expression '$expression'",
				tryFindingToken(expression).line
			)
		}

		if (type != Parser.AST.Type.AnyType && expected != Parser.AST.Type.AnyType && type != expected) {
			typeError(
				"Expected $expected, but got $type from expression '$expression'",
				tryFindingToken(expression).line
			)
		}
	}

	fun TypeContext.checkType(expression: Parser.AST.Expression) {
		@Suppress("REDUNDANT_ELSE_IN_WHEN") // so when we add a type, this at least throws a runtime exception
		when (expression) {
			is Variable -> {
				// this checks, if the variable exists
				getType(expression)
			}

			is Number -> {
			} // nothing to check
			is OperationExpression -> {
				when (expression.operation) {
					is Plus -> {
						val firstType = getType(expression.firstParam) ?: typeError(
							"could not get type for ${expression.firstParam}",
							tryFindingToken(expression).line
						)
						checkOperationForTypes(
							expression,
							firstType,
							firstType
						)
					}

					is Times -> checkOperationForTypes(
						expression,
						IntType,
						IntType
					)

					is Minus -> checkOperationForTypes(
						expression,
						IntType,
						IntType
					)

					is Dividing -> checkOperationForTypes(
						expression,
						IntType,
						IntType
					)

					is And -> checkOperationForTypes(
						expression,
						BooleanType,
						BooleanType
					)

					is Or -> checkOperationForTypes(
						expression,
						BooleanType,
						BooleanType
					)

					is EqualComparison -> checkTypeEquality(
						expression.firstParam,
						expression.secondParam
					)

					is NotEqualComparison -> checkTypeEquality(
						expression.firstParam,
						expression.secondParam
					)

					is SmallerThen -> checkOperationForTypes(
						expression,
						IntType,
						IntType
					)

					is GreaterThen -> checkOperationForTypes(
						expression,
						IntType,
						IntType
					)

					is Modulus -> checkOperationForTypes(
						expression,
						IntType,
						IntType
					)

					is Power -> checkOperationForTypes(
						expression,
						IntType,
						IntType
					)

					is Xor -> checkOperationForTypes(
						expression,
						BooleanType,
						BooleanType
					)

					is NotEqualComparison -> TODO()
				}
			}

			is FunctionCallExpression -> {
				val functionCall = getFunctionType(expression)

				if (functionCall.arguments.size != expression.arguments.size) {
					typeError(
						"Expected ${functionCall.arguments.size} arguments, but got ${expression.arguments.size} for call of ${functionCall}: '${expression}'",
						tryFindingToken(expression).line
					)
				}
				expression.arguments.forEach {
					checkType(it)
				}
				expression.arguments
					.zip(functionCall.arguments)
					.forEach { (argument, definition) ->
						assertType(argument, definition)
					}
			}

			is ArrayAccess -> {
				getType(expression)
			}

			is StructAccess -> {
				getType(expression)
			}

			is True -> {
			}

			is False -> {
			}

			is ArrayCreation -> {
				assertType(expression.expression, IntType)
			}

			is NullValue -> {
			}

			is StringValue -> {
				StringType(false)
			}

			is UnaryExpression -> assertType(expression.param, BooleanType)
		}
	}

	fun TypeContext.checkType(body: Parser.AST.Body): TypeContext {
		return body.statements.fold(this) { context, statement ->
			context.checkType(statement)

			if (statement is Parser.AST.Statement.Assignment.VariableAssignment &&
				statement.definesVariable
			) {
				val type =
					statement.type
						?: context.getType(
							statement.expression
						)
						?: typeError(
							"Received 'void' type in variable type defintion",
							statement.variable.line
						)
				context.copy(
					variableTypes = context.variableTypes + (statement.variable.src to type)
				)
			} else if (statement is FunctionDefinitionStatement) {
				context.copy(
					variableTypes = context.variableTypes + (statement.function.name.src to Parser.AST.Type.Nullable.FunctionType(
						arguments = statement.function.arguments.map { it.type },
						returnType = statement.function.returnType,
						canBeNull = false
					))
				)
			} else
				context
		}
	}

	fun checkContainsReturnType(statement: Parser.AST.Statement) {
		when (statement) {
			is Parser.AST.Statement.If -> {
				if (statement.elseBody == null || statement.ifBody == null)
					typeError(
						"If at end of function must be exhaustive!",
						tryFindingToken(statement).line
					)

				statement.elseBody.statements.last().let { checkContainsReturnType(it) }
				statement.ifBody.statements.last().let { checkContainsReturnType(it) }
			}

			is Parser.AST.Statement.Return -> {
			} // yay
			is Parser.AST.Statement.Asm -> println(
				"[warning] Received ASM instead of a return statement, can not verify code ${
					tryFindingToken(
						statement
					).line
				}"
			)

			else -> typeError(
				"Expected a return statement, but got $statement",
				tryFindingToken(statement).line
			)
		}
	}

	fun TypeContext.checkType(functionDefinition: Parser.AST.FunctionDefinition) {
		val bodyContext = this.copy(
			variableTypes = this.variableTypes + functionDefinition.arguments.map { it.name.src to it.type },
			functionReturnType = functionDefinition.returnType
		)
		bodyContext.checkType(functionDefinition.body)

		val lastStatement = functionDefinition.body.statements.lastOrNull()

		if (lastStatement == null) {
			if (functionDefinition.returnType != null)
				typeError(
					"Function '${functionDefinition.name.src}' needs to return a '${functionDefinition.returnType}', but is empty",
					tryFindingToken(functionDefinition).line
				)

			println("[warning] Received an empty function: ${functionDefinition.name}")
			return
		}

		checkContainsReturnType(lastStatement)
	}

	fun TypeContext.checkType(statement: Parser.AST.Statement) {
		when (statement) {
			is FunctionCallStatement -> checkType(statement.expression)
			is VariableAssignment -> {
				checkType(statement.expression)
				statement.type?.let {
					assertType(statement.expression, it)
				}
			}

			is AccessAssignment -> checkAssignmmentType(
				statement.access,
				statement.expression
			)

			is Loop -> {
				assertType(statement.condition, BooleanType)
				checkType(statement.body)
			}

			is Break -> { }

			is If -> {
				assertType(statement.condition, BooleanType)
				statement.ifBody?.let { checkType(it) }
				statement.elseBody?.let { checkType(it) }
			}

			is Return -> {
				if (statement.expression != null) checkType(statement.expression)
				if (functionReturnType != null) {
					if (statement.expression != null)
						assertType(statement.expression, functionReturnType)
					else
						typeError(
							"Function must return $functionReturnType",
							tryFindingToken(statement).line
						)
				}
			}

			is Asm -> {} // we can not check anything here realy
			is FunctionDefinitionStatement -> checkType(statement.function)
		}
	}

	fun checkType(topLevel: Parser.AST.TopLevel): TypeContext {
		val functionDefinitions = topLevel.functions
			.associateBy { it.name.src }
			.mapValues { func ->
				Parser.AST.Type.Nullable.FunctionType(
					arguments = func.value.arguments.map { it.type },
					returnType = func.value.returnType,
					canBeNull = false
				)
			}

		val structs = topLevel.structures
			.groupBy { it.name.src }
			.mapValues { (name, structures) ->
				structures.singleOrNull() ?: typeError(
					"Multiple Definitions for struct $name",
					tryFindingToken(structures.first()).line
				)
			}

		val mainContext = TypeContext(
			functionTypes = functionDefinitions + buildinFunctionTypes,
			variableTypes = buildInVariables,
			functionReturnType = null,
			structs = structs
		)

		val functionContext = mainContext.checkType(topLevel.main)

		topLevel.functions
			.forEach {
				functionContext.checkType(it)
			}
		return functionContext
	}
}
