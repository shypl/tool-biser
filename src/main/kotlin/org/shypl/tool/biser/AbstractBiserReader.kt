package org.shypl.tool.biser

import org.shypl.tool.lang.BooleanArrayList
import org.shypl.tool.lang.ByteArrayList
import org.shypl.tool.lang.DoubleArrayList
import org.shypl.tool.lang.EMPTY_BOOLEAN_ARRAY
import org.shypl.tool.lang.EMPTY_BYTE_ARRAY
import org.shypl.tool.lang.EMPTY_DOUBLE_ARRAY
import org.shypl.tool.lang.EMPTY_INT_ARRAY
import org.shypl.tool.lang.EMPTY_LONG_ARRAY
import org.shypl.tool.lang.IntArrayList
import org.shypl.tool.lang.LongArrayList
import org.shypl.tool.lang.toHexString
import kotlin.math.min
import kotlin.time.Instant

abstract class AbstractBiserReader : BiserReader {
	protected val memory = ByteArray(8)
	
	/**
	 * Количество байт, доступных для чтения. Используется, чтобы не выделять память под размеры из повреждённых данных.
	 */
	protected abstract val readableSize: Int
	
	override fun readBoolean(): Boolean {
		return when (val b = readByte()) {
			x00  -> false
			x01  -> true
			else -> throw BiserReadException("Illegal boolean value (0x${b.toHexString()})")
		}
	}
	
	override fun readInt(): Int {
		val b = i(readByte())
		
		if (b == 0xFE) {
			readToMemory(4)
			return (i(memory[0]) shl 24)
				.or(i(memory[1]) shl 16)
				.or(i(memory[2]) shl 8)
				.or(i(memory[3]))
		}
		
		return readCompactInt(b)
	}
	
	override fun readLong(): Long {
		val b = i(readByte())
		
		if (b == 0xFE) {
			return readLongRaw()
		}
		
		return readCompactInt(b).toLong()
	}
	
	override fun readDouble(): Double {
		return Double.fromBits(readLongRaw())
	}
	
	
	override fun readBooleanArray(): BooleanArray {
		return readBooleanArray(readSize())
	}
	
	override fun readByteArray(): ByteArray {
		return readByteArray(readSize())
	}
	
	override fun readIntArray(): IntArray {
		return readIntArray(readSize())
	}
	
	override fun readLongArray(): LongArray {
		return readLongArray(readSize())
	}
	
	override fun readDoubleArray(): DoubleArray {
		return readDoubleArray(readSize())
	}
	
	
	override fun readBooleanArray(target: BooleanArray, offset: Int): Int {
		val size = readSize()
		checkReadTarget(target.size, offset, size)
		if (size != 0) {
			checkReadable(booleanBytes(size))
			readBooleanArray(target, offset, size)
		}
		return size
	}
	
	override fun readByteArray(target: ByteArray, offset: Int): Int {
		val size = readSize()
		checkReadTarget(target.size, offset, size)
		if (size != 0) {
			checkReadable(size.toLong())
			readByteArray(target, offset, size)
		}
		return size
	}
	
	override fun readIntArray(target: IntArray, offset: Int): Int {
		val size = readSize()
		checkReadTarget(target.size, offset, size)
		if (size != 0) {
			checkReadable(size.toLong())
			readIntArray(target, offset, size)
		}
		return size
	}
	
	override fun readLongArray(target: LongArray, offset: Int): Int {
		val size = readSize()
		checkReadTarget(target.size, offset, size)
		if (size != 0) {
			checkReadable(size.toLong())
			readLongArray(target, offset, size)
		}
		return size
	}
	
	override fun readDoubleArray(target: DoubleArray, offset: Int): Int {
		val size = readSize()
		checkReadTarget(target.size, offset, size)
		if (size != 0) {
			checkReadable(size * 8L)
			readDoubleArray(target, offset, size)
		}
		return size
	}
	
