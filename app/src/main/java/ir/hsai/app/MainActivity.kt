package ir.hsai.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Base64
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.MicNone
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Send
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.NumberFormat
import java.util.Locale

private val Ink = Color(0xFF07141E)
private val Ink2 = Color(0xFF0A1924)
private val Panel = Color(0xFF0D1C28)
private val Panel2 = Color(0xFF102330)
private val Gold = Color(0xFFCE9F58)
private val GoldLight = Color(0xFFE3C384)
private val Muted = Color(0xFF9AAAB3)
private val Border = Color(0x1FFFFFFF)
private val Green = Color(0xFF0F7A62)
private val Vazir = FontFamily(Font(R.font.vazirmatn_variable, FontWeight.Normal))

private data class GuideItem(
    val title: String,
    val meta: String,
    val summary: String,
    val steps: String
)

private val AllGuides = listOf(
    GuideItem(
        "محاسبه مهریه به نرخ روز ۱۴۰۵ و سقف ۱۱۰ سکه",
        "خانواده و ارث · ۴ دقیقه",
        "مهریه عندالمطالبه به محض عقد به مالکیت زوجه درمی‌آید. برای وصول آن می‌توان از طریق اجرای ثبت یا دادگاه خانواده اقدام کرد.",
        "۱. مدارک عقدنامه و شناسنامه را آماده کنید.\n۲. از طریق دفترخانه ازدواج یا سامانه ثنا درخواست صدور اجرائیه ثبت کنید.\n۳. برای مازاد بر ۱۱۰ سکه، ملائت و توان مالی زوج بررسی می‌شود."
    ),
    GuideItem(
        "معنی ابلاغیه ثنا و مهلت اعتراض",
        "دادگاه و ابلاغیه · ۳ دقیقه",
        "وقتی پیامک قضایی دریافت می‌کنید، ابتدا متن ابلاغیه را از سامانه ثنا بررسی کنید. نوع ابلاغ و تاریخ مشاهده در محاسبه مهلت اعتراض تعیین‌کننده است.",
        "۱. نوع برگه و مرجع صادرکننده را بخوانید.\n۲. تاریخ ابلاغ و مهلت ذکرشده (معمولاً ۱۰ یا ۲۰ روز) را یادداشت کنید.\n۳. در صورت نیاز از بخش تحلیل ابلاغیه در حق‌سنج کمک بگیرید."
    ),
    GuideItem(
        "شکایت از کلاهبرداری اینترنتی و فیشینگ",
        "جرایم سایبری · ۴ دقیقه",
        "در صورت برداشت غیرمجاز یا فیشینگ، سرعت عمل در مسدودسازی حساب و ثبت شکواییه اهمیت زیادی دارد.",
        "۱. بلافاصله کارت بانکی را مسدود و پرینت تراکنش دریافت کنید.\n۲. اسکرین‌شات پیامک‌ها، رسیدها و شماره حساب مقصد را نگه دارید.\n۳. از طریق دفاتر خدمات الکترونیک قضایی شکواییه ثبت کنید."
    ),
    GuideItem(
        "وصول چک برگشتی صیادی",
        "چک و بدهی · ۴ دقیقه",
        "با قانون جدید صدور چک، در صورت ثبت چک در سامانه صیاد و دریافت گواهی عدم پرداخت دارای کد رهگیری، می‌توانید مستقیماً درخواست صدور اجرائیه دهید.",
        "۱. گواهی عدم پرداخت دارای کد رهگیری از بانک بگیرید.\n۲. از طریق دفتر خدمات قضایی درخواست صدور اجرائیه چک ثبت کنید.\n۳. پس از صدور اجرائیه، استعلام و توقیف اموال انجام می‌شود."
    ),
    GuideItem(
        "آموزش نوشتن اظهارنامه رسمی",
        "اوراق قضایی · ۳ دقیقه",
        "اظهارنامه رسمی بهترین راه برای مطالبه رسمی حق یا اعلام آمادگی برای انجام تعهد پیش از طرح دعوا در دادگاه است.",
        "۱. مشخصات دقیق اظهارکننده و مخاطب را وارد کنید.\n۲. موضوع و مهلت انجام تعهد را شفاف و بدون توهین بنویسید.\n۳. از بخش اوراق و اسناد حق‌سنج پیش‌نویس آماده بسازید."
    ),
    GuideItem(
        "پس گرفتن پول پیش خانه",
        "ملک و اجاره · ۴ دقیقه",
        "طبق قانون روابط موجر و مستأجر، موجر مکلف است هم‌زمان با تخلیه و تحویل ملک، مبلغ ودیعه را به مستأجر مسترد کند.",
        "۱. پیش از پایان قرارداد، آمادگی تخلیه را با اظهارنامه رسمی اعلام کنید.\n۲. هنگام تحویل کلید، صورت‌جلسه تحویل با امضای طرفین و شهود تنظیم کنید.\n۳. در صورت استنکاف موجر، دادخواست مطالبه ودیعه ثبت کنید."
    )
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(7, 20, 30)
        window.navigationBarColor = android.graphics.Color.rgb(7, 20, 30)

        val session = SessionManager(this)
        val api = HsaiApiClient(
            tokenProvider = { session.accessToken },
            refreshTokenProvider = { session.refreshToken },
            onTokensUpdated = { access, refresh ->
                session.accessToken = access
                if (!refresh.isNullOrBlank()) session.refreshToken = refresh
            }
        )

        setContent {
            val colors = darkColorScheme(
                primary = Gold,
                onPrimary = Ink,
                secondary = Green,
                background = Ink,
                surface = Panel,
                onBackground = Color(0xFFF8F7F4),
                onSurface = Color(0xFFF8F7F4),
                outline = Border
            )
            MaterialTheme(colorScheme = colors) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    HaqSanjApp(api = api, session = session)
                }
            }
        }
    }
}

