package ua.kpi.iate.batterystorage.pw06

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import org.junit.Rule
import org.junit.Test

class Pw06UiTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun tabsAndJsonInputWorkCorrectly() {
        rule.onNodeWithTag("power_input").performTextInput("75")
        rule.onNodeWithTag("add_json_btn").performClick()
        rule.onNodeWithText("75.0 кВт (Заряд)").assertIsDisplayed()

        rule.onNodeWithTag("tab_1").performClick()
        rule.onNodeWithText("Протокол випробувань.pdf").assertIsDisplayed()

        rule.onNodeWithTag("tab_2").performClick()
        rule.onNodeWithText("Завантаження CPU").assertIsDisplayed()
    }
}
