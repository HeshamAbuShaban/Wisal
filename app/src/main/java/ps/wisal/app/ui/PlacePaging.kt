package ps.wisal.app.ui

import ps.wisal.app.core.model.Place

/** The part of the places list that pagination depends on. */
data class PagingState(
    val places: List<Place> = emptyList(),
    val nextCursor: String? = null,
    val hasMore: Boolean = false,
)

/**
 * Pure rules for the places list pages. Kept outside the ViewModel so the
 * pagination decisions can be unit-tested on the JVM.
 *
 * A cursor only counts when the server also says there is more. Demo mode has
 * no cursors, so it never offers "load more".
 */
object PlacePaging {
    /** First page of a fresh list (initial load, filter change, pull-to-refresh). */
    fun fresh(places: List<Place>, hasMore: Boolean, nextCursor: String?): PagingState =
        page(places = merge(emptyList(), places), hasMore = hasMore, nextCursor = nextCursor)

    /** A later page added below the current list, without duplicates. */
    fun append(
        current: PagingState,
        incoming: List<Place>,
        hasMore: Boolean,
        nextCursor: String?,
    ): PagingState = page(
        places = merge(current.places, incoming),
        hasMore = hasMore,
        nextCursor = nextCursor,
    )

    fun merge(existing: List<Place>, incoming: List<Place>): List<Place> {
        val seen = existing.mapTo(HashSet()) { it.id }
        return buildList {
            addAll(existing)
            incoming.forEach { place ->
                if (seen.add(place.id)) add(place)
            }
        }
    }

    fun canLoadMore(
        demoMode: Boolean,
        hasMore: Boolean,
        nextCursor: String?,
        loading: Boolean,
        loadingMore: Boolean,
    ): Boolean = !demoMode &&
        hasMore &&
        !nextCursor.isNullOrBlank() &&
        !loading &&
        !loadingMore

    private fun page(places: List<Place>, hasMore: Boolean, nextCursor: String?): PagingState {
        val usableCursor = nextCursor?.takeIf { it.isNotBlank() }
        val more = hasMore && usableCursor != null
        return PagingState(
            places = places,
            nextCursor = if (more) usableCursor else null,
            hasMore = more,
        )
    }
}
