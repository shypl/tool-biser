package org.shypl.tool.biser

import org.shypl.tool.io.ArrayByteBuffer
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class TestByteBufferBiserReader {
	@Test
	fun readBoolean() {
		read(Decoders.BOOLEAN, DataPairs.boolean)
	}
	
	@Test
	fun readByte() {
		read(Decoders.BYTE, DataPairs.byte)
	}
	
	@Test
	fun readInt() {
		read(Decoders.INT, DataPairs.int)
	}
	
	@Test
	fun readLong() {
		read(Decoders.LONG, DataPairs.long)
	}
	
	@Test
	fun readDouble() {
		read(Decoders.DOUBLE, DataPairs.double) { expected, actual -> assertEquals(expected.toRawBits(), actual.toRawBits()) }
	}
	
	@Test
	fun readBooleanArray() {
		read(Decoders.BOOLEAN_ARRAY, DataPairs.booleanArray) { expected, actual -> assertContentEquals(expected, actual) }
	}
	
	@Test
	fun readByteArray() {
		read(Decoders.BYTE_ARRAY, DataPairs.byteArray) { expected, actual -> assertContentEquals(expected, actual) }
	}
	
	@Test
	fun readIntArray() {
		read(Decoders.INT_ARRAY, DataPairs.intArray) { expected, actual -> assertContentEquals(expected, actual) }
	}
	
	@Test
	fun readLongArray() {
		read(Decoders.LONG_ARRAY, DataPairs.longArray) { expected, actual -> assertContentEquals(expected, actual) }
	}
	
	@Test
	fun readDoubleArray() {
		read(Decoders.DOUBLE_ARRAY, DataPairs.doubleArray) { expected, actual -> assertContentEquals(expected, actual) }
	}
	
	@Test
	fun readString() {
		read(Decoders.STRING, DataPairs.string)
	}
	
	@Test
	fun readStringNullable() {
		read(Decoders.STRING_NULLABLE, DataPairs.stringNullable)
	}
	
	@Test
	fun readDateTime() {
		read(Decoders.DATE_TIME, DataPairs.dateTime)
	}
	
	@Test
	fun readDateTimeNullable() {
		read(Decoders.DATE_TIME_NULLABLE, DataPairs.dateTimeNullable)
	}
	
	@Test
	fun readList() {
		read(Decoders.forList(Decoders.STRING), DataPairs.listString)
	}
	
	@Test
	fun readListPrimitives() {
		read(Decoders.forList(Decoders.BOOLEAN), DataPairs.listBoolean)
		read(Decoders.forList(Decoders.BYTE), DataPairs.listByte)
		read(Decoders.forList(Decoders.INT), DataPairs.listInt)
		read(Decoders.forList(Decoders.LONG), DataPairs.listLong)
		read(Decoders.forList(Decoders.DOUBLE), DataPairs.listDouble)
	}
	
	@Test
	fun readListList() {
		read(Decoders.forList(Decoders.forList(Decoders.INT)), DataPairs.listListInt)
	}
	
	@Test
	fun readListArray() {
		read(Decoders.forList(Decoders.INT_ARRAY), DataPairs.listIntArray) { expected, actual ->
			assertEquals(expected.size, actual.size, "Size")
			repeat(expected.size) {
				assertContentEquals(expected[it], actual[it])
			}
		}
	}
	
	@Test
	fun readMap() {
		read(Decoders.forMap(Decoders.INT, Decoders.STRING), DataPairs.map)
	}
	
	@Test
	fun readSequentiallyFromOneBuffer() {
		val buffer = ArrayByteBuffer()
		for (pair in DataPairs.string) {
			buffer.writeArray(pair.second)
		}
		val reader = ByteBufferBiserReader(buffer)
		for (pair in DataPairs.string) {
			assertEquals(pair.first, reader.readString())
		}
		assertFalse(buffer.readable)
	}
	
	private fun <T> read(decoder: Decoder<T>, pairs: List<Pair<T, ByteArray>>) {
		read(decoder, pairs) { expected, actual -> assertEquals(expected, actual) }
	}
	
	/**
	 * Читает через массив буфера и через копирование; [decodeBiser] проверяет, что данные прочитаны полностью.
	 */
	private fun <T> read(decoder: Decoder<T>, pairs: List<Pair<T, ByteArray>>, assert: (T, T) -> Unit) {
		for (pair in pairs) {
			assert(pair.first, decodeBiser(pair.second) { decoder() })
			
			val buffer = noViewBuffer(pair.second)
			assert(pair.first, ByteBufferBiserReader(buffer).decoder())
			assertFalse(buffer.readable, "Unread data for ${pair.second.hex()}")
		}
	}
}
