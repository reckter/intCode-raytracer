import me.reckter.aoc.compiler.Compiler
import me.reckter.aoc.intcode.speed.runProgram
import me.reckter.aoc.tracer.DoubleIntClass
import me.reckter.aoc.tracer.RandomUtilInt
import java.util.ArrayDeque
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlin.test.Test
import kotlin.test.assertEquals

class RandomTest {
	@Test
	fun `random shout output numbers`() {

		fun pseudoRandomSequence(multiplier: Int): Set<Int> {
			val random_addend = 0xB
			val random_mask = 32768

			//	val MAX_INT = 32767 // 2^15 - 1
			var seed = 0
			val res = mutableSetOf(seed)
			while (true) {
				var nextSeed = seed * multiplier + random_addend
				nextSeed %= random_mask
				seed = nextSeed
				if (seed in res) break
				res.add(seed)
			}
			return res
		}

		val bestSeq = generateSequence(0) { it + 1 }
			.map { it to pseudoRandomSequence(it).count() }
			.take(32768)
			.filter { it.second == 32768 }

//		bestSeq.forEach {
//			println("${it.first}: ${it.second}")
//		}

		val random = """
			$RandomUtilInt
			
			val a = 0
			val first = 0
			while(a < 100000) {
				val next = randomNextInt()
				output(next)
				a = a + 1
			}
		""".trimIndent()

		val output = runForTest(random, listOf(0), debug = false)
		println()
		println(output.joinToString("\n"))

	}

}