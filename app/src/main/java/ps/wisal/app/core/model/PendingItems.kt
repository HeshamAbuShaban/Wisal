package ps.wisal.app.core.model

/**
 * A place suggestion saved while the network was unavailable. Same owner
 * scoping as the status and review queues: it is only sent while the account
 * that wrote it is signed in.
 */
data class PendingPlaceSuggestion(
    val id: Long = 0,
    val ownerUserId: String,
    val draft: PlaceDraft,
    val createdAtMillis: Long,
)

/** A place report saved while the network was unavailable. */
data class PendingReport(
    val id: Long = 0,
    val ownerUserId: String,
    val placeId: String,
    val details: String?,
    val createdAtMillis: Long,
)

enum class PendingKind(val label: String) {
    PLACE("اقتراح مكان"),
    STATUS("تحديث حالة"),
    REVIEW("تقييم"),
    REPORT("بلاغ"),
}

/** One row for the «بانتظار الإرسال» list in «حسابي». */
data class PendingQueueItem(
    val id: String,
    val kind: PendingKind,
    val title: String,
    val subtitle: String? = null,
    val createdAtMillis: Long,
)
