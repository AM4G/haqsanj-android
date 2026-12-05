package ir.hsai.app

import ir.hsai.app.data.local.DocumentDownloader
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import okhttp3.mockwebserver.SocketPolicy
import org.json.JSONObject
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
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference

class HsaiApiClientTest {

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

    @Test
    fun sseParser_ignoresReasoningEvents() {
        val ev1 = SseEventParser.parse("reasoning", """{"text":"internal chain of thought"}""")
        assertTrue(ev1 is SseEventParser.Event.Ignored)

        val ev2 = SseEventParser.parse(null, """{"type":"reasoning","content":"secret"}""")
        assertTrue(ev2 is SseEventParser.Event.Ignored)
    }

    @Test
    fun sseParser_parsesStageDeltaCitationsAndDone() {
        val stage = SseEventParser.parse("stage", """{"label":"در حال جست‌وجو در قوانین"}""")
        assertEquals(SseEventParser.Event.Stage("در حال جست‌وجو در قوانین"), stage)

        val delta = SseEventParser.parse("delta", """{"delta":"سلام"}""")
        assertEquals(SseEventParser.Event.Delta("سلام"), delta)

        val cites = SseEventParser.parse(
            null,
            """{"citations":[{"article_number":"ماده ۴","law_name":"قانون موجر و مستأجر"}]}"""
        )
        assertTrue(cites is SseEventParser.Event.Citations)
        assertEquals(1, (cites as SseEventParser.Event.Citations).items.size)

        val done = SseEventParser.parse(null, "[DONE]")
        assertTrue(done is SseEventParser.Event.Done)
    }

    @Test
    fun errorParser_extractsNestedErrorMessageWithoutRawJson() {
        val obj = JSONObject("""{"ok":false,"error":{"code":"UNAUTHORIZED","message":"لطفاً ابتدا وارد حساب کاربری خود شوید."}}""")
        assertEquals("لطفاً ابتدا وارد حساب کاربری خود شوید.", ApiErrorParser.extract(obj, 401))
    }

    @Test
    fun documentDocxUrl_isFormattedProperly() {
        val client = HsaiApiClient()
        assertEquals("https://hsai.ir/api/v1/documents/42/docx", client.getDocumentDocxUrl("42"))
        assertEquals(
            "https://hsai.ir/api/v1/documents/doc%2042%2Fa/docx",
            client.getDocumentDocxUrl("doc 42/a")
        )
    }

    @Test
    fun sseParser_preservesWhitespaceOnlyDeltasAndMultiFieldEvents() {
        val spaceEv = SseEventParser.parse("delta", """{"delta":" "}""")
        assertEquals(SseEventParser.Event.Delta(" "), spaceEv)

        val newlineEv = SseEventParser.parse("delta", """{"token":"\n\n"}""")
        assertEquals(SseEventParser.Event.Delta("\n\n"), newlineEv)

        val multiEvents = SseEventParser.parseEvents(
            null,
            """{"consultation_id":"c-77","delta":" ","citations":[{"id":"101","article_number":"ماده ۱۰","law_name":"قانون مدنی","official_text":"متن رسمی ماده ۱۰","summary":"توضیح ساده"}]}"""
        )
        assertTrue(multiEvents.any { it == SseEventParser.Event.ConsultationId("c-77") })
        assertTrue(multiEvents.any { it == SseEventParser.Event.Delta(" ") })
        val citeEvent = multiEvents.filterIsInstance<SseEventParser.Event.Citations>().firstOrNull()
        assertNotNull(citeEvent)
        assertEquals(1, citeEvent!!.structuredItems.size)
        assertEquals("101", citeEvent.structuredItems[0].id)
        assertEquals("متن رسمی ماده ۱۰", citeEvent.structuredItems[0].officialText)
        assertEquals("ماده ۱۰ · قانون مدنی", citeEvent.structuredItems[0].displayLabel())
    }

