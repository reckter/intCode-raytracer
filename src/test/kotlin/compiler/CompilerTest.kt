package me.reckter.aoc.compiler

import me.reckter.aoc.intcode.speed.runProgram
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.math.BigInteger
import java.util.ArrayDeque
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.fail
import kotlin.time.ExperimentalTime
import kotlin.time.measureTime

class CompilerTest {
	@Test
	fun completePlayground() {
		val input = """
            |fun times(a, b): int {
            |   return a * 2 + b
            |}
            |
            |output(times(input(), 5))
        """.trimMargin()

		val intCode = Compiler.compile(input)

		val output = intCode.runProgram(ArrayDeque(listOf(7)))

		assertEquals(
			expected = 19,
			actual = output.output.single().toInt(),
			message = "should have received the correct output"
		)
	}

	@Test
	fun `should compile if statements`() {

		val input = """
            |if(input() == 1) {
            |   output(-1)
            |} else {
            |   output(-2)
            |}
        """.trimMargin()

		val intCode = Compiler.compile(input)

		val output = intCode.runProgram(ArrayDeque(listOf(1)))

		assertEquals(
			expected = -1,
			actual = output.output.single().toInt(),
			message = "should have received the correct output"
		)

		val output0 = intCode.runProgram(ArrayDeque(listOf(0)))

		assertEquals(
			expected = -2,
			actual = output0.output.single().toInt(),
			message = "should have received the correct output"
		)
	}

	@Test
	fun `should compute recursive fibonacci`() {
		val input = """
            |fun fib(n): int {
            |   if(n < 2) {
            |       return n
            |   }
            |   return fib(n - 1) + fib(n - 2)
            |}
            |output(fib(input()))
        """.trimMargin()

		val intCode = Compiler.compile(input)
		val output = intCode.runProgram(ArrayDeque(listOf(5)))


		assertEquals(
			expected = 5,
			actual = output.output.single().toInt(),
			message = "should have received the correct output"
		)

		val output0 = intCode.runProgram(ArrayDeque(listOf(12)))

		assertEquals(
			expected = 144,
			actual = output0.output.single().toInt(),
			message = "should have received the correct output"
		)
	}

	@Test
	fun `should compile while loops correctly`() {
		val input = """
            |fun fib(n): int {
            |   val a = 1
            |   val b = 1
            |   val i = 1
            |   while(i < n) {
            |       val c = a + b
            |       a = b
            |       b = c
            |       i = i + 1
            |   }
            |   return a
            |}
            |output(fib(input()))
        """.trimMargin()

		val intCode = Compiler.compile(input)

		val output = intCode.runProgram(ArrayDeque(listOf(5)))

		assertEquals(
			expected = 5,
			actual = output.output.single().toInt(),
			message = "should have received the correct output"
		)

		val output0 = intCode.runProgram(ArrayDeque(listOf(12)))

		assertEquals(
			expected = 144,
			actual = output0.output.single().toInt(),
			message = "should have received the correct output"
		)
	}

	@Test
	fun `should compile complex expressions correctly`() {
		val input = """
            |output(int(input() * 5 > 10 & input() - 5  == 6))
        """.trimMargin()

		val intCode = Compiler.compile(input)

		val output = intCode.runProgram(ArrayDeque(listOf(3, 11)))

		assertEquals(
			expected = 1,
			actual = output.output.single().toInt(),
			message = "should have received the correct output"
		)

		val output0 = intCode.runProgram(ArrayDeque(listOf(2, 3)))

		assertEquals(
			expected = 0,
			actual = output0.output.single().toInt(),
			message = "should have received the correct output"
		)
	}

	@Test
	fun `should divide correctly`() {
		val input = """
            |fun div(a, b): int {
            |   val ret = 0
            |   while(a > b | a == b) {
            |       ret = ret + 1
            |       a = a - b
            |   }
            |   return ret
            |}
            |output(div(input(), input()))
        """.trimMargin()

		val intCode = Compiler.compile(input)

		val output = intCode.runProgram(ArrayDeque(listOf(20, 3)))

		assertEquals(
			expected = 6,
			actual = output.output.single().toInt(),
			message = "should have received the correct output"
		)

		val output0 = intCode.runProgram(ArrayDeque(listOf(57, 4)))

		assertEquals(
			expected = 14,
			actual = output0.output.single().toInt(),
			message = "should have received the correct output"
		)
	}

