package ir.hsai.app

import android.content.Context
import android.content.SharedPreferences

data class UserProfile(
    val id: String = "",
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val planName: String = "رایگان",
    val usedMessages: Int = 0,
    val messageLimit: Int = 3
)

class SessionManager(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("hsai_session", Context.MODE_PRIVATE)

    var accessToken: String?
        get() = prefs.getString("access_token", null)
        set(value) {
            prefs.edit().putString("access_token", value).apply()
        }

    var refreshToken: String?
        get() = prefs.getString("refresh_token", null)
        set(value) {
            prefs.edit().putString("refresh_token", value).apply()
        }

    val isLoggedIn: Boolean
        get() = !accessToken.isNullOrBlank()

    fun saveProfile(profile: UserProfile) {
        prefs.edit()
            .putString("user_id", profile.id)
            .putString("user_name", profile.name)
            .putString("user_email", profile.email)
            .putString("user_phone", profile.phone)
            .putString("plan_name", profile.planName)
            .putInt("used_messages", profile.usedMessages)
            .putInt("message_limit", profile.messageLimit)
            .apply()
    }

    fun loadProfile(): UserProfile {
        return UserProfile(
            id = prefs.getString("user_id", "") ?: "",
            name = prefs.getString("user_name", "") ?: "",
            email = prefs.getString("user_email", "") ?: "",
            phone = prefs.getString("user_phone", "") ?: "",
            planName = prefs.getString("plan_name", "رایگان") ?: "رایگان",
            usedMessages = prefs.getInt("used_messages", 0),
            messageLimit = prefs.getInt("message_limit", 3)
        )
    }

    fun clear() {
        prefs.edit().clear().apply()
    }
}
