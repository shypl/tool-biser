package org.shypl.tool.biser

import org.shypl.tool.io.BufferUnderflowException
import org.shypl.tool.io.InputByteBuffer
import org.shypl.tool.io.readArray

class ByteBufferBiserReader(var buffer: InputByteBuffer) : AbstractBiserReader() {
	override val readableSize: Int
		get() = buffer.readableSize
	
	override fun readByte(): Byte {
		return wrapUnderflow { buffer.readByte() }
	}
	
	override fun readByteArray(target: ByteArray, offset: Int, size: Int) {
		wrapUnderflow { buffer.readToArray(target, offset, size) }
	}
	
	override fun readString(): String {
		val size = readInt()
		return readString(size)
	}
	
	override fun readStringNullable(): String? {
		val size = readInt()
		return if (size == -1) null else readString(size)
	}
	
	override fun readToMemory(size: Int) {
		wrapUnderflow { buffer.readToArray(memory, 0, size) }
	}
	
	private fun readString(size: Int): String {
		if (size == 0)
			return ""
		if (size < 0)
			throw BiserReadNegativeSizeException(size)
		
		val buffer = buffer
		if (!buffer.isReadable(size))
			throw BiserReadUnderflowException(size.toLong(), buffer.readableSize)
		
		val view = buffer.arrayView
		if (view == null) {
			val bytes = buffer.readArray(size)
			return String(bytes, Charsets.UTF_8)
		}
		
		val value = String(view.array, view.readerIndex, size, Charsets.UTF_8)
		buffer.skipRead(size)
		return value
	}
	
	private inline fun <T> wrapUnderflow(block: () -> T): T {
		try {
			return block()
		}
		catch (e: BufferUnderflowException) {
			throw BiserReadUnderflowException(e.message ?: "Not enough data to read", e)
		}
	}
}
