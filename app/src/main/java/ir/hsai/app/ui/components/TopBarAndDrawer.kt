package ir.hsai.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ir.hsai.app.R
import ir.hsai.app.ui.navigation.Routes
import ir.hsai.app.ui.theme.CardBorderSubtle
import ir.hsai.app.ui.theme.Gold
import ir.hsai.app.ui.theme.GoldSoft
import ir.hsai.app.ui.theme.Ink
import ir.hsai.app.ui.theme.TextMain
import ir.hsai.app.ui.theme.TextMuted
import ir.hsai.app.ui.theme.WarningBg

@Composable
fun HsaTopBar(
    currentBaseRoute: String,
    title: String,
    onBack: () -> Unit,
    onNavigate: (String) -> Unit,
    onMenu: () -> Unit,
    onNewChat: () -> Unit
) {
    val isChat = Routes.isChatRoute(currentBaseRoute)
    Surface(
        color = Ink.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, CardBorderSubtle),
        shadowElevation = 5.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(62.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onMenu) {
                Icon(
                    imageVector = Icons.Outlined.Menu,
                    contentDescription = "باز کردن منو",
                    tint = TextMain
                )
            }
            if (!isChat) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "بازگشت",
                        tint = GoldSoft
                    )
                }
            }
            if (isChat) {
                Image(
                    painter = painterResource(R.drawable.hsai_logo),
                    contentDescription = "لوگوی حق‌سنج",
                    modifier = Modifier.size(34.dp),
                    contentScale = ContentScale.Fit
                )
                Spacer(Modifier.width(8.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isChat) "حق‌سنج" else title,
                    color = TextMain,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isChat) "دستیار حقوقی هوشمند" else "میز کار حقوقی",
                    color = TextMuted,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = { onNavigate(Routes.TOOLS) }) {
                Icon(
                    imageVector = Icons.Outlined.GridView,
                    contentDescription = "ابزارهای حقوقی",
                    tint = if (currentBaseRoute == Routes.TOOLS) Gold else GoldSoft
                )
            }
            if (isChat) {
                IconButton(onClick = onNewChat) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = "گفتگوی جدید",
                        tint = GoldSoft
                    )
                }
            } else {
                IconButton(onClick = { onNavigate(Routes.ACCOUNT) }) {
                    Icon(
                        imageVector = Icons.Outlined.PersonOutline,
                        contentDescription = "حساب کاربری",
                        tint = if (currentBaseRoute == Routes.ACCOUNT) GoldSoft else Color(0xFFCAD4D7)
                    )
                }
            }
        }
    }
}

@Composable
fun AppDrawer(
    currentBaseRoute: String,
    isLoggedIn: Boolean,
    userName: String,
    onNewChat: () -> Unit,
    onNavigate: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Image(
                painter = painterResource(R.drawable.hsai_logo),
                contentDescription = "لوگوی حق‌سنج",
                modifier = Modifier.size(44.dp)
            )
            Column {
                Text(
                    text = "حق‌سنج",
                    color = TextMain,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = if (isLoggedIn) userName.ifBlank { "کاربر حق‌سنج" } else "میز کار حقوقی شما",
                    color = TextMuted,
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }

        DrawerAction(
            icon = Icons.Outlined.Add,
            label = "گفتگوی جدید",
            onClick = onNewChat
        )

        DrawerSectionHeader("گفتگو و پرونده")
        DrawerItem(
            icon = Icons.Outlined.ChatBubbleOutline,
            label = "گفتگوهای من",
            selected = currentBaseRoute == Routes.CONVERSATIONS,
            onClick = { onNavigate(Routes.CONVERSATIONS) }
        )
        DrawerItem(
            icon = Icons.Outlined.GridView,
            label = "ابزارهای حقوقی",
            selected = currentBaseRoute == Routes.TOOLS,
            onClick = { onNavigate(Routes.TOOLS) }
        )
        DrawerItem(
            icon = Icons.Outlined.CameraAlt,
            label = "تحلیل ابلاغیه و قرارداد",
            selected = currentBaseRoute == Routes.SCANNER,
            onClick = { onNavigate(Routes.SCANNER) }
        )
        DrawerItem(
            icon = Icons.Outlined.Description,
            label = "اوراق و اسناد",
            selected = currentBaseRoute == Routes.DOCUMENTS ||
                currentBaseRoute == Routes.NEW_DOC ||
                currentBaseRoute == Routes.DOC_DETAIL,
            onClick = { onNavigate(Routes.DOCUMENTS) }
        )

        DrawerSectionHeader("دانش و پیگیری")
        DrawerItem(
            icon = Icons.AutoMirrored.Outlined.MenuBook,
            label = "جست‌وجوی قوانین",
            selected = currentBaseRoute == Routes.LAWS || currentBaseRoute == Routes.ARTICLE,
            onClick = { onNavigate(Routes.LAWS) }
        )
        DrawerItem(
            icon = Icons.Outlined.CalendarMonth,
            label = "مهلت‌های قانونی",
            selected = currentBaseRoute == Routes.DEADLINES,
            onClick = { onNavigate(Routes.DEADLINES) }
        )
        DrawerItem(
            icon = Icons.AutoMirrored.Outlined.HelpOutline,
            label = "راهنماهای شهروندی",
            selected = currentBaseRoute == Routes.GUIDES || currentBaseRoute == Routes.GUIDE_DETAIL,
            onClick = { onNavigate(Routes.GUIDES) }
        )

        DrawerSectionHeader("حساب و پشتیبانی")
        DrawerItem(
            icon = Icons.Outlined.CreditCard,
            label = "اشتراک و تعرفه",
            selected = currentBaseRoute == Routes.PRICING,
            onClick = { onNavigate(Routes.PRICING) }
        )
        DrawerItem(
            icon = Icons.Outlined.SupportAgent,
            label = "پشتیبانی و تیکت",
            selected = currentBaseRoute == Routes.SUPPORT,
            onClick = { onNavigate(Routes.SUPPORT) }
        )
        DrawerItem(
            icon = Icons.Outlined.PersonOutline,
            label = "پروفایل و تنظیمات",
            selected = currentBaseRoute == Routes.ACCOUNT || currentBaseRoute == Routes.PRIVACY,
            onClick = { onNavigate(Routes.ACCOUNT) }
        )

        Spacer(Modifier.height(10.dp))
        InfoBanner("متصل به API رسمی hsai.ir · پاسخ‌های مستند به قانون")
    }
}

@Composable
private fun DrawerSectionHeader(text: String) {
    Text(
        text = text,
        color = TextMuted,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = 10.dp, top = 12.dp, bottom = 4.dp)
    )
}

@Composable
private fun DrawerAction(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(15.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(15.dp),
        color = WarningBg,
        border = BorderStroke(1.dp, Gold.copy(alpha = 0.45f)),
        shadowElevation = 4.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(icon, contentDescription = null, tint = GoldSoft, modifier = Modifier.size(20.dp))
            Text(
                text = label,
                color = GoldSoft,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun DrawerItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(13.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(13.dp),
        color = if (selected) WarningBg else Color.Transparent,
        border = if (selected) BorderStroke(1.dp, Gold.copy(alpha = 0.45f)) else null
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) GoldSoft else Color(0xFFB9C6CB),
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                color = if (selected) GoldSoft else TextMain.copy(alpha = 0.9f),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.Outlined.ChevronLeft,
                contentDescription = null,
                tint = if (selected) GoldSoft else TextMuted,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
