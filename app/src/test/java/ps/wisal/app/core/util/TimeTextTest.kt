package ps.wisal.app.core.util

import java.time.Duration
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Test

class TimeTextTest {
    private val now = Instant.parse("2026-12-14T12:00:00Z")

    @Test
    fun `relative time formats seconds and minutes`() {
        assertEquals("الآن", relativeTimeAr(now.minusSeconds(20), now))
        assertEquals("قبل دقيقة", relativeTimeAr(now.minusSeconds(70), now))
        assertEquals("قبل دقيقتين", relativeTimeAr(now.minus(Duration.ofMinutes(2)), now))
        assertEquals("قبل 5 دقائق", relativeTimeAr(now.minus(Duration.ofMinutes(5)), now))
        assertEquals("قبل 40 دقيقة", relativeTimeAr(now.minus(Duration.ofMinutes(40)), now))
    }

    @Test
    fun `relative time formats hours and days`() {
        assertEquals("قبل ساعة", relativeTimeAr(now.minus(Duration.ofMinutes(70)), now))
        assertEquals("قبل 3 ساعات", relativeTimeAr(now.minus(Duration.ofHours(3)), now))
        assertEquals("أمس", relativeTimeAr(now.minus(Duration.ofDays(1)), now))
        assertEquals("قبل يومين", relativeTimeAr(now.minus(Duration.ofDays(2)), now))
    }

    @Test
    fun `missing timestamp is explicit`() {
        assertEquals("لا يوجد تحديث", relativeTimeAr(null, now))
    }

    @Test
    fun `seats text uses arabic plurals`() {
        assertEquals("غير معروف", seatsText(null))
        assertEquals("لا مقاعد متاحة", seatsText(0))
        assertEquals("مقعد واحد", seatsText(1))
        assertEquals("مقعدان", seatsText(2))
        assertEquals("5 مقاعد", seatsText(5))
        assertEquals("14 مقعداً", seatsText(14))
    }

    @Test
    fun `rating count text uses arabic plurals`() {
        assertEquals("لا تقييمات بعد", ratingCountText(0))
        assertEquals("تقييم واحد", ratingCountText(1))
        assertEquals("تقييمان", ratingCountText(2))
        assertEquals("7 تقييمات", ratingCountText(7))
        assertEquals("31 تقييماً", ratingCountText(31))
    }

    @Test
    fun `places count text uses arabic plurals`() {
        assertEquals("لا أماكن", placesCountText(0))
        assertEquals("مكان واحد", placesCountText(1))
        assertEquals("مكانان", placesCountText(2))
        assertEquals("8 أماكن", placesCountText(8))
        assertEquals("12 مكاناً", placesCountText(12))
    }
}
