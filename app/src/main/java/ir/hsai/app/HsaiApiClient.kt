package ir.hsai.app

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.File
import java.io.IOException
import java.io.InputStreamReader
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

fun JSONObject.optStringSafe(key: String, fallback: String = ""): String {
    if (!has(key) || isNull(key)) return fallback
    val raw = opt(key)?.toString() ?: return fallback
    if (raw.trim().equals("null", ignoreCase = true)) return fallback
    return raw
}

fun JSONObject.optStringOrNull(key: String): String? {
    if (!has(key) || isNull(key)) return null
    val raw = opt(key)?.toString() ?: return null
    if (raw.trim().equals("null", ignoreCase = true)) return null
    return raw
}

fun JSONObject.optStringOrNullPreserveWhitespace(key: String): String? = optStringOrNull(key)

data class AppConfig(
    val appName: String = "حق‌سنج",
    val supportPhone: String = "۰۲۱-۸۸۹۴۲۱۰۰",
    val smsOtpEnabled: Boolean = false,
    val googleSignInEnabled: Boolean = true,
    val googleAppSigninPath: String = "/api/auth/google/app/start",
    val emailPasswordEnabled: Boolean = true,
    val paymentGateway: String = "zibal",
    val categories: List<String> = emptyList(),
    val documentTypes: List<String> = listOf("دادخواست", "اظهارنامه", "شکواییه", "لایحه دفاعیه", "قرارداد"),
    val googleRedirectEnabled: Boolean = false
)

data class LawItem(
    val id: String,
    val lawName: String,
    val sourceType: String,
    val category: String,
    val chapter: String,
    val articleNumber: String,
    val title: String,
    val officialText: String,
    val summary: String = ""
)

data class BillingPlan(
    val id: String,
    val slug: String,
    val name: String,
    val description: String,
    val priceToman: Long,
    val originalPriceToman: Long,
    val badgeText: String,
    val isPopular: Boolean,
    val features: List<String>
)

data class BillingStatus(
    val hasActivePlan: Boolean = false,
    val planSlug: String = "",
    val planName: String = "رایگان",
    val status: String = "",
    val expiresAt: String = "",
    val consultationLimit: Int = 0,
    val usedConsultations: Int = 0,
    val messageLimit: Int = 3,
    val usedMessages: Int = 0,
    val documentLimit: Int = 0,
    val usedDocuments: Int = 0
)

data class ConsultationItem(
    val id: String,
    val title: String,
    val updatedAt: String,
    val messageCount: Int,
    val category: String = ""
)

data class DocumentItem(
    val id: String,
    val title: String,
    val docType: String,
    val content: String,
    val updatedAt: String
)

data class DeadlineItem(
    val id: String,
    val title: String,
    val dueDate: String,
    val notes: String,
    val status: String
)

data class TicketItem(
    val id: String,
    val subject: String,
    val department: String,
    val status: String,
    val createdAt: String
)

data class CitationItem(
    val id: String? = null,
    val lawName: String = "",
    val articleNumber: String = "",
    val title: String = "",
    val officialText: String? = null,
    val summary: String? = null
) {
    fun displayLabel(): String {
        val mainTitle = title.ifBlank { lawName }
        return listOf(articleNumber, mainTitle)
            .filter { it.isNotBlank() }
            .joinToString(" · ")
            .ifBlank { lawName.ifBlank { "استناد قانونی" } }
    }
}

data class ChatMessage(
    val fromUser: Boolean,
    val text: String,
    val citations: List<String> = emptyList(),
    val stage: String? = null,
    val isError: Boolean = false,
    val requiresAuth: Boolean = false,
    val structuredCitations: List<CitationItem> = emptyList()
)

object ApiErrorParser {
    fun extract(obj: JSONObject?, statusCode: Int = 0): String {
        if (obj != null) {
            val errObj = obj.optJSONObject("error")
            if (errObj != null) {
                val nestedMsg = errObj.optStringSafe("message").trim()
                if (nestedMsg.isNotBlank()) return nestedMsg
                val nestedDetail = errObj.optStringSafe("detail").trim()
                if (nestedDetail.isNotBlank()) return nestedDetail
            }
            val rawErr = obj.optStringOrNull("error")
            if (rawErr != null && rawErr.isNotBlank() && !rawErr.trimStart().startsWith("{")) {
                return rawErr.trim()
            }
            val msg = obj.optStringSafe("message").trim()
            if (msg.isNotBlank()) return msg
            val detail = obj.optStringSafe("detail").trim()
            if (detail.isNotBlank()) return detail
        }
        return when (statusCode) {
            401 -> "لطفاً ابتدا وارد حساب کاربری خود شوید."
            403 -> "شما مجوز دسترسی به این بخش را ندارید."
            404 -> "مورد درخواستی یافت نشد."
            422 -> "اطلاعات واردشده معتبر نیست؛ لطفاً فیلدها را بررسی کنید."
            429 -> "تعداد درخواست‌ها زیاد است؛ کمی بعد دوباره تلاش کنید."
            in 500..599 -> "سرور موقتاً در دسترس نیست؛ لطفاً لحظاتی بعد تلاش کنید."
            else -> "خطا در ارتباط با سرور (کد $statusCode)"
        }
    }
}

data class ApiResult<T>(
    val ok: Boolean,
    val data: T? = null,
    val error: String? = null,
    val statusCode: Int = 0
)

object SseEventParser {
    sealed class Event {
        data class Stage(val text: String) : Event()
        data class Delta(val text: String) : Event()
        data class Citations(
            val items: List<String>,
            val structuredItems: List<CitationItem> = emptyList()
        ) : Event()
        data class ConsultationId(val id: String) : Event()
        data class Error(val message: String) : Event()
        object Done : Event()
        object Ignored : Event()
    }

    fun parse(eventType: String?, dataLine: String): Event {
        return parseEvents(eventType, dataLine).firstOrNull() ?: Event.Ignored
    }

