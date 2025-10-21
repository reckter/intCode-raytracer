package me.reckter.aoc.intcode

import me.reckter.aoc.channelOf
import me.reckter.aoc.toIntegers
import org.junit.jupiter.api.Test
import java.math.BigInteger
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ExampleTest {
	@Test
	fun `should compute example from day 2`() {
		val tape = "1,9,10,3,2,3,11,0,99,30,40,50".toTape()

		val result = tape.runProgram()

		assertEquals(
			message = "tape should match example, was: ${result.tape}",
			actual = result.tape,
			expected = "3500,9,10,70,2,3,11,0,99,30,40,50".toTape()
		)
	}

	@Test
	fun `should compute immediate example from day5`() {
		val tape = "1002,4,3,4,33".toTape()

		val result = tape.runProgram()


		assertEquals(
			message = "tape should match example, was: ${result.tape}",
			actual = result.tape,
			expected = "1002,4,3,4,99".toTape()
		)
	}

	@Test
	fun `should compute conditional example from day5`() {
		val tape =
			"3,21,1008,21,8,20,1005,20,22,107,8,21,20,1006,20,31,1106,0,36,98,0,0,1002,21,125,20,4,20,1105,1,46,104,999,1105,1,46,1101,1000,1,20,4,20,1105,1,46,98,99"
				.split(",")
				.toIntegers()

		val smallerResult = tape.runProgram(channelOf(7))

		assertTrue("Output should be 999") {
			smallerResult.output == listOf(999)
		}

		val equalResult = tape.runProgram(channelOf(8))

		assertTrue("Output should be 999") {
			equalResult.output == listOf(1000)
		}

		val biggerResult = tape.runProgram(channelOf(9))

		assertTrue("Output should be 1001") {
			biggerResult.output == listOf(1001)
		}
	}

//    @Test
//    fun `should run large number example of day9`() {
//        val tape = "1102,34915192,34915192,7,4,7,99,0"
//            .split(",")
//            .toIntegers()
//
//        val result = tape.runProgram()
//
//        assertTrue("Output should be correct, was ${result.output}") {
//            result.output == listOf(BigInteger("1219070632396864"))
//        }
//    }

	@Test
	fun `should run self outputing program from day9`() {
		val tape = "109,1,204,-1,1001,100,1,100,1008,100,16,101,1006,101,0,99".toTape()

		val result = tape.runProgram()

		assertEquals(
			message = "Program outputted itself",
			actual = result.output,
			expected = tape.take(result.output.size),
//                .mapIndexed { index, value -> index.toLong() to value }
//                .toMap()
		)
	}
}

fun String.toTape() =
	this
		.split(",")
		.toIntegers() + (0..1000).map { 0 }
//        .mapIndexed { index: Int, i: Int -> index.toLong() to i.toBigInteger() }
//        .toMap()
