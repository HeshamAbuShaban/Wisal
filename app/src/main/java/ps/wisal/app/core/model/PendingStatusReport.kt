package ps.wisal.app.core.model

/**
 * A status report that could not be sent because the network was unavailable.
 * It stays in the local queue until the server accepts it; it is never shown
 * as an accepted status before that.
 *
 * [ownerUserId] is the account that wrote the report. A queued report is only
 * ever sent while that same account is signed in, so a report is never
 * submitted on behalf of a different user.
 */
data class PendingStatusReport(
    val id: Long = 0,
    val ownerUserId: String,
    val placeId: String,
    val electricity: StatusValue,
    val internet: StatusValue,
    val seats: Int?,
    val note: String?,
    val createdAtMillis: Long,
)