	@Test
	fun `building should divide correctly`() {
		val input = """
            |output(input() / input())
        """.trimMargin()

		val intCode = Compiler.compile(input)

		val output = intCode.runProgram(ArrayDeque(listOf(20, 3)))

		assertEquals(
			expected = 6,
			actual = output.output.single().toInt(),
			message = "should have received the correct output"
		)

		val output0 = intCode.runProgram(ArrayDeque(listOf(57, 4)))

		assertEquals(
			expected = 14,
			actual = output0.output.single().toInt(),
			message = "should have received the correct output"
		)
	}

	@Test
	fun `Array access should correctly work`() {
		val input = """
           |val array: int[] = Array(5)
           |array[0] = 3
           |array[1] = 4
           |array[2] = 5
           |array[3] = 6
           |array[4] = 7
           |
           |val i = 0
           |while(i < 5) {
           |    output(array[i])
           |    i = i + 1
           |}
        """.trimMargin()

		val intCode = Compiler.compile(input)

		val output = intCode.runProgram(ArrayDeque())

		assertTrue("should output the input of the array, but got ${output.output.map { it.toInt() }}") {
			output.output.map { it } == listOf(3, 4, 5, 6, 7)
		}
	}

	@Test
	fun `Array input should correctly work`() {
		val input = """
           |val array: int[] = Array(100)
           |val i = 0
           |while(i < 10) {
           |    array[i] = input()
           |    i = i + 1
           |}
           |i = 0
           |while(i < 10 - 1) {
           |    array[i] =  array[i] + array[i + 1]
           |    i = i + 1
           |}
           |
           |i = 0
           |while(i < 10) {
           |    output(array[i])
           |    i = i + 1
           |}
        """.trimMargin()

		val intCode = Compiler.compile(input)

		val output = intCode.runProgram(ArrayDeque((0..11).toList()))

		assertTrue("should output the input of the array, but got ${output.output.map { it.toInt() }}") {
			output.output.map { it.toInt() } == listOf(
				1, 3, 5, 7, 9, 11, 13, 15, 17, 9
			)
		}
	}

	@Test
	fun `should assign arrays from other arrays correctly`() {
		val input = """
           |val array: int[] = Array(10)
           |val i = 0
           |while(i < 10) {
           |    array[i] = input()
           |    i = i + 1
           |}
           |i = 0
           |val array2: int[] = Array(10)
           |while(i < 10) {
           |    array2[i] = array[i]
           |    i = i + 1
           |}
           |
           |i = 0
           |while(i < 10) {
           |    output(array2[i])
           |    i = i + 1
           |}
        """.trimMargin()

		val tokens = Tokenizer.tokenize(input)

		val ast = Parser.parse(tokens)

		val typeContext = TypeChecker.checkType(ast)
		val simple = Simplifier.simplify(ast, typeContext)

		val assembler = Compiler.toAssembler(simple, typeContext)

		val intCode = Assembler.assemble(assembler)

		val output =
			intCode.runProgram(
				ArrayDeque((0..11).toList()),
				debug = true
			)

		assertTrue("should output the input of the array, but got ${output.output.map { it.toInt() }}") {
			output.output.map { it.toInt() } == listOf(
				0, 1, 2, 3, 4, 5, 6, 7, 8, 9
			)
		}
	}

	@Test
	fun `should correctly get length of array`() {
		val input = """
            |val array: int[] = Array(158234)
            |val array2: int[] = Array(5)
            |output(lengthOfArray(array))
            |output(lengthOfArray(array2))
        """.trimMargin()

		val tokens = Tokenizer.tokenize(input)

		val ast = Parser.parse(tokens)

		val typeContext = TypeChecker.checkType(ast)
		val simple = Simplifier.simplify(ast, typeContext = typeContext)

		val simpleTypeContext = TypeChecker.checkType(simple)
		val assembler = Compiler.toAssembler(simple, simpleTypeContext)

		val intCode = Assembler.assemble(assembler)

		val output = intCode.runProgram(ArrayDeque((0..11).toList()))

		assertTrue("should output the length of the array, but got ${output.output.map { it.toInt() }}") {
			output.output.map { it.toInt() } == listOf(
				158234, 5
			)
		}
	}

