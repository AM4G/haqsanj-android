package ir.hsai.app.ui.navigation

import android.net.Uri
import androidx.navigation.NavHostController

object Routes {
    const val CHAT = "chat"
    const val CHAT_PATTERN = "chat?consultationId={consultationId}&prompt={prompt}"

    const val TOOLS = "tools"
    const val CONVERSATIONS = "conversations"

    const val LAWS = "laws"
    const val LAWS_PATTERN = "laws?query={query}"

    const val ARTICLE = "article"
    const val ARTICLE_PATTERN = "article?query={query}"

    const val SCANNER = "scanner"
    const val DOCUMENTS = "documents"

    const val NEW_DOC = "newdoc"
    const val NEW_DOC_PATTERN = "newdoc?docType={docType}"

    const val DOC_DETAIL = "docdetail"
    const val DOC_DETAIL_PATTERN = "docdetail?docId={docId}"

    const val DEADLINES = "deadlines"
    const val PRICING = "pricing"
    const val ACCOUNT = "account"

    const val LOGIN = "login"
    const val REGISTER = "register"
    const val OTP = "otp"

    const val FORGOT = "forgot"
    const val FORGOT_PATTERN = "forgot?email={email}"

    const val SUPPORT = "support"
    const val GUIDES = "guides"

    const val GUIDE_DETAIL = "guide"
    const val GUIDE_DETAIL_PATTERN = "guide/{index}"

    const val PRIVACY = "privacy"

    private val authBaseRoutes = setOf(LOGIN, REGISTER, OTP, FORGOT)

    fun baseRoute(route: String?): String {
        if (route.isNullOrBlank()) return CHAT
        return route.substringBefore('?').substringBefore('/')
    }

    fun isAuthRoute(route: String?): Boolean = baseRoute(route) in authBaseRoutes

    fun isChatRoute(route: String?): Boolean {
        val base = baseRoute(route)
        return base == CHAT || base == "home"
    }

    fun chatRoute(consultationId: String? = null, prompt: String? = null): String {
        val params = mutableListOf<String>()
        if (!consultationId.isNullOrBlank()) {
            params.add("consultationId=${Uri.encode(consultationId)}")
        }
        if (!prompt.isNullOrBlank()) {
            params.add("prompt=${Uri.encode(prompt)}")
        }
        return if (params.isEmpty()) CHAT else "$CHAT?${params.joinToString("&")}"
    }

    fun lawsRoute(query: String? = null): String {
        return if (query.isNullOrBlank()) LAWS else "$LAWS?query=${Uri.encode(query)}"
    }

    fun articleRoute(query: String? = null): String {
        return if (query.isNullOrBlank()) ARTICLE else "$ARTICLE?query=${Uri.encode(query)}"
    }

    fun newDocRoute(docType: String? = null): String {
        return if (docType.isNullOrBlank()) NEW_DOC else "$NEW_DOC?docType=${Uri.encode(docType)}"
    }

    fun docDetailRoute(docId: String? = null): String {
        return if (docId.isNullOrBlank()) DOC_DETAIL else "$DOC_DETAIL?docId=${Uri.encode(docId)}"
    }

    fun forgotRoute(email: String? = null): String {
        return if (email.isNullOrBlank()) FORGOT else "$FORGOT?email=${Uri.encode(email)}"
    }

    fun guideDetailRoute(index: Int): String = "$GUIDE_DETAIL/$index"

    fun titleForRoute(route: String?): String = when (baseRoute(route)) {
        CHAT, "home" -> "حق‌سنج"
        TOOLS -> "ابزارهای حقوقی"
        ACCOUNT -> "حساب من"
        CONVERSATIONS -> "گفتگوها و پرونده‌ها"
        LAWS -> "جست‌وجوی قانون"
        ARTICLE -> "متن ماده قانونی"
        SCANNER -> "تحلیل ابلاغیه"
        DOCUMENTS -> "اوراق و اسناد"
        NEW_DOC -> "تنظیم سند"
        DOC_DETAIL -> "جزئیات سند"
        DEADLINES -> "مهلت‌های قانونی"
        PRICING -> "اشتراک و تعرفه"
        SUPPORT -> "پشتیبانی"
        GUIDES -> "راهنمای شهروندی"
        GUIDE_DETAIL -> "راهنمای حقوقی"
        PRIVACY -> "حریم خصوصی"
        LOGIN -> "ورود به حساب"
        REGISTER -> "ساخت حساب"
        OTP -> "ورود با پیامک"
        FORGOT -> "بازیابی دسترسی"
        else -> "حق‌سنج"
    }
}

class AppNavigationActions(
    private val navController: NavHostController,
    private val onNewChatRequested: () -> Unit = {}
) {
    fun navigate(destination: String) {
        if (destination == "newchat") {
            toNewChat()
            return
        }
        val current = navController.currentDestination?.route
        if (current != destination) {
            navController.navigate(destination) {
                launchSingleTop = true
            }
        }
    }

    fun toChat(consultationId: String? = null, prompt: String? = null, clearToChat: Boolean = false) {
        val target = Routes.chatRoute(consultationId, prompt)
        navController.navigate(target) {
            if (clearToChat) {
                popUpTo(navController.graph.startDestinationId) {
                    inclusive = true
                }
            }
            launchSingleTop = true
        }
    }

    fun toNewChat() {
        onNewChatRequested()
        navController.navigate(Routes.CHAT) {
            popUpTo(navController.graph.startDestinationId) {
                inclusive = true
            }
            launchSingleTop = true
        }
    }

    fun toTools() = navigate(Routes.TOOLS)
    fun toConversations() = navigate(Routes.CONVERSATIONS)
    fun toLaws(query: String? = null) = navigate(Routes.lawsRoute(query))
    fun toArticle(query: String? = null) = navigate(Routes.articleRoute(query))
    fun toScanner() = navigate(Routes.SCANNER)
    fun toDocuments() = navigate(Routes.DOCUMENTS)
    fun toNewDoc(docType: String? = null) = navigate(Routes.newDocRoute(docType))

    fun toDocDetail(docId: String? = null, popNewDoc: Boolean = false) {
        navController.navigate(Routes.docDetailRoute(docId)) {
            if (popNewDoc) {
                popUpTo(Routes.NEW_DOC_PATTERN) {
                    inclusive = true
                }
            }
            launchSingleTop = true
        }
    }

    fun toDeadlines() = navigate(Routes.DEADLINES)
    fun toPricing() = navigate(Routes.PRICING)
    fun toAccount() = navigate(Routes.ACCOUNT)
    fun toLogin() = navigate(Routes.LOGIN)
    fun toRegister() = navigate(Routes.REGISTER)
    fun toOtp() = navigate(Routes.OTP)
    fun toForgot(email: String? = null) = navigate(Routes.forgotRoute(email))
    fun toSupport() = navigate(Routes.SUPPORT)
    fun toGuides() = navigate(Routes.GUIDES)
    fun toGuideDetail(index: Int) = navigate(Routes.guideDetailRoute(index))
    fun toPrivacy() = navigate(Routes.PRIVACY)

    fun popBackOrChat() {
        if (!navController.popBackStack()) {
            toChat(clearToChat = true)
        }
    }

    fun popAuthFlowOrChat() {
        val poppedLogin = navController.popBackStack(Routes.LOGIN, inclusive = true)
        if (!poppedLogin && !navController.popBackStack()) {
            toChat(clearToChat = true)
        }
    }
}
