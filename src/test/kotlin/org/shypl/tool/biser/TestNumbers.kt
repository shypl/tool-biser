package org.shypl.tool.biser

import org.shypl.tool.io.ArrayByteBuffer
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals

class TestNumbers {
	/**
	 * Границы диапазонов компактной записи и ожидаемая длина значения на границе.
	 */
	private val intBounds = listOf(
		Int.MIN_VALUE to 5,
		-33554434 to 5,
		-33554433 to 4,
		-2 to 4,
		-1 to 1,
		0 to 1,
		127 to 1,
		128 to 2,
		16511 to 2,
		16512 to 3,
		2113663 to 3,
		2113664 to 4,
		270549119 to 4,
		270549120 to 4,
		404766847 to 4,
		404766848 to 4,
		471875711 to 4,
		471875712 to 5,
		Int.MAX_VALUE to 5
	)
	
	@Test
	fun intBoundsSize() {
		for ((value, size) in intBounds) {
			assertEquals(size, encodeBiser { writeInt(value) }.size, "Int $value")
		}
	}
	
	@Test
	fun intAroundBounds() {
		for ((bound, _) in intBounds) {
			for (d in -3..3) {
				val value = bound + d
				assertEquals(value, roundTrip(value, Encoders.INT, Decoders.INT), "Int $value")
				assertEquals(value.toLong(), roundTrip(value.toLong(), Encoders.LONG, Decoders.LONG), "Long $value")
			}
		}
	}
	
	@Test
	fun intRandom() {
		val random = Random(42)
		repeat(200_000) {
			val value = when (it % 3) {
				0    -> random.nextInt()
				1    -> random.nextInt(-100_000, 1_000_000)
				else -> random.nextInt(0, 16512)
			}
			assertEquals(value, roundTrip(value, Encoders.INT, Decoders.INT), "Int $value")
		}
	}
	
	@Test
	fun longBounds() {
		val bounds = listOf(
			Long.MIN_VALUE to 9,
			Int.MIN_VALUE.toLong() to 9,
			-33554434L to 9,
			-33554433L to 4,
			-1L to 1,
			0L to 1,
			471875711L to 4,
			471875712L to 9,
			Int.MAX_VALUE.toLong() to 9,
			Long.MAX_VALUE to 9
		)
		for ((bound, size) in bounds) {
			assertEquals(size, encodeBiser { writeLong(bound) }.size, "Long $bound")
			for (d in -3L..3L) {
				val value = bound + d
				assertEquals(value, roundTrip(value, Encoders.LONG, Decoders.LONG), "Long $value")
			}
		}
	}
	
	@Test
	fun longRandom() {
		val random = Random(42)
		repeat(200_000) {
			val value = when (it % 3) {
				0    -> random.nextLong()
				1    -> random.nextInt().toLong()
				else -> random.nextLong(-100_000, 1_000_000)
			}
			assertEquals(value, roundTrip(value, Encoders.LONG, Decoders.LONG), "Long $value")
		}
	}
	
	@Test
	fun doubleRandom() {
		val random = Random(42)
		repeat(10_000) {
			val value = Double.fromBits(random.nextLong())
			assertEquals(value.toRawBits(), roundTrip(value, Encoders.DOUBLE, Decoders.DOUBLE).toRawBits())
		}
	}
	
	@Test
	fun everyFirstByteIsReadable() {
		repeat(256) {
			val data = bytes(it, 0, 0, 0, 0, 0, 0, 0, 0)
			ByteBufferBiserReader(ArrayByteBuffer(data)).readInt()
			ByteBufferBiserReader(ArrayByteBuffer(data)).readLong()
		}
	}
}
