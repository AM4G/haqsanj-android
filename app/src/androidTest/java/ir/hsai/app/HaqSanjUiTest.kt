package ir.hsai.app

import androidx.compose.material3.Text
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.ext.junit.runners.AndroidJUnit4
import ir.hsai.app.ui.theme.HaqSanjTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HaqSanjThemeRtlTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun haqSanjTheme_providesRtlLayoutDirection() {
        var observedDirection: LayoutDirection? = null

        composeRule.setContent {
            HaqSanjTheme {
                observedDirection = LocalLayoutDirection.current
                Text("حق‌سنج")
            }
        }

        composeRule.waitForIdle()
        assertEquals(LayoutDirection.Rtl, observedDirection)
        composeRule.onNodeWithText("حق‌سنج").assertIsDisplayed()
    }
}

@RunWith(AndroidJUnit4::class)
class HaqSanjUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun resetToGuestState() {
        val app = composeRule.activity.application as HaqSanjApplication
        composeRule.runOnUiThread {
            app.container.appState.clearSessionLocal()
        }
        composeRule.waitForIdle()
    }

    @Test
    fun topBar_showsPersianAccessibilityLabels_andOrdersActionsForRtl() {
        val menuNode = composeRule.onNodeWithContentDescription("باز کردن منو")
        val toolsNode = composeRule.onNodeWithContentDescription("ابزارهای حقوقی")
        val newChatNode = composeRule.onNodeWithContentDescription("گفتگوی جدید")

        menuNode.assertIsDisplayed()
        toolsNode.assertIsDisplayed()
        newChatNode.assertIsDisplayed()

        val menuBounds = menuNode.fetchSemanticsNode().boundsInRoot
        val toolsBounds = toolsNode.fetchSemanticsNode().boundsInRoot
        val newChatBounds = newChatNode.fetchSemanticsNode().boundsInRoot

        // In RTL, the leading menu button sits on the right while trailing action buttons sit to its left.
        assertTrue(
            "Expected menu button (${menuBounds.left}) to be placed to the right of tools button (${toolsBounds.right}) in RTL",
            menuBounds.left >= toolsBounds.right
        )
        assertTrue(
            "Expected tools button (${toolsBounds.left}) to be placed to the right of new-chat button (${newChatBounds.right}) in RTL",
            toolsBounds.left >= newChatBounds.right
        )
    }

    @Test
    fun drawerAndTopBarToolsNavigation_opensToolsScreenAndReturnsCleanly() {
        composeRule.onNodeWithContentDescription("باز کردن منو").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("ابزارهای حقوقی").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("همه خدمات در یک اپ").assertIsDisplayed()
        composeRule.onNodeWithText("تحلیل ابلاغیه").assertIsDisplayed()
        composeRule.onNodeWithText("تمام ابزارها به سامانه رسمی حق‌سنج متصل هستند.")
            .performScrollTo()
            .assertIsDisplayed()

        composeRule.onNodeWithContentDescription("بازگشت").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("سلام، چطور کمکتان کنم؟").assertIsDisplayed()

        // Verify TopBar Tools shortcut also opens ToolsScreen and Back returns to Chat.
        composeRule.onNodeWithContentDescription("ابزارهای حقوقی").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("همه خدمات در یک اپ").assertIsDisplayed()

        composeRule.onNodeWithContentDescription("بازگشت").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("سلام، چطور کمکتان کنم؟").assertIsDisplayed()
    }

    @Test
    fun authScreens_loginShowsGoogleAndForgotLink_andRegisterValidatesShortPassword() {
        composeRule.onNodeWithText(
            "برای ارسال پیام نامحدود و ذخیره گفتگوها، وارد حساب کاربری شوید."
        ).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("ورود به میز کار حق‌سنج").assertIsDisplayed()
        composeRule.onNodeWithText("ورود به حساب کاربری").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("ورود با حساب گوگل", substring = true)
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText("فراموشی رمز عبور؟").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithText("عضویت جدید").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("شروع رایگان با حق‌سنج").assertIsDisplayed()

        composeRule.onNodeWithText("نام و نام خانوادگی")
            .performScrollTo()
            .performTextInput("علی رضایی")
        composeRule.onNodeWithText("example@mail.com یا 0912...")
            .performScrollTo()
            .performTextInput("ali@example.com")
        composeRule.onNodeWithText("حداقل ۸ کاراکتر")
            .performScrollTo()
            .performTextInput("1234567")

        composeRule.onNodeWithText("ali@example.com").assertExists()

        composeRule.onNodeWithText("ساخت حساب و شروع رایگان")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("رمز عبور باید حداقل ۸ کاراکتر باشد")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun accountScreen_guestState_showsLoginCtaAndHidesSubscriptionQuotaBar() {
        composeRule.onNodeWithContentDescription("باز کردن منو").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("پروفایل و تنظیمات")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("حساب من").assertIsDisplayed()
        composeRule.onNodeWithText("به حق‌سنج خوش آمدید").assertIsDisplayed()
        composeRule.onNodeWithText("ورود به حساب").assertIsDisplayed()
        composeRule.onNodeWithText("ساخت حساب").assertIsDisplayed()

        composeRule.onNodeWithText("وضعیت اشتراک").assertDoesNotExist()
        composeRule.onNodeWithText("مدیریت اشتراک").assertDoesNotExist()
        composeRule.onNodeWithText("پیام استفاده شده", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("خروج از حساب").assertDoesNotExist()
    }

    @Test
    fun chatScreen_starterChipsAndComposer_renderWithoutOverlap() {
        val chip1 = composeRule.onNodeWithText("پس گرفتن پول پیش")
        val chip2 = composeRule.onNodeWithText("معنی ابلاغیه ثنا")
        val chip3 = composeRule.onNodeWithText("تنظیم اظهارنامه")
        val composer = composeRule.onNodeWithText("سؤال حقوقی‌تان را بنویسید…")
        val disclaimer = composeRule.onNodeWithText("پاسخ هوشمند جایگزین بررسی وکیل در پرونده‌های حساس نیست.")

        chip1.assertIsDisplayed()
        chip2.assertIsDisplayed()
        chip3.performScrollTo().assertIsDisplayed()
        composer.assertIsDisplayed()
        disclaimer.assertIsDisplayed()

        composeRule.onNodeWithContentDescription("تحلیل تصویر").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("ورودی صوتی").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("ارسال").assertIsDisplayed()

        val topBarBounds = composeRule.onNodeWithContentDescription("باز کردن منو")
            .fetchSemanticsNode().boundsInRoot
        val chipBounds = chip1.fetchSemanticsNode().boundsInRoot
        val composerBounds = composer.fetchSemanticsNode().boundsInRoot
        val disclaimerBounds = disclaimer.fetchSemanticsNode().boundsInRoot

        assertTrue("Composer must have positive size", composerBounds.width > 0f && composerBounds.height > 0f)
        assertTrue(
            "Top bar (${topBarBounds.bottom}) must not overlap starter chips (${chipBounds.top})",
            topBarBounds.bottom <= chipBounds.top
        )
        assertTrue(
            "Starter chips (${chipBounds.bottom}) must not overlap chat composer (${composerBounds.top})",
            chipBounds.bottom <= composerBounds.top
        )
        assertTrue(
            "Chat composer (${composerBounds.bottom}) must not overlap disclaimer (${disclaimerBounds.top})",
            composerBounds.bottom <= disclaimerBounds.top
        )

        val sendButton = composeRule.onNode(
            hasClickAction() and hasAnyDescendant(hasContentDescription("ارسال"))
        )
        sendButton.assertIsNotEnabled()

        composer.performTextInput("مهریه چیست؟")
        composeRule.waitForIdle()

        composeRule.onNodeWithText("مهریه چیست؟").assertIsDisplayed()
        sendButton.assertIsEnabled()
    }
}
