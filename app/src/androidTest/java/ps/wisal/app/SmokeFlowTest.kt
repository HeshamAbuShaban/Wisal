package ps.wisal.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * One instrumented smoke test for the demo path: launch → demo login → open
 * the first place → toggle favorite. It needs an emulator or device; it is not
 * run in this environment.
 */
@RunWith(AndroidJUnit4::class)
class SmokeFlowTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun demoLoginOpenFirstPlaceAndToggleFavorite() {
        val demoStart = "ابدأ التجربة"
        val demoSwitch = "الدخول إلى الوضع التجريبي"

        rule.waitUntil(timeoutMillis = 15_000) {
            hasText(demoStart) || hasText(demoSwitch)
        }
        if (hasText(demoStart)) {
            rule.onAllNodesWithText(demoStart).onFirst().performClick()
        } else {
            rule.onAllNodesWithText(demoSwitch).onFirst().performClick()
        }

        rule.waitUntil(timeoutMillis = 20_000) {
            rule.onAllNodesWithTag("place-card").fetchSemanticsNodes().isNotEmpty()
        }
        rule.onAllNodesWithTag("place-card").onFirst().performClick()

        val addFavorite = "إضافة إلى المفضلة"
        val removeFavorite = "إزالة من المفضلة"
        rule.waitUntil(timeoutMillis = 20_000) {
            rule.onAllNodesWithTag("place-card").fetchSemanticsNodes().isEmpty() &&
                (hasDescription(addFavorite) || hasDescription(removeFavorite))
        }

        val wasFavorite = hasDescription(removeFavorite)
        rule.onAllNodesWithContentDescription(
            if (wasFavorite) removeFavorite else addFavorite,
        ).onFirst().performClick()

        rule.waitUntil(timeoutMillis = 10_000) {
            if (wasFavorite) hasDescription(addFavorite) else hasDescription(removeFavorite)
        }
        rule.onAllNodesWithContentDescription(
            if (wasFavorite) addFavorite else removeFavorite,
        ).onFirst().assertIsDisplayed()
    }

    private fun hasText(text: String): Boolean =
        rule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()

    private fun hasDescription(description: String): Boolean =
        rule.onAllNodesWithContentDescription(description).fetchSemanticsNodes().isNotEmpty()
}
