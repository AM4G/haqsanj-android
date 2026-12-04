package ir.hsai.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class AppConfig(
    val appName: String = "حق‌سنج",
    val supportPhone: String = "۰۲۱-۸۸۹۴۲۱۰۰",
    val smsOtpEnabled: Boolean = false,
    val googleSignInEnabled: Boolean = true,
    val googleAppSigninPath: String = "/api/auth/google/app/start",
    val emailPasswordEnabled: Boolean = true,
    val paymentGateway: String = "zibal",
    val categories: List<String> = emptyList(),
    val documentTypes: List<String> = listOf("دادخواست", "اظهارنامه", "شکواییه", "لایحه دفاعیه", "قرارداد")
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

data class ChatMessage(
    val fromUser: Boolean,
    val text: String,
    val citations: List<String> = emptyList(),
    val stage: String? = null,
    val isError: Boolean = false,
    val requiresAuth: Boolean = false
)

object ApiErrorParser {
    fun extract(obj: JSONObject?, statusCode: Int = 0): String {
        if (obj != null) {
            val errObj = obj.optJSONObject("error")
            if (errObj != null) {
                val nestedMsg = errObj.optString("message").trim()
                if (nestedMsg.isNotBlank()) return nestedMsg
                val nestedDetail = errObj.optString("detail").trim()
                if (nestedDetail.isNotBlank()) return nestedDetail
            }
            val rawErr = obj.opt("error")
            if (rawErr is String && rawErr.isNotBlank() && !rawErr.trimStart().startsWith("{")) {
                return rawErr.trim()
            }
            val msg = obj.optString("message").trim()
            if (msg.isNotBlank()) return msg
            val detail = obj.optString("detail").trim()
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
        data class Citations(val items: List<String>) : Event()
        data class ConsultationId(val id: String) : Event()
        data class Error(val message: String) : Event()
        object Done : Event()
        object Ignored : Event()
    }

    fun parse(eventType: String?, dataLine: String): Event {
        val trimmed = dataLine.trim()
        if (trimmed.isEmpty() || trimmed == "[DONE]") {
            return if (trimmed == "[DONE]") Event.Done else Event.Ignored
        }
        // Never expose raw reasoning events to end users.
        if (eventType.equals("reasoning", ignoreCase = true)) {
            return Event.Ignored
        }
        return try {
            val obj = JSONObject(trimmed)
            val type = (eventType ?: obj.optString("type", "")).lowercase()
            when {
                type == "reasoning" -> Event.Ignored
                type == "stage" || obj.has("stage") -> {
                    val label = obj.optString("label")
                        .ifBlank { obj.optString("message") }
                        .ifBlank { obj.optString("stage") }
                    if (label.isNotBlank()) Event.Stage(label) else Event.Ignored
                }
                type == "error" || obj.has("error") -> {
                    Event.Error(ApiErrorParser.extract(obj))
                }
                type == "done" -> Event.Done
                obj.has("consultation_id") && !obj.has("delta") && !obj.has("content") && !obj.has("token") -> {
                    Event.ConsultationId(obj.optString("consultation_id"))
                }
                obj.has("citations") -> {
                    val arr = obj.optJSONArray("citations")
                    val list = mutableListOf<String>()
                    if (arr != null) {
                        for (i in 0 until arr.length()) {
                            val el = arr.opt(i)
                            when (el) {
                                is JSONObject -> {
                                    val title = el.optString("title").ifBlank { el.optString("law_name") }
                                    val article = el.optString("article_number")
                                    list.add(listOf(article, title).filter { it.isNotBlank() }.joinToString(" · "))
                                }
                                is String -> if (el.isNotBlank()) list.add(el)
                            }
                        }
                    }
                    Event.Citations(list)
                }
                else -> {
                    val text = obj.optString("delta")
                        .ifBlank { obj.optString("token") }
                        .ifBlank { obj.optString("content") }
                        .ifBlank { obj.optString("text") }
                    if (text.isNotBlank()) Event.Delta(text) else Event.Ignored
                }
            }
        } catch (_: Exception) {
            if (eventType.equals("stage", ignoreCase = true)) Event.Stage(trimmed)
            else Event.Delta(trimmed)
        }
    }
}

class HsaiApiClient(
    private val tokenProvider: () -> String? = { null },
    private val refreshTokenProvider: () -> String? = { null },
    private val onTokensUpdated: (String, String?) -> Unit = { _, _ -> },
    private val baseUrl: String = ApiRoutes.BASE_URL
) {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val client = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private fun buildUrl(path: String): String {
        val cleanBase = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"
        val cleanPath = path.removePrefix("/")
        return cleanBase + cleanPath
    }

    private fun executeRequest(
        method: String,
        path: String,
        bodyJson: JSONObject? = null,
        retryOn401: Boolean = true
    ): ApiResult<JSONObject> {
        return try {
            val reqBuilder = Request.Builder()
                .url(buildUrl(path))
                .header("Accept", "application/json")
                .header("User-Agent", "HaqSanj-Android/0.2.0")

            val token = tokenProvider()
            if (!token.isNullOrBlank()) {
                reqBuilder.header("Authorization", "Bearer $token")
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
                if (resp.code == 401 && retryOn401 && !refreshTokenProvider().isNullOrBlank()) {
                    if (tryRefreshToken()) {
                        return executeRequest(method, path, bodyJson, retryOn401 = false)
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

    private fun tryRefreshToken(): Boolean {
        val refresh = refreshTokenProvider() ?: return false
        val body = JSONObject().put("refresh_token", refresh)
        val res = executeRequest("POST", ApiRoutes.REFRESH, body, retryOn401 = false)
        if (!res.ok || res.data == null) return false
        val dataObj = res.data.optJSONObject("data") ?: res.data
        val newAccess = dataObj.optString("access_token").ifBlank { dataObj.optString("token") }
        val newRefresh = dataObj.optString("refresh_token").ifBlank { refresh }
        if (newAccess.isNotBlank()) {
            onTokensUpdated(newAccess, newRefresh)
            return true
        }
        return false
    }

    suspend fun fetchConfig(): ApiResult<AppConfig> = withContext(Dispatchers.IO) {
        val res = executeRequest("GET", ApiRoutes.CONFIG)
        if (!res.ok || res.data == null) return@withContext ApiResult(false, error = res.error, statusCode = res.statusCode)
        val d = res.data.optJSONObject("data") ?: res.data
        val categories = d.optJSONArray("categories").toStringList()
        val docTypes = d.optJSONArray("document_types").toStringList()
            .ifEmpty { listOf("دادخواست", "اظهارنامه", "شکواییه", "لایحه دفاعیه", "قرارداد") }
        ApiResult(
            ok = true,
            data = AppConfig(
                appName = d.optString("app_name", "حق‌سنج"),
                supportPhone = d.optString("support_phone", "۰۲۱-۸۸۹۴۲۱۰۰"),
                smsOtpEnabled = d.optBoolean("sms_otp_enabled", false),
                googleSignInEnabled = d.optBoolean("google_sign_in_enabled", true),
                googleAppSigninPath = d.optString("google_app_signin_path", "/api/auth/google/app/start"),
                emailPasswordEnabled = d.optBoolean("email_password_enabled", true),
                paymentGateway = d.optString("payment_gateway", "zibal"),
                categories = categories,
                documentTypes = docTypes
            ),
            statusCode = res.statusCode
        )
    }

    suspend fun login(identifier: String, password: String): ApiResult<Pair<String, UserProfile>> = withContext(Dispatchers.IO) {
        val body = JSONObject()
            .put("identifier", identifier.trim())
            .put("email", identifier.trim())
            .put("password", password)
        val res = executeRequest("POST", ApiRoutes.LOGIN, body, retryOn401 = false)
        if (!res.ok || res.data == null) return@withContext ApiResult(false, error = res.error, statusCode = res.statusCode)
        val d = res.data.optJSONObject("data") ?: res.data
        val access = d.optString("access_token").ifBlank { d.optString("token") }
        val refresh = d.optString("refresh_token").ifBlank { null }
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
        val res = executeRequest("POST", ApiRoutes.REGISTER, body, retryOn401 = false)
        if (!res.ok || res.data == null) return@withContext ApiResult(false, error = res.error, statusCode = res.statusCode)
        val d = res.data.optJSONObject("data") ?: res.data
        val access = d.optString("access_token").ifBlank { d.optString("token") }
        val refresh = d.optString("refresh_token").ifBlank { null }
        if (access.isNotBlank()) onTokensUpdated(access, refresh)
        val userObj = d.optJSONObject("user") ?: d
        ApiResult(true, data = access to parseUserProfile(userObj), statusCode = res.statusCode)
    }

    suspend fun logout(): ApiResult<Boolean> = withContext(Dispatchers.IO) {
        val res = executeRequest("POST", ApiRoutes.LOGOUT, JSONObject())
        ApiResult(res.ok, data = res.ok, error = res.error, statusCode = res.statusCode)
    }

    suspend fun revokeAllSessions(): ApiResult<Boolean> = withContext(Dispatchers.IO) {
        val res = executeRequest("POST", "auth/sessions/revoke-all", JSONObject())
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
        val res = executeRequest("GET", path)
        if (!res.ok || res.data == null) return@withContext ApiResult(false, error = res.error, statusCode = res.statusCode)
        val d = res.data.optJSONObject("data") ?: res.data
        val arr = d.optJSONArray("items") ?: res.data.optJSONArray("items") ?: JSONArray()
        val list = mutableListOf<LawItem>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            list.add(
                LawItem(
                    id = o.optString("id"),
                    lawName = o.optString("law_name", "قانون"),
                    sourceType = o.optString("source_type", "statute"),
                    category = o.optString("category", ""),
                    chapter = o.optString("chapter", ""),
                    articleNumber = o.optString("article_number", ""),
                    title = o.optString("title", o.optString("law_name", "")),
                    officialText = o.optString("official_text", ""),
                    summary = o.optString("summary", o.optString("plain_explanation", ""))
                )
            )
        }
        ApiResult(true, data = list, statusCode = res.statusCode)
    }

    suspend fun fetchBillingPlans(): ApiResult<List<BillingPlan>> = withContext(Dispatchers.IO) {
        val res = executeRequest("GET", ApiRoutes.BILLING_PLANS)
        if (!res.ok || res.data == null) return@withContext ApiResult(false, error = res.error, statusCode = res.statusCode)
        val d = res.data.optJSONObject("data") ?: res.data
        val arr = d.optJSONArray("items") ?: JSONArray()
        val list = mutableListOf<BillingPlan>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            list.add(
                BillingPlan(
                    id = o.optString("id"),
                    slug = o.optString("slug"),
                    name = o.optString("name"),
                    description = o.optString("description"),
                    priceToman = o.optLong("price_toman", 0L),
                    originalPriceToman = o.optLong("original_price_toman", 0L),
                    badgeText = o.optString("badge_text", ""),
                    isPopular = o.optInt("is_popular", 0) == 1 || o.optBoolean("is_popular", false),
                    features = o.optJSONArray("features").toStringList()
                )
            )
        }
        ApiResult(true, data = list, statusCode = res.statusCode)
    }

    suspend fun checkoutPlan(planSlug: String): ApiResult<String> = withContext(Dispatchers.IO) {
        val body = JSONObject().put("plan_slug", planSlug).put("slug", planSlug)
        val res = executeRequest("POST", ApiRoutes.BILLING_CHECKOUT, body)
        if (!res.ok || res.data == null) return@withContext ApiResult(false, error = res.error, statusCode = res.statusCode)
        val d = res.data.optJSONObject("data") ?: res.data
        val url = d.optString("payment_url").ifBlank { d.optString("checkout_url") }.ifBlank { d.optString("url") }
        ApiResult(url.isNotBlank(), data = url, error = if (url.isBlank()) "لینک درگاه پرداخت دریافت نشد" else null, statusCode = res.statusCode)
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
                    id = o.optString("id"),
                    title = o.optString("title", "گفتگوی حقوقی"),
                    updatedAt = o.optString("updated_at", o.optString("created_at", "")),
                    messageCount = o.optInt("message_count", 0),
                    category = o.optString("category", "")
                )
            )
        }
        ApiResult(true, data = list, statusCode = res.statusCode)
    }

    suspend fun fetchConsultationMessages(consultationId: String): ApiResult<List<ChatMessage>> = withContext(Dispatchers.IO) {
        val res = executeRequest("GET", "${ApiRoutes.CONSULTATIONS}/$consultationId")
        if (!res.ok || res.data == null) return@withContext ApiResult(false, error = res.error, statusCode = res.statusCode)
        val d = res.data.optJSONObject("data") ?: res.data
        val arr = d.optJSONArray("messages") ?: JSONArray()
        val list = mutableListOf<ChatMessage>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val role = o.optString("role", "user")
            list.add(
                ChatMessage(
                    fromUser = role.equals("user", ignoreCase = true),
                    text = o.optString("content", o.optString("text", ""))
                )
            )
        }
        ApiResult(true, data = list, statusCode = res.statusCode)
    }

    suspend fun streamChat(
        message: String,
        consultationId: String? = null,
        onStage: (String) -> Unit,
        onDelta: (String) -> Unit,
        onCitations: (List<String>) -> Unit,
        onConsultationId: (String) -> Unit,
        onError: (String) -> Unit,
        onDone: () -> Unit
    ) = withContext(Dispatchers.IO) {
        val body = JSONObject().put("message", message)
        if (!consultationId.isNullOrBlank()) body.put("consultation_id", consultationId)

        val reqBuilder = Request.Builder()
            .url(buildUrl(ApiRoutes.CHAT_STREAM))
            .header("Accept", "text/event-stream")
            .header("User-Agent", "HaqSanj-Android/0.2.0")
            .post(body.toString().toRequestBody(jsonMediaType))

        val token = tokenProvider()
        if (!token.isNullOrBlank()) {
            reqBuilder.header("Authorization", "Bearer $token")
        }

        try {
            client.newCall(reqBuilder.build()).execute().use { resp ->
                if (!resp.isSuccessful) {
                    val raw = resp.body?.string().orEmpty()
                    val parsedObj = try { JSONObject(raw) } catch (_: Exception) { null }
                    val msg = ApiErrorParser.extract(parsedObj, resp.code)
                    onError(msg)
                    return@withContext
                }
                val bodyStream = resp.body?.byteStream()
                if (bodyStream == null) {
                    onError("پاسخی از سرور دریافت نشد.")
                    return@withContext
                }
                val reader = BufferedReader(InputStreamReader(bodyStream, Charsets.UTF_8))
                var currentEvent: String? = null
                var line: String?
                while (reader.readLine().also { line = it } != null) {
                    val l = line ?: continue
                    when {
                        l.startsWith("event:") -> currentEvent = l.removePrefix("event:").trim()
                        l.startsWith("data:") -> {
                            val dataPayload = l.removePrefix("data:").trim()
                            when (val ev = SseEventParser.parse(currentEvent, dataPayload)) {
                                is SseEventParser.Event.Stage -> onStage(ev.text)
                                is SseEventParser.Event.Delta -> onDelta(ev.text)
                                is SseEventParser.Event.Citations -> onCitations(ev.items)
                                is SseEventParser.Event.ConsultationId -> onConsultationId(ev.id)
                                is SseEventParser.Event.Error -> onError(ev.message)
                                SseEventParser.Event.Done -> break
                                SseEventParser.Event.Ignored -> Unit
                            }
                            currentEvent = null
                        }
                    }
                }
                onDone()
            }
        } catch (e: Exception) {
            onError("خطای ارتباط در گفت‌وگو: ${e.localizedMessage ?: "نامشخص"}")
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
        val analysis = d.optString("analysis")
            .ifBlank { d.optString("summary") }
            .ifBlank { d.optString("result") }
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
                    id = o.optString("id"),
                    title = o.optString("title", o.optString("subject", "سند حقوقی")),
                    docType = o.optString("document_type", o.optString("type", "سند")),
                    content = o.optString("content", o.optString("body", "")),
                    updatedAt = o.optString("updated_at", o.optString("created_at", ""))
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
                id = o.optString("id"),
                title = o.optString("title", subject),
                docType = o.optString("document_type", docType),
                content = o.optString("content", o.optString("body", "")),
                updatedAt = o.optString("updated_at", "اکنون")
            ),
            statusCode = res.statusCode
        )
    }

    suspend fun updateDocument(id: String, content: String): ApiResult<Boolean> = withContext(Dispatchers.IO) {
        val body = JSONObject().put("content", content)
        val res = executeRequest("PUT", "${ApiRoutes.DOCUMENTS}/$id", body)
        ApiResult(res.ok, data = res.ok, error = res.error, statusCode = res.statusCode)
    }

    fun getDocumentDocxUrl(id: String): String = buildUrl("${ApiRoutes.DOCUMENTS}/$id/docx")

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
                    id = o.optString("id"),
                    title = o.optString("title", "مهلت قانونی"),
                    dueDate = o.optString("due_date", o.optString("date", "")),
                    notes = o.optString("notes", o.optString("description", "")),
                    status = o.optString("status", "فعال")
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
                    id = o.optString("id"),
                    subject = o.optString("subject", "تیکت پشتیبانی"),
                    department = o.optString("department", "فنی"),
                    status = o.optString("status", "باز"),
                    createdAt = o.optString("created_at", "")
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
        return UserProfile(
            id = o.optString("id", ""),
            name = o.optString("name").ifBlank { o.optString("full_name", "کاربر حق‌سنج") },
            email = o.optString("email", ""),
            phone = o.optString("phone", ""),
            planName = billing?.optString("plan_name")?.ifBlank { "رایگان" }
                ?: o.optString("plan_name", "رایگان"),
            usedMessages = billing?.optInt("used_messages", 0) ?: o.optInt("used_messages", 0),
            messageLimit = billing?.optInt("message_limit", 3) ?: o.optInt("message_limit", 3)
        )
    }

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        val result = mutableListOf<String>()
        for (i in 0 until length()) {
            val s = optString(i)
            if (s.isNotBlank()) result.add(s)
        }
        return result
    }
}
