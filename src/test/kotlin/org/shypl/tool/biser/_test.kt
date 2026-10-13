package org.shypl.tool.biser

import org.shypl.tool.io.ArrayByteBuffer
import org.shypl.tool.io.InputByteBuffer
import kotlin.test.assertEquals

fun bytes(vararg b: Int): ByteArray {
	return b.map { it.toByte() }.toByteArray()
}

fun ByteArray.hex(): String {
	return joinToString(" ") { it.toInt().and(0xFF).toString(16).padStart(2, '0') }
}

fun assertBytes(expected: ByteArray, actual: ByteArray, message: String? = null) {
	assertEquals(expected.hex(), actual.hex(), message)
}

/**
 * Буфер без [InputByteBuffer.arrayView], чтобы проверить чтение через копирование.
 */
fun noViewBuffer(bytes: ByteArray): InputByteBuffer {
	return object : InputByteBuffer by ArrayByteBuffer(bytes) {
		override val arrayView: InputByteBuffer.ArrayView?
			get() = null
	}
}

fun <T> roundTrip(value: T, encoder: Encoder<T>, decoder: Decoder<T>): T {
	return decodeBiser(encodeBiser { write(value, encoder) }) { read(decoder) }
}