	@Suppress("UNCHECKED_CAST")
	override fun <E> readList(decoder: Decoder<E>): List<E> {
		val size = readSize()
		
		if (size == 0)
			return emptyList()
		
		if (Decoders.BOOLEAN == decoder)
			return BooleanArrayList(readBooleanArray(size)) as List<E>
		if (Decoders.BYTE == decoder)
			return ByteArrayList(readByteArray(size)) as List<E>
		if (Decoders.INT == decoder)
			return IntArrayList(readIntArray(size)) as List<E>
		if (Decoders.LONG == decoder)
			return LongArrayList(readLongArray(size)) as List<E>
		if (Decoders.DOUBLE == decoder)
			return DoubleArrayList(readDoubleArray(size)) as List<E>
		
		val list = ArrayList<E>(min(size, readableSize))
		repeat(size) {
			list.add(decoder())
		}
		return list
	}
	
	@Suppress("UNCHECKED_CAST")
	override fun <E> readList(target: MutableCollection<E>, decoder: Decoder<E>): Int {
		val size = readSize()
		
		if (size > 0) {
			if (Decoders.BOOLEAN == decoder) {
				for (b in readBooleanArray(size)) {
					target.add(b as E)
				}
			}
			else {
				repeat(size) {
					target.add(decoder())
				}
			}
		}
		
		return size
	}
	
	@Suppress("UNCHECKED_CAST")
	override fun <E> readList(target: Array<E>, decoder: Decoder<E>): Int {
		val size = readSize()
		checkReadTarget(target.size, 0, size)
		
		if (size > 0) {
			if (Decoders.BOOLEAN == decoder) {
				readBooleanArray(size).forEachIndexed { i, b ->
					target[i] = b as E
				}
			}
			else {
				repeat(size) {
					target[it] = decoder()
				}
			}
		}
		
		return size
	}
	
	override fun <K, V> readMap(keyDecoder: Decoder<K>, valueDecoder: Decoder<V>): Map<K, V> {
		val size = readSize()
		
		if (size == 0)
			return emptyMap()
		
		val map = HashMap<K, V>(min(size, readableSize), 1f)
		
		repeat(size) {
			map[keyDecoder()] = valueDecoder()
		}
		
		return map
	}
	
	override fun <K, V> readMap(target: MutableMap<K, V>, keyDecoder: Decoder<K>, valueDecoder: Decoder<V>): Int {
		val size = readSize()
		
		repeat(size) {
			target[keyDecoder()] = valueDecoder()
		}
		
		return size
	}
	
	override fun <E> read(decoder: Decoder<E>): E {
		return decoder(this)
	}
	
	override fun readIterate(action: (index: Int) -> Unit): Int {
		val size = readSize()
		
		repeat(size, action)
		
		return size
	}
	
	override fun readDateTime(): Instant {
		val seconds = readLong()
		val value = Instant.fromEpochSeconds(seconds)
		if (value.epochSeconds != seconds) {
			throw BiserReadException("Date time is out of range ($seconds)")
		}
		return value
	}
	
	override fun readDateTimeNullable(): Instant? {
		return if (readBoolean()) readDateTime() else null
	}
	
	protected abstract fun readToMemory(size: Int)
	
	protected abstract fun readByteArray(target: ByteArray, offset: Int, size: Int)
	
	private fun readSize(): Int {
		val size = readInt()
		if (size < 0)
			throw BiserReadNegativeSizeException(size)
		return size
	}
	
	private fun checkReadable(size: Long) {
		val available = readableSize
		if (size > available)
			throw BiserReadUnderflowException(size, available)
	}
	
	private fun booleanBytes(size: Int): Long {
		return (size + 7L) / 8
	}
	
