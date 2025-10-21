package me.reckter.aoc.intcode

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletionHandler
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.InternalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.channels.consumeEach
import kotlinx.coroutines.channels.produce
import kotlinx.coroutines.channels.toList
import kotlinx.coroutines.channels.trySendBlocking
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.selects.select
import me.reckter.aoc.compiler.Assembler
import me.reckter.aoc.digits
import me.reckter.aoc.padStart
import me.reckter.aoc.toIntegers
import java.util.Queue
import kotlin.coroutines.CoroutineContext
import kotlin.math.pow

typealias Tape = List<Int>
typealias InternalTape = MutableList<Int>

data class State(
    val instructionPointer: Int,
    val tape: InternalTape,
    val halted: Boolean = false,
    val relativeBaseOffset: Int = 0

)

enum class ReadMode {
    Position,
    Immediate,
    Relative,
}

fun <E : Number> assertPosition(position: E) {
    if (position.toLong() < 0) {
        error("position < 0 found: $position")
    }
}

fun Tape.read(position: Long): Int {
    assertPosition(position)
    return this[position.toInt()] ?: 0
}

fun Tape.read(position: Int) = read(position.toLong())

fun InternalTape.write(position: Long, value: Int): InternalTape {
    assertPosition(position)
    this[position.toInt()] = value
    return this
}

fun InternalTape.write(position: Int, value: Int) =
    write(position.toLong(), value)

suspend fun State.runOpcode(
    input: ReceiveChannel<Int>,
    output: Channel<Int>,
    waitingForInput: Channel<Unit>? = null,
    metaInformation: Map<Int, Assembler.Line> = emptyMap(),
    debug: Boolean = false,
    printOutput: Boolean = false
): State {
    val instruction = tape.read(instructionPointer)

    val encoded = instruction.toInt().digits()
    val code = encoded
        .takeLast(2)
        .joinToString("")
        .toInt()

    // so we exit early and do not have to deal with out-of-bounds exceptions
    if (code == 99) return this.copy(halted = true)

    val modes = encoded
        .dropLast(2)
        .padStart(3, 0)
        .reversed()
        .map { ReadMode.values()[it] }

    fun parameter(offset: Int) = when (modes[offset]) {
        ReadMode.Position -> tape.read(tape.read(instructionPointer + offset + 1))
        ReadMode.Immediate -> tape.read(instructionPointer + offset + 1)
        ReadMode.Relative ->tape.read(
            relativeBaseOffset +tape.read(
                instructionPointer + offset + 1
            ).toInt()
        )
    }

    fun writeParameter(offset: Int) = when (modes[offset]) {
        ReadMode.Position -> tape.read(instructionPointer + offset + 1)
        ReadMode.Relative -> relativeBaseOffset.toInt() + tape.read(instructionPointer + offset + 1)
        else -> error("illegal write mode: ${modes[offset]}")
    }

    if (debug) {
        fun Int.pad(): String {
            return this.toString().padEnd(7, ' ')
        }
        try {
            val line = metaInformation[instructionPointer]?.context
            val pointer = instructionPointer.pad()

            val instr = Assembler.ops.entries.find{ it.value.opCode == code}
                ?.let { it.key }

            println(
                "[intCode] <$pointer>\topcode: ${instruction.pad()}($instr)\t${(1..3).joinToString("\t") {
                    tape.read(instructionPointer + it).pad()
                }}" +
                    "\t\t->\t$code\t${parameter(0).pad()}\t${parameter(1).pad()}\t${parameter(2).pad()}" +
                    "\texecuting: ${line?.lineNumber.toString().padStart(
                        4,
                        ' '
                    )}: ${line?.src?.padEnd(40, ' ')}" +
                    "\tast: ${(
                        line?.ast?.toString(short = true)?.replace("\n", ";")
                            ?: ""
                        ).padStart(30, ' ')}" +
                    "\tassembler: ${line?.assembler}"
            )
        } catch (e: Exception) {
            println(
                "[intCode] <$instructionPointer>\topcode: ${instruction.toString().padEnd(
                    7,
                    ' '
                )}\tError resovling parmeters (todo fix lol)"
            )
        }
    }
    return when (code) {
        1 -> this.copy(
            instructionPointer = instructionPointer + 4,
            tape = tape.write(writeParameter(2), parameter(0) + parameter(1))
        )
        2 -> this.copy(
            instructionPointer = instructionPointer + 4,
            tape = tape.write(writeParameter(2), parameter(0) * parameter(1))
        )
        3 -> {
            waitingForInput?.send(Unit)
            this.copy(
                instructionPointer = instructionPointer + 2,
                tape = tape.write(writeParameter(0), input.receive())
            )
        }
        4 -> {
            if (printOutput) {
                println(parameter(0))
            }
            output.send(parameter(0))
            this.copy(
                instructionPointer = instructionPointer + 2
            )
        }
        5 -> this.copy(
            instructionPointer = if (parameter(0) != 0) parameter(1).toInt() else instructionPointer + 3
        )
        6 -> this.copy(
            instructionPointer = if (parameter(0) == 0) parameter(1).toInt() else instructionPointer + 3
        )
        7 -> {
            this.copy(
                instructionPointer = instructionPointer + 4,
                tape = tape.write(
                    writeParameter(2),
                    if (parameter(0) < parameter(1)) 1 else 0
                )
            )
        }
        8 -> {
            this.copy(
                instructionPointer = instructionPointer + 4,
                tape =tape.write(
                    writeParameter(2),
                    if (parameter(0) == parameter(1)) 1 else 0
                )
            )
        }
        9 -> {
            this.copy(
                instructionPointer = instructionPointer + 2,
                relativeBaseOffset = relativeBaseOffset + parameter(0)
            )
        }
        11 -> this.copy(
            instructionPointer = instructionPointer + 4,
            tape = tape.write(writeParameter(2), parameter(0) / parameter(1))
        )
        12 -> this.copy(
            instructionPointer = instructionPointer + 4,
            tape = tape.write(writeParameter(2), parameter(0) % parameter(1))
        )
        13 -> this.copy(
            instructionPointer = instructionPointer + 4,
            tape = tape.write(
                writeParameter(2),
                parameter(0).toFloat().pow(parameter(1)).toInt()
            )
        )
        else -> error("invalid opcode=${tape.read(instructionPointer)} at position=$instructionPointer")
    }
}

