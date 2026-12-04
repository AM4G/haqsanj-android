package ir.hsai.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.MicNone
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Send
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.darkColorScheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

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

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(7, 20, 30)
        window.navigationBarColor = android.graphics.Color.rgb(7, 20, 30)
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
                    HaqSanjApp()
                }
            }
        }
    }
}

private data class ChatMessage(val fromUser: Boolean, val text: String)

@Composable
private fun HaqSanjApp() {
    // Chat-first navigation: the first screen is the assistant, other areas live in the RTL drawer.
    val stack = remember { mutableStateListOf("chat") }
    val route = stack.last()
    val drawerState = androidx.compose.material3.rememberDrawerState(initialValue = androidx.compose.material3.DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var toast by remember { mutableStateOf<String?>(null) }
    val messages = remember { mutableStateListOf<ChatMessage>() }

    fun navigate(destination: String) {
        if (destination == "newchat") {
            messages.clear()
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
    fun notify(message: String) {
        toast = message
        scope.launch {
            delay(2300)
            if (toast == message) toast = null
        }
    }
    fun send(text: String) {
        if (text.isBlank()) return
        messages.add(ChatMessage(true, text.trim()))
        // Demo reply only. Production connects this action to POST /chat/stream.
        messages.add(ChatMessage(false, "برای راهنمایی دقیق، تاریخ‌ها و جزئیات پرونده اهمیت دارد. در نسخه متصل، پاسخ مستند و مواد قانونی مرتبط از سرویس حق‌سنج نمایش داده می‌شود."))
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

    androidx.compose.material3.ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = route !in authRoutes,
        scrimColor = Color.Black.copy(alpha = 0.52f),
        drawerContent = {
            androidx.compose.material3.ModalDrawerSheet(
                modifier = Modifier.width(308.dp),
                drawerContainerColor = Panel,
                drawerContentColor = Color(0xFFF8F7F4)
            ) {
                AppDrawer(onNavigate = ::navigate)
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
                        onNotify = { notify("اعلانی برای نمایش ندارید") },
                        onMenu = { scope.launch { drawerState.open() } },
                        onNewChat = { messages.clear(); if (stack.lastOrNull() != "chat") { stack.add("chat") } }
                    )
                }
            }
        ) { padding ->
            Box(Modifier.fillMaxSize().background(Ink).padding(padding)) {
                when (route) {
                    "home", "chat" -> ChatScreen(messages = messages, onSend = ::send, onNavigate = ::navigate, onNotify = ::notify)
                    "tools" -> ToolsScreen(::navigate)
                    "account" -> AccountScreen(::navigate, ::notify)
                    "conversations" -> ConversationsScreen(::navigate)
                    "laws" -> LawSearchScreen(::navigate)
                    "article" -> ArticleScreen(::navigate)
                    "scanner" -> ScannerScreen(::notify)
                    "documents" -> DocumentsScreen(::navigate)
                    "newdoc" -> NewDocumentScreen(::notify)
                    "docdetail" -> DocumentDetailScreen(::notify)
                    "deadlines" -> DeadlinesScreen(::notify)
                    "pricing" -> PricingScreen(::notify)
                    "support" -> SupportScreen(::notify, ::navigate)
                    "guides" -> GuidesScreen(::navigate)
                    "guide" -> GuideDetailScreen(::navigate)
                    "privacy" -> PrivacyScreen(::notify)
                    "login" -> LoginScreen(::navigate, ::notify, ::goBack)
                    "register" -> RegisterScreen(::notify, ::goBack)
                    "forgot" -> ForgotScreen(::notify, ::goBack)
                    else -> ChatScreen(messages = messages, onSend = ::send, onNavigate = ::navigate, onNotify = ::notify)
                }
                toast?.let {
                    Surface(
                        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp),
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
private fun AppDrawer(onNavigate: (String) -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 15.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Image(painterResource(R.drawable.hsai_logo), contentDescription = "لوگوی حق‌سنج", modifier = Modifier.size(42.dp))
            Column {
                Text("حق‌سنج", color = Color(0xFFF8F7F4), fontFamily = Vazir, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                Text("میز کار حقوقی شما", color = Muted, fontFamily = Vazir, fontSize = 9.sp)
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
        InfoBanner("۳ پیام رایگان ماهانه · پاسخ‌های مستند به قانون")
    }
}

@Composable
private fun DrawerAction(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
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
private fun DrawerItem(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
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
    onNotify: () -> Unit,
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
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 15.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content
    )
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
private fun EyebrowBadge(text: String, icon: androidx.compose.ui.graphics.vector.ImageVector? = null) {
    Surface(shape = CircleShape, color = Color(0x1ACE9F58), border = BorderStroke(1.dp, Color(0x33CE9F58))) {
        Row(Modifier.padding(horizontal = 9.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            if (icon != null) Icon(icon, contentDescription = null, tint = GoldLight, modifier = Modifier.size(13.dp))
            Text(text, color = GoldLight, fontFamily = Vazir, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun GoldButton(text: String, modifier: Modifier = Modifier, icon: androidx.compose.ui.graphics.vector.ImageVector? = null, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = 44.dp),
        shape = RoundedCornerShape(13.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Ink),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp, pressedElevation = 2.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 9.dp)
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
private fun MetricCard(value: String, label: String, modifier: Modifier = Modifier) {
    GlassCard(modifier = modifier) {
        Text(value, color = GoldLight, fontFamily = Vazir, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        Text(label, color = Muted, fontFamily = Vazir, fontSize = 9.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun ActionTile(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, description: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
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
private fun HomeScreen(onNavigate: (String) -> Unit) {
    ScreenColumn {
        Surface(
            shape = RoundedCornerShape(23.dp),
            color = Panel2,
            border = BorderStroke(1.dp, Color(0x3DCE9F58)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(17.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                EyebrowBadge("دستیار حقوقی هوشمند ایران")
                Text("اول حقت را بسنج،\nبعد قدم بردار.", color = Color(0xFFF8F7F4), fontFamily = Vazir, fontWeight = FontWeight.ExtraBold, fontSize = 23.sp, lineHeight = 34.sp)
                Text("مسئله‌تان را ساده بنویسید یا عکس ابلاغیه را بفرستید؛ پاسخ مستند و گام بعدی را بگیرید.", color = Muted, fontFamily = Vazir, fontSize = 11.sp, lineHeight = 19.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    GoldButton("شروع مشاوره", icon = Icons.Outlined.ChatBubbleOutline, onClick = { onNavigate("chat") })
                    OutlinedButton(onClick = { onNavigate("scanner") }, shape = RoundedCornerShape(13.dp), border = BorderStroke(1.dp, Border)) {
                        Icon(Icons.Outlined.CameraAlt, contentDescription = null, tint = GoldLight, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("تحلیل ابلاغیه", fontFamily = Vazir, fontSize = 10.sp, color = Color(0xFFF8F7F4))
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetricCard("۳ پیام", "رایگان ماهانه", Modifier.weight(1f))
            MetricCard("۲۸٬۰۰۰+", "ماده و رأی", Modifier.weight(1f))
            MetricCard("۷ روز", "ضمانت بازگشت", Modifier.weight(1f))
        }
        SectionTitle("چه کمکی از دستم برمی‌آید؟", "همه ابزارها") { onNavigate("tools") }
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            ActionTile(Icons.Outlined.ChatBubbleOutline, "پرسش حقوقی", "پاسخ مستند به قانون", { onNavigate("chat") }, Modifier.weight(1f))
            ActionTile(Icons.Outlined.CameraAlt, "تحلیل ابلاغیه", "عکس برگه و مهلت‌ها", { onNavigate("scanner") }, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            ActionTile(Icons.Outlined.Description, "تنظیم برگه", "دادخواست، لایحه و قرارداد", { onNavigate("documents") }, Modifier.weight(1f))
            ActionTile(Icons.Outlined.MenuBook, "جست‌وجوی قانون", "متن رسمی و توضیح ساده", { onNavigate("laws") }, Modifier.weight(1f))
        }
        SectionTitle("پرونده‌های اخیر", "مشاهده همه") { onNavigate("conversations") }
        GlassCard {
            AppListRow(Icons.Outlined.ChatBubbleOutline, "استرداد ودیعه خانه", "آخرین فعالیت · امروز، ۱۰:۲۴", "فعال") { onNavigate("chat") }
            Divider(color = Border)
            AppListRow(Icons.Outlined.Description, "اعتراض به جریمه رانندگی", "۲ پیام · دیروز", null) { onNavigate("chat") }
        }
        InfoBanner("پاسخ‌های هوشمند همراه با استناد ارائه می‌شوند؛ در پرونده‌های حساس، متن نهایی را با وکیل بررسی کنید.", Icons.Outlined.Security)
    }
}

@Composable
private fun AppListRow(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, subtitle: String, badge: String? = null, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable { onClick() }.padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(shape = RoundedCornerShape(12.dp), color = Color(0x1ACE9F58), modifier = Modifier.size(38.dp)) {
            Box(contentAlignment = Alignment.Center) { Icon(icon, contentDescription = null, tint = GoldLight, modifier = Modifier.size(18.dp)) }
        }
        Column(Modifier.weight(1f)) {
            Text(title, color = Color(0xFFF8F7F4), fontFamily = Vazir, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, color = Muted, fontFamily = Vazir, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (badge != null) SmallBadge(badge)
        Icon(Icons.Outlined.ChevronLeft, contentDescription = null, tint = Muted, modifier = Modifier.size(17.dp))
    }
}

@Composable
private fun SmallBadge(text: String, gold: Boolean = false) {
    Surface(shape = CircleShape, color = if (gold) Color(0x22CE9F58) else Color(0x2210A07C), border = BorderStroke(1.dp, if (gold) Color(0x44CE9F58) else Color(0x4410A07C))) {
        Text(text, color = if (gold) GoldLight else Color(0xFF90D6C3), fontFamily = Vazir, fontSize = 8.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
    }
}

@Composable
private fun InfoBanner(text: String, icon: androidx.compose.ui.graphics.vector.ImageVector = Icons.Outlined.HelpOutline, green: Boolean = false) {
    Surface(shape = RoundedCornerShape(14.dp), color = if (green) Color(0x2210A07C) else Color(0x1ACE9F58), border = BorderStroke(1.dp, if (green) Color(0x4410A07C) else Color(0x33CE9F58))) {
        Row(Modifier.padding(11.dp), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            Icon(icon, contentDescription = null, tint = if (green) Color(0xFF90D6C3) else GoldLight, modifier = Modifier.size(16.dp))
            Text(text, color = if (green) Color(0xFFA8D8C9) else Color(0xFFD9C89F), fontFamily = Vazir, fontSize = 9.sp, lineHeight = 16.sp)
        }
    }
}

@Composable
private fun ChatScreen(messages: List<ChatMessage>, onSend: (String) -> Unit, onNavigate: (String) -> Unit, onNotify: (String) -> Unit) {
    var input by rememberSaveable { mutableStateOf("") }
    val state = rememberLazyListState()
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) state.animateScrollToItem(messages.size + 2)
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 13.dp)) {
        LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth(), state = state, verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 12.dp, bottom = 8.dp)) {
            item {
                Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Image(painterResource(R.drawable.hsai_logo), contentDescription = "لوگوی حق‌سنج", modifier = Modifier.size(58.dp))
                    Text("سلام، چطور کمکتان کنم؟", color = Color(0xFFF8F7F4), fontFamily = Vazir, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text("موضوع را به زبان خودتان بگویید؛ پاسخ همراه با مواد قانونی و قدم بعدی خواهد بود.", color = Muted, fontFamily = Vazir, textAlign = TextAlign.Center, fontSize = 10.sp, lineHeight = 17.sp)
                }
            }
            item { InfoBanner("۳ پیام رایگان این ماه در دسترس شماست. می‌توانید تصویر ابلاغیه یا قرارداد را پیوست کنید.", Icons.Outlined.Security) }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("پس گرفتن پول پیش", "معنی ابلاغیه ثنا", "تنظیم اظهارنامه").forEach { prompt ->
                        Surface(shape = CircleShape, color = Panel, border = BorderStroke(1.dp, Border), modifier = Modifier.clickable { input = prompt }) {
                            Text(prompt, color = Color(0xFFD8E0E2), fontFamily = Vazir, fontSize = 9.sp, modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp))
                        }
                    }
                }
            }
            items(messages) { message -> ChatBubble(message) }
        }
        Surface(shape = RoundedCornerShape(18.dp), color = Panel2.copy(alpha = 0.86f), border = BorderStroke(1.dp, Color.White.copy(alpha = 0.11f)), shadowElevation = 10.dp, modifier = Modifier.fillMaxWidth().padding(bottom = 9.dp)) {
            Row(Modifier.padding(6.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                IconButton(onClick = { onNotify("انتخاب تصویر در نسخه متصل به اسکنر وصل می‌شود") }) { Icon(Icons.Outlined.AttachFile, contentDescription = "پیوست", tint = Muted, modifier = Modifier.size(18.dp)) }
                IconButton(onClick = { onNotify("برای تایپ صوتی از میکروفون صفحه‌کلید استفاده کنید") }) { Icon(Icons.Outlined.MicNone, contentDescription = "ورودی صوتی", tint = Muted, modifier = Modifier.size(18.dp)) }
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = { Text("سؤال حقوقی‌تان را بنویسید…", fontFamily = Vazir, fontSize = 10.sp, color = Muted) },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp, max = 110.dp),
                    shape = RoundedCornerShape(13.dp),
                    textStyle = androidx.compose.ui.text.TextStyle(fontFamily = Vazir, fontSize = 11.sp, color = Color.White),
                    colors = TextFieldDefaults.colors(focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent, focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent, cursorColor = Gold),
                    maxLines = 4
                )
                IconButton(onClick = { if (input.isNotBlank()) { onSend(input); input = "" } }) {
                    Surface(shape = RoundedCornerShape(11.dp), color = Gold, modifier = Modifier.size(35.dp)) {
                        Box(contentAlignment = Alignment.Center) { Icon(Icons.Outlined.Send, contentDescription = "ارسال", tint = Ink, modifier = Modifier.size(17.dp)) }
                    }
                }
            }
        }
        Text("پاسخ هوشمند جایگزین بررسی وکیل در پرونده‌های حساس نیست.", modifier = Modifier.fillMaxWidth().padding(bottom = 3.dp), textAlign = TextAlign.Center, color = Muted, fontFamily = Vazir, fontSize = 8.sp)
    }
}

@Composable
private fun ChatBubble(message: ChatMessage) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (message.fromUser) Arrangement.Start else Arrangement.End) {
        Surface(
            modifier = Modifier.fillMaxWidth(.88f),
            shape = RoundedCornerShape(16.dp),
            color = if (message.fromUser) Color(0x1ACE9F58) else Panel,
            border = BorderStroke(1.dp, if (message.fromUser) Color(0x33CE9F58) else Border)
        ) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text(if (message.fromUser) "شما" else "دستیار حق‌سنج", color = if (message.fromUser) GoldLight else Color(0xFFB9D6CE), fontFamily = Vazir, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                Text(message.text, color = Color(0xFFE8ECEE), fontFamily = Vazir, fontSize = 10.sp, lineHeight = 18.sp)
                if (!message.fromUser) Text("استنادهای قانونی پس از اتصال API نمایش داده می‌شوند.", color = Color(0xFFA8D8C9), fontFamily = Vazir, fontSize = 8.sp)
            }
        }
    }
}

@Composable
private fun ConversationsScreen(onNavigate: (String) -> Unit) {
    ScreenColumn {
        ScreenHeading("میز کار شما", "گفتگوها و پرونده‌ها", "سابقه پرسش‌ها و پاسخ‌های ذخیره‌شده.")
        SearchField("جست‌وجو در گفتگوها…")
        GlassCard {
            AppListRow(Icons.Outlined.ChatBubbleOutline, "استرداد ودیعه خانه", "امروز · ۴ پیام · ماده ۴ قانون موجر و مستأجر", "فعال") { onNavigate("chat") }
            Divider(color = Border)
            AppListRow(Icons.Outlined.Description, "اعتراض به جریمه رانندگی", "دیروز · ۶ پیام · پیش‌نویس آماده", null) { onNavigate("chat") }
            Divider(color = Border)
            AppListRow(Icons.Outlined.MenuBook, "چک برگشتی صیادی", "۲ روز پیش · ۳ پیام", null) { onNavigate("chat") }
            Divider(color = Border)
            AppListRow(Icons.Outlined.Security, "بررسی قرارداد اجاره", "۱۲ آبان · ۸ پیام", null) { onNavigate("chat") }
        }
        GoldButton("گفتگوی تازه", icon = Icons.Outlined.Add, modifier = Modifier.fillMaxWidth()) { onNavigate("chat") }
        Text("گفتگوها به حساب کاربری شما متصل می‌شوند.", color = Muted, fontFamily = Vazir, fontSize = 9.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun SearchField(placeholder: String) {
    var query by rememberSaveable { mutableStateOf("") }
    OutlinedTextField(
        value = query,
        onValueChange = { query = it },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        placeholder = { Text(placeholder, fontFamily = Vazir, fontSize = 10.sp, color = Muted) },
        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = Muted, modifier = Modifier.size(17.dp)) },
        shape = RoundedCornerShape(13.dp),
        textStyle = androidx.compose.ui.text.TextStyle(fontFamily = Vazir, fontSize = 11.sp, color = Color.White),
        colors = TextFieldDefaults.colors(focusedContainerColor = Panel, unfocusedContainerColor = Panel, focusedIndicatorColor = Gold, unfocusedIndicatorColor = Border, cursorColor = Gold)
    )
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
        InfoBanner("در چت می‌توانید سؤال بپرسید، تصویر ابلاغیه یا قرارداد بفرستید و پیش‌نویس سند دریافت کنید.")
    }
}

@Composable
private fun LawSearchScreen(onNavigate: (String) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val entries = listOf(
        Triple("ماده ۴ · قانون روابط موجر و مستأجر ۱۳۷۶", "استرداد ودیعه و تخلیه ملک", "قانون"),
        Triple("ماده ۱۰۸۲ · قانون مدنی", "مالکیت زوجه بر مهریه به محض عقد", "قانون"),
        Triple("ماده ۲۳ · قانون صدور چک", "صدور اجرائیه برای چک برگشتی", "قانون"),
        Triple("رأی وحدت رویه · صلاحیت دادگاه صلح", "تعیین مرجع صالح در دعاوی مالی", "رأی وحدت رویه")
    )
    ScreenColumn {
        ScreenHeading("بانک قوانین و آرای قضایی", "جست‌وجوی قانون", "متن رسمی ماده را بخوانید و توضیح ساده آن را ببینید.")
        OutlinedTextField(value = query, onValueChange = { query = it }, modifier = Modifier.fillMaxWidth(), singleLine = true, placeholder = { Text("مثلاً ماده ۴ قانون موجر و مستأجر", fontFamily = Vazir, fontSize = 10.sp, color = Muted) }, leadingIcon = { Icon(Icons.Outlined.Search, null, tint = Muted) }, shape = RoundedCornerShape(13.dp), textStyle = androidx.compose.ui.text.TextStyle(fontFamily = Vazir, fontSize = 11.sp, color = Color.White), colors = TextFieldDefaults.colors(focusedContainerColor = Panel, unfocusedContainerColor = Panel, focusedIndicatorColor = Gold, unfocusedIndicatorColor = Border, cursorColor = Gold))
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) { listOf("همه منابع", "قوانین", "آرا").forEach { SmallBadge(it, gold = it == "همه منابع") } }
        SectionTitle("نتایج پیشنهادی", "۲۸٬۰۰۰+ منبع") { }
        GlassCard {
            entries.filter { query.isBlank() || (it.first + it.second).contains(query, ignoreCase = true) }.forEachIndexed { index, item ->
                AppListRow(if (index == 3) Icons.Outlined.Security else Icons.Outlined.MenuBook, item.first, item.second, item.third) { onNavigate("article") }
                if (index < entries.lastIndex) Divider(color = Border)
            }
        }
        Text("در نسخه متصل، نتایج از جست‌وجوی زنده بانک قوانین دریافت می‌شوند.", color = Muted, fontFamily = Vazir, fontSize = 9.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun ArticleScreen(onNavigate: (String) -> Unit) {
    ScreenColumn {
        ScreenHeading("قانون روابط موجر و مستأجر · ۱۳۷۶", "ماده ۴")
        GlassCard {
            EyebrowBadge("متن رسمی")
            Text("موجر مکلف است هنگام تخلیه عین مستأجره، مبلغ ودیعه یا تضمین را به مستأجر مسترد کند؛ تخلیه و تحویل مورد اجاره با رعایت شرایط قانونی انجام می‌شود.", color = Color(0xFFE4E9EB), fontFamily = Vazir, fontSize = 11.sp, lineHeight = 23.sp)
            Divider(color = Border)
            Text("توضیح ساده", color = GoldLight, fontFamily = Vazir, fontWeight = FontWeight.Bold, fontSize = 11.sp)
            Text("در زمان پایان قرارداد، بازپرداخت ودیعه و تحویل ملک باید با توجه به شرایط پرونده و متن قرارداد بررسی شود.", color = Muted, fontFamily = Vazir, fontSize = 10.sp, lineHeight = 18.sp)
        }
        InfoBanner("متن و شرح نهایی در نسخه متصل از بانک قوانین حق‌سنج خوانده می‌شود.", Icons.Outlined.Security, green = true)
        GoldButton("پرسش درباره این ماده", icon = Icons.Outlined.ChatBubbleOutline, modifier = Modifier.fillMaxWidth()) { onNavigate("chat") }
    }
}

@Composable
private fun ScannerScreen(onNotify: (String) -> Unit) {
    var selectedFile by rememberSaveable { mutableStateOf<String?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri -> selectedFile = uri?.lastPathSegment ?: if (uri != null) "تصویر انتخاب شد" else null }
    ScreenColumn {
        ScreenHeading("تحلیل درجا و خصوصی", "برگه را بررسی کنیم", "عکس ابلاغیه ثنا، قرارداد یا برگه قضایی را انتخاب کنید تا نکته‌ها و مهلت‌ها استخراج شود.")
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) { listOf("ابلاغیه", "قرارداد", "سایر برگه‌ها").forEach { SmallBadge(it, gold = it == "ابلاغیه") } }
        Surface(shape = RoundedCornerShape(18.dp), color = Color(0x0DCE9F58), border = BorderStroke(1.dp, Color(0x66CE9F58)), modifier = Modifier.fillMaxWidth().clickable { picker.launch("image/*") }) {
            Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(shape = RoundedCornerShape(15.dp), color = Color(0x1ACE9F58), modifier = Modifier.size(48.dp)) { Box(contentAlignment = Alignment.Center) { Icon(Icons.Outlined.CameraAlt, null, tint = GoldLight) } }
                Text(if (selectedFile == null) "عکس را انتخاب یا دوربین را باز کنید" else "انتخاب شد: $selectedFile", color = Color(0xFFF8F7F4), fontFamily = Vazir, fontWeight = FontWeight.Bold, fontSize = 11.sp, textAlign = TextAlign.Center)
                Text("فرمت JPG یا PNG · تصویر خوانا و کامل باشد", color = Muted, fontFamily = Vazir, fontSize = 9.sp)
                OutlinedButton(onClick = { picker.launch("image/*") }, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, Border)) { Text("انتخاب تصویر", fontFamily = Vazir, fontSize = 10.sp, color = GoldLight) }
            }
        }
        InfoBanner("تصویر فقط برای همان تحلیل پردازش می‌شود و طبق سیاست سرویس ذخیره نمی‌شود.", Icons.Outlined.Security, green = true)
        Text("یا متن برگه را وارد کنید", color = Color(0xFFD8E0E2), fontFamily = Vazir, fontSize = 10.sp)
        var text by rememberSaveable { mutableStateOf("") }
        OutlinedTextField(value = text, onValueChange = { text = it }, modifier = Modifier.fillMaxWidth().heightIn(min = 110.dp), placeholder = { Text("متن ابلاغیه یا بند قرارداد…", fontFamily = Vazir, fontSize = 10.sp, color = Muted) }, shape = RoundedCornerShape(13.dp), textStyle = androidx.compose.ui.text.TextStyle(fontFamily = Vazir, fontSize = 10.sp, color = Color.White), colors = TextFieldDefaults.colors(focusedContainerColor = Panel, unfocusedContainerColor = Panel, focusedIndicatorColor = Gold, unfocusedIndicatorColor = Border, cursorColor = Gold))
        GoldButton("تحلیل برگه", icon = Icons.Outlined.Search, modifier = Modifier.fillMaxWidth()) { onNotify("تحلیل تصویر در نسخه متصل به POST /scanner/analyze وصل می‌شود") }
        Text("برای حفظ حریم خصوصی، اطلاعات هویتی غیرضروری را پیش از ارسال بپوشانید.", color = Muted, fontFamily = Vazir, fontSize = 8.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun DocumentsScreen(onNavigate: (String) -> Unit) {
    ScreenColumn {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { ScreenHeading("پیش‌نویس‌های شما", "اوراق و اسناد", "متن‌ها را ویرایش کنید و نسخه Word یا A4 بگیرید.") }
            IconButton(onClick = { onNavigate("newdoc") }) { Icon(Icons.Outlined.Add, contentDescription = "سند جدید", tint = GoldLight) }
        }
        GlassCard {
            AppListRow(Icons.Outlined.Description, "اظهارنامه مطالبه ودیعه", "ویرایش‌شده امروز · آماده تکمیل", "پیش‌نویس", onClick = { onNavigate("docdetail") })
            Divider(color = Border)
            AppListRow(Icons.Outlined.Description, "لایحه دفاعیه", "۱۲ آبان · ۲ صفحه", "Word", onClick = { onNavigate("docdetail") })
            Divider(color = Border)
            AppListRow(Icons.Outlined.Description, "قرارداد خصوصی", "۱۰ آبان · ۱ سند", null, onClick = { onNavigate("docdetail") })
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
private fun NewDocumentScreen(onNotify: (String) -> Unit) {
    var type by rememberSaveable { mutableStateOf("دادخواست") }
    var subject by rememberSaveable { mutableStateOf("") }
    var detail by rememberSaveable { mutableStateOf("") }
    ScreenColumn {
        ScreenHeading("تنظیم سند قضایی", "چه برگه‌ای لازم دارید؟", "اطلاعات را وارد کنید؛ متن پیش‌نویس را پیش از استفاده بازبینی کنید.")
        Text("نوع برگه", color = GoldLight, fontFamily = Vazir, fontSize = 10.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { listOf("دادخواست", "اظهارنامه", "شکواییه", "لایحه", "قرارداد").forEach { label -> Surface(shape = CircleShape, color = if (type == label) Color(0x22CE9F58) else Panel, border = BorderStroke(1.dp, if (type == label) Color(0x66CE9F58) else Border), modifier = Modifier.clickable { type = label }) { Text(label, color = if (type == label) GoldLight else Muted, fontFamily = Vazir, fontSize = 8.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp)) } } }
        Text("موضوع یا خواسته", color = GoldLight, fontFamily = Vazir, fontSize = 10.sp)
        SimpleField(subject, { subject = it }, "مثلاً مطالبه وجه / استرداد ودیعه")
        Text("شرح کوتاه اتفاق", color = GoldLight, fontFamily = Vazir, fontSize = 10.sp)
        SimpleField(detail, { detail = it }, "موضوع را با زبان خودتان توضیح دهید…", multiLine = true)
        Text("نام طرف مقابل", color = GoldLight, fontFamily = Vazir, fontSize = 10.sp)
        SimpleField("", {}, "نام و نام خانوادگی خوانده / طرف قرارداد")
        InfoBanner("اطلاعات پروفایل در نسخه متصل به‌صورت اختیاری برای تکمیل مشخصات استفاده می‌شود.")
        GoldButton("ساخت پیش‌نویس", icon = Icons.Outlined.Description, modifier = Modifier.fillMaxWidth()) { onNotify("ساخت سند در نسخه متصل به POST /documents وصل می‌شود") }
    }
}

@Composable
private fun SimpleField(value: String, onValueChange: (String) -> Unit, placeholder: String, multiLine: Boolean = false) {
    OutlinedTextField(value = value, onValueChange = onValueChange, modifier = Modifier.fillMaxWidth().then(if (multiLine) Modifier.heightIn(min = 105.dp) else Modifier), singleLine = !multiLine, placeholder = { Text(placeholder, fontFamily = Vazir, fontSize = 10.sp, color = Muted) }, shape = RoundedCornerShape(13.dp), textStyle = androidx.compose.ui.text.TextStyle(fontFamily = Vazir, fontSize = 10.sp, color = Color.White), colors = TextFieldDefaults.colors(focusedContainerColor = Panel, unfocusedContainerColor = Panel, focusedIndicatorColor = Gold, unfocusedIndicatorColor = Border, cursorColor = Gold))
}

@Composable
private fun DocumentDetailScreen(onNotify: (String) -> Unit) {
    var content by rememberSaveable { mutableStateOf("مخاطب محترم،\n\nبا سلام؛ به موجب قرارداد اجاره مورخ ... مبلغ ودیعه نزد شما قرار دارد. با توجه به پایان مدت اجاره و آمادگی اینجانب برای تحویل مورد اجاره، تقاضا دارم نسبت به استرداد مبلغ ودیعه هم‌زمان با تحویل کلید اقدام فرمایید.\n\nاین متن نمونه است و باید با اطلاعات واقعی پرونده تکمیل و بازبینی شود.") }
    ScreenColumn {
        ScreenHeading("پیش‌نویس سند", "اظهارنامه مطالبه ودیعه")
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) { SmallBadge("قابل ویرایش", gold = true); SmallBadge("Word / A4") }
        GlassCard { OutlinedTextField(value = content, onValueChange = { content = it }, modifier = Modifier.fillMaxWidth().heightIn(min = 310.dp), textStyle = androidx.compose.ui.text.TextStyle(fontFamily = Vazir, fontSize = 10.sp, lineHeight = 20.sp, color = Color(0xFFE8ECEE)), shape = RoundedCornerShape(13.dp), colors = TextFieldDefaults.colors(focusedContainerColor = Ink2, unfocusedContainerColor = Ink2, focusedIndicatorColor = Gold, unfocusedIndicatorColor = Border, cursorColor = Gold)) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GoldButton("ذخیره تغییرات", modifier = Modifier.weight(1f)) { onNotify("ذخیره سند در نسخه متصل فعال می‌شود") }
            OutlinedButton(onClick = { onNotify("دریافت DOCX در نسخه متصل از /documents/{id}/docx") }, shape = RoundedCornerShape(13.dp), border = BorderStroke(1.dp, Border)) { Text("دریافت Word", fontFamily = Vazir, fontSize = 9.sp, color = GoldLight) }
        }
        Text("پیش‌نویس خودکار به سامانه عدل‌ایران ارسال نمی‌شود.", color = Muted, fontFamily = Vazir, fontSize = 9.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun DeadlinesScreen(onNotify: (String) -> Unit) {
    ScreenColumn {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { ScreenHeading("تقویم پرونده", "مهلت‌های قانونی", "یادآورهای مهم پرونده را از دست ندهید.") }
            IconButton(onClick = { onNotify("فرم افزودن مهلت در نسخه متصل باز می‌شود") }) { Icon(Icons.Outlined.Add, null, tint = GoldLight) }
        }
        GlassCard {
            Row(verticalAlignment = Alignment.CenterVertically) { Text("آذر ۱۴۰۵", color = Color.White, fontFamily = Vazir, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.weight(1f)); SmallBadge("۳ مهلت فعال", gold = true) }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { listOf("ش ۱۳", "ی ۱۴", "د ۱۵", "س ۱۶", "چ ۱۷", "پ ۱۸", "ج ۱۹").forEachIndexed { index, day -> Surface(shape = RoundedCornerShape(12.dp), color = if (index == 2) Color(0x22CE9F58) else Ink2, border = BorderStroke(1.dp, if (index == 2) Color(0x66CE9F58) else Border), modifier = Modifier.weight(1f)) { Text(day, textAlign = TextAlign.Center, color = if (index == 2) GoldLight else Muted, fontFamily = Vazir, fontSize = 8.sp, modifier = Modifier.padding(vertical = 9.dp)) } } }
        }
        SectionTitle("نزدیک‌ترین مهلت‌ها")
        GlassCard {
            AppListRow(Icons.Outlined.CalendarMonth, "اعتراض به رأی غیابی", "۲ روز دیگر · ۱۴ آذر ۱۴۰۵", "امروز") { onNotify("جزئیات مهلت") }
            Divider(color = Border)
            AppListRow(Icons.Outlined.CalendarMonth, "تکمیل مدارک پرونده", "۶ روز دیگر · ۱۸ آذر ۱۴۰۵", null) { onNotify("جزئیات مهلت") }
            Divider(color = Border)
            AppListRow(Icons.Outlined.CalendarMonth, "پاسخ به اظهارنامه", "۱۲ روز دیگر · ۲۴ آذر ۱۴۰۵", null) { onNotify("جزئیات مهلت") }
        }
        InfoBanner("یادآورها روی همین دستگاه تنظیم می‌شوند؛ اعلان‌ها را در تنظیمات گوشی فعال نگه دارید.", Icons.Outlined.AccessTime)
        GoldButton("افزودن مهلت", icon = Icons.Outlined.Add, modifier = Modifier.fillMaxWidth()) { onNotify("فرم افزودن مهلت در نسخه متصل باز می‌شود") }
    }
}

@Composable
private fun PricingScreen(onNotify: (String) -> Unit) {
    ScreenColumn {
        ScreenHeading("تعرفه شفاف، بدون هزینه پنهان", "پلن مناسب خودتان را انتخاب کنید", "۳ پیام رایگان ماهانه با ساخت حساب؛ برای شروع نیازی به کارت بانکی نیست.")
        PlanCard("شهروند · رایگان", "رایگان", "۳ پیام مشاوره در ماه · راهنماهای شهروندی · استناد به قانون", false) { onNotify("پلن رایگان در نسخه متصل از API دریافت می‌شود") }
        PlanCard("پایه · ماهانه", "۱۹۵٬۰۰۰ تومان", "۱۲۰ پیام · ۱۵ پرونده · ۵ برگه آماده · پشتیبانی ایمیلی", false) { onNotify("پلن و پرداخت در نسخه متصل به API وصل می‌شود") }
        PlanCard("حرفه‌ای · ماهانه", "۴۹۰٬۰۰۰ تومان", "۵۰۰ پیام · ۵۰ پرونده · ۲۰ برگه رسمی · پشتیبانی سریع‌تر", true) { onNotify("پلن و پرداخت در نسخه متصل به API وصل می‌شود") }
        PlanCard("سازمانی · ماهانه", "۱٬۲۵۰٬۰۰۰ تومان", "پیام و برگه بدون سقف · پشتیبانی اختصاصی", false) { onNotify("پلن و پرداخت در نسخه متصل به API وصل می‌شود") }
        InfoBanner("مبالغ این نمونه از صفحه عمومی سایت برداشته شده‌اند؛ اپ نهایی باید قیمت و امکانات را از /billing/plans دریافت کند.")
        Text("۷ روز ضمانت بازگشت وجه، مطابق شرایط اعلام‌شده در سایت.", color = Muted, fontFamily = Vazir, fontSize = 9.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun PlanCard(name: String, price: String, features: String, featured: Boolean, onClick: () -> Unit) {
    Surface(shape = RoundedCornerShape(18.dp), color = Panel, border = BorderStroke(1.dp, if (featured) Color(0x99CE9F58) else Border), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) { Text(name, color = Color.White, fontFamily = Vazir, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.weight(1f)); if (featured) SmallBadge("پیشنهاد ما", gold = true) }
            Text(price, color = GoldLight, fontFamily = Vazir, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
            Text(features, color = Muted, fontFamily = Vazir, fontSize = 9.sp, lineHeight = 17.sp)
            if (featured) GoldButton("انتخاب پلن", modifier = Modifier.fillMaxWidth(), onClick = onClick) else OutlinedButton(onClick = onClick, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, Border)) { Text("مشاهده پلن", color = GoldLight, fontFamily = Vazir, fontSize = 10.sp) }
        }
    }
}

@Composable
private fun AccountScreen(onNavigate: (String) -> Unit, onNotify: (String) -> Unit) {
    ScreenColumn {
        GlassCard {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                Surface(shape = RoundedCornerShape(16.dp), color = Gold, modifier = Modifier.size(47.dp)) { Box(contentAlignment = Alignment.Center) { Text("ح", color = Ink, fontFamily = Vazir, fontWeight = FontWeight.Black, fontSize = 18.sp) } }
                Column(Modifier.weight(1f)) { Text("کاربر حق‌سنج", color = Color.White, fontFamily = Vazir, fontWeight = FontWeight.Bold, fontSize = 12.sp); Text("برای همگام‌سازی وارد شوید", color = Muted, fontFamily = Vazir, fontSize = 9.sp) }
                GoldButton("ورود", onClick = { onNavigate("login") })
            }
            Divider(color = Border)
            Row(verticalAlignment = Alignment.CenterVertically) { Text("وضعیت اشتراک", color = Muted, fontFamily = Vazir, fontSize = 9.sp, modifier = Modifier.weight(1f)); SmallBadge("رایگان · ۳ پیام ماهانه", gold = true) }
            Surface(shape = CircleShape, color = Color(0x22FFFFFF), modifier = Modifier.fillMaxWidth().height(5.dp)) { Box(Modifier.fillMaxWidth(.28f).height(5.dp).background(Gold, CircleShape)) }
            Row(verticalAlignment = Alignment.CenterVertically) { Text("۰ از ۳ پیام استفاده شده", color = Muted, fontFamily = Vazir, fontSize = 8.sp, modifier = Modifier.weight(1f)); Text("ارتقای پلن", color = GoldLight, fontFamily = Vazir, fontSize = 9.sp, modifier = Modifier.clickable { onNavigate("pricing") }) }
        }
        SectionTitle("حساب و پشتیبانی")
        GlassCard {
            AppListRow(Icons.Outlined.PersonOutline, "پروفایل و اطلاعات حساب", "نام، ایمیل و شناسه ملی", null) { onNavigate("login") }
            Divider(color = Border)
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
        OutlinedButton(onClick = { onNotify("نشست فعالی برای خروج وجود ندارد") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(13.dp), border = BorderStroke(1.dp, Border)) { Text("خروج از حساب", color = Color(0xFFE3A49B), fontFamily = Vazir, fontSize = 10.sp) }
        Text("حق‌سنج ابزار تخصصی دستیاری حقوقی است؛ در پرونده‌های حساس متن نهایی را با وکیل بررسی کنید.", color = Muted, fontFamily = Vazir, fontSize = 8.sp, textAlign = TextAlign.Center)
    }
}

@Composable
private fun LoginScreen(onNavigate: (String) -> Unit, onNotify: (String) -> Unit, onBack: () -> Unit) {
    var identifier by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 14.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth()) { IconButton(onClick = onBack) { Icon(Icons.Outlined.ArrowBack, contentDescription = "بازگشت", tint = GoldLight) } }
        Image(painterResource(R.drawable.hsai_logo), contentDescription = "لوگوی حق‌سنج", modifier = Modifier.size(70.dp))
        Text("ورود به میز کار حق‌سنج", color = Color.White, fontFamily = Vazir, fontWeight = FontWeight.ExtraBold, fontSize = 19.sp)
        Text("با ورود، گفتگوها و پرونده‌های شما همگام می‌شوند.", color = Muted, fontFamily = Vazir, fontSize = 10.sp, textAlign = TextAlign.Center)
        GlassCard {
            Row(verticalAlignment = Alignment.CenterVertically) { Text("ورود با رمز عبور", color = Color.White, fontFamily = Vazir, fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.weight(1f)); Text("عضویت جدید", color = GoldLight, fontFamily = Vazir, fontSize = 9.sp, modifier = Modifier.clickable { onNavigate("register") }) }
            Text("ایمیل یا شماره موبایل", color = GoldLight, fontFamily = Vazir, fontSize = 9.sp)
            SimpleField(identifier, { identifier = it }, "ایمیل یا شماره موبایل")
            Text("رمز عبور", color = GoldLight, fontFamily = Vazir, fontSize = 9.sp)
            OutlinedTextField(value = password, onValueChange = { password = it }, modifier = Modifier.fillMaxWidth(), singleLine = true, visualTransformation = PasswordVisualTransformation(), placeholder = { Text("رمز عبور", fontFamily = Vazir, fontSize = 10.sp, color = Muted) }, shape = RoundedCornerShape(13.dp), textStyle = androidx.compose.ui.text.TextStyle(fontFamily = Vazir, fontSize = 10.sp, color = Color.White), colors = TextFieldDefaults.colors(focusedContainerColor = Panel, unfocusedContainerColor = Panel, focusedIndicatorColor = Gold, unfocusedIndicatorColor = Border, cursorColor = Gold))
            Text("فراموشی رمز عبور؟", color = GoldLight, fontFamily = Vazir, fontSize = 9.sp, modifier = Modifier.align(Alignment.Start).clickable { onNavigate("forgot") })
            GoldButton("ورود به حساب کاربری", modifier = Modifier.fillMaxWidth()) { onNotify("ورود به API در مرحله اتصال انجام می‌شود؛ رمز واقعی را در پیش‌نمایش وارد نکنید") }
            OutlinedButton(onClick = { onNotify("ورود گوگل پس از تنظیم OAuth فعال می‌شود") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(13.dp), border = BorderStroke(1.dp, Border)) { Text("G   ورود با حساب گوگل", color = Color(0xFFE6EAEB), fontFamily = Vazir, fontSize = 10.sp) }
        }
        InfoBanner("رمز خود را فقط در اپ رسمی وارد کنید؛ پشتیبانی هرگز رمز حساب را درخواست نمی‌کند.", Icons.Outlined.Lock)
        Text("با ورود، شرایط استفاده و حریم خصوصی حق‌سنج را می‌پذیرید.", color = Muted, fontFamily = Vazir, fontSize = 8.sp, textAlign = TextAlign.Center)
    }
}

@Composable
private fun RegisterScreen(onNotify: (String) -> Unit, onBack: () -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var identifier by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    ScreenColumn {
        IconButton(onClick = onBack) { Icon(Icons.Outlined.ArrowBack, contentDescription = "بازگشت", tint = GoldLight) }
        ScreenHeading("ساخت حساب کاربری", "شروع رایگان با حق‌سنج", "۳ پیام رایگان ماهانه با ساخت حساب فعال می‌شود.")
        SimpleField(name, { name = it }, "نام و نام خانوادگی")
        SimpleField(identifier, { identifier = it }, "شماره موبایل یا ایمیل")
        OutlinedTextField(value = password, onValueChange = { password = it }, modifier = Modifier.fillMaxWidth(), singleLine = true, visualTransformation = PasswordVisualTransformation(), placeholder = { Text("رمز عبور", fontFamily = Vazir, fontSize = 10.sp, color = Muted) }, shape = RoundedCornerShape(13.dp), textStyle = androidx.compose.ui.text.TextStyle(fontFamily = Vazir, fontSize = 10.sp, color = Color.White), colors = TextFieldDefaults.colors(focusedContainerColor = Panel, unfocusedContainerColor = Panel, focusedIndicatorColor = Gold, unfocusedIndicatorColor = Border, cursorColor = Gold))
        GoldButton("ساخت حساب و شروع رایگان", modifier = Modifier.fillMaxWidth()) { onNotify("ثبت‌نام در نسخه متصل به /auth/register وصل می‌شود") }
    }
}

@Composable
private fun ForgotScreen(onNotify: (String) -> Unit, onBack: () -> Unit) {
    var email by rememberSaveable { mutableStateOf("") }
    ScreenColumn {
        IconButton(onClick = onBack) { Icon(Icons.Outlined.ArrowBack, contentDescription = "بازگشت", tint = GoldLight) }
        ScreenHeading("بازیابی دسترسی", "رمز عبورتان را فراموش کردید؟", "ایمیل حساب را وارد کنید تا راهنمای بازیابی ارسال شود.")
        SimpleField(email, { email = it }, "ایمیل حساب")
        GoldButton("ارسال راهنمای بازیابی", modifier = Modifier.fillMaxWidth()) { onNotify("در نسخه متصل، مسیر بازیابی رمز فعال می‌شود") }
    }
}

@Composable
private fun SupportScreen(onNotify: (String) -> Unit, onNavigate: (String) -> Unit) {
    var subject by rememberSaveable { mutableStateOf("") }
    var message by rememberSaveable { mutableStateOf("") }
    ScreenColumn {
        ScreenHeading("پشتیبانی حق‌سنج", "چطور می‌توانیم کمک کنیم؟", "درخواست، پیشنهاد یا پیگیری پرداخت را ثبت کنید.")
        GlassCard {
            Text("واحد مربوطه", color = GoldLight, fontFamily = Vazir, fontSize = 9.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { SmallBadge("فنی", gold = true); SmallBadge("پرداخت"); SmallBadge("شکایت") }
            Text("موضوع", color = GoldLight, fontFamily = Vazir, fontSize = 9.sp)
            SimpleField(subject, { subject = it }, "خلاصه درخواست شما")
            Text("شرح پیام", color = GoldLight, fontFamily = Vazir, fontSize = 9.sp)
            SimpleField(message, { message = it }, "جزئیات را بنویسید…", multiLine = true)
            GoldButton("ثبت درخواست پشتیبانی", modifier = Modifier.fillMaxWidth()) { onNotify("ثبت تیکت در نسخه متصل به /tickets وصل می‌شود") }
        }
        GlassCard {
            AppListRow(Icons.Outlined.SupportAgent, "تماس با پشتیبانی", "۰۲۱-۸۸۹۴۲۱۰۰ · ساعات اداری", null) { onNotify("شماره تماس پشتیبانی سایت") }
            Divider(color = Border)
            AppListRow(Icons.Outlined.HelpOutline, "راهنماهای شهروندی", "پاسخ به مسائل پرتکرار", null) { onNavigate("guides") }
        }
        InfoBanner("رمز عبور یا اطلاعات کامل کارت بانکی را در تیکت ننویسید.")
    }
}

@Composable
private fun GuidesScreen(onNavigate: (String) -> Unit) {
    val guideTitles = listOf(
        "محاسبه مهریه به نرخ روز ۱۴۰۵ و سقف ۱۱۰ سکه" to "خانواده و ارث · ۴ دقیقه",
        "معنی ابلاغیه ثنا و مهلت اعتراض" to "دادگاه و ابلاغیه · ۳ دقیقه",
        "شکایت از کلاهبرداری اینترنتی و فیشینگ" to "جرایم سایبری · ۴ دقیقه",
        "وصول چک برگشتی صیادی" to "چک و بدهی · ۴ دقیقه",
        "آموزش نوشتن اظهارنامه رسمی" to "اوراق قضایی · ۳ دقیقه",
        "پس گرفتن پول پیش خانه" to "ملک و اجاره · ۴ دقیقه"
    )
    ScreenColumn {
        ScreenHeading("دانشنامه حقوقی", "راهنمای قدم‌به‌قدم", "قانون، مهلت‌ها، مدارک و قدم اول را به زبان ساده بخوانید.")
        SearchField("جست‌وجوی موضوع…")
        GlassCard {
            guideTitles.forEachIndexed { index, pair ->
                AppListRow(Icons.Outlined.MenuBook, pair.first, pair.second, "راهنما") { onNavigate("guide") }
                if (index < guideTitles.lastIndex) Divider(color = Border)
            }
        }
        InfoBanner("راهنماهای عمومی جایگزین بررسی تخصصی پرونده نیستند.")
    }
}

@Composable
private fun GuideDetailScreen(onNavigate: (String) -> Unit) {
    ScreenColumn {
        ScreenHeading("راهنمای شهروندی · دادگاه و ابلاغیه", "معنی ابلاغیه ثنا و مهلت اعتراض")
        GlassCard {
            SmallBadge("راهنمای ۳ دقیقه‌ای", gold = true)
            Text("وقتی پیامک قضایی دریافت می‌کنید، ابتدا متن ابلاغیه را از مسیر رسمی بررسی کنید. نوع ابلاغ، تاریخ مشاهده و مهلت درج‌شده می‌تواند در اقدام بعدی اثر داشته باشد.", color = Color(0xFFE2E8EA), fontFamily = Vazir, fontSize = 10.sp, lineHeight = 20.sp)
            Divider(color = Border)
            Text("گام‌های پیشنهادی", color = GoldLight, fontFamily = Vazir, fontWeight = FontWeight.Bold, fontSize = 11.sp)
            Text("۱. نوع برگه و مرجع صادرکننده را بخوانید.\n۲. تاریخ ابلاغ و مهلت ذکرشده را یادداشت کنید.\n۳. اگر متن نامفهوم است، آن را با اطلاعات هویتی پوشانده و تحلیل کنید.", color = Muted, fontFamily = Vazir, fontSize = 9.sp, lineHeight = 19.sp)
        }
        InfoBanner("برای تصمیم درباره پرونده، متن رسمی ابلاغیه و مهلت قانونی را کنترل کنید.")
        GoldButton("پرسش درباره این موضوع", icon = Icons.Outlined.ChatBubbleOutline, modifier = Modifier.fillMaxWidth()) { onNavigate("chat") }
    }
}

@Composable
private fun PrivacyScreen(onNotify: (String) -> Unit) {
    ScreenColumn {
        ScreenHeading("امنیت و حریم خصوصی", "اطلاعات شما مهم است", "تنظیمات امنیتی و توضیح استفاده از داده‌ها.")
        GlassCard {
            AppListRow(Icons.Outlined.Security, "مدیریت نشست‌ها", "نشست‌های فعال حساب را بررسی و لغو کنید", null) { onNotify("پس از اتصال حساب از /auth/sessions/revoke-all استفاده می‌شود") }
            Divider(color = Border)
            AppListRow(Icons.Outlined.CameraAlt, "تحلیل تصویر درجا", "تصویر ارسالی طبق سیاست سرویس ذخیره نمی‌شود", null) { onNotify("سیاست رسانه از API بررسی می‌شود") }
            Divider(color = Border)
            AppListRow(Icons.Outlined.Lock, "رمز عبور", "رمز قوی انتخاب کنید و به اشتراک نگذارید", null) { onNotify("مدیریت رمز در صفحه پروفایل") }
        }
        InfoBanner("برای درخواست حذف داده یا کمک امنیتی از پشتیبانی رسمی استفاده کنید.")
        OutlinedButton(onClick = { onNotify("لغو همه نشست‌ها در نسخه متصل فعال می‌شود") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(13.dp), border = BorderStroke(1.dp, Border)) { Text("لغو همه نشست‌ها", color = GoldLight, fontFamily = Vazir, fontSize = 10.sp) }
    }
}
