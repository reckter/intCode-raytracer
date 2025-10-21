package me.reckter.aoc.tracer


val DoubleIntClass = """
	
	val MAX_INT = 32767 // 2^15 - 1
	val MIN_INT = -32767 // - 2^15 - 1
	struct Fraction {
		integer: int
		fraction: int
	}
	
	fun normalizeFrac(a:Fraction) {
		if(a.fraction < MIN_INT | a.fraction == MIN_INT) {
			a.integer = a.integer - 1
			a.fraction = a.fraction - MIN_INT // on real hardware this needs to be different lol
		}
		if(a.fraction > MAX_INT | a.fraction == MAX_INT) {
			a.integer = a.integer + 1
			a.fraction = a.fraction - MAX_INT // on real hardware this needs to be different lol
		}
		if((a.integer < 0) & (a.fraction > 0)) {
			a.integer = a.integer + 1
			a.fraction = a.fraction - MAX_INT 
		}
		if((a.integer > 0) & (a.fraction < 0)) {
			a.integer = a.integer - 1
			a.fraction = a.fraction - MIN_INT 
		}
		return a
	}
	
	fun addFrac(a: Fraction, b: Fraction): Fraction {
		val ret = Fraction(a.integer + b.integer, a.fraction + b.fraction )
		
		normalizeFrac(ret)
		return ret
	}	
	
	fun subFrac(a: Fraction, b: Fraction): Fraction {
		val ret = Fraction(a.integer - b.integer, a.fraction - b.fraction)

		normalizeFrac(ret)
		return ret
	}
	
	fun mulFracPart(a: int, b: int): Fraction {
		val ret = Fraction(0, 0)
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
		val ret = Fraction(0, 0)
		
		val Ab = mulFracPart(a.integer, b.fraction) 
		val aB = mulFracPart(a.fraction, b.integer) 
		val ab = mulFracPart(a.fraction, b.fraction)
		
		ret.integer = a.integer * b.integer
		ret.integer = ret.integer + Ab.integer + aB.integer 
		
		ret.fraction = ab.integer + Ab.fraction
		normalizeFrac(ret)
		ret.fraction = ret.fraction + aB.fraction
		
		normalizeFrac(ret)
		free(Ab)
		free(aB)
		free(ab)
		return ret
	}
	
	fun compFrac(a: Fraction, b: Fraction): int {
		if(a.integer > b.integer) {
			return 1
		}
		if(a.integer < b.integer) {
			return -1
		}
		if(a.fraction > b.fraction) {
			return 1
		}
		if(a.fraction < b.fraction) {
			return -1
		}
		return 0
	}
	
	fun gtFrac(a: Fraction, b: Fraction): bool {
		if(compFrac(a,b) > 0) {
			return true
		}
		return false
	}
	
	fun ltFrac(a: Fraction, b: Fraction): bool {
		if(compFrac(a,b) < 0) {
			return true
		}
		return false
	}


	
	val POWERS_OF_TWO = new int(16)
	POWERS_OF_TWO[0] = 1
	POWERS_OF_TWO[1] = 2
	POWERS_OF_TWO[2] = 4
	POWERS_OF_TWO[3] = 8
	POWERS_OF_TWO[4] = 16
	POWERS_OF_TWO[5] = 32
	POWERS_OF_TWO[6] = 64
	POWERS_OF_TWO[7] = 128
	POWERS_OF_TWO[8] = 256
	POWERS_OF_TWO[9] = 512
	POWERS_OF_TWO[10] = 1024
	POWERS_OF_TWO[11] = 2048
	POWERS_OF_TWO[12] = 4096
	POWERS_OF_TWO[13] = 8192
	POWERS_OF_TWO[14] = 16384
	POWERS_OF_TWO[15] = 32768

	fun divFrac(aArg: Fraction, bArg:Fraction): Fraction {
		 val a = Fraction(aArg.integer, aArg.fraction)
		 val b = Fraction(bArg.integer, bArg.fraction)

		 val isNegative = (a.integer < 0 | a.fraction < 0) ~ (b.integer < 0 | b.fraction < 0)
		 
		 if (a.fraction < 0 | a.integer < 0) {
			a.integer = a.integer * -1
			a.fraction = a.fraction * -1
		 }

		 if (b.fraction < 0 | b.integer < 0) {
		    b.integer = b.integer * -1
		 	b.fraction = b.fraction * -1
		 }
		 val res = Fraction(0,0)

		 val i = 15
		 while(i > -1) {
		    res.integer = res.integer + POWERS_OF_TWO[i]
			val mult = mulFrac(res, b)
			val isBigger =  gtFrac(mult , a)
		    free(mult)

			if (isBigger) {
				res.integer = res.integer - POWERS_OF_TWO[i]
			}

		    i = i - 1
		 }

		 i = 15
		 while(i > -1) {
			res.fraction = res.fraction + POWERS_OF_TWO[i]
			val mult = mulFrac(res, b)
			if(gtFrac(mult, a)) {
				res.fraction = res.fraction - POWERS_OF_TWO[i]
			}
			free(mult)

			i = i - 1
		 }
		 
		 if(isNegative) {
			res.integer = 0 - res.integer
			res.fraction = 0 - res.fraction
		} 
		free(a)
		free(b)
		return res
	}
	
	
	fun sqrtFrac(a: Fraction): Fraction {
		val rounds = 0
		if(a.integer < 0 | a.fraction < 0) {
			// no negative numbers
			output(-9980)
			asm: HLT
		}
		val res = Fraction(0,0)
		val two = Fraction(2,0)
		val half = divFrac(a, two)
		val guess = a
		val last = Fraction(0,0)
		while (compFrac(guess, last) != 0 & rounds < 20) { // this is good enough as an upper limit right?
			rounds = rounds + 1
			free(last)
			last = guess
			guess = divFrac(addFrac(guess, divFrac(a, guess)), two)
		}
		free(two)
		free(half)
		free(res)
		return guess
	}
""".trimIndent()