	@Test
	fun `hoc map functions should work`() {
		val input = """
           |fun map(array: int[], function: (int) -> int): int[] {
           |    val length = lengthOfArray(array)
           |    val ret: int[] = Array(length)
           |    val i = 0
           |    while(i < length) {
           |        ret[i] = function(array[i])
           |        i = i + 1
           |    }
           |    return ret
           |}
           |
           |fun add5(a:int ): int {
           |    return a + 5
           |}
           |
           |val in: int[] = Array(10)
           |
           |val i = 0
           |while(i < 10) {
           |    in[i] = input()
           |    i = i + 1
           |}
           |
           |val out: int[] = map(in, add5)
           |
           |i = 0
           |while(i < 10) {
           |    output(out[i])
           |    i = i + 1
           |}
        """.trimMargin()

		val intCode = Compiler.compile(input)

		val output = intCode.runProgram(ArrayDeque((0..11).toList()))

		assertTrue("should output the input of the array, but got ${output.output.map { it.toInt() }}") {
			output.output.map { it.toInt() } == listOf(
				5, 6, 7, 8, 9, 10, 11, 12, 13, 14
			)
		}
	}

	@Test
	fun `should compile inline assembler`() {
		val input = """
            |fun _create_array(base, offset, value) {
            |   asm: ADD {-3} {-2} [create_array_add_instruction+3]
            |   asm: create_array_add_instruction:
            |   asm: ADD {-1} 0 [0]
            |   return
            |}
        """.trimMargin()

		val intCode = Compiler.compile(input)


		println(intCode)
	}

	@Test
	fun `should correctly evaluate function pointers`() {
		val input = """
            val a: () -> (int) -> bool = function
            fun function(): (int) -> bool {
                return otherFunction
            }
            
            fun otherFunction(a: int): bool {
                return a > 5
            }
            
            val tmp: (int) -> bool = a()
            output(int(tmp(input())))
             
        """.trimIndent()

		val intCode = Compiler.compile(input)

		val output = intCode.runProgram(ArrayDeque(listOf(6)))

		assertTrue("should output the input of the array, but got ${output.output.map { it.toInt() }}") {
			output.output.map { it.toInt() } == listOf(
				1
			)
		}
	}

	@Test
	fun `should correctly evaluate structs`() {
		val input = """
            struct Dog {
                height: int
            }
            
            val test = Dog(5)
            output(test.height)
            test.height = 6 - 2
            output(test.height)
        """.trimIndent()

		val intCode = Compiler.compile(input)

		val output = intCode.runProgram(ArrayDeque(), debug = true)

		assertTrue("should output the input of the array, but got ${output.output.map { it.toInt() }}") {
			output.output.map { it.toInt() } == listOf(
				5, 4
			)
		}
	}

	@Test
	fun `should correctly evaluate complex structs`() {
		val input = """
            struct Dog {
                height: int
            }
            
            struct Herd {
                dogs: Dog[]
                leader: Dog
            }
            
            fun amountOfDogs(herd: Herd): int {
                return lengthOfArray(herd.dogs) + 1
            }
            
            val dog1: Dog = Dog(1)
            val dog2: Dog = Dog(2)
            val dog3: Dog = Dog(3)
            
            val dogs: Dog[] = new Dog(3)
            dogs[0] = dog1
            dogs[1] = dog2
            dogs[3] = dog3
            
            val herd = Herd(dogs, dog1)
            
            output(amountOfDogs(herd))
        """.trimIndent()

		val intCode = Compiler.compile(input)

		val output = intCode.runProgram(ArrayDeque())

		assertTrue("should output the amount of dogs, but got ${output.output.map { it.toInt() }}") {
			output.output.map { it.toInt() } == listOf(
				4
			)
		}
	}

	@Test
	fun `should correctly evaluate complex nested structs`() {
		val input = """
            struct Mouse {
                age: int
            }
            
            struct Cat {
                likesMouse: bool
                mouse: Mouse
            }
            
            struct Dog {
                height: int
                pet: Cat
            }
            
            struct Herd {
                dogs: Dog[]
            }
            
            val dog = Dog(5, Cat(true, Mouse(3)))
            val array = new Dog(3)
            array[0] = dog
            
            val herd = Herd(array)
            output(herd.dogs[0].pet.mouse.age)
            
        """.trimIndent()

		val intCode = Compiler.compile(input)

		val output = intCode.runProgram(ArrayDeque())

		assertTrue("should output the amount of dogs, but got ${output.output.map { it.toInt() }}") {
			output.output.map { it.toInt() } == listOf(
				3
			)
		}
	}

