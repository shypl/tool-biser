package org.shypl.tool.biser

import org.shypl.tool.lang.BooleanArrayList
import org.shypl.tool.lang.ByteArrayList
import org.shypl.tool.lang.DoubleArrayList
import org.shypl.tool.lang.IntArrayList
import org.shypl.tool.lang.LongArrayList
import org.shypl.tool.lang.MutablePrimitiveArrayList
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertIsNot

class TestCollections {
	private val booleans = listOf(true, false, true, true, false, false, true, false, true, true)
	private val packedBooleans = bytes(10, 0x4D, 0x03)
	
	@Test
	fun writeBooleanCollectionsPacked() {
		assertBytes(packedBooleans, encodeBiser { writeList(booleans, Encoders.BOOLEAN) })
		assertBytes(packedBooleans, encodeBiser { writeList(ArrayDeque(booleans), Encoders.BOOLEAN) })
		assertBytes(packedBooleans, encodeBiser { writeList(booleans.toTypedArray(), Encoders.BOOLEAN) })
		assertBytes(bytes(2, 0x01), encodeBiser { writeList(linkedSetOf(true, false), Encoders.BOOLEAN) })
	}
	
	@Test
	fun readBooleanCollectionsPacked() {
		decodeBiser(packedBooleans) { assertEquals(booleans, readList(Decoders.BOOLEAN)) }
		decodeBiser(packedBooleans) {
			val target = mutableListOf(false)
			assertEquals(10, readList(target, Decoders.BOOLEAN))
			assertEquals(listOf(false) + booleans, target)
		}
		decodeBiser(packedBooleans) {
			val target = arrayOfNulls<Boolean>(11)
			@Suppress("UNCHECKED_CAST")
			assertEquals(10, readList(target as Array<Boolean>, Decoders.BOOLEAN))
			assertEquals(booleans + null, target.toList())
		}
	}
	
	@Test
	fun booleanEncoderEqualReference() {
		val encoder: Encoder<Boolean> = BiserWriter::writeBoolean
		val decoder: Decoder<Boolean> = BiserReader::readBoolean
		assertBytes(packedBooleans, encodeBiser { writeList(booleans, encoder) })
		decodeBiser(packedBooleans) { assertEquals(booleans, readList(decoder)) }
	}
	
	@Test
	fun booleanLambdaEncoderWritesBytes() {
		val bytes = encodeBiser { writeList(listOf(true, false, true)) { writeBoolean(it) } }
		assertBytes(bytes(3, 1, 0, 1), bytes)
		decodeBiser(bytes) { assertEquals(listOf(true, false, true), readList { readBoolean() }) }
	}
	
	@Test
	fun readPrimitiveListsAreReadOnly() {
		val lists = listOf(
			decodeBiser(bytes(2, 0x01)) { readList(Decoders.BOOLEAN) } to BooleanArrayList::class,
			decodeBiser(bytes(2, 1, 2)) { readList(Decoders.BYTE) } to ByteArrayList::class,
			decodeBiser(bytes(2, 1, 2)) { readList(Decoders.INT) } to IntArrayList::class,
			decodeBiser(bytes(2, 1, 2)) { readList(Decoders.LONG) } to LongArrayList::class,
			decodeBiser(encodeBiser { writeDoubleArray(doubleArrayOf(1.0, 2.0)) }) { readList(Decoders.DOUBLE) } to DoubleArrayList::class
		)
		for ((list, type) in lists) {
			assertEquals(type, list::class)
			assertIsNot<MutablePrimitiveArrayList<*>>(list)
			assertIsNot<MutableList<*>>(list)
		}
	}
	
	@Test
	fun readListToCollection() {
		decodeBiser(encodeBiser { writeList(listOf("A", "B"), Encoders.STRING) }) {
			val target = mutableSetOf("C")
			assertEquals(2, readList(target, Decoders.STRING))
			assertEquals(setOf("A", "B", "C"), target)
		}
	}
	
	@Test
	fun readListToArray() {
		decodeBiser(encodeBiser { writeList(arrayOf("A", "B"), Encoders.STRING) }) {
			val target = arrayOf("", "", "")
			assertEquals(2, readList(target, Decoders.STRING))
			assertContentEquals(arrayOf("A", "B", ""), target)
		}
		assertFailsWith<BiserReadException> {
			decodeBiser(encodeBiser { writeList(arrayOf("A", "B"), Encoders.STRING) }) { readList(arrayOf(""), Decoders.STRING) }
		}
	}
	
	@Test
	fun readMapToTarget() {
		decodeBiser(encodeBiser { writeMap(mapOf(1 to "A", 2 to "B"), Encoders.INT, Encoders.STRING) }) {
			val target = mutableMapOf(3 to "C")
			assertEquals(2, readMap(target, Decoders.INT, Decoders.STRING))
			assertEquals(mapOf(1 to "A", 2 to "B", 3 to "C"), target)
		}
	}
	
	@Test
	fun readIterate() {
		decodeBiser(encodeBiser { writeIntList(listOf(5, 6, 7)) }) {
			val result = mutableListOf<Pair<Int, Int>>()
			assertEquals(3, readIterate { result.add(it to readInt()) })
			assertEquals(listOf(0 to 5, 1 to 6, 2 to 7), result)
		}
	}
	
	@Test
	fun nestedRoundTrip() {
		val value = mapOf(
			"a" to listOf(listOf(1L, Long.MIN_VALUE), emptyList()),
			"b" to emptyList(),
			"c" to listOf(listOf(-1L))
		)
		val encoder = Encoders.forMap(Encoders.STRING, Encoders.forList(Encoders.forList(Encoders.LONG)))
		val decoder = Decoders.forMap(Decoders.STRING, Decoders.forList(Decoders.forList(Decoders.LONG)))
		assertEquals(value, roundTrip(value, encoder, decoder))
	}
	
	@Test
	fun intAndLongListHelpers() {
		val bytes = encodeBiser {
			writeIntList(listOf(1, -1, Int.MAX_VALUE))
			writeLongList(listOf(1L, Long.MIN_VALUE))
		}
		decodeBiser(bytes) {
			assertEquals(listOf(1, -1, Int.MAX_VALUE), readIntList())
			assertEquals(listOf(1L, Long.MIN_VALUE), readLongList())
		}
	}
	
	@Test
	fun mutableCollections() {
		val bytes = encodeBiser {
			writeList(listOf(1, 2), Encoders.INT)
			writeList(emptyList(), Encoders.INT)
			writeMap(mapOf("a" to 1), Encoders.STRING, Encoders.INT)
		}
		decodeBiser(bytes) {
			assertEquals(mutableListOf(1, 2, 3), readMutableList(Decoders.INT).apply { add(3) })
			assertEquals(mutableListOf(3), readMutableList(Decoders.INT).apply { add(3) })
			assertEquals(mutableMapOf("a" to 1, "b" to 2), readMutableMap(Decoders.STRING, Decoders.INT).apply { put("b", 2) })
		}
	}
	
	@Test
	fun emptyCollections() {
		decodeBiser(bytes(0, 0, 0, 0)) {
			assertIs<List<*>>(readList(Decoders.BOOLEAN)).also { assertEquals(0, it.size) }
			assertEquals(emptyList(), readList(Decoders.STRING))
			assertEquals(emptyMap(), readMap(Decoders.INT, Decoders.INT))
			assertEquals(0, readIterate { error("Unexpected") })
		}
	}
}
