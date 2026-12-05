package ir.hsai.app

import android.content.Context
import android.content.ContextWrapper
import ir.hsai.app.data.local.DocumentDownloader
import ir.hsai.app.data.notifications.DeadlineReminderScheduler
import ir.hsai.app.ui.components.JalaliDate
import ir.hsai.app.ui.components.JalaliDateUtils
import ir.hsai.app.ui.components.formatToman
import ir.hsai.app.ui.components.normalizePhoneForDial
import ir.hsai.app.ui.components.toAsciiDigits
import ir.hsai.app.ui.components.toPersianDigits
import ir.hsai.app.ui.navigation.Routes
import ir.hsai.app.ui.screens.tools.ImageCompressor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import okhttp3.mockwebserver.SocketPolicy
import okio.Buffer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.File
import java.io.InputStream
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference

class Gate2EmpiricalProbeTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var server: MockWebServer

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    // -------------------------------------------------------------------------
    // 1. JalaliDateUtils & PersianFormatters differential & boundary probes
    // -------------------------------------------------------------------------

    @Test
    fun jalali_leapYearsAndYearBoundaries_1370to1450() {
        // Check consistency between isJalaliLeapYear and actual day count between Farvardin 1 of consecutive years
        for (jy in 1350..1450) {
            val start = JalaliDateUtils.jalaliToGregorian(jy, 1, 1)
            val nextStart = JalaliDateUtils.jalaliToGregorian(jy + 1, 1, 1)
            val daysInYear = java.time.temporal.ChronoUnit.DAYS.between(start, nextStart).toInt()
            val expectedDays = if (JalaliDateUtils.isJalaliLeapYear(jy)) 366 else 365
            assertEquals("Day count mismatch for Jalali year $jy", expectedDays, daysInYear)
            assertEquals(
                "Month 12 length mismatch for Jalali year $jy",
                if (expectedDays == 366) 30 else 29,
                JalaliDateUtils.jalaliMonthLength(jy, 12)
            )
        }

        // Known leap years (1399, 1403, 1408) vs non-leap (1400, 1404, 1405)
        assertTrue(JalaliDateUtils.isJalaliLeapYear(1399))
        assertEquals(LocalDate.of(2021, 3, 20), JalaliDateUtils.jalaliToGregorian(1399, 12, 30))
        assertFalse(JalaliDateUtils.isJalaliLeapYear(1400))
        assertEquals(LocalDate.of(2022, 3, 20), JalaliDateUtils.jalaliToGregorian(1400, 12, 29))
        assertTrue(JalaliDateUtils.isJalaliLeapYear(1403))
        assertFalse(JalaliDateUtils.isJalaliLeapYear(1404))
        assertFalse(JalaliDateUtils.isJalaliLeapYear(1405))
        assertTrue(JalaliDateUtils.isJalaliLeapYear(1408))
        assertEquals(LocalDate.of(2030, 3, 20), JalaliDateUtils.jalaliToGregorian(1408, 12, 30))
    }

    @Test(expected = IllegalArgumentException::class)
    fun jalali_rejectsEsfand30OnNonLeapYear1404() {
        JalaliDateUtils.jalaliToGregorian(1404, 12, 30)
    }

    @Test(expected = IllegalArgumentException::class)
    fun jalali_rejectsEsfand30OnNonLeapYear1405() {
        JalaliDateUtils.jalaliToGregorian(1405, 12, 30)
    }

    @Test
    fun jalali_gregorianBoundaries_1970_2000_2024_2038_2100_roundTrip() {
        // Unix epoch 1970-01-01 -> 1348/10/11
        assertEquals(JalaliDate(1348, 10, 11), JalaliDateUtils.gregorianToJalali(1970, 1, 1))
        // Y2K leap day 2000-02-29 -> 1378/12/10
        assertEquals(JalaliDate(1378, 12, 10), JalaliDateUtils.gregorianToJalali(2000, 2, 29))
        // 2024 leap day 2024-02-29 -> 1402/12/10
        assertEquals(JalaliDate(1402, 12, 10), JalaliDateUtils.gregorianToJalali(2024, 2, 29))
        // 2038 boundary 2038-01-19 -> 1416/10/30 (1416-01-01 = 2037-03-20; 305 days later = 1416-10-30)
        assertEquals(JalaliDate(1416, 10, 30), JalaliDateUtils.gregorianToJalali(2038, 1, 19))
        // 2100 non-leap century Feb 28 -> Mar 1 (1478-01-01 = 2099-03-20, 1478 is Jalali leap year %33=26)
        val feb28 = JalaliDateUtils.gregorianToJalali(2100, 2, 28)
        val mar01 = JalaliDateUtils.gregorianToJalali(2100, 3, 1)
        assertEquals(JalaliDate(1478, 12, 10), feb28)
        assertEquals(JalaliDate(1478, 12, 11), mar01)

        // Exhaustive bijective round-trip from 1969-01-01 to 2105-12-31
        var d = LocalDate.of(1969, 1, 1)
        val end = LocalDate.of(2105, 12, 31)
        while (!d.isAfter(end)) {
            val j = JalaliDateUtils.gregorianToJalali(d.year, d.monthValue, d.dayOfMonth)
            val g = JalaliDateUtils.jalaliToGregorian(j.year, j.month, j.day)
            assertEquals("Round-trip mismatch on $d", d, g)
            d = d.plusDays(1)
        }
    }

    @Test
    fun jalali_formatJalaliDate_vs_tehranTimezoneUtcMidnightBoundary() {
        // 2026-05-15T22:30:00Z is 2026-05-16 02:00:00+03:30 in Asia/Tehran (1405/02/26)
        val utcLate = "2026-05-15T22:30:00Z"
        val tehran = ZoneId.of("Asia/Tehran")
        val nowBefore = ZonedDateTime.of(2026, 5, 10, 12, 0, 0, 0, tehran).toInstant().toEpochMilli()
        val delay = DeadlineReminderScheduler.computeReminderDelayMillis(utcLate, nowBefore, tehran)
        val expectedForMay16 = ZonedDateTime.of(2026, 5, 15, 9, 0, 0, 0, tehran).toInstant().toEpochMilli() - nowBefore
        assertEquals(expectedForMay16, delay)

        // BUG PROBE: JalaliDateUtils.formatJalaliDate truncates the date string instead of converting Z/offset to Asia/Tehran!
        val formatted = JalaliDateUtils.formatJalaliDate(utcLate)
        assertEquals("Expected Asia/Tehran local Jalali date ۱۴۰۵/۰۲/۲۶ for $utcLate", "۱۴۰۵/۰۲/۲۶", formatted)
    }

    @Test
    fun persianFormatters_boundaryTomanAndDigitsAndPhone() {
        assertEquals("۰ تومان", formatToman(0L))
        assertEquals("-۵۰,۰۰۰ تومان", formatToman(-50_000L))
        assertEquals("۹,۲۲۳,۳۷۲,۰۳۶,۸۵۴,۷۷۵,۸۰۷ تومان", formatToman(Long.MAX_VALUE))
        assertEquals("-۹,۲۲۳,۳۷۲,۰۳۶,۸۵۴,۷۷۵,۸۰۸ تومان", formatToman(Long.MIN_VALUE))

        assertEquals("0123456789", toAsciiDigits("۰۱۲۳۴۵۶۷۸۹"))
        assertEquals("0123456789", toAsciiDigits("٠١٢٣٤٥٦٧٨٩"))
        assertEquals("۰۱۲۳۴۵۶۷۸۹", toPersianDigits("0123456789"))
        assertEquals("۰۱۲۳۴۵۶۷۸۹", toPersianDigits("٠١٢٣٤٥٦٧٨٩"))

        assertEquals("09123456789", normalizePhoneForDial("  ۰۹۱۲-۳۴۵ ۶۷۸۹  "))
        assertEquals("+989123456789", normalizePhoneForDial("+۹۸ ۹۱۲ ۳۴۵ ۶۷۸۹"))
        // BUG PROBE: bare "+" without any digits should normalize to "" so dialPhone doesn't try to dial "tel:+"
        assertEquals("", normalizePhoneForDial("+"))
        assertEquals("", normalizePhoneForDial("+---"))
    }

    // -------------------------------------------------------------------------
    // 2. SseEventParser, HsaiApiClient, DocumentDownloader & URL probes
    // -------------------------------------------------------------------------

    @Test
    fun sseStream_handlesMultilineDataCrlfAndInvalidUtf8Gracefully() = runBlocking {
        // Multi-line JSON split across data: lines with \r\n CRLF, keepalive comments, and plain multiline text
        val part1 = ("event: delta\r\n" +
            "data: {\"delta\":\r\n" +
            "data: \"سلام\"}\r\n\r\n" +
            ": keep-alive comment\r\n\r\n" +
            "data: {\"delta\":\" \"}\r\n\r\n").toByteArray(Charsets.UTF_8)

        // Append a delta with raw invalid UTF-8 bytes 0xFF 0xFE followed by valid text and [DONE]
        val invalidUtf8DeltaPrefix = "data: {\"delta\":\"".toByteArray(Charsets.UTF_8)
        val invalidBytes = byteArrayOf(0xFF.toByte(), 0xFE.toByte())
        val invalidUtf8DeltaSuffix = "\"}\r\n\r\ndata: [DONE]\r\n\r\n".toByteArray(Charsets.UTF_8)

        val buf = Buffer()
            .write(part1)
            .write(invalidUtf8DeltaPrefix)
            .write(invalidBytes)
            .write(invalidUtf8DeltaSuffix)

        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "text/event-stream")
                .setBody(buf)
        )

        val client = HsaiApiClient(baseUrl = server.url("/api/v1/").toString())
        val out = StringBuilder()
        var err: String? = null
        var doneCount = 0

        client.streamChat(
            message = "test",
            onStage = {},
            onDelta = { out.append(it) },
            onCitations = {},
            onConsultationId = {},
            onError = { err = it },
            onDone = { doneCount++ }
        )

        assertNull("Non-UTF-8 or CRLF stream should not crash or error: $err", err)
        assertEquals(1, doneCount)
        assertTrue("Expected 'سلام ' prefix, got '${out}'", out.toString().startsWith("سلام "))
    }

    @Test
    fun sseStream_handlesPlainMultilineTextAndEmptyDataLines() = runBlocking {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "text/event-stream")
                .setBody(
                    "data:\n\n" +
                        "data: خط اول\n" +
                        "data: خط دوم\n\n" +
                        "data: [DONE]\n\n"
                )
        )

        val client = HsaiApiClient(baseUrl = server.url("/api/v1/").toString())
        val out = StringBuilder()
        var err: String? = null
        var doneCount = 0

        client.streamChat(
            message = "test",
            onStage = {},
            onDelta = { out.append(it) },
            onCitations = {},
            onConsultationId = {},
            onError = { err = it },
            onDone = { doneCount++ }
        )

        assertNull(err)
        assertEquals(1, doneCount)
        assertEquals("خط اول\nخط دوم", out.toString())
    }

    @Test
    fun sseParser_corruptOrTruncatedJsonMustNotLeakRawJsonOrReasoning() {
        // Truncated reasoning JSON without eventType
        val truncatedReasoning = SseEventParser.parse(null, """{"type":"reasoning","content":"secret chain""")
        assertFalse(
            "Truncated reasoning JSON leaked as Delta!",
            truncatedReasoning is SseEventParser.Event.Delta && truncatedReasoning.text.contains("reasoning")
        )

        // Corrupt JSON delta
        val corruptJson = SseEventParser.parse("delta", """{"delta":"broken""")
        assertFalse(
            "Corrupt JSON leaked raw braces as Delta!",
            corruptJson is SseEventParser.Event.Delta && corruptJson.text.startsWith("{")
        )
    }

    @Test
    fun apiClient_concurrent401Stampede_singleRefreshAcross4RestAnd1Stream() = runBlocking {
        val access = AtomicReference("expired-1")
        val refresh = AtomicReference("ref-1")
        val refreshCalls = AtomicInteger(0)
        val firstWaveLatch = CountDownLatch(5)

        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                val auth = request.getHeader("Authorization")
                return when {
                    path.endsWith("/auth/refresh") -> {
                        refreshCalls.incrementAndGet()
                        MockResponse().setResponseCode(200)
                            .setBody("""{"ok":true,"data":{"access_token":"fresh-1","refresh_token":"ref-2"}}""")
                    }
                    path.endsWith("/chat/stream") -> {
                        if (auth == "Bearer expired-1") {
                            firstWaveLatch.countDown()
                            firstWaveLatch.await(3, TimeUnit.SECONDS)
                            MockResponse().setResponseCode(401).setBody("""{"ok":false}""")
                        } else if (auth == "Bearer fresh-1") {
                            MockResponse().setResponseCode(200)
                                .setHeader("Content-Type", "text/event-stream")
                                .setBody("data: {\"delta\":\"ok\"}\n\ndata: [DONE]\n\n")
                        } else {
                            MockResponse().setResponseCode(401)
                        }
                    }
                    else -> {
                        if (auth == "Bearer expired-1") {
                            firstWaveLatch.countDown()
                            firstWaveLatch.await(3, TimeUnit.SECONDS)
                            MockResponse().setResponseCode(401).setBody("""{"ok":false}""")
                        } else if (auth == "Bearer fresh-1") {
                            MockResponse().setResponseCode(200).setBody("""{"ok":true,"data":{"items":[],"id":"u1"}}""")
                        } else {
                            MockResponse().setResponseCode(401)
                        }
                    }
                }
            }
        }

        val client = HsaiApiClient(
            tokenProvider = { access.get() },
            refreshTokenProvider = { refresh.get() },
            onTokensUpdated = { a, r ->
                access.set(a)
                if (!r.isNullOrBlank()) refresh.set(r)
            },
            baseUrl = server.url("/api/v1/").toString()
        )

        val streamOut = StringBuilder()
        val jobs = listOf(
            async(Dispatchers.IO) { client.fetchMe().ok },
            async(Dispatchers.IO) { client.fetchDocuments().ok },
            async(Dispatchers.IO) { client.fetchDeadlines().ok },
            async(Dispatchers.IO) { client.fetchConsultations().ok },
            async(Dispatchers.IO) {
                var ok = false
                client.streamChat(
                    message = "hi",
                    onStage = {},
                    onDelta = { streamOut.append(it) },
                    onCitations = {},
                    onConsultationId = {},
                    onError = {},
                    onDone = { ok = true }
                )
                ok
            }
        )

        val results = jobs.awaitAll()
        assertTrue("All 5 concurrent calls should succeed after 1 refresh: $results", results.all { it })
        assertEquals(1, refreshCalls.get())
        assertEquals("ok", streamOut.toString())
    }

    @Test
    fun apiClient_postRefreshSecond401_doesNotLoopInfinitely() = runBlocking {
        val refreshCalls = AtomicInteger(0)
        val expiredCalls = AtomicInteger(0)

        server.enqueue(MockResponse().setResponseCode(401).setBody("""{"ok":false}"""))
        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"ok":true,"data":{"access_token":"still-rejected"}}"""))
        server.enqueue(MockResponse().setResponseCode(401).setBody("""{"ok":false,"error":"STILL_UNAUTHORIZED"}"""))

        val client = HsaiApiClient(
            tokenProvider = { "tok-0" },
            refreshTokenProvider = { "ref-0" },
            onTokensUpdated = { _, _ -> refreshCalls.incrementAndGet() },
            baseUrl = server.url("/api/v1/").toString(),
            onSessionExpired = { expiredCalls.incrementAndGet() }
        )

        val res = client.fetchMe()
        assertFalse(res.ok)
        assertEquals(401, res.statusCode)
        assertEquals(1, refreshCalls.get())
        assertEquals(3, server.requestCount)
    }

    @Test
    fun apiClient_concurrent401StampedeWithExpiredRefresh_invokesSessionExpiredOnce() = runBlocking {
        val access = AtomicReference<String?>("expired-tok")
        val refresh = AtomicReference<String?>("expired-ref")
        val expiredCalls = AtomicInteger(0)
        val refreshCalls = AtomicInteger(0)
        val latch = CountDownLatch(4)

        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return if (path.endsWith("/auth/refresh")) {
                    refreshCalls.incrementAndGet()
                    MockResponse().setResponseCode(401).setBody("""{"ok":false,"error":"REFRESH_REVOKED"}""")
                } else {
                    latch.countDown()
                    latch.await(2, TimeUnit.SECONDS)
                    MockResponse().setResponseCode(401).setBody("""{"ok":false}""")
                }
            }
        }

        val client = HsaiApiClient(
            tokenProvider = { access.get() },
            refreshTokenProvider = { refresh.get() },
            baseUrl = server.url("/api/v1/").toString(),
            onSessionExpired = {
                expiredCalls.incrementAndGet()
                access.set(null)
                refresh.set(null)
            }
        )

        val results = listOf(
            async(Dispatchers.IO) { client.fetchMe() },
            async(Dispatchers.IO) { client.fetchDocuments() },
            async(Dispatchers.IO) { client.fetchDeadlines() },
            async(Dispatchers.IO) { client.fetchConsultations() }
        ).awaitAll()

        assertTrue(results.all { !it.ok })
        assertEquals(1, refreshCalls.get())
        assertEquals(1, expiredCalls.get())
    }

    @Test
    fun streamChat_refresh503OrTimeout_mustNotReport401AuthRequiredErrorOrClearSession() = runBlocking {
        val expiredCalls = AtomicInteger(0)
        server.enqueue(MockResponse().setResponseCode(401).setBody("""{"ok":false}"""))
        server.enqueue(MockResponse().setResponseCode(503).setBody("""{"ok":false,"message":"سرویس موقتاً در دسترس نیست"}"""))

        val client = HsaiApiClient(
            tokenProvider = { "tok-1" },
            refreshTokenProvider = { "ref-1" },
            baseUrl = server.url("/api/v1/").toString(),
            onSessionExpired = { expiredCalls.incrementAndGet() }
        )

        var errMsg: String? = null
        var doneCalled = false
        client.streamChat(
            message = "test",
            onStage = {},
            onDelta = {},
            onCitations = {},
            onConsultationId = {},
            onError = { errMsg = it },
            onDone = { doneCalled = true }
        )

        assertEquals(0, expiredCalls.get())
        assertFalse(doneCalled)
        assertNotNull(errMsg)
        // BUG PROBE: When refresh fails with 503, streamChat currently hardcodes ApiErrorParser.extract(null, 401),
        // which tells ChatViewModel "لطفاً ابتدا وارد حساب کاربری خود شوید." (triggering Login CTA & disabling Retry)!
        assertFalse(
            "streamChat emitted 401 login-required error even though refresh failed with 503: $errMsg",
            errMsg!!.contains("وارد حساب")
        )
    }

    @Test
    fun documentDownloader_sanitizesPathTraversalNullBytesAndLongTitles() {
        val docsDir = tempFolder.newFolder("docs")
        val adversarialTitles = listOf(
            "../etc/passwd",
            "../../secret.docx",
            "/root/.ssh/id_rsa",
            "foo\\..\\..\\bar",
            "bad\u0000null.docx",
            "...",
            ".hidden",
            "",
            "   ",
            "الف".repeat(250)
        )

        for (title in adversarialTitles) {
            val safe = DocumentDownloader.sanitizeFileName(title, "../doc/1")
            assertTrue("Must end with .docx: $safe", safe.endsWith(".docx"))
            assertFalse("Must not contain '/': $safe", safe.contains('/'))
            assertFalse("Must not contain '\\': $safe", safe.contains('\\'))
            assertFalse("Must not contain null byte: $safe", safe.contains('\u0000'))
            assertFalse("Must not be hidden dotfile: $safe", safe.startsWith("."))
            assertTrue("Must be bounded in length: ${safe.length}", safe.length <= 70)
            val resolved = File(docsDir, safe).canonicalPath
            assertTrue(
                "Resolved file escaped docsDir: $resolved",
                resolved.startsWith(docsDir.canonicalPath + File.separator)
            )
        }
    }

    @Test
    fun urlValidation_rejectsDangerousSchemesAndUserinfoBypass() {
        val client = HsaiApiClient(baseUrl = "https://hsai.ir/api/v1/")

        // Dangerous schemes
        assertFalse(client.isAllowedExternalUrl("javascript:alert(1)"))
        assertFalse(client.isAllowedExternalUrl("file:///etc/passwd"))
        assertFalse(client.isAllowedExternalUrl("http://hsai.ir/login"))
        assertFalse(client.isAllowedExternalUrl("data:text/html,<script>alert(1)</script>"))
        assertNull(client.resolveAppUrl("file:///etc/passwd"))
        assertNull(client.resolveAppUrl("javascript:alert(1)"))
        assertNull(client.resolveAppUrl("http://hsai.ir/api/auth/google/app/start"))

        // BUG PROBE: Userinfo phishing bypass (https://hsai.ir@evil.com) and off-origin app URLs
        assertFalse(
            "isAllowedExternalUrl must reject URLs with userinfo credentials (https://hsai.ir@evil.com)",
            client.isAllowedExternalUrl("https://hsai.ir@evil.com/phish")
        )
        assertNull(
            "resolveAppUrl must reject userinfo bypass URLs",
            client.resolveAppUrl("https://hsai.ir@evil.com/auth")
        )
        assertNull(
            "resolveAppUrl must reject off-origin hosts so OAuth nonce cannot leak to evil.com",
            client.resolveAppUrl("https://evil.com/steal", mapOf("nonce" to "secret-nonce"))
        )
    }

    // -------------------------------------------------------------------------
    // 3. ImageCompressor & DeadlineReminderScheduler probes
    // -------------------------------------------------------------------------

    @Test
    fun imageCompressor_extremeAspectRatios1x1AndOverflowAndLimits() {
        assertEquals(1, ImageCompressor.calculateInSampleSize(1, 1, 1600))
        assertEquals(4, ImageCompressor.calculateInSampleSize(4000, 100, 1600))
        assertEquals(4, ImageCompressor.calculateInSampleSize(100, 4000, 1600))
        assertEquals(64, ImageCompressor.calculateInSampleSize(100_000, 10, 1600))

        // BUG PROBE: integer overflow when rawWidth = Int.MAX_VALUE and maxEdgePx = 1
        val hugeSample = ImageCompressor.calculateInSampleSize(Int.MAX_VALUE, 100, 1)
        assertTrue("inSampleSize overflowed for huge dimensions: $hugeSample", hugeSample >= 1_000_000)

        // >25MB stream rejected cleanly
        val bigStream = object : InputStream() {
            private var remaining = 26 * 1024 * 1024
            override fun read(): Int = if (remaining-- > 0) 0 else -1
            override fun read(b: ByteArray, off: Int, len: Int): Int {
                if (remaining <= 0) return -1
                val n = minOf(len, remaining)
                remaining -= n
                return n
            }
        }
        val bigRes = ImageCompressor.compressInputStream(bigStream)
        assertTrue(bigRes.isFailure)

        // 0-byte and corrupt streams rejected cleanly
        assertTrue(ImageCompressor.compressInputStream(ByteArrayInputStream(byteArrayOf())).isFailure)
        assertTrue(ImageCompressor.compressBytes(byteArrayOf(1, 2, 3, 4)).isFailure)
    }

    @Test
    fun deadlineReminderScheduler_tehranDstAndSameDayBoundaries() {
        val tehran = ZoneId.of("Asia/Tehran")
        // Same day at 08:59:30 -> coerced to at least 60s
        val morning085930 = ZonedDateTime.of(2026, 5, 10, 8, 59, 30, 0, tehran).toInstant().toEpochMilli()
        assertEquals(
            60_000L,
            DeadlineReminderScheduler.computeReminderDelayMillis("2026-05-10", morning085930, tehran)
        )

        // Same day at 23:59:30 -> still today before midnight -> 60s
        val night235930 = ZonedDateTime.of(2026, 5, 10, 23, 59, 30, 0, tehran).toInstant().toEpochMilli()
        assertEquals(
            60_000L,
            DeadlineReminderScheduler.computeReminderDelayMillis("2026-05-10", night235930, tehran)
        )

        // Exactly midnight next day -> null (past due)
        val nextMidnight = ZonedDateTime.of(2026, 5, 11, 0, 0, 0, 0, tehran).toInstant().toEpochMilli()
        assertNull(
            DeadlineReminderScheduler.computeReminderDelayMillis("2026-05-10", nextMidnight, tehran)
        )

        // Historical Tehran DST spring-forward day (2021-03-22)
        val beforeDst = ZonedDateTime.of(2021, 3, 20, 10, 0, 0, 0, tehran).toInstant().toEpochMilli()
        val dstDelay = DeadlineReminderScheduler.computeReminderDelayMillis("2021-03-23", beforeDst, tehran)
        val expectedDstTarget = ZonedDateTime.of(2021, 3, 22, 9, 0, 0, 0, tehran).toInstant().toEpochMilli()
        assertEquals(expectedDstTarget - beforeDst, dstDelay)
    }

    // -------------------------------------------------------------------------
    // 4. Deep-link cold-start & Routes contracts
    // -------------------------------------------------------------------------

    @Test
    fun appSessionStore_deepLinkEmittedBeforeCollectorSubscribes_mustBeDelivered() = runBlocking {
        val session = SessionManager(prefs = InMemorySharedPreferences())
        val appState = AppSessionStore(allocateDummyContext(), session)

        // Simulate MainActivity.onCreate calling handleDeepLink BEFORE HaqSanjNavHost's LaunchedEffect starts collecting.
        // We reflectively invoke _deepLinkEvents.tryEmit (same call handleDeepLink executes after parsing Uri)
        // because android.net.Uri.parse is unmocked on JVM.
        val field = AppSessionStore::class.java.getDeclaredField("_deepLinkEvents")
        field.isAccessible = true
        @Suppress("UNCHECKED_CAST")
        val flow = field.get(appState) as kotlinx.coroutines.flow.MutableSharedFlow<DeepLinkEvent>
        flow.tryEmit(DeepLinkEvent.BillingCallback(status = "1", trackId = "tr-99"))

        // Now NavHost composes and starts collecting
        val received = withTimeoutOrNull(2_000L) {
            appState.deepLinkEvents.first()
        }

        // BUG PROBE: MutableSharedFlow(replay = 0) drops events emitted before the collector subscribes!
        assertNotNull(
            "Cold-start deep link emitted in onCreate before NavHost collects was dropped because replay=0!",
            received
        )
    }

    @Test
    fun routes_helpers_handlePatternsQueriesAndEdgeStrings() {
        assertEquals("chat", Routes.baseRoute(null))
        assertEquals("chat", Routes.baseRoute(""))
        assertEquals("chat", Routes.baseRoute(Routes.CHAT_PATTERN))
        assertEquals("guide", Routes.baseRoute("guide/2"))
        assertEquals("forgot", Routes.baseRoute("forgot?email=a@b.com"))
        assertTrue(Routes.isAuthRoute(Routes.LOGIN))
        assertTrue(Routes.isAuthRoute("forgot?email=x"))
        assertFalse(Routes.isAuthRoute(Routes.CHAT))
        assertTrue(Routes.isChatRoute("home"))
        assertTrue(Routes.isChatRoute(Routes.CHAT_PATTERN))
        assertEquals("حق‌سنج", Routes.titleForRoute("unknown_route"))
    }

    private fun allocateDummyContext(): Context {
        val unsafeClass = Class.forName("sun.misc.Unsafe")
        val field = unsafeClass.getDeclaredField("theUnsafe")
        field.isAccessible = true
        val unsafe = field.get(null)
        val allocateInstance = unsafeClass.getMethod("allocateInstance", Class::class.java)
        return allocateInstance.invoke(unsafe, ContextWrapper::class.java) as Context
    }
}
