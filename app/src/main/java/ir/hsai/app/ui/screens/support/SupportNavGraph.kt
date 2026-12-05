package ir.hsai.app.ui.screens.support

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import ir.hsai.app.AppContainer
import ir.hsai.app.TicketItem
import ir.hsai.app.ui.components.AppListRow
import ir.hsai.app.ui.components.ConfirmDialog
import ir.hsai.app.ui.components.CopyableSelectionBox
import ir.hsai.app.ui.components.ErrorRetryCard
import ir.hsai.app.ui.components.GlassCard
import ir.hsai.app.ui.components.GoldButton
import ir.hsai.app.ui.components.InfoBanner
import ir.hsai.app.ui.components.MarkdownText
import ir.hsai.app.ui.components.ScreenColumn
import ir.hsai.app.ui.components.ScreenHeading
import ir.hsai.app.ui.components.SectionTitle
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
import ir.hsai.app.ui.theme.TextMain
import ir.hsai.app.ui.theme.TextMuted
import kotlinx.coroutines.launch

fun NavGraphBuilder.supportNavGraph(
    navActions: AppNavigationActions,
    container: AppContainer,
    onNotify: (String) -> Unit
) {
    composable(Routes.SUPPORT) {
        SupportRouteScreen(
            container = container,
            navActions = navActions,
            onNotify = onNotify
        )
    }

    composable(Routes.GUIDES) {
        GuidesRouteScreen(
            onOpenGuideIndex = { idx -> navActions.toGuideDetail(idx) }
        )
    }

    composable(
        route = Routes.GUIDE_DETAIL_PATTERN,
        arguments = listOf(
            navArgument("index") {
                type = NavType.IntType
                defaultValue = 0
            }
        )
    ) { backStackEntry ->
        val idx = backStackEntry.arguments?.getInt("index") ?: 0
        val guide = AllGuides.getOrElse(idx) { AllGuides.first() }
        GuideDetailRouteScreen(
            guide = guide,
            onNotify = onNotify,
            onAskAboutGuide = { selected ->
                container.appState.triggerNewChat()
                navActions.toChat(
                    prompt = "درباره «${selected.title}» راهنمایی‌ام کن",
                    clearToChat = true
                )
            }
        )
    }

    composable(Routes.PRIVACY) {
        PrivacyRouteScreen(
            container = container,
            onNotify = onNotify
        )
    }
}

