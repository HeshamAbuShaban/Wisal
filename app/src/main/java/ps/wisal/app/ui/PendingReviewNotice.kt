package ps.wisal.app.ui

/**
 * Copy for reviews written while offline. The message is shown once when the
 * review is queued; the badge counts reviews for one place waiting to be sent.
 */
object PendingReviewNotice {
    const val QUEUED_MESSAGE = "تم حفظ تقييمك وسيُرسل عند عودة الاتصال."
    const val FLUSH_FAILED_MESSAGE = "تعذّر إرسال أحد التقييمات المحفوظة."

    fun badge(count: Int): String? =
        if (count > 0) "تقييم بانتظار الإرسال ($count)" else null
}
