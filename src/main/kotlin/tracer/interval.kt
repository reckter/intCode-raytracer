package me.reckter.aoc.tracer

val IntervalIntClass = """
	
	struct Interval {
		min: Fraction
		max: Fraction
	}

	fun intervalContains(interval: Interval, value: Fraction): bool {
		return gtFrac(value, interval.min) & ltFrac(value, interval.max)
	}

	fun intervalSize(interval: Interval): Fraction {
		return subFrac(interval.max, interval.min)
	}
	
	val MAX = Fraction(MAX_INT,MAX_INT)
	val MIN = Fraction(MIN_INT,MIN_INT)
	val EMPTY = Interval(MAX,MIN)
	val UNIVERSE = Interval(MIN,MAX)
"""