@Composable
private fun HaqSanjApp(api: HsaiApiClient, session: SessionManager) {
    val context = LocalContext.current
    val stack = remember { mutableStateListOf("chat") }
    val route = stack.last()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    var toast by remember { mutableStateOf<String?>(null) }
    var appConfig by remember { mutableStateOf(AppConfig()) }
    var isLoggedIn by remember { mutableStateOf(session.isLoggedIn) }
    var userProfile by remember { mutableStateOf(session.loadProfile()) }

    val messages = remember { mutableStateListOf<ChatMessage>() }
    var activeConsultationId by remember { mutableStateOf<String?>(null) }
    var isStreaming by remember { mutableStateOf(false) }

    var selectedLaw by remember { mutableStateOf<LawItem?>(null) }
    var selectedDoc by remember { mutableStateOf<DocumentItem?>(null) }
    var selectedGuide by remember { mutableStateOf(AllGuides.first()) }

    fun notify(message: String) {
        toast = message
        scope.launch {
            delay(2800)
            if (toast == message) toast = null
        }
    }

    fun openExternalUrl(url: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            context.startActivity(intent)
        } catch (_: Exception) {
            notify("امکان باز کردن مرورگر وجود ندارد")
        }
    }

    fun navigate(destination: String) {
        if (destination == "newchat") {
            messages.clear()
            activeConsultationId = null
            stack.clear()
            stack.add("chat")
            scope.launch { drawerState.close() }
        } else {
            if (stack.lastOrNull() != destination) stack.add(destination)
            scope.launch { drawerState.close() }
        }
    }

    fun goBack() {
        if (stack.size > 1) stack.removeAt(stack.lastIndex) else {
            stack.clear()
            stack.add("chat")
        }
    }

    fun sendChat(text: String) {
        val trimmed = text.trim()
        if (trimmed.isBlank() || isStreaming) return
        messages.add(ChatMessage(fromUser = true, text = trimmed))
        val assistantIndex = messages.size
        messages.add(ChatMessage(fromUser = false, text = "", stage = "در حال اتصال به دستیار حق‌سنج..."))
        isStreaming = true

        scope.launch {
            val acc = StringBuilder()
            var currentCitations = emptyList<String>()
            var currentStage: String? = "در حال تحلیل پرسش..."

            api.streamChat(
                message = trimmed,
                consultationId = activeConsultationId,
                onStage = { stage ->
                    currentStage = stage
                    scope.launch(Dispatchers.Main) {
                        if (assistantIndex < messages.size) {
                            messages[assistantIndex] = messages[assistantIndex].copy(stage = currentStage)
                        }
                    }
                },
                onDelta = { delta ->
                    acc.append(delta)
                    scope.launch(Dispatchers.Main) {
                        if (assistantIndex < messages.size) {
                            messages[assistantIndex] = messages[assistantIndex].copy(
                                text = acc.toString(),
                                stage = null
                            )
                        }
                    }
                },
                onCitations = { cites ->
                    currentCitations = cites
                    scope.launch(Dispatchers.Main) {
                        if (assistantIndex < messages.size) {
                            messages[assistantIndex] = messages[assistantIndex].copy(citations = currentCitations)
                        }
                    }
                },
                onConsultationId = { cid ->
                    activeConsultationId = cid
                },
                onError = { err ->
                    scope.launch(Dispatchers.Main) {
                        val needsAuth = !isLoggedIn || err.contains("وارد حساب") || err.contains("UNAUTHORIZED", ignoreCase = true)
                        if (assistantIndex < messages.size) {
                            val fallback = if (acc.isNotEmpty()) acc.toString() else err
                            messages[assistantIndex] = messages[assistantIndex].copy(
                                text = fallback,
                                stage = null,
                                isError = acc.isEmpty(),
                                requiresAuth = needsAuth
                            )
                        }
                        notify(err)
                        isStreaming = false
                    }
                },
                onDone = {
                    scope.launch(Dispatchers.Main) {
                        if (assistantIndex < messages.size) {
                            val finalText = acc.toString().ifBlank { "پاسخی دریافت نشد." }
                            messages[assistantIndex] = messages[assistantIndex].copy(
                                text = finalText,
                                citations = currentCitations,
                                stage = null
                            )
                        }
                        isStreaming = false
                    }
                }
            )
        }
    }

    LaunchedEffect(Unit) {
        val cfg = api.fetchConfig()
        if (cfg.ok && cfg.data != null) {
            appConfig = cfg.data
        }
        if (session.isLoggedIn) {
            val me = api.fetchMe()
            if (me.ok && me.data != null) {
                userProfile = me.data
                session.saveProfile(me.data)
                isLoggedIn = true
            }
        }
    }

    val authRoutes = setOf("login", "register", "forgot")
    val title = when (route) {
        "chat" -> "حق‌سنج"
        "home" -> "گفت‌وگوی حقوقی"
        "tools" -> "ابزارهای حقوقی"
        "account" -> "حساب من"
        "conversations" -> "گفتگوها و پرونده‌ها"
        "laws" -> "جست‌وجوی قانون"
        "article" -> "متن ماده قانونی"
        "scanner" -> "تحلیل ابلاغیه"
        "documents" -> "اوراق و اسناد"
        "newdoc" -> "تنظیم سند"
        "docdetail" -> "جزئیات سند"
        "deadlines" -> "مهلت‌های قانونی"
        "pricing" -> "اشتراک و تعرفه"
        "support" -> "پشتیبانی"
        "guides" -> "راهنمای شهروندی"
        "guide" -> "راهنمای حقوقی"
        "privacy" -> "حریم خصوصی"
        "login" -> "ورود به حساب"
        "register" -> "ساخت حساب"
        else -> "حق‌سنج"
    }

    BackHandler(enabled = stack.size > 1 && !drawerState.isOpen) { goBack() }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = route !in authRoutes,
        scrimColor = Color.Black.copy(alpha = 0.52f),
        drawerContent = {
            ModalDrawerSheet(
                modifier = Modifier.width(308.dp),
                drawerContainerColor = Panel,
                drawerContentColor = Color(0xFFF8F7F4)
            ) {
                AppDrawer(
                    isLoggedIn = isLoggedIn,
                    userName = userProfile.name,
                    onNavigate = ::navigate
                )
            }
        }
    ) {
        Scaffold(
            containerColor = Ink,
            contentWindowInsets = WindowInsets.statusBars,
            topBar = {
                if (route !in authRoutes) {
                    HsaTopBar(
                        route = route,
                        title = title,
                        onBack = ::goBack,
                        onNavigate = ::navigate,
                        onMenu = { scope.launch { drawerState.open() } },
                        onNewChat = {
                            messages.clear()
                            activeConsultationId = null
                            if (stack.lastOrNull() != "chat") stack.add("chat")
                        }
                    )
                }
            }
        ) { padding ->
            Box(Modifier.fillMaxSize().background(Ink).padding(padding)) {
                when (route) {
                    "home", "chat" -> ChatScreen(
                        messages = messages,
                        isStreaming = isStreaming,
                        isLoggedIn = isLoggedIn,
                        onSend = ::sendChat,
                        onNavigate = ::navigate,
                        onNotify = ::notify
                    )
                    "tools" -> ToolsScreen(::navigate)
                    "account" -> AccountScreen(
                        isLoggedIn = isLoggedIn,
                        profile = userProfile,
                        onNavigate = ::navigate,
                        onLogout = {
                            scope.launch {
                                api.logout()
                                session.clear()
                                isLoggedIn = false
                                userProfile = UserProfile()
                                notify("از حساب کاربری خارج شدید")
                            }
                        }
                    )
                    "conversations" -> ConversationsScreen(
                        api = api,
                        isLoggedIn = isLoggedIn,
                        onNavigate = ::navigate,
                        onOpenConversation = { item ->
                            scope.launch {
                                val res = api.fetchConsultationMessages(item.id)
                                if (res.ok && res.data != null) {
                                    messages.clear()
                                    messages.addAll(res.data)
                                    activeConsultationId = item.id
                                    navigate("chat")
                                } else {
                                    notify(res.error ?: "خطا در بارگذاری گفتگو")
                                }
                            }
                        }
                    )
                    "laws" -> LawSearchScreen(
                        api = api,
                        onOpenLaw = { law ->
                            selectedLaw = law
                            navigate("article")
                        }
                    )
                    "article" -> ArticleScreen(
                        law = selectedLaw,
                        onAskAboutLaw = { law ->
                            navigate("newchat")
                            sendChat("درباره ${law.articleNumber} ${law.lawName} توضیح بده")
                        }
                    )
                    "scanner" -> ScannerScreen(
                        api = api,
                        onNotify = ::notify
                    )
                    "documents" -> DocumentsScreen(
                        api = api,
                        isLoggedIn = isLoggedIn,
                        onNavigate = ::navigate,
                        onOpenDoc = { doc ->
                            selectedDoc = doc
                            navigate("docdetail")
                        }
                    )
                    "newdoc" -> NewDocumentScreen(
                        api = api,
                        docTypes = appConfig.documentTypes,
                        onNotify = ::notify,
                        onCreated = { doc ->
                            selectedDoc = doc
                            navigate("docdetail")
                        }
                    )
                    "docdetail" -> DocumentDetailScreen(
                        api = api,
                        doc = selectedDoc,
                        onNotify = ::notify,
                        onOpenUrl = ::openExternalUrl
                    )
                    "deadlines" -> DeadlinesScreen(
                        api = api,
                        isLoggedIn = isLoggedIn,
                        onNavigate = ::navigate,
                        onNotify = ::notify
                    )
                    "pricing" -> PricingScreen(
                        api = api,
                        isLoggedIn = isLoggedIn,
                        onNavigate = ::navigate,
                        onNotify = ::notify,
                        onOpenUrl = ::openExternalUrl
                    )
                    "support" -> SupportScreen(
                        api = api,
                        supportPhone = appConfig.supportPhone,
                        isLoggedIn = isLoggedIn,
                        onNotify = ::notify,
                        onNavigate = ::navigate,
                        onDial = { phone ->
                            val clean = phone.replace("۰", "0").replace("۱", "1").replace("۲", "2")
                                .replace("۳", "3").replace("۴", "4").replace("۵", "5")
                                .replace("۶", "6").replace("۷", "7").replace("۸", "8").replace("۹", "9")
                                .replace("-", "")
                            openExternalUrl("tel:$clean")
                        }
                    )
                    "guides" -> GuidesScreen(
                        onOpenGuide = { guide ->
                            selectedGuide = guide
                            navigate("guide")
                        }
                    )
                    "guide" -> GuideDetailScreen(
                        guide = selectedGuide,
                        onAskAboutGuide = { guide ->
                            navigate("newchat")
                            sendChat("درباره «${guide.title}» راهنمایی‌ام کن")
                        }
                    )
                    "privacy" -> PrivacyScreen(
                        api = api,
                        isLoggedIn = isLoggedIn,
                        onNotify = ::notify,
                        onSessionsRevoked = {
                            session.clear()
                            isLoggedIn = false
                            userProfile = UserProfile()
                        }
                    )
                    "login" -> LoginScreen(
                        api = api,
                        googleSignInEnabled = appConfig.googleSignInEnabled,
                        googleSigninUrl = "https://hsai.ir${appConfig.googleAppSigninPath}",
                        onNavigate = ::navigate,
                        onNotify = ::notify,
                        onBack = ::goBack,
                        onOpenUrl = ::openExternalUrl,
                        onLoginSuccess = { profile ->
                            userProfile = profile
                            session.saveProfile(profile)
                            isLoggedIn = true
                            notify("خوش آمدید، ${profile.name}")
                            goBack()
                        }
                    )
                    "register" -> RegisterScreen(
                        api = api,
                        onNotify = ::notify,
                        onBack = ::goBack,
                        onRegisterSuccess = { profile ->
                            userProfile = profile
                            session.saveProfile(profile)
                            isLoggedIn = true
                            notify("حساب کاربری با موفقیت ساخته شد")
                            stack.clear()
                            stack.add("chat")
                        }
                    )
                    "forgot" -> ForgotScreen(
                        onNotify = ::notify,
                        onBack = ::goBack,
                        onOpenUrl = ::openExternalUrl
                    )
                    else -> ChatScreen(
                        messages = messages,
                        isStreaming = isStreaming,
                        isLoggedIn = isLoggedIn,
                        onSend = ::sendChat,
                        onNavigate = ::navigate,
                        onNotify = ::notify
                    )
                }
                toast?.let {
                    Surface(
                        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp, start = 16.dp, end = 16.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = GoldLight,
                        shadowElevation = 8.dp
                    ) {
                        Text(it, color = Ink, fontFamily = Vazir, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun AppDrawer(isLoggedIn: Boolean, userName: String, onNavigate: (String) -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 15.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Image(painterResource(R.drawable.hsai_logo), contentDescription = "لوگوی حق‌سنج", modifier = Modifier.size(42.dp))
            Column {
                Text("حق‌سنج", color = Color(0xFFF8F7F4), fontFamily = Vazir, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                Text(if (isLoggedIn) userName.ifBlank { "کاربر حق‌سنج" } else "میز کار حقوقی شما", color = Muted, fontFamily = Vazir, fontSize = 9.sp)
            }
        }
        DrawerAction(Icons.Outlined.Add, "گفتگوی جدید") { onNavigate("newchat") }
        Text("گفتگو و پرونده", color = Muted, fontFamily = Vazir, fontWeight = FontWeight.Bold, fontSize = 9.sp, modifier = Modifier.padding(start = 9.dp, top = 12.dp, bottom = 3.dp))
        DrawerItem(Icons.Outlined.ChatBubbleOutline, "گفتگوهای من") { onNavigate("conversations") }
        DrawerItem(Icons.Outlined.CameraAlt, "تحلیل ابلاغیه و قرارداد") { onNavigate("scanner") }
        DrawerItem(Icons.Outlined.Description, "اوراق و اسناد") { onNavigate("documents") }
        Text("دانش و پیگیری", color = Muted, fontFamily = Vazir, fontWeight = FontWeight.Bold, fontSize = 9.sp, modifier = Modifier.padding(start = 9.dp, top = 12.dp, bottom = 3.dp))
        DrawerItem(Icons.Outlined.MenuBook, "جست‌وجوی قوانین") { onNavigate("laws") }
        DrawerItem(Icons.Outlined.CalendarMonth, "مهلت‌های قانونی") { onNavigate("deadlines") }
        DrawerItem(Icons.Outlined.HelpOutline, "راهنماهای شهروندی") { onNavigate("guides") }
        Text("حساب و پشتیبانی", color = Muted, fontFamily = Vazir, fontWeight = FontWeight.Bold, fontSize = 9.sp, modifier = Modifier.padding(start = 9.dp, top = 12.dp, bottom = 3.dp))
        DrawerItem(Icons.Outlined.CreditCard, "اشتراک و تعرفه") { onNavigate("pricing") }
        DrawerItem(Icons.Outlined.SupportAgent, "پشتیبانی و تیکت") { onNavigate("support") }
        DrawerItem(Icons.Outlined.PersonOutline, "پروفایل و تنظیمات") { onNavigate("account") }
        Spacer(Modifier.height(10.dp))
        InfoBanner("متصل به API رسمی hsai.ir · پاسخ‌های مستند به قانون")
    }
}

@Composable
private fun DrawerAction(icon: ImageVector, label: String, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable { onClick() },
        shape = RoundedCornerShape(15.dp),
        color = Color(0x1ACE9F58),
        border = BorderStroke(1.dp, Color(0x66CE9F58)),
        shadowElevation = 5.dp
    ) {
        Row(Modifier.padding(horizontal = 13.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            Icon(icon, contentDescription = null, tint = GoldLight, modifier = Modifier.size(18.dp))
            Text(label, color = GoldLight, fontFamily = Vazir, fontWeight = FontWeight.Bold, fontSize = 10.sp)
        }
    }
}

@Composable
private fun DrawerItem(icon: ImageVector, label: String, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable { onClick() },
        shape = RoundedCornerShape(13.dp),
        color = Color.Transparent
    ) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(icon, contentDescription = null, tint = Color(0xFFB9C6CB), modifier = Modifier.size(18.dp))
            Text(label, color = Color(0xFFE1E7E9), fontFamily = Vazir, fontSize = 10.sp, modifier = Modifier.weight(1f))
            Icon(Icons.Outlined.ChevronLeft, contentDescription = null, tint = Muted, modifier = Modifier.size(15.dp))
        }
    }
}

@Composable
private fun HsaTopBar(
    route: String,
    title: String,
    onBack: () -> Unit,
    onNavigate: (String) -> Unit,
    onMenu: () -> Unit,
    onNewChat: () -> Unit
) {
    val isChat = route == "chat" || route == "home"
    Surface(
        color = Ink.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.06f)),
        shadowElevation = 5.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(62.dp).padding(horizontal = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onMenu) {
                Icon(Icons.Outlined.Menu, contentDescription = "باز کردن منو", tint = Color(0xFFE1E7E9))
            }
            if (!isChat) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Outlined.ArrowBack, contentDescription = "بازگشت", tint = GoldLight)
                }
            }
            if (isChat) {
                Image(painterResource(R.drawable.hsai_logo), contentDescription = "لوگوی حق‌سنج", modifier = Modifier.size(33.dp), contentScale = ContentScale.Fit)
                Spacer(Modifier.width(8.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(if (isChat) "حق‌سنج" else title, color = Color(0xFFF8F7F4), fontFamily = Vazir, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text(if (isChat) "دستیار حقوقی هوشمند" else "میز کار حقوقی", color = Muted, fontFamily = Vazir, fontSize = 8.sp)
            }
            if (isChat) {
                IconButton(onClick = onNewChat) { Icon(Icons.Outlined.Add, contentDescription = "گفتگوی جدید", tint = GoldLight) }
            } else {
                IconButton(onClick = { onNavigate("account") }) { Icon(Icons.Outlined.PersonOutline, contentDescription = "حساب کاربری", tint = Color(0xFFCAD4D7)) }
            }
        }
    }
}