	@Test
	fun `should be able to sort structs`() {
		val input = """
            struct Mouse {
                age: int
            }
            
            fun sort(array: Mouse[], from: int, to: int, by: (Mouse) -> int) {
                val fromFront = from
                val fromBack = to
                val increaseFront: bool = true
                while(fromFront < fromBack) {
                    if (by(array[fromFront]) > by(array[fromBack])) {
                        val a = array[fromFront]
                        array[fromFront] = array[fromBack]
                        array[fromBack] = a
                        increaseFront = bool(int(increaseFront) * -1 + 1) 
                    }
                    
                    if(increaseFront) {
                        fromFront = fromFront + 1
                    } else {
                        fromBack = fromBack - 1
                    }
                }
                
                if (from < to - 1) {
                    sort(array, from, fromFront - 1, by)
                    sort(array, fromBack, to, by)
                }
                return
            }
            
            fun selector(mouse: Mouse): int {
                return mouse.age
            }
            
            val length = input()
            val i = 0
            val array: Mouse[] = new Mouse(length)
            while(i < length) {
                array[i] = Mouse(input())
                i = i + 1
            }
            
            sort(array, 0, lengthOfArray(array) - 1, selector)
            i = 0
            while(i < length) {
                output(array[i].age)
                i = i + 1
            }
        """.trimIndent()

		val intCode = Compiler.compile(input)

		val output = intCode.runProgram(
			ArrayDeque(
				listOf(
					10,
					-5,
					3,
					10,
					-4,
					3,
					9,
					7,
					8,
					100,
					-20
				)
			)
		)

		assertTrue("should output the amount of dogs, but got ${output.output.map { it.toInt() }}") {
			output.output.map { it.toInt() } == listOf(
				-20, -5, -4, 3, 3, 7, 8, 9, 10, 100
			)
		}
	}

	@ExperimentalTime
	@Test
	fun `should correctly divide and do modulo operations with the extended instruction set`() {

		fun run(programm: Assembler.Program, input: List<Int>): List<Int> {
			return programm.runProgram(ArrayDeque(input))
				.output.map { it.toInt() }
		}

		val input = """
           |val a = input()
           |val b = input()
           |
           |output(a)
           |output(b)
           |output(a / b)
           |output(a % b)
//           |output(a ^ b)
        """.trimMargin()

		val extendedSet = Compiler.compile(input)
		val normalSet = Compiler.compile(input, extendedInstructionSet = false)

		val testCases = (1..20).flatMap { x ->
			(1..10).map { listOf(x, it) }
		}

		val extendedResults: List<List<Int>>
		val extendedTime = measureTime {
			extendedResults = testCases.map { run(extendedSet, it) }
		}

		val normalResult: List<List<Int>>
		val normalTime = measureTime {
			normalResult = testCases.map { run(normalSet, it) }
		}

		println("extended: $extendedTime")
		println("normal: $normalTime")

		assertEquals(extendedResults, normalResult, "should be the same ")
	}

	@Test
	fun `should correctly compile operationAssignments`() {
		val input = """
            val a = 3
            a *= 4
            a /= 3
            a -= 2
            a += 13
            a %= 7
            
            output(a)
        """.trimIndent()

		val intCode = Compiler.compile(input)

		val output = intCode.runProgram(ArrayDeque())

		assertTrue("should output the amount of dogs, but got ${output.output.map { it.toInt() }}") {
			output.output.map { it.toInt() } == listOf(
				1
			)
		}
	}

	@Test
	fun `should correctly compile null values`() {
		val input = """
            struct B {
                a: int
            }
            struct Test {
                b: B?
            }
            
            val test: Test = Test(null)
            if (test.b == null) {
                output(1)
            } else { 
                output(0)
            }
        """.trimIndent()

		val intCode = Compiler.compile(input)

		val output = intCode.runProgram(ArrayDeque())

		assertTrue("should output the amount of dogs, but got ${output.output.map { it.toInt() }}") {
			output.output.map { it.toInt() } == listOf(
				1
			)
		}
	}