@Composable
private fun SupportRouteScreen(
    container: AppContainer,
    navActions: AppNavigationActions,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isLoggedIn by container.appState.isLoggedIn.collectAsState()
    val appConfig by container.appState.appConfig.collectAsState()

    var department by rememberSaveable { mutableStateOf("فنی") }
    var subject by rememberSaveable { mutableStateOf("") }
    var message by rememberSaveable { mutableStateOf("") }
    var subjectError by rememberSaveable { mutableStateOf<String?>(null) }
    var messageError by rememberSaveable { mutableStateOf<String?>(null) }
    var submitting by remember { mutableStateOf(false) }

    var tickets by remember { mutableStateOf<List<TicketItem>>(emptyList()) }
    var loadingTickets by remember { mutableStateOf(false) }
    var ticketsError by remember { mutableStateOf<String?>(null) }
    var reloadNonce by remember { mutableIntStateOf(0) }

    LaunchedEffect(isLoggedIn, reloadNonce) {
        if (!isLoggedIn) {
            tickets = emptyList()
            ticketsError = null
            loadingTickets = false
            return@LaunchedEffect
        }
        loadingTickets = true
        ticketsError = null
        val res = container.apiClient.fetchTickets()
        if (res.ok && res.data != null) {
            tickets = res.data
            ticketsError = null
        } else {
            ticketsError = res.error ?: "خطا در دریافت تیکت‌ها"
        }
        loadingTickets = false
    }

    ScreenColumn {
        ScreenHeading(
            eyebrow = "پشتیبانی حق‌سنج",
            title = "چطور می‌توانیم کمک کنیم؟",
            description = "درخواست، پیشنهاد یا پیگیری پرداخت را ثبت کنید."
        )

        if (!isLoggedIn) {
            GlassCard {
                InfoBanner("برای ثبت تیکت وارد حساب شوید.")
                GoldButton(
                    text = "ورود به حساب کاربری",
                    modifier = Modifier.fillMaxWidth()
                ) { navActions.toLogin() }
            }
        } else {
            GlassCard {
                Text(
                    text = "واحد مربوطه",
                    color = GoldSoft,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("فنی", "پرداخت", "شکایت", "سایر").forEach { dept ->
                        SmallBadge(dept, gold = department == dept) { department = dept }
                    }
                }
                SimpleField(
                    value = subject,
                    onValueChange = {
                        subject = it
                        if (subjectError != null) subjectError = null
                    },
                    placeholder = "خلاصه درخواست شما",
                    label = "موضوع",
                    isError = subjectError != null,
                    supportingText = subjectError,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                )
                SimpleField(
                    value = message,
                    onValueChange = {
                        message = it
                        if (messageError != null) messageError = null
                    },
                    placeholder = "جزئیات را بنویسید…",
                    label = "شرح پیام",
                    isError = messageError != null,
                    supportingText = messageError,
                    multiLine = true
                )
                GoldButton(
                    text = if (submitting) "در حال ارسال..." else "ثبت درخواست پشتیبانی",
                    loading = submitting,
                    enabled = !submitting,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val trimmedSubject = subject.trim()
                    val trimmedMessage = message.trim()
                    var hasError = false
                    if (trimmedSubject.isBlank()) {
                        subjectError = "لطفاً موضوع درخواست را وارد کنید."
                        hasError = true
                    }
                    if (trimmedMessage.isBlank()) {
                        messageError = "لطفاً شرح پیام خود را بنویسید."
                        hasError = true
                    }
                    if (hasError) return@GoldButton

                    submitting = true
                    scope.launch {
                        val res = container.apiClient.createTicket(department, trimmedSubject, trimmedMessage)
                        submitting = false
                        if (res.ok) {
                            subject = ""
                            message = ""
                            onNotify("تیکت شما با موفقیت ثبت شد")
                            reloadNonce++
                        } else {
                            onNotify(res.error ?: "خطا در ثبت تیکت")
                        }
                    }
                }
            }

            if (loadingTickets) {
                SkeletonListPlaceholder(count = 2)
            } else if (ticketsError != null) {
                ErrorRetryCard(message = ticketsError!!) { reloadNonce++ }
            } else if (tickets.isNotEmpty()) {
                SectionTitle(
                    title = "تیکت‌های اخیر شما",
                    action = "${toPersianDigits(tickets.size)} مورد",
                    onAction = null
                )
                GlassCard {
                    tickets.forEachIndexed { index, t ->
                        AppListRow(
                            icon = Icons.Outlined.SupportAgent,
                            title = toPersianDigits(t.subject),
                            subtitle = "${t.department} · ${toPersianDigits(t.createdAt)}",
                            badge = t.status
                        ) {
                            onNotify("وضعیت تیکت «${t.subject}»: ${t.status}")
                        }
                        if (index < tickets.lastIndex) {
                            HorizontalDivider(color = CardBorderSubtle)
                        }
                    }
                }
            }
        }

        GlassCard {
            AppListRow(
                icon = Icons.Outlined.SupportAgent,
                title = "تماس با پشتیبانی",
                subtitle = "${toPersianDigits(appConfig.supportPhone)} · ساعات اداری"
            ) {
                container.dialPhone(context, appConfig.supportPhone, onNotify)
            }
            HorizontalDivider(color = CardBorderSubtle)
            AppListRow(
                icon = Icons.AutoMirrored.Outlined.HelpOutline,
                title = "راهنماهای شهروندی",
                subtitle = "پاسخ به مسائل پرتکرار"
            ) { navActions.toGuides() }
        }

        InfoBanner("رمز عبور یا اطلاعات کامل کارت بانکی را در تیکت ننویسید.")
    }
}

@Composable
private fun GuidesRouteScreen(onOpenGuideIndex: (Int) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val filtered = AllGuides.mapIndexed { idx, item -> idx to item }
        .filter { (_, it) ->
            query.isBlank() ||
                it.title.contains(query, ignoreCase = true) ||
                it.meta.contains(query, ignoreCase = true) ||
                it.summary.contains(query, ignoreCase = true)
        }

    ScreenColumn {
        ScreenHeading(
            eyebrow = "دانشنامه حقوقی",
            title = "راهنمای قدم‌به‌قدم",
            description = "قانون، مهلت‌ها، مدارک و قدم اول را به زبان ساده بخوانید."
        )
        SimpleField(
            value = query,
            onValueChange = { query = it },
            placeholder = "جست‌وجوی موضوع…",
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = "جست‌وجو", tint = TextMuted) },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search)
        )
        SectionTitle(
            title = "فهرست راهنماها",
            action = "${toPersianDigits(filtered.size)} مورد",
            onAction = null
        )
        if (filtered.isEmpty()) {
            InfoBanner("راهنمایی با این عبارت یافت نشد.")
        } else {
            GlassCard {
                filtered.forEachIndexed { listIdx, (originalIdx, guide) ->
                    AppListRow(
                        icon = Icons.AutoMirrored.Outlined.MenuBook,
                        title = toPersianDigits(guide.title),
                        subtitle = toPersianDigits(guide.meta),
                        badge = "راهنما"
                    ) { onOpenGuideIndex(originalIdx) }
                    if (listIdx < filtered.lastIndex) {
                        HorizontalDivider(color = CardBorderSubtle)
                    }
                }
            }
        }
        InfoBanner("راهنماهای عمومی جایگزین بررسی تخصصی پرونده نیستند.")
    }
}

