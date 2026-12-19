package ps.wisal.app.data

import ps.wisal.app.core.model.Place
import ps.wisal.app.core.network.ApiException

/**
 * Outcome of [WisalRepository.submitStatus].
 *
 * [Sent] means the server accepted the report and returned the updated place.
 * [Queued] means the report was stored locally after a network failure and
 * will be sent later; the place status must not be shown as confirmed.
 */
sealed interface StatusSubmitResult {
    data class Sent(val place: Place) : StatusSubmitResult
    data object Queued : StatusSubmitResult
}

data class StatusFlushSummary(
    val sent: Int,
    val remaining: Int,
)

/**
 * Pure rule for deciding whether a failed status report may enter the queue:
 * only a network failure does. An expired session or a 4xx answer (validation
 * or permissions) is a real answer from the server and is shown to the user.
 */
object StatusQueuePolicy {
    fun shouldQueue(error: Throwable?): Boolean =
        error is ApiException && error.code == NETWORK_ERROR_CODE

    const val NETWORK_ERROR_CODE = "NETWORK_ERROR"
}
