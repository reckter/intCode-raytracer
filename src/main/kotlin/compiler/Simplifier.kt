package me.reckter.aoc.compiler

import me.reckter.aoc.compiler.Parser.AST
import me.reckter.aoc.compiler.Parser.AST.Body
import me.reckter.aoc.compiler.Parser.AST.Expression
import me.reckter.aoc.compiler.Parser.AST.Expression.Access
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
import me.reckter.aoc.compiler.Parser.AST.Statement.Assignment
import me.reckter.aoc.compiler.Parser.AST.Statement.Assignment.AccessAssignment
import me.reckter.aoc.compiler.Parser.AST.Statement.Assignment.VariableAssignment
import me.reckter.aoc.compiler.Parser.AST.Statement.Break
import me.reckter.aoc.compiler.Parser.AST.Statement.FunctionCallStatement
import me.reckter.aoc.compiler.Parser.AST.Statement.FunctionDefinitionStatement
import me.reckter.aoc.compiler.Parser.AST.Statement.If
import me.reckter.aoc.compiler.Parser.AST.Statement.Loop
import me.reckter.aoc.compiler.Parser.AST.Statement.Return
import me.reckter.aoc.compiler.Parser.AST.Type.Nullable.FunctionType
import me.reckter.aoc.compiler.Parser.AST.Type.Nullable.StringType
import me.reckter.aoc.compiler.Parser.AST.Type.Primitives.BooleanType
import me.reckter.aoc.compiler.Parser.AST.Type.Primitives.IntType
import me.reckter.aoc.compiler.Parser.AST.VariableDeclaration
import me.reckter.aoc.compiler.Parser.tryFindingToken
import me.reckter.aoc.compiler.Tokenizer.Context
import me.reckter.aoc.compiler.Tokenizer.Token
import me.reckter.aoc.compiler.Tokenizer.Token.ArithmeticAssignmentOperator.EqualAssignment
import me.reckter.aoc.compiler.Tokenizer.Token.ArithmeticOperator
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
import me.reckter.aoc.compiler.Tokenizer.Token.Identifier
import me.reckter.aoc.compiler.Tokenizer.Token.UnaryOperator.Not
import me.reckter.aoc.compiler.TypeChecker.getType

const val DEBUG_MESSAGE_MARKER = -29999
object Simplifier {

	private val isExtendableOperation = listOf(
		"_dividing",
		"_modulus",
		"_power"
	)

