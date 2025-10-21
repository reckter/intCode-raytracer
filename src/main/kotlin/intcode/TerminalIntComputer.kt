package me.reckter.aoc.intcode

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.trySendBlocking
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.selects.select
import java.util.ArrayDeque
import java.util.Queue

sealed class Action {
    object WaitForInput : Action()
    data class Output(val out: Int) : Action()
    object End : Action()
}

suspend fun RunningResult.getAction(waitForInput: Channel<Unit>? = null): Action {
    return select {
        this@getAction.output.onReceive {
            Action.Output(it)
        }
        if (waitForInput != null)
            waitForInput.onReceive {
                Action.WaitForInput
            }
        this@getAction.haltedChannel.onReceive {
            Action.End
        }
    }
}

val buffer = Channel<Int>(Channel.UNLIMITED)
fun readNextChar(): Int {
    if (buffer.isEmpty) {
        val line = (readLine() ?: "") + "\n"
        line
            .chars()
            .mapToObj { it.toInt() }
            .forEach { buffer.trySendBlocking(it) }
    }
    return runBlocking { buffer.receiveCatching().getOrNull() ?: error("no receive possible") }
}

suspend fun Tape.runWithTerminal(): List<Int> {
    val input = Channel<Int>()
    val waitForInput = Channel<Unit>()
    val result = startProgram(
        input,
        waitForInput,
        debug = true
    )

    val ret = mutableListOf<Int>()
    var end = false
    while (!end) {
        when (val action = result.getAction(waitForInput)) {
            Action.WaitForInput -> {
                val char = readNextChar()
                input.send(char)
            }
            is Action.Output -> {
                ret.add(action.out)
                if (action.out < Char.MAX_VALUE.code) {
                    print(action.out.toInt().toChar())
                }
            }
            Action.End -> end = true
        }
    }
    return ret
}

suspend fun Tape.runAsciComputerWithCharacterInput(
    characterInput: Queue<Char>,
    silence: Boolean = false
): List<Int> {
    val input = Channel<Int>()
    val waitForInput = Channel<Unit>()
    val result = startProgram(
        input,
        waitForInput
    )

    val ret = mutableListOf<Int>()
    runBlocking {
        var end = false
        while (!end) {
            when (val action = result.getAction(waitForInput)) {
                Action.WaitForInput -> {
                    if (characterInput.isEmpty()) {
                        // we kinda need to halt here
                        end = true
                    } else {
                        val char = characterInput.remove()
                        if (!silence)
                            print(char)
                        val inputChar = char.toInt().toInt()
                        input.send(inputChar)
                    }
                }
                is Action.Output -> {
                    ret.add(action.out)
                    if (action.out < Char.MAX_VALUE.toInt().toInt() && !silence) {
                        print(action.out.toInt().toChar())
                    }
                }
                Action.End -> end = true
            }
        }
    }
    return ret
}

suspend fun Tape.runAsciComputerWithPreInput(
    lineInputs: List<String>,
    silence: Boolean = false
): List<Int> {
    return this.runAsciComputerWithCharacterInput(
        ArrayDeque(
            (lineInputs.joinToString("") { it + "\n" })
                .toList()
        ),
        silence
    )
}
