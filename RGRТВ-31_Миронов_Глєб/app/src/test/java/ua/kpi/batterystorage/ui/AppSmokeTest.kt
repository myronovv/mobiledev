package ua.kpi.batterystorage.ui

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import ua.kpi.batterystorage.MainActivity

/**
 * Наскрізний (E2E) тест: справжній застосунок — Application, AppContainer, Room, симулятор BMS,
 * навігація. Перевіряє, що історія генерується, телеметрія надходить і вкладки відкриваються.
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h851dp-xxhdpi")
class AppSmokeTest {

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun appStarts_receivesTelemetry_andNavigatesBetweenTabs() {
        compose.waitUntilAtLeastOneExists(hasText("Модельний час", substring = true), timeoutMillis = 15_000)
        compose.onNodeWithText("Моніторинг BESS").assertIsDisplayed()
        compose.onNodeWithTag("soc_gauge").assertIsDisplayed()
        compose.onRoot().captureRoboImage("../docs/screenshots/10_app_live_monitor.png")

        compose.onNodeWithTag("tab_history").performClick()
        compose.waitUntilAtLeastOneExists(hasTestTag("history_stats"), timeoutMillis = 15_000)
        compose.onNodeWithText("Журнал і аналітика").assertIsDisplayed()

        compose.onNodeWithTag("tab_calculator").performClick()
        compose.waitUntilAtLeastOneExists(hasTestTag("calculate"), timeoutMillis = 5_000)
        compose.onNodeWithTag("calculate").performClick()
        compose.waitUntilAtLeastOneExists(hasTestTag("calc_result"), timeoutMillis = 5_000)

        compose.onNodeWithTag("tab_alarms").performClick()
        compose.waitUntilAtLeastOneExists(hasTestTag("health_card"), timeoutMillis = 15_000)

        compose.onNodeWithTag("open_settings").performClick()
        compose.waitUntilAtLeastOneExists(hasTestTag("save_settings"), timeoutMillis = 5_000)
        compose.onNodeWithText("Налаштування").assertIsDisplayed()
    }
}
