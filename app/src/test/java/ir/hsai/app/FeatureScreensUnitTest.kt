package ir.hsai.app

import ir.hsai.app.data.notifications.DeadlineReminderScheduler
import ir.hsai.app.ui.screens.tools.ImageCompressor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.IOException
import java.io.InputStream
import java.time.ZoneId
import java.time.ZonedDateTime

class FeatureScreensUnitTest {

    @Test
    fun imageCompressor_calculateInSampleSize_keepsLongestEdgeWithin1600Px() {
        assertEquals(1, ImageCompressor.calculateInSampleSize(1200, 800, 1600))
        assertEquals(1, ImageCompressor.calculateInSampleSize(1600, 1600, 1600))
        assertEquals(2, ImageCompressor.calculateInSampleSize(1601, 1200, 1600))
        assertEquals(2, ImageCompressor.calculateInSampleSize(3200, 2400, 1600))
        assertEquals(4, ImageCompressor.calculateInSampleSize(3201, 2400, 1600))
        assertEquals(4, ImageCompressor.calculateInSampleSize(4800, 6400, 1600))
        assertEquals(8, ImageCompressor.calculateInSampleSize(8000, 6000, 1600))
        assertEquals(1, ImageCompressor.calculateInSampleSize(0, 0, 1600))
        assertEquals(1, ImageCompressor.calculateInSampleSize(-100, 500, 1600))
    }

    @Test
    fun imageCompressor_failsSafelyOnNullEmptyCorruptAndThrowingStreams() {
        val nullRes = ImageCompressor.compressInputStream(null)
        assertTrue(nullRes.isFailure)
        assertTrue(nullRes.exceptionOrNull()?.message?.isNotBlank() == true)

        val emptyBytesRes = ImageCompressor.compressBytes(byteArrayOf())
        assertTrue(emptyBytesRes.isFailure)

        val emptyStreamRes = ImageCompressor.compressInputStream(ByteArrayInputStream(byteArrayOf()))
        assertTrue(emptyStreamRes.isFailure)

        val corruptStreamRes = ImageCompressor.compressInputStream(
            ByteArrayInputStream("corrupt-not-an-image".toByteArray())
        )
        assertTrue(corruptStreamRes.isFailure)

        val ioThrowingStream = object : InputStream() {
            override fun read(): Int {
                throw IOException("Simulated read failure")
            }
        }
        val ioRes = ImageCompressor.compressInputStream(ioThrowingStream)
        assertTrue(ioRes.isFailure)
        assertTrue(ioRes.exceptionOrNull() is IOException)

        val securityThrowingStream = object : InputStream() {
            override fun read(): Int {
                throw SecurityException("Simulated permission revocation")
            }
        }
        val securityRes = ImageCompressor.compressInputStream(securityThrowingStream)
        assertTrue(securityRes.isFailure)
        assertTrue(securityRes.exceptionOrNull() is SecurityException)
    }

    @Test
    fun deadlineReminderScheduler_computesTehranDelayForFutureAndNullForPast() {
        val tehran = ZoneId.of("Asia/Tehran")
        val nowMillis = ZonedDateTime.of(2026, 5, 10, 14, 0, 0, 0, tehran)
            .toInstant()
            .toEpochMilli()

        // 5 days in future: 2026-05-15 -> reminder at 2026-05-14 09:00 Asia/Tehran
        val expectedFiveDayTarget = ZonedDateTime.of(2026, 5, 14, 9, 0, 0, 0, tehran)
            .toInstant()
            .toEpochMilli()
        val fiveDayDelay = DeadlineReminderScheduler.computeReminderDelayMillis(
            dueDateIso = "2026-05-15",
            nowMillis = nowMillis,
            zoneId = tehran
        )
        assertEquals(expectedFiveDayTarget - nowMillis, fiveDayDelay)

        // Tomorrow (2026-05-11) when now is 14:00 today -> next morning 2026-05-11 09:00 Asia/Tehran
        val expectedTomorrowTarget = ZonedDateTime.of(2026, 5, 11, 9, 0, 0, 0, tehran)
            .toInstant()
            .toEpochMilli()
        val tomorrowDelay = DeadlineReminderScheduler.computeReminderDelayMillis(
            dueDateIso = "2026-05-11",
            nowMillis = nowMillis,
            zoneId = tehran
        )
        assertEquals(expectedTomorrowTarget - nowMillis, tomorrowDelay)

        // Today (2026-05-10) when now is 14:00 today -> 1 minute fallback
        val todayDelay = DeadlineReminderScheduler.computeReminderDelayMillis(
            dueDateIso = "2026-05-10",
            nowMillis = nowMillis,
            zoneId = tehran
        )
        assertEquals(60_000L, todayDelay)

        // Persian digits input also supported
        val persianDigitsDelay = DeadlineReminderScheduler.computeReminderDelayMillis(
            dueDateIso = "۲۰۲۶-۰۵-۱۵",
            nowMillis = nowMillis,
            zoneId = tehran
        )
        assertNotNull(persianDigitsDelay)
        assertEquals(fiveDayDelay, persianDigitsDelay)

        // Past due dates return null
        assertNull(
            DeadlineReminderScheduler.computeReminderDelayMillis(
                dueDateIso = "2026-05-09",
                nowMillis = nowMillis,
                zoneId = tehran
            )
        )
        assertNull(
            DeadlineReminderScheduler.computeReminderDelayMillis(
                dueDateIso = "invalid-date",
                nowMillis = nowMillis,
                zoneId = tehran
            )
        )
        assertNull(
            DeadlineReminderScheduler.computeReminderDelayMillis(
                dueDateIso = "",
                nowMillis = nowMillis,
                zoneId = tehran
            )
        )
    }

    @Test
    fun deadlineReminderScheduler_uniqueWorkNameIsDeterministic() {
        assertEquals("deadline_42", DeadlineReminderScheduler.uniqueWorkName("42"))
        assertEquals("deadline_42", DeadlineReminderScheduler.uniqueWorkName(" 42 "))
        assertEquals("deadline_default", DeadlineReminderScheduler.uniqueWorkName(""))
    }
}
