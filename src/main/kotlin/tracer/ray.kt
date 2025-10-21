package me.reckter.aoc.tracer

import kotlin.math.pow

val RayIntClass = """
	struct Ray {
		origin: Vec3
		direction: Vec3
	}
	
	fun atRay(ray: Ray, t: Fraction): Vec3 {
		return addVec3(ray.origin, scaleVec3(ray.direction, t))
	}
	
	
	val MINUS_ONE = Fraction(-1,0)
	val TWO = Fraction(2,0)
	fun hitSphere(ray:Ray, center: Vec3, radius: Fraction): Fraction {
		val oc = subVec3(center, ray.origin)
		val a = lengthSquaredVec3(ray.direction)
		val h = dotVec3(ray.direction, oc)
		val c = subFrac(lengthSquaredVec3(oc), mulFrac(radius, radius))
		
		val discriminant = subFrac(mulFrac(h,h), mulFrac(a, c))
		if( discriminant.integer < 0 | discriminant.fraction < 0) {
			free(oc)
			free(a)
			free(h)
			free(discriminant)
			return MINUS_ONE
		} else {
			val ret = divFrac(subFrac(h, sqrtFrac(discriminant)), a)
			free(oc)
			free(a)
			free(h)
			free(discriminant)
			return ret
		}
	}
	
	val HALF = ${.5.intFraction()}
	val center = Vec3(Fraction(0,0),Fraction(0,0),Fraction(-1,0))
	val ONE = Fraction(1,0)
	
""".trimIndent()


fun Double.intFraction() =
	"Fraction(${this.toInt()}, ${((this - this.toInt()) * 2.0.pow(15)).toInt()})"