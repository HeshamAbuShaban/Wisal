package ps.wisal.app.ui

/**
 * Copy for queued status reports. The message is shown once when a report is
 * queued; the badge shows how many reports for the place wait to be sent.
 */
object PendingStatusNotice {
    const val QUEUED_MESSAGE = "تم حفظ تقريرك وسيُرسل عند عودة الاتصال."

    fun badge(count: Int): String? =
        if (count > 0) "قيد الإرسال ($count)" else null
}
