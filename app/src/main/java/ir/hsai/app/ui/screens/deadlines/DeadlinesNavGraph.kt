package ir.hsai.app.ui.screens.deadlines

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import ir.hsai.app.AppContainer
import ir.hsai.app.DeadlineItem
import ir.hsai.app.data.notifications.DeadlineReminderScheduler
import ir.hsai.app.ui.components.ConfirmDialog
import ir.hsai.app.ui.components.ErrorRetryCard
import ir.hsai.app.ui.components.GlassCard
import ir.hsai.app.ui.components.GoldButton
import ir.hsai.app.ui.components.InfoBanner
import ir.hsai.app.ui.components.JalaliDateUtils
import ir.hsai.app.ui.components.ScreenColumn
import ir.hsai.app.ui.components.ScreenHeading
import ir.hsai.app.ui.components.SimpleField
import ir.hsai.app.ui.components.SkeletonListPlaceholder
import ir.hsai.app.ui.components.SmallBadge
import ir.hsai.app.ui.components.toPersianDigits
import ir.hsai.app.ui.navigation.AppNavigationActions
import ir.hsai.app.ui.navigation.Routes
import ir.hsai.app.ui.theme.CardBorder
import ir.hsai.app.ui.theme.CardBorderSubtle
import ir.hsai.app.ui.theme.Danger
import ir.hsai.app.ui.theme.GoldSoft
import ir.hsai.app.ui.theme.Panel
import ir.hsai.app.ui.theme.TextMain
import ir.hsai.app.ui.theme.TextMuted
import ir.hsai.app.ui.theme.WarningBg
import kotlinx.coroutines.launch

class DeadlinesViewModel : ViewModel() {
    var deadlines by mutableStateOf<List<DeadlineItem>>(emptyList())
    var loading by mutableStateOf(true)
    var error by mutableStateOf<String?>(null)
}

fun NavGraphBuilder.deadlinesNavGraph(
    navActions: AppNavigationActions,
    container: AppContainer,
    onNotify: (String) -> Unit
) {
    composable(Routes.DEADLINES) {
        DeadlinesRouteScreen(
            container = container,
            navActions = navActions,
            onNotify = onNotify
        )
    }
}

