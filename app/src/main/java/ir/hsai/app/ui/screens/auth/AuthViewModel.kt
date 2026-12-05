package ir.hsai.app.ui.screens.auth

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import ir.hsai.app.AppConfig
import ir.hsai.app.AppContainer
import ir.hsai.app.AppSessionStore
import ir.hsai.app.DeepLinkEvent
import ir.hsai.app.HsaiApiClient
import ir.hsai.app.SessionManager
import ir.hsai.app.ui.components.toAsciiDigits
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.security.SecureRandom

data class AuthUiState(
    val loginIdentifier: String = "",
    val loginPassword: String = "",
    val loginIdentifierError: String? = null,
    val loginPasswordError: String? = null,
    val loginGeneralError: String? = null,
    val loginLoading: Boolean = false,
    val googleLoading: Boolean = false,
    val registerName: String = "",
    val registerIdentifier: String = "",
    val registerPassword: String = "",
    val registerNameError: String? = null,
    val registerIdentifierError: String? = null,
    val registerPasswordError: String? = null,
    val registerGeneralError: String? = null,
    val registerLoading: Boolean = false,
    val otpPhone: String = "",
    val otpCode: String = "",
    val otpCodeSent: Boolean = false,
    val otpCountdownSeconds: Int = 0,
    val otpPhoneError: String? = null,
    val otpCodeError: String? = null,
    val otpGeneralError: String? = null,
    val otpLoading: Boolean = false,
    val forgotEmail: String = "",
    val forgotEmailError: String? = null
)

sealed class AuthEvent {
    data class Notify(val message: String) : AuthEvent()
    object AuthSuccess : AuthEvent()
    data class LaunchExternalUrl(val url: String) : AuthEvent()
}

