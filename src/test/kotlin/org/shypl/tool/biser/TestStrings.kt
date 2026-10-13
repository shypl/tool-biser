package org.shypl.tool.biser

import org.shypl.tool.io.ArrayByteBuffer
import org.shypl.tool.io.DummyInputByteBuffer
import org.shypl.tool.io.SubInputByteBuffer
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class TestStrings {
	@Test
	fun roundTrip() {
		val values = listOf(
			"",
			"a",
			"Привет, мир!",
			"\u0000",
			"�",
			"\uD83D\uDCA9\uD83D\uDCA9",
			"a".repeat(100_000),
			"я".repeat(20_000)
		)
		for (value in values) {
			assertEquals(value, roundTrip(value, Encoders.STRING, Decoders.STRING))
			assertEquals(value, roundTrip(value, Encoders.STRING_NULLABLE, Decoders.STRING_NULLABLE))
		}
	}
	
	@Test
	fun writeUnpairedSurrogate() {
		// JDK заменяет одиночные суррогаты на '?'
		val cases = listOf(
			"\uD800" to "?",
			"a\uD800b" to "a?b",
			"a\uDC00" to "a?",
			"\uDC00\uD800" to "??",
			"\uD83D\uDCA9\uD83D" to "\uD83D\uDCA9?"
		)
		for ((value, expected) in cases) {
			assertEquals(expected, roundTrip(value, Encoders.STRING, Decoders.STRING), value)
			assertEquals(expected, roundTrip(value, Encoders.STRING_NULLABLE, Decoders.STRING_NULLABLE), value)
		}
	}
	
	@Test
	fun readMalformedUtf8() {
		val malformed = listOf(
			bytes(0x80),
			bytes(0xFF),
			bytes(0xC3, 0x28),
			bytes(0xC0, 0x80),
			bytes(0xED, 0xA0, 0x80),
			bytes(0xE0, 0xA5),
			bytes(0xF8, 0x88, 0x80, 0x80)
		)
		for (utf8 in malformed) {
			val data = encodeBiser { writeInt(utf8.size) } + utf8
			assertContains(decodeBiser(data) { readString() }, '\uFFFD', message = utf8.hex())
			assertContains(ByteBufferBiserReader(noViewBuffer(data)).readString(), '\uFFFD', message = utf8.hex())
		}
	}
	
	@Test
	fun readNullable() {
		assertNull(decodeBiser(bytes(0xFF)) { readStringNullable() })
		assertFailsWith<BiserReadNegativeSizeException> { decodeBiser(bytes(0xFD, 0xFF, 0xFF, 0xFF)) { readStringNullable() } }
		assertFailsWith<BiserReadNegativeSizeException> { decodeBiser(bytes(0xFF)) { readString() } }
	}
	
	@Test
	fun readTruncated() {
		assertFailsWith<BiserReadUnderflowException> { decodeBiser(bytes(3, 0x41, 0x42)) { readString() } }
		assertFailsWith<BiserReadUnderflowException> { ByteBufferBiserReader(noViewBuffer(bytes(3, 0x41, 0x42))).readString() }
		
		// данные за writerIndex не должны читаться
		val buffer = ArrayByteBuffer(32)
		buffer.writeArray(bytes(0x41, 0x42, 0x43, 0x44, 0x45))
		buffer.clear()
		buffer.writeArray(bytes(5, 0x41))
		assertFailsWith<BiserReadUnderflowException> { ByteBufferBiserReader(buffer).readString() }
	}
	
	@Test
	fun readFromSubBuffer() {
		val source = ArrayByteBuffer(bytes(0x00, 2, 0x41, 0x42, 3, 0x43, 0x44, 0x45))
		source.skipRead(1)
		
		val sub = SubInputByteBuffer(source, 6)
		val reader = ByteBufferBiserReader(sub)
		assertEquals("AB", reader.readString())
		// строка выходит за границу sub-буфера, хотя в источнике данных хватает
		assertFailsWith<BiserReadUnderflowException> { reader.readString() }
	}
	
	@Test
	fun readFromDummyBuffer() {
		assertFailsWith<BiserReadUnderflowException> { ByteBufferBiserReader(DummyInputByteBuffer).readString() }
		
		val reader = ByteBufferBiserReader(ArrayByteBuffer(bytes(3)))
		val size = reader.readInt()
		assertEquals(3, size)
		reader.buffer = DummyInputByteBuffer
		assertFailsWith<BiserReadUnderflowException> { reader.readByteArray(ByteArray(3)) }
	}
}