	private fun readCompactInt(b: Int): Int {
		when {
			b and 0x80 == 0x00 ->
				return b
			
			b == 0xFF          ->
				return -1
			
			b and 0xC0 == 0x80 ->
				return ((b and 0x3F).shl(8) or i(readByte())) + 128
			
			b and 0xE0 == 0xC0 -> {
				readToMemory(2)
				return ((b and 0x1F).shl(16) or i(memory[0]).shl(8) or i(memory[1])) + 16512
			}
			
			b and 0xF0 == 0xE0 -> {
				readToMemory(3)
				return ((b and 0x0F).shl(24) or i(memory[0]).shl(16) or i(memory[1]).shl(8) or i(memory[2])) + 2113664
			}
			
			b and 0xF8 == 0xF0 -> {
				readToMemory(3)
				return ((b and 0x07).shl(24) or i(memory[0]).shl(16) or i(memory[1]).shl(8) or i(memory[2])) + 270549120
			}
			
			b and 0xFC == 0xF8 -> {
				readToMemory(3)
				return ((b and 0x03).shl(24) or i(memory[0]).shl(16) or i(memory[1]).shl(8) or i(memory[2])) + 404766848
			}
			
			else               -> {
				// 0xFC, 0xFD: 0xFE и 0xFF разбираются раньше
				readToMemory(3)
				return ((b and 0x01 or 0xFE).shl(24) or i(memory[0]).shl(16) or i(memory[1]).shl(8) or i(memory[2])) - 1
			}
		}
	}
	
	private fun readBooleanArray(size: Int): BooleanArray {
		if (size == 0)
			return EMPTY_BOOLEAN_ARRAY
		
		checkReadable(booleanBytes(size))
		return BooleanArray(size).also { readBooleanArray(it, 0, size) }
	}
	
	private fun readByteArray(size: Int): ByteArray {
		if (size == 0)
			return EMPTY_BYTE_ARRAY
		
		checkReadable(size.toLong())
		return ByteArray(size).also { readByteArray(it, 0, size) }
	}
	
	private fun readIntArray(size: Int): IntArray {
		if (size == 0)
			return EMPTY_INT_ARRAY
		
		checkReadable(size.toLong())
		return IntArray(size).also { readIntArray(it, 0, size) }
	}
	
	private fun readLongArray(size: Int): LongArray {
		if (size == 0)
			return EMPTY_LONG_ARRAY
		
		checkReadable(size.toLong())
		return LongArray(size).also { readLongArray(it, 0, size) }
	}
	
	private fun readDoubleArray(size: Int): DoubleArray {
		if (size == 0)
			return EMPTY_DOUBLE_ARRAY
		
		checkReadable(size * 8L)
		return DoubleArray(size).also { readDoubleArray(it, 0, size) }
	}
	
	private fun readBooleanArray(target: BooleanArray, offset: Int, size: Int) {
		var bit = 7
		var byte = 0
		
		repeat(size) {
			if (++bit == 8) {
				bit = 0
				byte = i(readByte())
			}
			val m = 1 shl bit
			target[offset + it] = byte and m == m
		}
		
		if (byte ushr (bit + 1) != 0)
			throw BiserReadException("Illegal boolean array padding (0x${byte.toByte().toHexString()})")
	}
	
	private fun readIntArray(target: IntArray, offset: Int, size: Int) {
		repeat(size) {
			target[offset + it] = readInt()
		}
	}
	
	private fun readLongArray(target: LongArray, offset: Int, size: Int) {
		repeat(size) {
			target[offset + it] = readLong()
		}
	}
	
	private fun readDoubleArray(target: DoubleArray, offset: Int, size: Int) {
		repeat(size) {
			target[offset + it] = readDouble()
		}
	}
	
	private fun readLongRaw(): Long {
		readToMemory(8)
		
		return (memory[0].toLong() and 0xFF shl 56)
			.or(memory[1].toLong() and 0xFF shl 48)
			.or(memory[2].toLong() and 0xFF shl 40)
			.or(memory[3].toLong() and 0xFF shl 32)
			.or(memory[4].toLong() and 0xFF shl 24)
			.or(memory[5].toLong() and 0xFF shl 16)
			.or(memory[6].toLong() and 0xFF shl 8)
			.or(memory[7].toLong() and 0xFF)
	}
}
