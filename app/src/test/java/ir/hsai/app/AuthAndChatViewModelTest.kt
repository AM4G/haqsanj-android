package ir.hsai.app

import android.content.Context
import android.content.ContextWrapper
import androidx.lifecycle.SavedStateHandle
import ir.hsai.app.ui.screens.auth.AuthEvent
import ir.hsai.app.ui.screens.auth.AuthViewModel
import ir.hsai.app.ui.screens.chat.ChatViewModel
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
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
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import java.util.concurrent.TimeUnit

@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(
    private val testDispatcher: TestDispatcher = UnconfinedTestDispatcher()
) : TestWatcher() {
    override fun starting(description: Description) {
        Dispatchers.setMain(testDispatcher)
    }

    override fun finished(description: Description) {
        Dispatchers.resetMain()
    }
}

class AuthAndChatViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var server: MockWebServer
    private lateinit var sessionManager: SessionManager
    private lateinit var appState: AppSessionStore
    private lateinit var apiClient: HsaiApiClient

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        sessionManager = SessionManager(prefs = InMemorySharedPreferences())
        appState = AppSessionStore(
            appContext = allocateDummyContext(),
            sessionManager = sessionManager
        )
        apiClient = HsaiApiClient(
            tokenProvider = { sessionManager.accessToken },
            refreshTokenProvider = { sessionManager.refreshToken },
            onTokensUpdated = { access, refresh -> sessionManager.saveTokens(access, refresh) },
            baseUrl = server.url("/api/v1/").toString(),
            onSessionExpired = { appState.handleSessionExpired() }
        )
        appState.attachApiClient(apiClient)
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun chatViewModel_preservesWhitespaceDeltasAndCitations() = runBlocking {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "text/event-stream")
                .setBody(
                    "data: {\"consultation_id\":\"c-10\",\"delta\":\"سلام\"}\n\n" +
                        "data: {\"delta\":\" \"}\n\n" +
                        "data: {\"delta\":\"دنیا\"}\n\n" +
                        "data: {\"token\":\"\\n\\n\"}\n\n" +
                        "data: {\"delta\":\"ماده ۱۰\",\"citations\":[{\"id\":\"l-1\",\"article_number\":\"ماده ۱۰\",\"law_name\":\"قانون مدنی\",\"official_text\":\"متن ماده ۱۰\"}]}\n\n" +
                        "data: [DONE]\n\n"
                )
        )

        val savedState = SavedStateHandle()
        val vm = ChatViewModel(appState, apiClient, savedState)
        vm.sendChat("پرسش آزمایشی")

        awaitCondition {
            !vm.uiState.value.isStreaming &&
                vm.uiState.value.messages.lastOrNull()?.message?.text == "سلام دنیا\n\nماده ۱۰"
        }

        val state = vm.uiState.value
        assertEquals(2, state.messages.size)
        assertTrue(state.messages[0].message.fromUser)
        assertEquals("پرسش آزمایشی", state.messages[0].message.text)

        val assistant = state.messages[1].message
        assertFalse(assistant.fromUser)
        assertEquals("سلام دنیا\n\nماده ۱۰", assistant.text)
        assertEquals(1, assistant.structuredCitations.size)
        assertEquals("ماده ۱۰", assistant.structuredCitations[0].articleNumber)
        assertEquals("c-10", state.activeConsultationId)
        assertEquals("c-10", appState.activeConsultationId.value)
        assertEquals("c-10", savedState.get<String>(ChatViewModel.KEY_ACTIVE_CONSULTATION_ID))
    }

    @Test
    fun chatViewModel_stopStreamingCancelsStreamCleanly() = runBlocking {
        val paddedBody = "data: {\"delta\":\"بخش اول\"}\n\n" +
            "data: {\"delta\":\"${"ت".repeat(2048)}\"}\n\n"
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "text/event-stream")
                .setBody(paddedBody)
                .throttleBody(32, 250, TimeUnit.MILLISECONDS)
        )

        val vm = ChatViewModel(appState, apiClient, SavedStateHandle())
        vm.sendChat("سوال")

        awaitCondition {
            vm.uiState.value.messages.getOrNull(1)?.message?.text?.startsWith("بخش اول") == true
        }

        vm.stopStreaming()

        val state = vm.uiState.value
        assertFalse(state.isStreaming)
        assertEquals(2, state.messages.size)
        val stoppedMsg = state.messages[1].message
        assertTrue(stoppedMsg.text.startsWith("بخش اول"))
        assertTrue(stoppedMsg.text.endsWith(ChatViewModel.STOPPED_SUFFIX))
        assertNull(stoppedMsg.stage)
        assertFalse(stoppedMsg.isError)
    }

    @Test
    fun chatViewModel_clearsMessagesOnClearSessionLocal() = runBlocking {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "text/event-stream")
                .setBody("data: {\"consultation_id\":\"c-77\",\"delta\":\"پاسخ\"}\n\ndata: [DONE]\n\n")
        )

        val savedState = SavedStateHandle()
        val vm = ChatViewModel(appState, apiClient, savedState)
        vm.sendChat("سوال")

        awaitCondition { !vm.uiState.value.isStreaming && vm.uiState.value.messages.size == 2 }

        appState.clearSessionLocal()

        awaitCondition { vm.uiState.value.messages.isEmpty() }
        assertTrue(vm.uiState.value.messages.isEmpty())
        assertNull(vm.uiState.value.activeConsultationId)
        assertFalse(vm.uiState.value.isStreaming)
        assertNull(savedState.get<String>(ChatViewModel.KEY_ACTIVE_CONSULTATION_ID))
    }

    @Test
    fun chatViewModel_reloadsConsultationFromSavedStateHandleOnRecreation() = runBlocking {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """
                    {
                      "ok": true,
                      "data": {
                        "messages": [
                          {"role": "user", "content": "سوال قبلی"},
                          {"role": "assistant", "content": "پاسخ قبلی"}
                        ]
                      }
                    }
                    """.trimIndent()
                )
        )

        val savedState = SavedStateHandle(
            mapOf(
                ChatViewModel.KEY_ACTIVE_CONSULTATION_ID to "cons-42",
                ChatViewModel.KEY_DRAFT_INPUT to "پیش‌نویس کاربر"
            )
        )
        val vm = ChatViewModel(appState, apiClient, savedState)

        awaitCondition { !vm.uiState.value.loadingHistory && vm.uiState.value.messages.size == 2 }

        val state = vm.uiState.value
        assertEquals("cons-42", state.activeConsultationId)
        assertEquals("پیش‌نویس کاربر", state.draftInput)
        assertEquals("سوال قبلی", state.messages[0].message.text)
        assertTrue(state.messages[0].message.fromUser)
        assertEquals("پاسخ قبلی", state.messages[1].message.text)
        assertFalse(state.messages[1].message.fromUser)
    }

    @Test
    fun chatViewModel_retryLastMessageDoesNotDuplicateUserBubble() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(500).setBody("""{"ok":false}"""))
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "text/event-stream")
                .setBody("data: {\"delta\":\"پاسخ موفق\"}\n\ndata: [DONE]\n\n")
        )

        val vm = ChatViewModel(appState, apiClient, SavedStateHandle())
        vm.sendChat("سوال تکراری")

        awaitCondition {
            !vm.uiState.value.isStreaming && vm.uiState.value.messages.lastOrNull()?.message?.isError == true
        }
        assertEquals(2, vm.uiState.value.messages.size)
        assertTrue(vm.uiState.value.messages[1].canRetry)

        vm.retryLastMessage()

        awaitCondition {
            !vm.uiState.value.isStreaming &&
                vm.uiState.value.messages.lastOrNull()?.message?.text == "پاسخ موفق"
        }

        val state = vm.uiState.value
        assertEquals(2, state.messages.size)
        assertTrue(state.messages[0].message.fromUser)
        assertEquals("سوال تکراری", state.messages[0].message.text)
        assertFalse(state.messages[1].message.isError)
        assertEquals("پاسخ موفق", state.messages[1].message.text)
    }

    @Test
    fun authViewModel_validatesEightCharPasswordOnRegister() = runBlocking {
        val vm = AuthViewModel(appState, apiClient, sessionManager, SavedStateHandle())
        vm.onRegisterNameChange("علی رضایی")
        vm.onRegisterIdentifierChange("ali@example.com")
        vm.onRegisterPasswordChange("1234567")

        vm.submitRegister()

        assertNotNull(vm.uiState.value.registerPasswordError)
        assertEquals(0, server.requestCount)
        assertFalse(appState.isLoggedIn.value)

        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """
                    {
                      "ok": true,
                      "data": {
                        "access_token": "reg-token",
                        "refresh_token": "reg-refresh",
                        "user": {"id": "u1", "name": "علی رضایی", "email": "ali@example.com"}
                      }
                    }
                    """.trimIndent()
                )
        )
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("""{"ok":true,"data":{"id":"u1","name":"علی رضایی","email":"ali@example.com"}}""")
        )

        val collectedEvents = mutableListOf<AuthEvent>()
        val eventJob = launch(start = CoroutineStart.UNDISPATCHED) {
            vm.events.collect { collectedEvents.add(it) }
        }

        vm.onRegisterPasswordChange("12345678")
        vm.submitRegister()

        awaitCondition { appState.isLoggedIn.value && collectedEvents.any { it is AuthEvent.AuthSuccess } }
        eventJob.cancel()

        assertNull(vm.uiState.value.registerPasswordError)
        assertEquals("علی رضایی", appState.userProfile.value.name)
        assertTrue(collectedEvents.any { it is AuthEvent.AuthSuccess })
    }

    @Test
    fun authViewModel_handlesGoogleOAuthNonceMismatchAndValidCodeExchange() = runBlocking {
        val vm = AuthViewModel(appState, apiClient, sessionManager, SavedStateHandle())
        val collectedEvents = mutableListOf<AuthEvent>()
        val eventJob = launch(start = CoroutineStart.UNDISPATCHED) {
            vm.events.collect { collectedEvents.add(it) }
        }

        sessionManager.saveOAuthNonce("expected-nonce-1")
        vm.handleGoogleAuthCallback(
            DeepLinkEvent.GoogleAuthCallback(
                code = "code-1",
                error = null,
                nonce = "wrong-nonce",
                accessToken = null,
                refreshToken = null
            )
        )

        assertEquals(0, server.requestCount)
        assertFalse(appState.isLoggedIn.value)
        awaitCondition {
            collectedEvents.any {
                it is AuthEvent.Notify && it.message == "نشست امنیتی ورود با گوگل معتبر نیست؛ دوباره تلاش کنید"
            }
        }

        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """
                    {
                      "ok": true,
                      "data": {
                        "access_token": "g-acc",
                        "refresh_token": "g-ref",
                        "user": {"id": "u2", "name": "سارا", "email": "sara@example.com"}
                      }
                    }
                    """.trimIndent()
                )
        )
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("""{"ok":true,"data":{"id":"u2","name":"سارا","email":"sara@example.com"}}""")
        )

        sessionManager.saveOAuthNonce("valid-nonce-2")
        vm.handleGoogleAuthCallback(
            DeepLinkEvent.GoogleAuthCallback(
                code = "good-code",
                error = null,
                nonce = "valid-nonce-2",
                accessToken = null,
                refreshToken = null
            )
        )

        awaitCondition { appState.isLoggedIn.value && collectedEvents.any { it is AuthEvent.AuthSuccess } }
        eventJob.cancel()

        assertEquals("سارا", appState.userProfile.value.name)
        assertTrue(collectedEvents.any { it is AuthEvent.AuthSuccess })
    }

    @Test
    fun authViewModel_handlesSmsOtpSendAndVerifyFlow() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"ok":true}"""))
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """
                    {
                      "ok": true,
                      "data": {
                        "access_token": "otp-acc",
                        "refresh_token": "otp-ref",
                        "user": {"id": "u3", "name": "رضا", "phone": "09123456789"}
                      }
                    }
                    """.trimIndent()
                )
        )
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("""{"ok":true,"data":{"id":"u3","name":"رضا","phone":"09123456789"}}""")
        )

        val vm = AuthViewModel(appState, apiClient, sessionManager, SavedStateHandle())
        val collectedEvents = mutableListOf<AuthEvent>()
        val eventJob = launch(start = CoroutineStart.UNDISPATCHED) {
            vm.events.collect { collectedEvents.add(it) }
        }

        vm.onOtpPhoneChange("۰۹۱۲۳۴۵۶۷۸۹")
        vm.sendOtp()

        awaitCondition { vm.uiState.value.otpCodeSent }
        assertEquals("09123456789", vm.uiState.value.otpPhone)
        assertTrue(vm.uiState.value.otpCountdownSeconds in 58..60)

        val sendReq = server.takeRequest()
        assertEquals("/api/v1/auth/otp/send", sendReq.path)
        assertEquals("09123456789", JSONObject(sendReq.body.readUtf8()).getString("phone"))

        vm.onOtpCodeChange("۱۲۳۴۵۶")
        vm.verifyOtp()

        awaitCondition { appState.isLoggedIn.value && collectedEvents.any { it is AuthEvent.AuthSuccess } }
        eventJob.cancel()

        val verifyReq = server.takeRequest()
        assertEquals("/api/v1/auth/otp/verify", verifyReq.path)
        val verifyJson = JSONObject(verifyReq.body.readUtf8())
        assertEquals("09123456789", verifyJson.getString("phone"))
        assertEquals("123456", verifyJson.getString("code"))
        assertEquals("09123456789", appState.userProfile.value.phone)
        assertTrue(collectedEvents.any { it is AuthEvent.AuthSuccess })
    }

    private suspend fun awaitCondition(timeoutMs: Long = 6000L, condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (condition()) return
            delay(15L)
        }
        assertTrue("Condition not met within ${timeoutMs}ms", condition())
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