    fun parseEvents(eventType: String?, dataBlock: String): List<Event> {
        val trimmed = dataBlock.trim()
        if (trimmed.isEmpty()) {
            return listOf(Event.Ignored)
        }
        if (trimmed == "[DONE]") {
            return listOf(Event.Done)
        }
        // Never expose raw reasoning events to end users.
        if (eventType.equals("reasoning", ignoreCase = true)) {
            return listOf(Event.Ignored)
        }
        return try {
            val obj = JSONObject(trimmed)
            val type = (eventType?.trim()?.takeIf { it.isNotEmpty() } ?: obj.optStringSafe("type")).lowercase()
            if (type == "reasoning") {
                return listOf(Event.Ignored)
            }

            val rawErrorObj = obj.optJSONObject("error")
            val rawErrorStr = obj.optStringOrNull("error")?.trim()
            val hasNonNullError = rawErrorObj != null ||
                (!rawErrorStr.isNullOrBlank() && !rawErrorStr.equals("false", ignoreCase = true))
            if (type == "error" || hasNonNullError) {
                return listOf(Event.Error(ApiErrorParser.extract(obj)))
            }

            val events = mutableListOf<Event>()

            val cid = obj.optStringOrNull("consultation_id")?.takeIf { it.isNotBlank() }
            if (cid != null) {
                events.add(Event.ConsultationId(cid))
            }

            if (type == "stage" || (obj.has("stage") && !obj.isNull("stage"))) {
                val label = obj.optStringOrNull("label")?.takeIf { it.isNotBlank() }
                    ?: obj.optStringOrNull("message")?.takeIf { it.isNotBlank() }
                    ?: obj.optStringOrNull("stage")?.takeIf { it.isNotBlank() }
                if (label != null) {
                    events.add(Event.Stage(label))
                }
            }

            if (obj.has("citations") && !obj.isNull("citations")) {
                val arr = obj.optJSONArray("citations")
                val labels = mutableListOf<String>()
                val structured = mutableListOf<CitationItem>()
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        if (arr.isNull(i)) continue
                        when (val el = arr.opt(i)) {
                            is JSONObject -> {
                                val id = el.optStringOrNull("id")?.takeIf { it.isNotBlank() }
                                val lawName = el.optStringSafe("law_name")
                                val title = el.optStringSafe("title").ifBlank { lawName }
                                val article = el.optStringSafe("article_number")
                                val officialText = el.optStringOrNull("official_text")?.takeIf { it.isNotBlank() }
                                val summary = el.optStringOrNull("summary")?.takeIf { it.isNotBlank() }
                                    ?: el.optStringOrNull("plain_explanation")?.takeIf { it.isNotBlank() }
                                val item = CitationItem(
                                    id = id,
                                    lawName = lawName,
                                    articleNumber = article,
                                    title = title,
                                    officialText = officialText,
                                    summary = summary
                                )
                                structured.add(item)
                                val display = listOf(article, title).filter { it.isNotBlank() }.joinToString(" · ")
                                if (display.isNotBlank()) {
                                    labels.add(display)
                                }
                            }
                            is String -> {
                                val clean = el.trim()
                                if (clean.isNotBlank() && !clean.equals("null", ignoreCase = true)) {
                                    labels.add(clean)
                                    structured.add(CitationItem(title = clean))
                                }
                            }
                        }
                    }
                }
                events.add(Event.Citations(labels, structured))
            }

            val deltaText = obj.optStringOrNullPreserveWhitespace("delta")?.takeIf { it.isNotEmpty() }
                ?: obj.optStringOrNullPreserveWhitespace("token")?.takeIf { it.isNotEmpty() }
                ?: obj.optStringOrNullPreserveWhitespace("content")?.takeIf { it.isNotEmpty() }
                ?: obj.optStringOrNullPreserveWhitespace("text")?.takeIf { it.isNotEmpty() }
            if (deltaText != null) {
                events.add(Event.Delta(deltaText))
            }

            if (type == "done" || obj.optBoolean("done", false)) {
                events.add(Event.Done)
            }

            if (events.isEmpty()) listOf(Event.Ignored) else events
        } catch (_: Exception) {
            when {
                eventType.equals("error", ignoreCase = true) -> listOf(Event.Error(trimmed))
                trimmed.startsWith("{") || trimmed.startsWith("[") -> listOf(Event.Ignored)
                eventType.equals("stage", ignoreCase = true) -> listOf(Event.Stage(trimmed))
                eventType.equals("done", ignoreCase = true) -> listOf(Event.Done)
                else -> listOf(Event.Delta(trimmed))
            }
        }
    }
}

