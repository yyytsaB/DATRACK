package com.loadpredictor.presentation.widget

import com.loadpredictor.presentation.widget.DatrackWidgetType.CARD_4X2
import com.loadpredictor.presentation.widget.DatrackWidgetType.COMPACT_2X1
import com.loadpredictor.presentation.widget.DatrackWidgetType.WIDE_4X1
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetPlanTest {

    @Test
    fun `a single-row cell stays a strip and only a taller one becomes a card`() {
        assertEquals(WIDE_4X1, WidgetPlan.layoutFor(WIDE_4X1, 380f, 100f))
        assertEquals(CARD_4X2, WidgetPlan.layoutFor(WIDE_4X1, 380f, 200f))
        assertEquals(COMPACT_2X1, WidgetPlan.layoutFor(COMPACT_2X1, 170f, 200f))
        assertEquals(WIDE_4X1, WidgetPlan.layoutFor(COMPACT_2X1, 380f, 100f))
        assertEquals(CARD_4X2, WidgetPlan.layoutFor(CARD_4X2, 220f, 100f))
    }

    @Test
    fun `text never grows past what the widget can hold`() {
        val roomy = WidgetPlan.of(COMPACT_2X1, 170f, 220f, fontScale = 2f)
        assertEquals(2f, roomy.textScale, 0.001f)

        val tight = WidgetPlan.of(COMPACT_2X1, 170f, 100f, fontScale = 2f)
        assertTrue(tight.textScale < 2f)
        assertTrue("the time of the reading survives a large font", tight.secondRow)
        // sp is what Glance takes; it renders at sp * fontScale.
        assertEquals(17f * tight.textScale, tight.sp(17f) * 2f, 0.001f)
    }

    @Test
    fun `optional rows are dropped before anything is clipped`() {
        val smallest = WidgetPlan.of(COMPACT_2X1, 110f, 48f, fontScale = 1f)
        assertFalse(smallest.gauge)
        assertFalse(smallest.secondRow)

        val strip = WidgetPlan.of(WIDE_4X1, 220f, 48f, fontScale = 1f)
        assertTrue("the reading's time outranks the bar", strip.secondRow)
        assertFalse(strip.gauge)

        val usual = WidgetPlan.of(WIDE_4X1, 380f, 100f, fontScale = 1f)
        assertTrue(usual.secondRow && usual.gauge)
    }

    @Test
    fun `a card too narrow for the font stacks its rows and gives up the rate first`() {
        val plain = WidgetPlan.of(CARD_4X2, 266f, 233f, fontScale = 1f)
        assertFalse(plain.stacked)
        assertTrue(plain.stampRow)

        val large = WidgetPlan.of(CARD_4X2, 266f, 233f, fontScale = 1.3f)
        assertTrue(large.stacked && large.rateRow && large.stampRow && large.gauge)

        val largest = WidgetPlan.of(CARD_4X2, 266f, 233f, fontScale = 2f)
        assertTrue(largest.stacked && largest.stampRow && largest.gauge)
        assertFalse(largest.rateRow)

        val short = WidgetPlan.of(CARD_4X2, 220f, 100f, fontScale = 2f)
        assertFalse(short.stacked)
        assertTrue("side by side, the text stops growing", short.textScale <= 1f)
    }

    @Test
    fun `the usual four by two card names the total beside the reading`() {
        val card = WidgetPlan.of(CARD_4X2, 266f, 233f, fontScale = 1f)

        assertTrue(card.cardShowsTotal("9.8 GB", "of 24.0 GB", "Under pace"))
        // A longer pace word takes the room, and the total is what gives way.
        assertFalse(card.cardShowsTotal("23.5 GB", "of 24.0 GB", "Burning fast"))
    }

    @Test
    fun `a stamp keeps its label by shrinking back towards the design size`() {
        val stamps = listOf("Checked Dec 16, 9:24 PM", "As of Dec 16, 9:24 PM", "Dec 16, 9:24 PM")
        assertEquals(stamps[1], WidgetPlan.of(COMPACT_2X1, 172f, 109f, 1f).pickStamp(stamps))
        assertEquals(stamps[1], WidgetPlan.of(COMPACT_2X1, 172f, 109f, 1.3f).pickStamp(stamps))
        assertEquals(stamps[1], WidgetPlan.of(COMPACT_2X1, 172f, 109f, 2f).pickStamp(stamps))
        assertEquals(stamps[2], WidgetPlan.of(COMPACT_2X1, 150f, 109f, 1f).pickStamp(stamps))
        assertEquals(stamps[0], WidgetPlan.of(WIDE_4X1, 266f, 109f, 2f).pickStamp(stamps))
    }

    @Test
    fun `long candidates give way to short ones in a narrow widget`() {
        val candidates = listOf("On track · 6 days left", "6 days left", "On track")
        assertEquals(candidates[0], WidgetPlan.of(WIDE_4X1, 380f, 100f, 1f).pick(candidates, 11f))
        assertEquals(candidates[1], WidgetPlan.of(COMPACT_2X1, 140f, 100f, 1f).pick(candidates, 11f))
        assertEquals(candidates[2], WidgetPlan.of(COMPACT_2X1, 110f, 100f, 1f).pick(candidates, 11f, 40f))
    }
}
