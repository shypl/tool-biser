package org.shypl.tool.biser

internal const val x00 = 0x00.toByte()
internal const val x01 = 0x01.toByte()
internal const val xFE = 0xFE.toByte()
internal const val xFF = 0xFF.toByte()

internal fun i(byte: Byte): Int {
	return byte.toInt().and(0xFF)
}

internal operator fun ByteArray.set(index: Int, value: Int) {
	set(index, value.toByte())
}

internal operator fun ByteArray.set(index: Int, value: Long) {
	set(index, value.toByte())
}

internal fun checkWriteRange(arraySize: Int, offset: Int, size: Int) {
	if (offset < 0 || size < 0 || offset > arraySize - size) {
		throw BiserWriteException("Invalid array range (array: $arraySize, offset: $offset, size: $size)")
	}
}

internal fun checkReadTarget(arraySize: Int, offset: Int, size: Int) {
	if (offset < 0 || offset > arraySize - size) {
		throw BiserReadException("Target array is too small (array: $arraySize, offset: $offset, size: $size)")
	}
}