	@Test
	fun `should not allow nullable primitives`() {
		val input = """
            struct Test {
                b: int?
            }
        """.trimIndent()

		assertThrows<Tokenizer.CompilerError> {
			Compiler.compile(input)
			fail("Should have found a type error")
		}
	}

	@Test
	fun `should correctly compile nullable arrays`() {
		val input = """
            val a: int[]? = null
            output(int(test(a)))
            a = new int(5)
            a[0] = 3
            output(int(test(a)))
            
            
            fun test(a: int[]?): bool {
                if (a == null) {
                    return false
                }
                
                return a[0] == 3
            }
        """.trimIndent()

		val intCode = Compiler.compile(input)

		val output = intCode.runProgram(ArrayDeque(), debug = true)

		assertTrue("should output the amount of dogs, but got ${output.output.map { it.toInt() }}") {
			output.output.map { it.toInt() } == listOf(
				0, 1
			)
		}
	}

	@Test
	fun `should correctly compare string values`() {
		val input = """
            output(int("test" == "test"))
        """.trimIndent()

		val intCode = Compiler.compile(input)

		val output = intCode.runProgram(ArrayDeque())

		assertTrue("should output 1, but got ${output.output.map { it.toInt() }}") {
			output.output.map { it.toInt() } == listOf(
				1
			)
		}
	}

	@Test
	fun `should correctly compare string values in variables`() {
		val input = """
            val a: string = "test"
            val b: string = "test"
            output(int(a == b))
        """.trimIndent()

		val intCode = Compiler.compile(input)

		val output = intCode.runProgram(ArrayDeque())

		assertTrue("should output 1, but got ${output.output.map { it.toInt() }}") {
			output.output.map { it.toInt() } == listOf(
				1
			)
		}
	}

	@Test
	fun `should print correctly`() {
		val input = """
            print("this is a test")
        """.trimIndent()

		val intCode = Compiler.compile(input)

		val output = intCode.runProgram(ArrayDeque(), debug = true, printOutput = true)

		assertTrue("should output 'this is a test, but got ${output.output.map { it.toInt() }}") {
			output.output.map { it.toInt() } == listOf(
				116, 104, 105, 115, 32, 105, 115, 32, 97, 32, 116, 101, 115, 116
			)
		}
	}

	@Test
	fun `should be able to construct a string`() {
		val input = """
            val a = "this "
            val b = "is "
            val c = "a test"
            print(a + b + c)
        """.trimIndent()

		val intCode = Compiler.compile(input)

		val output = intCode.runProgram(ArrayDeque(), debug = true, printOutput = true)

		assertTrue("should output 'this is a test' bot got  ${output.output.map { it.toInt() }}") {
			output.output.map { it.toInt() } == listOf(
				116, 104, 105, 115, 32, 105, 115, 32, 97, 32, 116, 101, 115, 116
			)
		}
	}

	@Test
	fun `should be able to compare strings`() {
		val input = """
            output("test" == "test")
            output("test" == "test2")
            val a = "this"
            val b = "is"
            val c = "this"
            output(a == b)
            output(a == c)
            output(a == "this")
        """.trimIndent()

		val intCode = Compiler.compile(input)

		val output = intCode.runProgram(ArrayDeque(), debug = true, printOutput = true)

		assertTrue("should output 1,0,0,1,1 bot got  ${output.output.map { it.toInt() }}") {
			output.output.map { it.toInt() } == listOf(
				1, 0, 0, 1, 1
			)
		}
	}

	@Test
	fun `should be able to xor bools`() {
		val input = """
            output(bool(input()) ~ bool(input()))
        """.trimIndent()

		val intCode = Compiler.compile(input)

		(0..1).forEach { a ->
			(0..1).forEach { b ->

				val output = intCode.runProgram(
					ArrayDeque<Int>().apply { add(a); add(b) },
					debug = true,
					printOutput = true
				)

				assertTrue("should correctly calculate $a xor $b ad ${a xor b}, but got ${output.output.map { it.toInt() }}") {
					output.output.map { it.toInt() } == listOf(
						a xor b
					)
				}
			}
		}
	}

