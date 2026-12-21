package ps.wisal.app.ui.home

import java.time.Duration
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ps.wisal.app.core.model.LiveStatus
import ps.wisal.app.core.model.Place
import ps.wisal.app.core.model.PlaceCategory
import ps.wisal.app.core.model.Service
import ps.wisal.app.core.model.StatusValue

class HomeSummaryTest {
    private val now = Instant.parse("2026-12-20T12:00:00Z")

    private fun place(
        id: String,
        live: LiveStatus,
    ) = Place(
        id = id,
        name = "مكان $id",
        category = PlaceCategory.COWORKING,
        area = "الرمال",
        liveStatus = live,
    )

    private fun fresh(
        minutesAgo: Long,
        electricity: StatusValue = StatusValue.AVAILABLE,
        internet: StatusValue = StatusValue.AVAILABLE,
        seats: Int? = 10,
    ) = LiveStatus(
        electricity = electricity,
        internet = internet,
        availableSeats = seats,
        reportedAt = now.minus(Duration.ofMinutes(minutesAgo)),
        isStale = false,
    )

    @Test
    fun summarizesFreshReportsAndSkipsStaleOnes() {
        val places = listOf(
            place("a", fresh(minutesAgo = 10, seats = 14)),
            place(
                "b",
                fresh(
                    minutesAgo = 40,
                    electricity = StatusValue.AVAILABLE,
                    internet = StatusValue.UNAVAILABLE,
                    seats = 6,
                ),
            ),
            place(
                "c",
                fresh(
                    minutesAgo = 80,
                    electricity = StatusValue.UNKNOWN,
                    internet = StatusValue.UNKNOWN,
                    seats = null,
                ),
            ),
            place(
                "d",
                fresh(minutesAgo = 95, seats = 30),
            ),
            place(
                "e",
                fresh(minutesAgo = 5, seats = 20).copy(isStale = true),
            ),
        )

        val summary = summarizeHomeStatus(places, now)

        assertEquals(5, summary.loadedCount)
        assertEquals(3, summary.freshCount)
        assertEquals(2, summary.staleCount)
        assertEquals(2, summary.availableNowCount)
        assertEquals(2, summary.electricityAvailableCount)
        assertEquals(1, summary.internetAvailableCount)
        assertEquals(20, summary.reportedSeats)
        assertTrue(summary.hasSeatsInfo)
        assertEquals(now.minus(Duration.ofMinutes(10)), summary.latestFreshReport)
        assertEquals(now.minus(Duration.ofMinutes(5)), summary.latestReport)
    }

    @Test
    fun countsAReportExactlyAtNinetyMinutesAsFresh() {
        val atBoundary = place("boundary", fresh(minutesAgo = 90, seats = 4))

        val summary = summarizeHomeStatus(listOf(atBoundary), now)

        assertEquals(1, summary.freshCount)
        assertEquals(0, summary.staleCount)
        assertEquals(1, summary.availableNowCount)
    }

    @Test
    fun emptyListReturnsZeroSummary() {
        val summary = summarizeHomeStatus(emptyList(), now)

        assertEquals(0, summary.loadedCount)
        assertEquals(0, summary.freshCount)
        assertEquals(0, summary.availableNowCount)
        assertEquals(0, summary.reportedSeats)
        assertFalse(summary.hasSeatsInfo)
        assertNull(summary.latestFreshReport)
        assertNull(summary.latestReport)
    }

    @Test
    fun staleOnlyReportsKeepLatestReportForStaleStamp() {
        val places = listOf(
            place("old", fresh(minutesAgo = 300).copy(isStale = true)),
        )

        val summary = summarizeHomeStatus(places, now)

        assertEquals(0, summary.freshCount)
        assertEquals(1, summary.staleCount)
        assertNull(summary.latestFreshReport)
        assertEquals(now.minus(Duration.ofMinutes(300)), summary.latestReport)
    }

    @Test
    fun serviceLabelsStateMeaningInArabic() {
        assertEquals(
            "كهرباء متوفرة",
            homeServiceStatusLabel(Service.ELECTRICITY, StatusValue.AVAILABLE, stale = false),
        )
        assertEquals(
            "بلا إنترنت",
            homeServiceStatusLabel(Service.INTERNET, StatusValue.UNAVAILABLE, stale = false),
        )
        assertEquals(
            "الإنترنت غير معروف",
            homeServiceStatusLabel(Service.INTERNET, StatusValue.UNKNOWN, stale = false),
        )
        assertEquals(
            "كهرباء · تقرير قديم",
            homeServiceStatusLabel(Service.ELECTRICITY, StatusValue.AVAILABLE, stale = true),
        )
    }
}
