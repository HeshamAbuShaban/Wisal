package ps.wisal.app.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ContributionStatusTest {
    @Test
    fun `server pending words map to pending`() {
        listOf("pending", "PENDING", "pending_review", "in_review", "under_review", "queued").forEach {
            assertEquals(it, ContributionStatus.PENDING, contributionStatusOf(ContributionType.PLACE, it))
        }
    }

    @Test
    fun `server approved words map to approved`() {
        listOf("approved", "published", "active", "visible", "live", "ok").forEach {
            assertEquals(it, ContributionStatus.APPROVED, contributionStatusOf(ContributionType.STATUS, it))
        }
    }

    @Test
    fun `rejected and hidden words map to their states`() {
        listOf("rejected", "refused", "declined").forEach {
            assertEquals(it, ContributionStatus.REJECTED, contributionStatusOf(ContributionType.PLACE, it))
        }
        listOf("hidden", "removed", "deleted", "blocked").forEach {
            assertEquals(it, ContributionStatus.HIDDEN, contributionStatusOf(ContributionType.STATUS, it))
        }
    }

    @Test
    fun `missing status falls back by contribution type`() {
        assertEquals(ContributionStatus.PENDING, contributionStatusOf(ContributionType.PLACE, null))
        assertEquals(ContributionStatus.PENDING, contributionStatusOf(ContributionType.PLACE, "  "))
        assertEquals(ContributionStatus.APPROVED, contributionStatusOf(ContributionType.STATUS, null))
        assertEquals(ContributionStatus.APPROVED, contributionStatusOf(ContributionType.REVIEW, ""))
    }

    @Test
    fun `unknown status returns null instead of a wrong label`() {
        assertNull(contributionStatusOf(ContributionType.PLACE, "mystery"))
    }
}
