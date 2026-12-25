package com.nexalarm.app.widget

internal enum class WidgetLayoutMode(
    val timeTextSizeSp: Float,
    val showsTemperature: Boolean,
) {
    COMPACT(timeTextSizeSp = 36f, showsTemperature = false),
    EXPANDED(timeTextSizeSp = 50f, showsTemperature = true),
    LARGE(timeTextSizeSp = 56f, showsTemperature = true);

    val isScrollableList: Boolean
        get() = this == LARGE

    companion object {
        fun from(minWidthDp: Int, minHeightDp: Int): WidgetLayoutMode = when {
            minWidthDp >= EXPANDED_MIN_WIDTH_DP && minHeightDp >= LARGE_MIN_HEIGHT_DP -> LARGE
            minWidthDp >= EXPANDED_MIN_WIDTH_DP && minHeightDp >= EXPANDED_MIN_HEIGHT_DP -> EXPANDED
            else -> COMPACT
        }

        private const val EXPANDED_MIN_WIDTH_DP = 180
        private const val EXPANDED_MIN_HEIGHT_DP = 72
        private const val LARGE_MIN_HEIGHT_DP = 180
    }
}
