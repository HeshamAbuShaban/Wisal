package ps.wisal.app.ui

/** Copy for queued place suggestions, queued reports and the pending list. */
object PendingQueueNotice {
    const val SUGGEST_SENT = "تم استلام اقتراح المكان وإرساله للمراجعة."
    const val SUGGEST_QUEUED = "تم حفظ اقتراح المكان وسيُرسل عند عودة الاتصال."
    const val REPORT_SENT = "شكراً، وصل بلاغك لفريق المراجعة."
    const val REPORT_QUEUED = "تم حفظ بلاغك وسيُرسل عند عودة الاتصال."
    const val FLUSH_FAILED_MESSAGE = "تعذّر إرسال أحد العناصر المحفوظة."

    const val PENDING_TITLE = "بانتظار الإرسال"
    const val PENDING_HINT = "محفوظة على جهازك وتُرسل تلقائياً عند عودة الاتصال."
    const val PENDING_BADGE = "بانتظار الإرسال"
}
