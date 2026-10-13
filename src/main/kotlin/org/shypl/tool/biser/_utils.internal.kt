package org.shypl.tool.biser

import java.nio.charset.CharacterCodingException

internal const val x00 = 0x00.toByte()
internal const val x01 = 0x01.toByte()
internal const val xFE = 0xFE.toByte()
internal const val xFF = 0xFF.toByte()

private const val REPLACEMENT_CHAR = '�'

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

internal fun String.encodeUtf8(): ByteArray {
	// JDK молча заменяет одиночные суррогаты на '?', поэтому при наличии суррогатов кодируем строго
	for (c in this) {
		if (c.isSurrogate()) {
			try {
				return encodeToByteArray(0, length, throwOnInvalidSequence = true)
			}
			catch (e: CharacterCodingException) {
				throw BiserWriteException("String contains unpaired surrogate", e)
			}
		}
	}
	return encodeToByteArray()
}

internal fun decodeUtf8(array: ByteArray, offset: Int, size: Int): String {
	val value = String(array, offset, size, Charsets.UTF_8)
	// JDK молча заменяет некорректные последовательности на U+FFFD, поэтому при его наличии проверяем строго
	if (value.indexOf(REPLACEMENT_CHAR) >= 0) {
		try {
			array.decodeToString(offset, offset + size, throwOnInvalidSequence = true)
		}
		catch (e: CharacterCodingException) {
			throw BiserReadException("Malformed UTF-8 string", e)
		}
	}
	return value
}
