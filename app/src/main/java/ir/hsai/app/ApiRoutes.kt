package ir.hsai.app

/**
 * Public API routes documented in hsai-openapi-v2.2.0.json.
 * No API key or user credential is embedded in the Android package.
 * Authenticated requests should use a per-user JWT in the Authorization header.
 */
object ApiRoutes {
    const val BASE_URL = "https://hsai.ir/api/v1/"

    const val CONFIG = "config"
    const val REGISTER = "auth/register"
    const val LOGIN = "auth/login"
    const val OTP_SEND = "auth/otp/send"
    const val OTP_VERIFY = "auth/otp/verify"
    const val REFRESH = "auth/refresh"
    const val LOGOUT = "auth/logout"
    const val REVOKE_ALL_SESSIONS = "auth/sessions/revoke-all"
    const val GOOGLE_AUTH = "auth/google"
    const val ME = "me"

    const val CHAT = "chat"
    const val CHAT_STREAM = "chat/stream"
    const val CONSULTATIONS = "consultations"
    const val DOCUMENTS = "documents"
    const val SCANNER_ANALYZE = "scanner/analyze"
    const val LAWS = "laws"
    const val DEADLINES = "deadlines"
    const val BILLING_PLANS = "billing/plans"
    const val BILLING_CHECKOUT = "billing/checkout"
    const val MY_BILLING = "billing/my-billing"
    const val TICKETS = "tickets"
}
