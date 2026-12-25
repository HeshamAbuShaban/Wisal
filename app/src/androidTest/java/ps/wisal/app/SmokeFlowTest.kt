package ps.wisal.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Instrumented smoke tests for the demo path. They need an emulator or device
 * and run with `./gradlew connectedDebugAndroidTest`.
 */
@RunWith(AndroidJUnit4::class)
class SmokeFlowTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private fun enterDemoHome() {
        // Demo card (WISAL_DEMO_MODE=true) or the offline hint on the login card.
        val demoStart = "ابدأ التجربة"
        val demoHint = "تجربة محلية"
        val offlineTry = "تجربة"

        rule.waitUntil(timeoutMillis = 15_000) {
            existsText(demoStart) || existsText(demoHint) || existsText(offlineTry)
        }
        when {
            existsText(demoStart) -> rule.onAllNodesWithText(demoStart).onFirst().performClick()
            existsText(demoHint) -> rule.onAllNodesWithText(demoHint).onFirst().performClick()
            else -> rule.onAllNodesWithText(offlineTry).onFirst().performClick()
        }
        if (existsText("الدخول إلى الخادم الحقيقي")) {
            // switchToDemoMode lands on the login card when online; use the demo card.
            rule.waitUntil(timeoutMillis = 10_000) { existsText(demoStart) }
        }
        if (existsText(demoStart)) {
            rule.onAllNodesWithText(demoStart).onFirst().performClick()
        }
        rule.waitUntil(timeoutMillis = 20_000) {
            rule.onAllNodesWithTag("place-card").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun demoLoginOpenFirstPlaceAndToggleFavorite() {
        enterDemoHome()
        rule.onAllNodesWithTag("place-card").onFirst().performClick()

        val addFavorite = "إضافة إلى المفضلة"
        val removeFavorite = "إزالة من المفضلة"
        rule.waitUntil(timeoutMillis = 20_000) {
            rule.onAllNodesWithTag("place-card").fetchSemanticsNodes().isEmpty() &&
                (existsDescription(addFavorite) || existsDescription(removeFavorite))
        }

        val wasFavorite = existsDescription(removeFavorite)
        rule.onAllNodesWithContentDescription(
            if (wasFavorite) removeFavorite else addFavorite,
        ).onFirst().performClick()

        rule.waitUntil(timeoutMillis = 10_000) {
            if (wasFavorite) existsDescription(addFavorite) else existsDescription(removeFavorite)
        }
        rule.onAllNodesWithContentDescription(
            if (wasFavorite) addFavorite else removeFavorite,
        ).onFirst().assertIsDisplayed()
    }

    @Test
    fun demoSearchFiltersPlaces() {
        enterDemoHome()

        rule.onNode(hasSetTextAction()).performTextInput("مكتبة")
        rule.waitUntil(timeoutMillis = 10_000) {
            existsText("مكتبة دار الكلمة")
        }
        rule.onAllNodesWithTag("place-card").onFirst().assertIsDisplayed()
    }

    @Test
    fun demoQuickFilterAndClear() {
        enterDemoHome()

        rule.onAllNodesWithText("إنترنت").onFirst().performClick()
        rule.waitUntil(timeoutMillis = 10_000) {
            rule.onAllNodesWithTag("place-card").fetchSemanticsNodes().isNotEmpty()
        }
        rule.onAllNodesWithTag("place-card").onFirst().assertIsDisplayed()

        rule.onAllNodesWithText("الكل").onFirst().performClick()
        rule.waitUntil(timeoutMillis = 10_000) {
            rule.onAllNodesWithTag("place-card").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun demoFirstPlaceOpensStatusSheetAndCloses() {
        enterDemoHome()
        rule.onAllNodesWithTag("place-card").onFirst().performClick()

        rule.waitUntil(timeoutMillis = 20_000) {
            existsText("الإبلاغ عن الحالة")
        }
        rule.onAllNodesWithText("الإبلاغ عن الحالة").onFirst().performClick()
        rule.waitUntil(timeoutMillis = 10_000) {
            existsText("إرسال التحديث")
        }
        rule.onAllNodesWithText("إرسال التحديث").onFirst().assertIsDisplayed()

        Espresso.pressBack()
        rule.waitUntil(timeoutMillis = 10_000) {
            !existsText("إرسال التحديث")
        }
    }

    @Test
    fun demoContributeRejectsEmptyName() {
        enterDemoHome()

        rule.onAllNodesWithContentDescription("اقترح مكاناً").onFirst().performClick()
        rule.waitUntil(timeoutMillis = 10_000) {
            existsText("إرسال الاقتراح للمراجعة")
        }
        rule.onNode(hasText("إرسال الاقتراح للمراجعة")).performScrollTo().performClick()
        rule.waitUntil(timeoutMillis = 5_000) {
            existsText("اكتب اسم المكان (3 أحرف على الأقل).")
        }
        rule.onAllNodesWithText("اكتب اسم المكان (3 أحرف على الأقل).")
            .onFirst()
            .assertIsDisplayed()
    }

    private fun existsText(text: String): Boolean =
        rule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()

    private fun existsDescription(description: String): Boolean =
        rule.onAllNodesWithContentDescription(description).fetchSemanticsNodes().isNotEmpty()
}
