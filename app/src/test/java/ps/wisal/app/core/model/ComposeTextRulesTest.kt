package ps.wisal.app.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class ComposeTextRulesTest {
    @Test
    fun `suggestion fills an empty comment`() {
        assertEquals(
            "إنترنت سريع",
            toggleReviewSuggestion("", "إنترنت سريع"),
        )
    }

    @Test
    fun `suggestion appends with an Arabic comma`() {
        assertEquals(
            "إنترنت سريع، هادئ ومريح",
            toggleReviewSuggestion("إنترنت سريع", "هادئ ومريح"),
        )
    }

    @Test
    fun `tapping a selected suggestion removes it and tidies separators`() {
        assertEquals(
            "هادئ ومريح",
            toggleReviewSuggestion("إنترنت سريع، هادئ ومريح", "إنترنت سريع"),
        )
        assertEquals(
            "إنترنت سريع، كهرباء مستمرة",
            toggleReviewSuggestion("إنترنت سريع، هادئ ومريح، كهرباء مستمرة", "هادئ ومريح"),
        )
        assertEquals(
            "إنترنت سريع",
            toggleReviewSuggestion("إنترنت سريع، هادئ ومريح", "هادئ ومريح"),
        )
    }

    @Test
    fun `suggestion that would exceed the limit leaves comment unchanged`() {
        val base = "ا".repeat(REVIEW_COMMENT_MAX_LENGTH - 2)
        assertEquals(base, toggleReviewSuggestion(base, "إنترنت سريع"))
    }
}