class AuthViewModel(
    private val appState: AppSessionStore,
    private val apiClient: HsaiApiClient,
    private val sessionManager: SessionManager,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    constructor(container: AppContainer, savedStateHandle: SavedStateHandle) : this(
        appState = container.appState,
        apiClient = container.apiClient,
        sessionManager = container.sessionManager,
        savedStateHandle = savedStateHandle
    )

    val appConfig: StateFlow<AppConfig> = appState.appConfig

    private val _uiState = MutableStateFlow(
        AuthUiState(
            loginIdentifier = savedStateHandle.get<String>(KEY_LOGIN_IDENTIFIER).orEmpty(),
            registerName = savedStateHandle.get<String>(KEY_REGISTER_NAME).orEmpty(),
            registerIdentifier = savedStateHandle.get<String>(KEY_REGISTER_IDENTIFIER).orEmpty(),
            otpPhone = savedStateHandle.get<String>(KEY_OTP_PHONE).orEmpty(),
            otpCodeSent = savedStateHandle.get<Boolean>(KEY_OTP_CODE_SENT) ?: false,
            otpCountdownSeconds = savedStateHandle.get<Int>(KEY_OTP_COUNTDOWN_SECONDS) ?: 0,
            forgotEmail = savedStateHandle.get<String>(KEY_FORGOT_EMAIL).orEmpty()
        )
    )
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<AuthEvent>(
        replay = 0,
        extraBufferCapacity = 8,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val events: SharedFlow<AuthEvent> = _events.asSharedFlow()

    private var otpTimerJob: Job? = null
    private val secureRandom = SecureRandom()

    init {
        val restoredCountdown = _uiState.value.otpCountdownSeconds
        if (restoredCountdown > 0) {
            startOtpCountdown(restoredCountdown)
        }
    }

    fun onLoginIdentifierChange(value: String) {
        savedStateHandle[KEY_LOGIN_IDENTIFIER] = value
        _uiState.update {
            it.copy(
                loginIdentifier = value,
                loginIdentifierError = null,
                loginGeneralError = null
            )
        }
    }

    fun onLoginPasswordChange(value: String) {
        _uiState.update {
            it.copy(
                loginPassword = value,
                loginPasswordError = null,
                loginGeneralError = null
            )
        }
    }

    fun submitLogin() {
        val state = _uiState.value
        if (state.loginLoading || state.googleLoading) return

        val cleanIdentifier = normalizeIdentifier(state.loginIdentifier)
        var identifierError: String? = null
        var passwordError: String? = null

        if (cleanIdentifier.isBlank()) {
            identifierError = "ایمیل یا شماره موبایل را وارد کنید"
        } else if (!isValidEmailOrMobile(cleanIdentifier)) {
            identifierError = "فرمت ایمیل یا شماره موبایل معتبر نیست"
        }

        if (state.loginPassword.isEmpty()) {
            passwordError = "رمز عبور را وارد کنید"
        }

        if (identifierError != null || passwordError != null) {
            _uiState.update {
                it.copy(
                    loginIdentifierError = identifierError,
                    loginPasswordError = passwordError
                )
            }
            return
        }

        _uiState.update { it.copy(loginLoading = true, loginGeneralError = null) }
        viewModelScope.launch {
            val res = apiClient.login(cleanIdentifier, state.loginPassword)
            _uiState.update { it.copy(loginLoading = false) }
            if (res.ok && res.data != null) {
                val (token, profile) = res.data
                appState.setLoggedInSession(token, sessionManager.refreshToken, profile)
                appState.refreshMe()
                _events.tryEmit(AuthEvent.Notify("خوش آمدید، ${profile.name}"))
                _events.tryEmit(AuthEvent.AuthSuccess)
            } else {
                val err = res.error ?: "نام کاربری یا رمز عبور نادرست است"
                _uiState.update { it.copy(loginGeneralError = err) }
                _events.tryEmit(AuthEvent.Notify(err))
            }
        }
    }

    fun startGoogleSignIn() {
        if (_uiState.value.googleLoading || _uiState.value.loginLoading) return
        val nonce = generateHexNonce()
        sessionManager.saveOAuthNonce(nonce)
        val resolvedUrl = apiClient.resolveAppUrl(
            appConfig.value.googleAppSigninPath,
            mapOf("nonce" to nonce)
        )
        if (resolvedUrl != null) {
            _events.tryEmit(AuthEvent.LaunchExternalUrl(resolvedUrl))
        } else {
            _events.tryEmit(AuthEvent.Notify("نشانی ورود گوگل معتبر نیست"))
        }
    }

    internal suspend fun handleGoogleAuthCallback(event: DeepLinkEvent.GoogleAuthCallback) {
        val expectedNonce = sessionManager.consumeOAuthNonce()
        if (!event.error.isNullOrBlank()) {
            val msg = "ورود با گوگل ناموفق بود: ${event.error}"
            _uiState.update { it.copy(googleLoading = false, loginGeneralError = msg) }
            _events.tryEmit(AuthEvent.Notify(msg))
            return
        }

        if (!event.code.isNullOrBlank()) {
            if (expectedNonce.isNullOrBlank() || event.nonce.isNullOrBlank() || expectedNonce != event.nonce) {
                val msg = "نشست امنیتی ورود با گوگل معتبر نیست؛ دوباره تلاش کنید"
                _uiState.update { it.copy(googleLoading = false, loginGeneralError = msg) }
                _events.tryEmit(AuthEvent.Notify(msg))
                return
            }
            _uiState.update { it.copy(googleLoading = true, loginGeneralError = null) }
            val res = apiClient.exchangeGoogleAuthCode(
                code = event.code,
                nonce = event.nonce
            )
            _uiState.update { it.copy(googleLoading = false) }
            if (res.ok && res.data != null) {
                val (token, profile) = res.data
                appState.setLoggedInSession(token, sessionManager.refreshToken, profile)
                appState.refreshMe()
                val displayName = appState.userProfile.value.name.ifBlank { profile.name }
                _events.tryEmit(AuthEvent.Notify("خوش آمدید، $displayName"))
                _events.tryEmit(AuthEvent.AuthSuccess)
            } else {
                val msg = res.error ?: "خطا در تکمیل ورود با گوگل"
                _uiState.update { it.copy(loginGeneralError = msg) }
                _events.tryEmit(AuthEvent.Notify(msg))
            }
        } else {
            val msg = "درخواست ورود با گوگل نامعتبر یا ناقص است"
            _uiState.update { it.copy(googleLoading = false, loginGeneralError = msg) }
            _events.tryEmit(AuthEvent.Notify(msg))
        }
    }

    fun onRegisterNameChange(value: String) {
        savedStateHandle[KEY_REGISTER_NAME] = value
        _uiState.update {
            it.copy(
                registerName = value,
                registerNameError = null,
                registerGeneralError = null
            )
        }
    }

    fun onRegisterIdentifierChange(value: String) {
        savedStateHandle[KEY_REGISTER_IDENTIFIER] = value
        _uiState.update {
            it.copy(
                registerIdentifier = value,
                registerIdentifierError = null,
                registerGeneralError = null
            )
        }
    }

    fun onRegisterPasswordChange(value: String) {
        _uiState.update {
            it.copy(
                registerPassword = value,
                registerPasswordError = null,
                registerGeneralError = null
            )
        }
    }

    fun submitRegister() {
        val state = _uiState.value
        if (state.registerLoading) return

        val cleanName = state.registerName.trim()
        val cleanIdentifier = normalizeIdentifier(state.registerIdentifier)

        var nameError: String? = null
        var identifierError: String? = null
        var passwordError: String? = null

        if (cleanName.length < 2) {
            nameError = "نام و نام خانوادگی را وارد کنید (حداقل ۲ حرف)"
        }
        if (cleanIdentifier.isBlank()) {
            identifierError = "ایمیل یا شماره موبایل را وارد کنید"
        } else if (!isValidEmailOrMobile(cleanIdentifier)) {
            identifierError = "لطفاً یک ایمیل معتبر یا شماره موبایل ۱۱ رقمی وارد کنید"
        }
        if (state.registerPassword.length < MIN_PASSWORD_LENGTH) {
            passwordError = "رمز عبور باید حداقل ۸ کاراکتر باشد"
        }

        if (nameError != null || identifierError != null || passwordError != null) {
            _uiState.update {
                it.copy(
                    registerNameError = nameError,
                    registerIdentifierError = identifierError,
                    registerPasswordError = passwordError
                )
            }
            return
        }

        _uiState.update { it.copy(registerLoading = true, registerGeneralError = null) }
        viewModelScope.launch {
            val res = apiClient.register(cleanName, cleanIdentifier, state.registerPassword)
            _uiState.update { it.copy(registerLoading = false) }
            if (res.ok && res.data != null) {
                val (token, profile) = res.data
                appState.setLoggedInSession(token, sessionManager.refreshToken, profile)
                appState.refreshMe()
                _events.tryEmit(AuthEvent.Notify("حساب کاربری با موفقیت ساخته شد"))
                _events.tryEmit(AuthEvent.AuthSuccess)
            } else {
                val err = res.error ?: "خطا در ثبت‌نام"
                _uiState.update { it.copy(registerGeneralError = err) }
                _events.tryEmit(AuthEvent.Notify(err))
            }
        }
    }

    fun onOtpPhoneChange(value: String) {
        savedStateHandle[KEY_OTP_PHONE] = value
        _uiState.update {
            it.copy(
                otpPhone = value,
                otpPhoneError = null,
                otpGeneralError = null
            )
        }
    }

    fun onOtpCodeChange(value: String) {
        _uiState.update {
            it.copy(
                otpCode = value,
                otpCodeError = null,
                otpGeneralError = null
            )
        }
    }

    fun resetOtpPhoneStep() {
        otpTimerJob?.cancel()
        savedStateHandle[KEY_OTP_CODE_SENT] = false
        savedStateHandle[KEY_OTP_COUNTDOWN_SECONDS] = 0
        _uiState.update {
            it.copy(
                otpCodeSent = false,
                otpCode = "",
                otpCountdownSeconds = 0,
                otpPhoneError = null,
                otpCodeError = null,
                otpGeneralError = null
            )
        }
    }

    fun sendOtp() {
        val state = _uiState.value
        if (state.otpLoading) return

        val normalizedPhone = normalizeIranMobile(state.otpPhone)
        if (!IRAN_MOBILE_REGEX.matches(normalizedPhone)) {
            _uiState.update {
                it.copy(otpPhoneError = "شماره موبایل ۱۱ رقمی معتبر با ۰۹ وارد کنید (مثلاً 09123456789)")
            }
            return
        }

        savedStateHandle[KEY_OTP_PHONE] = normalizedPhone
        _uiState.update {
            it.copy(
                otpPhone = normalizedPhone,
                otpLoading = true,
                otpPhoneError = null,
                otpGeneralError = null
            )
        }
        viewModelScope.launch {
            val res = apiClient.sendOtp(normalizedPhone)
            _uiState.update { it.copy(otpLoading = false) }
            if (res.ok) {
                savedStateHandle[KEY_OTP_CODE_SENT] = true
                _uiState.update { it.copy(otpCodeSent = true) }
                startOtpCountdown(OTP_RESEND_SECONDS)
                _events.tryEmit(AuthEvent.Notify("کد تایید ارسال شد"))
            } else {
                val err = res.error ?: "خطا در ارسال کد تایید"
                _uiState.update { it.copy(otpGeneralError = err) }
                _events.tryEmit(AuthEvent.Notify(err))
            }
        }
    }

    fun resendOtp() {
        val state = _uiState.value
        if (state.otpLoading || state.otpCountdownSeconds > 0) return
        sendOtp()
    }

    fun verifyOtp() {
        val state = _uiState.value
        if (state.otpLoading) return

        val normalizedPhone = normalizeIranMobile(state.otpPhone)
        val cleanCode = toAsciiDigits(state.otpCode.trim()).replace(" ", "")
        if (!IRAN_MOBILE_REGEX.matches(normalizedPhone)) {
            _uiState.update {
                it.copy(otpPhoneError = "شماره موبایل ۱۱ رقمی معتبر نیست")
            }
            return
        }
        if (cleanCode.length < 4 || !cleanCode.all { it.isDigit() }) {
            _uiState.update {
                it.copy(otpCodeError = "کد تایید پیامک‌شده را به‌درستی وارد کنید")
            }
            return
        }

        _uiState.update { it.copy(otpLoading = true, otpCodeError = null, otpGeneralError = null) }
        viewModelScope.launch {
            val res = apiClient.verifyOtp(normalizedPhone, cleanCode)
            _uiState.update { it.copy(otpLoading = false) }
            if (res.ok && res.data != null) {
                otpTimerJob?.cancel()
                savedStateHandle[KEY_OTP_COUNTDOWN_SECONDS] = 0
                val (token, profile) = res.data
                appState.setLoggedInSession(token, sessionManager.refreshToken, profile)
                appState.refreshMe()
                val displayName = appState.userProfile.value.name.ifBlank { profile.name }
                _events.tryEmit(AuthEvent.Notify("خوش آمدید، $displayName"))
                _events.tryEmit(AuthEvent.AuthSuccess)
            } else {
                val err = res.error ?: "کد تایید نادرست است"
                _uiState.update { it.copy(otpCodeError = err) }
                _events.tryEmit(AuthEvent.Notify(err))
            }
        }
    }

    fun initForgotEmailIfNeeded(initialEmail: String) {
        val existing = savedStateHandle.get<String>(KEY_FORGOT_EMAIL)
        if (existing.isNullOrBlank() && initialEmail.isNotBlank()) {
            savedStateHandle[KEY_FORGOT_EMAIL] = initialEmail
            _uiState.update { it.copy(forgotEmail = initialEmail, forgotEmailError = null) }
        }
    }

    fun onForgotEmailChange(value: String) {
        savedStateHandle[KEY_FORGOT_EMAIL] = value
        _uiState.update { it.copy(forgotEmail = value, forgotEmailError = null) }
    }

    fun submitForgotPassword() {
        val cleanEmail = _uiState.value.forgotEmail.trim()
        if (cleanEmail.isBlank() || !EMAIL_REGEX.matches(cleanEmail)) {
            _uiState.update { it.copy(forgotEmailError = "لطفاً یک ایمیل معتبر وارد کنید") }
            return
        }
        val targetUrl = apiClient.resolveAppUrl(
            "https://hsai.ir/forgot-password",
            mapOf("email" to cleanEmail)
        ) ?: "https://hsai.ir/forgot-password"
        _events.tryEmit(AuthEvent.Notify("انتقال به صفحه بازیابی رمز در hsai.ir"))
        _events.tryEmit(AuthEvent.LaunchExternalUrl(targetUrl))
    }

    private fun startOtpCountdown(startSeconds: Int) {
        otpTimerJob?.cancel()
        savedStateHandle[KEY_OTP_COUNTDOWN_SECONDS] = startSeconds
        _uiState.update { it.copy(otpCountdownSeconds = startSeconds) }
        otpTimerJob = viewModelScope.launch {
            var remaining = startSeconds
            while (remaining > 0) {
                delay(1000L)
                remaining--
                savedStateHandle[KEY_OTP_COUNTDOWN_SECONDS] = remaining
                _uiState.update { it.copy(otpCountdownSeconds = remaining) }
            }
        }
    }

    private fun generateHexNonce(byteLength: Int = 16): String {
        val bytes = ByteArray(byteLength)
        secureRandom.nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun normalizeIdentifier(raw: String): String {
        val trimmed = raw.trim()
        return if (trimmed.contains("@")) {
            trimmed
        } else {
            normalizeIranMobile(trimmed)
        }
    }

    private fun normalizeIranMobile(raw: String): String {
        val ascii = toAsciiDigits(raw.trim()).replace(" ", "").replace("-", "")
        return when {
            ascii.startsWith("+989") && ascii.length == 13 -> "0" + ascii.substring(3)
            ascii.startsWith("00989") && ascii.length == 14 -> "0" + ascii.substring(4)
            else -> ascii
        }
    }

    private fun isValidEmailOrMobile(value: String): Boolean {
        return EMAIL_REGEX.matches(value) || IRAN_MOBILE_REGEX.matches(value)
    }

    override fun onCleared() {
        otpTimerJob?.cancel()
        super.onCleared()
    }

    companion object {
        private const val MIN_PASSWORD_LENGTH = 8
        private const val OTP_RESEND_SECONDS = 60

        internal const val KEY_LOGIN_IDENTIFIER = "loginIdentifier"
        internal const val KEY_REGISTER_NAME = "registerName"
        internal const val KEY_REGISTER_IDENTIFIER = "registerIdentifier"
        internal const val KEY_FORGOT_EMAIL = "forgotEmail"
        internal const val KEY_OTP_PHONE = "otpPhone"
        internal const val KEY_OTP_CODE_SENT = "otpCodeSent"
        internal const val KEY_OTP_COUNTDOWN_SECONDS = "otpCountdownSeconds"

        private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
        private val IRAN_MOBILE_REGEX = Regex("^09\\d{9}$")

        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
                    return AuthViewModel(container, extras.createSavedStateHandle()) as T
                }
            }
    }
}
