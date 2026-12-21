package ps.wisal.app.data

import ps.wisal.app.core.model.Place

/**
 * Outcome of [WisalRepository.submitReview].
 *
 * [Sent] means the server accepted the review and returned the updated place.
 * [Queued] means the review was stored locally after a network failure and
 * will be sent later; the place rating must not be shown as updated yet.
 */
sealed interface ReviewSubmitResult {
    data class Sent(val place: Place) : ReviewSubmitResult
    data object Queued : ReviewSubmitResult
}

data class ReviewFlushSummary(
    val sent: Int,
    val remaining: Int,
    val dropped: Int = 0,
)
