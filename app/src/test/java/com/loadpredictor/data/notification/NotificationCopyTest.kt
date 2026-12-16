package com.loadpredictor.data.notification

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationCopyTest {
    private val gb = 1024L * 1024L * 1024L

    @Test
    fun `milestone alert names the promo once and says what is left`() {
        assertEquals("80% used: All Data 99", NotificationHelper.thresholdTitle("All Data 99", 80))
        assertEquals("You have 1.2 GB left.", NotificationHelper.thresholdMessage((1.2 * gb).toLong()))
    }

    @Test
    fun `early run-out alert uses the app's pace wording and correct plurals`() {
        assertEquals("Burning fast: All Data 99", NotificationHelper.prematureTitle("All Data 99"))
        assertEquals(
            "At this pace, your data runs out about 1 day before the promo expires. 2.0 GB left.",
            NotificationHelper.prematureMessage(30, 2 * gb)
        )
        assertTrue(NotificationHelper.prematureMessage(72, gb).contains("about 3 days before"))
        assertTrue(NotificationHelper.prematureMessage(12, gb).contains("about 12 hours before"))
    }
}
