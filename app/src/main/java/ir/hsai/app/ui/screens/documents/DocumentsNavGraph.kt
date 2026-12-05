package ir.hsai.app.ui.screens.documents

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import ir.hsai.app.AppContainer
import ir.hsai.app.DocumentItem
import ir.hsai.app.ui.components.ActionTile
import ir.hsai.app.ui.components.ConfirmDialog
import ir.hsai.app.ui.components.ErrorRetryCard
import ir.hsai.app.ui.components.GlassCard
import ir.hsai.app.ui.components.GoldButton
import ir.hsai.app.ui.components.InfoBanner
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
import ir.hsai.app.ui.theme.Ink2
import ir.hsai.app.ui.theme.TextMain
import ir.hsai.app.ui.theme.TextMuted
import ir.hsai.app.ui.theme.WarningBg
import kotlinx.coroutines.launch

class DocumentsViewModel : ViewModel() {
    var docs by mutableStateOf<List<DocumentItem>>(emptyList())
    var loading by mutableStateOf(true)
    var error by mutableStateOf<String?>(null)
}

class NewDocumentViewModel(
    savedStateHandle: SavedStateHandle
) : ViewModel() {
    val docTypeArg: String? = savedStateHandle.get<String>("docType")
}

class DocumentDetailViewModel(
    savedStateHandle: SavedStateHandle
) : ViewModel() {
    val docIdArg: String? = savedStateHandle.get<String>("docId")
}

fun NavGraphBuilder.documentsNavGraph(
    navActions: AppNavigationActions,
    container: AppContainer,
    onNotify: (String) -> Unit
) {
    composable(Routes.DOCUMENTS) {
        DocumentsRouteScreen(
            container = container,
            navActions = navActions,
            onNotify = onNotify
        )
    }

    composable(
        route = Routes.NEW_DOC_PATTERN,
        arguments = listOf(
            navArgument("docType") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            }
        )
    ) { backStackEntry ->
        val vm: NewDocumentViewModel = viewModel()
        val initialType = vm.docTypeArg ?: backStackEntry.arguments?.getString("docType")
        NewDocumentRouteScreen(
            initialDocType = initialType,
            container = container,
            navActions = navActions,
            onNotify = onNotify
        )
    }

    composable(
        route = Routes.DOC_DETAIL_PATTERN,
        arguments = listOf(
            navArgument("docId") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            }
        )
    ) { backStackEntry ->
        val vm: DocumentDetailViewModel = viewModel()
        val docIdArg = vm.docIdArg ?: backStackEntry.arguments?.getString("docId")
        DocumentDetailRouteScreen(
            docIdArg = docIdArg,
            container = container,
            onNotify = onNotify
        )
    }
}

