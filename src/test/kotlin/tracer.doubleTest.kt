import me.reckter.aoc.compiler.Compiler
import me.reckter.aoc.intcode.speed.runProgram
import me.reckter.aoc.tracer.DoubleIntClass
import java.util.ArrayDeque
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlin.test.Test
import kotlin.test.assertEquals


fun runForTest(code: String, input: List<Int>, debug: Boolean = false): List<Int> {
	val programm = Compiler.compile(code, extendedInstructionSet = true)
	val result = programm.runProgram(ArrayDeque(input.map { it }), debug)

	return result.output.map { it }
}

val INT_MAX = 32767
fun doubleToFrac(a: Double): Pair<Int, Int> {
	val int = a.toInt()
	return int to ((a - int) * INT_MAX).roundToInt()
}

class DoubleTest {
	@Test
	fun `fractions should add together`() {
		val adder = """
			$DoubleIntClass
			
			val a = Fraction(input(), input())
			
			val b = Fraction(input(), input())
			
			val c = addFrac(a,b)
			
			output(c.integer)
			output(c.fraction)
		""".trimIndent()

		fun testAdder(a: Double, b: Double, result: Double = a + b) {
			val aFrac = doubleToFrac(a)
			val bFrac = doubleToFrac(b)
			val resultFrac = doubleToFrac(result)

			assertEquals(
				expected = listOf(resultFrac.first, resultFrac.second),
				actual = runForTest(adder, listOf(aFrac.first, aFrac.second, bFrac.first, bFrac.second))
			)

		}

		testAdder(1.0, 2.0)
		testAdder(1.0, -2.0)
		testAdder(-1.0, 2.0)
		testAdder(-1.0, -2.0)
		testAdder(-1.8, 4.0)
		testAdder(-1.8, 1.2, -0.60001)
		testAdder(-0.8, -0.8, -1.60001)
		testAdder(123.0, 351.0)
		testAdder(0.1, 0.2)
		testAdder(0.1, -0.2, -0.09999)
		testAdder(0.01, 0.02)
		testAdder(0.001, 0.002, 0.00301)
		testAdder(1.23, 14142.1351)
		testAdder(1.23, -14142.1351, -14140.90513)
	}

	@Test
	fun `fractions should sub together`() {
		val subtractor = """
			$DoubleIntClass
			
			val a = Fraction(input(), input())
			
			val b = Fraction(input(), input())
			
			val c = subFrac(a,b)
			
			output(c.integer)
			output(c.fraction)
		""".trimIndent()

		fun testSub(a: Double, b: Double, result: Double = a - b) {
			val aFrac = doubleToFrac(a)
			val bFrac = doubleToFrac(b)
			val resultFrac = doubleToFrac(result)

			assertEquals(
				expected = listOf(resultFrac.first, resultFrac.second),
				actual = runForTest(
					subtractor,
					listOf(aFrac.first, aFrac.second, bFrac.first, bFrac.second),
					debug = true
				)
			)

		}


		testSub(1.0, 2.0)
		testSub(1.0, -2.0)
		testSub(-1.0, 2.0)
		testSub(-1.0, -2.0)
		testSub(-1.8, 4.0)
		testSub(-1.8, 1.2)
		testSub(-0.8, -0.8)
		testSub(123.0, 351.0)
		testSub(0.1, 0.2, -0.09999)
		testSub(0.1, -0.2)
		testSub(0.01, 0.02, -0.00999)
		testSub(0.001, 0.002)
		testSub(1.23, 14142.1351, -14140.90513)
		testSub(1.23, -14142.1351)
	}

	@Test
	fun `fractions should sqrt together`() {
		val multiplicator = """
			$DoubleIntClass
			
			val a = Fraction(input(), input())
			
			val c = sqrtFrac(a)
			
			output(c.integer)
			output(c.fraction)
		""".trimIndent()

		fun testSqrt(a: Double, difference: Pair<Int, Int> = 0 to 0) {
			val aFrac = doubleToFrac(a)
			val res = runForTest(
				multiplicator,
				listOf(aFrac.first, aFrac.second),
			)
			val resultFrac = doubleToFrac(sqrt(a))
			val resultWithDifference = resultFrac.first + difference.first to resultFrac.second + difference.second

			assertEquals(
				expected = listOf(resultWithDifference.first, resultWithDifference.second),
				actual = res,

				"expected sqrt($a) to be $resultWithDifference"
			)

		}


		testSqrt(1.0)
		testSqrt(0.1, 0 to 5)
		testSqrt(1.8)
		testSqrt(123.0, 0 to -1)
		testSqrt(0.01, 0 to 18)
		testSqrt(0.001, 0 to 50)
		testSqrt(1.23, 0 to 1)
		testSqrt(0.0)
	}

