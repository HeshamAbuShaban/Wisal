package ps.wisal.app.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReviewRulesTest {
    private fun draft(
        rating: Int = 5,
        internetSpeed: Int = 4,
        quietness: Int = 3,
        electricityReliability: Int = 2,
    ) = ReviewDraft(
        rating = rating,
        internetSpeed = internetSpeed,
        quietness = quietness,
        electricityReliability = electricityReliability,
    )

    @Test
    fun `valid scores have no error`() {
        assertNull(ReviewRules.firstError(draft()))
    }

    @Test
    fun `overall score must be one to five`() {
        assertEquals("اختر تقييماً عاماً من 1 إلى 5.", ReviewRules.firstError(draft(rating = 0)))
        assertEquals("اختر تقييماً عاماً من 1 إلى 5.", ReviewRules.firstError(draft(rating = 6)))
    }

    @Test
    fun `each sub-score is checked separately`() {
        assertEquals(
            "قيّم سرعة الإنترنت من 1 إلى 5.",
            ReviewRules.firstError(draft(internetSpeed = 0)),
        )
        assertEquals(
            "قيّم الهدوء من 1 إلى 5.",
            ReviewRules.firstError(draft(quietness = 6)),
        )
        assertEquals(
            "قيّم استقرار الكهرباء من 1 إلى 5.",
            ReviewRules.firstError(draft(electricityReliability = 0)),
        )
    }
}