	private val buildins = mapOf(
		"_dividing" to """
            |fun _dividing(a: int, b: int): int {
            |   val ret = 0
            |   while(a > b | a == b) {
            |       ret = ret + 1
            |       a = a - b
            |   }
            |   return ret
            |}
            """.trimMargin(),
		"_modulus" to """
            |fun _modulus(a: int, b: int): int {
            |   return a - (a / b) * b
            |}
        """.trimMargin(),
		"_not" to """
            |fun _not(a: bool): bool {
            |    if(a == 0) {
            |        return 1
            |    }
            |    return 0
            |}
        """.trimMargin(),
		"_xor" to """
            |fun _xor(a: bool, b: bool): bool {
            |   return (a | b) & !(a & b)
            |}
        """.trimMargin(),
		"_power" to """
            |fun _power(base: int, exp: int): int {
            |   val x = base
            |   val y = 1
            |   if(exp % 2 == 1) {
            |       y = base
            |   }
            |   exp /= 2
            |   while(exp > 0) {
            |       x = x * x
            |       if(exp % 2 == 1) {
            |           if(y == 1) {
            |               y = x
            |           } else {
            |               y = x * y
            |           }
            |       }
            |       exp /= 2
            |   }
            |   return y
            |}
        """.trimMargin(),
		"Array" to """
            |fun Array(length: int): any[] {
            |   return _allocateHeap(-1, length)
            |}
        """.trimMargin(),
		"String" to """
            |fun String(length: int): string {
            |   return _allocateHeap(-2, length)
            |}
        """.trimMargin(),
		"_allocateHeap" to """
            |val __heapPointer:int = 0
			|val __allocations:int = 0
			|// we can't use the allocation, because this array doesnt yet exist lol
			|val __freeHeap: int[] = any(15000 + 2) 
			|__freeHeap[-2] = 1
			|__freeHeap[-1] = 1000
			|__freeHeap[0] = 15000 + 1500 // for 1500 places
			|__freeHeap[1] = 100000000
			|
            |fun _allocateHeap(type: int, length: int): any {
			|   val i = __heapPointer
			|   __allocations = __allocations + 1
			|   if(__allocations % 50 == 0) { // testing indicatsed 50 is fastest
			|       _cleanHeap()
			|   }
			|   if(__allocations > 200) {
			|       __allocations = 0
			|       _compactHeap()
			|   }
			|   
			|   val spaceNeeded = length + 2
			|   val lookedAt = 0
			|   // search for a exactly fitting spot
			|   while(i > -1 & lookedAt < 30) {
			|       lookedAt = lookedAt + 1
			|       if(__freeHeap[i] != 0 & __freeHeap[i + 1] == spaceNeeded) {
			|           val ret: any = __freeHeap[i] + 2
            |           ret[-2] = type
            |           ret[-1] = length
			|           val j = ret
			|           while(j < ret + length) {
			|              ret[j] = 0
			|              j = j + 1
			|           }
			|           
			|           __freeHeap[i] = 0
            |           return ret 
			|       }
			|       i = i - 2
			|   }
			|   // place it in a larger spot
			|   i = __heapPointer
			|   while(i > -1) {
			|       if(__freeHeap[i] != 0 & __freeHeap[i + 1] > spaceNeeded) {
			|           val ret: any = __freeHeap[i] + 2
            |           ret[-2] = type
            |           ret[-1] = length
			|           val j = ret
			|           while(j < ret + length) {
			|              ret[j] = 0
			|              j = j + 1
			|           }
			|           
			|           if(__freeHeap[i + 1] == spaceNeeded) {
			|               __freeHeap[i] = 0
			|           } else {
			|               __freeHeap[i] = __freeHeap[i] + spaceNeeded
			|               __freeHeap[i + 1] = __freeHeap[i + 1] - spaceNeeded
			|           }
            |           return ret 
			|       }
			|       i = i - 2
			|   }
			|   // we have no more free heap. HALT_AND_CATCH_FIRE
			|   i = 0
			|   debugOutput(-99002)
			|   //debugOutput(spaceNeeded)
			|   while(i < __heapPointer + 2) {
			|       debugOutput(__freeHeap[i])
			|       i = i + 1
			|   }
			|   output(-99001)
			|   asm: HLT
            |}
			|
			|
		""".trimMargin(),
		"_cleanHeap" to """
			|fun _cleanHeap() {
			|   val i = __heapPointer
			|   val minSize = 2 + (__heapPointer / 500)
			|   while(i > -1) {
			|       if(__freeHeap[i] == 0 | __freeHeap[i + 1] < minSize) {
			|           __freeHeap[i] = __freeHeap[__heapPointer]
			|           __freeHeap[__heapPointer] = 0
			|           __freeHeap[i + 1] = __freeHeap[__heapPointer + 1]
			|           __heapPointer = __heapPointer - 2
			|       }
			|       i = i - 2
			|   }
			|   return
			|}
        """.trimMargin(),
		"_compactHeap" to """
			|val _lastCompactPoint = 0
			|fun _compactHeap() {
			|   val i = __heapPointer
			|   val min = clamp(_lastCompactPoint, -1, __heapPointer)
			|   val nMin = __heapPointer
			|   
			|   while(i > min) {
			|       val j = i
			|       while(j > min - 20) {
			|       
			|           if(__freeHeap[j] == __freeHeap[i] + __freeHeap[i + 1]) {
			|               // j is right after i
			|               __freeHeap[j] = __freeHeap[i]
			|               __freeHeap[j + 1] += __freeHeap[i + 1]
			|               __freeHeap[i] = 0
			|               
			|               if(nMin < j) {
			|                   nMin = j
			|               }
			|               break
			|           }
			|           
			|           if(__freeHeap[j] + __freeHeap[j + 1] == __freeHeap[i]) {
			|               // i is right after j
			|               __freeHeap[j + 1] += __freeHeap[i + 1] 
			|               __freeHeap[i] = 0
			|               
			|               if(nMin < j) {
			|                   nMin = j
			|               }
			|               break
			|           }
			|           
			|           j = j - 2
			|       }
			|       i = i - 2
			|   }
			|   _lastCompactPoint = nMin - 20
			|   return
			|}
        """.trimMargin(),
		"free" to """
            |fun free(it: any): any {
			|   val i = 0
			|   val max = __freeHeap[-1]
			|   while(i < max) {
			|       if(__freeHeap[i] == 0) {
			|           if(i > __heapPointer) {
			|               __heapPointer = i
			|           }
			|           __freeHeap[i] = it - 2
			|           __freeHeap[i + 1] = it[-1] + 2
			|           return
			|       }
			|       i = i + 2
			|   }          
			|   return 
            |}
        """.trimMargin(),
		"lengthOfArray" to """
            |fun lengthOfArray(array: any[]) :int {
            |   return array[-1]
            |}
        """.trimMargin(),
		"print" to """
            |fun print(str: string) {
            |   val length: int = str[-1]
            |   val i = 0
            |   while (i < length) {
            |       output(int(str[i]))
            |       i += 1
            |   } 
            |   return
            |}
        """.trimMargin(),
		"concatStrings" to """
            |fun concatStrings(first: string, second:string) {
            |   val length: int = first[-1] + second[-1]
            |   val ret : string = new String(length)
            |   val i = 0
            |   while (i < first[-1]) {
            |       ret[i] = first[i]
            |       i = i + 1
            |   } 
            |   i = 0
            |   while (i < second[-1]) {
            |       ret[i + first[-1]] = second[i]
            |       i = i + 1
            |   } 
            |   return ret
            |}
        """.trimMargin(),
		"stringEquality" to """
            |fun stringEquality(first: string, second:string):bool {
            |   // -2 also checks length and type
            |   val i = -2
            |   while (i < first[-1]) {
            |       if (first[i] == second[i]) {
            |           i = i + 1
            |       } else {
            |           return false
            |       }
            |   } 
            |   return true
            |}
        """.trimMargin(),
		"_copy" to """
			|fun _copy(from: any, to: any) {
			|   val length = from[-1]
			|   val i = 0
			|   while (i < length) {
			|       to[i] = from[i]
			|       i += 1
			|   }
			|   return
			|}
		""".trimMargin(),
		"debugOutput" to """
			|fun debugOutput(a: int) {
			|   output($DEBUG_MESSAGE_MARKER)
			|   output(2)
			|   output(a)
			|   output($DEBUG_MESSAGE_MARKER)
			|   return
			|}
		""".trimMargin()
	)

