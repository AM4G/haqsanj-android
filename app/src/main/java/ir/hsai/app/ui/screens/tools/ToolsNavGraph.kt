package ir.hsai.app.ui.screens.tools

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import ir.hsai.app.AppContainer
import ir.hsai.app.LawItem
import ir.hsai.app.ui.components.ActionTile
import ir.hsai.app.ui.components.AppListRow
import ir.hsai.app.ui.components.CopyableSelectionBox
import ir.hsai.app.ui.components.ErrorRetryCard
import ir.hsai.app.ui.components.EyebrowBadge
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
import ir.hsai.app.ui.theme.Gold
import ir.hsai.app.ui.theme.GoldSoft
import ir.hsai.app.ui.theme.TextMain
import ir.hsai.app.ui.theme.TextMuted
import ir.hsai.app.ui.theme.WarningBg
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class ScannerViewModel(
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {
    val pendingCameraUriString = savedStateHandle.getStateFlow<String?>(KEY_PENDING_CAMERA_URI, null)
    val selectedImageUriString = savedStateHandle.getStateFlow<String?>(KEY_SELECTED_IMAGE_URI, null)
    val selectedDocType = savedStateHandle.getStateFlow(KEY_SELECTED_DOC_TYPE, "ابلاغیه")
    val pastedText = savedStateHandle.getStateFlow(KEY_PASTED_TEXT, "")
    val analysisResult = savedStateHandle.getStateFlow<String?>(KEY_ANALYSIS_RESULT, null)

    fun setPendingCameraUri(uri: String?) {
        savedStateHandle[KEY_PENDING_CAMERA_URI] = uri
    }

    fun setSelectedImageUri(uri: String?) {
        savedStateHandle[KEY_SELECTED_IMAGE_URI] = uri
    }

    fun setSelectedDocType(docType: String) {
        savedStateHandle[KEY_SELECTED_DOC_TYPE] = docType
    }

    fun setPastedText(text: String) {
        savedStateHandle[KEY_PASTED_TEXT] = text
    }

    fun setAnalysisResult(result: String?) {
        savedStateHandle[KEY_ANALYSIS_RESULT] = result
    }

    fun clearSelectedImage() {
        savedStateHandle[KEY_SELECTED_IMAGE_URI] = null
        savedStateHandle[KEY_PENDING_CAMERA_URI] = null
    }

    companion object {
        private const val KEY_PENDING_CAMERA_URI = "scanner_pending_camera_uri"
        private const val KEY_SELECTED_IMAGE_URI = "scanner_selected_image_uri"
        private const val KEY_SELECTED_DOC_TYPE = "scanner_doc_type"
        private const val KEY_PASTED_TEXT = "scanner_pasted_text"
        private const val KEY_ANALYSIS_RESULT = "scanner_analysis_result"
    }
}

class ArticleViewModel(
    savedStateHandle: SavedStateHandle
) : ViewModel() {
    val queryArg: String? = savedStateHandle.get<String>("query")
}

fun NavGraphBuilder.toolsNavGraph(
    navActions: AppNavigationActions,
    container: AppContainer,
    onNotify: (String) -> Unit
) {
    composable(Routes.TOOLS) {
        ToolsRouteScreen(navActions = navActions)
    }

    composable(Routes.SCANNER) {
        ScannerRouteScreen(
            container = container,
            navActions = navActions,
            onNotify = onNotify
        )
    }

    composable(
        route = Routes.LAWS_PATTERN,
        arguments = listOf(
            navArgument("query") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            }
        )
    ) { backStackEntry ->
        val initialQuery = backStackEntry.arguments?.getString("query").orEmpty()
        LawSearchRouteScreen(
            initialQuery = initialQuery,
            container = container,
            onOpenLaw = { law ->
                container.appState.selectedLaw.value = law
                navActions.toArticle(law.articleNumber.ifBlank { law.title })
            }
        )
    }

    composable(
        route = Routes.ARTICLE_PATTERN,
        arguments = listOf(
            navArgument("query") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            }
        )
    ) { backStackEntry ->
        val viewModel: ArticleViewModel = viewModel()
        val fallbackQuery = viewModel.queryArg ?: backStackEntry.arguments?.getString("query")
        ArticleRouteScreen(
            fallbackQuery = fallbackQuery,
            container = container,
            onNotify = onNotify,
            onAskAboutLaw = { law ->
                container.appState.triggerNewChat()
                navActions.toChat(
                    prompt = "درباره ${law.articleNumber} ${law.lawName} توضیح بده",
                    clearToChat = true
                )
            }
        )
    }
}

