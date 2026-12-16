package ps.wisal.app.data

import ps.wisal.app.core.model.Place
import ps.wisal.app.core.network.SessionExpiredException

/**
 * Pure decision for serving saved places after a failed remote read. Kept
 * outside the repository so the rule can be unit-tested on the JVM.
 */
object CacheFallback {
    enum class Decision { NETWORK, CACHE, FAIL }

    /**
     * - Success: nothing to fall back to.
     * - A later page (load-more) failure: never replace it with the whole saved
     *   list; the user already sees the first page, so the request just fails.
     * - Expired session: never hide it behind old data; the user goes to Auth.
     * - Any other read failure: serve the saved copy only if one exists.
     */
    fun decide(
        error: Throwable?,
        cached: List<Place>,
        firstPage: Boolean = true,
    ): Decision = when {
        error == null -> Decision.NETWORK
        !firstPage -> Decision.FAIL
        error is SessionExpiredException -> Decision.FAIL
        cached.isNotEmpty() -> Decision.CACHE
        else -> Decision.FAIL
    }
}
