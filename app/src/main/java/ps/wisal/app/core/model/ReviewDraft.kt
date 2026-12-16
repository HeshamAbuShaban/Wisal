package ps.wisal.app.core.model

/**
 * What the user submits for a review: one overall score plus three separate
 * scores, so the API never receives the overall rating repeated for every
 * sub-score.
 */
data class ReviewDraft(
    val rating: Int,
    val internetSpeed: Int,
    val quietness: Int,
    val electricityReliability: Int,
    val comment: String? = null,
)

/**
 * Pure validation for [ReviewDraft]. Returns the first Arabic error message,
 * or null when every score is inside 1..5.
 */
object ReviewRules {
    val RANGE = 1..5

    fun firstError(draft: ReviewDraft): String? = when {
        draft.rating !in RANGE -> "اختر تقييماً عاماً من 1 إلى 5."
        draft.internetSpeed !in RANGE -> "قيّم سرعة الإنترنت من 1 إلى 5."
        draft.quietness !in RANGE -> "قيّم الهدوء من 1 إلى 5."
        draft.electricityReliability !in RANGE -> "قيّم استقرار الكهرباء من 1 إلى 5."
        else -> null
    }
}