	@Test
	fun `fractions should div together`() {
		val divider = """
			$DoubleIntClass
			
			val a = Fraction(input(), input())
			
			val b = Fraction(input(), input())
			
			val c = divFrac(a,b)
			
			output(c.integer)
			output(c.fraction)
		""".trimIndent()

		data class Fraction(
			var integer: Int = 0,
			var fraction: Int = 0

		)

		fun compFrac(a: Fraction, b: Fraction): Int {
			if (a.integer > b.integer) {
				return 1
			}
			if (a.integer < b.integer) {
				return -1
			}
			if (a.fraction > b.fraction) {
				return 1
			}
			if (a.fraction < b.fraction) {
				return -1
			}
			return 0
		}

		fun gtFrac(a: Fraction, b: Fraction): Boolean {
			if (compFrac(a, b) >= 0) {
				return true
			}
			return false
		}


		val POWERS_OF_TWO = listOf(1, 2, 4, 8, 16, 32, 64, 128, 256, 512, 1024, 2048, 4096, 8192, 16384, 32768)

		val MIN_INT = -32768
		val MAX_INT = 32767
		fun normalizeFrac(a: Fraction) {
			if (a.fraction < MIN_INT || a.fraction == MIN_INT) {
				a.integer = a.integer - 1
				a.fraction = a.fraction - MIN_INT // on real hardware this needs to be different lol
			}
			if (a.fraction > MAX_INT || a.fraction == MAX_INT) {
				a.integer = a.integer + 1
				a.fraction = a.fraction - MAX_INT // on real hardware this needs to be different lol
			}
			if ((a.integer < 0) && (a.fraction > 0)) {
				a.integer = a.integer + 1
				a.fraction = a.fraction - MAX_INT
			}
			if ((a.integer > 0) && (a.fraction < 0)) {
				a.integer = a.integer - 1
				a.fraction = a.fraction - MIN_INT
			}
		}

		fun mulFracPart(a: Int, b: Int): Fraction {
			val ret = Fraction()
			val upperA = a / 256
			val upperB = b / 256
			val lowerA = a - (upperA * 256)
			val lowerB = b - (upperB * 256)

			val Ab = (upperA * lowerB)
			val aB = (upperB * lowerA)

			ret.integer = upperA * upperB
			ret.integer = ret.integer + Ab / 256
			ret.integer = ret.integer + aB / 256

			ret.fraction = lowerA * lowerB
			ret.fraction = ret.fraction + (Ab * 256) % 65536
			ret.fraction = ret.fraction + (aB * 256) % 65536 //(2^16)

			ret.integer = ret.integer * 2

			normalizeFrac(ret)
			return ret
		}

		fun mulFrac(a: Fraction, b: Fraction): Fraction {
			val ret = Fraction()

			val Ab = mulFracPart(a.integer, b.fraction)
			val aB = mulFracPart(a.fraction, b.integer)
			val ab = mulFracPart(a.fraction, b.fraction)

			ret.integer = a.integer * b.integer

			ret.integer = ret.integer + Ab.integer + aB.integer

			ret.fraction = ab.integer + Ab.fraction
			normalizeFrac(ret)
			ret.fraction = ret.fraction + aB.fraction


			normalizeFrac(ret)
			return ret
		}

		fun divFrac(aArg: Fraction, bArg: Fraction): Fraction {
			val res = Fraction()
			val a = Fraction(aArg.integer, aArg.fraction)
			val b = Fraction(bArg.integer, bArg.fraction)

			val isNegative = (a.integer < 0 || a.fraction < 0) xor (b.integer < 0 || b.fraction < 0)

			if (a.fraction < 0 || a.integer < 0) {
				a.integer = -a.integer
				a.fraction = -a.fraction
			}

			if (b.fraction < 0 || b.integer < 0) {
				b.integer = -b.integer
				b.fraction = -b.fraction
			}

			var i = 15
			while (i > -1) {
				res.integer = res.integer + POWERS_OF_TWO[i]
				if (gtFrac(mulFrac(res, b), a)) {
					res.integer = res.integer - POWERS_OF_TWO[i]
				}

				i = i - 1
			}

			i = 15
			while (i > -1) {
				res.fraction = res.fraction + POWERS_OF_TWO[i]
				val current = mulFrac(res, b)
				val isBigger = gtFrac(current, a)
				if (isBigger) {
					res.fraction = res.fraction - POWERS_OF_TWO[i]
				}

				i = i - 1
			}

			if (isNegative) {
				res.integer = -res.integer
				res.fraction = -res.fraction
			}

			return res
		}

		fun testDiv(a: Double, b: Double, difference: Pair<Int, Int> = 0 to 0) {
			val aFrac = doubleToFrac(a)
			val bFrac = doubleToFrac(b)
			val resultFrac = doubleToFrac(a / b)
			val resultWithDifference = resultFrac.first + difference.first to resultFrac.second + difference.second
			val kRes = divFrac(Fraction(aFrac.first, aFrac.second), Fraction(bFrac.first, bFrac.second))

			assertEquals(
				expected = listOf(resultWithDifference.first, resultWithDifference.second),
				actual = runForTest(
					divider,
					listOf(aFrac.first, aFrac.second, bFrac.first, bFrac.second),
				),
				"expected $a / $b to be $resultWithDifference"
			)

		}


		testDiv(1.0, 2.0, 0 to -1)
		testDiv(1.0, -2.0)
		testDiv(-1.0, 2.0)
		testDiv(-1.0, -2.0, 0 to -1)
		testDiv(0.1, 0.2, 0 to 10)
		testDiv(0.1, -0.2, 0 to -11)
		testDiv(-1.0, 0.2, 0 to -15)
		testDiv(1.8, 4.0)
		testDiv(-1.8, 4.0)
		testDiv(-1.8, 1.2, 0 to -2)
		testDiv(-0.8, -0.8, 0 to 1)
		testDiv(123.0, 351.0, 0 to 37)
		testDiv(0.1, -0.2, 0 to -11)
		testDiv(0.01, 0.02, 0 to 127)
		testDiv(0.001, 0.002, 0 to 511)
		testDiv(14142.1351, 1.23, 0 to 5982)
		testDiv(-14142.1351, 1.23, 0 to -5982)
	}