@Composable
private fun ScreenColumn(content: @Composable ColumnScope.() -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 15.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content
        )
    }
}

@Composable
private fun ScreenHeading(eyebrow: String, title: String, description: String? = null) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(eyebrow, color = GoldLight, fontFamily = Vazir, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
        Text(title, color = Color(0xFFF8F7F4), fontFamily = Vazir, fontWeight = FontWeight.ExtraBold, fontSize = 21.sp)
        if (description != null) Text(description, color = Muted, fontFamily = Vazir, fontSize = 11.sp, lineHeight = 19.sp)
    }
}

@Composable
private fun GlassCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = Panel.copy(alpha = 0.84f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.085f)),
        shadowElevation = 8.dp,
        content = { Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp), content = content) }
    )
}

@Composable
private fun EyebrowBadge(text: String, icon: ImageVector? = null) {
    Surface(shape = CircleShape, color = Color(0x1ACE9F58), border = BorderStroke(1.dp, Color(0x33CE9F58))) {
        Row(Modifier.padding(horizontal = 9.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            if (icon != null) Icon(icon, contentDescription = null, tint = GoldLight, modifier = Modifier.size(13.dp))
            Text(text, color = GoldLight, fontFamily = Vazir, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun GoldButton(text: String, modifier: Modifier = Modifier, icon: ImageVector? = null, enabled: Boolean = true, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 44.dp),
        shape = RoundedCornerShape(13.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Ink),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp, pressedElevation = 2.dp),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp)
    ) {
        if (icon != null) Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(if (icon != null) 7.dp else 0.dp))
        Text(text, fontFamily = Vazir, fontWeight = FontWeight.Bold, fontSize = 11.sp)
    }
}

@Composable
private fun SectionTitle(title: String, action: String? = null, onAction: (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = Color(0xFFF8F7F4), fontFamily = Vazir, fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.weight(1f))
        if (action != null && onAction != null) Text(action, color = GoldLight, fontFamily = Vazir, fontSize = 10.sp, modifier = Modifier.clickable { onAction() }.padding(4.dp))
    }
}

@Composable
private fun ActionTile(icon: ImageVector, title: String, description: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.clickable { onClick() },
        shape = RoundedCornerShape(17.dp),
        color = Panel.copy(alpha = 0.8f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.09f)),
        shadowElevation = 7.dp
    ) {
        Column(Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(shape = RoundedCornerShape(12.dp), color = Color(0x1ACE9F58), modifier = Modifier.size(34.dp)) {
                Box(contentAlignment = Alignment.Center) { Icon(icon, contentDescription = null, tint = GoldLight, modifier = Modifier.size(18.dp)) }
            }
            Text(title, color = Color(0xFFF8F7F4), fontFamily = Vazir, fontWeight = FontWeight.Bold, fontSize = 11.sp)
            Text(description, color = Muted, fontFamily = Vazir, fontSize = 9.sp, lineHeight = 15.sp)
        }
    }
}

