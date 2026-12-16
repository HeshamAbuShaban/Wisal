package ps.wisal.app.data

import ps.wisal.app.core.model.Place

/**
 * One page of places. [nextCursor] is passed back to [WisalRepository.loadPlaces]
 * to fetch the next page; both it and [hasMore] are false/null when the list is
 * complete, served from the local cache, or in demo mode.
 */
data class PlacePage(
    val items: List<Place>,
    val hasMore: Boolean = false,
    val nextCursor: String? = null,
)