	@Test
	fun `should corectly do "not"`() {
		val input = """
			output(!true)
			output(!false)
			output(!bool(2))
        """.trimIndent()

		val intCode = Compiler.compile(input)

		val output = intCode.runProgram(ArrayDeque(), debug = true, printOutput = true)

		assertTrue("should output 0,1,0 bot got  ${output.output.map { it.toInt() }}") {
			output.output.map { it.toInt() } == listOf(
				0, 1, 0
			)
		}
	}

	@Test
	fun `should correctly capture closures`() {
		val input = """
			fun main() {
				val a = new int(5)
				a[0] = 1
				a[1] = 2
				a[2] = 3
				a[3] = 4
				a[4] = 5
				
				val amount = 5
				fun adder(it: int): int {
					return it + amount
				}
				val ret = map(a, adder)
				
				val i = 0
				while(i < lengthOfArray(ret)) {
					output(ret[i])
					i += 1
				}	
				return
			}
			
			fun map(array: int[], transform: (int) -> int): int[] {
				val i = 0
				val ret = new int(lengthOfArray(array))
				while(i < lengthOfArray(array)) {
					ret[i] = transform(array[i])
					i += 1
				}
				return ret
			}
			
			main()
        """.trimIndent()

		val intCode = Compiler.compile(input)

		val output = intCode.runProgram(ArrayDeque(), debug = true, printOutput = true)

		assertTrue("should output 6,7,8,9,10 bot got  ${output.output.map { it.toInt() }}") {
			output.output.map { it.toInt() } == listOf(
				6, 7, 8, 9, 10
			)
		}
	}

	@Test
	fun `should correctly capture nested closures`() {
		val input = """
			fun main() {
				val a = new int(5)
				a[0] = 1
				a[1] = 2
				a[2] = 3
				a[3] = 4
				a[4] = 5
				
				val amount = 5
				fun adder(it: int): int {
					fun square(arg: int): int {
						return (arg + amount) * it
					}
					
					return square(it)
				}
				val ret = map(a, adder)
				
				val i = 0
				while(i < lengthOfArray(ret)) {
					output(ret[i])
					i += 1
				}	
				return
			}
			
			fun map(array: int[], transform: (int) -> int): int[] {
				val i = 0
				val ret = new int(lengthOfArray(array))
				while(i < lengthOfArray(array)) {
					ret[i] = transform(array[i])
					i += 1
				}
				return ret
			}
			
			main()
        """.trimIndent()

		val intCode = Compiler.compile(input)

		val output = intCode.runProgram(ArrayDeque(), debug = false, printOutput = true)

		assertTrue("should output 6,7,8,9,10 bot got  ${output.output.map { it.toInt() }}") {
			output.output.map { it.toInt() } == listOf(
				6, 14, 24, 36, 50
			)
		}
	}

	@Test
	fun `should do nested structs correctly`() {
		val input = """
			struct Fraction {
				integer: int
				fraction: int
			}
			struct Vec3 {
				x: Fraction
				y: Fraction
				z: Fraction
			}
			
			val test = Vec3(Fraction(11,22), Fraction(33,44), Fraction(55,66))
			
			output(test.x.integer)
			output(test.x.fraction)
			output(test.y.integer)
			output(test.y.fraction)
			output(test.z.integer)
			output(test.z.fraction)
		""".trimIndent()

		val intCode = Compiler.compile(input)

		val output = intCode.runProgram(ArrayDeque(), debug = true, printOutput = true)

		assertTrue("should output 1,2,3,4,5,6 bot got  ${output.output.map { it.toInt() }}") {
			output.output.map { it.toInt() } == listOf(
				11,22,33,44,55,66
			)
		}
	}

	@Test
	fun `should correctly break`() {
		val input = """
			val i = 0
			while(i < 100) {
				output(i)
				if(i == 5) {
					break
				}
				i += 1
			}
		""".trimIndent()

		val intCode = Compiler.compile(input)

		val output = intCode.runProgram(ArrayDeque(), debug = true, printOutput = false)

		assertTrue("should output 0,1,2,3,4,5 bot got  ${output.output.map { it.toInt() }}") {
			output.output.map { it.toInt() } == listOf(
				0,1,2,3,4,5
			)
		}
	}

}