@Composable
private fun AppListRow(icon: ImageVector, title: String, subtitle: String, badge: String? = null, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable { onClick() }.padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(shape = RoundedCornerShape(12.dp), color = Color(0x1ACE9F58), modifier = Modifier.size(38.dp)) {
            Box(contentAlignment = Alignment.Center) { Icon(icon, contentDescription = null, tint = GoldLight, modifier = Modifier.size(18.dp)) }
        }
        Column(Modifier.weight(1f)) {
            Text(title, color = Color(0xFFF8F7F4), fontFamily = Vazir, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, color = Muted, fontFamily = Vazir, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (!badge.isNullOrBlank()) SmallBadge(badge)
        Icon(Icons.Outlined.ChevronLeft, contentDescription = null, tint = Muted, modifier = Modifier.size(17.dp))
    }
}

@Composable
private fun SmallBadge(text: String, gold: Boolean = false, onClick: (() -> Unit)? = null) {
    val mod = if (onClick != null) Modifier.clickable { onClick() } else Modifier
    Surface(modifier = mod, shape = CircleShape, color = if (gold) Color(0x22CE9F58) else Color(0x2210A07C), border = BorderStroke(1.dp, if (gold) Color(0x44CE9F58) else Color(0x4410A07C))) {
        Text(text, color = if (gold) GoldLight else Color(0xFF90D6C3), fontFamily = Vazir, fontSize = 8.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
    }
}

@Composable
private fun InfoBanner(text: String, icon: ImageVector = Icons.Outlined.HelpOutline, green: Boolean = false) {
    Surface(shape = RoundedCornerShape(14.dp), color = if (green) Color(0x2210A07C) else Color(0x1ACE9F58), border = BorderStroke(1.dp, if (green) Color(0x4410A07C) else Color(0x33CE9F58))) {
        Row(Modifier.padding(11.dp), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            Icon(icon, contentDescription = null, tint = if (green) Color(0xFF90D6C3) else GoldLight, modifier = Modifier.size(16.dp))
            Text(text, color = if (green) Color(0xFFA8D8C9) else Color(0xFFD9C89F), fontFamily = Vazir, fontSize = 9.sp, lineHeight = 16.sp)
        }
    }
}

@Composable
private fun ChatScreen(
    messages: List<ChatMessage>,
    isStreaming: Boolean,
    isLoggedIn: Boolean,
    onSend: (String) -> Unit,
    onNavigate: (String) -> Unit,
    onNotify: (String) -> Unit
) {
    var input by rememberSaveable { mutableStateOf("") }
    val state = rememberLazyListState()
    LaunchedEffect(messages.size, messages.lastOrNull()?.text?.length) {
        if (messages.isNotEmpty()) state.animateScrollToItem(messages.size + 2)
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    Column(Modifier.fillMaxSize().widthIn(max = 760.dp).padding(horizontal = 14.dp)) {
        LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth(), state = state, verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(top = 12.dp, bottom = 10.dp)) {
            item {
                Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Image(painterResource(R.drawable.hsai_logo), contentDescription = "لوگوی حق‌سنج", modifier = Modifier.size(62.dp))
                    Text("سلام، چطور کمکتان کنم؟", color = Color(0xFFF8F7F4), fontFamily = Vazir, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Text("موضوع را به زبان خودتان بگویید؛ پاسخ همراه با مواد قانونی و قدم بعدی خواهد بود.", color = Muted, fontFamily = Vazir, textAlign = TextAlign.Center, fontSize = 12.sp, lineHeight = 20.sp)
                }
            }
            if (!isLoggedIn) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0x1ACE9F58),
                        border = BorderStroke(1.dp, Color(0x44CE9F58)),
                        modifier = Modifier.fillMaxWidth().clickable { onNavigate("login") }
                    ) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.Lock, null, tint = GoldLight, modifier = Modifier.size(18.dp))
                            Text("برای ارسال پیام و ذخیره گفتگوها، ابتدا وارد حساب کاربری شوید.", color = GoldLight, fontFamily = Vazir, fontSize = 11.sp, modifier = Modifier.weight(1f))
                            Text("ورود", color = Color.White, fontFamily = Vazir, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                    }
                }
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("پس گرفتن پول پیش", "معنی ابلاغیه ثنا", "تنظیم اظهارنامه").forEach { prompt ->
                        Surface(shape = CircleShape, color = Panel, border = BorderStroke(1.dp, Border), modifier = Modifier.clickable { onSend(prompt) }) {
                            Text(prompt, color = Color(0xFFD8E0E2), fontFamily = Vazir, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
                        }
                    }
                }
            }
            items(messages) { message -> ChatBubble(message, onLoginClick = { onNavigate("login") }) }
        }
        Surface(shape = RoundedCornerShape(18.dp), color = Panel2.copy(alpha = 0.90f), border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)), shadowElevation = 10.dp, modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
            Row(Modifier.padding(6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(onClick = { onNavigate("scanner") }) { Icon(Icons.Outlined.AttachFile, contentDescription = "تحلیل تصویر", tint = Muted, modifier = Modifier.size(20.dp)) }
                IconButton(onClick = { onNotify("برای تایپ صوتی از میکروفون صفحه‌کلید استفاده کنید") }) { Icon(Icons.Outlined.MicNone, contentDescription = "ورودی صوتی", tint = Muted, modifier = Modifier.size(20.dp)) }
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = { Text("سؤال حقوقی‌تان را بنویسید…", fontFamily = Vazir, fontSize = 12.sp, color = Muted) },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp, max = 120.dp),
                    shape = RoundedCornerShape(13.dp),
                    textStyle = TextStyle(fontFamily = Vazir, fontSize = 13.sp, color = Color.White),
                    colors = TextFieldDefaults.colors(focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent, focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent, cursorColor = Gold),
                    maxLines = 4
                )
                IconButton(enabled = !isStreaming, onClick = { if (input.isNotBlank()) { onSend(input); input = "" } }) {
                    Surface(shape = RoundedCornerShape(11.dp), color = if (isStreaming) Muted else Gold, modifier = Modifier.size(38.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isStreaming) CircularProgressIndicator(color = Ink, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                            else Icon(Icons.Outlined.Send, contentDescription = "ارسال", tint = Ink, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
        Text("پاسخ هوشمند جایگزین بررسی وکیل در پرونده‌های حساس نیست.", modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp), textAlign = TextAlign.Center, color = Muted, fontFamily = Vazir, fontSize = 10.sp)
    }
    }
}

