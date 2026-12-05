package ir.hsai.app

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import java.security.GeneralSecurityException

data class UserProfile(
    val id: String = "",
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val planName: String = "رایگان",
    val usedMessages: Int = 0,
    val messageLimit: Int = 3
)

class SessionManager internal constructor(
    private var prefs: SharedPreferences,
    legacyPrefs: SharedPreferences? = null,
    private val onLegacyDeleted: (() -> Unit)? = null,
    private val onCorruptedReset: (() -> SharedPreferences)? = null
) {
    constructor(context: Context) : this(
        prefs = createEncryptedPrefsWithRecovery(context.applicationContext),
        legacyPrefs = context.applicationContext.getSharedPreferences(LEGACY_PREFS_NAME, Context.MODE_PRIVATE),
        onLegacyDeleted = {
            context.applicationContext.deleteSharedPreferences(LEGACY_PREFS_NAME)
        },
        onCorruptedReset = {
            context.applicationContext.deleteSharedPreferences(ENCRYPTED_PREFS_NAME)
            createEncryptedPrefsWithRecovery(context.applicationContext)
        }
    )

    init {
        migrateLegacyIfNeeded(legacyPrefs, onLegacyDeleted)
    }

    var accessToken: String?
        get() = safeRead { prefs.getString(KEY_ACCESS_TOKEN, null) }
        set(value) {
            safeEdit { putString(KEY_ACCESS_TOKEN, value) }
        }

    var refreshToken: String?
        get() = safeRead { prefs.getString(KEY_REFRESH_TOKEN, null) }
        set(value) {
            safeEdit { putString(KEY_REFRESH_TOKEN, value) }
        }

    val isLoggedIn: Boolean
        get() = !accessToken.isNullOrBlank()

    val hasSession: Boolean
        get() = isLoggedIn

    fun saveTokens(accessToken: String, refreshToken: String? = null) {
        safeEdit {
            putString(KEY_ACCESS_TOKEN, accessToken)
            if (!refreshToken.isNullOrBlank()) {
                putString(KEY_REFRESH_TOKEN, refreshToken)
            }
        }
    }

    fun saveProfile(profile: UserProfile) {
        safeEdit {
            putString(KEY_USER_ID, profile.id)
            putString(KEY_USER_NAME, profile.name)
            putString(KEY_USER_EMAIL, profile.email)
            putString(KEY_USER_PHONE, profile.phone)
            putString(KEY_PLAN_NAME, profile.planName)
            putInt(KEY_USED_MESSAGES, profile.usedMessages)
            putInt(KEY_MESSAGE_LIMIT, profile.messageLimit)
        }
    }

    fun loadProfile(): UserProfile {
        return safeRead(fallback = UserProfile()) {
            UserProfile(
                id = prefs.getString(KEY_USER_ID, "") ?: "",
                name = prefs.getString(KEY_USER_NAME, "") ?: "",
                email = prefs.getString(KEY_USER_EMAIL, "") ?: "",
                phone = prefs.getString(KEY_USER_PHONE, "") ?: "",
                planName = prefs.getString(KEY_PLAN_NAME, "رایگان") ?: "رایگان",
                usedMessages = prefs.getInt(KEY_USED_MESSAGES, 0),
                messageLimit = prefs.getInt(KEY_MESSAGE_LIMIT, 3)
            )
        }
    }

    fun saveOAuthNonce(nonce: String) {
        safeEdit {
            putString(KEY_OAUTH_NONCE, nonce)
        }
    }

    fun consumeOAuthNonce(): String? {
        val nonce = safeRead { prefs.getString(KEY_OAUTH_NONCE, null) }
        if (nonce != null) {
            safeEdit { remove(KEY_OAUTH_NONCE) }
        }
        return nonce
    }

    fun clear() {
        safeEdit {
            clear()
            putBoolean(KEY_LEGACY_MIGRATED, true)
        }
    }

    private fun migrateLegacyIfNeeded(
        legacyPrefs: SharedPreferences?,
        onLegacyDeleted: (() -> Unit)?
    ) {
        if (legacyPrefs == null) return
        val alreadyMigrated = safeRead(fallback = false) {
            prefs.getBoolean(KEY_LEGACY_MIGRATED, false)
        }
        if (alreadyMigrated) return

        val legacyEntries = try {
            legacyPrefs.all
        } catch (_: Exception) {
            emptyMap<String, Any?>()
        }

        if (legacyEntries.isNotEmpty()) {
            val migrated = safeCommit {
                val legacyAccess = legacyPrefs.getString(KEY_ACCESS_TOKEN, null)
                val legacyRefresh = legacyPrefs.getString(KEY_REFRESH_TOKEN, null)
                val legacyId = legacyPrefs.getString(KEY_USER_ID, null)
                val legacyName = legacyPrefs.getString(KEY_USER_NAME, null)
                val legacyEmail = legacyPrefs.getString(KEY_USER_EMAIL, null)
                val legacyPhone = legacyPrefs.getString(KEY_USER_PHONE, null)
                val legacyPlan = legacyPrefs.getString(KEY_PLAN_NAME, null)

                if (!legacyAccess.isNullOrBlank()) putString(KEY_ACCESS_TOKEN, legacyAccess)
                if (!legacyRefresh.isNullOrBlank()) putString(KEY_REFRESH_TOKEN, legacyRefresh)
                if (!legacyId.isNullOrEmpty()) putString(KEY_USER_ID, legacyId)
                if (!legacyName.isNullOrEmpty()) putString(KEY_USER_NAME, legacyName)
                if (!legacyEmail.isNullOrEmpty()) putString(KEY_USER_EMAIL, legacyEmail)
                if (!legacyPhone.isNullOrEmpty()) putString(KEY_USER_PHONE, legacyPhone)
                if (!legacyPlan.isNullOrEmpty()) putString(KEY_PLAN_NAME, legacyPlan)
                if (legacyPrefs.contains(KEY_USED_MESSAGES)) {
                    putInt(KEY_USED_MESSAGES, legacyPrefs.getInt(KEY_USED_MESSAGES, 0))
                }
                if (legacyPrefs.contains(KEY_MESSAGE_LIMIT)) {
                    putInt(KEY_MESSAGE_LIMIT, legacyPrefs.getInt(KEY_MESSAGE_LIMIT, 3))
                }
                putBoolean(KEY_LEGACY_MIGRATED, true)
            }
            if (!migrated) return
        } else {
            safeEdit { putBoolean(KEY_LEGACY_MIGRATED, true) }
        }

        try {
            legacyPrefs.edit().clear().commit()
        } catch (_: Exception) {
            // Best-effort cleanup before deleting the legacy file.
        }
        try {
            onLegacyDeleted?.invoke()
        } catch (_: Exception) {
            // Ignore deletion failures on restricted/legacy contexts.
        }
    }

    private inline fun <T> safeRead(fallback: T? = null, block: () -> T): T {
        return try {
            block()
        } catch (_: GeneralSecurityException) {
            resetCorruptedPrefs()
            @Suppress("UNCHECKED_CAST")
            fallback as T
        } catch (_: Exception) {
            resetCorruptedPrefs()
            @Suppress("UNCHECKED_CAST")
            fallback as T
        }
    }

    private inline fun safeEdit(block: SharedPreferences.Editor.() -> Unit) {
        try {
            prefs.edit().apply(block).apply()
        } catch (_: GeneralSecurityException) {
            resetCorruptedPrefs()
            try {
                prefs.edit().apply(block).apply()
            } catch (_: Exception) {
                prefs = InMemorySharedPreferences()
            }
        } catch (_: Exception) {
            resetCorruptedPrefs()
            try {
                prefs.edit().apply(block).apply()
            } catch (_: Exception) {
                prefs = InMemorySharedPreferences()
            }
        }
    }

    private inline fun safeCommit(block: SharedPreferences.Editor.() -> Unit): Boolean {
        return try {
            prefs.edit().apply(block).commit()
        } catch (_: GeneralSecurityException) {
            resetCorruptedPrefs()
            false
        } catch (_: Exception) {
            resetCorruptedPrefs()
            false
        }
    }

    private fun resetCorruptedPrefs() {
        try {
            prefs.edit().clear().commit()
        } catch (_: Exception) {
            // Corrupted backing store may throw on edit().
        }
        prefs = try {
            onCorruptedReset?.invoke() ?: InMemorySharedPreferences()
        } catch (_: Exception) {
            InMemorySharedPreferences()
        }
    }

    companion object {
        internal const val LEGACY_PREFS_NAME = "hsai_session"
        internal const val ENCRYPTED_PREFS_NAME = "hsai_session_enc"

        internal const val KEY_ACCESS_TOKEN = "access_token"
        internal const val KEY_REFRESH_TOKEN = "refresh_token"
        internal const val KEY_USER_ID = "user_id"
        internal const val KEY_USER_NAME = "user_name"
        internal const val KEY_USER_EMAIL = "user_email"
        internal const val KEY_USER_PHONE = "user_phone"
        internal const val KEY_PLAN_NAME = "plan_name"
        internal const val KEY_USED_MESSAGES = "used_messages"
        internal const val KEY_MESSAGE_LIMIT = "message_limit"
        internal const val KEY_OAUTH_NONCE = "oauth_nonce"
        internal const val KEY_LEGACY_MIGRATED = "_migrated_v021"

        private fun createEncryptedPrefsWithRecovery(appContext: Context): SharedPreferences {
            return try {
                openEncryptedPrefs(appContext)
            } catch (_: GeneralSecurityException) {
                appContext.deleteSharedPreferences(ENCRYPTED_PREFS_NAME)
                try {
                    openEncryptedPrefs(appContext)
                } catch (_: Exception) {
                    InMemorySharedPreferences()
                }
            } catch (_: Exception) {
                appContext.deleteSharedPreferences(ENCRYPTED_PREFS_NAME)
                try {
                    openEncryptedPrefs(appContext)
                } catch (_: Exception) {
                    InMemorySharedPreferences()
                }
            }
        }

        private fun openEncryptedPrefs(appContext: Context): SharedPreferences {
            val masterKey = MasterKey.Builder(appContext)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            return EncryptedSharedPreferences.create(
                appContext,
                ENCRYPTED_PREFS_NAME,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        }
    }
}

internal class InMemorySharedPreferences : SharedPreferences {
    private val data = LinkedHashMap<String, Any?>()
    private val listeners = LinkedHashSet<SharedPreferences.OnSharedPreferenceChangeListener>()

    @Synchronized
    override fun getAll(): MutableMap<String, *> = LinkedHashMap(data)

    @Synchronized
    override fun getString(key: String?, defValue: String?): String? =
        if (key != null && data.containsKey(key)) data[key] as? String else defValue

    @Synchronized
    @Suppress("UNCHECKED_CAST")
    override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? =
        if (key != null && data.containsKey(key)) (data[key] as? Set<String>)?.toMutableSet() else defValues

    @Synchronized
    override fun getInt(key: String?, defValue: Int): Int =
        if (key != null && data.containsKey(key)) (data[key] as? Int) ?: defValue else defValue

    @Synchronized
    override fun getLong(key: String?, defValue: Long): Long =
        if (key != null && data.containsKey(key)) (data[key] as? Long) ?: defValue else defValue

    @Synchronized
    override fun getFloat(key: String?, defValue: Float): Float =
        if (key != null && data.containsKey(key)) (data[key] as? Float) ?: defValue else defValue

    @Synchronized
    override fun getBoolean(key: String?, defValue: Boolean): Boolean =
        if (key != null && data.containsKey(key)) (data[key] as? Boolean) ?: defValue else defValue

    @Synchronized
    override fun contains(key: String?): Boolean = key != null && data.containsKey(key)

    override fun edit(): SharedPreferences.Editor = EditorImpl()

    @Synchronized
    override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {
        if (listener != null) listeners.add(listener)
    }

    @Synchronized
    override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {
        if (listener != null) listeners.remove(listener)
    }

    private inner class EditorImpl : SharedPreferences.Editor {
        private val pending = LinkedHashMap<String, Any?>()
        private var clearRequested = false

        override fun putString(key: String?, value: String?): SharedPreferences.Editor = apply {
            if (key != null) pending[key] = value
        }

        override fun putStringSet(key: String?, values: MutableSet<String>?): SharedPreferences.Editor = apply {
            if (key != null) pending[key] = values?.toSet()
        }

        override fun putInt(key: String?, value: Int): SharedPreferences.Editor = apply {
            if (key != null) pending[key] = value
        }

        override fun putLong(key: String?, value: Long): SharedPreferences.Editor = apply {
            if (key != null) pending[key] = value
        }

        override fun putFloat(key: String?, value: Float): SharedPreferences.Editor = apply {
            if (key != null) pending[key] = value
        }

        override fun putBoolean(key: String?, value: Boolean): SharedPreferences.Editor = apply {
            if (key != null) pending[key] = value
        }

        override fun remove(key: String?): SharedPreferences.Editor = apply {
            if (key != null) pending[key] = REMOVE_SENTINEL
        }

        override fun clear(): SharedPreferences.Editor = apply {
            clearRequested = true
            pending.clear()
        }

        override fun commit(): Boolean {
            applyChanges()
            return true
        }

        override fun apply() {
            applyChanges()
        }

        private fun applyChanges() {
            val changedKeys = ArrayList<String>()
            val snapshotListeners: List<SharedPreferences.OnSharedPreferenceChangeListener>
            synchronized(this@InMemorySharedPreferences) {
                if (clearRequested) {
                    changedKeys.addAll(data.keys)
                    data.clear()
                }
                for ((k, v) in pending) {
                    if (v === REMOVE_SENTINEL || v == null) {
                        if (data.containsKey(k)) {
                            data.remove(k)
                            changedKeys.add(k)
                        }
                    } else {
                        data[k] = v
                        changedKeys.add(k)
                    }
                }
                snapshotListeners = listeners.toList()
            }
            for (k in changedKeys) {
                for (l in snapshotListeners) {
                    l.onSharedPreferenceChanged(this@InMemorySharedPreferences, k)
                }
            }
        }
    }

    private companion object {
        val REMOVE_SENTINEL = Any()
    }
}
