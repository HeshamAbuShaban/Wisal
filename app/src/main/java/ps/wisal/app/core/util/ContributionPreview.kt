package ps.wisal.app.core.util

import ps.wisal.app.core.model.Contribution

/**
 * «مساهماتي» grows with every suggestion, status report and review. Show the
 * newest few by default so the profile stays short, with a clear «عرض الكل»
 * action to reveal the rest.
 */
object ContributionPreview {
    const val COLLAPSED_LIMIT = 3

    fun visible(contributions: List<Contribution>, expanded: Boolean): List<Contribution> =
        if (expanded) contributions else contributions.take(COLLAPSED_LIMIT)

    fun canExpand(contributions: List<Contribution>): Boolean =
        contributions.size > COLLAPSED_LIMIT
}
