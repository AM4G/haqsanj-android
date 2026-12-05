package ir.hsai.app.ui.screens.chat

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MicNone
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.StopCircle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import ir.hsai.app.AppContainer
import ir.hsai.app.CitationItem
import ir.hsai.app.ConsultationItem
import ir.hsai.app.LawItem
import ir.hsai.app.R
import ir.hsai.app.ui.components.ConfirmDialog
import ir.hsai.app.ui.components.ErrorRetryCard
import ir.hsai.app.ui.components.GlassCard
import ir.hsai.app.ui.components.GoldButton
import ir.hsai.app.ui.components.InfoBanner
import ir.hsai.app.ui.components.MarkdownText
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
import ir.hsai.app.ui.theme.DangerBg
import ir.hsai.app.ui.theme.DangerSolid
import ir.hsai.app.ui.theme.Gold
import ir.hsai.app.ui.theme.GoldSoft
import ir.hsai.app.ui.theme.Ink
import ir.hsai.app.ui.theme.Panel
import ir.hsai.app.ui.theme.Panel2
import ir.hsai.app.ui.theme.Success
import ir.hsai.app.ui.theme.SuccessBg
import ir.hsai.app.ui.theme.TextMain
import ir.hsai.app.ui.theme.TextMuted
import ir.hsai.app.ui.theme.WarningBg
import kotlinx.coroutines.delay

fun NavGraphBuilder.chatNavGraph(
    navActions: AppNavigationActions,
    container: AppContainer,
    onNotify: (String) -> Unit
) {
    composable(
        route = Routes.CHAT_PATTERN,
        arguments = listOf(
            navArgument("consultationId") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            },
            navArgument("prompt") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            }
        )
    ) { backStackEntry ->
        val consultationIdArg = backStackEntry.arguments?.getString("consultationId")
        val promptArg = backStackEntry.arguments?.getString("prompt")
        val viewModel: ChatViewModel = viewModel(factory = ChatViewModel.factory(container))
        ChatRouteScreen(
            consultationIdArg = consultationIdArg,
            promptArg = promptArg,
            viewModel = viewModel,
            container = container,
            navActions = navActions,
            onNotify = onNotify
        )
    }

    composable(Routes.CONVERSATIONS) {
        val viewModel: ConversationsViewModel = viewModel(factory = ConversationsViewModel.factory(container))
        ConversationsRouteScreen(
            viewModel = viewModel,
            navActions = navActions,
            onNotify = onNotify
        )
    }
}

