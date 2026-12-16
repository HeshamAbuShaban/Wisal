package ps.wisal.app.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ps.wisal.app.data.DemoData
import ps.wisal.app.core.model.Place

class PlacePagingTest {
    private val places: List<Place> = DemoData.places()
    private val first = places[0]
    private val second = places[1]
    private val third = places[2]

    @Test
    fun `fresh page keeps order and drops duplicate ids`() {
        val state = PlacePaging.fresh(
            places = listOf(first, second, first, third),
            hasMore = true,
            nextCursor = "cursor-2",
        )

        assertEquals(listOf(first.id, second.id, third.id), state.places.map { it.id })
        assertTrue(state.hasMore)
        assertEquals("cursor-2", state.nextCursor)
    }

    @Test
    fun `fresh page is complete without a usable cursor`() {
        assertFalse(PlacePaging.fresh(listOf(first), hasMore = true, nextCursor = null).hasMore)
        assertNull(PlacePaging.fresh(listOf(first), hasMore = true, nextCursor = null).nextCursor)
        assertFalse(PlacePaging.fresh(listOf(first), hasMore = true, nextCursor = " ").hasMore)
        assertFalse(PlacePaging.fresh(listOf(first), hasMore = false, nextCursor = "cursor-2").hasMore)
    }

    @Test
    fun `append adds the next page below the current list without duplicates`() {
        val current = PagingState(listOf(first, second), nextCursor = "cursor-2", hasMore = true)

        val next = PlacePaging.append(
            current = current,
            incoming = listOf(second, third),
            hasMore = false,
            nextCursor = "cursor-3",
        )

        assertEquals(listOf(first.id, second.id, third.id), next.places.map { it.id })
        assertFalse(next.hasMore)
        assertNull(next.nextCursor)
    }

    @Test
    fun `append keeps the cursor when the server says there is more`() {
        val current = PagingState(listOf(first), nextCursor = "cursor-2", hasMore = true)

        val next = PlacePaging.append(
            current = current,
            incoming = listOf(second),
            hasMore = true,
            nextCursor = "cursor-3",
        )

        assertTrue(next.hasMore)
        assertEquals("cursor-3", next.nextCursor)
    }

    @Test
    fun `load more is never offered in demo mode`() {
        assertFalse(
            PlacePaging.canLoadMore(
                demoMode = true,
                hasMore = true,
                nextCursor = "cursor-2",
                loading = false,
                loadingMore = false,
            ),
        )
    }

    @Test
    fun `load more needs a cursor and no request in flight`() {
        fun allowed(
            hasMore: Boolean = true,
            nextCursor: String? = "cursor-2",
            loading: Boolean = false,
            loadingMore: Boolean = false,
        ) = PlacePaging.canLoadMore(false, hasMore, nextCursor, loading, loadingMore)

        assertTrue(allowed())
        assertFalse(allowed(hasMore = false))
        assertFalse(allowed(nextCursor = null))
        assertFalse(allowed(nextCursor = " "))
        assertFalse(allowed(loading = true))
        assertFalse(allowed(loadingMore = true))
    }
}