class HsaiApiClient(
    private val tokenProvider: () -> String? = { null },
    private val refreshTokenProvider: () -> String? = { null },
    private val onTokensUpdated: (String, String?) -> Unit = { _, _ -> },
    private val baseUrl: String = ApiRoutes.BASE_URL,
    private val onSessionExpired: () -> Unit = {}
) {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val userAgent = "HaqSanj-Android/${BuildConfig.VERSION_NAME}"
    private val refreshLock = Any()

    private val client = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val streamingClient: OkHttpClient by lazy {
        client.newBuilder()
            .readTimeout(5, TimeUnit.MINUTES)
            .callTimeout(6, TimeUnit.MINUTES)
            .build()
    }

    private sealed class StreamAttemptResult {
        object Finished : StreamAttemptResult()
        data class NeedsRefresh(val failedToken: String?) : StreamAttemptResult()
    }

    private sealed class RefreshOutcome {
        object Refreshed : RefreshOutcome()
        data class AuthRejected(val error: String) : RefreshOutcome()
        data class TransientFailure(val error: String) : RefreshOutcome()
    }

    private fun buildUrl(path: String): String {
        val cleanBase = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"
        val cleanPath = path.removePrefix("/")
        return cleanBase + cleanPath
    }

    private fun encodePathSegment(segment: String): String {
        return URLEncoder.encode(segment, "UTF-8").replace("+", "%20")
    }

    fun isAllowedExternalUrl(url: String): Boolean {
        val parsed = url.trim().toHttpUrlOrNull() ?: return false
        if (parsed.username.isNotEmpty() || parsed.password.isNotEmpty()) return false
        return parsed.scheme.equals("https", ignoreCase = true) && parsed.host.isNotBlank()
    }

    fun resolveAppUrl(pathOrUrl: String, queryParams: Map<String, String> = emptyMap()): String? {
        val trimmed = pathOrUrl.trim()
        if (trimmed.isEmpty() || trimmed.startsWith("//")) return null
        val baseOrigin = baseUrl.toHttpUrlOrNull()
            ?.newBuilder()
            ?.encodedPath("/")
            ?.query(null)
            ?.fragment(null)
            ?.build()
            ?: "https://hsai.ir/".toHttpUrlOrNull()
            ?: return null

        val resolved = (if (trimmed.startsWith("/")) {
            baseOrigin.resolve(trimmed)
        } else if (trimmed.contains(":")) {
            trimmed.toHttpUrlOrNull()
        } else {
            baseOrigin.resolve(trimmed)
        }) ?: return null

        if (!resolved.scheme.equals("https", ignoreCase = true) || resolved.host.isBlank()) {
            return null
        }
        if (resolved.username.isNotEmpty() || resolved.password.isNotEmpty()) {
            return null
        }
        val allowedHost = resolved.host.equals(baseOrigin.host, ignoreCase = true) ||
            resolved.host.endsWith(".${baseOrigin.host}", ignoreCase = true)
        if (!allowedHost) {
            return null
        }
        if (queryParams.isEmpty()) return resolved.toString()
        val builder = resolved.newBuilder()
        for ((k, v) in queryParams) {
            builder.setQueryParameter(k, v)
        }
        return builder.build().toString()
    }

    private fun executeRequest(
        method: String,
        path: String,
        bodyJson: JSONObject? = null,
        retryOn401: Boolean = true,
        includeAuth: Boolean = true
    ): ApiResult<JSONObject> {
        return try {
            val reqBuilder = Request.Builder()
                .url(buildUrl(path))
                .header("Accept", "application/json")
                .header("User-Agent", userAgent)

            val usedToken = if (includeAuth) tokenProvider()?.takeIf { it.isNotBlank() } else null
            if (usedToken != null) {
                reqBuilder.header("Authorization", "Bearer $usedToken")
            }

            when (method.uppercase()) {
                "GET" -> reqBuilder.get()
                "DELETE" -> reqBuilder.delete()
                "POST" -> reqBuilder.post((bodyJson?.toString() ?: "{}").toRequestBody(jsonMediaType))
                "PUT" -> reqBuilder.put((bodyJson?.toString() ?: "{}").toRequestBody(jsonMediaType))
                "PATCH" -> reqBuilder.patch((bodyJson?.toString() ?: "{}").toRequestBody(jsonMediaType))
            }

            client.newCall(reqBuilder.build()).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (resp.code == 401 && includeAuth) {
                    if (retryOn401) {
                        if (!refreshTokenProvider().isNullOrBlank()) {
                            when (val refreshOutcome = tryRefreshToken(usedToken)) {
                                RefreshOutcome.Refreshed -> {
                                    return executeRequest(
                                        method = method,
                                        path = path,
                                        bodyJson = bodyJson,
                                        retryOn401 = false,
                                        includeAuth = includeAuth
                                    )
                                }
                                is RefreshOutcome.TransientFailure -> {
                                    return ApiResult(ok = false, error = refreshOutcome.error)
                                }
                                is RefreshOutcome.AuthRejected -> Unit
                            }
                        } else if (usedToken != null) {
                            onSessionExpired()
                        }
                    } else if (usedToken != null) {
                        onSessionExpired()
                    }
                }
                val parsed = if (raw.isNotBlank()) {
                    try { JSONObject(raw) } catch (_: Exception) { JSONObject().put("raw", raw) }
                } else {
                    JSONObject()
                }
                val okFlag = parsed.optBoolean("ok", resp.isSuccessful)
                if (resp.isSuccessful && okFlag) {
                    ApiResult(ok = true, data = parsed, statusCode = resp.code)
                } else {
                    val errMsg = ApiErrorParser.extract(parsed, resp.code)
                    ApiResult(ok = false, data = parsed, error = errMsg, statusCode = resp.code)
                }
            }
        } catch (e: Exception) {
            ApiResult(ok = false, error = "خطای شبکه: ${e.localizedMessage ?: "اتصال برقرار نشد"}")
        }
    }

    private fun tryRefreshToken(failedAccessToken: String?): RefreshOutcome {
        synchronized(refreshLock) {
            val currentToken = tokenProvider()?.takeIf { it.isNotBlank() }
            if (currentToken != null && currentToken != failedAccessToken) {
                return RefreshOutcome.Refreshed
            }
            val refresh = refreshTokenProvider()?.takeIf { it.isNotBlank() }
                ?: return RefreshOutcome.AuthRejected(ApiErrorParser.extract(null, 401))
            val body = JSONObject().put("refresh_token", refresh)
            val res = executeRequest(
                method = "POST",
                path = ApiRoutes.REFRESH,
                bodyJson = body,
                retryOn401 = false,
                includeAuth = false
            )
            if (!res.ok || res.data == null) {
                if (res.statusCode == 401 || res.statusCode == 403) {
                    onSessionExpired()
                    return RefreshOutcome.AuthRejected(
                        res.error ?: ApiErrorParser.extract(res.data, res.statusCode)
                    )
                }
                return RefreshOutcome.TransientFailure(
                    res.error ?: ApiErrorParser.extract(res.data, res.statusCode)
                )
            }
            val dataObj = res.data.optJSONObject("data") ?: res.data
            val newAccess = dataObj.optStringSafe("access_token")
                .ifBlank { dataObj.optStringSafe("token") }
            val newRefresh = dataObj.optStringOrNull("refresh_token")
                ?.takeIf { it.isNotBlank() } ?: refresh
            if (newAccess.isNotBlank()) {
                onTokensUpdated(newAccess, newRefresh)
                return RefreshOutcome.Refreshed
            }
            return RefreshOutcome.TransientFailure("پاسخ نوسازی نشست معتبر نبود؛ لطفاً دوباره تلاش کنید.")
        }
    }

    internal fun executeAuthenticatedDownloadToFile(
        path: String,
        targetFile: File,
        retryOn401: Boolean = true
    ): ApiResult<File> {
        return try {
            val reqBuilder = Request.Builder()
                .url(buildUrl(path))
                .header("Accept", "*/*")
                .header("User-Agent", userAgent)
                .get()

            val usedToken = tokenProvider()?.takeIf { it.isNotBlank() }
            if (usedToken != null) {
                reqBuilder.header("Authorization", "Bearer $usedToken")
            }

            client.newCall(reqBuilder.build()).execute().use { resp ->
                if (resp.code == 401) {
                    if (retryOn401) {
                        if (!refreshTokenProvider().isNullOrBlank()) {
                            when (val refreshOutcome = tryRefreshToken(usedToken)) {
                                RefreshOutcome.Refreshed -> {
                                    return executeAuthenticatedDownloadToFile(path, targetFile, retryOn401 = false)
                                }
                                is RefreshOutcome.TransientFailure -> {
                                    return ApiResult(ok = false, error = refreshOutcome.error)
                                }
                                is RefreshOutcome.AuthRejected -> Unit
                            }
                        } else if (usedToken != null) {
                            onSessionExpired()
                        }
                    } else if (usedToken != null) {
                        onSessionExpired()
                    }
                }
                if (!resp.isSuccessful) {
                    val raw = resp.body?.string().orEmpty()
                    val parsedObj = if (raw.isNotBlank()) {
                        try { JSONObject(raw) } catch (_: Exception) { null }
                    } else null
                    val errMsg = ApiErrorParser.extract(parsedObj, resp.code)
                    return ApiResult(ok = false, error = errMsg, statusCode = resp.code)
                }
                val body = resp.body
                    ?: return ApiResult(ok = false, error = "فایلی از سرور دریافت نشد.", statusCode = resp.code)
                body.byteStream().use { input ->
                    targetFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
                if (!targetFile.exists() || targetFile.length() == 0L) {
                    targetFile.delete()
                    return ApiResult(ok = false, error = "فایل دریافت‌شده خالی است.", statusCode = resp.code)
                }
                ApiResult(ok = true, data = targetFile, statusCode = resp.code)
            }
        } catch (e: IOException) {
            targetFile.delete()
            ApiResult(ok = false, error = "خطای شبکه در دریافت فایل: ${e.localizedMessage ?: "اتصال برقرار نشد"}")
        } catch (e: Exception) {
            targetFile.delete()
            ApiResult(ok = false, error = "خطا در دریافت فایل: ${e.localizedMessage ?: "نامشخص"}")
        }
    }

    suspend fun fetchConfig(): ApiResult<AppConfig> = withContext(Dispatchers.IO) {
        val res = executeRequest("GET", ApiRoutes.CONFIG, includeAuth = false)
        if (!res.ok || res.data == null) return@withContext ApiResult(false, error = res.error, statusCode = res.statusCode)
        val d = res.data.optJSONObject("data") ?: res.data
        val categories = d.optJSONArray("categories").toStringList()
        val docTypes = d.optJSONArray("document_types").toStringList()
            .ifEmpty { listOf("دادخواست", "اظهارنامه", "شکواییه", "لایحه دفاعیه", "قرارداد") }
        ApiResult(
            ok = true,
            data = AppConfig(
                appName = d.optStringSafe("app_name", "حق‌سنج").ifBlank { "حق‌سنج" },
                supportPhone = d.optStringSafe("support_phone", "۰۲۱-۸۸۹۴۲۱۰۰").ifBlank { "۰۲۱-۸۸۹۴۲۱۰۰" },
                smsOtpEnabled = d.optBoolean("sms_otp_enabled", false),
                googleSignInEnabled = d.optBoolean("google_sign_in_enabled", true),
                googleAppSigninPath = d.optStringSafe("google_app_signin_path", "/api/auth/google/app/start")
                    .ifBlank { "/api/auth/google/app/start" },
                emailPasswordEnabled = d.optBoolean("email_password_enabled", true),
                paymentGateway = d.optStringSafe("payment_gateway", "zibal").ifBlank { "zibal" },
                categories = categories,
                documentTypes = docTypes,
                googleRedirectEnabled = d.optBoolean("google_redirect_enabled", false)
            ),
            statusCode = res.statusCode
        )
    }

    suspend fun login(identifier: String, password: String): ApiResult<Pair<String, UserProfile>> = withContext(Dispatchers.IO) {
        val body = JSONObject()
            .put("identifier", identifier.trim())
            .put("email", identifier.trim())
            .put("password", password)
        val res = executeRequest("POST", ApiRoutes.LOGIN, body, retryOn401 = false, includeAuth = false)
        if (!res.ok || res.data == null) return@withContext ApiResult(false, error = res.error, statusCode = res.statusCode)
        val d = res.data.optJSONObject("data") ?: res.data
        val access = d.optStringSafe("access_token").ifBlank { d.optStringSafe("token") }
        val refresh = d.optStringOrNull("refresh_token")?.takeIf { it.isNotBlank() }
        if (access.isNotBlank()) onTokensUpdated(access, refresh)
        val userObj = d.optJSONObject("user") ?: d
        val profile = parseUserProfile(userObj)
        ApiResult(true, data = access to profile, statusCode = res.statusCode)
    }

    suspend fun register(name: String, identifier: String, password: String): ApiResult<Pair<String, UserProfile>> = withContext(Dispatchers.IO) {
        val isPhone = identifier.trim().all { it.isDigit() || it == '+' }
        val body = JSONObject()
            .put("name", name.trim())
            .put("full_name", name.trim())
            .put("password", password)
        if (isPhone) body.put("phone", identifier.trim()) else body.put("email", identifier.trim())
        val res = executeRequest("POST", ApiRoutes.REGISTER, body, retryOn401 = false, includeAuth = false)
        if (!res.ok || res.data == null) return@withContext ApiResult(false, error = res.error, statusCode = res.statusCode)
        val d = res.data.optJSONObject("data") ?: res.data
        val access = d.optStringSafe("access_token").ifBlank { d.optStringSafe("token") }
        val refresh = d.optStringOrNull("refresh_token")?.takeIf { it.isNotBlank() }
        if (access.isNotBlank()) onTokensUpdated(access, refresh)
        val userObj = d.optJSONObject("user") ?: d
        ApiResult(true, data = access to parseUserProfile(userObj), statusCode = res.statusCode)
    }

    suspend fun sendOtp(phone: String): ApiResult<Boolean> = withContext(Dispatchers.IO) {
        val body = JSONObject().put("phone", phone.trim())
        val res = executeRequest("POST", ApiRoutes.OTP_SEND, body, retryOn401 = false, includeAuth = false)
        ApiResult(res.ok, data = res.ok, error = res.error, statusCode = res.statusCode)
    }

    suspend fun verifyOtp(phone: String, code: String): ApiResult<Pair<String, UserProfile>> = withContext(Dispatchers.IO) {
        val body = JSONObject()
            .put("phone", phone.trim())
            .put("code", code.trim())
        val res = executeRequest("POST", ApiRoutes.OTP_VERIFY, body, retryOn401 = false, includeAuth = false)
        if (!res.ok || res.data == null) return@withContext ApiResult(false, error = res.error, statusCode = res.statusCode)
        val d = res.data.optJSONObject("data") ?: res.data
        val access = d.optStringSafe("access_token").ifBlank { d.optStringSafe("token") }
        val refresh = d.optStringOrNull("refresh_token")?.takeIf { it.isNotBlank() }
        if (access.isNotBlank()) onTokensUpdated(access, refresh)
        val userObj = d.optJSONObject("user") ?: d
        ApiResult(true, data = access to parseUserProfile(userObj), statusCode = res.statusCode)
    }

    suspend fun exchangeGoogleAuthCode(
        code: String,
        nonce: String? = null,
        endpointPath: String = ApiRoutes.GOOGLE_AUTH
    ): ApiResult<Pair<String, UserProfile>> = withContext(Dispatchers.IO) {
        val body = JSONObject().put("code", code.trim())
        if (!nonce.isNullOrBlank()) body.put("nonce", nonce.trim())
        val res = executeRequest("POST", endpointPath, body, retryOn401 = false, includeAuth = false)
        if (!res.ok || res.data == null) return@withContext ApiResult(false, error = res.error, statusCode = res.statusCode)
        val d = res.data.optJSONObject("data") ?: res.data
        val access = d.optStringSafe("access_token").ifBlank { d.optStringSafe("token") }
        val refresh = d.optStringOrNull("refresh_token")?.takeIf { it.isNotBlank() }
        if (access.isNotBlank()) onTokensUpdated(access, refresh)
        val userObj = d.optJSONObject("user") ?: d
        ApiResult(true, data = access to parseUserProfile(userObj), statusCode = res.statusCode)
    }

    suspend fun logout(): ApiResult<Boolean> = withContext(Dispatchers.IO) {
        val res = executeRequest("POST", ApiRoutes.LOGOUT, JSONObject())
        ApiResult(res.ok, data = res.ok, error = res.error, statusCode = res.statusCode)
    }

    suspend fun revokeAllSessions(): ApiResult<Boolean> = withContext(Dispatchers.IO) {
        val res = executeRequest("POST", ApiRoutes.REVOKE_ALL_SESSIONS, JSONObject())
        ApiResult(res.ok, data = res.ok, error = res.error, statusCode = res.statusCode)
    }

    suspend fun fetchMe(): ApiResult<UserProfile> = withContext(Dispatchers.IO) {
        val res = executeRequest("GET", ApiRoutes.ME)
        if (!res.ok || res.data == null) return@withContext ApiResult(false, error = res.error, statusCode = res.statusCode)
        val d = res.data.optJSONObject("data") ?: res.data
        val userObj = d.optJSONObject("user") ?: d
        ApiResult(true, data = parseUserProfile(userObj), statusCode = res.statusCode)
    }

    suspend fun searchLaws(query: String, sourceType: String? = null): ApiResult<List<LawItem>> = withContext(Dispatchers.IO) {
        val params = mutableListOf<String>()
        if (query.isNotBlank()) params.add("q=${URLEncoder.encode(query.trim(), "UTF-8")}")
        if (!sourceType.isNullOrBlank()) params.add("source_type=${URLEncoder.encode(sourceType, "UTF-8")}")
        val path = if (params.isEmpty()) ApiRoutes.LAWS else "${ApiRoutes.LAWS}?${params.joinToString("&")}"
        val res = executeRequest("GET", path, includeAuth = false)
        if (!res.ok || res.data == null) return@withContext ApiResult(false, error = res.error, statusCode = res.statusCode)
        val d = res.data.optJSONObject("data") ?: res.data
        val arr = d.optJSONArray("items") ?: res.data.optJSONArray("items") ?: JSONArray()
        val list = mutableListOf<LawItem>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val lawName = o.optStringSafe("law_name", "قانون").ifBlank { "قانون" }
            val title = o.optStringSafe("title").ifBlank { lawName }
            val summary = o.optStringSafe("summary").ifBlank { o.optStringSafe("plain_explanation") }
            list.add(
                LawItem(
                    id = o.optStringSafe("id"),
                    lawName = lawName,
                    sourceType = o.optStringSafe("source_type", "statute").ifBlank { "statute" },
                    category = o.optStringSafe("category"),
                    chapter = o.optStringSafe("chapter"),
                    articleNumber = o.optStringSafe("article_number"),
                    title = title,
                    officialText = o.optStringSafe("official_text"),
                    summary = summary
                )
            )
        }
        ApiResult(true, data = list, statusCode = res.statusCode)
    }

    suspend fun fetchBillingPlans(): ApiResult<List<BillingPlan>> = withContext(Dispatchers.IO) {
        val res = executeRequest("GET", ApiRoutes.BILLING_PLANS, includeAuth = false)
        if (!res.ok || res.data == null) return@withContext ApiResult(false, error = res.error, statusCode = res.statusCode)
        val d = res.data.optJSONObject("data") ?: res.data
        val arr = d.optJSONArray("items") ?: JSONArray()
        val list = mutableListOf<BillingPlan>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val directFeatures = o.optJSONArray("features").toStringList()
            val features = if (directFeatures.isNotEmpty()) {
                directFeatures
            } else {
                val featuresJsonRaw = o.optStringSafe("features_json")
                if (featuresJsonRaw.isNotBlank()) {
                    try {
                        JSONArray(featuresJsonRaw).toStringList()
                    } catch (_: Exception) {
                        emptyList()
                    }
                } else {
                    emptyList()
                }
            }
            list.add(
                BillingPlan(
                    id = o.optStringSafe("id"),
                    slug = o.optStringSafe("slug"),
                    name = o.optStringSafe("name"),
                    description = o.optStringSafe("description"),
                    priceToman = o.optLong("price_toman", 0L),
                    originalPriceToman = o.optLong("original_price_toman", 0L),
                    badgeText = o.optStringSafe("badge_text"),
                    isPopular = o.optInt("is_popular", 0) == 1 || o.optBoolean("is_popular", false),
                    features = features
                )
            )
        }
        ApiResult(true, data = list, statusCode = res.statusCode)
    }

    suspend fun fetchMyBilling(): ApiResult<BillingStatus> = withContext(Dispatchers.IO) {
        val res = executeRequest("GET", ApiRoutes.MY_BILLING)
        if (!res.ok || res.data == null) return@withContext ApiResult(false, error = res.error, statusCode = res.statusCode)
        val d = res.data.optJSONObject("data") ?: res.data
        val sub = d.optJSONObject("subscription")
            ?: d.optJSONObject("active_subscription")
            ?: d.optJSONObject("plan")
            ?: d
        val planSlug = sub.optStringSafe("plan_slug").ifBlank { sub.optStringSafe("slug") }
        val planName = sub.optStringSafe("plan_name")
            .ifBlank { sub.optStringSafe("name") }
            .ifBlank { d.optStringSafe("plan_name", "رایگان") }
            .ifBlank { "رایگان" }
        val status = sub.optStringSafe("status").ifBlank { d.optStringSafe("status") }
        val expiresAt = sub.optStringSafe("expires_at")
            .ifBlank { sub.optStringSafe("current_period_end") }
            .ifBlank { sub.optStringSafe("ends_at") }
        val defaultActive = status.equals("active", ignoreCase = true) ||
            (planSlug.isNotBlank() && !planSlug.equals("free", ignoreCase = true))
        val hasActivePlan = d.optBoolean("has_active_plan", d.optBoolean("is_active", defaultActive))
        ApiResult(
            ok = true,
            data = BillingStatus(
                hasActivePlan = hasActivePlan,
                planSlug = planSlug,
                planName = planName,
                status = status,
                expiresAt = expiresAt,
                consultationLimit = d.optInt("consultation_limit", sub.optInt("consultation_limit", 0)),
                usedConsultations = d.optInt("used_consultations", sub.optInt("used_consultations", 0)),
                messageLimit = d.optInt("message_limit", sub.optInt("message_limit", 3)),
                usedMessages = d.optInt("used_messages", sub.optInt("used_messages", 0)),
                documentLimit = d.optInt("document_limit", sub.optInt("document_limit", 0)),
                usedDocuments = d.optInt("used_documents", sub.optInt("used_documents", 0))
            ),
            statusCode = res.statusCode
        )
    }

    suspend fun checkoutPlan(planSlug: String): ApiResult<String> = withContext(Dispatchers.IO) {
        val body = JSONObject().put("plan_slug", planSlug).put("slug", planSlug)
        val res = executeRequest("POST", ApiRoutes.BILLING_CHECKOUT, body)
        if (!res.ok || res.data == null) return@withContext ApiResult(false, error = res.error, statusCode = res.statusCode)
        val d = res.data.optJSONObject("data") ?: res.data
        val url = d.optStringSafe("payment_url")
            .ifBlank { d.optStringSafe("checkout_url") }
            .ifBlank { d.optStringSafe("url") }
        ApiResult(
            ok = url.isNotBlank(),
            data = url,
            error = if (url.isBlank()) "لینک درگاه پرداخت دریافت نشد" else null,
            statusCode = res.statusCode
        )
    }

    suspend fun fetchConsultations(): ApiResult<List<ConsultationItem>> = withContext(Dispatchers.IO) {
        val res = executeRequest("GET", ApiRoutes.CONSULTATIONS)
        if (!res.ok || res.data == null) return@withContext ApiResult(false, error = res.error, statusCode = res.statusCode)
        val d = res.data.optJSONObject("data") ?: res.data
        val arr = d.optJSONArray("items") ?: d.optJSONArray("consultations") ?: JSONArray()
        val list = mutableListOf<ConsultationItem>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            list.add(
                ConsultationItem(
                    id = o.optStringSafe("id"),
                    title = o.optStringSafe("title", "گفتگوی حقوقی").ifBlank { "گفتگوی حقوقی" },
                    updatedAt = o.optStringSafe("updated_at").ifBlank { o.optStringSafe("created_at") },
                    messageCount = o.optInt("message_count", 0),
                    category = o.optStringSafe("category")
                )
            )
        }
        ApiResult(true, data = list, statusCode = res.statusCode)
    }

    suspend fun fetchConsultationMessages(consultationId: String): ApiResult<List<ChatMessage>> = withContext(Dispatchers.IO) {
        val res = executeRequest("GET", "${ApiRoutes.CONSULTATIONS}/${encodePathSegment(consultationId)}")
        if (!res.ok || res.data == null) return@withContext ApiResult(false, error = res.error, statusCode = res.statusCode)
        val d = res.data.optJSONObject("data") ?: res.data
        val arr = d.optJSONArray("messages") ?: JSONArray()
        val list = mutableListOf<ChatMessage>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val role = o.optStringSafe("role", "user")
            val text = o.optStringOrNullPreserveWhitespace("content")
                ?: o.optStringOrNullPreserveWhitespace("text")
                ?: ""
            list.add(
                ChatMessage(
                    fromUser = role.equals("user", ignoreCase = true),
                    text = text
                )
            )
        }
        ApiResult(true, data = list, statusCode = res.statusCode)
    }

    suspend fun deleteConsultation(id: String): ApiResult<Boolean> = withContext(Dispatchers.IO) {
        val res = executeRequest("DELETE", "${ApiRoutes.CONSULTATIONS}/${encodePathSegment(id)}")
        ApiResult(res.ok, data = res.ok, error = res.error, statusCode = res.statusCode)
    }

    suspend fun streamChat(
        message: String,
        consultationId: String? = null,
        onStage: (String) -> Unit,
        onDelta: (String) -> Unit,
        onCitations: (List<String>) -> Unit,
        onConsultationId: (String) -> Unit,
        onError: (String) -> Unit,
        onDone: () -> Unit,
        onStructuredCitations: (List<CitationItem>) -> Unit = {}
    ) {
        val body = JSONObject().put("message", message)
        if (!consultationId.isNullOrBlank()) body.put("consultation_id", consultationId)

        val firstAttempt = executeStreamAttempt(
            body = body,
            onStage = onStage,
            onDelta = onDelta,
            onCitations = onCitations,
            onConsultationId = onConsultationId,
            onError = onError,
            onDone = onDone,
            onStructuredCitations = onStructuredCitations,
            allow401Retry = true
        )

        if (firstAttempt is StreamAttemptResult.NeedsRefresh) {
            val refreshOutcome = withContext(Dispatchers.IO) {
                tryRefreshToken(firstAttempt.failedToken)
            }
            when (refreshOutcome) {
                RefreshOutcome.Refreshed -> {
                    executeStreamAttempt(
                        body = body,
                        onStage = onStage,
                        onDelta = onDelta,
                        onCitations = onCitations,
                        onConsultationId = onConsultationId,
                        onError = onError,
                        onDone = onDone,
                        onStructuredCitations = onStructuredCitations,
                        allow401Retry = false
                    )
                }
                is RefreshOutcome.AuthRejected -> {
                    onError(ApiErrorParser.extract(null, 401))
                }
                is RefreshOutcome.TransientFailure -> {
                    onError(refreshOutcome.error)
                }
            }
        }
    }

    private suspend fun executeStreamAttempt(
        body: JSONObject,
        onStage: (String) -> Unit,
        onDelta: (String) -> Unit,
        onCitations: (List<String>) -> Unit,
        onConsultationId: (String) -> Unit,
        onError: (String) -> Unit,
        onDone: () -> Unit,
        onStructuredCitations: (List<CitationItem>) -> Unit,
        allow401Retry: Boolean
    ): StreamAttemptResult = withContext(Dispatchers.IO) {
        val usedToken = tokenProvider()?.takeIf { it.isNotBlank() }
        val reqBuilder = Request.Builder()
            .url(buildUrl(ApiRoutes.CHAT_STREAM))
            .header("Accept", "text/event-stream")
            .header("User-Agent", userAgent)
            .post(body.toString().toRequestBody(jsonMediaType))

        if (usedToken != null) {
            reqBuilder.header("Authorization", "Bearer $usedToken")
        }

        suspendCancellableCoroutine { cont ->
            val call = streamingClient.newCall(reqBuilder.build())
            cont.invokeOnCancellation {
                call.cancel()
            }

            try {
                call.execute().use { resp ->
                    if (resp.code == 401) {
                        if (allow401Retry) {
                            if (!refreshTokenProvider().isNullOrBlank()) {
                                if (cont.isActive) cont.resume(StreamAttemptResult.NeedsRefresh(usedToken))
                                return@suspendCancellableCoroutine
                            } else if (usedToken != null) {
                                onSessionExpired()
                            }
                        } else if (usedToken != null) {
                            onSessionExpired()
                        }
                    }

                    if (!resp.isSuccessful) {
                        val raw = resp.body?.string().orEmpty()
                        val parsedObj = if (raw.isNotBlank()) {
                            try { JSONObject(raw) } catch (_: Exception) { null }
                        } else null
                        val msg = ApiErrorParser.extract(parsedObj, resp.code)
                        if (cont.isActive && !call.isCanceled()) {
                            onError(msg)
                        }
                        if (cont.isActive) cont.resume(StreamAttemptResult.Finished)
                        return@suspendCancellableCoroutine
                    }

                    val bodyStream = resp.body?.byteStream()
                    if (bodyStream == null) {
                        if (cont.isActive && !call.isCanceled()) {
                            onError("پاسخی از سرور دریافت نشد.")
                        }
                        if (cont.isActive) cont.resume(StreamAttemptResult.Finished)
                        return@suspendCancellableCoroutine
                    }

                    val reader = BufferedReader(InputStreamReader(bodyStream, Charsets.UTF_8))
                    var currentEvent: String? = null
                    val dataBuffer = StringBuilder()
                    var terminated = false

                    fun emitPayload(): Boolean {
                        if (dataBuffer.isEmpty()) {
                            currentEvent = null
                            return false
                        }
                        val payload = dataBuffer.toString()
                        dataBuffer.clear()
                        val evType = currentEvent
                        currentEvent = null
                        val events = SseEventParser.parseEvents(evType, payload)
                        for (ev in events) {
                            if (!cont.isActive || call.isCanceled()) return true
                            when (ev) {
                                is SseEventParser.Event.Stage -> onStage(ev.text)
                                is SseEventParser.Event.Delta -> onDelta(ev.text)
                                is SseEventParser.Event.Citations -> {
                                    onCitations(ev.items)
                                    onStructuredCitations(ev.structuredItems)
                                }
                                is SseEventParser.Event.ConsultationId -> onConsultationId(ev.id)
                                is SseEventParser.Event.Error -> {
                                    terminated = true
                                    onError(ev.message)
                                    return true
                                }
                                SseEventParser.Event.Done -> {
                                    terminated = true
                                    onDone()
                                    return true
                                }
                                SseEventParser.Event.Ignored -> Unit
                            }
                        }
                        return false
                    }

                    while (cont.isActive && !call.isCanceled()) {
                        val l = reader.readLine() ?: break
                        when {
                            l.isEmpty() -> {
                                if (emitPayload()) break
                            }
                            l.startsWith(":") -> Unit
                            l.startsWith("event:") -> {
                                if (dataBuffer.isNotEmpty()) {
                                    if (emitPayload()) break
                                }
                                currentEvent = l.removePrefix("event:").trim()
                            }
                            l.startsWith("data:") -> {
                                val piece = l.removePrefix("data:").let {
                                    if (it.startsWith(" ")) it.substring(1) else it
                                }
                                if (dataBuffer.isNotEmpty()) dataBuffer.append('\n')
                                dataBuffer.append(piece)
                                val candidate = dataBuffer.toString().trim()
                                if (candidate == "[DONE]" ||
                                    (candidate.startsWith("{") && candidate.endsWith("}") && isValidJsonObject(candidate))
                                ) {
                                    if (emitPayload()) break
                                }
                            }
                        }
                    }

                    if (!terminated && cont.isActive && !call.isCanceled()) {
                        if (dataBuffer.isNotEmpty()) {
                            emitPayload()
                        }
                        if (!terminated && cont.isActive && !call.isCanceled()) {
                            onDone()
                        }
                    }
                    if (cont.isActive) cont.resume(StreamAttemptResult.Finished)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!call.isCanceled() && cont.isActive) {
                    onError("خطای ارتباط در گفت‌وگو: ${e.localizedMessage ?: "نامشخص"}")
                }
                if (cont.isActive) cont.resume(StreamAttemptResult.Finished)
            }
        }
    }

    private fun isValidJsonObject(raw: String): Boolean {
        return try {
            JSONObject(raw)
            true
        } catch (_: Exception) {
            false
        }
    }

    suspend fun analyzeScanner(
        text: String,
        documentType: String,
        imageBase64: String? = null,
        mimeType: String? = null
    ): ApiResult<String> = withContext(Dispatchers.IO) {
        val body = JSONObject()
            .put("document_type", documentType)
        if (text.isNotBlank()) body.put("text", text.trim())
        if (!imageBase64.isNullOrBlank()) {
            body.put("image_base64", imageBase64)
            body.put("mime_type", mimeType ?: "image/jpeg")
        }
        val res = executeRequest("POST", ApiRoutes.SCANNER_ANALYZE, body)
        if (!res.ok || res.data == null) return@withContext ApiResult(false, error = res.error, statusCode = res.statusCode)
        val d = res.data.optJSONObject("data") ?: res.data
        val analysis = d.optStringSafe("analysis")
            .ifBlank { d.optStringSafe("summary") }
            .ifBlank { d.optStringSafe("result") }
            .ifBlank { d.toString(2) }
        ApiResult(true, data = analysis, statusCode = res.statusCode)
    }

    suspend fun fetchDocuments(): ApiResult<List<DocumentItem>> = withContext(Dispatchers.IO) {
        val res = executeRequest("GET", ApiRoutes.DOCUMENTS)
        if (!res.ok || res.data == null) return@withContext ApiResult(false, error = res.error, statusCode = res.statusCode)
        val d = res.data.optJSONObject("data") ?: res.data
        val arr = d.optJSONArray("items") ?: d.optJSONArray("documents") ?: JSONArray()
        val list = mutableListOf<DocumentItem>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            list.add(
                DocumentItem(
                    id = o.optStringSafe("id"),
                    title = o.optStringSafe("title").ifBlank { o.optStringSafe("subject", "سند حقوقی") }.ifBlank { "سند حقوقی" },
                    docType = o.optStringSafe("document_type").ifBlank { o.optStringSafe("type", "سند") }.ifBlank { "سند" },
                    content = o.optStringSafe("content").ifBlank { o.optStringSafe("body") },
                    updatedAt = o.optStringSafe("updated_at").ifBlank { o.optStringSafe("created_at") }
                )
            )
        }
        ApiResult(true, data = list, statusCode = res.statusCode)
    }

    suspend fun createDocument(docType: String, subject: String, detail: String, counterparty: String): ApiResult<DocumentItem> = withContext(Dispatchers.IO) {
        val body = JSONObject()
            .put("document_type", docType)
            .put("subject", subject.trim())
            .put("title", subject.trim())
            .put("details", detail.trim())
            .put("counterparty", counterparty.trim())
        val res = executeRequest("POST", ApiRoutes.DOCUMENTS, body)
        if (!res.ok || res.data == null) return@withContext ApiResult(false, error = res.error, statusCode = res.statusCode)
        val d = res.data.optJSONObject("data") ?: res.data
        val o = d.optJSONObject("document") ?: d
        ApiResult(
            true,
            data = DocumentItem(
                id = o.optStringSafe("id"),
                title = o.optStringSafe("title").ifBlank { subject },
                docType = o.optStringSafe("document_type").ifBlank { docType },
                content = o.optStringSafe("content").ifBlank { o.optStringSafe("body") },
                updatedAt = o.optStringSafe("updated_at", "اکنون").ifBlank { "اکنون" }
            ),
            statusCode = res.statusCode
        )
    }

    suspend fun updateDocument(id: String, content: String): ApiResult<Boolean> = withContext(Dispatchers.IO) {
        val body = JSONObject().put("content", content)
        val res = executeRequest("PUT", "${ApiRoutes.DOCUMENTS}/${encodePathSegment(id)}", body)
        ApiResult(res.ok, data = res.ok, error = res.error, statusCode = res.statusCode)
    }

    suspend fun deleteDocument(id: String): ApiResult<Boolean> = withContext(Dispatchers.IO) {
        val res = executeRequest("DELETE", "${ApiRoutes.DOCUMENTS}/${encodePathSegment(id)}")
        ApiResult(res.ok, data = res.ok, error = res.error, statusCode = res.statusCode)
    }

    fun getDocumentDocxPath(id: String): String = "${ApiRoutes.DOCUMENTS}/${encodePathSegment(id)}/docx"

    fun getDocumentDocxUrl(id: String): String = buildUrl(getDocumentDocxPath(id))

    suspend fun fetchDeadlines(): ApiResult<List<DeadlineItem>> = withContext(Dispatchers.IO) {
        val res = executeRequest("GET", ApiRoutes.DEADLINES)
        if (!res.ok || res.data == null) return@withContext ApiResult(false, error = res.error, statusCode = res.statusCode)
        val d = res.data.optJSONObject("data") ?: res.data
        val arr = d.optJSONArray("items") ?: d.optJSONArray("deadlines") ?: JSONArray()
        val list = mutableListOf<DeadlineItem>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            list.add(
                DeadlineItem(
                    id = o.optStringSafe("id"),
                    title = o.optStringSafe("title", "مهلت قانونی").ifBlank { "مهلت قانونی" },
                    dueDate = o.optStringSafe("due_date").ifBlank { o.optStringSafe("date") },
                    notes = o.optStringSafe("notes").ifBlank { o.optStringSafe("description") },
                    status = o.optStringSafe("status", "فعال").ifBlank { "فعال" }
                )
            )
        }
        ApiResult(true, data = list, statusCode = res.statusCode)
    }

    suspend fun createDeadline(title: String, dueDate: String, notes: String): ApiResult<Boolean> = withContext(Dispatchers.IO) {
        val body = JSONObject()
            .put("title", title.trim())
            .put("due_date", dueDate.trim())
            .put("notes", notes.trim())
        val res = executeRequest("POST", ApiRoutes.DEADLINES, body)
        ApiResult(res.ok, data = res.ok, error = res.error, statusCode = res.statusCode)
    }

    suspend fun deleteDeadline(id: String): ApiResult<Boolean> = withContext(Dispatchers.IO) {
        val res = executeRequest("DELETE", "${ApiRoutes.DEADLINES}/${encodePathSegment(id)}")
        ApiResult(res.ok, data = res.ok, error = res.error, statusCode = res.statusCode)
    }

    suspend fun fetchTickets(): ApiResult<List<TicketItem>> = withContext(Dispatchers.IO) {
        val res = executeRequest("GET", ApiRoutes.TICKETS)
        if (!res.ok || res.data == null) return@withContext ApiResult(false, error = res.error, statusCode = res.statusCode)
        val d = res.data.optJSONObject("data") ?: res.data
        val arr = d.optJSONArray("items") ?: d.optJSONArray("tickets") ?: JSONArray()
        val list = mutableListOf<TicketItem>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            list.add(
                TicketItem(
                    id = o.optStringSafe("id"),
                    subject = o.optStringSafe("subject", "تیکت پشتیبانی").ifBlank { "تیکت پشتیبانی" },
                    department = o.optStringSafe("department", "فنی").ifBlank { "فنی" },
                    status = o.optStringSafe("status", "باز").ifBlank { "باز" },
                    createdAt = o.optStringSafe("created_at")
                )
            )
        }
        ApiResult(true, data = list, statusCode = res.statusCode)
    }

    suspend fun createTicket(department: String, subject: String, message: String): ApiResult<Boolean> = withContext(Dispatchers.IO) {
        val body = JSONObject()
            .put("department", department)
            .put("subject", subject.trim())
            .put("message", message.trim())
        val res = executeRequest("POST", ApiRoutes.TICKETS, body)
        ApiResult(res.ok, data = res.ok, error = res.error, statusCode = res.statusCode)
    }

    private fun parseUserProfile(o: JSONObject): UserProfile {
        val billing = o.optJSONObject("billing") ?: o.optJSONObject("subscription")
        val planName = billing?.optStringSafe("plan_name")?.takeIf { it.isNotBlank() }
            ?: o.optStringSafe("plan_name").takeIf { it.isNotBlank() }
            ?: "رایگان"
        return UserProfile(
            id = o.optStringSafe("id"),
            name = o.optStringSafe("name").ifBlank { o.optStringSafe("full_name", "کاربر حق‌سنج") }.ifBlank { "کاربر حق‌سنج" },
            email = o.optStringSafe("email"),
            phone = o.optStringSafe("phone"),
            planName = planName,
            usedMessages = billing?.optInt("used_messages", 0) ?: o.optInt("used_messages", 0),
            messageLimit = billing?.optInt("message_limit", 3) ?: o.optInt("message_limit", 3)
        )
    }

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        val result = mutableListOf<String>()
        for (i in 0 until length()) {
            if (isNull(i)) continue
            val s = opt(i)?.toString()?.trim().orEmpty()
            if (s.isNotBlank() && !s.equals("null", ignoreCase = true)) {
                result.add(s)
            }
        }
        return result
    }
}
