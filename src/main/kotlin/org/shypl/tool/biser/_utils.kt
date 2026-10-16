package org.shypl.tool.biser

import org.shypl.tool.io.ArrayByteBuffer
import kotlin.jvm.JvmName

inline fun encodeBiser(block: BiserWriter.() -> Unit): ByteArray {
	val buffer = ArrayByteBuffer()
	val writer = ByteBufferBiserWriter(buffer)
	writer.block()
	val array = buffer.array
	val size = buffer.writerIndex
	return if (array.size == size) array else array.copyOf(size)
}

/**
 * Данные должны быть прочитаны полностью, иначе бросается [BiserReadTrailingDataException].
 */
inline fun <T> decodeBiser(bytes: ByteArray, block: BiserReader.() -> T): T {
	val buffer = ArrayByteBuffer(0)
	buffer.array = bytes
	val reader = ByteBufferBiserReader(buffer)
	val result = reader.block()
	if (buffer.readable) {
		throw BiserReadTrailingDataException(buffer.readableSize)
	}
	return result
}

@JvmName("decodeBiserNullable")
inline fun <T> decodeBiser(bytes: ByteArray?, block: BiserReader.() -> T): T? {
	return if (bytes == null) null else decodeBiser(bytes, block)
}

fun BiserReader.readIntList(): List<Int> {
	return readList(Decoders.INT)
}

fun BiserReader.readLongList(): List<Long> {
	return readList(Decoders.LONG)
}

/**
 * Reads a list into a new mutable one: [BiserReader.readList] may return a read-only list.
 */
fun <E> BiserReader.readMutableList(decoder: Decoder<E>): MutableList<E> {
	return ArrayList<E>().also { readList(it, decoder) }
}

/**
 * Reads a map into a new mutable one: [BiserReader.readMap] may return a read-only map.
 */
fun <K, V> BiserReader.readMutableMap(keyDecoder: Decoder<K>, valueDecoder: Decoder<V>): MutableMap<K, V> {
	return HashMap<K, V>().also { readMap(it, keyDecoder, valueDecoder) }
}

fun BiserWriter.writeIntList(list: Collection<Int>) {
	writeList(list, Encoders.INT)
}

fun BiserWriter.writeLongList(list: Collection<Long>) {
	writeList(list, Encoders.LONG)
}