data class Result(
    val lastInstructionPointer: Int,
    val tape: Tape,
    val output: List<Int>
)

fun Tape.runProgram(
    input: Queue<Int>,
    metaInformation: Map<Int, Assembler.Line> = emptyMap(),
    debug: Boolean = false,
    printOutput: Boolean = false
): Result {
    val channel = Channel<Int>(input.size)
    input.forEach { channel.trySendBlocking(it) }
    channel.close()

    return this.runProgram(channel, metaInformation, debug, printOutput)
}

fun Tape.runProgram(
    input: ReceiveChannel<Int> = run {
        val channel = Channel<Int>(); channel.close(); channel
    },
    metaInformation: Map<Int, Assembler.Line> = emptyMap(),
    debug: Boolean = false,
    printOutput: Boolean = false
): Result = runBlocking {
    val output = Channel<Int>(100)
    var res = State(0, this@runProgram.toMutableList())

    val toListJob = async {
        output.toList()
    }

    while (!res.halted) {
        res = res.runOpcode(
            input,
            output,
            debug = debug,
            metaInformation = metaInformation,
            printOutput = printOutput
        )
    }

    output.close()

    val ret = Result(
        lastInstructionPointer = res.instructionPointer,
        tape = res.tape,
        output = toListJob.await()
    )
    ret
}

data class RunningResult(
    var halted: Boolean,
    val output: Channel<Int>,
    var tape: Tape,
    var instructionPointer: Int,
    val haltedChannel: Channel<Boolean> = Channel()
)

suspend fun Tape.startProgram(
    input: ReceiveChannel<Int>,
    waitingForInput: Channel<Unit>? = null,
    debug: Boolean = false
): RunningResult {
    val ret = RunningResult(
        halted = false,
        haltedChannel = Channel(),
        output = Channel(Channel.UNLIMITED),
        tape = this@startProgram,
        instructionPointer = 0
    )

    GlobalScope.launch {
        var res = State(0, this@startProgram.toMutableList())

        while (!res.halted) {
            res = res.runOpcode(input, ret.output, waitingForInput, debug = debug)

            ret.halted = res.halted
            ret.tape = res.tape
            ret.instructionPointer = res.instructionPointer
        }
        ret.haltedChannel.send(true)
        if (!ret.haltedChannel.isClosedForReceive && !ret.haltedChannel.isClosedForSend) {
            ret.haltedChannel.close()
        }
        ret.output.close()
    }

    return ret
}

fun String.toTape() =
    this
        .split(",")
        .toIntegers() + (0..100000).map { 0}
//        .mapIndexed { index, i -> index.toLong() to i }
//        .toMap()

suspend fun RunningResult.receive() = select<Int?> {
    output.onReceive {
        it
    }
    haltedChannel.onReceive {
        null
    }
}

fun Assembler.Program.runProgram(
    input: Queue<Int>,
    debug: Boolean = false,
    printOutput: Boolean = false
): Result {
    return this.code.toTape()
        .runProgram(
            input = input,
            metaInformation = this.metaInformation,
            debug = debug,
            printOutput = printOutput
        )
}

fun ReceiveChannel<*>.cancelConsumed(cause: Throwable?) {
    cancel(cause?.let {
        it as? CancellationException ?: CancellationException("Channel was consumed, consumer had failed", it)
    })
}

internal fun ReceiveChannel<*>.consumes(): CompletionHandler = { cause: Throwable? ->
    cancelConsumed(cause)
}

@OptIn(InternalCoroutinesApi::class, ExperimentalCoroutinesApi::class, DelicateCoroutinesApi::class)
fun <E, R> ReceiveChannel<E>.map(
    context: CoroutineContext = Dispatchers.Unconfined,
    transform: suspend (E) -> R
): ReceiveChannel<R> =
    GlobalScope.produce(context, onCompletion = consumes()) {
        consumeEach {
            send(transform(it))
        }
    }


//fun <E : Number> List<E>.runProgram(
//    input: Channel<E> = run {
//        val channel = Channel<E>(); channel.close(); channel
//    }
//): Result {
//    return runProgram(input.map { it.toInt() }, printOutput = true)
//}

fun <E : Number> List<E>.toTape() =
    this
        .mapIndexed { index: Int, value: E -> value.toLong().toInt() } + (0..100000).map { 0 }
//        .toMap()