@Composable
private fun GuideDetailRouteScreen(
    guide: GuideItem,
    onNotify: (String) -> Unit,
    onAskAboutGuide: (GuideItem) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    val fullText = buildString {
        append(toPersianDigits(guide.title))
        append("\n")
        append(toPersianDigits(guide.meta))
        append("\n\n")
        append(toPersianDigits(guide.summary))
        append("\n\nگام‌های پیشنهادی:\n")
        append(toPersianDigits(guide.steps))
    }

    ScreenColumn {
        ScreenHeading(
            eyebrow = "راهنمای شهروندی · ${toPersianDigits(guide.meta)}",
            title = toPersianDigits(guide.title)
        )
        CopyableSelectionBox(
            text = toPersianDigits(guide.summary),
            label = "خلاصه راهنما",
            onCopied = { onNotify("خلاصه راهنما کپی شد") }
        )
        GlassCard {
            SmallBadge("گام‌های پیشنهادی", gold = true)
            MarkdownText(
                markdown = toPersianDigits(guide.steps),
                color = TextMain
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = {
                    clipboard.setText(AnnotatedString(fullText))
                    onNotify("متن کامل راهنما کپی شد")
                },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp),
                shape = RoundedCornerShape(13.dp),
                border = BorderStroke(1.dp, CardBorder)
            ) {
                Icon(Icons.Outlined.ContentCopy, contentDescription = null, tint = GoldSoft, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("کپی متن", color = GoldSoft, style = MaterialTheme.typography.labelLarge)
            }
            OutlinedButton(
                onClick = { shareGuideText(context, guide.title, fullText, onNotify) },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp),
                shape = RoundedCornerShape(13.dp),
                border = BorderStroke(1.dp, CardBorder)
            ) {
                Icon(Icons.Outlined.Share, contentDescription = null, tint = GoldSoft, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("اشتراک‌گذاری", color = GoldSoft, style = MaterialTheme.typography.labelLarge)
            }
        }
        GoldButton(
            text = "پرسش از حق‌سنج",
            icon = Icons.Outlined.ChatBubbleOutline,
            modifier = Modifier.fillMaxWidth()
        ) { onAskAboutGuide(guide) }
    }
}

@Composable
private fun PrivacyRouteScreen(
    container: AppContainer,
    onNotify: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val isLoggedIn by container.appState.isLoggedIn.collectAsState()
    var showConfirmRevoke by remember { mutableStateOf(false) }
    var revoking by remember { mutableStateOf(false) }

    if (showConfirmRevoke) {
        ConfirmDialog(
            title = "لغو تمام نشست‌های فعال",
            message = "تمام دستگاه‌های متصل (از جمله این دستگاه) از حساب خارج می‌شوند، تاریخچه گفتگوی جاری و یادآورهای محلی پاک می‌شوند و باید دوباره وارد شوید.",
            confirmLabel = "لغو تمام نشست‌ها",
            dismissLabel = "انصراف",
            isDestructive = true,
            onConfirm = {
                if (revoking) return@ConfirmDialog
                showConfirmRevoke = false
                revoking = true
                scope.launch {
                    val res = container.apiClient.revokeAllSessions()
                    revoking = false
                    if (res.ok) {
                        container.appState.clearSessionLocal()
                        onNotify("تمام نشست‌های فعال لغو شدند")
                    } else {
                        onNotify(res.error ?: "خطا در لغو نشست‌ها")
                    }
                }
            },
            onDismiss = { showConfirmRevoke = false }
        )
    }

    ScreenColumn {
        ScreenHeading(
            eyebrow = "امنیت و حریم خصوصی",
            title = "اطلاعات شما مهم است",
            description = "تنظیمات امنیتی، رمزنگاری نشست محلی و مدیریت دستگاه‌های فعال."
        )
        GlassCard {
            AppListRow(
                icon = Icons.Outlined.Security,
                title = "مدیریت نشست‌ها",
                subtitle = "لغو تمام نشست‌های فعال در همه دستگاه‌ها"
            ) {
                if (!isLoggedIn) {
                    onNotify("نشست فعالی وجود ندارد")
                } else {
                    showConfirmRevoke = true
                }
            }
            HorizontalDivider(color = CardBorderSubtle)
            AppListRow(
                icon = Icons.Outlined.CameraAlt,
                title = "تحلیل تصویر درجا",
                subtitle = "تصویر ارسالی طبق سیاست سرویس ذخیره نمی‌شود"
            ) {
                onNotify("سیاست عدم ذخیره تصویر فعال است")
            }
        }
        OutlinedButton(
            onClick = {
                if (!isLoggedIn) {
                    onNotify("نشست فعالی وجود ندارد")
                } else {
                    showConfirmRevoke = true
                }
            },
            enabled = !revoking,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
            shape = RoundedCornerShape(13.dp),
            border = BorderStroke(1.dp, CardBorder)
        ) {
            if (revoking) {
                CircularProgressIndicator(
                    color = Danger,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = if (revoking) "در حال لغو نشست‌ها..." else "لغو تمام نشست‌های فعال",
                color = if (isLoggedIn) Danger else GoldSoft,
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

private fun shareGuideText(
    context: Context,
    title: String,
    text: String,
    onNotify: (String) -> Unit
) {
    try {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, toPersianDigits(title))
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, "اشتراک‌گذاری راهنما"))
    } catch (_: Exception) {
        onNotify("امکان اشتراک‌گذاری وجود ندارد")
    }
}
