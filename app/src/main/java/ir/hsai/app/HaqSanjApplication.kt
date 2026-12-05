package ir.hsai.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
import androidx.work.WorkManager
import ir.hsai.app.data.local.DocumentDownloader
import ir.hsai.app.ui.components.normalizePhoneForDial
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

sealed class DeepLinkEvent {
    data class GoogleAuthCallback(
        val code: String?,
        val error: String?,
        val nonce: String?,
        val accessToken: String?,
        val refreshToken: String?
    ) : DeepLinkEvent()

    data class BillingCallback(
        val status: String?,
        val trackId: String?
    ) : DeepLinkEvent()
}

class AppSessionStore(
    private val appContext: Context,
    private val sessionManager: SessionManager
) {
    private var apiClient: HsaiApiClient? = null

    private val _isLoggedIn = MutableStateFlow(sessionManager.isLoggedIn)
    val isLoggedIn: StateFlow<Boolean> = _isLoggedIn.asStateFlow()

    private val _userProfile = MutableStateFlow(sessionManager.loadProfile())
    val userProfile: StateFlow<UserProfile> = _userProfile.asStateFlow()

    private val _appConfig = MutableStateFlow(AppConfig())
    val appConfig: StateFlow<AppConfig> = _appConfig.asStateFlow()

    private val _activeConsultationId = MutableStateFlow<String?>(null)
    val activeConsultationId: StateFlow<String?> = _activeConsultationId.asStateFlow()

    private val _chatResetEpoch = MutableStateFlow(0)
    val chatResetEpoch: StateFlow<Int> = _chatResetEpoch.asStateFlow()

    val selectedLaw = MutableStateFlow<LawItem?>(null)
    val selectedDoc = MutableStateFlow<DocumentItem?>(null)
    val documentsRefreshEpoch = MutableStateFlow(0)

    private val _deepLinkEvents = MutableSharedFlow<DeepLinkEvent>(
        replay = 1,
        extraBufferCapacity = 8,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val deepLinkEvents: SharedFlow<DeepLinkEvent> = _deepLinkEvents.asSharedFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    fun resetDeepLinkReplay() {
        _deepLinkEvents.resetReplayCache()
    }

    internal fun attachApiClient(client: HsaiApiClient) {
        apiClient = client
    }

    fun setLoggedInSession(
        accessToken: String?,
        refreshToken: String? = null,
        profile: UserProfile
    ) {
        if (!accessToken.isNullOrBlank()) {
            sessionManager.saveTokens(accessToken, refreshToken)
        }
        sessionManager.saveProfile(profile)
        _userProfile.value = profile
        _isLoggedIn.value = sessionManager.isLoggedIn || !accessToken.isNullOrBlank()
    }

    fun updateProfile(profile: UserProfile) {
        sessionManager.saveProfile(profile)
        _userProfile.value = profile
    }

    fun setActiveConsultationId(consultationId: String?) {
        _activeConsultationId.value = consultationId
    }

    fun triggerNewChat() {
        _activeConsultationId.value = null
        _chatResetEpoch.value = _chatResetEpoch.value + 1
    }

    fun bumpDocumentsRefresh() {
        documentsRefreshEpoch.value = documentsRefreshEpoch.value + 1
    }

    fun clearSessionLocal() {
        sessionManager.clear()
        _isLoggedIn.value = false
        _userProfile.value = UserProfile()
        _activeConsultationId.value = null
        _chatResetEpoch.value = _chatResetEpoch.value + 1
        try {
            WorkManager.getInstance(appContext).cancelAllWorkByTag(DEADLINE_REMINDER_WORK_TAG)
        } catch (_: Exception) {
            // WorkManager may not be initialized in unit test environments.
        }
    }

    fun handleSessionExpired() {
        clearSessionLocal()
    }

    suspend fun refreshConfig() {
        val client = apiClient ?: return
        val cfg = client.fetchConfig()
        if (cfg.ok && cfg.data != null) {
            _appConfig.value = cfg.data
        }
    }

    suspend fun refreshMe() {
        val client = apiClient ?: return
        if (!sessionManager.isLoggedIn) {
            _isLoggedIn.value = false
            return
        }
        val me = client.fetchMe()
        if (me.ok && me.data != null) {
            sessionManager.saveProfile(me.data)
            _userProfile.value = me.data
            _isLoggedIn.value = true
        } else if (me.statusCode == 401 || me.statusCode == 403) {
            handleSessionExpired()
        }
        // Keep existing session intact on transient IOException or 5xx errors.
    }

    fun handleDeepLink(uri: Uri?) {
        if (uri == null) return
        val scheme = uri.scheme?.lowercase().orEmpty()
        val host = uri.host?.lowercase().orEmpty()
        val path = uri.path.orEmpty()

        val isGoogleCallback = scheme == "https" && host == "hsai.ir" && path.startsWith("/app/auth/callback")

        if (isGoogleCallback) {
            _deepLinkEvents.tryEmit(
                DeepLinkEvent.GoogleAuthCallback(
                    code = uri.getQueryParameter("code"),
                    error = uri.getQueryParameter("error"),
                    nonce = uri.getQueryParameter("nonce") ?: uri.getQueryParameter("state"),
                    accessToken = null,
                    refreshToken = null
                )
            )
            return
        }

        val isBillingCallback = (scheme == "hsai" && host == "billing" && path.startsWith("/callback")) ||
            (scheme == "https" && host == "hsai.ir" && path.startsWith("/app/billing/callback"))

        if (isBillingCallback) {
            _deepLinkEvents.tryEmit(
                DeepLinkEvent.BillingCallback(
                    status = uri.getQueryParameter("status") ?: uri.getQueryParameter("success"),
                    trackId = uri.getQueryParameter("trackId") ?: uri.getQueryParameter("track_id")
                )
            )
        }
    }

    companion object {
        const val DEADLINE_REMINDER_WORK_TAG = "deadline_reminder"
    }
}

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val sessionManager = SessionManager(appContext)
    val appState = AppSessionStore(appContext, sessionManager)

    val apiClient: HsaiApiClient = HsaiApiClient(
        tokenProvider = { sessionManager.accessToken },
        refreshTokenProvider = { sessionManager.refreshToken },
        onTokensUpdated = { access, refresh -> sessionManager.saveTokens(access, refresh) },
        onSessionExpired = { appState.handleSessionExpired() }
    )

    val documentDownloader = DocumentDownloader(apiClient)

    init {
        appState.attachApiClient(apiClient)
    }

    fun openExternalUrl(context: Context, url: String, onNotify: ((String) -> Unit)? = null) {
        if (!apiClient.isAllowedExternalUrl(url)) {
            onNotify?.invoke("نشانی خارجی نامعتبر یا ناامن است")
            return
        }
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            context.startActivity(intent)
        } catch (_: Exception) {
            onNotify?.invoke("امکان باز کردن مرورگر وجود ندارد")
        }
    }

    fun openCustomTabOrBrowser(context: Context, url: String, onNotify: ((String) -> Unit)? = null) {
        if (!apiClient.isAllowedExternalUrl(url)) {
            onNotify?.invoke("نشانی خارجی نامعتبر یا ناامن است")
            return
        }
        val parsed = Uri.parse(url)
        try {
            val customTabsIntent = CustomTabsIntent.Builder()
                .setShowTitle(true)
                .build()
            customTabsIntent.launchUrl(context, parsed)
        } catch (_: Exception) {
            openExternalUrl(context, url, onNotify)
        }
    }

    fun dialPhone(context: Context, phone: String, onNotify: ((String) -> Unit)? = null) {
        val clean = normalizePhoneForDial(phone)
        if (clean.isBlank()) {
            onNotify?.invoke("شماره تماس معتبر نیست")
            return
        }
        try {
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$clean"))
            context.startActivity(intent)
        } catch (_: Exception) {
            onNotify?.invoke("امکان باز کردن شماره‌گیر وجود ندارد")
        }
    }
}

class HaqSanjApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
        container = AppContainer(this)
    }

    private fun createNotificationChannels() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_DEADLINES,
            "یادآور مهلت‌های قانونی",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "یادآوری سررسیدهای قضایی و مهلت‌های ثبت‌شده در حق‌سنج"
        }
        manager.createNotificationChannel(channel)
    }

    companion object {
        const val CHANNEL_DEADLINES = "hsai_deadlines"
    }
}