@Composable
private fun ToolsRouteScreen(navActions: AppNavigationActions) {
    ScreenColumn {
        ScreenHeading(
            eyebrow = "همه خدمات در یک اپ",
            title = "ابزارهای حقوقی",
            description = "از تحلیل ابلاغیه و جست‌وجوی قوانین تا تنظیم اوراق و پیگیری مهلت‌ها."
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ActionTile(
                icon = Icons.Outlined.CameraAlt,
                title = "تحلیل ابلاغیه",
                description = "اسکن برگه قضایی و قرارداد",
                onClick = { navActions.toScanner() },
                modifier = Modifier.weight(1f)
            )
            ActionTile(
                icon = Icons.AutoMirrored.Outlined.MenuBook,
                title = "جست‌وجوی قوانین",
                description = "مواد قانونی و آرای وحدت رویه",
                onClick = { navActions.toLaws() },
                modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ActionTile(
                icon = Icons.Outlined.Description,
                title = "اوراق و اسناد",
                description = "تنظیم دادخواست، لایحه و قرارداد",
                onClick = { navActions.toDocuments() },
                modifier = Modifier.weight(1f)
            )
            ActionTile(
                icon = Icons.Outlined.CalendarMonth,
                title = "مهلت‌های قانونی",
                description = "تقویم شمسی و یادآور پرونده",
                onClick = { navActions.toDeadlines() },
                modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ActionTile(
                icon = Icons.Outlined.Forum,
                title = "گفتگوهای من",
                description = "سوابق مشاوره‌های حقوقی",
                onClick = { navActions.toConversations() },
                modifier = Modifier.weight(1f)
            )
            ActionTile(
                icon = Icons.AutoMirrored.Outlined.HelpOutline,
                title = "راهنمای شهروندی",
                description = "راهنمای گام‌به‌گام حقوقی",
                onClick = { navActions.toGuides() },
                modifier = Modifier.weight(1f)
            )
        }
        InfoBanner("تمام ابزارها به سامانه رسمی حق‌سنج متصل هستند.")
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LawSearchRouteScreen(
    initialQuery: String,
    container: AppContainer,
    onOpenLaw: (LawItem) -> Unit
) {
    var query by rememberSaveable { mutableStateOf(initialQuery) }
    var selectedFilter by rememberSaveable { mutableStateOf("") }
    var results by remember { mutableStateOf<List<LawItem>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var reloadNonce by remember { mutableIntStateOf(0) }

    LaunchedEffect(query, selectedFilter, reloadNonce) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            loading = false
            error = null
            results = emptyList()
            return@LaunchedEffect
        }
        delay(350)
        loading = true
        error = null
        val res = container.apiClient.searchLaws(trimmed, selectedFilter.ifBlank { null })
        if (res.ok && res.data != null) {
            results = res.data
            error = null
        } else {
            error = res.error ?: "خطا در جست‌وجوی قوانین"
        }
        loading = false
    }

    ScreenColumn {
        ScreenHeading(
            eyebrow = "بانک قوانین و آرای قضایی",
            title = "جست‌وجوی قانون",
            description = "جست‌وجوی زنده در بانک قوانین رسمی و آرای وحدت رویه حق‌سنج."
        )
        SimpleField(
            value = query,
            onValueChange = { query = it },
            placeholder = "مثلاً اجاره، مهریه، چک صیادی یا ماده ۴",
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = "جست‌وجو", tint = TextMuted) },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search)
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SmallBadge("همه", gold = selectedFilter == "") { selectedFilter = "" }
            SmallBadge("قانون", gold = selectedFilter == "statute") { selectedFilter = "statute" }
            SmallBadge("رأی وحدت رویه", gold = selectedFilter == "ruling") { selectedFilter = "ruling" }
        }
        if (query.isBlank()) {
            SectionTitle("موضوعات پرتکرار")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf("اجاره", "مهریه", "چک صیادی", "دیه", "قرارداد کار").forEach { topic ->
                    SmallBadge(topic, gold = false) { query = topic }
                }
            }
            InfoBanner("برای مشاهده مواد قانونی و آرای وحدت رویه، عنوان موضوع یا شماره ماده را جست‌وجو کنید یا یکی از موضوعات بالا را انتخاب کنید.")
        } else {
            SectionTitle(
                title = "نتایج جست‌وجو",
                action = "${toPersianDigits(results.size)} مورد",
                onAction = null
            )
            if (loading) {
                SkeletonListPlaceholder(count = 4)
            } else if (error != null) {
                ErrorRetryCard(message = error!!) { reloadNonce++ }
            } else if (results.isEmpty()) {
                InfoBanner("نتیجه‌ای یافت نشد؛ عبارت دیگری را امتحان کنید.")
            } else {
                GlassCard {
                    results.forEachIndexed { index, item ->
                        AppListRow(
                            icon = if (item.sourceType == "ruling") Icons.Outlined.Security else Icons.AutoMirrored.Outlined.MenuBook,
                            title = "${item.articleNumber} · ${item.lawName}".trim(' ', '·'),
                            subtitle = item.chapter.ifBlank { item.category },
                            badge = if (item.sourceType == "ruling") "رأی" else "قانون"
                        ) { onOpenLaw(item) }
                        if (index < results.lastIndex) {
                            HorizontalDivider(color = CardBorderSubtle)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ArticleRouteScreen(
    fallbackQuery: String?,
    container: AppContainer,
    onNotify: (String) -> Unit,
    onAskAboutLaw: (LawItem) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val selectedLaw by container.appState.selectedLaw.collectAsState()

    var resolvedLaw by remember { mutableStateOf<LawItem?>(null) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var reloadNonce by remember { mutableIntStateOf(0) }

    LaunchedEffect(selectedLaw, fallbackQuery, reloadNonce) {
        val current = selectedLaw
        val q = fallbackQuery?.trim().orEmpty()
        val matchesQuery = current != null && (
            q.isEmpty() ||
                current.id == q ||
                current.articleNumber == q ||
                current.title == q ||
                "${current.articleNumber} ${current.lawName}".contains(q)
            )
        if (matchesQuery) {
            resolvedLaw = current
            loading = false
            error = null
            return@LaunchedEffect
        }
        if (q.isEmpty()) {
            resolvedLaw = current
            loading = false
            error = null
            return@LaunchedEffect
        }
        loading = true
        error = null
        val res = container.apiClient.searchLaws(q)
        loading = false
        if (res.ok && res.data != null) {
            val first = res.data.firstOrNull()
            if (first != null) {
                resolvedLaw = first
                container.appState.selectedLaw.value = first
                error = null
            } else {
                resolvedLaw = null
                error = "ماده‌ای با این مشخصات یافت نشد."
            }
        } else {
            error = res.error ?: "خطا در دریافت متن ماده قانونی"
        }
    }

    val law = resolvedLaw
    if (loading) {
        ScreenColumn { SkeletonListPlaceholder(count = 3) }
        return
    }
    if (error != null) {
        ScreenColumn {
            ErrorRetryCard(message = error!!) { reloadNonce++ }
        }
        return
    }
    if (law == null) {
        ScreenColumn { InfoBanner("ماده‌ای انتخاب نشده است.") }
        return
    }

    val officialContent = law.officialText.ifBlank { law.title }
    val shareText = buildString {
        append(law.lawName)
        if (law.articleNumber.isNotBlank()) append(" — ${law.articleNumber}")
        append("\n\n")
        append(officialContent)
        if (law.summary.isNotBlank()) {
            append("\n\nتوضیح ساده:\n")
            append(law.summary)
        }
    }

    ScreenColumn {
        ScreenHeading(
            eyebrow = law.lawName,
            title = law.articleNumber.ifBlank { law.title },
            description = law.chapter.ifBlank { null }
        )
        CopyableSelectionBox(
            text = officialContent,
            label = "متن رسمی",
            onCopied = { onNotify("متن ماده کپی شد") }
        )
        if (law.summary.isNotBlank()) {
            CopyableSelectionBox(
                text = law.summary,
                label = "توضیح ساده",
                onCopied = { onNotify("توضیح ماده کپی شد") }
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = {
                    clipboard.setText(AnnotatedString(shareText))
                    onNotify("متن کامل ماده کپی شد")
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
                onClick = { sharePlainText(context, shareText, law.title.ifBlank { law.lawName }, onNotify) },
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
            text = "پرسش از حق‌سنج درباره این ماده",
            icon = Icons.Outlined.ChatBubbleOutline,
            modifier = Modifier.fillMaxWidth()
        ) { onAskAboutLaw(law) }
    }
}

@Composable
private fun ScannerRouteScreen(
    container: AppContainer,
    navActions: AppNavigationActions,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val viewModel: ScannerViewModel = viewModel()

    val isLoggedIn by container.appState.isLoggedIn.collectAsState()
    val pendingCameraUriString by viewModel.pendingCameraUriString.collectAsState()
    val selectedUriString by viewModel.selectedImageUriString.collectAsState()
    val docType by viewModel.selectedDocType.collectAsState()
    val text by viewModel.pastedText.collectAsState()
    val analysisResult by viewModel.analysisResult.collectAsState()

    var analyzing by remember { mutableStateOf(false) }
    var thumbnailBitmap by remember { mutableStateOf<Bitmap?>(null) }

    val selectedUri = remember(selectedUriString) {
        selectedUriString?.let { runCatching { Uri.parse(it) }.getOrNull() }
    }

    LaunchedEffect(selectedUri) {
        thumbnailBitmap = if (selectedUri != null) {
            withContext(Dispatchers.IO) {
                ImageCompressor.decodeThumbnail(context.contentResolver, selectedUri)
            }
        } else {
            null
        }
    }

    val galleryPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            viewModel.setPendingCameraUri(null)
            viewModel.setSelectedImageUri(uri.toString())
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        val pending = pendingCameraUriString
        if (success && !pending.isNullOrBlank()) {
            viewModel.setSelectedImageUri(pending)
            viewModel.setPendingCameraUri(null)
        } else {
            viewModel.setPendingCameraUri(null)
        }
    }

    fun launchCamera() {
        val uri = createScannerCameraUri(context)
        if (uri == null) {
            onNotify("امکان ایجاد فایل موقت دوربین وجود ندارد")
            return
        }
        viewModel.setPendingCameraUri(uri.toString())
        try {
            cameraLauncher.launch(uri)
        } catch (_: Exception) {
            viewModel.setPendingCameraUri(null)
            onNotify("دوربین در این دستگاه در دسترس نیست")
        }
    }

    ScreenColumn {
        ScreenHeading(
            eyebrow = "تحلیل درجا و خصوصی",
            title = "تحلیل ابلاغیه و برگه قضایی",
            description = "عکس ابلاغیه ثنا، قرارداد یا متن برگه قضایی را برای بررسی حقوقی ارسال کنید."
        )

        if (!isLoggedIn) {
            GlassCard {
                InfoBanner("برای تحلیل ابلاغیه و قرارداد وارد حساب شوید.")
                GoldButton(
                    text = "ورود به حساب کاربری",
                    modifier = Modifier.fillMaxWidth()
                ) { navActions.toLogin() }
            }
            InfoBanner(
                text = "تصویر فقط برای همان تحلیل پردازش می‌شود و طبق سیاست سرویس ذخیره نمی‌شود.",
                icon = Icons.Outlined.Security,
                green = true
            )
            return@ScreenColumn
        }

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("ابلاغیه", "قرارداد", "سایر برگه‌ها").forEach { label ->
                SmallBadge(label, gold = docType == label) { viewModel.setSelectedDocType(label) }
            }
        }

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = WarningBg,
            border = BorderStroke(1.dp, Gold.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (selectedUri != null) {
                    EyebrowBadge(
                        text = "تصویر آماده تحلیل است",
                        icon = Icons.Outlined.PhotoLibrary
                    )
                    if (thumbnailBitmap != null) {
                        Image(
                            bitmap = thumbnailBitmap!!.asImageBitmap(),
                            contentDescription = "پیش‌نمایش تصویر انتخاب‌شده",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                    } else {
                        Text(
                            text = selectedUri.lastPathSegment ?: "تصویر انتخاب‌شده",
                            color = TextMain,
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center
                        )
                    }
                    OutlinedButton(
                        onClick = { viewModel.clearSelectedImage() },
                        modifier = Modifier.heightIn(min = 44.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Danger.copy(alpha = 0.5f))
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = null,
                            tint = Danger,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("حذف تصویر", style = MaterialTheme.typography.labelLarge, color = Danger)
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(15.dp),
                        color = Gold.copy(alpha = 0.14f),
                        modifier = Modifier
                            .size(48.dp)
                            .clickable { galleryPicker.launch("image/*") }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.CameraAlt, contentDescription = null, tint = GoldSoft)
                        }
                    }
                    Text(
                        text = "عکس برگه را با دوربین بگیرید یا از گالری انتخاب کنید",
                        color = TextMain,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "فرمت JPG یا PNG · تصویر خوانا و کامل باشد (فشرده‌سازی خودکار)",
                        color = TextMuted,
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { launchCamera() },
                        enabled = !analyzing,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CardBorder)
                    ) {
                        Icon(Icons.Outlined.CameraAlt, contentDescription = null, tint = GoldSoft, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("دوربین", style = MaterialTheme.typography.labelLarge, color = GoldSoft)
                    }
                    OutlinedButton(
                        onClick = { galleryPicker.launch("image/*") },
                        enabled = !analyzing,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CardBorder)
                    ) {
                        Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, tint = GoldSoft, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("گالری", style = MaterialTheme.typography.labelLarge, color = GoldSoft)
                    }
                }
            }
        }

        InfoBanner(
            text = "تصویر فقط برای همان تحلیل پردازش می‌شود و طبق سیاست سرویس ذخیره نمی‌شود.",
            icon = Icons.Outlined.Security,
            green = true
        )

        SimpleField(
            value = text,
            onValueChange = { viewModel.setPastedText(it) },
            placeholder = "متن ابلاغیه یا بند قرارداد…",
            label = "یا متن برگه را وارد کنید",
            multiLine = true
        )

        GoldButton(
            text = if (analyzing) "در حال پردازش و تحلیل..." else "تحلیل برگه",
            icon = Icons.Outlined.Search,
            loading = analyzing,
            enabled = !analyzing,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (selectedUri == null && text.isBlank()) {
                onNotify("لطفاً تصویر یا متن برگه را وارد کنید")
                return@GoldButton
            }
            analyzing = true
            viewModel.setAnalysisResult(null)
            scope.launch {
                val compressed = if (selectedUri != null) {
                    withContext(Dispatchers.IO) {
                        ImageCompressor.compressUri(context.contentResolver, selectedUri)
                    }
                } else {
                    Result.success(null)
                }

                if (compressed.isFailure) {
                    analyzing = false
                    onNotify(compressed.exceptionOrNull()?.message ?: "خطا در آماده‌سازی تصویر")
                    return@launch
                }

                val img = compressed.getOrNull()
                val res = container.apiClient.analyzeScanner(
                    text = text,
                    documentType = docType,
                    imageBase64 = img?.base64,
                    mimeType = img?.mimeType
                )
                analyzing = false
                if (res.ok && res.data != null) {
                    viewModel.setAnalysisResult(res.data)
                } else {
                    onNotify(res.error ?: "خطا در تحلیل برگه")
                }
            }
        }

        if (!analysisResult.isNullOrBlank()) {
            val resultText = analysisResult!!
            GlassCard {
                EyebrowBadge("نتیجه تحلیل")
                MarkdownText(markdown = resultText, color = TextMain)
            }
            CopyableSelectionBox(
                text = resultText,
                label = "متن قابل کپی نتیجه",
                onCopied = { onNotify("نتیجه تحلیل کپی شد") }
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(resultText))
                        onNotify("نتیجه تحلیل کپی شد")
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                    shape = RoundedCornerShape(13.dp),
                    border = BorderStroke(1.dp, CardBorder)
                ) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, tint = GoldSoft, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("کپی نتیجه", color = GoldSoft, style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = { sharePlainText(context, resultText, "تحلیل $docType — حق‌سنج", onNotify) },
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
                text = "پرسش تکمیلی در چت",
                icon = Icons.Outlined.ChatBubbleOutline,
                modifier = Modifier.fillMaxWidth()
            ) {
                val excerpt = resultText.take(600)
                container.appState.triggerNewChat()
                navActions.toChat(
                    prompt = "درباره این تحلیل $docType چند سوال تکمیلی دارم:\n$excerpt",
                    clearToChat = true
                )
            }
        }
    }
}

private fun createScannerCameraUri(context: Context): Uri? {
    return try {
        val scannerDir = File(context.cacheDir, "scanner")
        if (!scannerDir.exists()) {
            scannerDir.mkdirs()
        }
        val imageFile = File(scannerDir, "scan_${System.currentTimeMillis()}.jpg")
        FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            imageFile
        )
    } catch (_: Exception) {
        null
    }
}

private fun sharePlainText(
    context: Context,
    text: String,
    subject: String,
    onNotify: (String) -> Unit
) {
    try {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, "اشتراک‌گذاری"))
    } catch (_: Exception) {
        onNotify("امکان اشتراک‌گذاری وجود ندارد")
    }
}