	private fun SimplifyContext.createStructConstructor(
		struct: AST.Structure,
		typeMarker: Int
	): AST.FunctionDefinition {
		val code = """
            |fun ${struct.name.src}(${struct.fields.joinToString(", ") { "${it.name.src}: ${it.type}" }}): ${struct.name.src} {
            |   val ret: ${struct.name.src} = _allocateHeap($typeMarker, ${struct.fields.size})
            |   ${struct.fields.joinToString("\n") { "ret.${it.name.src} = ${it.name.src}" }}
            |   return ret
            |}
        """.trimMargin()

		val tokens = Tokenizer.tokenize(code)

		val parse = Parser.parse(tokens).functions.single()

		return simplify(parse)
	}

	data class VariableAccessInformation(
		val captured: List<String> = emptyList(),
		val all: List<String> = emptyList(),
		val defined: List<String> = emptyList(),
	) {
		fun addAccess(access: String) =
			if (access in defined) this.copy(all = (all + access).distinct()) else this.copy(
				captured = (captured + access).distinct(),
				all = (all + access).distinct()
			)
	}

	fun getVariableAccessInformation(
		statement: Access,
		variableAccessInformation: VariableAccessInformation = VariableAccessInformation()
	): VariableAccessInformation {
		return when (statement) {
			is ArrayAccess -> getVariableAccessInformation(
				statement.expression,
				variableAccessInformation
			).let { getVariableAccessInformation(statement.identifier, it) }

			is StructAccess -> getVariableAccessInformation(statement.base, variableAccessInformation)
			is Variable -> variableAccessInformation.addAccess(statement.identifier.src)
		}
	}

	fun getVariableAccessInformation(
		statement: Expression,
		variableAccessInformation: VariableAccessInformation = VariableAccessInformation()
	): VariableAccessInformation {
		return when (statement) {
			is Access -> getVariableAccessInformation(statement, variableAccessInformation)
			is ArrayCreation -> getVariableAccessInformation(statement.expression, variableAccessInformation)
			is False -> variableAccessInformation
			is FunctionCallExpression -> statement.arguments.fold(variableAccessInformation) { info, arg ->
				getVariableAccessInformation(
					arg,
					info
				)
			}

			is NullValue -> variableAccessInformation
			is Number -> variableAccessInformation
			is OperationExpression -> getVariableAccessInformation(
				statement.secondParam,
				getVariableAccessInformation(statement.firstParam, variableAccessInformation)
			)

			is StringValue -> variableAccessInformation
			is True -> variableAccessInformation
			is UnaryExpression -> getVariableAccessInformation(statement.param, variableAccessInformation)
		}
	}

	fun getVariableAccessInformation(
		statement: FunctionDefinition,
		variableAccessInformation: VariableAccessInformation = VariableAccessInformation(defined = statement.arguments.map { it.name.src })
	): VariableAccessInformation {
		return getVariableAccessInformation(statement.body, variableAccessInformation)
	}

	fun getVariableAccessInformation(
		statement: Body,
		variableAccessInformation: VariableAccessInformation = VariableAccessInformation()
	): VariableAccessInformation {
		return statement.statements
			.fold(variableAccessInformation) { information, statement ->
				when (statement) {
					is Asm -> information
					is AccessAssignment -> getVariableAccessInformation(
						statement.expression,
						getVariableAccessInformation(statement.access, information)
					)

					is VariableAssignment -> if (statement.definesVariable) {
						getVariableAccessInformation(
							statement.expression,
							information.copy(
								defined = information.defined + statement.variable.src,
								all = information.all + statement.variable.src
							)
						)
					} else {
						getVariableAccessInformation(statement.expression, information)
					}

					is FunctionCallStatement -> getVariableAccessInformation(
						statement.expression,
						information
					)

					is FunctionDefinitionStatement -> {
						val arguments = statement.function.arguments.map { it.name.src }
						val ret = getVariableAccessInformation(
							statement.function.body,
							information.copy(
								defined = information.defined + arguments
							)
						)

						ret.copy(defined = information.defined)
					}

					is If -> {
						val conditionVariable =
							getVariableAccessInformation(statement.condition, information)
						val ifVariables =
							statement.ifBody?.let { getVariableAccessInformation(it, information) }
						val elseVariable =
							statement.elseBody?.let { getVariableAccessInformation(it, information) }

						information.copy(
							captured = (conditionVariable.captured + ifVariables?.captured.orEmpty() + elseVariable?.captured.orEmpty()).distinct(),
							all = (conditionVariable.all + ifVariables?.all.orEmpty() + elseVariable?.all.orEmpty()).distinct(),
							defined = (conditionVariable.defined + ifVariables?.defined.orEmpty() + elseVariable?.defined.orEmpty()).distinct()
						)
					}

					is Loop -> {
						val conditionVariable =
							getVariableAccessInformation(statement.condition, information)
						val loopVariables = getVariableAccessInformation(statement.body, information)

						information.copy(
							captured = (conditionVariable.captured + loopVariables.captured).distinct(),
							all = (conditionVariable.all + loopVariables.all).distinct(),
							defined = (conditionVariable.defined + loopVariables.defined).distinct()
						)
					}

					is Break -> information

					is Return -> statement.expression?.let {
						getVariableAccessInformation(
							it,
							information
						)
					} ?: information
				}
			}
	}