@Composable
private fun ChatRouteScreen(
    consultationIdArg: String?,
    promptArg: String?,
    viewModel: ChatViewModel,
    container: AppContainer,
    navActions: AppNavigationActions,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val uiState by viewModel.uiState.collectAsState()
    val listState = rememberLazyListState()

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                viewModel.appendSpeechResult(spoken)
            }
        }
    }

    LaunchedEffect(consultationIdArg, promptArg) {
        viewModel.initializeArgs(consultationIdArg, promptArg)
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is ChatEvent.Notify -> onNotify(event.message)
            }
        }
    }

    LaunchedEffect(uiState.messages.size) {
        val total = listState.layoutInfo.totalItemsCount
        if (uiState.messages.isNotEmpty() && total > 0) {
            listState.animateScrollToItem((total - 1).coerceAtLeast(0))
        }
    }

    LaunchedEffect(uiState.isStreaming) {
        while (uiState.isStreaming) {
            delay(150L)
            val total = listState.layoutInfo.totalItemsCount
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            if (total > 0 && lastVisible >= total - 2) {
                listState.scrollToItem((total - 1).coerceAtLeast(0))
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .padding(horizontal = 14.dp)
        ) {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                state = listState,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(top = 12.dp, bottom = 12.dp)
            ) {
                if (uiState.messages.isEmpty() && !uiState.loadingHistory && uiState.historyError == null) {
                    item(key = "hero") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Image(
                                painter = painterResource(R.drawable.hsai_logo),
                                contentDescription = "لوگوی حق‌سنج",
                                modifier = Modifier.size(64.dp)
                            )
                            Text(
                                text = "سلام، چطور کمکتان کنم؟",
                                color = TextMain,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "موضوع را به زبان خودتان بگویید؛ پاسخ همراه با مواد قانونی و قدم بعدی خواهد بود.",
                                color = TextMuted,
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                    if (!uiState.isLoggedIn) {
                        item(key = "login_banner") {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = WarningBg,
                                border = BorderStroke(1.dp, Gold.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { navActions.toLogin() }
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Lock,
                                        contentDescription = null,
                                        tint = GoldSoft,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "برای ارسال پیام نامحدود و ذخیره گفتگوها، وارد حساب کاربری شوید.",
                                        color = GoldSoft,
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "ورود",
                                        color = TextMain,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                    item(key = "starter_chips") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("پس گرفتن پول پیش", "معنی ابلاغیه ثنا", "تنظیم اظهارنامه").forEach { chip ->
                                Surface(
                                    shape = CircleShape,
                                    color = Panel,
                                    border = BorderStroke(1.dp, CardBorder),
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clip(CircleShape)
                                        .clickable(enabled = !uiState.isStreaming) {
                                            viewModel.sendChat(chip)
                                        }
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = chip,
                                            color = TextMain,
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (uiState.loadingHistory) {
                    item(key = "loading_history") {
                        SkeletonListPlaceholder(count = 3)
                    }
                }

                if (uiState.historyError != null && uiState.messages.isEmpty()) {
                    item(key = "history_error") {
                        ErrorRetryCard(
                            message = uiState.historyError!!,
                            onRetry = viewModel::retryLoadHistory
                        )
                    }
                }

                items(
                    items = uiState.messages,
                    key = { it.id }
                ) { uiMsg ->
                    val isBubbleStreaming = uiState.isStreaming &&
                        !uiMsg.message.fromUser &&
                        uiState.messages.lastOrNull()?.id == uiMsg.id

                    ChatBubble(
                        uiMessage = uiMsg,
                        isStreaming = isBubbleStreaming,
                        onLoginClick = { navActions.toLogin() },
                        onCopyClick = { text ->
                            clipboard.setText(AnnotatedString(text))
                            onNotify("متن پاسخ کپی شد")
                        },
                        onShareClick = { text ->
                            try {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, text)
                                }
                                context.startActivity(
                                    Intent.createChooser(sendIntent, "اشتراک‌گذاری پاسخ حقوقی")
                                )
                            } catch (_: Exception) {
                                onNotify("امکان اشتراک‌گذاری روی این دستگاه وجود ندارد")
                            }
                        },
                        onRetryClick = { viewModel.retryLastMessage(uiMsg.id) },
                        onCitationClick = { cite ->
                            val query = listOf(cite.articleNumber, cite.lawName)
                                .filter { it.isNotBlank() }
                                .joinToString(" ")
                                .ifBlank { cite.title }
                            if (!cite.officialText.isNullOrBlank()) {
                                container.appState.selectedLaw.value = LawItem(
                                    id = cite.id.orEmpty(),
                                    lawName = cite.lawName.ifBlank { cite.title },
                                    sourceType = "statute",
                                    category = "",
                                    chapter = "",
                                    articleNumber = cite.articleNumber,
                                    title = cite.title,
                                    officialText = cite.officialText,
                                    summary = cite.summary.orEmpty()
                                )
                            } else {
                                container.appState.selectedLaw.value = null
                            }
                            navActions.toArticle(query = query.ifBlank { null })
                        }
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Panel2.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, CardBorder),
                shadowElevation = 10.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(onClick = { navActions.toScanner() }) {
                        Icon(
                            imageVector = Icons.Outlined.AttachFile,
                            contentDescription = "تحلیل تصویر",
                            tint = TextMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                putExtra(
                                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                                )
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "fa-IR")
                                putExtra(RecognizerIntent.EXTRA_PROMPT, "پرسش حقوقی خود را بیان کنید")
                            }
                            try {
                                speechLauncher.launch(intent)
                            } catch (_: ActivityNotFoundException) {
                                onNotify("تشخیص گفتار روی این دستگاه در دسترس نیست")
                            } catch (_: Exception) {
                                onNotify("تشخیص گفتار روی این دستگاه در دسترس نیست")
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MicNone,
                            contentDescription = "ورودی صوتی",
                            tint = TextMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    OutlinedTextField(
                        value = uiState.draftInput,
                        onValueChange = viewModel::onDraftChange,
                        placeholder = {
                            Text(
                                text = "سؤال حقوقی‌تان را بنویسید…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextMuted
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp, max = 120.dp),
                        shape = RoundedCornerShape(13.dp),
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = TextMain,
                            textDirection = TextDirection.Content
                        ),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            cursorColor = Gold
                        ),
                        maxLines = 4
                    )

                    if (uiState.isStreaming) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = DangerSolid,
                            modifier = Modifier
                                .defaultMinSize(minHeight = 44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { viewModel.stopStreaming() }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.StopCircle,
                                    contentDescription = "توقف پاسخ",
                                    tint = TextMain,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "توقف",
                                    color = TextMain,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    } else {
                        IconButton(
                            onClick = {
                                val textToSend = uiState.draftInput
                                if (textToSend.isNotBlank()) {
                                    viewModel.onDraftChange("")
                                    viewModel.sendChat(textToSend)
                                }
                            },
                            enabled = uiState.draftInput.isNotBlank()
                        ) {
                            Surface(
                                shape = RoundedCornerShape(11.dp),
                                color = if (uiState.draftInput.isNotBlank()) Gold else Gold.copy(alpha = 0.35f),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.Send,
                                        contentDescription = "ارسال",
                                        tint = Ink,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Text(
                text = "پاسخ هوشمند جایگزین بررسی وکیل در پرونده‌های حساس نیست.",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                textAlign = TextAlign.Center,
                color = TextMuted,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChatBubble(
    uiMessage: ChatUiMessage,
    isStreaming: Boolean,
    onLoginClick: () -> Unit,
    onCopyClick: (String) -> Unit,
    onShareClick: (String) -> Unit,
    onRetryClick: () -> Unit,
    onCitationClick: (CitationItem) -> Unit
) {
    val message = uiMessage.message
    val bgColor = when {
        message.fromUser -> WarningBg
        message.isError -> DangerBg
        else -> Panel
    }
    val borderColor = when {
        message.fromUser -> Gold.copy(alpha = 0.25f)
        message.isError -> DangerSolid.copy(alpha = 0.4f)
        else -> CardBorder
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.fromUser) Arrangement.Start else Arrangement.End
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.92f),
            shape = RoundedCornerShape(16.dp),
            color = bgColor,
            border = BorderStroke(1.dp, borderColor)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (message.fromUser) "شما" else "دستیار حق‌سنج",
                    color = when {
                        message.fromUser -> GoldSoft
                        message.isError -> Danger
                        else -> Success
                    },
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                if (!message.stage.isNullOrBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(
                            color = GoldSoft,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = message.stage,
                            color = GoldSoft,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
                if (message.text.isNotEmpty()) {
                    MarkdownText(
                        markdown = message.text,
                        color = TextMain
                    )
                }
                if (message.requiresAuth) {
                    GoldButton(
                        text = "ورود به حساب کاربری",
                        icon = Icons.Outlined.Lock,
                        onClick = onLoginClick
                    )
                }

                val citationList = if (message.structuredCitations.isNotEmpty()) {
                    message.structuredCitations
                } else {
                    message.citations.map { CitationItem(title = it) }
                }
                if (citationList.isNotEmpty()) {
                    HorizontalDivider(color = CardBorderSubtle)
                    Text(
                        text = "استنادهای قانونی:",
                        color = Success,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        citationList.forEach { cite ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = SuccessBg,
                                border = BorderStroke(1.dp, Success.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onCitationClick(cite) }
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    Text(
                                        text = cite.displayLabel(),
                                        color = Success,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }

                if (!message.fromUser && !isStreaming && (message.text.isNotBlank() || uiMessage.canRetry || message.isError)) {
                    HorizontalDivider(color = CardBorderSubtle)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (message.text.isNotBlank()) {
                            IconButton(
                                onClick = { onCopyClick(message.text) },
                                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ContentCopy,
                                    contentDescription = "کپی متن پاسخ",
                                    tint = GoldSoft,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = { onShareClick(message.text) },
                                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Share,
                                    contentDescription = "اشتراک‌گذاری پاسخ",
                                    tint = GoldSoft,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        if (uiMessage.canRetry || message.isError) {
                            OutlinedButton(
                                onClick = onRetryClick,
                                modifier = Modifier.heightIn(min = 48.dp),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, Danger.copy(alpha = 0.45f))
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Refresh,
                                    contentDescription = null,
                                    tint = TextMain,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "تلاش مجدد",
                                    color = TextMain,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ConversationsRouteScreen(
    viewModel: ConversationsViewModel,
    navActions: AppNavigationActions,
    onNotify: (String) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is ConversationsEvent.Notify -> onNotify(event.message)
                is ConversationsEvent.OpenChat -> navActions.toChat(consultationId = event.consultationId)
            }
        }
    }

    val pendingDelete = uiState.pendingDeleteItem
    if (pendingDelete != null) {
        ConfirmDialog(
            title = "حذف گفتگو",
            message = "آیا از حذف گفتگوی «${pendingDelete.title}» مطمئن هستید؟",
            confirmLabel = "حذف",
            dismissLabel = "انصراف",
            isDestructive = true,
            onConfirm = viewModel::confirmDelete,
            onDismiss = viewModel::dismissDelete
        )
    }

    PullToRefreshBox(
        isRefreshing = uiState.isRefreshing,
        onRefresh = { viewModel.refresh(isPullToRefresh = true) },
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .imePadding()
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        ScreenHeading(
                            eyebrow = "میز کار شما",
                            title = "گفتگوها و پرونده‌ها",
                            description = "سابقه پرسش‌ها و پاسخ‌های ذخیره‌شده در حساب شما."
                        )
                    }
                    if (uiState.isLoggedIn) {
                        IconButton(
                            onClick = { viewModel.refresh(isPullToRefresh = true) },
                            enabled = !uiState.isLoading && !uiState.isRefreshing
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = "به‌روزرسانی گفتگوها",
                                tint = GoldSoft
                            )
                        }
                    }
                }

                SimpleField(
                    value = uiState.query,
                    onValueChange = viewModel::onQueryChange,
                    placeholder = "جست‌وجو در عنوان یا دسته‌بندی…",
                    leadingIcon = {
                        Icon(Icons.Outlined.Search, contentDescription = null, tint = TextMuted)
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search)
                )

                if (!uiState.isLoggedIn) {
                    InfoBanner("برای مشاهده سابقه گفتگوهای خود ابتدا وارد حساب کاربری شوید.")
                    GoldButton(
                        text = "ورود به حساب",
                        modifier = Modifier.fillMaxWidth()
                    ) { navActions.toLogin() }
                } else if (uiState.isLoading) {
                    SkeletonListPlaceholder(count = 4)
                } else if (uiState.error != null && uiState.items.isEmpty()) {
                    ErrorRetryCard(message = uiState.error!!) {
                        viewModel.refresh(isPullToRefresh = false)
                    }
                } else {
                    if (uiState.error != null) {
                        ErrorRetryCard(message = uiState.error!!) {
                            viewModel.refresh(isPullToRefresh = true)
                        }
                    }
                    val filtered = uiState.filteredItems
                    if (filtered.isEmpty()) {
                        val emptyMsg = if (uiState.query.isNotBlank()) {
                            "گفتگویی مطابق عبارت جست‌وجو یافت نشد."
                        } else {
                            "هنوز گفتگویی ثبت نشده است. اولین پرسش حقوقی خود را شروع کنید."
                        }
                        InfoBanner(emptyMsg)
                    } else {
                        GlassCard {
                            filtered.forEachIndexed { index, item ->
                                ConversationRow(
                                    item = item,
                                    isOpening = uiState.openingId == item.id,
                                    isDeleting = uiState.deletingId == item.id,
                                    onOpen = { viewModel.openConversation(item) },
                                    onDelete = { viewModel.requestDelete(item) }
                                )
                                if (index < filtered.lastIndex) {
                                    HorizontalDivider(color = CardBorderSubtle)
                                }
                            }
                        }
                    }
                }

                GoldButton(
                    text = "گفتگوی تازه",
                    icon = Icons.Outlined.Add,
                    modifier = Modifier.fillMaxWidth()
                ) { navActions.toNewChat() }
            }
        }
    }
}

@Composable
private fun ConversationRow(
    item: ConsultationItem,
    isOpening: Boolean,
    isDeleting: Boolean,
    onOpen: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = !isOpening && !isDeleting, onClick = onOpen)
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
                if (isOpening) {
                    CircularProgressIndicator(
                        color = GoldSoft,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Outlined.ChatBubbleOutline,
                        contentDescription = null,
                        tint = GoldSoft,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = item.title,
                color = TextMain,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${toPersianDigits(item.updatedAt)} · ${toPersianDigits(item.messageCount)} پیام",
                color = TextMuted,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (item.category.isNotBlank()) {
            SmallBadge(text = item.category)
        }
        IconButton(
            onClick = onDelete,
            enabled = !isOpening && !isDeleting,
            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
        ) {
            if (isDeleting) {
                CircularProgressIndicator(
                    color = Danger,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp)
                )
            } else {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = "حذف گفتگو",
                    tint = TextMuted,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
