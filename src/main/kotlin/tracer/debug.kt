package me.reckter.aoc.tracer

const val DEBUG_MESSAGE_MARKER = -29999
val DebugUtilsInt =
	"""
		fun reportProgress() {
			output($DEBUG_MESSAGE_MARKER)
			output(0)
			output($DEBUG_MESSAGE_MARKER)
			return
		}
		
		fun reportHeap() {
			output($DEBUG_MESSAGE_MARKER)
			output(1)
			output(__freeHeap[0])
			output($DEBUG_MESSAGE_MARKER)
			return
		}

//		
//		fun debugOutput(a: int) {
//			output($DEBUG_MESSAGE_MARKER)
//			output(2)
//			output(a)
//			output($DEBUG_MESSAGE_MARKER)
//			return
//		}
		
	""".trimIndent()