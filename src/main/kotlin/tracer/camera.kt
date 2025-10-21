package me.reckter.aoc.tracer

val CameraIntClass = """
	struct Camera {
		aspectRatio: Fraction
		imageWidth: int
		samplesPerPixel:int
		 
		// "privates"
		_imageHeight: int   // Rendered image height
		_origin: Vec3         // Camera center
		_pixel00Location: Vec3    // Location of pixel 0, 0
		_pixelDeltaHorizontal: Vec3  // Offset to pixel to the right
		_pixelDeltaVertical: Vec3  // Offset to pixel below
		_sampleFactor: Fraction
	}

	val zero = Fraction(0,0)
	
	fun createCamera(aspectRatio:Fraction, imageWidth: int, samplesPerPixel: int): Camera {
		val focusLength = Fraction(1,0)
		val imageHeightFrac = divFrac(Fraction(imageWidth,0), aspectRatio)
		val imageHeight = imageHeightFrac.integer
		
		val viewPortHeight = Fraction(2,0)
		val viewPortWidth = mulFrac(divFrac(Fraction(imageWidth,0), Fraction(imageHeight,0)), viewPortHeight)
		val origin = Vec3(Fraction(0,0), Fraction(0,0), Fraction(0,0))
		
		val horizontal = Vec3(viewPortWidth, Fraction(0,0), Fraction(0,0))
		val vertical = Vec3(Fraction(0,0), subFrac(zero, viewPortHeight), Fraction(0,0))
		
		val pixelDeltaHorizontal = shrinkVec3(horizontal, Fraction(imageWidth,0))
		val pixelDeltaVertical = shrinkVec3(vertical, Fraction(imageHeight,0))
		
		val upperLeft = subVec3(
			subVec3(
				subVec3(
					origin,
					Vec3(Fraction(0,0), Fraction(0,0), focusLength)
				), 
				shrinkVec3(vertical, Fraction(2,0))
			),
			shrinkVec3(horizontal, Fraction(2,0))
		)
		
		val pixel00Location = addVec3(upperLeft, shrinkVec3(addVec3(pixelDeltaHorizontal, pixelDeltaVertical), Fraction(2,0)))
		
		val sampleFraction = divFrac(Fraction(1,0), Fraction(samplesPerPixel,0))
		return Camera(
			aspectRatio,
			imageWidth,
			samplesPerPixel,
			
			imageHeight,
			origin,
			pixel00Location,
			pixelDeltaHorizontal,
			pixelDeltaVertical,
			sampleFraction
		)
	}
	
	fun cameraRender(camera: Camera, world: Hittable) {
		val y = 0
		output(camera.imageWidth)
		output(camera._imageHeight)
		
		while(y < camera._imageHeight) {
			val x = 0
			reportHeap()
			while(x < camera.imageWidth) {
//				debugOutput(y)
//				debugOutput(x)

				val color = Vec3(ZERO,ZERO,ZERO)
				val sampleNum = 0
				while(sampleNum < camera.samplesPerPixel) {
					sampleNum = sampleNum + 1
					val ray = cameraGetRay(camera, x, y)
					val nextColor = rayColor(ray, world)
					val oldColor = color
					color = addVec3(color, nextColor)
					
//					free(oldColor.x)
//					free(oldColor.y)
//					free(oldColor.z)
//					free(oldColor)
					free(nextColor.x)
					free(nextColor.y)
					free(nextColor.z)
					free(nextColor)
					free(ray.direction.x)
					free(ray.direction.y)
					free(ray.direction.z)
					free(ray.direction)
					free(ray)
					
				}
//				debugOutput(color.x.integer)
//				debugOutput(color.x.fraction)
				color = scaleVec3(color, camera._sampleFactor)
//				debugOutput(color.x.integer)
//				debugOutput(color.x.fraction)
				
				outputColor(color)
				
				free(color.x)
				free(color.y)
				free(color.z)
				free(color)
				
				reportProgress()
				x = x + 1
			}
			output(-1)
			y = y + 1
		}
		output(-10)
		reportHeap()
		return
	}
	
	
	fun cameraGetRay(camera:Camera, x: int, y: int): Ray {
		val randX = randomNextFraction()
		val randXOffset = subFrac(randX, HALF)
		val randY = randomNextFraction()
		val randYOffset = subFrac(randY, HALF)
		
		val pixelCenter = addVec3(
			camera._pixel00Location,
			addVec3(
				scaleVec3(
					camera._pixelDeltaHorizontal,
					addFrac(Fraction(x,0), randXOffset)
//					Fraction(x,0) 
				),
				scaleVec3(
					camera._pixelDeltaVertical,
//					Fraction(y,0)
					addFrac(Fraction(y,0), randYOffset)
				)
			)
		)
		
		free(randX)
		free(randY)
		free(randXOffset)
		free(randYOffset)
		
		val direction = subVec3(pixelCenter, camera._origin)
				
		return Ray(camera._origin, direction)	
	}
	
	fun rayColor(ray: Ray, world: Hittable): Vec3 {
		val hit = HitRecord(zero, ORIGIN, ORIGIN, false)
		val didHit = world.hit(ray, UNIVERSE, hit)
		if(didHit) {
			val n = hit.normal
			return shrinkVec3(
				Vec3(addFrac(n.x, ONE), addFrac(n.y, ONE), addFrac(n.z, ONE)),
				TWO
			)
		}
		
		val unitDirection = unitVec3(ray.direction)
		val a = mulFrac(HALF, addFrac(unitDirection.y, Fraction(1,0)))
		val sky = Vec3(HALF, ${.7.intFraction()}, Fraction(1,0))
		val ground = Vec3(HALF, HALF, HALF)
		val ret = addVec3(scaleVec3(sky, subFrac(Fraction(1,0), a)), scaleVec3(ground, a))
		
		free(hit)
		free(unitDirection.x)
		free(unitDirection.y)
		free(unitDirection.z)
		free(unitDirection)
		free(a)
		free(sky.y)
		free(sky.z)
		free(sky)
		free(ground)
		
		return ret
	}
"""