	@Test
	fun `fractions should mul together`() {
		val multiplicator = """
			$DoubleIntClass
			
			val a = Fraction(input(), input())
			
			val b = Fraction(input(), input())
			
			val c = mulFrac(a,b)
			
			output(c.integer)
			output(c.fraction)
		""".trimIndent()

		fun testMul(a: Double, b: Double, result: Double = a * b) {
			val aFrac = doubleToFrac(a)
			val bFrac = doubleToFrac(b)
			val resultFrac = doubleToFrac(result)

			assertEquals(
				expected = listOf(resultFrac.first, resultFrac.second),
				actual = runForTest(
					multiplicator,
					listOf(aFrac.first, aFrac.second, bFrac.first, bFrac.second),
				)
			)

		}


		testMul(1.0, 2.0)
		testMul(1.0, -2.0)
		testMul(-1.0, 2.0)
		testMul(-1.0, -2.0)
		testMul(0.1, 0.2, 0.02)
		testMul(0.1, -0.2, -0.02)
		testMul(-1.0, 0.2)
		testMul(1.8, 4.0, 7.2)
		testMul(-1.8, 4.0)
		testMul(-1.8, 1.2, -2.1599)
		testMul(-0.8, -0.8, 0.63995)
		testMul(123.0, 351.0)
		testMul(0.1, -0.2)
		testMul(0.01, 0.02, 0.00015)
		testMul(0.001, 0.002)
		testMul(1.23, 14142.1351, 17394.54995) // .3 difference to real
		testMul(1.23, -14142.1351, -17394.54995) // .3 difference to real
	}

	@Test
	fun `should corectly allocate Fractions`() {
		val code = """
			$DoubleIntClass
			val i = 0
			
			while(i < 10000) {
				val frac = Fraction(0,0)
				output(frac.integer)
				output(frac.fraction)
				i += 1
			}
		""".trimIndent()

		val result = runForTest(code, emptyList())

		assertEquals(
			expected = (0 .. 19999).map { 0 }.joinToString("\n"),
			actual = result.joinToString("\n")
		)

	}

}