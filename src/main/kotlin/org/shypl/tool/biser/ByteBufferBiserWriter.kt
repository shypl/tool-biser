package org.shypl.tool.biser

import org.shypl.tool.io.OutputByteBuffer

class ByteBufferBiserWriter(@Volatile var buffer: OutputByteBuffer) : AbstractBiserWriter() {
	
	override fun writeByte(value: Byte) {
		buffer.writeByte(value)
	}
	
	override fun writeByteArrayRaw(array: ByteArray, offset: Int, size: Int) {
		buffer.writeArray(array, offset, size)
	}
	
	override fun writeByteArray(value: ByteArray, offset: Int, size: Int) {
		buffer.ensureWrite(1 + value.size)
		super.writeByteArray(value, offset, size)
	}
	
	override fun writeIntArray(value: IntArray, offset: Int, size: Int) {
		buffer.ensureWrite(1 + value.size)
		super.writeIntArray(value, offset, size)
	}
	
	override fun writeLongArray(value: LongArray, offset: Int, size: Int) {
		buffer.ensureWrite(1 + value.size)
		super.writeLongArray(value, offset, size)
	}
	
	override fun writeDoubleArray(value: DoubleArray, offset: Int, size: Int) {
		buffer.ensureWrite(1 + value.size * 8)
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
}