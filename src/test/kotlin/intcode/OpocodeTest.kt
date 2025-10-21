package me.reckter.aoc.intcode

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.runBlocking
import me.reckter.aoc.channelOf
import me.reckter.aoc.intcode.speed.State
import me.reckter.aoc.intcode.speed.runOpcode
import org.junit.jupiter.api.Test
import kotlin.test.assertTrue

class OpocodeTest {

    @Test
    fun `should correctly add Positional values together`() {
        val tape = listOf(
            1, 10, 11, 12, // parameter
            99, 0, 0, 0, 0, 0, // padding
            5, 7, 13 // data
        )

        val result = tape.runProgram()

        assertTrue("should have halted at position 4") {
            result.lastInstructionPointer == 4
        }

        assertTrue("should have the correct tape") {
            result.tape == listOf(
                1, 10, 11, 12,
                99, 0, 0, 0, 0, 0,
                5, 7, 12
            )
        }
    }

    @Test
    fun `should correctly multiply Positional values together`() {
        val tape = listOf(
            2, 10, 11, 12, // parameter
            99, 0, 0, 0, 0, 0, // padding
            5, 7, 12 // data
        )

        val result = tape.runProgram()

        assertTrue("should have halted at position 4") {
            result.lastInstructionPointer == 4
        }

        assertTrue("should have the correct tape, had ${result.tape}") {
            result.tape == listOf(
                2, 10, 11, 12,
                99, 0, 0, 0, 0, 0,
                5, 7, 35
            )
        }
    }

    @Test
    fun `should correctly add immediate values together`() {
        val tape = listOf(
            1101, 10, 11, 12, // parameter
            99, 0, 0, 0, 0, 0, // padding
            5, 7, 12 // data
        )

        val result = tape.runProgram()

        assertTrue("should have halted at position 4") {
            result.lastInstructionPointer == 4
        }

        assertTrue("should have the correct tape, had ${result.tape}") {
            result.tape == listOf(
                1101, 10, 11, 12,
                99, 0, 0, 0, 0, 0,
                5, 7, 21
            )
        }
    }

    @Test
    fun `should correctly read from input`() {
        val tape = listOf(
            3, 5, 99, 0, 0,
            0
        )

        val result = tape.runProgram(channelOf(20))

        assertTrue("should have halted at position 2") {
            result.lastInstructionPointer == 2
        }

        assertTrue("should have the correct tape, had ${result.tape}") {
            result.tape == listOf(
                3, 5, 99, 0, 0,
                20
            )
        }
    }

    @Test
    fun `should correctly write to output`() {
        val tape = listOf(
            4, 5, 99, 0, 0,
            19
        )

        val result = tape.runProgram(channelOf(20))

        assertTrue("should have halted at position 2") {
            result.lastInstructionPointer == 2
        }

        assertTrue("should have the correct tape, had ${result.tape}") {
            result.tape == listOf(
                4, 5, 99, 0, 0,
                19
            )
        }

        assertTrue("should have outputed correcty, received ${result.output}") {
            result.output == listOf(19)
        }
    }

    @Test
    fun `should not jump on zero value on jump-if-true`() {
        val tape = listOf(
            1105, 0, 5, 99, 0, 99
        )

        val result = tape.runProgram()

        assertTrue("should have halted at position 3") {
            result.lastInstructionPointer == 3
        }

        assertTrue("should not have modified the tape") {
            result.tape == tape
        }
    }

    @Test
    fun `should jump on non-zero value on jump-if-true`() {
        val tape = listOf(
            1105, 1, 5, 99, 0, 99
        )

        val result = tape.runProgram()

        assertTrue("should have halted at position 5") {
            result.lastInstructionPointer == 5
        }

        assertTrue("should not have modified the tape") {
            result.tape == tape
        }
    }

    @Test
    fun `should jump on zero value on jump-if-false`() {
        val tape = listOf(
            1106, 0, 5, 99, 0, 99
        )

        val result = tape.runProgram()

        assertTrue("should have halted at position 5") {
            result.lastInstructionPointer == 5
        }

        assertTrue("should not have modified the tape") {
            result.tape == tape
        }
    }

    @Test
    fun `should not jump on non-zero value on jump-if-false`() {
        val tape = listOf(
            1106, 1, 5, 99, 0, 99
        )

        val result = tape.runProgram()

        assertTrue("should have halted at position 3") {
            result.lastInstructionPointer == 3
        }

        assertTrue("should not have modified the tape") {
            result.tape == tape
        }
    }

    @Test
    fun `less than should correctly compare`() {
        val tape = listOf(
            1107, 0, 5, 10, 1107, 1, 0, 11, 99, 0,
            -1, -1
        )

        val result = tape.runProgram()

        assertTrue("should have halted at position 8") {
            result.lastInstructionPointer == 8
        }

        assertTrue("should have the correct tape, had ${result.tape}") {
            result.tape == listOf(
                1107, 0, 5, 10, 1107, 1, 0, 11, 99, 0,
                1, 0
            )
        }
    }


    @Test
    fun `equals should correctly compare`() {
        val tape = listOf(
            1108, 0, 5, 10, 1108, 1, 1, 11, 99, 0,
            -1, -1
        )

        val result = tape.runProgram()

        assertTrue("should have halted at position 8") {
            result.lastInstructionPointer == 8
        }

        assertTrue("should have the correct tape, had ${result.tape}") {
            result.tape == listOf(
                1108, 0, 5, 10, 1108, 1, 1, 11, 99, 0,
                0, 1
            )
        }
    }

    @Test
    fun `should correcly set relative offset`() {
        val tape = "109,5,99".toTape().toMutableList()

        val input = State(
            instructionPointer = 0,
            tape = tape,
            halted = false,
            relativeBaseOffset = 0
        )

        val result = runBlocking { input.runOpcode(Channel(), Channel()) }

        assertTrue("relativeBaseOffset should be 5, was ${result.relativeBaseOffset}") {
            result.relativeBaseOffset == 5
        }

    }
}

fun <E: Number> List<E>.toTape() =
    this
//        .mapIndexed { index: Int, value: E -> index.toLong() to value.toLong().toBigInteger() }
//        .toMap()
