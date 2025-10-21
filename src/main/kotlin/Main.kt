package me.reckter.aoc

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.runBlocking
import me.reckter.aoc.compiler.Compiler
import me.reckter.aoc.intcode.Action
import me.reckter.aoc.intcode.getAction
import me.reckter.aoc.intcode.speed.getAction
import me.reckter.aoc.intcode.speed.startProgram
import me.reckter.aoc.intcode.speed.toSpeedTape
import me.reckter.aoc.tracer.CameraIntClass
import me.reckter.aoc.tracer.DEBUG_MESSAGE_MARKER
import me.reckter.aoc.tracer.DebugUtilsInt
import me.reckter.aoc.tracer.DoubleIntClass
import me.reckter.aoc.tracer.HitListIntClass
import me.reckter.aoc.tracer.HittableIntClass
import me.reckter.aoc.tracer.IntervalIntClass
import me.reckter.aoc.tracer.RandomUtilInt
import me.reckter.aoc.tracer.RayIntClass
import me.reckter.aoc.tracer.Vec3IntClass
import me.reckter.aoc.tracer.intFraction
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.time.measureTime

fun main() {
	val code = """
		$DoubleIntClass
		$Vec3IntClass
		$IntervalIntClass
		$DebugUtilsInt
		$RayIntClass
		$HittableIntClass
		$HitListIntClass
		$CameraIntClass
		$RandomUtilInt
		
		val aspectRatio = divFrac(Fraction(16,0), Fraction(9,0))
		val imageWidth = 100
		val camera = createCamera(aspectRatio, imageWidth, 10)
		
		val world = World()
		addToHitList(world, Sphere(Vec3(Fraction(0,0), Fraction(0,0), Fraction(-1,0)), ${.5.intFraction()}))
		addToHitList(world, Sphere(Vec3(Fraction(0,0), ${(-100.5).intFraction()}, Fraction(-1,0)), Fraction(100,0)))
		
		cameraRender(camera,world.hittable)
	""".trimIndent()

	val time = measureTime {
		val programm = Compiler.compile(code, extendedInstructionSet = true)
		val input = Channel<Int>()
		val waitForInput = Channel<Unit>()
		val res = mutableListOf<Int>()
		runBlocking {
			val result = programm.code.toSpeedTape()
				.startProgram(input, waitForInput, metaInformation = programm.metaInformation, debug = false)
			var end = false
			var inDebugMessage = false
			val debugMessage = mutableListOf<Int>()
			while (!end) {
				when (val action = result.getAction(waitForInput)) {
					is Action.WaitForInput -> {
						error("should not wait for input")
					}

					is Action.Output -> {
						if (action.out == -99000) {
							println("null pointer exception!")
						}
						if (action.out == -99001) {
							println("OOM")
						}
						if (action.out == 9980) {
							println("negative square root!")
						}
						if (action.out == DEBUG_MESSAGE_MARKER) {
							inDebugMessage = !inDebugMessage
							if (!inDebugMessage) {
								handleDebugMessage(debugMessage)
								debugMessage.clear()
							}
						} else {
							if (inDebugMessage) {
								debugMessage.add(action.out.toInt())
							} else {
								res.add(action.out)
							}
						}
					}

					is Action.End -> {
						end = true
					}
				}
			}
			result.state.calledFunctions
				.entries
				.sortedBy { it.value }
				.forEach {
					println("called function: ${it.key} ${it.value} times")
				}
			println()
			result.state.timeInFunction
				.entries
				.sortedBy { it.value }
				.forEach {
					val called = result.state.calledFunctions[it.key] ?: 1
					println("time in function: ${it.key} ${it.value}; ${it.value.toDouble() / called} per call")
				}
		}


		val pixels = res
			.drop(2)
			.takeWhile { it != -10 }
			.dropLast(1)
			.splitAt { it < 0 }
			.map { it.chunked(3).map { it.toList() } }

		val img = BufferedImage(pixels.first().size, pixels.size, BufferedImage.TYPE_INT_RGB)

		pixels.forEachIndexed { y, row ->
			row.forEachIndexed { x, pixel ->
				val r = pixel[0].toInt()
				val g = pixel[1].toInt()
				val b = pixel[2].toInt()
				img.setRGB(x, y, (r shl 16) or (g shl 8) or b)
			}
		}
		ImageIO.write(img, "PNG", File("out.png"))
	}
	println("took $time")

}

var progress = 0

fun handleDebugMessage(debugMessage: List<Int>) {
	val type = debugMessage.first()
	when (type) {
		0 -> {
			progress++;
//			printProgress()
		}

		1 -> {
			printProgress()
			println("heap pointer at ${debugMessage[1]}")
		}

		2 -> {
			println(debugMessage[1])
		}

		else -> error("invalid debug message: $debugMessage")
	}
}

fun printProgress() {
	println("$progress / ${256 * 256}")
}