	private fun SimplifyContext.getCapturedVariables(function: FunctionDefinitionStatement): List<VariableDeclaration> {
		val variableInformation = getVariableAccessInformation(
			function.function.body,
			VariableAccessInformation(
				defined = function.function.arguments.map { it.name.src }
			)
		)

		return variableInformation.captured
			.sorted()
			.map {
				VariableDeclaration(
					name = Identifier(it, Context(0, it)),
					type = typeContext.getType(Variable(Identifier(it, Context(0, it))))
						?: error("could not find type for variable ${it}")
				)
			}
	}

	private fun SimplifyContext.createClosureCapture(
		function: FunctionDefinitionStatement,
	): Pair<AST.TopLevel, VariableAssignment> {
		val closureCapturedVariables: List<VariableDeclaration> = getCapturedVariables(function)

		val generatorName = "$prefix$${function.function.name.src}\$generator"
		val staticFunctionName = "$prefix$${function.function.name.src}"
		val calleeName = "$prefix$${function.function.name.src}\$callee"

		val functionType =
			"(${function.function.arguments.joinToString(", ") { it.type.toString() }}) -> ${function.function.returnType}"

		val code = """
			|
			|${
			function.function.copy(
				name = Identifier(staticFunctionName, function.function.name.line),
				arguments = function.function.arguments + closureCapturedVariables
			)
		}
			|  
			|  
			|fun $calleeName(${function.function.arguments.joinToString(", ") { "${it.name.src}: ${it.type}" }}) {
			|   ${
			closureCapturedVariables.joinToString("\n") { "val ${it.name.src}: ${it.type} = 0" }
		}
			|   return $staticFunctionName(${function.function.arguments.joinToString(", ") { it.name.src }}, ${
			closureCapturedVariables.joinToString(", ") { it.name.src }
		})
			|}
			|
			|fun $generatorName(${closureCapturedVariables.joinToString(", ") { "${it.name.src}: ${it.type}" }}): $functionType {
			|   
			|  val call = _allocateHeap(3, $calleeName[-1])
			|  
			|  _copy($calleeName, call)
			|  ${
			closureCapturedVariables.mapIndexed { index, it ->
				"call[${
					// 2 offset for the MBP call, then every variable assignment needs the 2nd ints changed and is 4 ints long
					2 + 1 + index * 4
				}] = ${it.name.src}"
			}
				.joinToString("\n")
		}
			|  
			|  return call
			|}
		""".trimMargin()

		val tokens = Tokenizer.tokenize(code)

		val parse = Parser.parse(tokens)

		val simple = this.copy(prefix = "$prefix$${function.function.name.src}", extraFunctions = mutableListOf())
			.simplify(parse)

		return simple to VariableAssignment(
			definesVariable = true,
			type = FunctionType(
				arguments = function.function.arguments.map { it.type },
				returnType = function.function.returnType,
				canBeNull = false
			),
			variable = function.function.name,


			assignmentOperator = EqualAssignment(function.function.name.line),
			expression = FunctionCallExpression(
				Variable(Identifier(generatorName, line = function.function.name.line)),
				closureCapturedVariables.map { Variable(it.name) }
			)
		)
	}

	private val buildinFunctionReplacements =
		mapOf<String, SimplifyContext.(functionCall: AST.Expression.FunctionCallExpression) -> Pair<List<AST.Statement>, AST.Expression>>(
			"int" to { call -> simplify(call.arguments.first()) },
			"bool" to { call -> simplify(call.arguments.first()) },
			"any" to { call -> simplify(call.arguments.first()) },
		)