    @Test
    fun sseParser_ignoresNullStringsInJson() {
        val obj = JSONObject("""{"summary":null,"title":"null","notes":" NULL ","valid":"متن واقعی"}""")
        assertEquals("", obj.optStringSafe("summary"))
        assertEquals("fallback", obj.optStringSafe("summary", "fallback"))
        assertEquals("", obj.optStringSafe("title"))
        assertNull(obj.optStringOrNull("notes"))
        assertEquals("متن واقعی", obj.optStringSafe("valid"))

        val ev = SseEventParser.parseEvents(
            null,
            """{"delta":"سلام","error":null,"consultation_id":null,"summary":null}"""
        )
        assertEquals(1, ev.size)
        assertEquals(SseEventParser.Event.Delta("سلام"), ev[0])

        val errObj = JSONObject("""{"error":null,"message":null,"detail":"جزئیات خطا"}""")
        assertEquals("جزئیات خطا", ApiErrorParser.extract(errObj, 400))
    }

    @Test
    fun streamChat_retriesOnceOn401WithSingleFlightRefresh() = runBlocking {
        val accessToken = AtomicReference("expired-token")
        val refreshToken = AtomicReference("refresh-1")
        val refreshCount = AtomicInteger(0)
        val refreshAuthHeader = AtomicReference<String?>("UNSET")
        val both401Seen = CountDownLatch(2)

        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                val auth = request.getHeader("Authorization")
                return when {
                    path.endsWith("/auth/refresh") -> {
                        refreshCount.incrementAndGet()
                        refreshAuthHeader.set(auth)
                        MockResponse()
                            .setResponseCode(200)
                            .setBody("""{"ok":true,"data":{"access_token":"fresh-token","refresh_token":"refresh-2"}}""")
                    }
                    path.endsWith("/me") -> {
                        if (auth == "Bearer expired-token") {
                            both401Seen.countDown()
                            both401Seen.await(2, TimeUnit.SECONDS)
                            MockResponse().setResponseCode(401).setBody("""{"ok":false,"error":"UNAUTHORIZED"}""")
                        } else if (auth == "Bearer fresh-token") {
                            MockResponse().setResponseCode(200).setBody("""{"ok":true,"data":{"id":"u1","name":"علی"}}""")
                        } else {
                            MockResponse().setResponseCode(401)
                        }
                    }
                    path.endsWith("/chat/stream") -> {
                        if (auth == "Bearer expired-token") {
                            both401Seen.countDown()
                            both401Seen.await(2, TimeUnit.SECONDS)
                            MockResponse().setResponseCode(401).setBody("""{"ok":false,"error":"UNAUTHORIZED"}""")
                        } else if (auth == "Bearer fresh-token") {
                            MockResponse()
                                .setResponseCode(200)
                                .setHeader("Content-Type", "text/event-stream")
                                .setBody("data: {\"delta\":\"پاسخ\"}\n\ndata: {\"delta\":\" \"}\n\ndata: {\"delta\":\"معتبر\"}\n\ndata: [DONE]\n\n")
                        } else {
                            MockResponse().setResponseCode(401)
                        }
                    }
                    else -> MockResponse().setResponseCode(404)
                }
            }
        }

        val client = HsaiApiClient(
            tokenProvider = { accessToken.get() },
            refreshTokenProvider = { refreshToken.get() },
            onTokensUpdated = { newAccess, newRefresh ->
                accessToken.set(newAccess)
                if (!newRefresh.isNullOrBlank()) refreshToken.set(newRefresh)
            },
            baseUrl = server.url("/api/v1/").toString()
        )

        val streamed = StringBuilder()
        var doneCount = 0
        var errorText: String? = null

        val meDeferred = async(Dispatchers.IO) { client.fetchMe() }
        val streamDeferred = async(Dispatchers.IO) {
            client.streamChat(
                message = "سلام",
                onStage = {},
                onDelta = { streamed.append(it) },
                onCitations = {},
                onConsultationId = {},
                onError = { errorText = it },
                onDone = { doneCount++ }
            )
        }

        val meResult = meDeferred.await()
        streamDeferred.await()

        assertTrue("Expected fetchMe ok after single-flight refresh, got ${meResult.error}", meResult.ok)
        assertEquals("علی", meResult.data?.name)
        assertNull("Unexpected stream error: $errorText", errorText)
        assertEquals("پاسخ معتبر", streamed.toString())
        assertEquals(1, doneCount)
        assertEquals(1, refreshCount.get())
        assertNull("auth/refresh must NOT receive stale Authorization header", refreshAuthHeader.get())
        assertEquals("fresh-token", accessToken.get())
        assertEquals("refresh-2", refreshToken.get())
    }

    @Test
    fun streamChat_doesNotCallOnDoneAfterError() = runBlocking {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "text/event-stream")
                .setBody(
                    "event: delta\n" +
                        "data: {\"delta\":\"شروع\"}\n\n" +
                        "event: error\n" +
                        "data: {\"error\":{\"message\":\"سهمیه پیام شما به پایان رسیده است.\"}}\n\n" +
                        "data: [DONE]\n\n"
                )
        )

        val client = HsaiApiClient(baseUrl = server.url("/api/v1/").toString())
        var errorMessage: String? = null
        var doneCalled = false
        val deltaAcc = StringBuilder()

        client.streamChat(
            message = "سوال",
            onStage = {},
            onDelta = { deltaAcc.append(it) },
            onCitations = {},
            onConsultationId = {},
            onError = { errorMessage = it },
            onDone = { doneCalled = true }
        )

        assertEquals("شروع", deltaAcc.toString())
        assertEquals("سهمیه پیام شما به پایان رسیده است.", errorMessage)
        assertFalse("onDone must NOT be invoked after Event.Error", doneCalled)
    }

    @Test
    fun streamChat_cancelsCleanlyWithoutError() = runBlocking {
        val firstDeltaSignal = CompletableDeferred<Unit>()
        val paddedBody = "data: {\"delta\":\"اول\"}\n\n" +
            "data: {\"delta\":\"${"ب".repeat(2048)}\"}\n\n"

        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "text/event-stream")
                .setBody(paddedBody)
                .throttleBody(32, 250, TimeUnit.MILLISECONDS)
        )

        val client = HsaiApiClient(baseUrl = server.url("/api/v1/").toString())
        var errorReceived: String? = null
        var doneCalled = false

        val job = launch {
            client.streamChat(
                message = "سوال",
                onStage = {},
                onDelta = {
                    if (!firstDeltaSignal.isCompleted) firstDeltaSignal.complete(Unit)
                },
                onCitations = {},
                onConsultationId = {},
                onError = { errorReceived = it },
                onDone = { doneCalled = true }
            )
        }

        firstDeltaSignal.await()
        job.cancelAndJoin()

        assertNull("Cancelled stream must not emit onError", errorReceived)
        assertFalse("Cancelled stream must not emit onDone", doneCalled)
    }

    @Test
    fun executeRequest_doesNotClearSessionOnIoOr5xx_clearsOnRefresh401() = runBlocking {
        val expiredCount = AtomicInteger(0)

        // 1. 503 on refresh must NOT clear session
        server.enqueue(MockResponse().setResponseCode(401).setBody("""{"ok":false}"""))
        server.enqueue(MockResponse().setResponseCode(503).setBody("""{"ok":false}"""))

        val client = HsaiApiClient(
            tokenProvider = { "tok-1" },
            refreshTokenProvider = { "ref-1" },
            baseUrl = server.url("/api/v1/").toString(),
            onSessionExpired = { expiredCount.incrementAndGet() }
        )

        val res503 = client.fetchMe()
        assertFalse(res503.ok)
        assertEquals("503 on refresh must NOT invoke onSessionExpired", 0, expiredCount.get())

        // 2. IOException (disconnect) on refresh must NOT clear session
        server.enqueue(MockResponse().setResponseCode(401).setBody("""{"ok":false}"""))
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START))

        val resIo = client.fetchMe()
        assertFalse(resIo.ok)
        assertEquals("IOException on refresh must NOT invoke onSessionExpired", 0, expiredCount.get())

        // 3. Explicit 401 on refresh MUST clear session
        server.enqueue(MockResponse().setResponseCode(401).setBody("""{"ok":false}"""))
        server.enqueue(MockResponse().setResponseCode(401).setBody("""{"ok":false,"error":"REFRESH_EXPIRED"}"""))

        val res401 = client.fetchMe()
        assertFalse(res401.ok)
        assertEquals("401 on refresh MUST invoke onSessionExpired", 1, expiredCount.get())
    }

    @Test
    fun billingPlans_parsesFeaturesJsonString() = runBlocking {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """
                    {
                      "ok": true,
                      "data": {
                        "items": [
                          {
                            "id": 2,
                            "slug": "basic-monthly",
                            "name": "پایه — ماهانه",
                            "description": "توضیح پلن",
                            "price_toman": 195000,
                            "original_price_toman": 240000,
                            "badge_text": "اقتصادی",
                            "is_popular": 0,
                            "features_json": "[\"۱۵ پرونده در ماه\",\"۱۲۰ پیام\"]"
                          }
                        ]
                      }
                    }
                    """.trimIndent()
                )
        )

        val client = HsaiApiClient(baseUrl = server.url("/api/v1/").toString())
        val res = client.fetchBillingPlans()
        assertTrue(res.ok)
        val plans = res.data!!
        assertEquals(1, plans.size)
        assertEquals("2", plans[0].id)
        assertEquals(listOf("۱۵ پرونده در ماه", "۱۲۰ پیام"), plans[0].features)
        assertFalse(plans[0].isPopular)
    }

    @Test
    fun resolveAppUrl_allowsOnlyHttpsAndResolvesRelativePath() {
        val client = HsaiApiClient(baseUrl = "https://hsai.ir/api/v1/")

        assertEquals(
            "https://hsai.ir/api/auth/google/app/start",
            client.resolveAppUrl("/api/auth/google/app/start")
        )
        assertEquals(
            "https://hsai.ir/api/auth/google/app/start?nonce=n123",
            client.resolveAppUrl("/api/auth/google/app/start", mapOf("nonce" to "n123"))
        )
        assertEquals(
            "https://hsai.ir/auth/callback",
            client.resolveAppUrl("https://hsai.ir/auth/callback")
        )

        assertNull(client.resolveAppUrl("javascript:alert(1)"))
        assertNull(client.resolveAppUrl("http://hsai.ir/api/auth/google/app/start"))
        assertNull(client.resolveAppUrl("//evil.example/phish"))

        assertTrue(client.isAllowedExternalUrl("https://gateway.zibal.ir/start/123"))
        assertFalse(client.isAllowedExternalUrl("http://gateway.zibal.ir/start/123"))
        assertFalse(client.isAllowedExternalUrl("javascript:alert(1)"))
        assertFalse(client.isAllowedExternalUrl("tel:02188942100"))
    }

    @Test
    fun configAndAuthAndDeleteAndMyBilling_followContractsAndOmitStaleAuth() = runBlocking {
        // Config with google_redirect_enabled
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"ok":true,"data":{"app_name":"حق‌سنج","google_sign_in_enabled":true,"google_redirect_enabled":true,"sms_otp_enabled":true,"google_app_signin_path":"/api/auth/google/app/start"}}"""
            )
        )
        // OTP send (must omit Authorization)
        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"ok":true}"""))
        // OTP verify (must omit Authorization)
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"ok":true,"data":{"access_token":"otp-acc","refresh_token":"otp-ref","user":{"id":5,"name":"سارا","phone":"09120001122"}}}"""
            )
        )
        // My billing
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"ok":true,"data":{"has_active_plan":true,"plan_slug":"pro-monthly","plan_name":"حرفه‌ای","status":"active","message_limit":500,"used_messages":12}}"""
            )
        )
        // Delete consultation/document/deadline
        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"ok":true}"""))
        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"ok":true}"""))
        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"ok":true}"""))

        val updatedTokens = AtomicReference<Pair<String, String?>>()
        val client = HsaiApiClient(
            tokenProvider = { "stale-token" },
            refreshTokenProvider = { "ref-token" },
            onTokensUpdated = { a, r -> updatedTokens.set(a to r) },
            baseUrl = server.url("/api/v1/").toString()
        )

        val cfg = client.fetchConfig()
        assertTrue(cfg.ok)
        assertTrue(cfg.data!!.googleRedirectEnabled)
        assertTrue(cfg.data!!.smsOtpEnabled)
        assertNull(server.takeRequest().getHeader("Authorization"))

        val otpSend = client.sendOtp("09120001122")
        assertTrue(otpSend.ok)
        val otpSendReq = server.takeRequest()
        assertEquals("/api/v1/auth/otp/send", otpSendReq.path)
        assertNull(otpSendReq.getHeader("Authorization"))

        val otpVerify = client.verifyOtp("09120001122", "123456")
        assertTrue(otpVerify.ok)
        assertEquals("otp-acc", otpVerify.data?.first)
        assertEquals("سارا", otpVerify.data?.second?.name)
        assertNull(server.takeRequest().getHeader("Authorization"))

        val myBilling = client.fetchMyBilling()
        assertTrue(myBilling.ok)
        assertTrue(myBilling.data!!.hasActivePlan)
        assertEquals("pro-monthly", myBilling.data!!.planSlug)
        assertEquals(500, myBilling.data!!.messageLimit)
        assertEquals("Bearer stale-token", server.takeRequest().getHeader("Authorization"))

        assertTrue(client.deleteConsultation("c 1").ok)
        assertEquals("DELETE", server.takeRequest().let { req ->
            assertEquals("/api/v1/consultations/c%201", req.path)
            req.method
        })
        assertTrue(client.deleteDocument("d/2").ok)
        assertEquals("/api/v1/documents/d%2F2", server.takeRequest().path)
        assertTrue(client.deleteDeadline("dl#3").ok)
        assertEquals("/api/v1/deadlines/dl%233", server.takeRequest().path)
    }

    @Test
    fun documentDownloader_retries401AndCleansPartialTempFileOnFailure() = runBlocking {
        val docsDir = tempFolder.newFolder("docs")
        val token = AtomicReference("old-doc-token")

        // 1. 401 -> refresh -> 200 docx bytes
        server.enqueue(MockResponse().setResponseCode(401).setBody("""{"ok":false}"""))
        server.enqueue(
            MockResponse().setResponseCode(200)
                .setBody("""{"ok":true,"data":{"access_token":"new-doc-token"}}""")
        )
        server.enqueue(MockResponse().setResponseCode(200).setBody("PK-DOCX-BYTES"))

        val client = HsaiApiClient(
            tokenProvider = { token.get() },
            refreshTokenProvider = { "ref-doc" },
            onTokensUpdated = { a, _ -> token.set(a) },
            baseUrl = server.url("/api/v1/").toString()
        )
        val downloader = DocumentDownloader(client)

        val okRes = downloader.downloadToDirectory(docsDir, "99", "دادخواست / آزمایشی:۱")
        assertTrue("Expected download ok, got ${okRes.error}", okRes.ok)
        val file = okRes.data!!
        assertTrue(file.exists())
        assertTrue(file.name.endsWith(".docx"))
        assertFalse(file.name.contains("/"))
        assertEquals("PK-DOCX-BYTES", file.readText())

        // 2. 500 error leaves no partial .tmp files
        server.enqueue(MockResponse().setResponseCode(500).setBody("""{"ok":false}"""))
        val failRes = downloader.downloadToDirectory(docsDir, "100", "شکواییه خراب")
        assertFalse(failRes.ok)
        val leftoverTemps = docsDir.listFiles()?.filter { it.name.startsWith(".tmp_") }.orEmpty()
        assertTrue("Expected no leftover temp files, found $leftoverTemps", leftoverTemps.isEmpty())
    }
}