@Composable
private fun ChatBubble(message: ChatMessage, onLoginClick: () -> Unit) {
    val bgColor = when {
        message.fromUser -> Color(0x1ACE9F58)
        message.isError -> Color(0x22D9534F)
        else -> Panel
    }
    val borderColor = when {
        message.fromUser -> Color(0x33CE9F58)
        message.isError -> Color(0x55D9534F)
        else -> Border
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (message.fromUser) Arrangement.Start else Arrangement.End) {
        Surface(
            modifier = Modifier.fillMaxWidth(.88f),
            shape = RoundedCornerShape(16.dp),
            color = bgColor,
            border = BorderStroke(1.dp, borderColor)
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    if (message.fromUser) "شما" else "دستیار حق‌سنج",
                    color = if (message.fromUser) GoldLight else if (message.isError) Color(0xFFF0A19E) else Color(0xFFB9D6CE),
                    fontFamily = Vazir,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                if (!message.stage.isNullOrBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CircularProgressIndicator(color = GoldLight, strokeWidth = 2.dp, modifier = Modifier.size(13.dp))
                        Text(message.stage, color = GoldLight, fontFamily = Vazir, fontSize = 11.sp)
                    }
                }
                if (message.text.isNotBlank()) {
                    Text(message.text, color = Color(0xFFE8ECEE), fontFamily = Vazir, fontSize = 12.sp, lineHeight = 22.sp)
                }
                if (message.requiresAuth) {
                    GoldButton("ورود به حساب کاربری", icon = Icons.Outlined.Lock, onClick = onLoginClick)
                }
                if (message.citations.isNotEmpty()) {
                    Divider(color = Border)
                    Text("استنادهای قانونی:", color = Color(0xFFA8D8C9), fontFamily = Vazir, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                    message.citations.forEach { cite ->
                        Text("• $cite", color = Color(0xFFA8D8C9), fontFamily = Vazir, fontSize = 10.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun ConversationsScreen(
    api: HsaiApiClient,
    isLoggedIn: Boolean,
    onNavigate: (String) -> Unit,
    onOpenConversation: (ConsultationItem) -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    var items by remember { mutableStateOf<List<ConsultationItem>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(isLoggedIn) {
        if (!isLoggedIn) {
            loading = false
            return@LaunchedEffect
        }
        loading = true
        val res = api.fetchConsultations()
        if (res.ok && res.data != null) {
            items = res.data
            error = null
        } else {
            error = res.error
        }
        loading = false
    }

    ScreenColumn {
        ScreenHeading("میز کار شما", "گفتگوها و پرونده‌ها", "سابقه پرسش‌ها و پاسخ‌های ذخیره‌شده در حساب شما.")
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text("جست‌وجو در گفتگوها…", fontFamily = Vazir, fontSize = 10.sp, color = Muted) },
            leadingIcon = { Icon(Icons.Outlined.Search, null, tint = Muted, modifier = Modifier.size(17.dp)) },
            shape = RoundedCornerShape(13.dp),
            textStyle = TextStyle(fontFamily = Vazir, fontSize = 11.sp, color = Color.White),
            colors = TextFieldDefaults.colors(focusedContainerColor = Panel, unfocusedContainerColor = Panel, focusedIndicatorColor = Gold, unfocusedIndicatorColor = Border, cursorColor = Gold)
        )
        if (!isLoggedIn) {
            InfoBanner("برای مشاهده سابقه گفتگوهای خود ابتدا وارد حساب کاربری شوید.")
            GoldButton("ورود به حساب", modifier = Modifier.fillMaxWidth()) { onNavigate("login") }
        } else if (loading) {
            Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Gold) }
        } else if (error != null) {
            InfoBanner(error!!)
        } else {
            val filtered = items.filter { query.isBlank() || it.title.contains(query, ignoreCase = true) }
            if (filtered.isEmpty()) {
                InfoBanner("هنوز گفتگویی ثبت نشده است. اولین پرسش حقوقی خود را شروع کنید.")
            } else {
                GlassCard {
                    filtered.forEachIndexed { index, item ->
                        AppListRow(
                            Icons.Outlined.ChatBubbleOutline,
                            item.title,
                            "${item.updatedAt} · ${item.messageCount} پیام",
                            item.category.ifBlank { null }
                        ) { onOpenConversation(item) }
                        if (index < filtered.lastIndex) Divider(color = Border)
                    }
                }
            }
        }
        GoldButton("گفتگوی تازه", icon = Icons.Outlined.Add, modifier = Modifier.fillMaxWidth()) { onNavigate("newchat") }
    }
}

@Composable
private fun ToolsScreen(onNavigate: (String) -> Unit) {
    ScreenColumn {
        ScreenHeading("همه خدمات در یک اپ", "ابزارهای حقوقی", "از مشاوره و اسکن تا ساخت برگه و پیگیری مهلت‌ها.")
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            ActionTile(Icons.Outlined.CameraAlt, "تحلیل ابلاغیه", "خواندن تصویر و تشخیص مهلت", { onNavigate("scanner") }, Modifier.weight(1f))
            ActionTile(Icons.Outlined.Description, "تنظیم اوراق", "دادخواست، لایحه و قرارداد", { onNavigate("documents") }, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            ActionTile(Icons.Outlined.MenuBook, "بانک قوانین", "متن رسمی و شرح ساده", { onNavigate("laws") }, Modifier.weight(1f))
            ActionTile(Icons.Outlined.CalendarMonth, "مهلت‌های من", "تقویم و یادآور پرونده", { onNavigate("deadlines") }, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            ActionTile(Icons.Outlined.HelpOutline, "راهنمای شهروندی", "گام‌به‌گام و قابل فهم", { onNavigate("guides") }, Modifier.weight(1f))
            ActionTile(Icons.Outlined.CreditCard, "اشتراک و تعرفه", "پلن و صورت‌حساب", { onNavigate("pricing") }, Modifier.weight(1f))
        }
        InfoBanner("تمام ابزارها به API رسمی حق‌سنج متصل هستند.")
    }
}

@Composable
private fun LawSearchScreen(api: HsaiApiClient, onOpenLaw: (LawItem) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var selectedFilter by rememberSaveable { mutableStateOf("") }
    var results by remember { mutableStateOf<List<LawItem>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(query, selectedFilter) {
        delay(350)
        loading = true
        val q = query.ifBlank { "اجاره" }
        val res = api.searchLaws(q, selectedFilter.ifBlank { null })
        if (res.ok && res.data != null) {
            results = res.data
            error = null
        } else {
            error = res.error
        }
        loading = false
    }

    ScreenColumn {
        ScreenHeading("بانک قوانین و آرای قضایی", "جست‌وجوی قانون", "جست‌وجوی زنده در بانک قوانین رسمی حق‌سنج.")
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text("مثلاً اجاره، چک، مهریه یا ماده ۴", fontFamily = Vazir, fontSize = 10.sp, color = Muted) },
            leadingIcon = { Icon(Icons.Outlined.Search, null, tint = Muted) },
            shape = RoundedCornerShape(13.dp),
            textStyle = TextStyle(fontFamily = Vazir, fontSize = 11.sp, color = Color.White),
            colors = TextFieldDefaults.colors(focusedContainerColor = Panel, unfocusedContainerColor = Panel, focusedIndicatorColor = Gold, unfocusedIndicatorColor = Border, cursorColor = Gold)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            SmallBadge("همه منابع", gold = selectedFilter == "") { selectedFilter = "" }
            SmallBadge("قوانین", gold = selectedFilter == "statute") { selectedFilter = "statute" }
            SmallBadge("آرای قضایی", gold = selectedFilter == "ruling") { selectedFilter = "ruling" }
        }
        SectionTitle("نتایج جست‌وجو", "${results.size} مورد") { }
        if (loading) {
            Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Gold) }
        } else if (error != null) {
            InfoBanner(error!!)
        } else if (results.isEmpty()) {
            InfoBanner("نتیجه‌ای یافت نشد؛ عبارت دیگری را امتحان کنید.")
        } else {
            GlassCard {
                results.forEachIndexed { index, item ->
                    AppListRow(
                        if (item.sourceType == "ruling") Icons.Outlined.Security else Icons.Outlined.MenuBook,
                        "${item.articleNumber} · ${item.lawName}".trim(' ', '·'),
                        item.chapter.ifBlank { item.category },
                        if (item.sourceType == "ruling") "رأی" else "قانون"
                    ) { onOpenLaw(item) }
                    if (index < results.lastIndex) Divider(color = Border)
                }
            }
        }
    }
}

@Composable
private fun ArticleScreen(law: LawItem?, onAskAboutLaw: (LawItem) -> Unit) {
    if (law == null) {
        ScreenColumn { InfoBanner("ماده‌ای انتخاب نشده است.") }
        return
    }
    ScreenColumn {
        ScreenHeading(law.lawName, law.articleNumber.ifBlank { law.title }, law.chapter.ifBlank { null })
        GlassCard {
            EyebrowBadge("متن رسمی")
            Text(law.officialText.ifBlank { law.title }, color = Color(0xFFE4E9EB), fontFamily = Vazir, fontSize = 11.sp, lineHeight = 23.sp)
            if (law.summary.isNotBlank()) {
                Divider(color = Border)
                Text("توضیح ساده", color = GoldLight, fontFamily = Vazir, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                Text(law.summary, color = Muted, fontFamily = Vazir, fontSize = 10.sp, lineHeight = 18.sp)
            }
        }
        GoldButton("پرسش درباره این ماده", icon = Icons.Outlined.ChatBubbleOutline, modifier = Modifier.fillMaxWidth()) { onAskAboutLaw(law) }
    }
}

@Composable
private fun ScannerScreen(api: HsaiApiClient, onNotify: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var docType by rememberSaveable { mutableStateOf("ابلاغیه") }
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var selectedFileName by rememberSaveable { mutableStateOf<String?>(null) }
    var text by rememberSaveable { mutableStateOf("") }
    var analyzing by remember { mutableStateOf(false) }
    var analysisResult by rememberSaveable { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        selectedUri = uri
        selectedFileName = uri?.lastPathSegment ?: if (uri != null) "تصویر انتخاب شد" else null
    }

    ScreenColumn {
        ScreenHeading("تحلیل درجا و خصوصی", "برگه را بررسی کنیم", "عکس ابلاغیه ثنا، قرارداد یا متن برگه قضایی را ارسال کنید.")
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            listOf("ابلاغیه", "قرارداد", "سایر برگه‌ها").forEach { label ->
                SmallBadge(label, gold = docType == label) { docType = label }
            }
        }
        Surface(shape = RoundedCornerShape(18.dp), color = Color(0x0DCE9F58), border = BorderStroke(1.dp, Color(0x66CE9F58)), modifier = Modifier.fillMaxWidth().clickable { picker.launch("image/*") }) {
            Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(shape = RoundedCornerShape(15.dp), color = Color(0x1ACE9F58), modifier = Modifier.size(48.dp)) { Box(contentAlignment = Alignment.Center) { Icon(Icons.Outlined.CameraAlt, null, tint = GoldLight) } }
                Text(if (selectedFileName == null) "عکس را انتخاب کنید" else "انتخاب شد: $selectedFileName", color = Color(0xFFF8F7F4), fontFamily = Vazir, fontWeight = FontWeight.Bold, fontSize = 11.sp, textAlign = TextAlign.Center)
                Text("فرمت JPG یا PNG · تصویر خوانا و کامل باشد", color = Muted, fontFamily = Vazir, fontSize = 9.sp)
                OutlinedButton(onClick = { picker.launch("image/*") }, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, Border)) { Text("انتخاب تصویر", fontFamily = Vazir, fontSize = 10.sp, color = GoldLight) }
            }
        }
        InfoBanner("تصویر فقط برای همان تحلیل پردازش می‌شود و طبق سیاست سرویس ذخیره نمی‌شود.", Icons.Outlined.Security, green = true)
        Text("یا متن برگه را وارد کنید", color = Color(0xFFD8E0E2), fontFamily = Vazir, fontSize = 10.sp)
        SimpleField(text, { text = it }, "متن ابلاغیه یا بند قرارداد…", multiLine = true)
        GoldButton(if (analyzing) "در حال تحلیل..." else "تحلیل برگه", icon = Icons.Outlined.Search, enabled = !analyzing, modifier = Modifier.fillMaxWidth()) {
            if (selectedUri == null && text.isBlank()) {
                onNotify("لطفاً تصویر یا متن برگه را وارد کنید")
                return@GoldButton
            }
            analyzing = true
            analysisResult = null
            scope.launch {
                val (b64, mime) = withContext(Dispatchers.IO) {
                    val uri = selectedUri
                    if (uri != null) {
                        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        val encoded = if (bytes != null) Base64.encodeToString(bytes, Base64.NO_WRAP) else null
                        val type = context.contentResolver.getType(uri) ?: "image/jpeg"
                        encoded to type
                    } else null to null
                }
                val res = api.analyzeScanner(text = text, documentType = docType, imageBase64 = b64, mimeType = mime)
                analyzing = false
                if (res.ok && res.data != null) {
                    analysisResult = res.data
                } else {
                    onNotify(res.error ?: "خطا در تحلیل برگه")
                }
            }
        }
        if (!analysisResult.isNullOrBlank()) {
            GlassCard {
                EyebrowBadge("نتیجه تحلیل")
                Text(analysisResult!!, color = Color(0xFFE8ECEE), fontFamily = Vazir, fontSize = 10.sp, lineHeight = 20.sp)
            }
        }
    }
}

@Composable
private fun DocumentsScreen(
    api: HsaiApiClient,
    isLoggedIn: Boolean,
    onNavigate: (String) -> Unit,
    onOpenDoc: (DocumentItem) -> Unit
) {
    var docs by remember { mutableStateOf<List<DocumentItem>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(isLoggedIn) {
        if (!isLoggedIn) {
            loading = false
            return@LaunchedEffect
        }
        loading = true
        val res = api.fetchDocuments()
        if (res.ok && res.data != null) {
            docs = res.data
            error = null
        } else {
            error = res.error
        }
        loading = false
    }

    ScreenColumn {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { ScreenHeading("پیش‌نویس‌های شما", "اوراق و اسناد", "متن‌ها را ویرایش کنید و نسخه Word یا A4 بگیرید.") }
            IconButton(onClick = { onNavigate("newdoc") }) { Icon(Icons.Outlined.Add, contentDescription = "سند جدید", tint = GoldLight) }
        }
        if (!isLoggedIn) {
            InfoBanner("برای مشاهده و ذخیره اسناد خود وارد حساب کاربری شوید.")
            GoldButton("ورود به حساب", modifier = Modifier.fillMaxWidth()) { onNavigate("login") }
        } else if (loading) {
            Box(Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Gold) }
        } else if (error != null) {
            InfoBanner(error!!)
        } else if (docs.isEmpty()) {
            InfoBanner("هنوز سندی نساخته‌اید. از گزینه‌های زیر سند تازه بسازید.")
        } else {
            GlassCard {
                docs.forEachIndexed { index, doc ->
                    AppListRow(Icons.Outlined.Description, doc.title, doc.updatedAt, doc.docType) { onOpenDoc(doc) }
                    if (index < docs.lastIndex) Divider(color = Border)
                }
            }
        }
        SectionTitle("ساخت سند تازه")
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            ActionTile(Icons.Outlined.Description, "دادخواست", "ساختارمند و مستند", { onNavigate("newdoc") }, Modifier.weight(1f))
            ActionTile(Icons.Outlined.Description, "اظهارنامه", "مطالبه یا اخطار رسمی", { onNavigate("newdoc") }, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            ActionTile(Icons.Outlined.Description, "شکواییه / لایحه", "متناسب با پرونده", { onNavigate("newdoc") }, Modifier.weight(1f))
            ActionTile(Icons.Outlined.FolderOpen, "قرارداد", "پیش‌نویس قابل ویرایش", { onNavigate("newdoc") }, Modifier.weight(1f))
        }
    }
}

