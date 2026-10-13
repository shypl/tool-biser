package org.shypl.tool.biser

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.time.Instant

class TestDateTime {
	@Test
	fun roundTrip() {
		for (seconds in listOf(0L, 1L, -1L, 1_700_000_000L, -62_135_596_800L, 253_402_300_799L)) {
			val value = Instant.fromEpochSeconds(seconds)
			assertEquals(value, roundTrip(value, Encoders.DATETIME, Decoders.DATETIME))
			assertEquals(value, roundTrip(value, Encoders.DATETIME_NULLABLE, Decoders.DATETIME_NULLABLE))
		}
		assertNull(roundTrip(null, Encoders.DATETIME_NULLABLE, Decoders.DATETIME_NULLABLE))
	}
	
	@Test
	fun fractionIsTruncated() {
		assertEquals(Instant.fromEpochSeconds(1), roundTrip(Instant.fromEpochSeconds(1, 999_999_999), Encoders.DATETIME, Decoders.DATETIME))
		assertEquals(Instant.fromEpochSeconds(-1), roundTrip(Instant.fromEpochSeconds(0, -1), Encoders.DATETIME, Decoders.DATETIME))
	}
	
	@Test
	fun outOfRange() {
		for (seconds in listOf(Long.MAX_VALUE, Long.MIN_VALUE)) {
			assertFailsWith<BiserReadException> { decodeBiser(encodeBiser { writeLong(seconds) }) { readDateTime() } }
		}
	}
}
