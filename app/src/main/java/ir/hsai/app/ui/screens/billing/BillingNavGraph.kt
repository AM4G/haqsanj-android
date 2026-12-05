package ir.hsai.app.ui.screens.billing

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import ir.hsai.app.AppContainer
import ir.hsai.app.BillingPlan
import ir.hsai.app.BillingStatus
import ir.hsai.app.DeepLinkEvent
import ir.hsai.app.ui.components.AppListRow
import ir.hsai.app.ui.components.ConfirmDialog
import ir.hsai.app.ui.components.ErrorRetryCard
import ir.hsai.app.ui.components.GlassCard
import ir.hsai.app.ui.components.GoldButton
import ir.hsai.app.ui.components.InfoBanner
import ir.hsai.app.ui.components.JalaliDateUtils
import ir.hsai.app.ui.components.ScreenColumn
import ir.hsai.app.ui.components.ScreenHeading
import ir.hsai.app.ui.components.SectionTitle
import ir.hsai.app.ui.components.SkeletonListPlaceholder
import ir.hsai.app.ui.components.SmallBadge
import ir.hsai.app.ui.components.formatToman
import ir.hsai.app.ui.components.toPersianDigits
import ir.hsai.app.ui.navigation.AppNavigationActions
import ir.hsai.app.ui.navigation.Routes
import ir.hsai.app.ui.theme.CardBorder
import ir.hsai.app.ui.theme.CardBorderSubtle
import ir.hsai.app.ui.theme.Danger
import ir.hsai.app.ui.theme.Gold
import ir.hsai.app.ui.theme.GoldSoft
import ir.hsai.app.ui.theme.Ink
import ir.hsai.app.ui.theme.Panel
import ir.hsai.app.ui.theme.Success
import ir.hsai.app.ui.theme.TextMain
import ir.hsai.app.ui.theme.TextMuted
import kotlinx.coroutines.launch

fun NavGraphBuilder.billingNavGraph(
    navActions: AppNavigationActions,
    container: AppContainer,
    onNotify: (String) -> Unit
) {
    composable(Routes.PRICING) {
        PricingRouteScreen(
            container = container,
            navActions = navActions,
            onNotify = onNotify
        )
    }

    composable(Routes.ACCOUNT) {
        AccountRouteScreen(
            container = container,
            navActions = navActions,
            onNotify = onNotify
        )
    }
}

