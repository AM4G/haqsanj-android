package ir.hsai.app.data.notifications

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import ir.hsai.app.AppSessionStore
import ir.hsai.app.HaqSanjApplication
import ir.hsai.app.MainActivity
import ir.hsai.app.R
import ir.hsai.app.ui.components.JalaliDateUtils
import ir.hsai.app.ui.components.toAsciiDigits
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.util.concurrent.TimeUnit

class DeadlineReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val deadlineId = inputData.getString(KEY_DEADLINE_ID).orEmpty()
        val title = inputData.getString(KEY_TITLE)?.takeIf { it.isNotBlank() } ?: "مهلت قانونی"
        val dueDate = inputData.getString(KEY_DUE_DATE).orEmpty()

        if (!canPostNotifications(applicationContext)) {
            return Result.success()
        }

        val launchIntent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            deadlineId.hashCode(),
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val formattedDate = if (dueDate.isNotBlank()) {
            JalaliDateUtils.formatJalaliDate(dueDate)
        } else {
            ""
        }
        val bodyText = if (formattedDate.isNotBlank()) {
            "$title — سررسید: $formattedDate"
        } else {
            title
        }

        val notification = NotificationCompat.Builder(
            applicationContext,
            HaqSanjApplication.CHANNEL_DEADLINES
        )
            .setSmallIcon(R.drawable.hsai_icon)
            .setContentTitle("یادآور مهلت قانونی")
            .setContentText(bodyText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        return try {
            NotificationManagerCompat.from(applicationContext).notify(
                NOTIFICATION_ID_BASE + (deadlineId.hashCode() and 0x0FFF_FFFF),
                notification
            )
            Result.success()
        } catch (_: SecurityException) {
            Result.success()
        }
    }

    private fun canPostNotifications(context: Context): Boolean {
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) {
            return false
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return false
        }
        return true
    }

    companion object {
        const val KEY_DEADLINE_ID = "deadline_id"
        const val KEY_TITLE = "deadline_title"
        const val KEY_DUE_DATE = "deadline_due_date"
        private const val NOTIFICATION_ID_BASE = 4100
    }
}

object DeadlineReminderScheduler {
    private const val REMINDER_HOUR = 9
    private const val MIN_DELAY_MILLIS = 60_000L

    fun uniqueWorkName(deadlineId: String): String {
        val cleanId = deadlineId.trim().ifBlank { "default" }
        return "deadline_$cleanId"
    }

    fun computeReminderDelayMillis(
        dueDateIso: String,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = JalaliDateUtils.tehranZone
    ): Long? {
        val dueLocalDate = parseIsoLocalDate(dueDateIso, zoneId) ?: return null

        val dueDayEndMillis = dueLocalDate
            .plusDays(1)
            .atStartOfDay(zoneId)
            .toInstant()
            .toEpochMilli()
        if (nowMillis >= dueDayEndMillis) {
            return null
        }

        val dayBeforeNineAmMillis = dueLocalDate
            .minusDays(1)
            .atTime(REMINDER_HOUR, 0)
            .atZone(zoneId)
            .toInstant()
            .toEpochMilli()
        if (dayBeforeNineAmMillis > nowMillis) {
            return dayBeforeNineAmMillis - nowMillis
        }

        val dueDayNineAmMillis = dueLocalDate
            .atTime(REMINDER_HOUR, 0)
            .atZone(zoneId)
            .toInstant()
            .toEpochMilli()
        if (dueDayNineAmMillis > nowMillis) {
            return (dueDayNineAmMillis - nowMillis).coerceAtLeast(MIN_DELAY_MILLIS)
        }

        return MIN_DELAY_MILLIS
    }

    fun scheduleReminder(
        context: Context,
        deadlineId: String,
        title: String,
        dueDateIso: String,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        val delayMillis = computeReminderDelayMillis(
            dueDateIso = dueDateIso,
            nowMillis = nowMillis,
            zoneId = JalaliDateUtils.tehranZone
        )
        if (delayMillis == null) {
            cancelReminder(context, deadlineId)
            return false
        }

        val inputData = Data.Builder()
            .putString(DeadlineReminderWorker.KEY_DEADLINE_ID, deadlineId)
            .putString(DeadlineReminderWorker.KEY_TITLE, title)
            .putString(DeadlineReminderWorker.KEY_DUE_DATE, dueDateIso)
            .build()

        val request = OneTimeWorkRequestBuilder<DeadlineReminderWorker>()
            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
            .addTag(AppSessionStore.DEADLINE_REMINDER_WORK_TAG)
            .setInputData(inputData)
            .build()

        return try {
            WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
                uniqueWorkName(deadlineId),
                ExistingWorkPolicy.REPLACE,
                request
            )
            true
        } catch (_: Exception) {
            false
        }
    }

    fun cancelReminder(context: Context, deadlineId: String) {
        try {
            WorkManager.getInstance(context.applicationContext)
                .cancelUniqueWork(uniqueWorkName(deadlineId))
        } catch (_: Exception) {
            // WorkManager may be uninitialized in unit test environments.
        }
    }

    fun cancelAll(context: Context) {
        try {
            WorkManager.getInstance(context.applicationContext)
                .cancelAllWorkByTag(AppSessionStore.DEADLINE_REMINDER_WORK_TAG)
        } catch (_: Exception) {
            // WorkManager may be uninitialized in unit test environments.
        }
    }

    private fun parseIsoLocalDate(rawIso: String, zoneId: ZoneId): LocalDate? {
        val cleaned = toAsciiDigits(rawIso.trim())
        if (cleaned.isEmpty()) return null
        return try {
            when {
                cleaned.length == 10 -> LocalDate.parse(cleaned)
                cleaned.endsWith("Z") -> Instant.parse(cleaned).atZone(zoneId).toLocalDate()
                cleaned.contains("+") || (cleaned.indexOf('-', 10) != -1) -> {
                    OffsetDateTime.parse(cleaned).atZoneSameInstant(zoneId).toLocalDate()
                }
                else -> LocalDate.parse(cleaned.take(10))
            }
        } catch (_: Exception) {
            null
        }
    }
}
