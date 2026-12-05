package ir.hsai.app.ui.components

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.util.Locale

private val PERSIAN_DIGITS = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')

fun toPersianDigits(input: String): String {
    if (input.isEmpty()) return input
    val sb = StringBuilder(input.length)
    for (ch in input) {
        when (ch) {
            in '0'..'9' -> sb.append(PERSIAN_DIGITS[ch - '0'])
            in '\u0660'..'\u0669' -> sb.append(PERSIAN_DIGITS[ch - '\u0660'])
            else -> sb.append(ch)
        }
    }
    return sb.toString()
}

fun toPersianDigits(value: Int): String = toPersianDigits(value.toString())

fun toPersianDigits(value: Long): String = toPersianDigits(value.toString())

fun toAsciiDigits(input: String): String {
    if (input.isEmpty()) return input
    val sb = StringBuilder(input.length)
    for (ch in input) {
        when (ch) {
            in '\u06F0'..'\u06F9' -> sb.append(('0'.code + (ch.code - 0x06F0)).toChar())
            in '\u0660'..'\u0669' -> sb.append(('0'.code + (ch.code - 0x0660)).toChar())
            else -> sb.append(ch)
        }
    }
    return sb.toString()
}

fun formatToman(amountToman: Int): String = formatToman(amountToman.toLong())

fun formatToman(amountToman: Long): String {
    val formatter = DecimalFormat("#,###", DecimalFormatSymbols(Locale.US))
    val formatted = formatter.format(amountToman)
    return "${toPersianDigits(formatted)} تومان"
}

fun normalizePhoneForDial(phone: String): String {
    val stripped = phone.filterNot { ch ->
        ch == '\u200E' ||
            ch == '\u200F' ||
            ch == '\u061C' ||
            ch in '\u202A'..'\u202E' ||
            ch in '\u2066'..'\u2069'
    }.trim()
    val ascii = toAsciiDigits(stripped)
    if (ascii.isEmpty()) return ""
    val sb = StringBuilder(ascii.length)
    for ((index, ch) in ascii.withIndex()) {
        if (ch in '0'..'9') {
            sb.append(ch)
        } else if (ch == '+' && index == 0) {
            sb.append(ch)
        }
    }
    val normalized = sb.toString()
    if (normalized.none { it in '0'..'9' }) return ""
    return normalized
}

data class JalaliDate(
    val year: Int,
    val month: Int,
    val day: Int
)

object JalaliDateUtils {
    val tehranZone: ZoneId = ZoneId.of("Asia/Tehran")

    private val gregorianDaysInMonth = intArrayOf(31, 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)
    private val jalaliDaysInMonth = intArrayOf(31, 31, 31, 31, 31, 31, 30, 30, 30, 30, 30, 29)
    private val jalaliMonthNames = arrayOf(
        "فروردین",
        "اردیبهشت",
        "خرداد",
        "تیر",
        "مرداد",
        "شهریور",
        "مهر",
        "آبان",
        "آذر",
        "دی",
        "بهمن",
        "اسفند"
    )
    private val jalaliLeapRemainders = intArrayOf(1, 5, 9, 13, 17, 22, 26, 30)

    fun isJalaliLeapYear(jy: Int): Boolean {
        val rem = ((jy % 33) + 33) % 33
        return rem in jalaliLeapRemainders
    }

    fun jalaliMonthLength(jy: Int, jm: Int): Int {
        require(jm in 1..12) { "Invalid Jalali month: $jm" }
        return when {
            jm <= 6 -> 31
            jm <= 11 -> 30
            isJalaliLeapYear(jy) -> 30
            else -> 29
        }
    }

    fun jalaliMonthName(jm: Int): String {
        require(jm in 1..12) { "Invalid Jalali month: $jm" }
        return jalaliMonthNames[jm - 1]
    }

    fun gregorianToJalali(year: Int, month: Int, day: Int): JalaliDate {
        require(month in 1..12) { "Invalid Gregorian month: $month" }
        require(day in 1..31) { "Invalid Gregorian day: $day" }

        val gy = year - 1600
        val gm = month - 1
        val gd = day - 1

        var gDayNo = 365 * gy + (gy + 3) / 4 - (gy + 99) / 100 + (gy + 399) / 400
        for (i in 0 until gm) {
            gDayNo += gregorianDaysInMonth[i]
        }
        if (gm > 1 && ((gy % 4 == 0 && gy % 100 != 0) || (gy % 400 == 0))) {
            gDayNo++
        }
        gDayNo += gd

        var jDayNo = gDayNo - 79
        val jNp = jDayNo / 12053
        jDayNo %= 12053

        var jy = 979 + 33 * jNp + 4 * (jDayNo / 1461)
        jDayNo %= 1461

        if (jDayNo >= 366) {
            jy += (jDayNo - 1) / 365
            jDayNo = (jDayNo - 1) % 365
        }

        var jm = 0
        while (jm < 11 && jDayNo >= jalaliDaysInMonth[jm]) {
            jDayNo -= jalaliDaysInMonth[jm]
            jm++
        }
        val jd = jDayNo + 1
        return JalaliDate(year = jy, month = jm + 1, day = jd)
    }