@Composable
private fun PricingRouteScreen(
    container: AppContainer,
    navActions: AppNavigationActions,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isLoggedIn by container.appState.isLoggedIn.collectAsState()

    var plans by remember { mutableStateOf<List<BillingPlan>>(emptyList()) }
    var myBilling by remember { mutableStateOf<BillingStatus?>(null) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reloadNonce by remember { mutableIntStateOf(0) }
    var checkingOutSlug by remember { mutableStateOf<String?>(null) }
    var verificationMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(reloadNonce, isLoggedIn) {
        loading = true
        error = null
        val plansRes = container.apiClient.fetchBillingPlans()
        if (plansRes.ok && plansRes.data != null) {
            plans = plansRes.data
            error = null
        } else {
            error = plansRes.error ?: "خطا در دریافت پلن‌ها"
        }
        if (isLoggedIn) {
            val billingRes = container.apiClient.fetchMyBilling()
            if (billingRes.ok && billingRes.data != null) {
                myBilling = billingRes.data
            }
        } else {
            myBilling = null
        }
        loading = false
    }

    LaunchedEffect(Unit) {
        container.appState.deepLinkEvents.collect { event ->
            if (event is DeepLinkEvent.BillingCallback) {
                container.appState.refreshMe()
                val billingRes = container.apiClient.fetchMyBilling()
                if (billingRes.ok && billingRes.data != null) {
                    myBilling = billingRes.data
                    if (billingRes.data.hasActivePlan) {
                        val msg = "اشتراک «${billingRes.data.planName}» با موفقیت تایید و فعال شد."
                        verificationMessage = msg
                        onNotify(msg)
                    } else {
                        val msg = "بازگشت از درگاه پرداخت ثبت شد و وضعیت اشتراک بررسی گردید."
                        verificationMessage = msg
                        onNotify(msg)
                    }
                } else {
                    val msg = "بازگشت از درگاه پرداخت ثبت شد؛ وضعیت اشتراک به‌روزرسانی شد."
                    verificationMessage = msg
                    onNotify(msg)
                }
            }
        }
    }

    ScreenColumn {
        ScreenHeading(
            eyebrow = "تعرفه شفاف، بدون هزینه پنهان",
            title = "پلن مناسب خودتان را انتخاب کنید",
            description = "قیمت‌ها و امکانات به‌صورت زنده از سرور حق‌سنج دریافت می‌شوند."
        )

        if (!verificationMessage.isNullOrBlank()) {
            InfoBanner(
                text = verificationMessage!!,
                icon = Icons.Outlined.Verified,
                green = myBilling?.hasActivePlan == true
            )
        }

        val activeBilling = myBilling
        if (isLoggedIn && activeBilling != null && activeBilling.hasActivePlan) {
            val expiresFormatted = activeBilling.expiresAt
                .takeIf { it.isNotBlank() }
                ?.let { JalaliDateUtils.formatJalaliDate(it) }
            val activeText = buildString {
                append("اشتراک فعال شما: «${activeBilling.planName}»")
                if (!expiresFormatted.isNullOrBlank()) {
                    append(" · اعتبار تا $expiresFormatted")
                }
                if (activeBilling.messageLimit > 0) {
                    append(" · سهمیه پیام: ${toPersianDigits(activeBilling.usedMessages)} از ${toPersianDigits(activeBilling.messageLimit)}")
                }
            }
            InfoBanner(
                text = activeText,
                icon = Icons.Outlined.Verified,
                green = true
            )
        }

        if (loading) {
            SkeletonListPlaceholder(count = 3)
        } else if (error != null) {
            ErrorRetryCard(message = error!!) { reloadNonce++ }
        } else if (plans.isEmpty()) {
            InfoBanner("در حال حاضر پلن فعالی یافت نشد.")
        } else {
            plans.forEach { plan ->
                val formattedPrice = if (plan.priceToman <= 0L) "رایگان" else formatToman(plan.priceToman)
                val formattedOriginal = if (plan.originalPriceToman > plan.priceToman) {
                    formatToman(plan.originalPriceToman)
                } else {
                    null
                }
                val isCurrentPlan = activeBilling?.hasActivePlan == true &&
                    activeBilling.planSlug.equals(plan.slug, ignoreCase = true) &&
                    plan.slug.isNotBlank()

                PlanCard(
                    name = plan.name,
                    price = formattedPrice,
                    originalPrice = formattedOriginal,
                    description = plan.description,
                    features = plan.features,
                    featured = plan.isPopular,
                    badge = if (isCurrentPlan && plan.badgeText.isBlank()) "پلن فعلی" else plan.badgeText,
                    isCurrentPlan = isCurrentPlan,
                    loading = checkingOutSlug == plan.slug,
                    enabled = checkingOutSlug == null
                ) {
                    if (!isLoggedIn) {
                        onNotify("برای خرید اشتراک ابتدا وارد حساب شوید")
                        navActions.toLogin()
                        return@PlanCard
                    }
                    if (checkingOutSlug != null) return@PlanCard
                    checkingOutSlug = plan.slug
                    scope.launch {
                        val res = container.apiClient.checkoutPlan(plan.slug)
                        checkingOutSlug = null
                        if (res.ok && !res.data.isNullOrBlank()) {
                            container.openCustomTabOrBrowser(context, res.data, onNotify)
                        } else {
                            onNotify(res.error ?: "خطا در اتصال به درگاه پرداخت")
                        }
                    }
                }
            }
        }
        Text(
            text = "۷ روز ضمانت بازگشت وجه، مطابق شرایط اعلام‌شده در سایت.",
            color = TextMuted,
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun PlanCard(
    name: String,
    price: String,
    originalPrice: String?,
    description: String,
    features: List<String>,
    featured: Boolean,
    badge: String,
    isCurrentPlan: Boolean,
    loading: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Panel,
        border = BorderStroke(
            width = if (featured || isCurrentPlan) 1.5.dp else 1.dp,
            color = when {
                isCurrentPlan -> Success.copy(alpha = 0.65f)
                featured -> Gold.copy(alpha = 0.65f)
                else -> CardBorder
            }
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = name,
                    color = TextMain,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                if (badge.isNotBlank()) {
                    SmallBadge(badge, gold = featured && !isCurrentPlan)
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = price,
                    color = GoldSoft,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold
                )
                if (!originalPrice.isNullOrBlank()) {
                    Text(
                        text = originalPrice,
                        color = TextMuted,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            textDecoration = TextDecoration.LineThrough
                        )
                    )
                }
            }
            if (description.isNotBlank()) {
                Text(
                    text = toPersianDigits(description),
                    color = TextMain.copy(alpha = 0.88f),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            if (features.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    features.forEach { feature ->
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = Success,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(16.dp)
                            )
                            Text(
                                text = toPersianDigits(feature),
                                color = TextMuted,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
            if (featured) {
                GoldButton(
                    text = if (loading) "در حال انتقال..." else "انتخاب و پرداخت",
                    loading = loading,
                    enabled = enabled,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onClick
                )
            } else {
                OutlinedButton(
                    onClick = onClick,
                    enabled = enabled,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, CardBorder)
                ) {
                    if (loading) {
                        CircularProgressIndicator(
                            color = GoldSoft,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        text = if (loading) "در حال انتقال..." else "انتخاب پلن",
                        color = GoldSoft,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun AccountRouteScreen(
    container: AppContainer,
    navActions: AppNavigationActions,
    onNotify: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val isLoggedIn by container.appState.isLoggedIn.collectAsState()
    val profile by container.appState.userProfile.collectAsState()

    var showLogoutConfirm by remember { mutableStateOf(false) }
    var loggingOut by remember { mutableStateOf(false) }

    LaunchedEffect(isLoggedIn) {
        if (isLoggedIn) {
            container.appState.refreshMe()
        }
    }

    val progress = if (profile.usedMessages <= 0 || profile.messageLimit <= 0) {
        0f
    } else {
        (profile.usedMessages.toFloat() / profile.messageLimit.toFloat()).coerceIn(0f, 1f)
    }

    if (showLogoutConfirm) {
        ConfirmDialog(
            title = "خروج از حساب کاربری",
            message = "آیا مطمئن هستید که می‌خواهید از حساب کاربری خود خارج شوید؟",
            confirmLabel = "خروج از حساب",
            dismissLabel = "انصراف",
            isDestructive = true,
            onConfirm = {
                if (loggingOut) return@ConfirmDialog
                showLogoutConfirm = false
                loggingOut = true
                scope.launch {
                    container.apiClient.logout()
                    container.appState.clearSessionLocal()
                    loggingOut = false
                    onNotify("از حساب کاربری خارج شدید")
                }
            },
            onDismiss = { showLogoutConfirm = false }
        )
    }

    ScreenColumn {
        if (!isLoggedIn) {
            GlassCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Gold,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "ح",
                                color = Ink,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "به حق‌سنج خوش آمدید",
                            color = TextMain,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "برای همگام‌سازی گفتگوها، اسناد، مهلت‌ها و اشتراک وارد حساب شوید.",
                            color = TextMuted,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GoldButton(
                        text = "ورود به حساب",
                        modifier = Modifier.weight(1f),
                        onClick = { navActions.toLogin() }
                    )
                    OutlinedButton(
                        onClick = { navActions.toRegister() },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, CardBorder)
                    ) {
                        Text(
                            text = "ساخت حساب",
                            color = GoldSoft,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        } else {
            GlassCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Gold,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = profile.name.firstOrNull()?.toString() ?: "ح",
                                color = Ink,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = profile.name.ifBlank { "کاربر حق‌سنج" },
                            color = TextMain,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        val contact = profile.email.ifBlank { profile.phone }
                        if (contact.isNotBlank()) {
                            Text(
                                text = toPersianDigits(contact),
                                color = TextMuted,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }

                HorizontalDivider(color = CardBorderSubtle)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "وضعیت اشتراک",
                        color = TextMuted,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    SmallBadge(profile.planName, gold = true)
                }
                Surface(
                    shape = CircleShape,
                    color = Color(0x22FFFFFF),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                ) {
                    if (progress > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress)
                                .height(6.dp)
                                .background(Gold, CircleShape)
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${toPersianDigits(profile.usedMessages)} از ${toPersianDigits(profile.messageLimit)} پیام استفاده شده",
                        color = TextMuted,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "مدیریت اشتراک",
                        color = GoldSoft,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { navActions.toPricing() }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    )
                }
            }
        }

        SectionTitle("حساب و پشتیبانی")
        GlassCard {
            AppListRow(
                icon = Icons.Outlined.CreditCard,
                title = "اشتراک و تعرفه",
                subtitle = "پلن‌ها، سهمیه و پرداخت آنلاین"
            ) { navActions.toPricing() }
            HorizontalDivider(color = CardBorderSubtle)
            AppListRow(
                icon = Icons.Outlined.Description,
                title = "اسناد ذخیره‌شده",
                subtitle = "اوراق و قراردادهای من"
            ) { navActions.toDocuments() }
            HorizontalDivider(color = CardBorderSubtle)
            AppListRow(
                icon = Icons.Outlined.CalendarMonth,
                title = "مهلت‌های من",
                subtitle = "تقویم شمسی و یادآورها"
            ) { navActions.toDeadlines() }
            HorizontalDivider(color = CardBorderSubtle)
            AppListRow(
                icon = Icons.Outlined.SupportAgent,
                title = "پشتیبانی و تیکت‌ها",
                subtitle = "ثبت درخواست یا پیگیری پاسخ"
            ) { navActions.toSupport() }
            HorizontalDivider(color = CardBorderSubtle)
            AppListRow(
                icon = Icons.Outlined.Security,
                title = "حریم خصوصی و امنیت",
                subtitle = "مدیریت نشست‌ها و اطلاعات"
            ) { navActions.toPrivacy() }
        }

        if (isLoggedIn) {
            OutlinedButton(
                onClick = { showLogoutConfirm = true },
                enabled = !loggingOut,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                shape = RoundedCornerShape(13.dp),
                border = BorderStroke(1.dp, CardBorder)
            ) {
                if (loggingOut) {
                    CircularProgressIndicator(
                        color = Danger,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = if (loggingOut) "در حال خروج..." else "خروج از حساب",
                    color = Danger,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }

        Text(
            text = "حق‌سنج ابزار تخصصی دستیاری حقوقی است؛ در پرونده‌های حساس متن نهایی را با وکیل بررسی کنید.",
            color = TextMuted,
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
