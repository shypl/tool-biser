package org.shypl.tool.biser

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class TestArrays {
	@Test
	fun writeWithOffsetAndSize() {
		val booleans = booleanArrayOf(true, false, true, true, false, true, true, true, false, true, false)
		val bytes = byteArrayOf(1, 2, 3, 4, 5)
		val ints = intArrayOf(1, 200, 3, 40000, 5)
		val longs = longArrayOf(1, Long.MAX_VALUE, 3, Long.MIN_VALUE, 5)
		val doubles = doubleArrayOf(1.0, 2.5, 3.0, -4.0, 5.0)
		
		for (offset in 0..3) {
			for (size in 0..2) {
				assertBytes(encodeBiser { writeBooleanArray(booleans.copyOfRange(offset, offset + size)) }, encodeBiser { writeBooleanArray(booleans, offset, size) })
				assertBytes(encodeBiser { writeByteArray(bytes.copyOfRange(offset, offset + size)) }, encodeBiser { writeByteArray(bytes, offset, size) })
				assertBytes(encodeBiser { writeIntArray(ints.copyOfRange(offset, offset + size)) }, encodeBiser { writeIntArray(ints, offset, size) })
				assertBytes(encodeBiser { writeLongArray(longs.copyOfRange(offset, offset + size)) }, encodeBiser { writeLongArray(longs, offset, size) })
				assertBytes(encodeBiser { writeDoubleArray(doubles.copyOfRange(offset, offset + size)) }, encodeBiser { writeDoubleArray(doubles, offset, size) })
			}
		}
	}
	
	@Test
	fun writeWithOffsetOnly() {
		assertBytes(bytes(2, 0x03), encodeBiser { writeBooleanArray(booleanArrayOf(false, true, true), 1) })
		assertBytes(bytes(2, 3, 4), encodeBiser { writeByteArray(byteArrayOf(1, 2, 3, 4), 2) })
		assertBytes(bytes(2, 3, 4), encodeBiser { writeIntArray(intArrayOf(1, 2, 3, 4), 2) })
		assertBytes(bytes(2, 3, 4), encodeBiser { writeLongArray(longArrayOf(1, 2, 3, 4), 2) })
		assertBytes(encodeBiser { writeDoubleArray(doubleArrayOf(3.0)) }, encodeBiser { writeDoubleArray(doubleArrayOf(1.0, 2.0, 3.0), 2) })
		assertBytes(bytes(0), encodeBiser { writeIntArray(intArrayOf(1, 2), 2) })
	}
	
	@Test
	fun writeInvalidRange() {
		val ranges = listOf(-1 to 1, 0 to -1, 0 to 5, 4 to 1, 5 to 0, 1 to Int.MAX_VALUE, Int.MAX_VALUE to 1)
		for ((offset, size) in ranges) {
			assertFailsWith<BiserWriteException> { encodeBiser { writeBooleanArray(BooleanArray(4), offset, size) } }
			assertFailsWith<BiserWriteException> { encodeBiser { writeByteArray(ByteArray(4), offset, size) } }
			assertFailsWith<BiserWriteException> { encodeBiser { writeIntArray(IntArray(4), offset, size) } }
			assertFailsWith<BiserWriteException> { encodeBiser { writeLongArray(LongArray(4), offset, size) } }
			assertFailsWith<BiserWriteException> { encodeBiser { writeDoubleArray(DoubleArray(4), offset, size) } }
		}
	}
	
	@Test
	fun booleanArrayRoundTrip() {
		for (size in 0..100) {
			val value = BooleanArray(size) { (it * 7 + size) % 3 == 0 }
			val bytes = encodeBiser { writeBooleanArray(value) }
			assertEquals(encodeBiser { writeInt(size) }.size + (size + 7) / 8, bytes.size, "Size $size")
			assertContentEquals(value, decodeBiser(bytes) { readBooleanArray() })
		}
	}
	
	@Test
	fun booleanArrayPadding() {
		assertContentEquals(booleanArrayOf(true), decodeBiser(bytes(1, 0x01)) { readBooleanArray() })
		assertContentEquals(BooleanArray(8) { true }, decodeBiser(bytes(8, 0xFF)) { readBooleanArray() })
		
		assertFailsWith<BiserReadException> { decodeBiser(bytes(1, 0x03)) { readBooleanArray() } }
		assertFailsWith<BiserReadException> { decodeBiser(bytes(3, 0x80)) { readBooleanArray() } }
		assertFailsWith<BiserReadException> { decodeBiser(bytes(9, 0xFF, 0x02)) { readBooleanArray() } }
		assertFailsWith<BiserReadException> { decodeBiser(bytes(1, 0x03)) { readBooleanArray(BooleanArray(1)) } }
		assertFailsWith<BiserReadException> { decodeBiser(bytes(1, 0x03)) { readList(Decoders.BOOLEAN) } }
	}
	
	@Test
	fun readToTargetWithOffset() {
		decodeBiser(encodeBiser { writeBooleanArray(booleanArrayOf(true, true)) }) {
			val target = BooleanArray(4)
			assertEquals(2, readBooleanArray(target, 2))
			assertContentEquals(booleanArrayOf(false, false, true, true), target)
		}
		decodeBiser(encodeBiser { writeByteArray(byteArrayOf(7, 8)) }) {
			val target = ByteArray(4)
			assertEquals(2, readByteArray(target, 2))
			assertContentEquals(byteArrayOf(0, 0, 7, 8), target)
		}
		decodeBiser(encodeBiser { writeIntArray(intArrayOf(7, 8)) }) {
			val target = IntArray(4)
			assertEquals(2, readIntArray(target, 2))
			assertContentEquals(intArrayOf(0, 0, 7, 8), target)
		}
		decodeBiser(encodeBiser { writeLongArray(longArrayOf(7, 8)) }) {
			val target = LongArray(4)
			assertEquals(2, readLongArray(target, 2))
			assertContentEquals(longArrayOf(0, 0, 7, 8), target)
		}
		decodeBiser(encodeBiser { writeDoubleArray(doubleArrayOf(7.0, 8.0)) }) {
			val target = DoubleArray(4)
			assertEquals(2, readDoubleArray(target, 2))
			assertContentEquals(doubleArrayOf(0.0, 0.0, 7.0, 8.0), target)
		}
	}
	
	@Test
	fun readToTargetEmpty() {
		decodeBiser(bytes(0)) { assertEquals(0, readIntArray(IntArray(0))) }
		decodeBiser(bytes(0)) { assertEquals(0, readIntArray(IntArray(2), 2)) }
	}
	
	@Test
	fun readToTargetTooSmall() {
		val data = bytes(2, 1, 1)
		for (offset in listOf(-1, 1, 2)) {
			assertFailsWith<BiserReadException> { decodeBiser(bytes(2, 0x03)) { readBooleanArray(BooleanArray(2), offset) } }
			assertFailsWith<BiserReadException> { decodeBiser(data) { readByteArray(ByteArray(2), offset) } }
			assertFailsWith<BiserReadException> { decodeBiser(data) { readIntArray(IntArray(2), offset) } }
			assertFailsWith<BiserReadException> { decodeBiser(data) { readLongArray(LongArray(2), offset) } }
			assertFailsWith<BiserReadException> { decodeBiser(encodeBiser { writeDoubleArray(DoubleArray(2)) }) { readDoubleArray(DoubleArray(2), offset) } }
		}
	}
	
	@Test
	fun readHugeSizeWithoutAllocation() {
		val hugeSize = bytes(0xFE, 0x7F, 0xFF, 0xFF, 0xF0, 1, 2, 3)
		assertFailsWith<BiserReadUnderflowException> { decodeBiser(hugeSize) { readBooleanArray() } }
		assertFailsWith<BiserReadUnderflowException> { decodeBiser(hugeSize) { readByteArray() } }
		assertFailsWith<BiserReadUnderflowException> { decodeBiser(hugeSize) { readIntArray() } }
		assertFailsWith<BiserReadUnderflowException> { decodeBiser(hugeSize) { readLongArray() } }
		assertFailsWith<BiserReadUnderflowException> { decodeBiser(hugeSize) { readDoubleArray() } }
		assertFailsWith<BiserReadUnderflowException> { decodeBiser(hugeSize) { readList(Decoders.BOOLEAN) } }
		assertFailsWith<BiserReadUnderflowException> { decodeBiser(hugeSize) { readList(Decoders.INT) } }
		assertFailsWith<BiserReadUnderflowException> { decodeBiser(hugeSize) { readList(Decoders.STRING) } }
		assertFailsWith<BiserReadUnderflowException> { decodeBiser(hugeSize) { readMap(Decoders.INT, Decoders.INT) } }
		assertFailsWith<BiserReadUnderflowException> { decodeBiser(hugeSize) { readString() } }
	}
	
	@Test
	fun readNotEnoughForDoubles() {
		assertFailsWith<BiserReadUnderflowException> { decodeBiser(bytes(2, 0, 0, 0, 0, 0, 0, 0, 0, 0)) { readDoubleArray() } }
	}
}
