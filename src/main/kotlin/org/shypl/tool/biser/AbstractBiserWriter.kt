package org.shypl.tool.biser

import kotlin.time.Instant

abstract class AbstractBiserWriter : BiserWriter {
	private val memory = ByteArray(9)
	
	override fun writeBoolean(value: Boolean) {
		writeByte(if (value) x01 else x00)
	}
	
	override fun writeInt(value: Int) {
		if (value >= 0) {
			if (value < 128) {
				writeByte(value.toByte())
			}
			else if (value < 16512) {
				val v = value - 128
				memory[0] = v ushr 8 or 0x80
				memory[1] = v
				writeByteArrayRaw(memory, 2)
			}
			else if (value < 2113664) {
				val v = value - 16512
				memory[0] = v ushr 16 or 0xC0
				memory[1] = v ushr 8
				memory[2] = v
				writeByteArrayRaw(memory, 3)
			}
			else if (value < 270549120) {
				val v = value - 2113664
				memory[0] = v ushr 24 or 0xE0
				memory[1] = v ushr 16
				memory[2] = v ushr 8
				memory[3] = v
				writeByteArrayRaw(memory, 4)
			}
			else if (value < 404766848) {
				val v = value - 270549120
				memory[0] = v ushr 24 or 0xF0
				memory[1] = v ushr 16
				memory[2] = v ushr 8
				memory[3] = v
				writeByteArrayRaw(memory, 4)
			}
			else if (value < 471875712) {
				val v = value - 404766848
				memory[0] = v ushr 24 or 0xF8
				memory[1] = v ushr 16
				memory[2] = v ushr 8
				memory[3] = v
				writeByteArrayRaw(memory, 4)
			}
			else {
				memory[0] = xFE
				memory[1] = value ushr 24
				memory[2] = value ushr 16
				memory[3] = value ushr 8
				memory[4] = value
				writeByteArrayRaw(memory, 5)
			}
		}
		else if (value == -1) {
			writeByte(xFF)
		}
		else if (value >= -33554433) {
			val v = (value + 1).and(0x1FFFFFF)
			memory[0] = v ushr 24 or 0xFC
			memory[1] = v ushr 16
			memory[2] = v ushr 8
			memory[3] = v
			writeByteArrayRaw(memory, 4)
		}
		else {
			memory[0] = xFE
			memory[1] = value ushr 24
			memory[2] = value ushr 16
			memory[3] = value ushr 8
			memory[4] = value
			writeByteArrayRaw(memory, 5)
		}
	}
	
	override fun writeLong(value: Long) {
		if (value >= -33554433 && value < 471875712) {
			writeInt(value.toInt())
		}
		else {
			memory[0] = xFE
			memory[1] = value ushr 56
			memory[2] = value ushr 48
			memory[3] = value ushr 40
			memory[4] = value ushr 32
			memory[5] = value ushr 24
			memory[6] = value ushr 16
			memory[7] = value ushr 8
			memory[8] = value
			writeByteArrayRaw(memory, 9)
		}
	}
	
	override fun writeDouble(value: Double) {
		val l = value.toRawBits()
		memory[0] = l ushr 56
		memory[1] = l ushr 48
		memory[2] = l ushr 40
		memory[3] = l ushr 32
		memory[4] = l ushr 24
		memory[5] = l ushr 16
		memory[6] = l ushr 8
		memory[7] = l
		writeByteArrayRaw(memory, 8)
	}
	
	override fun writeBooleanArray(value: BooleanArray, offset: Int, size: Int) {
		checkWriteRange(value.size, offset, size)
		
		writeInt(size)
		writeBooleans(size) { value[offset + it] }
	}
	
	override fun writeByteArray(value: ByteArray, offset: Int, size: Int) {
		checkWriteRange(value.size, offset, size)
		
		writeInt(size)
		writeByteArrayRaw(value, offset, size)
	}
	
	override fun writeIntArray(value: IntArray, offset: Int, size: Int) {
		checkWriteRange(value.size, offset, size)
		
		writeInt(size)
		repeat(size) {
			writeInt(value[offset + it])
		}
	}
	
	override fun writeLongArray(value: LongArray, offset: Int, size: Int) {
		checkWriteRange(value.size, offset, size)
		
		writeInt(size)
		repeat(size) {
			writeLong(value[offset + it])
		}
	}
	
	override fun writeDoubleArray(value: DoubleArray, offset: Int, size: Int) {
		checkWriteRange(value.size, offset, size)
		
		writeInt(size)
		repeat(size) {
			writeDouble(value[offset + it])
		}
	}
	
	override fun <E> writeList(value: Collection<E>, encoder: Encoder<E>) {
		val size = value.size
		writeInt(size)
		
		if (Encoders.BOOLEAN == encoder) {
			val iterator = value.iterator()
			writeBooleans(size) { iterator.next() as Boolean }
		}
		else {
			value.forEach { encoder(this, it) }
		}
	}
	
	override fun <E> writeList(value: Array<E>, encoder: Encoder<E>) {
		val size = value.size
		writeInt(size)
		
		if (Encoders.BOOLEAN == encoder) {
			writeBooleans(size) { value[it] as Boolean }
		}
		else {
			value.forEach { encoder(this, it) }
		}
	}
	
	override fun <K, V> writeMap(value: Map<K, V>, keyEncoder: Encoder<K>, valueEncoder: Encoder<V>) {
		writeInt(value.size)
		
		for (e in value) {
			keyEncoder(this, e.key)
			valueEncoder(this, e.value)
		}
	}
	
	override fun <T> write(value: T, encoder: Encoder<T>) {
		encoder(value)
	}
	
	override fun writeDateTime(value: Instant) {
		writeLong(value.epochSeconds)
	}
	
	override fun writeDateTimeNullable(value: Instant?) {
		if (value == null) {
			writeBoolean(false)
		}
		else {
			writeBoolean(true)
			writeDateTime(value)
		}
	}
	
	protected abstract fun writeByteArrayRaw(array: ByteArray, offset: Int, size: Int)
	
	private fun writeByteArrayRaw(array: ByteArray, size: Int) {
		writeByteArrayRaw(array, 0, size)
	}
	
	/**
	 * Пакует значения по 8 в байт, младший бит первый. Неиспользуемые биты последнего байта нулевые.
	 */
	private inline fun writeBooleans(size: Int, value: (index: Int) -> Boolean) {
		var byte = 0
		var bit = 0
		var i = 0
		
		repeat(size) {
			if (value(it)) {
				byte = byte or (1 shl bit)
			}
			if (++bit == 8) {
				memory[i++] = byte
				bit = 0
				byte = 0
				if (i == memory.size) {
					writeByteArrayRaw(memory, i)
					i = 0
				}
			}
		}
		
		if (bit != 0) {
			memory[i++] = byte
		}
		if (i != 0) {
			writeByteArrayRaw(memory, i)
		}
	}
}