@Composable
private fun NewDocumentScreen(
    api: HsaiApiClient,
    docTypes: List<String>,
    onNotify: (String) -> Unit,
    onCreated: (DocumentItem) -> Unit
) {
    val scope = rememberCoroutineScope()
    var type by rememberSaveable { mutableStateOf(docTypes.firstOrNull() ?: "دادخواست") }
    var subject by rememberSaveable { mutableStateOf("") }
    var detail by rememberSaveable { mutableStateOf("") }
    var counterparty by rememberSaveable { mutableStateOf("") }
    var submitting by remember { mutableStateOf(false) }

    ScreenColumn {
        ScreenHeading("تنظیم سند قضایی", "چه برگه‌ای لازم دارید؟", "اطلاعات را وارد کنید؛ متن پیش‌نویس توسط هوش مصنوعی تولید می‌شود.")
        Text("نوع برگه", color = GoldLight, fontFamily = Vazir, fontSize = 10.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            docTypes.take(5).forEach { label ->
                Surface(shape = CircleShape, color = if (type == label) Color(0x22CE9F58) else Panel, border = BorderStroke(1.dp, if (type == label) Color(0x66CE9F58) else Border), modifier = Modifier.clickable { type = label }) {
                    Text(label, color = if (type == label) GoldLight else Muted, fontFamily = Vazir, fontSize = 8.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp))
                }
            }
        }
        Text("موضوع یا خواسته", color = GoldLight, fontFamily = Vazir, fontSize = 10.sp)
        SimpleField(subject, { subject = it }, "مثلاً مطالبه وجه / استرداد ودیعه")
        Text("شرح کوتاه اتفاق", color = GoldLight, fontFamily = Vazir, fontSize = 10.sp)
        SimpleField(detail, { detail = it }, "موضوع را با زبان خودتان توضیح دهید…", multiLine = true)
        Text("نام طرف مقابل", color = GoldLight, fontFamily = Vazir, fontSize = 10.sp)
        SimpleField(counterparty, { counterparty = it }, "نام و نام خانوادگی خوانده / طرف قرارداد")
        GoldButton(if (submitting) "در حال ساخت..." else "ساخت پیش‌نویس", icon = Icons.Outlined.Description, enabled = !submitting, modifier = Modifier.fillMaxWidth()) {
            if (subject.isBlank() || detail.isBlank()) {
                onNotify("لطفاً موضوع و شرح اتفاق را وارد کنید")
                return@GoldButton
            }
            submitting = true
            scope.launch {
                val res = api.createDocument(type, subject, detail, counterparty)
                submitting = false
                if (res.ok && res.data != null) {
                    onNotify("پیش‌نویس سند ساخته شد")
                    onCreated(res.data)
                } else {
                    onNotify(res.error ?: "خطا در ساخت سند")
                }
            }
        }
    }
}

@Composable
private fun SimpleField(value: String, onValueChange: (String) -> Unit, placeholder: String, multiLine: Boolean = false) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth().then(if (multiLine) Modifier.heightIn(min = 105.dp) else Modifier),
        singleLine = !multiLine,
        placeholder = { Text(placeholder, fontFamily = Vazir, fontSize = 10.sp, color = Muted) },
        shape = RoundedCornerShape(13.dp),
        textStyle = TextStyle(fontFamily = Vazir, fontSize = 10.sp, color = Color.White),
        colors = TextFieldDefaults.colors(focusedContainerColor = Panel, unfocusedContainerColor = Panel, focusedIndicatorColor = Gold, unfocusedIndicatorColor = Border, cursorColor = Gold)
    )
}