	data class SimplifyContext(
		val tmpsUsed: MutableSet<Int> = mutableSetOf(),
		val usedBuildIns: MutableSet<String> = mutableSetOf(),
		val extraFunctions: MutableList<FunctionDefinition> = mutableListOf(),
		val buildInsProvided: Set<String> = emptySet(),
		val extendedInstructionSet: Boolean,
		val typeContext: TypeChecker.TypeContext,
		val addTracing: Boolean,
		val prefix: String = "root"
	) {
		fun getTmpIdentifier(context: Tokenizer.Context): Token.Identifier {
			val tmp = (0..(tmpsUsed.maxOrNull() ?: 0) + 1)
				.first { it !in tmpsUsed }

			tmpsUsed.add(tmp)
			return Token.Identifier("${prefix}_tmp_$tmp", context)
		}

		fun releaseTmp(identifer: Token.Identifier) {
			val tmp = identifer.src.removePrefix("tmp_").toIntOrNull() ?: return
			tmpsUsed.remove(tmp)
		}
	}

	fun SimplifyContext.injectAssignment(chain: Pair<List<AST.Statement>, AST.Expression>): Pair<List<AST.Statement>, AST.Expression> {
		val tmp = getTmpIdentifier(tryFindingToken(chain.second).line)
		val assignment = AST.Statement.Assignment.VariableAssignment(
			definesVariable = true,
			variable = tmp,
			expression = chain.second,
			type = TypeChecker.getType(
				chain.second,
				typeContext.copy(
					functionTypes = typeContext.functionTypes + extraFunctions.map {
						it.name.src to FunctionType(
							arguments = it.arguments.map { it.type },
							returnType = it.returnType,
							canBeNull = false
						)
					},
					variableTypes = typeContext.variableTypes + chain.first
						.filterIsInstance<AST.Statement.Assignment.VariableAssignment>()
						.map { it.variable.src to (it.type ?: AST.Type.AnyType) })
			),
			assignmentOperator = Token.ArithmeticAssignmentOperator.EqualAssignment(tmp.line)
		)

		return chain.first + assignment to AST.Expression.Access.Variable(tmp)
	}

	fun SimplifyContext.release(
		expression: AST.Expression
	) = (expression as? AST.Expression.Access.Variable)?.let { releaseTmp(it.identifier) }

	fun SimplifyContext.simplify(
		expression: AST.Expression.UnaryExpression,
		injectTmp: Boolean = false
	): Pair<List<AST.Statement>, AST.Expression> {

		val inner = this.simplify(expression.param, true)
		release(inner.second)

		val ret = (inner.first to expression.copy(param = inner.second))
			.let { (pre, it) ->
				when (it.operation) {
					is Not -> {
						pollyfillExtension(pre, it, "_not")
					}
				}
			}
			.let {
				if (injectTmp)
					injectAssignment(it)
				else
					it
			}
		return ret
	}

	fun SimplifyContext.simplify(
		expression: AST.Expression.OperationExpression,
		injectTmp: Boolean = false
	): Pair<List<AST.Statement>, AST.Expression> {
		val first = this.simplify(expression.firstParam, true)
		val second = this.simplify(expression.secondParam, true)

		var needsTmpInjection = injectTmp
		val newExpression = expression.copy(
			firstParam = first.second,
			secondParam = second.second
		)
		release(first.second)
		release(second.second)

		val ret = ((first.first + second.first) to newExpression)
			.let { (pre, it) ->
				when (it.operation) {
					is GreaterThen ->
						pre to it.copy(
							operation = SmallerThen(it.operation.line),
							firstParam = it.secondParam,
							secondParam = it.firstParam
						)

					is Plus -> {
						if (getType(
								it.firstParam,
								typeContext.copy(
									variableTypes = typeContext.variableTypes + pre.filterIsInstance<VariableAssignment>()
										.mapNotNull { it.type?.let { type -> it.variable.src to type } }
								)
							) is StringType
						) {
							pollyfillExtension(pre, it, "concatStrings")
						} else
							pre to it
					}

					is Times -> pre to it
					is Minus -> {
						if (it.secondParam is Number) {
							pre to it.copy(
								operation = Plus(it.operation.line),
								secondParam = it.secondParam.let { param ->
									param.copy(
										number = Token.Number(
											"${-param.number.src.toInt()}",
											param.number.line
										)
									)
								}
							)
						} else {
							val tmp = getTmpIdentifier(it.operation.line)
							val flipOpperation = VariableAssignment(
								definesVariable = true,
								variable = tmp,
								expression = OperationExpression(
									operation = Times(it.operation.line),
									firstParam = it.secondParam,
									secondParam = Number(
										Token.Number(
											"-1",
											it.operation.line
										)
									)
								),
								type = IntType, // this is always an int
								assignmentOperator = EqualAssignment(
									it.operation.line
								)
							)
							releaseTmp(tmp)

							pre + flipOpperation to it.copy(
								operation = Plus(it.operation.line),
								secondParam = Variable(tmp)
							)
						}
					}

					is Dividing -> {
						pollyfillExtension(pre, it, "_dividing")
					}

					// implement shortcutting here!
					is And -> {
						if (second.first.isEmpty()) {
							// no shortcircuiting needed, second expression is trivial
							pre to it
						} else {
							needsTmpInjection = false
							val withShortcut = first.first +
								listOf(
									VariableAssignment(
										definesVariable = true,
										variable = (second.second as? Variable)?.identifier ?: error("Expected Variable access for shurtcutting"),
										type = BooleanType,
										assignmentOperator = EqualAssignment(it.operation.line),
										expression = False(Token.False(it.operation.line))
									),
									Statement.If(
										condition = first.second,
										ifBody = Body(
											statements =
												second.first
													.dropLast(1) +
													(second.first.last() as VariableAssignment).copy(
														definesVariable = false
													)
										),
										elseBody = null
									)
								)
							withShortcut to second.second
						}
					}

					is Or -> pre to it
					is Xor -> {
						pollyfillExtension(pre, it, "_xor")
					}

					is EqualComparison -> {
						if (getType(
								it.firstParam,
								typeContext.copy(
									variableTypes = typeContext.variableTypes + pre.filterIsInstance<VariableAssignment>()
										.mapNotNull { it.type?.let { type -> it.variable.src to type } }
								)
							) is StringType
						) {
							pollyfillExtension(pre, it, "stringEquality")
						} else
							pre to it
					}

					is NotEqualComparison -> {
						val equalComparison = if (getType(
								it.firstParam,
								typeContext.copy(
									variableTypes = typeContext.variableTypes + pre.filterIsInstance<VariableAssignment>()
										.mapNotNull { it.type?.let { type -> it.variable.src to type } }
								)
							) is StringType
						) {
							pollyfillExtension(pre, it, "stringEquality")
						} else {
							pre to it.copy(operation = EqualComparison(it.operation.line))
						}

						// create a new type context where the equal expression is correctly included
						val variable = this.copy(
							typeContext = typeContext.copy(
								variableTypes = typeContext.variableTypes + pre.filterIsInstance<VariableAssignment>()
									.mapNotNull { it.type?.let { type -> it.variable.src to type } }
							)).simplify(equalComparison.second, true)

						release(variable.second)

						pollyfillExtension(
							pre + variable.first,
							UnaryExpression(
								operation = Not(it.operation.line),
								param = variable.second
							),
							"_not"
						)
					}

					is SmallerThen -> pre to it
					is Modulus -> {
						pollyfillExtension(pre, it, "_modulus")
					}

					is Power -> {
						pollyfillExtension(pre, it, "_power")
					}

				}
			}.let {
				if (needsTmpInjection)
					injectAssignment(it)
				else
					it
			}
		return ret
	}

