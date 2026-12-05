package ir.hsai.app.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import ir.hsai.app.AppContainer
import ir.hsai.app.DeepLinkEvent
import ir.hsai.app.ui.components.AppDrawer
import ir.hsai.app.ui.components.HsaTopBar
import ir.hsai.app.ui.screens.auth.authNavGraph
import ir.hsai.app.ui.screens.billing.billingNavGraph
import ir.hsai.app.ui.screens.chat.chatNavGraph
import ir.hsai.app.ui.screens.deadlines.deadlinesNavGraph
import ir.hsai.app.ui.screens.documents.documentsNavGraph
import ir.hsai.app.ui.screens.support.supportNavGraph
import ir.hsai.app.ui.screens.tools.toolsNavGraph
import ir.hsai.app.ui.theme.GoldSoft
import ir.hsai.app.ui.theme.Ink
import ir.hsai.app.ui.theme.Panel
import ir.hsai.app.ui.theme.PanelElevated
import ir.hsai.app.ui.theme.TextMain
import kotlinx.coroutines.launch
import kotlinx.coroutines.yield

@Composable
fun HaqSanjNavHost(container: AppContainer) {
    val navController = rememberNavController()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val isLoggedIn by container.appState.isLoggedIn.collectAsState()
    val userProfile by container.appState.userProfile.collectAsState()

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val currentBaseRoute = Routes.baseRoute(currentRoute)
    val isAuthRoute = Routes.isAuthRoute(currentBaseRoute)
    val isChatRoute = Routes.isChatRoute(currentBaseRoute)
    val title = Routes.titleForRoute(currentBaseRoute)

    val navActions = remember(navController, container) {
        AppNavigationActions(
            navController = navController,
            onNewChatRequested = { container.appState.triggerNewChat() }
        )
    }

    fun notify(message: String) {
        if (message.isBlank()) return
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(
                message = message,
                duration = SnackbarDuration.Short
            )
        }
    }

    LaunchedEffect(Unit) {
        container.appState.refreshConfig()
        container.appState.refreshMe()
    }

    LaunchedEffect(Unit) {
        container.appState.deepLinkEvents.collect { event ->
            yield()
            container.appState.resetDeepLinkReplay()
            when (event) {
                is DeepLinkEvent.GoogleAuthCallback -> {
                    val expectedNonce = container.sessionManager.consumeOAuthNonce()
                    if (!event.error.isNullOrBlank()) {
                        notify("ورود با گوگل ناموفق بود: ${event.error}")
                    } else if (!event.code.isNullOrBlank()) {
                        if (expectedNonce.isNullOrBlank() || event.nonce.isNullOrBlank() || expectedNonce != event.nonce) {
                            notify("نشست امنیتی ورود با گوگل معتبر نیست؛ دوباره تلاش کنید")
                        } else {
                            val res = container.apiClient.exchangeGoogleAuthCode(
                                code = event.code,
                                nonce = event.nonce
                            )
                            if (res.ok && res.data != null) {
                                container.appState.setLoggedInSession(
                                    accessToken = res.data.first,
                                    refreshToken = container.sessionManager.refreshToken,
                                    profile = res.data.second
                                )
                                container.appState.refreshMe()
                                val displayName = container.appState.userProfile.value.name
                                    .ifBlank { res.data.second.name }
                                notify("خوش آمدید، $displayName")
                                if (Routes.isAuthRoute(Routes.baseRoute(navController.currentDestination?.route))) {
                                    navActions.popAuthFlowOrChat()
                                }
                            } else {
                                notify(res.error ?: "خطا در تکمیل ورود با گوگل")
                            }
                        }
                    } else {
                        notify("درخواست ورود با گوگل نامعتبر یا ناقص است")
                    }
                }
                is DeepLinkEvent.BillingCallback -> {
                    if (Routes.baseRoute(navController.currentDestination?.route) != Routes.PRICING) {
                        container.appState.refreshMe()
                        val billingRes = container.apiClient.fetchMyBilling()
                        if (billingRes.ok && billingRes.data?.hasActivePlan == true) {
                            notify("اشتراک «${billingRes.data.planName}» با موفقیت فعال شد")
                        } else {
                            notify("بازگشت از درگاه پرداخت ثبت شد؛ وضعیت اشتراک به‌روزرسانی شد")
                        }
                    }
                }
            }
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = !isAuthRoute,
        scrimColor = androidx.compose.material3.MaterialTheme.colorScheme.scrim,
        drawerContent = {
            ModalDrawerSheet(
                modifier = Modifier.width(308.dp),
                drawerContainerColor = Panel,
                drawerContentColor = TextMain
            ) {
                AppDrawer(
                    currentBaseRoute = currentBaseRoute,
                    isLoggedIn = isLoggedIn,
                    userName = userProfile.name,
                    onNewChat = {
                        scope.launch { drawerState.close() }
                        navActions.toNewChat()
                    },
                    onNavigate = { destination ->
                        scope.launch { drawerState.close() }
                        navActions.navigate(destination)
                    }
                )
            }
        }
    ) {
        Scaffold(
            containerColor = Ink,
            contentWindowInsets = WindowInsets.safeDrawing.only(
                WindowInsetsSides.Top + WindowInsetsSides.Horizontal
            ),
            topBar = {
                if (!isAuthRoute) {
                    HsaTopBar(
                        currentBaseRoute = currentBaseRoute,
                        title = title,
                        onBack = { navActions.popBackOrChat() },
                        onNavigate = { dest -> navActions.navigate(dest) },
                        onMenu = { scope.launch { drawerState.open() } },
                        onNewChat = { navActions.toNewChat() }
                    )
                }
            },
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(bottom = if (isChatRoute) 88.dp else 12.dp)
                ) { data ->
                    Snackbar(
                        snackbarData = data,
                        shape = RoundedCornerShape(14.dp),
                        containerColor = PanelElevated,
                        contentColor = TextMain,
                        actionColor = GoldSoft
                    )
                }
            }
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Ink)
                    .padding(padding)
            ) {
                NavHost(
                    navController = navController,
                    startDestination = Routes.CHAT_PATTERN,
                    modifier = Modifier.fillMaxSize()
                ) {
                    chatNavGraph(
                        navActions = navActions,
                        container = container,
                        onNotify = ::notify
                    )
                    authNavGraph(
                        navActions = navActions,
                        container = container,
                        onNotify = ::notify
                    )
                    toolsNavGraph(
                        navActions = navActions,
                        container = container,
                        onNotify = ::notify
                    )
                    documentsNavGraph(
                        navActions = navActions,
                        container = container,
                        onNotify = ::notify
                    )
                    deadlinesNavGraph(
                        navActions = navActions,
                        container = container,
                        onNotify = ::notify
                    )
                    billingNavGraph(
                        navActions = navActions,
                        container = container,
                        onNotify = ::notify
                    )
                    supportNavGraph(
                        navActions = navActions,
                        container = container,
                        onNotify = ::notify
                    )
                }
            }
        }
    }
}