@Composable
private fun DocumentDetailScreen(
    api: HsaiApiClient,
    doc: DocumentItem?,
    onNotify: (String) -> Unit,
    onOpenUrl: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var content by rememberSaveable(doc?.id) { mutableStateOf(doc?.content ?: "") }
    var saving by remember { mutableStateOf(false) }

    if (doc == null) {
        ScreenColumn { InfoBanner("سندی انتخاب نشده است.") }
        return
    }

    ScreenColumn {
        ScreenHeading("پیش‌نویس سند", doc.title)
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) { SmallBadge(doc.docType, gold = true); SmallBadge("Word / A4") }
        GlassCard {
            OutlinedTextField(
                value = content,
                onValueChange = { content = it },
                modifier = Modifier.fillMaxWidth().heightIn(min = 310.dp),
                textStyle = TextStyle(fontFamily = Vazir, fontSize = 10.sp, lineHeight = 20.sp, color = Color(0xFFE8ECEE)),
                shape = RoundedCornerShape(13.dp),
                colors = TextFieldDefaults.colors(focusedContainerColor = Ink2, unfocusedContainerColor = Ink2, focusedIndicatorColor = Gold, unfocusedIndicatorColor = Border, cursorColor = Gold)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GoldButton(if (saving) "در حال ذخیره..." else "ذخیره تغییرات", enabled = !saving, modifier = Modifier.weight(1f)) {
                saving = true
                scope.launch {
                    val res = api.updateDocument(doc.id, content)
                    saving = false
                    if (res.ok) onNotify("تغییرات ذخیره شد") else onNotify(res.error ?: "خطا در ذخیره سند")
                }
            }
            OutlinedButton(onClick = { onOpenUrl(api.getDocumentDocxUrl(doc.id)) }, shape = RoundedCornerShape(13.dp), border = BorderStroke(1.dp, Border)) {
                Text("دریافت Word", fontFamily = Vazir, fontSize = 9.sp, color = GoldLight)
            }
        }
        Text("پیش‌نویس خودکار به سامانه عدل‌ایران ارسال نمی‌شود.", color = Muted, fontFamily = Vazir, fontSize = 9.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun DeadlinesScreen(
    api: HsaiApiClient,
    isLoggedIn: Boolean,
    onNavigate: (String) -> Unit,
    onNotify: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var deadlines by remember { mutableStateOf<List<DeadlineItem>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var showForm by remember { mutableStateOf(false) }
    var title by rememberSaveable { mutableStateOf("") }
    var dueDate by rememberSaveable { mutableStateOf("") }
    var notes by rememberSaveable { mutableStateOf("") }

    fun reload() {
        if (!isLoggedIn) {
            loading = false
            return
        }
        scope.launch {
            loading = true
            val res = api.fetchDeadlines()
            if (res.ok && res.data != null) deadlines = res.data
            loading = false
        }
    }

    LaunchedEffect(isLoggedIn) { reload() }

    ScreenColumn {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { ScreenHeading("تقویم پرونده", "مهلت‌های قانونی", "یادآورهای مهم پرونده را ثبت و پیگیری کنید.") }
            IconButton(onClick = { showForm = !showForm }) { Icon(Icons.Outlined.Add, null, tint = GoldLight) }
        }
        if (showForm) {
            GlassCard {
                Text("افزودن مهلت جدید", color = GoldLight, fontFamily = Vazir, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                SimpleField(title, { title = it }, "عنوان مهلت (مثلاً اعتراض به رأی)")
                SimpleField(dueDate, { dueDate = it }, "تاریخ سررسید (مثلاً 2026-12-20)")
                SimpleField(notes, { notes = it }, "توضیحات تکمیلی…")
                GoldButton("ثبت مهلت", modifier = Modifier.fillMaxWidth()) {
                    if (title.isBlank() || dueDate.isBlank()) {
                        onNotify("عنوان و تاریخ سررسید الزامی است")
                        return@GoldButton
                    }
                    scope.launch {
                        val res = api.createDeadline(title, dueDate, notes)
                        if (res.ok) {
                            title = ""; dueDate = ""; notes = ""; showForm = false
                            onNotify("مهلت جدید ثبت شد")
                            reload()
                        } else {
                            onNotify(res.error ?: "خطا در ثبت مهلت")
                        }
                    }
                }
            }
        }
        if (!isLoggedIn) {
            InfoBanner("برای ثبت و همگام‌سازی مهلت‌های قانونی وارد حساب کاربری شوید.")
            GoldButton("ورود به حساب", modifier = Modifier.fillMaxWidth()) { onNavigate("login") }
        } else if (loading) {
            Box(Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Gold) }
        } else if (deadlines.isEmpty()) {
            InfoBanner("مهلتی ثبت نشده است. با دکمه زیر مهلت جدید اضافه کنید.", Icons.Outlined.AccessTime)
        } else {
            GlassCard {
                deadlines.forEachIndexed { index, item ->
                    AppListRow(Icons.Outlined.CalendarMonth, item.title, "${item.dueDate} · ${item.notes}".trim(' ', '·'), item.status) {
                        onNotify("${item.title}: ${item.dueDate}")
                    }
                    if (index < deadlines.lastIndex) Divider(color = Border)
                }
            }
        }
        GoldButton(if (showForm) "بستن فرم" else "افزودن مهلت", icon = Icons.Outlined.Add, modifier = Modifier.fillMaxWidth()) { showForm = !showForm }
    }
}

@Composable
private fun PricingScreen(
    api: HsaiApiClient,
    isLoggedIn: Boolean,
    onNavigate: (String) -> Unit,
    onNotify: (String) -> Unit,
    onOpenUrl: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var plans by remember { mutableStateOf<List<BillingPlan>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        loading = true
        val res = api.fetchBillingPlans()
        if (res.ok && res.data != null) {
            plans = res.data
            error = null
        } else {
            error = res.error
        }
        loading = false
    }

    ScreenColumn {
        ScreenHeading("تعرفه شفاف، بدون هزینه پنهان", "پلن مناسب خودتان را انتخاب کنید", "قیمت‌ها و امکانات به‌صورت زنده از سرور حق‌سنج دریافت می‌شوند.")
        if (loading) {
            Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Gold) }
        } else if (error != null) {
            InfoBanner(error!!)
        } else {
            plans.forEach { plan ->
                val formattedPrice = if (plan.priceToman <= 0L) "رایگان" else "${NumberFormat.getNumberInstance(Locale.US).format(plan.priceToman)} تومان"
                PlanCard(
                    name = plan.name,
                    price = formattedPrice,
                    features = plan.features.joinToString(" · "),
                    featured = plan.isPopular,
                    badge = plan.badgeText
                ) {
                    if (!isLoggedIn) {
                        onNotify("برای خرید اشتراک ابتدا وارد حساب شوید")
                        onNavigate("login")
                        return@PlanCard
                    }
                    scope.launch {
                        val res = api.checkoutPlan(plan.slug)
                        if (res.ok && !res.data.isNullOrBlank()) {
                            onOpenUrl(res.data)
                        } else {
                            onNotify(res.error ?: "خطا در اتصال به درگاه پرداخت")
                        }
                    }
                }
            }
        }
        Text("۷ روز ضمانت بازگشت وجه، مطابق شرایط اعلام‌شده در سایت.", color = Muted, fontFamily = Vazir, fontSize = 9.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun PlanCard(name: String, price: String, features: String, featured: Boolean, badge: String, onClick: () -> Unit) {
    Surface(shape = RoundedCornerShape(18.dp), color = Panel, border = BorderStroke(1.dp, if (featured) Color(0x99CE9F58) else Border), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(name, color = Color.White, fontFamily = Vazir, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.weight(1f))
                if (badge.isNotBlank()) SmallBadge(badge, gold = featured)
            }
            Text(price, color = GoldLight, fontFamily = Vazir, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
            Text(features, color = Muted, fontFamily = Vazir, fontSize = 9.sp, lineHeight = 17.sp)
            if (featured) GoldButton("انتخاب و پرداخت", modifier = Modifier.fillMaxWidth(), onClick = onClick)
            else OutlinedButton(onClick = onClick, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, Border)) {
                Text("انتخاب پلن", color = GoldLight, fontFamily = Vazir, fontSize = 10.sp)
            }
        }
    }
}

@Composable
private fun AccountScreen(
    isLoggedIn: Boolean,
    profile: UserProfile,
    onNavigate: (String) -> Unit,
    onLogout: () -> Unit
) {
    val progress = if (profile.messageLimit > 0) (profile.usedMessages.toFloat() / profile.messageLimit.toFloat()).coerceIn(0.05f, 1f) else 0.1f
    ScreenColumn {
        GlassCard {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                Surface(shape = RoundedCornerShape(16.dp), color = Gold, modifier = Modifier.size(47.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(profile.name.firstOrNull()?.toString() ?: "ح", color = Ink, fontFamily = Vazir, fontWeight = FontWeight.Black, fontSize = 18.sp)
                    }
                }
                Column(Modifier.weight(1f)) {
                    Text(if (isLoggedIn) profile.name.ifBlank { "کاربر حق‌سنج" } else "کاربر مهمان", color = Color.White, fontFamily = Vazir, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Text(if (isLoggedIn) profile.email.ifBlank { profile.phone } else "برای همگام‌سازی وارد شوید", color = Muted, fontFamily = Vazir, fontSize = 9.sp)
                }
                if (!isLoggedIn) GoldButton("ورود", onClick = { onNavigate("login") })
            }
            Divider(color = Border)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("وضعیت اشتراک", color = Muted, fontFamily = Vazir, fontSize = 9.sp, modifier = Modifier.weight(1f))
                SmallBadge(profile.planName, gold = true)
            }
            Surface(shape = CircleShape, color = Color(0x22FFFFFF), modifier = Modifier.fillMaxWidth().height(5.dp)) {
                Box(Modifier.fillMaxWidth(progress).height(5.dp).background(Gold, CircleShape))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${profile.usedMessages} از ${profile.messageLimit} پیام استفاده شده", color = Muted, fontFamily = Vazir, fontSize = 8.sp, modifier = Modifier.weight(1f))
                Text("ارتقای پلن", color = GoldLight, fontFamily = Vazir, fontSize = 9.sp, modifier = Modifier.clickable { onNavigate("pricing") })
            }
        }
        SectionTitle("حساب و پشتیبانی")
        GlassCard {
            AppListRow(Icons.Outlined.CreditCard, "اشتراک و صورت‌حساب", "پلن، سهمیه و پرداخت‌ها", null) { onNavigate("pricing") }
            Divider(color = Border)
            AppListRow(Icons.Outlined.Description, "اسناد ذخیره‌شده", "اوراق و قراردادهای من", null) { onNavigate("documents") }
            Divider(color = Border)
            AppListRow(Icons.Outlined.CalendarMonth, "مهلت‌های من", "تقویم و یادآورها", null) { onNavigate("deadlines") }
            Divider(color = Border)
            AppListRow(Icons.Outlined.SupportAgent, "پشتیبانی و تیکت‌ها", "ثبت درخواست یا پیگیری پاسخ", null) { onNavigate("support") }
            Divider(color = Border)
            AppListRow(Icons.Outlined.Security, "حریم خصوصی و امنیت", "مدیریت نشست‌ها و اطلاعات", null) { onNavigate("privacy") }
        }
        if (isLoggedIn) {
            OutlinedButton(onClick = onLogout, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(13.dp), border = BorderStroke(1.dp, Border)) {
                Text("خروج از حساب", color = Color(0xFFE3A49B), fontFamily = Vazir, fontSize = 10.sp)
            }
        }
        Text("حق‌سنج ابزار تخصصی دستیاری حقوقی است؛ در پرونده‌های حساس متن نهایی را با وکیل بررسی کنید.", color = Muted, fontFamily = Vazir, fontSize = 8.sp, textAlign = TextAlign.Center)
    }
}

@Composable
private fun LoginScreen(
    api: HsaiApiClient,
    googleSignInEnabled: Boolean,
    googleSigninUrl: String,
    onNavigate: (String) -> Unit,
    onNotify: (String) -> Unit,
    onBack: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onLoginSuccess: (UserProfile) -> Unit
) {
    val scope = rememberCoroutineScope()
    var identifier by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 14.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth()) { IconButton(onClick = onBack) { Icon(Icons.Outlined.ArrowBack, contentDescription = "بازگشت", tint = GoldLight) } }
        Image(painterResource(R.drawable.hsai_logo), contentDescription = "لوگوی حق‌سنج", modifier = Modifier.size(70.dp))
        Text("ورود به میز کار حق‌سنج", color = Color.White, fontFamily = Vazir, fontWeight = FontWeight.ExtraBold, fontSize = 19.sp)
        Text("با ورود، گفتگوها و پرونده‌های شما همگام می‌شوند.", color = Muted, fontFamily = Vazir, fontSize = 10.sp, textAlign = TextAlign.Center)
        GlassCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("ورود با رمز عبور", color = Color.White, fontFamily = Vazir, fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.weight(1f))
                Text("عضویت جدید", color = GoldLight, fontFamily = Vazir, fontSize = 9.sp, modifier = Modifier.clickable { onNavigate("register") })
            }
            Text("ایمیل یا شماره موبایل", color = GoldLight, fontFamily = Vazir, fontSize = 9.sp)
            SimpleField(identifier, { identifier = it }, "ایمیل یا شماره موبایل")
            Text("رمز عبور", color = GoldLight, fontFamily = Vazir, fontSize = 9.sp)
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                placeholder = { Text("رمز عبور", fontFamily = Vazir, fontSize = 10.sp, color = Muted) },
                shape = RoundedCornerShape(13.dp),
                textStyle = TextStyle(fontFamily = Vazir, fontSize = 10.sp, color = Color.White),
                colors = TextFieldDefaults.colors(focusedContainerColor = Panel, unfocusedContainerColor = Panel, focusedIndicatorColor = Gold, unfocusedIndicatorColor = Border, cursorColor = Gold)
            )
            Text("فراموشی رمز عبور؟", color = GoldLight, fontFamily = Vazir, fontSize = 9.sp, modifier = Modifier.align(Alignment.Start).clickable { onNavigate("forgot") })
            GoldButton(if (loading) "در حال ورود..." else "ورود به حساب کاربری", enabled = !loading, modifier = Modifier.fillMaxWidth()) {
                if (identifier.isBlank() || password.isBlank()) {
                    onNotify("ایمیل/موبایل و رمز عبور را وارد کنید")
                    return@GoldButton
                }
                loading = true
                scope.launch {
                    val res = api.login(identifier, password)
                    loading = false
                    if (res.ok && res.data != null) {
                        onLoginSuccess(res.data.second)
                    } else {
                        onNotify(res.error ?: "نام کاربری یا رمز عبور نادرست است")
                    }
                }
            }
            if (googleSignInEnabled) {
                OutlinedButton(onClick = { onOpenUrl(googleSigninUrl) }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(13.dp), border = BorderStroke(1.dp, Border)) {
                    Text("G   ورود با حساب گوگل", color = Color(0xFFE6EAEB), fontFamily = Vazir, fontSize = 10.sp)
                }
            }
        }
        InfoBanner("رمز خود را فقط در اپ رسمی وارد کنید؛ پشتیبانی هرگز رمز حساب را درخواست نمی‌کند.", Icons.Outlined.Lock)
    }
}

