package me.reckter.aoc.tracer

val Vec3IntClass = """
	struct Vec3 {
		x: Fraction
		y: Fraction
		z: Fraction
	}
	
	
	fun addVec3(a: Vec3, b: Vec3): Vec3 {
		return Vec3(
			addFrac(a.x,b.x), 
			addFrac(a.y,b.y),
			addFrac(a.z,b.z)
		)
	}
	
	fun subVec3(a: Vec3, b: Vec3): Vec3 {
		return Vec3(
			subFrac(a.x,b.x), 
			subFrac(a.y,b.y),
			subFrac(a.z,b.z)
		)
	}
	
	fun scaleVec3(a: Vec3, scale: Fraction): Vec3 {
		return Vec3(
			mulFrac(a.x, scale),
			mulFrac(a.y, scale),
			mulFrac(a.z, scale)
		)
	}
	
	fun shrinkVec3(a: Vec3, scale: Fraction): Vec3 {
		return Vec3(
			divFrac(a.x, scale),
			divFrac(a.y, scale),
			divFrac(a.z, scale)
		)
	}
	
	fun lengthSquaredVec3(a: Vec3): Fraction {
		val x = mulFrac(a.x, a.x)
		val y = mulFrac(a.y, a.y)
		val z = mulFrac(a.z, a.z)
		
		val ret = addFrac(addFrac(x, y), z)
		free(x)
		free(y)
		free(z)
		return ret
	}
	
	fun lengthVec3(a: Vec3): Fraction {
		return sqrtFrac(lengthSquaredVec3(a))
	}
	
	
	fun mulVec3(a: Vec3, b: Vec3): Vec3 {
		return Vec3(
			mulFrac(a.x, b.x),
			mulFrac(a.y, b.y),
			mulFrac(a.z, b.z)
		)
	}
	
	fun dotVec3(a: Vec3, b: Vec3): Fraction {
		val x = mulFrac(a.x, b.x)
		val y = mulFrac(a.y, b.y)
		val z = mulFrac(a.z, b.z)
		
		val ret =  addFrac(addFrac(x, y), z)
		free(x)
		free(y)
		free(z)
		return ret
	}
	
	fun crossVec3(a: Vec3, b: Vec3): Vec3 {
		val x1 = mulFrac(a.y, b.z)
		val x2 = mulFrac(a.z, b.y)
		
		val y1 = mulFrac(a.z, b.x)
		val y2 = mulFrac(a.x, b.z)
		
		val z1 = mulFrac(a.x, b.y)
		val z2 = mulFrac(a.y, b.x)
		
		val ret = Vec3(
			subFrac(x1, x2),
			subFrac(y1, y2),
			subFrac(z1, z2)
		)
		free(x1)
		free(x2)
		free(y1)
		free(y2)
		free(z1)
		free(z2)
		
		return ret
//		return Vec3(
//			subFrac(mulFrac(a.y, b.z), mulFrac(a.z, b.y)),
//			subFrac(mulFrac(a.z, b.x), mulFrac(a.x, b.z)),
//			subFrac(mulFrac(a.x, b.y), mulFrac(a.y, b.x))
//		)
	}
	
	val ONE = Fraction(1,0)
	
	fun unitVec3(a: Vec3): Vec3 {
		val len = lengthVec3(a)
		val factor = divFrac(ONE, len)
	
		val ret = scaleVec3(a, factor)
		free(len)
		free(factor)
		return ret
//		return scaleVec3(a, divFrac(Fraction(1,0), lengthVec3(a)))
	}
	
	
	fun clamp(it: int, min: int, max: int): int {
		if (it < min) {
			return min
		}
		if(it > max) {
			return max
		}
		return it
	}
	
	// COLOR FUNCIONS
	
	val COLOR_FRACTION = Fraction(255, MAX_INT - 4) 
	fun outputColor(color: Vec3) {
		val ir = mulFrac(color.x, COLOR_FRACTION)
		val ig = mulFrac(color.y, COLOR_FRACTION)
		val ib = mulFrac(color.z, COLOR_FRACTION)
		
		output(clamp(ir.integer,0,255))
		output(clamp(ig.integer,0,255))
		output(clamp(ib.integer,0,255))
		
		free(ir)
		free(ig)
		free(ib)
		return
	}
	
"""
