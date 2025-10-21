package me.reckter.aoc.tracer


val RandomUtilInt = """
	
	val random_seed = 0 // TODO: randomize?
	val random_multiplier = 8485 // input() //0x5DEE //CE66D
	val random_addend = 0xB
	val random_mask = 32768
	
	fun randomNextInt(): int {
		val nextSeed: int = random_seed * random_multiplier + random_addend
		nextSeed = ((nextSeed % random_mask) + random_mask) % random_mask
		random_seed = nextSeed
		return nextSeed
	} 
	
	fun randomNextFraction(): Fraction {
		val fraction = randomNextInt()
		return Fraction(0,fraction)
	} 
	                       
""".trimIndent()