@Composable
private fun RegisterScreen(
    api: HsaiApiClient,
    onNotify: (String) -> Unit,
    onBack: () -> Unit,
    onRegisterSuccess: (UserProfile) -> Unit
) {
    val scope = rememberCoroutineScope()
    var name by rememberSaveable { mutableStateOf("") }
    var identifier by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }

    ScreenColumn {
        IconButton(onClick = onBack) { Icon(Icons.Outlined.ArrowBack, contentDescription = "بازگشت", tint = GoldLight) }
        ScreenHeading("ساخت حساب کاربری", "شروع رایگان با حق‌سنج", "۳ پیام رایگان ماهانه با ساخت حساب فعال می‌شود.")
        SimpleField(name, { name = it }, "نام و نام خانوادگی")
        SimpleField(identifier, { identifier = it }, "ایمیل یا شماره موبایل")
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            placeholder = { Text("رمز عبور (حداقل ۸ کاراکتر)", fontFamily = Vazir, fontSize = 10.sp, color = Muted) },
            shape = RoundedCornerShape(13.dp),
            textStyle = TextStyle(fontFamily = Vazir, fontSize = 10.sp, color = Color.White),
            colors = TextFieldDefaults.colors(focusedContainerColor = Panel, unfocusedContainerColor = Panel, focusedIndicatorColor = Gold, unfocusedIndicatorColor = Border, cursorColor = Gold)
        )
        GoldButton(if (loading) "در حال ثبت‌نام..." else "ساخت حساب و شروع رایگان", enabled = !loading, modifier = Modifier.fillMaxWidth()) {
            if (name.isBlank() || identifier.isBlank() || password.length < 6) {
                onNotify("لطفاً تمام فیلدها را کامل وارد کنید")
                return@GoldButton
            }
            loading = true
            scope.launch {
                val res = api.register(name, identifier, password)
                loading = false
                if (res.ok && res.data != null) {
                    onRegisterSuccess(res.data.second)
                } else {
                    onNotify(res.error ?: "خطا در ثبت‌نام")
                }
            }
        }
    }
}

@Composable
private fun ForgotScreen(onNotify: (String) -> Unit, onBack: () -> Unit, onOpenUrl: (String) -> Unit) {
    var email by rememberSaveable { mutableStateOf("") }
    ScreenColumn {
        IconButton(onClick = onBack) { Icon(Icons.Outlined.ArrowBack, contentDescription = "بازگشت", tint = GoldLight) }
        ScreenHeading("بازیابی دسترسی", "رمز عبورتان را فراموش کردید؟", "برای بازیابی امن رمز عبور، صفحه رسمی بازیابی در سایت باز می‌شود.")
        SimpleField(email, { email = it }, "ایمیل حساب")
        GoldButton("ورود به صفحه بازیابی رمز", modifier = Modifier.fillMaxWidth()) {
            onNotify("انتقال به صفحه بازیابی رمز در hsai.ir")
            onOpenUrl("https://hsai.ir/forgot-password")
        }
    }
}

@Composable
private fun SupportScreen(
    api: HsaiApiClient,
    supportPhone: String,
    isLoggedIn: Boolean,
    onNotify: (String) -> Unit,
    onNavigate: (String) -> Unit,
    onDial: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var department by rememberSaveable { mutableStateOf("فنی") }
    var subject by rememberSaveable { mutableStateOf("") }
    var message by rememberSaveable { mutableStateOf("") }
    var submitting by remember { mutableStateOf(false) }
    var tickets by remember { mutableStateOf<List<TicketItem>>(emptyList()) }

    LaunchedEffect(isLoggedIn) {
        if (isLoggedIn) {
            val res = api.fetchTickets()
            if (res.ok && res.data != null) tickets = res.data
        }
    }

    ScreenColumn {
        ScreenHeading("پشتیبانی حق‌سنج", "چطور می‌توانیم کمک کنیم؟", "درخواست، پیشنهاد یا پیگیری پرداخت را ثبت کنید.")
        GlassCard {
            Text("واحد مربوطه", color = GoldLight, fontFamily = Vazir, fontSize = 9.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("فنی", "پرداخت", "شکایت").forEach { dept ->
                    SmallBadge(dept, gold = department == dept) { department = dept }
                }
            }
            Text("موضوع", color = GoldLight, fontFamily = Vazir, fontSize = 9.sp)
            SimpleField(subject, { subject = it }, "خلاصه درخواست شما")
            Text("شرح پیام", color = GoldLight, fontFamily = Vazir, fontSize = 9.sp)
            SimpleField(message, { message = it }, "جزئیات را بنویسید…", multiLine = true)
            GoldButton(if (submitting) "در حال ارسال..." else "ثبت درخواست پشتیبانی", enabled = !submitting, modifier = Modifier.fillMaxWidth()) {
                if (subject.isBlank() || message.isBlank()) {
                    onNotify("موضوع و شرح پیام را وارد کنید")
                    return@GoldButton
                }
                submitting = true
                scope.launch {
                    val res = api.createTicket(department, subject, message)
                    submitting = false
                    if (res.ok) {
                        subject = ""; message = ""
                        onNotify("تیکت شما با موفقیت ثبت شد")
                        val refreshed = api.fetchTickets()
                        if (refreshed.ok && refreshed.data != null) tickets = refreshed.data
                    } else {
                        onNotify(res.error ?: "خطا در ثبت تیکت")
                    }
                }
            }
        }
        if (tickets.isNotEmpty()) {
            SectionTitle("تیکت‌های اخیر شما")
            GlassCard {
                tickets.forEachIndexed { index, t ->
                    AppListRow(Icons.Outlined.SupportAgent, t.subject, "${t.department} · ${t.createdAt}", t.status) {
                        onNotify("وضعیت تیکت: ${t.status}")
                    }
                    if (index < tickets.lastIndex) Divider(color = Border)
                }
            }
        }
        GlassCard {
            AppListRow(Icons.Outlined.SupportAgent, "تماس با پشتیبانی", "$supportPhone · ساعات اداری", null) { onDial(supportPhone) }
            Divider(color = Border)
            AppListRow(Icons.Outlined.HelpOutline, "راهنماهای شهروندی", "پاسخ به مسائل پرتکرار", null) { onNavigate("guides") }
        }
        InfoBanner("رمز عبور یا اطلاعات کامل کارت بانکی را در تیکت ننویسید.")
    }
}

@Composable
private fun GuidesScreen(onOpenGuide: (GuideItem) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val filtered = AllGuides.filter { query.isBlank() || it.title.contains(query, ignoreCase = true) || it.meta.contains(query, ignoreCase = true) }

    ScreenColumn {
        ScreenHeading("دانشنامه حقوقی", "راهنمای قدم‌به‌قدم", "قانون، مهلت‌ها، مدارک و قدم اول را به زبان ساده بخوانید.")
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text("جست‌وجوی موضوع…", fontFamily = Vazir, fontSize = 10.sp, color = Muted) },
            leadingIcon = { Icon(Icons.Outlined.Search, null, tint = Muted, modifier = Modifier.size(17.dp)) },
            shape = RoundedCornerShape(13.dp),
            textStyle = TextStyle(fontFamily = Vazir, fontSize = 11.sp, color = Color.White),
            colors = TextFieldDefaults.colors(focusedContainerColor = Panel, unfocusedContainerColor = Panel, focusedIndicatorColor = Gold, unfocusedIndicatorColor = Border, cursorColor = Gold)
        )
        GlassCard {
            filtered.forEachIndexed { index, guide ->
                AppListRow(Icons.Outlined.MenuBook, guide.title, guide.meta, "راهنما") { onOpenGuide(guide) }
                if (index < filtered.lastIndex) Divider(color = Border)
            }
        }
        InfoBanner("راهنماهای عمومی جایگزین بررسی تخصصی پرونده نیستند.")
    }
}

@Composable
private fun GuideDetailScreen(guide: GuideItem, onAskAboutGuide: (GuideItem) -> Unit) {
    ScreenColumn {
        ScreenHeading("راهنمای شهروندی · ${guide.meta}", guide.title)
        GlassCard {
            SmallBadge("راهنمای کاربردی", gold = true)
            Text(guide.summary, color = Color(0xFFE2E8EA), fontFamily = Vazir, fontSize = 10.sp, lineHeight = 20.sp)
            Divider(color = Border)
            Text("گام‌های پیشنهادی", color = GoldLight, fontFamily = Vazir, fontWeight = FontWeight.Bold, fontSize = 11.sp)
            Text(guide.steps, color = Muted, fontFamily = Vazir, fontSize = 9.sp, lineHeight = 19.sp)
        }
        GoldButton("پرسش درباره این موضوع", icon = Icons.Outlined.ChatBubbleOutline, modifier = Modifier.fillMaxWidth()) { onAskAboutGuide(guide) }
    }
}

@Composable
private fun PrivacyScreen(
    api: HsaiApiClient,
    isLoggedIn: Boolean,
    onNotify: (String) -> Unit,
    onSessionsRevoked: () -> Unit
) {
    val scope = rememberCoroutineScope()
    ScreenColumn {
        ScreenHeading("امنیت و حریم خصوصی", "اطلاعات شما مهم است", "تنظیمات امنیتی و مدیریت نشست‌های فعال.")
        GlassCard {
            AppListRow(Icons.Outlined.Security, "مدیریت نشست‌ها", "لغو نشست‌های فعال در تمام دستگاه‌ها", null) {
                if (!isLoggedIn) onNotify("نشست فعالی وجود ندارد")
                else scope.launch {
                    val res = api.revokeAllSessions()
                    if (res.ok) {
                        onSessionsRevoked()
                        onNotify("تمام نشست‌های فعال لغو شدند")
                    } else onNotify(res.error ?: "خطا در لغو نشست‌ها")
                }
            }
            Divider(color = Border)
            AppListRow(Icons.Outlined.CameraAlt, "تحلیل تصویر درجا", "تصویر ارسالی طبق سیاست سرویس ذخیره نمی‌شود", null) { onNotify("سیاست عدم ذخیره تصویر فعال است") }
        }
        OutlinedButton(
            onClick = {
                if (!isLoggedIn) onNotify("نشست فعالی وجود ندارد")
                else scope.launch {
                    val res = api.revokeAllSessions()
                    if (res.ok) {
                        onSessionsRevoked()
                        onNotify("تمام نشست‌های فعال لغو شدند")
                    } else onNotify(res.error ?: "خطا در لغو نشست‌ها")
                }
            },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(13.dp),
            border = BorderStroke(1.dp, Border)
        ) {
            Text("لغو همه نشست‌ها", color = GoldLight, fontFamily = Vazir, fontSize = 10.sp)
        }
    }
}
