package org.shypl.tool.biser

import org.shypl.tool.io.ArrayByteBuffer
import org.shypl.tool.io.BufferOverflowException
import org.shypl.tool.io.OutputByteBuffer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs

class TestErrors {
	@Test
	fun truncatedData() {
		val cases = listOf<Pair<ByteArray, Decoder<*>>>(
			bytes() to Decoders.BOOLEAN,
			bytes() to Decoders.BYTE,
			bytes() to Decoders.INT,
			bytes(0x80) to Decoders.INT,
			bytes(0xC0, 0x00) to Decoders.INT,
			bytes(0xE0, 0x00, 0x00) to Decoders.INT,
			bytes(0xFC, 0x00, 0x00) to Decoders.INT,
			bytes(0xFE, 0x00, 0x00, 0x00) to Decoders.INT,
			bytes(0xFE, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00) to Decoders.LONG,
			bytes(0x00, 0x00, 0x00) to Decoders.DOUBLE,
			bytes(2, 0x01) to Decoders.INT_ARRAY,
			bytes(9, 0xFF) to Decoders.BOOLEAN_ARRAY,
			bytes(2, 0x01, 0x41) to Decoders.forList(Decoders.STRING),
			bytes(1, 0x01) to Decoders.forMap(Decoders.INT, Decoders.INT),
			bytes(0x01) to Decoders.DATE_TIME_NULLABLE
		)
		for ((data, decoder) in cases) {
			assertFailsWith<BiserReadUnderflowException>(data.hex()) { decodeBiser(data) { decoder() } }
		}
	}
	
	@Test
	fun illegalBoolean() {
		assertFailsWith<BiserReadException> { decodeBiser(bytes(0x02)) { readBoolean() } }
		assertFailsWith<BiserReadException> { decodeBiser(bytes(0xFF)) { readDateTimeNullable() } }
	}
	
	@Test
	fun negativeSize() {
		val negative = bytes(0xFD, 0xFF, 0xFF, 0xFF)
		val readers = listOf<Decoder<*>>(
			Decoders.BOOLEAN_ARRAY,
			Decoders.BYTE_ARRAY,
			Decoders.INT_ARRAY,
			Decoders.LONG_ARRAY,
			Decoders.DOUBLE_ARRAY,
			Decoders.STRING,
			Decoders.forList(Decoders.INT),
			Decoders.forList(Decoders.STRING),
			Decoders.forMap(Decoders.INT, Decoders.INT),
			{ readIntArray(IntArray(1)) },
			{ readList(mutableListOf(), Decoders.STRING) },
			{ readList(arrayOf(""), Decoders.STRING) },
			{ readMap(mutableMapOf(), Decoders.INT, Decoders.INT) },
			{ readIterate { } }
		)
		for (decoder in readers) {
			assertFailsWith<BiserReadNegativeSizeException> { decodeBiser(negative) { decoder() } }
		}
	}
	
	@Test
	fun trailingData() {
		val e = assertFailsWith<BiserReadTrailingDataException> { decodeBiser(bytes(1, 2, 3)) { readInt() } }
		assertEquals("Unread data remains (2 bytes)", e.message)
		assertEquals(null, decodeBiser(null as ByteArray?) { readInt() })
	}
	
	@Test
	fun bufferOverflowIsWrapped() {
		val buffer = object : OutputByteBuffer by ArrayByteBuffer() {
			override fun writeByte(value: Byte) = throw BufferOverflowException("overflow")
			override fun writeArray(value: ByteArray, offset: Int, size: Int) = throw BufferOverflowException("overflow")
			override fun ensureWrite(size: Int) = throw BufferOverflowException("overflow")
		}
		val writer = ByteBufferBiserWriter(buffer)
		assertFailsWith<BiserWriteException> { writer.writeByte(1) }
		assertFailsWith<BiserWriteException> { writer.writeInt(1000) }
		assertFailsWith<BiserWriteException> { writer.writeDouble(1.0) }
		assertFailsWith<BiserWriteException> { writer.writeIntArray(intArrayOf(1)) }
		assertFailsWith<BiserWriteException> { writer.writeString("A") }
	}
	
	@Test
	fun exceptionsHierarchy() {
		assertIs<BiserException>(BiserReadException("x"))
		assertIs<BiserException>(BiserWriteException("x"))
		assertIs<BiserReadException>(BiserReadNegativeSizeException(-1))
		assertIs<BiserReadException>(BiserReadUnderflowException(1, 0))
		assertIs<BiserReadException>(BiserReadTrailingDataException(1))
		assertIs<BiserReadException>(DecoderException("x"))
		assertIs<BiserWriteException>(EncoderException("x"))
		assertIs<DecoderException>(UnknownIdDecoderException(1, String::class))
		assertIs<EncoderException>(UnknownEntityEncoderException("x"))
	}
}
