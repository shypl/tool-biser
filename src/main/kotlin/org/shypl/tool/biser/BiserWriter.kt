package org.shypl.tool.biser

import kotlin.time.Instant

interface BiserWriter {
	fun writeBoolean(value: Boolean)
	
	fun writeByte(value: Byte)
	
	fun writeInt(value: Int)
	
	fun writeLong(value: Long)
	
	fun writeDouble(value: Double)
	
	
	fun writeBooleanArray(value: BooleanArray, offset: Int = 0, size: Int = value.size - offset)
	
	fun writeByteArray(value: ByteArray, offset: Int = 0, size: Int = value.size - offset)
	
	fun writeIntArray(value: IntArray, offset: Int = 0, size: Int = value.size - offset)
	
	fun writeLongArray(value: LongArray, offset: Int = 0, size: Int = value.size - offset)
	
	fun writeDoubleArray(value: DoubleArray, offset: Int = 0, size: Int = value.size - offset)
	
	
	fun writeString(value: String)
	
	fun writeStringNullable(value: String?)
	
	/**
	 * Записывается с точностью до секунды, доли секунды отбрасываются.
	 */
	fun writeDateTime(value: Instant)
	
	fun writeDateTimeNullable(value: Instant?)
	
	
	/**
	 * С [Encoders.BOOLEAN] (или равной ему ссылкой `BiserWriter::writeBoolean`) элементы пакуются по 8 в байт,
	 * читать нужно с [Decoders.BOOLEAN]. Лямбда `{ writeBoolean(it) }` пишет по байту на элемент.
	 */
	fun <E> writeList(value: Collection<E>, encoder: Encoder<E>)
	
	/**
	 * См. [writeList] для [Collection].
	 */
	fun <E> writeList(value: Array<E>, encoder: Encoder<E>)
	
	fun <K, V> writeMap(value: Map<K, V>, keyEncoder: Encoder<K>, valueEncoder: Encoder<V>)
	
	fun <T> write(value: T, encoder: Encoder<T>)
}