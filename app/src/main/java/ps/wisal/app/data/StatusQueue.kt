package ps.wisal.app.data

import ps.wisal.app.core.model.Place
import ps.wisal.app.core.network.ApiException
import ps.wisal.app.core.network.SessionExpiredException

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
    val dropped: Int = 0,
)

/** What a flush does with a queued report after the server rejected it. */
enum class StatusFlushAction {
    /** Keep the report and stop the pass (temporary network or server trouble). */
    KEEP_AND_STOP,

    /** Delete the report because the server will never accept it, then continue. */
    DROP_AND_CONTINUE,

    /** Keep the report and stop the pass because the session is gone. */
    SESSION_EXPIRED,
}

/**
 * Pure rule for deciding whether a failed status report may enter the queue:
 * only a network failure does. An expired session or a 4xx answer (validation
 * or permissions) is a real answer from the server and is shown to the user.
 */
object StatusQueuePolicy {
    const val NETWORK_ERROR_CODE = "NETWORK_ERROR"

    /**
     * Answers that will fail again on every retry: the place is gone, the
     * payload is rejected, or the user has no permission. Such a queued
     * report is dropped instead of being retried forever.
     */
    val REJECTED_HTTP_CODES = setOf(400, 403, 404, 409, 422)

    fun shouldQueue(error: Throwable?): Boolean =
        error is ApiException && error.code == NETWORK_ERROR_CODE

    /**
     * 400/403/404/422 delete the report and let the pass continue. An expired
     * session or a network failure keeps everything and stops. 429 and 5xx are
     * temporary server trouble, so they keep the report and stop the pass.
     * Any other unexpected answer keeps the report and stops, so nothing is
     * deleted on a guess.
     */
    fun flushAction(error: Throwable?): StatusFlushAction = when {
        error is SessionExpiredException -> StatusFlushAction.SESSION_EXPIRED
        error is ApiException && error.code == NETWORK_ERROR_CODE ->
            StatusFlushAction.KEEP_AND_STOP
        error is ApiException && error.httpStatus in REJECTED_HTTP_CODES ->
            StatusFlushAction.DROP_AND_CONTINUE
        else -> StatusFlushAction.KEEP_AND_STOP
    }
}