@Composable
private fun DeadlinesRouteScreen(
    container: AppContainer,
    navActions: AppNavigationActions,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val vm: DeadlinesViewModel = viewModel()
    val isLoggedIn by container.appState.isLoggedIn.collectAsState()

    var reloadNonce by remember { mutableIntStateOf(0) }
    var showForm by rememberSaveable { mutableStateOf(false) }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }

    var title by rememberSaveable { mutableStateOf("") }
    var dueDateIso by rememberSaveable { mutableStateOf("") }
    var dueDateJalali by rememberSaveable { mutableStateOf("") }
    var notes by rememberSaveable { mutableStateOf("") }
    var titleError by rememberSaveable { mutableStateOf<String?>(null) }
    var dateError by rememberSaveable { mutableStateOf<String?>(null) }
    var submitting by remember { mutableStateOf(false) }

    var deadlineToDelete by remember { mutableStateOf<DeadlineItem?>(null) }
    var deletingId by remember { mutableStateOf<String?>(null) }

    fun submitDeadline(notificationsPermitted: Boolean) {
        val trimmedTitle = title.trim()
        val selectedIso = dueDateIso.trim()
        val selectedNotes = notes.trim()
        if (trimmedTitle.isBlank() || selectedIso.isBlank()) return

        submitting = true
        scope.launch {
            val res = container.apiClient.createDeadline(trimmedTitle, selectedIso, selectedNotes)
            submitting = false
            if (res.ok) {
                title = ""
                dueDateIso = ""
                dueDateJalali = ""
                notes = ""
                showForm = false
                if (!notificationsPermitted) {
                    onNotify("مهلت ثبت شد؛ برای دریافت یادآور، دسترسی اعلان را در تنظیمات فعال کنید")
                } else {
                    onNotify("مهلت جدید ثبت شد و یادآور زمان‌بندی گردید")
                }
                reloadNonce++
            } else {
                onNotify(res.error ?: "خطا در ثبت مهلت")
            }
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        submitDeadline(notificationsPermitted = granted)
    }

    LaunchedEffect(isLoggedIn, reloadNonce) {
        if (!isLoggedIn) {
            vm.loading = false
            vm.deadlines = emptyList()
            vm.error = null
            return@LaunchedEffect
        }
        vm.loading = true
        vm.error = null
        val res = container.apiClient.fetchDeadlines()
        if (res.ok && res.data != null) {
            vm.deadlines = res.data
            vm.error = null
            val notificationsPermitted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            if (notificationsPermitted) {
                res.data.forEach { item ->
                    if (item.id.isNotBlank()) {
                        DeadlineReminderScheduler.scheduleReminder(
                            context = context,
                            deadlineId = item.id,
                            title = item.title,
                            dueDateIso = item.dueDate
                        )
                    }
                }
            }
        } else {
            vm.error = res.error ?: "خطا در دریافت مهلت‌های قانونی"
        }
        vm.loading = false
    }

    if (showDatePicker) {
        JalaliDatePickerDialog(
            initialIsoDate = dueDateIso.ifBlank { null },
            onDateSelected = { _, isoGregorian, formattedJalali ->
                dueDateIso = isoGregorian
                dueDateJalali = formattedJalali
                dateError = null
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false }
        )
    }

    deadlineToDelete?.let { pendingDelete ->
        ConfirmDialog(
            title = "حذف مهلت قانونی",
            message = "آیا از حذف «${pendingDelete.title}» مطمئن هستید؟ یادآور مربوطه نیز لغو خواهد شد.",
            confirmLabel = "حذف",
            dismissLabel = "انصراف",
            isDestructive = true,
            onConfirm = {
                deadlineToDelete = null
                deletingId = pendingDelete.id
                scope.launch {
                    val res = container.apiClient.deleteDeadline(pendingDelete.id)
                    deletingId = null
                    if (res.ok) {
                        DeadlineReminderScheduler.cancelReminder(context, pendingDelete.id)
                        onNotify("مهلت قانونی حذف شد")
                        reloadNonce++
                    } else {
                        onNotify(res.error ?: "خطا در حذف مهلت قانونی")
                    }
                }
            },
            onDismiss = { deadlineToDelete = null }
        )
    }

    ScreenColumn {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                ScreenHeading(
                    eyebrow = "تقویم پرونده",
                    title = "مهلت‌های قانونی",
                    description = "سررسیدهای قضایی را با تقویم شمسی ثبت و با یادآور پیگیری کنید."
                )
            }
            if (isLoggedIn) {
                IconButton(
                    onClick = { reloadNonce++ },
                    enabled = !vm.loading
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = "به‌روزرسانی مهلت‌ها",
                        tint = GoldSoft
                    )
                }
                IconButton(onClick = { showForm = !showForm }) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = "افزودن مهلت جدید",
                        tint = GoldSoft
                    )
                }
            }
        }

        if (showForm && isLoggedIn) {
            GlassCard {
                Text(
                    text = "افزودن مهلت جدید",
                    color = GoldSoft,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                SimpleField(
                    value = title,
                    onValueChange = {
                        title = it
                        if (titleError != null) titleError = null
                    },
                    placeholder = "مثلاً اعتراض به رأی یا واخواهی",
                    label = "عنوان مهلت",
                    isError = titleError != null,
                    supportingText = titleError,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "تاریخ سررسید (شمسی)",
                        color = GoldSoft,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp),
                        shape = RoundedCornerShape(13.dp),
                        border = BorderStroke(1.dp, if (dateError != null) Danger else CardBorder)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarMonth,
                            contentDescription = null,
                            tint = GoldSoft,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (dueDateJalali.isNotBlank()) {
                                "تاریخ انتخاب‌شده: $dueDateJalali"
                            } else {
                                "انتخاب تاریخ از تقویم شمسی"
                            },
                            color = if (dueDateJalali.isNotBlank()) TextMain else TextMuted,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (dateError != null) {
                        Text(
                            text = dateError!!,
                            color = Danger,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                SimpleField(
                    value = notes,
                    onValueChange = { notes = it },
                    placeholder = "شماره پرونده یا توضیحات تکمیلی…",
                    label = "یادداشت (اختیاری)",
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done)
                )

                InfoBanner(
                    text = "یادآور خودکار ۲۴ ساعت قبل از سررسید (ساعت ۰۹:۰۰ به وقت تهران) ارسال می‌شود.",
                    icon = Icons.Outlined.NotificationsActive
                )

                GoldButton(
                    text = if (submitting) "در حال ثبت..." else "ثبت مهلت و زمان‌بندی یادآور",
                    loading = submitting,
                    enabled = !submitting,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    var hasError = false
                    if (title.isBlank()) {
                        titleError = "لطفاً عنوان مهلت را وارد کنید."
                        hasError = true
                    }
                    if (dueDateIso.isBlank()) {
                        dateError = "لطفاً تاریخ سررسید را از تقویم انتخاب کنید."
                        hasError = true
                    }
                    if (hasError) return@GoldButton

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        val granted = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.POST_NOTIFICATIONS
                        ) == PackageManager.PERMISSION_GRANTED
                        if (!granted) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            return@GoldButton
                        }
                    }
                    submitDeadline(notificationsPermitted = true)
                }
            }
        }

        if (!isLoggedIn) {
            GlassCard {
                InfoBanner("برای ثبت و همگام‌سازی مهلت‌های قانونی وارد حساب کاربری شوید.")
                GoldButton(
                    text = "ورود به حساب کاربری",
                    modifier = Modifier.fillMaxWidth()
                ) { navActions.toLogin() }
            }
        } else if (vm.loading) {
            SkeletonListPlaceholder(count = 3)
        } else if (vm.error != null) {
            ErrorRetryCard(message = vm.error!!) { reloadNonce++ }
        } else if (vm.deadlines.isEmpty()) {
            InfoBanner(
                text = "مهلتی ثبت نشده است. با دکمه زیر مهلت جدید اضافه کنید.",
                icon = Icons.Outlined.AccessTime
            )
        } else {
            GlassCard {
                vm.deadlines.forEachIndexed { index, item ->
                    DeadlineRowItem(
                        item = item,
                        deleting = deletingId == item.id,
                        onClick = {
                            val jalaliDate = JalaliDateUtils.formatJalaliDate(item.dueDate)
                            onNotify("${item.title}: $jalaliDate")
                        },
                        onDelete = { deadlineToDelete = item }
                    )
                    if (index < vm.deadlines.lastIndex) {
                        HorizontalDivider(color = CardBorderSubtle)
                    }
                }
            }
        }

        if (isLoggedIn) {
            GoldButton(
                text = if (showForm) "بستن فرم" else "افزودن مهلت جدید",
                icon = Icons.Outlined.Add,
                modifier = Modifier.fillMaxWidth()
            ) { showForm = !showForm }
        }
    }
}

@Composable
private fun DeadlineRowItem(
    item: DeadlineItem,
    deleting: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val jalaliDate = JalaliDateUtils.formatJalaliDate(item.dueDate)
    val subtitle = buildString {
        append(jalaliDate)
        if (item.notes.isNotBlank()) {
            append(" · ")
            append(toPersianDigits(item.notes))
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = WarningBg,
            modifier = Modifier.size(40.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Outlined.CalendarMonth,
                    contentDescription = null,
                    tint = GoldSoft,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = toPersianDigits(item.title),
                color = TextMain,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                color = TextMuted,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (item.status.isNotBlank()) {
            SmallBadge(text = item.status)
        }
        IconButton(
            onClick = onDelete,
            enabled = !deleting
        ) {
            if (deleting) {
                CircularProgressIndicator(
                    color = Danger,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp)
                )
            } else {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = "حذف مهلت",
                    tint = Danger
                )
            }
        }
    }
}
