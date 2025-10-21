package me.reckter.aoc.tracer

val HittableIntClass = """
	struct HitRecord {
		t: Fraction
		point: Vec3
		normal: Vec3
		frontFace: bool
	}
	
	struct Hittable {
		// hittable, ray, tMin, tMax, record
		hit: (Ray, Interval, HitRecord) -> bool
	}
	
	val ZERO = Fraction(0,0)
	val ORIGIN = Vec3(Fraction(0,0), Fraction(0,0), Fraction(0,0))

	fun Sphere(center: Vec3, radius: Fraction): Hittable {
		
		fun hitSphere(ray: Ray, interval: Interval, record: HitRecord): bool {
			val oc = subVec3(center, ray.origin)
			val a = lengthSquaredVec3(ray.direction)
			val h = dotVec3(ray.direction, oc)
			val c = subFrac(lengthSquaredVec3(oc), mulFrac(radius, radius))
			
			val discriminant = subFrac(mulFrac(h,h), mulFrac(a, c))
			if( discriminant.integer < 0 | discriminant.fraction < 0) {
				return false
			}
			
			val sqrtd = sqrtFrac(discriminant)
			val root = divFrac(subFrac(h, sqrtd), a)
			
			if(intervalContains(interval, root)) {
				val hitPoint = atRay(ray, root)
				val outwardNormal = shrinkVec3(subVec3(hitPoint, center), radius)
				
				val frontFace = compFrac(dotVec3(ray.direction, outwardNormal), ZERO) < 0
				
				val normal = outwardNormal
				if(!frontFace) {
					normal = subVec3(ORIGIN, normal)
				}
				record.t  = root
				record.point = hitPoint
				record.normal = normal
				record.frontFace = frontFace
				return true
			}
			return false
		}
		
		return Hittable(hitSphere)
	}
"""