	private fun SimplifyContext.pollyfillExtension(
		pre: List<AST.Statement>,
		it: AST.Expression.UnaryExpression,
		buildin: String
	): Pair<List<AST.Statement>, AST.Expression> {
		return if (extendedInstructionSet && isExtendableOperation.contains(buildin)) {
			pre to it
		} else {
			usedBuildIns.add(buildin)
			pre to AST.Expression.FunctionCallExpression(
				function = AST.Expression.Access.Variable(
					Token.Identifier(
						buildin,
						it.operation.line
					)
				),
				arguments = listOf(
					it.param,
				)
			)
		}
	}

	private fun SimplifyContext.pollyfillExtension(
		pre: List<AST.Statement>,
		it: AST.Expression.OperationExpression,
		buildin: String
	): Pair<List<AST.Statement>, AST.Expression> {
		return if (extendedInstructionSet && isExtendableOperation.contains(buildin)) {
			pre to it
		} else {
			usedBuildIns.add(buildin)
			pre to AST.Expression.FunctionCallExpression(
				function = AST.Expression.Access.Variable(
					Token.Identifier(
						buildin,
						it.operation.line
					)
				),
				arguments = listOf(
					it.firstParam,
					it.secondParam
				)
			)
		}
	}

	fun SimplifyContext.simplify(
		access: AST.Expression.Access,
	): Pair<List<AST.Statement>, AST.Expression.Access> {
		return when (access) {
			is AST.Expression.Access.Variable -> emptyList<AST.Statement>() to access
			is AST.Expression.Access.StructAccess -> {
				val (preBase, base) = simplify(access.base)
				preBase to access.copy(
					base = base
				)
			}

			is AST.Expression.Access.ArrayAccess -> {
				val simplified = simplify(access.expression, true)

				(
					simplified.first to access.copy(
						expression = simplified.second
					)
					)
			}
		}
	}

