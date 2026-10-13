package org.shypl.tool.biser

import org.shypl.tool.io.BufferOverflowException
import org.shypl.tool.io.OutputByteBuffer

class ByteBufferBiserWriter(var buffer: OutputByteBuffer) : AbstractBiserWriter() {
	
	override fun writeByte(value: Byte) {
		wrapOverflow { buffer.writeByte(value) }
	}
	
	override fun writeByteArrayRaw(array: ByteArray, offset: Int, size: Int) {
		wrapOverflow { buffer.writeArray(array, offset, size) }
	}
	
	override fun writeByteArray(value: ByteArray, offset: Int, size: Int) {
		checkWriteRange(value.size, offset, size)
		ensureWrite(1L + size)
		super.writeByteArray(value, offset, size)
	}
	
	override fun writeIntArray(value: IntArray, offset: Int, size: Int) {
		checkWriteRange(value.size, offset, size)
		ensureWrite(1L + size)
		super.writeIntArray(value, offset, size)
	}
	
	override fun writeLongArray(value: LongArray, offset: Int, size: Int) {
		checkWriteRange(value.size, offset, size)
		ensureWrite(1L + size)
		super.writeLongArray(value, offset, size)
	}
	
	override fun writeDoubleArray(value: DoubleArray, offset: Int, size: Int) {
		checkWriteRange(value.size, offset, size)
		ensureWrite(1L + size * 8L)
		super.writeDoubleArray(value, offset, size)
	}
	
	override fun writeString(value: String) {
		if (value.isEmpty()) {
			writeInt(0)
		}
		else {
			val bytes = value.encodeToByteArray()
			writeByteArray(bytes)
		}
	}
	
	override fun writeStringNullable(value: String?) {
		if (value == null) {
			writeInt(-1)
		}
		else {
			writeString(value)
		}
	}
	
	/**
	 * Резервирует место по минимальной оценке: числа обычно маленькие и занимают 1 байт.
	 */
	private fun ensureWrite(size: Long) {
		if (size <= Int.MAX_VALUE) {
			wrapOverflow { buffer.ensureWrite(size.toInt()) }
		}
	}
	
	private inline fun <T> wrapOverflow(block: () -> T): T {
		try {
			return block()
		}
		catch (e: BufferOverflowException) {
			throw BiserWriteException(e.message ?: "Buffer overflow", e)
		}
	}
}
