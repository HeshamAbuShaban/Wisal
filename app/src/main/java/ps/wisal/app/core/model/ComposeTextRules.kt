package ps.wisal.app.core.model

const val REVIEW_COMMENT_MAX_LENGTH = 500
const val STATUS_NOTE_MAX_LENGTH = 100

val REVIEW_SUGGESTIONS = listOf(
    "إنترنت سريع",
    "كهرباء مستمرة",
    "هادئ ومريح",
    "مكيف/تهوية",
    "مزدحم بعض الشيء",
)

/**
 * Adds or removes one quick-review phrase from the free comment while keeping
 * the Arabic comma separators tidy and never exceeding [maxLength].
 */
fun toggleReviewSuggestion(
    comment: String,
    suggestion: String,
    maxLength: Int = REVIEW_COMMENT_MAX_LENGTH,
): String {
    if (comment.contains(suggestion)) {
        return comment
            .replace(suggestion, "")
            .replace("، ،", "،")
            .trim('،', ' ', '\n', '\t')
    }
    if (comment.isBlank()) {
        return suggestion.take(maxLength)
    }
    val candidate = "${comment.trimEnd()}، $suggestion"
    return if (candidate.length <= maxLength) candidate else comment
}
