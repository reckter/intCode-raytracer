package me.reckter.aoc.tracer

val HitListIntClass = """
	
	struct HitList {
		hittables: Hittable[]
		// hittable, ray, interval, record
		hittable: Hittable
	}
	
	fun addToHitList(hitList: HitList, hittable: Hittable) {
		val i = 0
		while(i < lengthOfArray(hitList.hittables)) {
			if(hitList.hittables[i] == null) {
				hitList.hittables[i] = hittable
				return
			}
			i += 1
		}
		return 
	}
	
	fun World(): HitList {
		val hittables: Hittable[] = new Hittable(10)
		
		fun hit(ray: Ray, interval: Interval, record: HitRecord): bool {
			val closestSoFar = Interval(interval.min, interval.max)
			val i = 0
			val hitAny = false
			while(i < lengthOfArray(hittables)) {
				if(hittables[i] != null) {
					val hit = hittables[i].hit(ray, closestSoFar, record)
					if(hit)  {
						closestSoFar.max = record.t
						hitAny = true
					}
				}
				i += 1
			}
			return hitAny
		}
		
		return HitList(hittables, Hittable(hit))
	}
	
""".trimIndent()