    fun jalaliToGregorian(jy: Int, jm: Int, jd: Int): LocalDate {
        val maxDay = jalaliMonthLength(jy, jm)
        require(jd in 1..maxDay) { "Invalid Jalali day $jd for $jy/$jm" }

        val y = jy - 979
        val m = jm - 1
        val d = jd - 1

        var jDayNo = 365 * y + (y / 33) * 8 + ((y % 33 + 3) / 4)
        for (i in 0 until m) {
            jDayNo += jalaliDaysInMonth[i]
        }
        jDayNo += d

        var gDayNo = jDayNo + 79
        var gy = 1600 + 400 * (gDayNo / 146097)
        gDayNo %= 146097

        var leap = true
        if (gDayNo >= 36525) {
            gDayNo--
            gy += 100 * (gDayNo / 36524)
            gDayNo %= 36524
            if (gDayNo >= 365) {
                gDayNo++
            } else {
                leap = false
            }
        }

        gy += 4 * (gDayNo / 1461)
        gDayNo %= 1461

        if (gDayNo >= 366) {
            leap = false
            gDayNo--
            gy += gDayNo / 365
            gDayNo %= 365
        }

        var gm = 0
        while (true) {
            val monthDays = gregorianDaysInMonth[gm] + if (gm == 1 && leap) 1 else 0
            if (gDayNo < monthDays) break
            gDayNo -= monthDays
            gm++
        }

        return LocalDate.of(gy, gm + 1, gDayNo + 1)
    }

    fun formatJalaliDate(isoGregorian: String): String {
        val cleaned = toAsciiDigits(isoGregorian.trim())
        if (cleaned.length < 10) return toPersianDigits(isoGregorian)
        val localDate = try {
            when {
                cleaned.length == 10 -> LocalDate.parse(cleaned)
                cleaned.endsWith("Z", ignoreCase = true) -> {
                    val normalized = if (cleaned.endsWith("z")) "${cleaned.dropLast(1)}Z" else cleaned
                    Instant.parse(normalized).atZone(tehranZone).toLocalDate()
                }
                cleaned.contains("+") || (cleaned.indexOf('-', 10) != -1) -> {
                    OffsetDateTime.parse(cleaned).atZoneSameInstant(tehranZone).toLocalDate()
                }
                else -> LocalDate.parse(cleaned.substring(0, 10))
            }
        } catch (_: Exception) {
            return toPersianDigits(isoGregorian)
        }
        val j = gregorianToJalali(localDate.year, localDate.monthValue, localDate.dayOfMonth)
        val formatted = String.format(Locale.US, "%04d/%02d/%02d", j.year, j.month, j.day)
        return toPersianDigits(formatted)
    }

    fun formatJalaliLong(date: JalaliDate): String {
        val dayStr = toPersianDigits(date.day)
        val monthStr = jalaliMonthName(date.month)
        val yearStr = toPersianDigits(date.year)
        return "$dayStr $monthStr $yearStr"
    }

    fun formatIsoGregorian(jy: Int, jm: Int, jd: Int): String {
        val g = jalaliToGregorian(jy, jm, jd)
        return String.format(Locale.US, "%04d-%02d-%02d", g.year, g.monthValue, g.dayOfMonth)
    }

    fun parseIsoDateToEpochMillis(
        isoDate: String,
        zoneId: ZoneId = tehranZone
    ): Long? {
        val cleaned = toAsciiDigits(isoDate.trim())
        if (cleaned.isEmpty()) return null
        return try {
            when {
                cleaned.length == 10 -> {
                    LocalDate.parse(cleaned).atStartOfDay(zoneId).toInstant().toEpochMilli()
                }
                cleaned.endsWith("Z") -> {
                    Instant.parse(cleaned).toEpochMilli()
                }
                cleaned.contains("+") || (cleaned.indexOf('-', 10) != -1) -> {
                    OffsetDateTime.parse(cleaned).toInstant().toEpochMilli()
                }
                cleaned.contains('T') -> {
                    LocalDateTime.parse(cleaned).atZone(zoneId).toInstant().toEpochMilli()
                }
                else -> {
                    LocalDate.parse(cleaned.take(10)).atStartOfDay(zoneId).toInstant().toEpochMilli()
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    fun currentJalaliDate(zoneId: ZoneId = tehranZone): JalaliDate {
        val today = LocalDate.now(zoneId)
        return gregorianToJalali(today.year, today.monthValue, today.dayOfMonth)
    }
}
