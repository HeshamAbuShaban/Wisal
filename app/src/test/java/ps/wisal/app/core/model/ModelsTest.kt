package ps.wisal.app.core.model

import java.time.Duration
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelsTest {
    private val now = Instant.parse("2026-12-14T10:00:00Z")

    private fun place(
        id: String,
        name: String,
        area: String = "الرمال",
        category: PlaceCategory = PlaceCategory.COWORKING,
        services: Services = Services(internet = true, electricity = true),
        minutesAgo: Long = 10,
        stale: Boolean = false,
    ) = Place(
        id = id,
        name = name,
        category = category,
        area = area,
        services = services,
        liveStatus = LiveStatus(
            electricity = StatusValue.AVAILABLE,
            internet = StatusValue.AVAILABLE,
            reportedAt = now.minus(Duration.ofMinutes(minutesAgo)),
            isStale = stale,
        ),
    )

    @Test
    fun `arabic search ignores hamza and ta marbuta`() {
        val places = listOf(place("1", "مكتبة دار الكلمة", area = "تل الهوى"))

        assertEquals(1, places.applyFilters(PlaceFilters(query = "دار الكلمه"), now).size)
        assertEquals(1, places.applyFilters(PlaceFilters(query = "مكتبه"), now).size)
        assertEquals(0, places.applyFilters(PlaceFilters(query = "مقهى"), now).size)
    }

    @Test
    fun `search matches area and category`() {
        val places = listOf(place("1", "مساحة الرمال", area = "الرمال"))

        assertEquals(1, places.applyFilters(PlaceFilters(query = "الرمال"), now).size)
        assertEquals(1, places.applyFilters(PlaceFilters(query = "مساحة عمل"), now).size)
    }

    @Test
    fun `available now excludes stale and unavailable places`() {
        val places = listOf(
            place("fresh", "حديث", minutesAgo = 15),
            place("stale", "قديم", minutesAgo = 200, stale = true),
            place(
                id = "no-internet",
                name = "بلا إنترنت",
                services = Services(electricity = true),
            ).copy(
                liveStatus = LiveStatus(
                    electricity = StatusValue.AVAILABLE,
                    internet = StatusValue.UNAVAILABLE,
                    reportedAt = now.minus(Duration.ofMinutes(5)),
                    isStale = false,
                ),
            ),
        )

        val result = places.applyFilters(PlaceFilters(availableNow = true), now)
        assertEquals(listOf("fresh"), result.map { it.id })
    }

    @Test
    fun `service filter requires all selected services`() {
        val places = listOf(
            place("both", "الاثنان", services = Services(internet = true, electricity = true)),
            place("wifi", "إنترنت فقط", services = Services(internet = true)),
        )

        val result = places.applyFilters(
            PlaceFilters(services = setOf(Service.INTERNET, Service.ELECTRICITY)),
            now,
        )
        assertEquals(listOf("both"), result.map { it.id })
    }

    @Test
    fun `live status becomes stale after max age`() {
        val status = LiveStatus(
            reportedAt = now.minus(Duration.ofMinutes(91)),
            isStale = false,
        )

        assertTrue(status.isEffectivelyStale(now))
        assertFalse(status.isEffectivelyStale(now.minus(Duration.ofMinutes(30))))
    }

    @Test
    fun `place filters count active criteria`() {
        val filters = PlaceFilters(
            query = "مكتبة",
            category = PlaceCategory.LIBRARY,
            area = "الرمال",
            services = setOf(Service.INTERNET),
            availableNow = true,
        )

        assertEquals(4, filters.activeCount)
        assertFalse(filters.isEmpty)
        assertTrue(PlaceFilters(query = "  ").isEmpty)
    }
}