@Composable
private fun DocumentsRouteScreen(
    container: AppContainer,
    navActions: AppNavigationActions,
    onNotify: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val vm: DocumentsViewModel = viewModel()
    val isLoggedIn by container.appState.isLoggedIn.collectAsState()
    val refreshEpoch by container.appState.documentsRefreshEpoch.collectAsState()

    var reloadNonce by remember { mutableIntStateOf(0) }
    var docToDelete by remember { mutableStateOf<DocumentItem?>(null) }
    var deletingId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(isLoggedIn, refreshEpoch, reloadNonce) {
        if (!isLoggedIn) {
            vm.loading = false
            vm.docs = emptyList()
            vm.error = null
            return@LaunchedEffect
        }
        vm.loading = true
        vm.error = null
        val res = container.apiClient.fetchDocuments()
        if (res.ok && res.data != null) {
            vm.docs = res.data
            vm.error = null
        } else {
            vm.error = res.error ?: "خطا در دریافت فهرست اسناد"
        }
        vm.loading = false
    }

    docToDelete?.let { pendingDelete ->
        ConfirmDialog(
            title = "حذف سند",
            message = "آیا از حذف «${pendingDelete.title}» مطمئن هستید؟ این عملیات قابل بازگشت نیست.",
            confirmLabel = "حذف",
            dismissLabel = "انصراف",
            isDestructive = true,
            onConfirm = {
                docToDelete = null
                deletingId = pendingDelete.id
                scope.launch {
                    val res = container.apiClient.deleteDocument(pendingDelete.id)
                    deletingId = null
                    if (res.ok) {
                        if (container.appState.selectedDoc.value?.id == pendingDelete.id) {
                            container.appState.selectedDoc.value = null
                        }
                        container.appState.bumpDocumentsRefresh()
                        onNotify("سند حذف شد")
                    } else {
                        onNotify(res.error ?: "خطا در حذف سند")
                    }
                }
            },
            onDismiss = { docToDelete = null }
        )
    }

    ScreenColumn {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                ScreenHeading(
                    eyebrow = "پیش‌نویس‌های شما",
                    title = "اوراق و اسناد",
                    description = "متن‌ها را ویرایش کنید و خروجی فایل Word دریافت نمایید."
                )
            }
            if (isLoggedIn) {
                IconButton(
                    onClick = { reloadNonce++ },
                    enabled = !vm.loading
                ) {
                    Icon(Icons.Outlined.Refresh, contentDescription = "به‌روزرسانی فهرست اسناد", tint = GoldSoft)
                }
            }
            IconButton(onClick = { navActions.toNewDoc() }) {
                Icon(Icons.Outlined.Add, contentDescription = "سند جدید", tint = GoldSoft)
            }
        }
        if (!isLoggedIn) {
            GlassCard {
                InfoBanner("برای مشاهده، تنظیم و ذخیره اسناد حقوقی وارد حساب کاربری خود شوید.")
                GoldButton(
                    text = "ورود به حساب کاربری",
                    modifier = Modifier.fillMaxWidth()
                ) { navActions.toLogin() }
            }
        } else if (vm.loading) {
            SkeletonListPlaceholder(count = 3)
        } else if (vm.error != null) {
            ErrorRetryCard(message = vm.error!!) { reloadNonce++ }
        } else if (vm.docs.isEmpty()) {
            InfoBanner("هنوز سندی نساخته‌اید. از گزینه‌های زیر سند تازه بسازید.")
        } else {
            GlassCard {
                vm.docs.forEachIndexed { index, doc ->
                    DocumentRowItem(
                        doc = doc,
                        deleting = deletingId == doc.id,
                        onOpen = {
                            container.appState.selectedDoc.value = doc
                            navActions.toDocDetail(doc.id)
                        },
                        onDelete = { docToDelete = doc }
                    )
                    if (index < vm.docs.lastIndex) {
                        HorizontalDivider(color = CardBorderSubtle)
                    }
                }
            }
        }

        SectionTitle("ساخت سند تازه")
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ActionTile(
                icon = Icons.Outlined.Description,
                title = "دادخواست",
                description = "ساختارمند و مستند",
                onClick = { navActions.toNewDoc("دادخواست") },
                modifier = Modifier.weight(1f)
            )
            ActionTile(
                icon = Icons.Outlined.Description,
                title = "اظهارنامه",
                description = "مطالبه یا اخطار رسمی",
                onClick = { navActions.toNewDoc("اظهارنامه") },
                modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ActionTile(
                icon = Icons.Outlined.Description,
                title = "شکواییه",
                description = "طرح شکایت کیفری",
                onClick = { navActions.toNewDoc("شکواییه") },
                modifier = Modifier.weight(1f)
            )
            ActionTile(
                icon = Icons.Outlined.FolderOpen,
                title = "قرارداد",
                description = "پیش‌نویس قابل ویرایش",
                onClick = { navActions.toNewDoc("قرارداد") },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun DocumentRowItem(
    doc: DocumentItem,
    deleting: Boolean,
    onOpen: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onOpen)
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
                    imageVector = Icons.Outlined.Description,
                    contentDescription = null,
                    tint = GoldSoft,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = doc.title,
                color = TextMain,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SmallBadge(text = doc.docType)
                if (doc.updatedAt.isNotBlank()) {
                    Text(
                        text = toPersianDigits(doc.updatedAt),
                        color = TextMuted,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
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
                    contentDescription = "حذف سند",
                    tint = Danger
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NewDocumentRouteScreen(
    initialDocType: String?,
    container: AppContainer,
    navActions: AppNavigationActions,
    onNotify: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val isLoggedIn by container.appState.isLoggedIn.collectAsState()
    val appConfig by container.appState.appConfig.collectAsState()
    val docTypes = appConfig.documentTypes
    val resolvedInitial = initialDocType?.takeIf { it.isNotBlank() }
        ?: docTypes.firstOrNull()
        ?: "دادخواست"

    var type by rememberSaveable { mutableStateOf(resolvedInitial) }
    var subject by rememberSaveable { mutableStateOf("") }
    var detail by rememberSaveable { mutableStateOf("") }
    var counterparty by rememberSaveable { mutableStateOf("") }
    var subjectError by rememberSaveable { mutableStateOf<String?>(null) }
    var detailError by rememberSaveable { mutableStateOf<String?>(null) }
    var submitting by remember { mutableStateOf(false) }

    val chipOptions = remember(docTypes, resolvedInitial) {
        (listOf(resolvedInitial) + docTypes).distinct()
    }

    ScreenColumn {
        ScreenHeading(
            eyebrow = "تنظیم سند قضایی",
            title = "چه برگه‌ای لازم دارید؟",
            description = "اطلاعات را وارد کنید؛ متن پیش‌نویس توسط هوش مصنوعی تولید می‌شود."
        )
        if (!isLoggedIn) {
            GlassCard {
                InfoBanner("برای ساخت و ذخیره سند جدید وارد حساب کاربری خود شوید.")
                GoldButton(
                    text = "ورود به حساب کاربری",
                    modifier = Modifier.fillMaxWidth()
                ) { navActions.toLogin() }
            }
            return@ScreenColumn
        }

        Text(
            text = "نوع برگه",
            color = GoldSoft,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            chipOptions.forEach { label ->
                SmallBadge(label, gold = type == label) { type = label }
            }
        }
        SimpleField(
            value = subject,
            onValueChange = {
                subject = it
                if (subjectError != null) subjectError = null
            },
            placeholder = "مثلاً مطالبه وجه / استرداد ودیعه",
            label = "موضوع یا خواسته",
            isError = subjectError != null,
            supportingText = subjectError,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
        )
        SimpleField(
            value = detail,
            onValueChange = {
                detail = it
                if (detailError != null) detailError = null
            },
            placeholder = "موضوع را با زبان خودتان توضیح دهید…",
            label = "شرح کوتاه اتفاق",
            isError = detailError != null,
            supportingText = detailError,
            multiLine = true
        )
        SimpleField(
            value = counterparty,
            onValueChange = { counterparty = it },
            placeholder = "نام و نام خانوادگی خوانده / طرف قرارداد",
            label = "نام طرف مقابل (اختیاری)",
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done)
        )
        GoldButton(
            text = if (submitting) "در حال ساخت..." else "ساخت پیش‌نویس",
            icon = Icons.Outlined.Description,
            loading = submitting,
            enabled = !submitting,
            modifier = Modifier.fillMaxWidth()
        ) {
            val trimmedSubject = subject.trim()
            val trimmedDetail = detail.trim()
            var hasError = false
            if (trimmedSubject.isBlank()) {
                subjectError = "لطفاً موضوع یا خواسته را وارد کنید."
                hasError = true
            }
            if (trimmedDetail.length < 10) {
                detailError = "لطفاً شرح اتفاق را با جزئیات بیشتری وارد کنید (حداقل ۱۰ کاراکتر)."
                hasError = true
            }
            if (hasError) return@GoldButton

            submitting = true
            scope.launch {
                val res = container.apiClient.createDocument(type, trimmedSubject, trimmedDetail, counterparty)
                submitting = false
                if (res.ok && res.data != null) {
                    container.appState.selectedDoc.value = res.data
                    container.appState.bumpDocumentsRefresh()
                    onNotify("پیش‌نویس سند ساخته شد")
                    navActions.toDocDetail(docId = res.data.id, popNewDoc = true)
                } else {
                    onNotify(res.error ?: "خطا در ساخت سند")
                }
            }
        }
    }
}

@Composable
private fun DocumentDetailRouteScreen(
    docIdArg: String?,
    container: AppContainer,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val selectedDoc by container.appState.selectedDoc.collectAsState()

    var resolvedDoc by remember { mutableStateOf<DocumentItem?>(null) }
    var loadingDoc by remember { mutableStateOf(false) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var reloadNonce by remember { mutableIntStateOf(0) }

    LaunchedEffect(selectedDoc, docIdArg, reloadNonce) {
        val current = selectedDoc
        val targetId = docIdArg?.trim().orEmpty()
        if (current != null && (targetId.isEmpty() || current.id == targetId)) {
            resolvedDoc = current
            loadingDoc = false
            loadError = null
            return@LaunchedEffect
        }
        if (targetId.isEmpty()) {
            resolvedDoc = current
            loadingDoc = false
            loadError = null
            return@LaunchedEffect
        }
        loadingDoc = true
        loadError = null
        val res = container.apiClient.fetchDocuments()
        loadingDoc = false
        if (res.ok && res.data != null) {
            val found = res.data.firstOrNull { it.id == targetId }
            if (found != null) {
                resolvedDoc = found
                container.appState.selectedDoc.value = found
                loadError = null
            } else {
                resolvedDoc = null
                loadError = "سند درخواستی یافت نشد."
            }
        } else {
            loadError = res.error ?: "خطا در بارگذاری جزئیات سند"
        }
    }

    val doc = resolvedDoc
    if (loadingDoc) {
        ScreenColumn { SkeletonListPlaceholder(count = 3) }
        return
    }
    if (loadError != null) {
        ScreenColumn {
            ErrorRetryCard(message = loadError!!) { reloadNonce++ }
        }
        return
    }
    if (doc == null) {
        ScreenColumn { InfoBanner("سندی انتخاب نشده است.") }
        return
    }

    var content by rememberSaveable(doc.id) { mutableStateOf(doc.content) }
    var saving by remember { mutableStateOf(false) }
    var downloading by remember { mutableStateOf(false) }

    ScreenColumn {
        ScreenHeading(eyebrow = "پیش‌نویس سند", title = doc.title)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SmallBadge(doc.docType, gold = true)
            SmallBadge("Word / A4")
        }
        GlassCard {
            OutlinedTextField(
                value = content,
                onValueChange = { content = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 310.dp),
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    color = TextMain,
                    textDirection = TextDirection.Content
                ),
                shape = RoundedCornerShape(13.dp),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Ink2,
                    unfocusedContainerColor = Ink2,
                    focusedIndicatorColor = Gold,
                    unfocusedIndicatorColor = CardBorder,
                    cursorColor = Gold
                )
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GoldButton(
                text = if (saving) "در حال ذخیره..." else "ذخیره تغییرات",
                loading = saving,
                enabled = !saving && !downloading,
                modifier = Modifier.weight(1f)
            ) {
                saving = true
                scope.launch {
                    val res = container.apiClient.updateDocument(doc.id, content)
                    saving = false
                    if (res.ok) {
                        val updated = doc.copy(content = content)
                        resolvedDoc = updated
                        container.appState.selectedDoc.value = updated
                        container.appState.bumpDocumentsRefresh()
                        onNotify("تغییرات ذخیره شد")
                    } else {
                        onNotify(res.error ?: "خطا در ذخیره سند")
                    }
                }
            }
            OutlinedButton(
                onClick = {
                    if (downloading) return@OutlinedButton
                    downloading = true
                    scope.launch {
                        val res = container.documentDownloader.downloadDocumentDocx(
                            context = context,
                            documentId = doc.id,
                            title = doc.title
                        )
                        downloading = false
                        if (res.ok && res.data != null) {
                            try {
                                val intent = container.documentDownloader.createViewOrShareIntent(context, res.data)
                                context.startActivity(intent)
                            } catch (_: Exception) {
                                onNotify("فایل ذخیره شد اما برنامه‌ای برای باز کردن آن یافت نشد")
                            }
                        } else {
                            onNotify(res.error ?: "خطا در دریافت فایل Word")
                        }
                    }
                },
                enabled = !downloading && !saving,
                modifier = Modifier.heightIn(min = 48.dp),
                shape = RoundedCornerShape(13.dp),
                border = BorderStroke(1.dp, CardBorder)
            ) {
                if (downloading) {
                    CircularProgressIndicator(
                        color = GoldSoft,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                } else {
                    Icon(
                        imageVector = Icons.Outlined.Download,
                        contentDescription = null,
                        tint = GoldSoft,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    text = if (downloading) "در حال دریافت..." else "دریافت فایل Word",
                    style = MaterialTheme.typography.labelLarge,
                    color = GoldSoft
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = {
                    clipboard.setText(AnnotatedString(content))
                    onNotify("متن سند کپی شد")
                },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp),
                shape = RoundedCornerShape(13.dp),
                border = BorderStroke(1.dp, CardBorder)
            ) {
                Icon(Icons.Outlined.ContentCopy, contentDescription = null, tint = GoldSoft, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("کپی متن", style = MaterialTheme.typography.labelLarge, color = GoldSoft)
            }
            OutlinedButton(
                onClick = { shareDocumentText(context, doc.title, content, onNotify) },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp),
                shape = RoundedCornerShape(13.dp),
                border = BorderStroke(1.dp, CardBorder)
            ) {
                Icon(Icons.Outlined.Share, contentDescription = null, tint = GoldSoft, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("اشتراک‌گذاری متن", style = MaterialTheme.typography.labelLarge, color = GoldSoft)
            }
        }
        Text(
            text = "پیش‌نویس خودکار به سامانه عدل‌ایران ارسال نمی‌شود.",
            color = TextMuted,
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

private fun shareDocumentText(
    context: Context,
    title: String,
    content: String,
    onNotify: (String) -> Unit
) {
    try {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, "$title\n\n$content")
        }
        context.startActivity(Intent.createChooser(intent, "اشتراک‌گذاری سند"))
    } catch (_: Exception) {
        onNotify("امکان اشتراک‌گذاری وجود ندارد")
    }
}
