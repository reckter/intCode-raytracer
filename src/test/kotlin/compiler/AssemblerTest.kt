package me.reckter.aoc.compiler

import me.reckter.aoc.compiler.Assembler.assemble
import me.reckter.aoc.compiler.Assembler.assembleWithMeta
import me.reckter.aoc.intcode.speed.runProgram
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import kotlin.test.assertTrue
import java.util.ArrayDeque

class AssemblerTest {

	@Test
	fun `should compile simple add program`() {
		val programm = """
            |ADD 5 {5} [10]
        """.trimMargin()

		val code = assemble(programm)

		assertTrue("code should be correct, received $code") {
			code == listOf(2101, 5, 5, 10)
		}
	}

	@Test
	fun `should correctly ignore comments`() {
		val programm = """
            |# This is a "line" comment, nothing here matters ADD OUT label [5] {2}
            |ADD 5 {5} [10] # this should not matter s well
        """.trimMargin()

		val code = assemble(programm)

		assertTrue("code should be correct, received $code") {
			code == listOf(2101, 5, 5, 10)
		}
	}

	@Test
	fun `should correctly parse labels`() {
		val programm = """
            |ADD 5 [data] [10]
            |data:
            |OUT [10]
        """.trimMargin()

		val code = assemble(programm)

		assertTrue("code should be correct, received $code") {
			code == listOf(101, 5, 4, 10, 4, 10)
		}
	}

	@Test
	fun `should correctly parse data blocks correctly`() {
		val programm = """
            |ADD 5 [data] [data]
            |OUT [data]
            |data:
            |> 5
        """.trimMargin()

		val code = assemble(programm)

		assertTrue("code should be correct, received $code") {
			code == listOf(101, 5, 6, 6, 4, 6, 5)
		}
	}

	@Test
	fun `should correctly parse comments in data blocks`() {
		val programm = """
            |ADD 5 [data] [data]
            |OUT [data]
            |data:
            |> 5 # 6 10 22 52 comments are ignored 
        """.trimMargin()

		val code = assemble(programm)

		assertTrue("code should be correct, received $code") {
			code == listOf(101, 5, 6, 6, 4, 6, 5)
		}
	}

	@Test
	fun `should work with inline data blocks`() {
		val programm = """
            |ADD 5 [data] [data]
            |JNZ 1 continue 
            |data:
            |> 5 # 6 10 22 52 comments are ignored 
            |continue:
            |OUT [data]
        """.trimMargin()

		val code = assemble(programm)

		assertTrue("code should be correct, received $code") {
			code == listOf(101, 5, 7, 7, 1105, 1, 8, 5, 4, 7)
		}
	}

	@Test
	fun `should correctly handel relative mode`() {
		val programm = """
            |ADD 5 {0} {data}
            |MBP 5
            |OUT {0}
            |data:
            |> 9
        """.trimMargin()

		val code = assemble(programm)

		assertTrue("code should be correct, received $code") {
			code == listOf(22101, 5, 0, 8, 109, 5, 204, 0, 9)
		}
	}

	@Test
	fun `should correctly handle negative numbers where allowed`() {
		val programm = """
            |MBP 5
            |MBP -2
            |ADD -5 {-2} {0}
            |OUT {-3}
            |data:
            |> -5
        """.trimMargin()

		val code = assemble(programm)

		assertTrue("code should be correct, received $code") {
			code == listOf(109, 5, 109, -2, 22101, -5, -2, 0, 204, -3, -5)
		}
	}

	@Test
	fun `should throw error, when label not found`() {
		val programm = """
            |ADD [label] 5 [label]
            |OUT [label]
        """.trimMargin()

		assertThrows<Assembler.CompilerError>("Should throw an CompilerError") {
			assemble(programm)
		}
	}

	@Test
	fun `should throw when not right amount of arguments for op`() {
		val programm = """
            |ADD [label] 5
        """.trimMargin()

		assertThrows<Assembler.CompilerError>("Should throw an CompilerError") {
			assemble(programm)
		}

	}

	@Test
	fun `should correctly handel label offsets`() {
		val programm = """
            |MBP data+2
            |MBP -2
            |ADD -5 {data-2} {0}
            |OUT [data+2]
            |data:
            |> -5 3 5 6
        """.trimMargin()

		val code = assemble(programm)

		assertTrue("code should be correct, received $code") {
			code == listOf(109, 12, 109, -2, 22101, -5, 8, 0, 4, 12, -5, 3, 5, 6)
		}
	}

	@Test
	fun `fibonaci`() {
		val programm = """
            |MBP data
            |fib:
            |ADD {0} {1} {2}
            |ADD {1} 0 {0}
            |ADD {2} 0 {1}
            |OUT {0}
            |ADD {3} 1 {3}
			|CM= {3} 18 {4}
			|JEZ {4} fib
			|HLT
            |data:
            |> 0 1 0 18
        """.trimMargin()

		val code = assembleWithMeta(programm)

		val out = code.runProgram(ArrayDeque() )

		assertTrue("code should be correct, received ${out.output}") {
			out.output == listOf(1, 2, 3, 5, 8, 13, 21, 34, 55, 89, 144, 233, 377, 610, 987, 1597, 2584, 4181)

		}
	}
}
