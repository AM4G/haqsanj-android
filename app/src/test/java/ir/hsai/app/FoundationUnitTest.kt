package ir.hsai.app

import android.content.SharedPreferences
import ir.hsai.app.ui.components.JalaliDate
import ir.hsai.app.ui.components.JalaliDateUtils
import ir.hsai.app.ui.components.formatToman
import ir.hsai.app.ui.components.normalizePhoneForDial
import ir.hsai.app.ui.components.toAsciiDigits
import ir.hsai.app.ui.components.toPersianDigits
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.GeneralSecurityException
import java.time.LocalDate
import java.time.ZoneId

class FoundationUnitTest {

    @Test
    fun persianDigits_convertsAsciiAndArabicIndic() {
        assertEquals("۰۱۲۳۴۵۶۷۸۹", toPersianDigits("0123456789"))
        assertEquals("۰۱۲۳۴۵۶۷۸۹", toPersianDigits("٠١٢٣٤٥٦٧٨٩"))
        assertEquals("ماده ۴ قانون ۱۴۰۴", toPersianDigits("ماده 4 قانون ١٤٠٤"))
        assertEquals("۱۹۵,۰۰۰", toPersianDigits("195,000"))
        assertEquals("۴۲", toPersianDigits(42))
    }

    @Test
    fun asciiDigits_normalizesPersianAndArabicIndic() {
        assertEquals("0123456789", toAsciiDigits("۰۱۲۳۴۵۶۷۸۹"))
        assertEquals("0123456789", toAsciiDigits("٠١٢٣٤٥٦٧٨٩"))
        assertEquals("2026-03-21", toAsciiDigits("۲۰۲۶-۰۳-۲۱"))
    }

    @Test
    fun formatToman_formatsPersianDigitsWithGrouping() {
        assertEquals("۱۹۵,۰۰۰ تومان", formatToman(195_000))
        assertEquals("۰ تومان", formatToman(0))
        assertEquals("۱,۲۵۰,۰۰۰ تومان", formatToman(1_250_000))
    }

    @Test
    fun normalizePhoneForDial_stripsFormattingAndConvertsDigits() {
        assertEquals("02112345678", normalizePhoneForDial("۰۲۱-۱۲۳۴ ۵۶۷۸"))
        assertEquals("+989123456789", normalizePhoneForDial("+۹۸ (۹۱۲) ۳۴۵-۶۷۸۹"))
        assertEquals("09123456789", normalizePhoneForDial("٠٩١٢٣٤٥٦٧٨٩"))
    }

    @Test
    fun jalaliConversions_handleLeapYearsAndKnownDates() {
        // 1403 is a Jalali leap year (starts 2024-03-20, Esfand has 30 days ending 2025-03-20)
        assertTrue(JalaliDateUtils.isJalaliLeapYear(1403))
        assertFalse(JalaliDateUtils.isJalaliLeapYear(1404))
        assertFalse(JalaliDateUtils.isJalaliLeapYear(1405))
        assertTrue(JalaliDateUtils.isJalaliLeapYear(1408))

        assertEquals(30, JalaliDateUtils.jalaliMonthLength(1403, 12))
        assertEquals(29, JalaliDateUtils.jalaliMonthLength(1404, 12))
        assertEquals(29, JalaliDateUtils.jalaliMonthLength(1405, 12))
        assertEquals(31, JalaliDateUtils.jalaliMonthLength(1404, 1))
        assertEquals(30, JalaliDateUtils.jalaliMonthLength(1404, 7))

        assertEquals(JalaliDate(1403, 1, 1), JalaliDateUtils.gregorianToJalali(2024, 3, 20))
        assertEquals(JalaliDate(1403, 12, 30), JalaliDateUtils.gregorianToJalali(2025, 3, 20))
        assertEquals(JalaliDate(1404, 1, 1), JalaliDateUtils.gregorianToJalali(2025, 3, 21))
        assertEquals(JalaliDate(1405, 1, 1), JalaliDateUtils.gregorianToJalali(2026, 3, 21))

        assertEquals(LocalDate.of(2024, 3, 20), JalaliDateUtils.jalaliToGregorian(1403, 1, 1))
        assertEquals(LocalDate.of(2025, 3, 20), JalaliDateUtils.jalaliToGregorian(1403, 12, 30))
        assertEquals(LocalDate.of(2025, 3, 21), JalaliDateUtils.jalaliToGregorian(1404, 1, 1))
        assertEquals(LocalDate.of(2026, 3, 21), JalaliDateUtils.jalaliToGregorian(1405, 1, 1))
    }

    @Test
    fun jalaliRoundTrip_isBijectiveAcrossMultiYearRange() {
        var date = LocalDate.of(2020, 1, 1)
        val end = LocalDate.of(2030, 12, 31)
        while (!date.isAfter(end)) {
            val j = JalaliDateUtils.gregorianToJalali(date.year, date.monthValue, date.dayOfMonth)
            val roundTrip = JalaliDateUtils.jalaliToGregorian(j.year, j.month, j.day)
            assertEquals("Round-trip mismatch for $date -> $j", date, roundTrip)
            date = date.plusDays(1)
        }
    }

