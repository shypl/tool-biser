package org.shypl.tool.biser

import kotlin.reflect.KClass

open class BiserException(message: String, cause: Throwable? = null) : RuntimeException(message, cause)

open class BiserReadException(message: String, cause: Throwable? = null) : BiserException(message, cause)

open class BiserReadNegativeSizeException(size: Int) : BiserReadException("Negative size ($size)")

open class BiserReadUnderflowException(message: String, cause: Throwable? = null) : BiserReadException(message, cause) {
	constructor(requestedSize: Long, availableSize: Int) : this("Not enough data to read (requested: $requestedSize, available: $availableSize)")
}

open class BiserReadTrailingDataException(size: Int) : BiserReadException("Unread data remains ($size bytes)")

open class BiserWriteException(message: String, cause: Throwable? = null) : BiserException(message, cause)

open class EncoderException(message: String, cause: Throwable? = null) : BiserWriteException(message, cause)

open class DecoderException(message: String, cause: Throwable? = null) : BiserReadException(message, cause)

class UnknownEntityEncoderException(entity: Any) : EncoderException("Entity ${entity::class} is unknown for encode")

class UnknownIdDecoderException(id: Int, type: KClass<*>) : DecoderException("Id $id is unknown for decode $type")
