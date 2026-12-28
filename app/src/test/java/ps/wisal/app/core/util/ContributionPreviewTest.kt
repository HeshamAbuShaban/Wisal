package ps.wisal.app.core.util

import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import ps.wisal.app.core.model.Contribution
import ps.wisal.app.core.model.ContributionType

class ContributionPreviewTest {
    private fun contribution(index: Int) = Contribution(
        id = "c$index",
        type = ContributionType.STATUS,
        title = "مساهمة $index",
        createdAt = Instant.parse("2026-12-01T10:00:00Z"),
    )

    @Test
    fun `keeps a short list intact and offers no expand action`() {
        val short = listOf(contribution(1), contribution(2), contribution(3))
        assertEquals(short, ContributionPreview.visible(short, expanded = false))
        assertEquals(short, ContributionPreview.visible(short, expanded = true))
        assertFalse(ContributionPreview.canExpand(short))
        assertFalse(ContributionPreview.canExpand(emptyList()))
    }

    @Test
    fun `collapses a long list to the newest three and expands on demand`() {
        val long = (1..8).map { contribution(it) }
        val collapsed = ContributionPreview.visible(long, expanded = false)
        assertEquals(3, collapsed.size)
        assertEquals(listOf("c1", "c2", "c3"), collapsed.map { it.id })
        assertEquals(long, ContributionPreview.visible(long, expanded = true))
        assertTrue(ContributionPreview.canExpand(long))
    }
}