    @Test
    fun jalaliFormattingAndEpochParsing_usesAsiaTehran() {
        assertEquals("۱۴۰۳/۱۲/۳۰", JalaliDateUtils.formatJalaliDate("2025-03-20"))
        assertEquals("۱۴۰۴/۰۱/۰۱", JalaliDateUtils.formatJalaliDate("2025-03-21T09:15:00Z"))
        assertEquals("2025-03-21", JalaliDateUtils.formatIsoGregorian(1404, 1, 1))

        val tehranEpoch = JalaliDateUtils.parseIsoDateToEpochMillis("2025-03-21", ZoneId.of("Asia/Tehran"))
        val expectedEpoch = LocalDate.of(2025, 3, 21)
            .atStartOfDay(ZoneId.of("Asia/Tehran"))
            .toInstant()
            .toEpochMilli()
        assertEquals(expectedEpoch, tehranEpoch)
        assertNull(JalaliDateUtils.parseIsoDateToEpochMillis("not-a-date"))
    }

    @Test
    fun sessionManager_migratesLegacyPlaintextPrefsAndDeletesLegacy() {
        val legacy = InMemorySharedPreferences()
        legacy.edit()
            .putString("access_token", "legacy-access")
            .putString("refresh_token", "legacy-refresh")
            .putString("user_id", "u-1")
            .putString("user_name", "سارا محمدی")
            .putString("user_email", "sara@example.com")
            .putString("user_phone", "09120001122")
            .putString("plan_name", "حرفه‌ای")
            .putInt("used_messages", 4)
            .putInt("message_limit", 100)
            .commit()

        val encrypted = InMemorySharedPreferences()
        var legacyDeleted = false

        val session = SessionManager(
            prefs = encrypted,
            legacyPrefs = legacy,
            onLegacyDeleted = { legacyDeleted = true }
        )

        assertTrue(legacyDeleted)
        assertTrue(legacy.all.isEmpty())
        assertTrue(session.isLoggedIn)
        assertTrue(session.hasSession)
        assertEquals("legacy-access", session.accessToken)
        assertEquals("legacy-refresh", session.refreshToken)

        val profile = session.loadProfile()
        assertEquals("u-1", profile.id)
        assertEquals("سارا محمدی", profile.name)
        assertEquals("sara@example.com", profile.email)
        assertEquals("09120001122", profile.phone)
        assertEquals("حرفه‌ای", profile.planName)
        assertEquals(4, profile.usedMessages)
        assertEquals(100, profile.messageLimit)
    }

    @Test
    fun sessionManager_saveTokensClearAndOAuthNonceWorkCleanly() {
        val prefs = InMemorySharedPreferences()
        val session = SessionManager(prefs = prefs)

        assertFalse(session.isLoggedIn)
        session.saveTokens("acc-1", "ref-1")
        assertTrue(session.isLoggedIn)
        assertEquals("acc-1", session.accessToken)
        assertEquals("ref-1", session.refreshToken)

        session.saveTokens("acc-2", null)
        assertEquals("acc-2", session.accessToken)
        assertEquals("ref-1", session.refreshToken)

        session.saveOAuthNonce("nonce-xyz")
        assertEquals("nonce-xyz", session.consumeOAuthNonce())
        assertNull(session.consumeOAuthNonce())

        session.saveProfile(UserProfile(id = "99", name = "علی", planName = "پایه", usedMessages = 2, messageLimit = 20))
        assertEquals("علی", session.loadProfile().name)

        session.clear()
        assertFalse(session.isLoggedIn)
        assertNull(session.accessToken)
        assertNull(session.refreshToken)
        assertEquals("", session.loadProfile().name)
        assertEquals("رایگان", session.loadProfile().planName)
    }

    @Test
    fun sessionManager_recoversFromCorruptedEncryptedPrefsWithoutCrashing() {
        val throwingPrefs = object : SharedPreferences by InMemorySharedPreferences() {
            override fun getString(key: String?, defValue: String?): String? {
                throw GeneralSecurityException("Simulated Keystore AEADBadTagException")
            }

            override fun getBoolean(key: String?, defValue: Boolean): Boolean {
                throw GeneralSecurityException("Simulated Keystore AEADBadTagException")
            }
        }
        val fallbackPrefs = InMemorySharedPreferences()
        val session = SessionManager(
            prefs = throwingPrefs,
            onCorruptedReset = { fallbackPrefs }
        )

        assertNull(session.accessToken)
        assertFalse(session.isLoggedIn)
        session.saveTokens("fresh-access", "fresh-refresh")
        assertEquals("fresh-access", session.accessToken)
    }
}
