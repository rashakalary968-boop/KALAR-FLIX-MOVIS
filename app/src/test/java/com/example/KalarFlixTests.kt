package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppPreferences
import com.example.data.model.SubscriptionPlan
import com.example.data.model.SubscriptionRecord
import com.example.data.model.UserProfile
import com.example.data.model.UserSession
import com.example.data.repository.AccountRepository
import com.example.data.repository.AuthRepository
import com.example.domain.EntitlementChecker
import com.example.domain.UiState
import com.example.navigation.MainTab
import com.example.navigation.Routes
import com.example.ui.components.FloatingGlassBottomBar
import com.example.ui.screens.AccountScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.CinemaRed
import com.example.ui.theme.KalarFlixTheme
import com.example.ui.theme.KurdishSoraniStrings
import com.example.ui.theme.LuxuryGold
import com.example.ui.theme.ObsidianBlack
import com.example.ui.viewmodel.AccountDashboardData
import com.example.ui.viewmodel.AccountViewModel
import com.example.ui.viewmodel.AuthViewModel
import com.example.utils.DateUtils
import com.example.utils.ErrorMapper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class KalarFlixTests {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `app name matches KALAR FLIX MOVIS`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("KALAR FLIX MOVIS", context.getString(R.string.app_name))
    }

    @Test
    fun `kurdish sorani strings match required welcome telegram and account status copy`() {
        assertEquals("بەخێربێیت", KurdishSoraniStrings.welcomeMessage)
        assertEquals("ئەکاونت چالاکە", KurdishSoraniStrings.accountActiveText)
        assertEquals("زۆرترین بینراوەکان", KurdishSoraniStrings.mostViewedSection)
        assertEquals("ڕێکخستنەکانی ئەکاونت", KurdishSoraniStrings.accountSettingsSectionTitle)
        assertEquals(
            "بۆ کڕینی ئەکاونت پەیوەندی بکەن",
            KurdishSoraniStrings.buyAccountPromptSmall
        )
    }

    @Test
    fun `color palette uses deep burgundy matte black and soft pale gold`() {
        assertEquals(0xFF0A0A0DL, ObsidianBlack.value.toLong() ushr 32)
        assertEquals(0xFF8C1426L, CinemaRed.value.toLong() ushr 32)
        assertEquals(0xFFE6C87AL, LuxuryGold.value.toLong() ushr 32)
    }

    @Test
    fun `language configurations enforce RTL for Kurdish and Arabic and LTR for English`() {
        assertTrue(AppLanguage.KURDISH_SORANI.isRtl)
        assertTrue(AppLanguage.ARABIC.isRtl)
        assertFalse(AppLanguage.ENGLISH.isRtl)
    }

    @Test
    fun `entitlement checker detects active ad-free subscription`() {
        val plans = listOf(
            SubscriptionPlan(id = "p1", name = "VIP", durationDays = 30, adFree = true),
            SubscriptionPlan(id = "p2", name = "Basic", durationDays = 30, adFree = false)
        )
        val activeVip = listOf(
            SubscriptionRecord(
                id = "s1",
                userId = "u1",
                planId = "p1",
                planName = "VIP",
                expiresAt = "2099-01-01T00:00:00Z",
                status = "active"
            )
        )
        assertTrue(EntitlementChecker.isUserAdFree(activeVip, plans))

        val expiredVip = listOf(
            SubscriptionRecord(
                id = "s2",
                userId = "u1",
                planId = "p1",
                planName = "VIP",
                expiresAt = "2020-01-01T00:00:00Z",
                status = "active"
            )
        )
        assertFalse(EntitlementChecker.isUserAdFree(expiredVip, plans))
    }

    @Test
    fun `date utils parses ISO timestamps and formats durations accurately`() {
        assertTrue(DateUtils.isExpired("2020-05-01T10:00:00Z"))
        assertFalse(DateUtils.isExpired("2099-05-01T10:00:00Z"))
        assertEquals("02:05", DateUtils.formatDurationMs(125_000L))
        assertEquals("1:01:05", DateUtils.formatDurationMs(3_665_000L))
    }

    @Test
    fun `error mapper localizes device limit and invalid credentials in Kurdish`() {
        val deviceMsg = ErrorMapper.mapAuthError("DEVICE_LIMIT_EXCEEDED", AppLanguage.KURDISH_SORANI)
        assertTrue(deviceMsg.contains("سنووری ئامێر"))

        val credMsg = ErrorMapper.mapAuthError("Invalid login credentials", AppLanguage.KURDISH_SORANI)
        assertTrue(credMsg.contains("ئیمەیڵ"))
    }

    @Test
    fun `splash screen renders welcome message and progress indicator`() {
        composeRule.setContent {
            KalarFlixTheme(language = AppLanguage.KURDISH_SORANI) {
                SplashScreen()
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("splash_progress_bar").assertIsDisplayed()
        composeRule.onNodeWithText("بەخێربێیت").assertIsDisplayed()
    }

    @Test
    fun `login screen renders email password login and clickable telegram prompt without bot username text`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = AppPreferences(context)
        val authRepo = AuthRepository(prefs)
        val accountRepo = AccountRepository(prefs)
        val vm = AuthViewModel(authRepo, accountRepo, prefs)

        composeRule.setContent {
            KalarFlixTheme(language = AppLanguage.KURDISH_SORANI) {
                LoginScreen(viewModel = vm)
            }
        }
        composeRule.mainClock.advanceTimeBy(1500)
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("auth_email_input").assertExists()
        composeRule.onNodeWithTag("auth_password_input").assertExists()
        composeRule.onNodeWithTag("auth_submit_button").assertExists()
        composeRule.onNodeWithTag("telegram_support_button").assertExists()
        composeRule.onNodeWithText("بۆ کڕینی ئەکاونت پەیوەندی بکەن").assertExists()
        composeRule.onNodeWithText("@KALAR_FLIX_bot", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("Register", ignoreCase = true, substring = true).assertDoesNotExist()
    }

    @Test
    fun `account screen displays active status and 7 settings without subscription plans or device management`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = AppPreferences(context)
        val authRepo = AuthRepository(prefs)
        val accountRepo = AccountRepository(prefs)
        val authVm = AuthViewModel(authRepo, accountRepo, prefs)
        val accountVm = AccountViewModel(
            accountRepository = accountRepo,
            prefs = prefs,
            initialState = UiState.Success(
                AccountDashboardData(
                    profile = UserProfile(
                        id = "u1",
                        email = "viewer@example.com",
                        isActive = true,
                        expiresAt = "2099-12-31T00:00:00Z"
                    )
                )
            )
        )
        val session = UserSession(
            accessToken = "tok",
            refreshToken = "ref",
            userId = "u1",
            email = "viewer@example.com",
            username = "Viewer",
            role = "user",
            isActive = true
        )

        composeRule.setContent {
            KalarFlixTheme(language = AppLanguage.KURDISH_SORANI) {
                AccountScreen(
                    session = session,
                    accountViewModel = accountVm,
                    authViewModel = authVm,
                    onOpenNotifications = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("account_status_card").assertIsDisplayed()
        composeRule.onNodeWithText("ئەکاونت چالاکە").assertIsDisplayed()
        val listNode = composeRule.onNodeWithTag("account_lazy_column")
        listNode.performScrollToNode(hasTestTag("setting_item_language"))
        composeRule.onNodeWithTag("setting_item_language").assertExists()
        listNode.performScrollToNode(hasTestTag("setting_item_quality"))
        composeRule.onNodeWithTag("setting_item_quality").assertExists()
        listNode.performScrollToNode(hasTestTag("setting_item_subtitle_audio"))
        composeRule.onNodeWithTag("setting_item_subtitle_audio").assertExists()
        listNode.performScrollToNode(hasTestTag("setting_item_autoplay"))
        composeRule.onNodeWithTag("setting_item_autoplay").assertExists()
        listNode.performScrollToNode(hasTestTag("setting_item_notifications"))
        composeRule.onNodeWithTag("setting_item_notifications").assertExists()
        listNode.performScrollToNode(hasTestTag("setting_item_app_info"))
        composeRule.onNodeWithTag("setting_item_app_info").assertExists()
        listNode.performScrollToNode(hasTestTag("setting_item_logout"))
        composeRule.onNodeWithTag("setting_item_logout").assertExists()

        // Ensure Subscription Plans & Manage Devices are completely absent
        composeRule.onNodeWithText("پلانی بەشداریکردن", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("بەڕێوەبردنی ئامێر", substring = true).assertDoesNotExist()
        assertFalse(Routes::class.java.declaredFields.any { it.name == "SUBSCRIPTIONS" || it.name == "DEVICES" || it.name == "SETTINGS" })
    }

    @Test
    fun `floating bottom bar switches all 5 tabs cleanly`() {
        var selected = MainTab.HOME
        composeRule.setContent {
            KalarFlixTheme(language = AppLanguage.KURDISH_SORANI) {
                FloatingGlassBottomBar(
                    currentTab = selected,
                    onSelectTab = { selected = it }
                )
            }
        }
        composeRule.waitForIdle()

        MainTab.entries.forEach { tab ->
            composeRule.onNodeWithTag("nav_tab_${tab.route}").assertIsDisplayed().performClick()
            composeRule.waitForIdle()
            assertEquals(tab, selected)
        }
    }
}