	fun SimplifyContext.simplify(
		expression: AST.Expression,
		injectTmp: Boolean = false
	): Pair<List<AST.Statement>, AST.Expression> {
		return when (expression) {
			is Number -> emptyList<Statement>() to expression
			is OperationExpression -> simplify(expression, injectTmp)
			is FunctionCallExpression -> {
				val buildIn = (expression.function as? Variable)
					?.let { buildinFunctionReplacements[it.identifier.src] }
				if (buildIn != null) {
					return buildIn(expression)
						.let {
							if (injectTmp)
								injectAssignment(it)
							else
								it
						}
				}

				val simplified = expression.arguments
					.map { this.simplify(it, true) }

				simplified
					.map { it.second }
					.mapNotNull { it as? Variable }
					.forEach { releaseTmp(it.identifier) }

				buildins
					.filter { it.key == (expression.function as? Variable)?.identifier?.src }
					.forEach { usedBuildIns.add(it.key) }

				val newExpression = expression.copy(
					arguments = simplified.map { it.second }
				)

				(simplified.flatMap { it.first } to newExpression)
					.let {
						if (injectTmp)
							injectAssignment(it)
						else
							it
					}
			}

			is Access -> simplify(expression)
			is True -> emptyList<Statement>() to expression
			is False -> emptyList<Statement>() to expression
			is ArrayCreation -> {
				FunctionCallExpression(
					function = Variable(
						Identifier(
							"Array",
							tryFindingToken(expression.expression).line
						)
					),
					arguments = listOf(expression.expression)
				)
					.let {
						simplify(it, injectTmp)
					}
			}

			is NullValue -> emptyList<Statement>() to expression
			is StringValue -> emptyList<Statement>() to expression
			is UnaryExpression -> simplify(expression, injectTmp)
		}
	}

	fun SimplifyContext.simplify(body: AST.Body): AST.Body {
		return body.copy(
			statements = body.statements.runningFold(typeContext to emptyList<AST.Statement>()) { (type), it ->
				val statements = this.copy(typeContext = type).simplify(it)
				val last = statements.last()
				val newTypeContext =
					if (last is AST.Statement.Assignment.VariableAssignment && last.definesVariable) {
						val name = last.variable.src
						type.copy(
							variableTypes = type.variableTypes + (name to (last.type
								?: getType(last.expression, type)!!))
						)
					} else type

				newTypeContext to statements
			}
				.flatMap { it.second }
		)
	}

	fun AST.Statement.Assignment.copyWithExtractedOperation(operation: Token.ArithmeticOperator): AST.Statement.Assignment {
		return when (this) {
			is AST.Statement.Assignment.VariableAssignment -> this.copy(
				assignmentOperator = Token.ArithmeticAssignmentOperator.EqualAssignment(
					this.assignmentOperator.line
				),
				expression = AST.Expression.OperationExpression(
					operation = operation,
					firstParam = AST.Expression.Access.Variable(this.variable),
					secondParam = this.expression
				)
			)

			is AST.Statement.Assignment.AccessAssignment -> this.copy(
				assignmentOperator = Token.ArithmeticAssignmentOperator.EqualAssignment(
					this.assignmentOperator.line
				),
				expression = AST.Expression.OperationExpression(
					operation = operation,
					firstParam = this.access,
					secondParam = this.expression
				)
			)
		}
	}

	fun AST.Statement.Assignment.extractAssignOperator(): AST.Statement.Assignment {
		return when (this.assignmentOperator) {
			is Token.ArithmeticAssignmentOperator.EqualAssignment -> this
			is Token.ArithmeticAssignmentOperator.PlusAssignment -> this.copyWithExtractedOperation(
				Token.ArithmeticOperator.Plus(this.assignmentOperator.line)
			)

			is Token.ArithmeticAssignmentOperator.TimesAssignment -> this.copyWithExtractedOperation(
				Token.ArithmeticOperator.Times(this.assignmentOperator.line)
			)

			is Token.ArithmeticAssignmentOperator.MinusAssignment -> this.copyWithExtractedOperation(
				Token.ArithmeticOperator.Minus(this.assignmentOperator.line)
			)

			is Token.ArithmeticAssignmentOperator.DividingAssignment -> this.copyWithExtractedOperation(
				Token.ArithmeticOperator.Dividing(this.assignmentOperator.line)
			)

			is Token.ArithmeticAssignmentOperator.ModulusAssignment -> this.copyWithExtractedOperation(
				Token.ArithmeticOperator.Modulus(this.assignmentOperator.line)
			)

			is Token.ArithmeticAssignmentOperator.AndAssignment -> this.copyWithExtractedOperation(
				Token.ArithmeticOperator.And(this.assignmentOperator.line)
			)

			is Token.ArithmeticAssignmentOperator.OrAssignment -> this.copyWithExtractedOperation(
				Token.ArithmeticOperator.Or(this.assignmentOperator.line)
			)

			is Token.ArithmeticAssignmentOperator.PowerAssignment -> this.copyWithExtractedOperation(
				Token.ArithmeticOperator.Power(this.assignmentOperator.line)
			)
		}
	}

	fun SimplifyContext.simplify(statement: AST.Statement.Assignment): List<AST.Statement> {
		return when (val equalStatement = statement.extractAssignOperator()) {
			is AST.Statement.Assignment.VariableAssignment -> {
				this
					.simplify(equalStatement.expression)
					.let { (statements, expression) ->
						statements + equalStatement.copy(expression = expression)
					}
			}

			is AST.Statement.Assignment.AccessAssignment -> {
				val accessSimplified = this.simplify(equalStatement.access)

				val expressionSimplified = this.simplify(equalStatement.expression)

				val newAssignment = equalStatement.copy(
					access = accessSimplified.second,
					expression = expressionSimplified.second
				)

				release(accessSimplified.second)
				release(expressionSimplified.second)

				expressionSimplified.first + accessSimplified.first + newAssignment
			}
		}
	}

