package ps.wisal.app.core.util

import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val arabicLocale = Locale.forLanguageTag("ar")
private val dateFormatter = DateTimeFormatter.ofPattern("d MMMM yyyy", arabicLocale)
private val dateTimeFormatter = DateTimeFormatter.ofPattern("d MMMM yyyy · HH:mm", arabicLocale)
private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm", arabicLocale)

fun relativeTimeAr(instant: Instant?, now: Instant = Instant.now()): String {
    if (instant == null) return "لا يوجد تحديث"
    val seconds = Duration.between(instant, now).seconds
    if (seconds < 60) return "الآن"

    val minutes = seconds / 60
    if (minutes < 60) return minutesText(minutes)

    val hours = minutes / 60
    if (hours < 24) return hoursText(hours)

    val days = hours / 24
    if (days == 1L) return "أمس"
    if (days < 7) return daysText(days)

    val weeks = days / 7
    if (weeks < 5) return weeksText(weeks)

    return dateFormatter.format(instant.atZone(ZoneId.systemDefault()))
}

fun formatDateAr(instant: Instant?): String =
    instant?.let { dateFormatter.format(it.atZone(ZoneId.systemDefault())) } ?: "—"

fun formatDateTimeAr(instant: Instant?): String =
    instant?.let { dateTimeFormatter.format(it.atZone(ZoneId.systemDefault())) } ?: "—"

fun formatTimeAr(instant: Instant?): String =
    instant?.let { timeFormatter.format(it.atZone(ZoneId.systemDefault())) } ?: "—"

fun formatRating(value: Double): String =
    String.format(Locale.US, "%.1f", value)

fun ratingCountText(count: Int): String = when {
    count <= 0 -> "لا تقييمات بعد"
    count == 1 -> "تقييم واحد"
    count == 2 -> "تقييمان"
    count in 3..10 -> "$count تقييمات"
    else -> "$count تقييماً"
}

fun seatsText(seats: Int?): String = when (seats) {
    null -> "غير معروف"
    0 -> "لا مقاعد متاحة"
    1 -> "مقعد واحد"
    2 -> "مقعدان"
    in 3..10 -> "$seats مقاعد"
    else -> "$seats مقعداً"
}

fun confirmationText(count: Int): String = when {
    count <= 0 -> "لا تأكيدات بعد"
    count == 1 -> "تأكيد واحد"
    count == 2 -> "تأكيدان"
    count in 3..10 -> "$count تأكيدات"
    else -> "$count تأكيداً"
}

fun placesCountText(count: Int): String = when {
    count <= 0 -> "لا أماكن"
    count == 1 -> "مكان واحد"
    count == 2 -> "مكانان"
    count in 3..10 -> "$count أماكن"
    else -> "$count مكاناً"
}

private fun minutesText(value: Long): String = when (value) {
    1L -> "قبل دقيقة"
    2L -> "قبل دقيقتين"
    in 3L..10L -> "قبل $value دقائق"
    else -> "قبل $value دقيقة"
}

private fun hoursText(value: Long): String = when (value) {
    1L -> "قبل ساعة"
    2L -> "قبل ساعتين"
    in 3L..10L -> "قبل $value ساعات"
    else -> "قبل $value ساعة"
}

private fun daysText(value: Long): String = when (value) {
    1L -> "أمس"
    2L -> "قبل يومين"
    in 3L..10L -> "قبل $value أيام"
    else -> "قبل $value يوماً"
}

private fun weeksText(value: Long): String = when (value) {
    1L -> "قبل أسبوع"
    2L -> "قبل أسبوعين"
    in 3L..10L -> "قبل $value أسابيع"
    else -> "قبل $value أسبوعاً"
}
