package ps.wisal.app.core.model

/**
 * A status report that could not be sent because the network was unavailable.
 * It stays in the local queue until the server accepts it; it is never shown
 * as an accepted status before that.
 */
data class PendingStatusReport(
    val id: Long = 0,
    val placeId: String,
    val electricity: StatusValue,
    val internet: StatusValue,
    val seats: Int?,
    val note: String?,
    val createdAtMillis: Long,
)