	fun SimplifyContext.simplify(statement: FunctionDefinitionStatement): List<AST.Statement> {
		val (topLevel, call) = createClosureCapture(statement)

		this.extraFunctions.addAll(
			topLevel.functions
				.filter { it.name.src !in typeContext.functionTypes }
				.filter { it.name.src !in buildins }
		)
		return listOf(call)
	}

	fun SimplifyContext.simplify(statement: AST.Statement): List<AST.Statement> {
		return when (statement) {
			is Asm -> listOf(statement)
			is FunctionCallStatement -> this.simplify(statement.expression)
				.let { (statements, functionCall) ->
					if (functionCall !is FunctionCallExpression) Tokenizer.compilerError(
						"Did not receive function Call Expression where neccessary, got $functionCall",
						tryFindingToken(statement).line

					)
					statements + statement.copy(functionCall)
				}

			is Assignment -> this.simplify(statement)
			is Loop -> {
				val (preStatements, condition) = this.simplify(statement.condition, true)

				release(condition)
				// TODO this is not as space performant. we basicaly have the condition logic twice
				preStatements + statement.copy(
					condition = condition,
					body = this.simplify(
						statement.body.copy(
							statements = statement.body.statements + preStatements
						)
					)
				)
			}

			is Break -> listOf(statement)

			is If -> {
				val (preStatements, condition) = this.simplify(statement.condition, true)

				val conditionAssignment =
					if (condition is ArithmeticOperator || condition is FunctionCallExpression) {
						val tmp = getTmpIdentifier(tryFindingToken(statement.condition).line)
						releaseTmp(tmp)
						VariableAssignment(
							definesVariable = true,
							variable = tmp,
							expression = condition,
							type = BooleanType, // TODO should probably be a boolean?
							assignmentOperator = EqualAssignment(
								tmp.line
							)
						)
					} else null

				(
					preStatements + conditionAssignment + statement.copy(
						condition = conditionAssignment?.variable?.let {
							Variable(
								it
							)
						}
							?: condition,
						ifBody = statement.ifBody?.let { this.simplify(it) },
						elseBody = statement.elseBody?.let { this.simplify(it) }
					)
					)
					.filterNotNull()
			}

			is Return -> {
				if (statement.expression != null) {
					val (statements, expression) = this.simplify(statement.expression, true)

					statements + statement.copy(expression = expression)
				} else {
					listOf(statement)
				}
			}

			is FunctionDefinitionStatement -> this.simplify(statement)
		}
	}

	fun SimplifyContext.simplify(function: AST.FunctionDefinition): AST.FunctionDefinition {
		val bodyTypeContext = typeContext.copy(
			variableTypes = typeContext.variableTypes + function.arguments.map { it.name.src to it.type },
			functionReturnType = function.returnType
		)

		return function.copy(
			body = this.copy(typeContext = bodyTypeContext, prefix = function.name.src).simplify(function.body)
		)
	}

	fun SimplifyContext.simplify(main: AST.TopLevel): AST.TopLevel {

		val simplifiedMain = main.copy(
			main = this.simplify(main.main)
		)

		val simplified = simplifiedMain.copy(
			functions = main.functions.map {
				this.copy(
					typeContext = typeContext.copy(
						functionTypes = typeContext.functionTypes + main.functions.map {
							it.name.src to FunctionType(
								arguments = it.arguments.map { it.type },
								returnType = it.returnType,
								canBeNull = false
							)
						},
						variableTypes = typeContext.variableTypes + simplifiedMain.main.statements.filterIsInstance<AST.Statement.Assignment.VariableAssignment>()
							.mapNotNull { it.type?.let { type -> it.variable.src to type } }
					)

				)
					.simplify(it)
			}
		)

		val structsConstructor = main.structures
			.mapIndexed { index, it -> createStructConstructor(it, index) }

		val buildins = (usedBuildIns - buildInsProvided)
			.map { buildins[it] ?: error("could not find buildin $it") }
			.joinToString("\n")
			.takeIf { it != "" }
			?.let {
				val tokens = Tokenizer.tokenize(it)
				val ast = Parser.parse(tokens)
				this.copy(
					usedBuildIns = mutableSetOf(),
					buildInsProvided = this.usedBuildIns,
					extraFunctions = mutableListOf()
				)
					.simplify(ast)
			}

		return simplified.copy(
			main = simplified.main.copy(
				statements = buildins?.main?.statements.orEmpty() + simplified.main.statements
			),
			functions = simplified.functions + buildins?.functions.orEmpty() + structsConstructor + this.extraFunctions
		)
	}

	fun simplify(
		ast: AST.TopLevel,
		typeContext: TypeChecker.TypeContext,
		extendedInstructionSet: Boolean = true,
		tracing: Boolean = false
	): AST.TopLevel {
		val context =
			SimplifyContext(
				extendedInstructionSet = extendedInstructionSet,
				addTracing = true,
				typeContext = typeContext
			)

		return context.simplify(ast)
	}
}
