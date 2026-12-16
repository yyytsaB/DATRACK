package com.loadpredictor.presentation.widget

/**
 * What a widget of a given size has room for at the user's font scale. All sizes are in dp.
 *
 * Widgets cannot scroll, so text grows with the font scale only as far as the widget is tall, and
 * optional rows are dropped before anything is clipped.
 */
internal data class WidgetPlan(
    /** Visual text size relative to the 1x design. Divide by the font scale to get sp. */
    val textScale: Float,
    val fontScale: Float,
    val gauge: Boolean,
    /** The "Checked …" line (mini and strip) or the rate and outlook footer (card). */
    val secondRow: Boolean,
    /** A card tall enough to give the reading's time its own line instead of the header's corner. */
    val stampRow: Boolean,
    /** A card too narrow for this font size to set its rows side by side. */
    val stacked: Boolean,
    /** Whether a stacked card also has room for the daily rate. */
    val rateRow: Boolean,
    val brand: Boolean,
    val horizontalPadding: Int,
    val verticalPadding: Int,
    val refreshWidth: Int,
    /** Width left for text beside the refresh button. */
    val contentWidth: Float
) {
    /** The sp value that renders a [design] size at this plan's scale. */
    fun sp(design: Float): Float = design * textScale / fontScale

    /** The first candidate that fits in [width] at a [design] size; the shortest if none does. */
    fun pick(candidates: List<String>, design: Float, width: Float = contentWidth): String =
        candidates.firstOrNull { measure(it, design) <= width } ?: candidates.last()

    /**
     * [pick] for the time stamps. A large font may shrink the stamp back towards its 1x size before
     * the word saying what the time means is dropped.
     */
    fun pickStamp(candidates: List<String>, width: Float = contentWidth): String {
        val smallest = maxOf(MIN_SHRINK, 1f / textScale).coerceAtMost(1f)
        return candidates.firstOrNull { stampWidth(it) * smallest <= width } ?: candidates.last()
    }

    fun stampSp(text: String, width: Float = contentWidth): Float =
        sp(STAMP_DESIGN) * (width / stampWidth(text)).coerceIn(MIN_SHRINK, 1f)

    /** Whether a card's reading, total and pace share one line. */
    fun cardShowsTotal(balance: String, total: String, pace: String): Boolean =
        (measure(balance, 25f) + measure(total, 11f)) * FIGURE_WIDTH_RATIO + measure(pace, 11f) + 14 <=
            contentWidth

    /** Digits and spaces run narrower than prose. */
    private fun stampWidth(text: String): Float = measure(text, STAMP_DESIGN) * STAMP_WIDTH_RATIO

    /** Approximate rendered width of [text]. Errs wide, so text is shortened rather than clipped. */
    fun measure(text: String, design: Float): Float = text.length * design * GLYPH_WIDTH * textScale

    /** Like [sp], shrunk further when [text] would not otherwise fit in [width]. */
    fun fitSp(text: String, design: Float, width: Float = contentWidth): Float {
        val wanted = measure(text, design)
        val shrink = if (wanted <= width) 1f else (width / wanted).coerceAtLeast(MIN_SHRINK)
        return sp(design) * shrink
    }

    companion object {
        private const val GLYPH_WIDTH = 0.58f
        private const val STAMP_WIDTH_RATIO = 0.87f
        private const val FIGURE_WIDTH_RATIO = 0.85f
        private const val STAMP_DESIGN = 10f
        private const val STAMP_ROW = 15f
        private const val LINE_ROW = 16f
        /** Width a card needs at 1x to set the rate beside the outlook. */
        private const val SIDE_BY_SIDE = 200f
        private const val MIN_SHRINK = 0.6f
        private const val MIN_TEXT_SCALE = 0.85f
        private const val CARD_MIN_HEIGHT = 120f
        private const val STRIP_MIN_WIDTH = 220f

        fun layoutFor(provider: DatrackWidgetType, width: Float, height: Float): DatrackWidgetType = when {
            provider == DatrackWidgetType.CARD_4X2 -> provider
            provider == DatrackWidgetType.WIDE_4X1 ->
                if (height >= CARD_MIN_HEIGHT) DatrackWidgetType.CARD_4X2 else provider
            width < STRIP_MIN_WIDTH -> DatrackWidgetType.COMPACT_2X1
            height >= CARD_MIN_HEIGHT -> DatrackWidgetType.CARD_4X2
            else -> DatrackWidgetType.WIDE_4X1
        }

        fun of(layout: DatrackWidgetType, width: Float, height: Float, fontScale: Float): WidgetPlan {
            val scale = fontScale.coerceAtLeast(0.5f)
            val card = layout == DatrackWidgetType.CARD_4X2
            val verticalPadding = when {
                height < 64f -> 3
                card -> 10
                else -> 8
            }
            val horizontalPadding = if (width < 130f) 10 else 12
            val refreshWidth = if (width < 130f) 36 else 44

            val contentWidth = width - horizontalPadding - refreshWidth - 2
            val available = height - 2 * verticalPadding

            // Row heights at 1x, including font padding.
            val stacked = card && contentWidth < SIDE_BY_SIDE * scale &&
                available >= 49f + 2 * LINE_ROW + STAMP_ROW
            val required = when (layout) {
                DatrackWidgetType.COMPACT_2X1 -> 39f
                DatrackWidgetType.WIDE_4X1 -> 26f
                DatrackWidgetType.CARD_4X2 -> if (stacked) 49f + LINE_ROW else 49f
            }
            // Stacked, the second row is the outlook together with the time of the reading.
            val second = when {
                stacked -> LINE_ROW + STAMP_ROW
                card -> 21f
                else -> LINE_ROW
            }
            val gauge = if (card) 17f else 12f

            val hasSecond = required + second <= available
            val needed = required + if (hasSecond) second else 0f
            val smallest = minOf(scale, MIN_TEXT_SCALE)
            var textScale = minOf(scale, available / needed).coerceAtLeast(smallest)
            // A short, narrow card cannot stack, so its text stops growing at what fits side by side.
            if (card && !stacked) textScale = minOf(textScale, maxOf(contentWidth / SIDE_BY_SIDE, smallest))
            val showGauge = needed * textScale + gauge <= available
            val spare = available - needed * textScale - if (showGauge) gauge else 0f

            return WidgetPlan(
                textScale = textScale,
                fontScale = scale,
                gauge = showGauge,
                secondRow = hasSecond,
                stampRow = stacked ||
                    (card && hasSecond && showGauge && STAMP_ROW * textScale <= spare),
                stacked = stacked,
                rateRow = stacked && LINE_ROW * textScale <= spare,
                brand = card && width / textScale >= 300f,
                horizontalPadding = horizontalPadding,
                verticalPadding = verticalPadding,
                refreshWidth = refreshWidth,
                contentWidth = contentWidth
            )
        }
    }
}
