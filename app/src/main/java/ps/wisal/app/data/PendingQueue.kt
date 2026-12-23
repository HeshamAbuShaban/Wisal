package ps.wisal.app.data

/**
 * Outcome of [WisalRepository.suggestPlace].
 *
 * [Sent] means the server accepted the suggestion for moderation. [Queued]
 * means it was stored locally after a network failure and will be sent later.
 */
sealed interface SuggestionResult {
    data object Sent : SuggestionResult
    data object Queued : SuggestionResult
}

/** Outcome of [WisalRepository.reportPlace]: sent now or stored for later. */
sealed interface ReportSubmitResult {
    data object Sent : ReportSubmitResult
    data object Queued : ReportSubmitResult
}

data class PendingFlushSummary(
    val sent: Int,
    val remaining: Int,
    val dropped: Int = 0,
)
