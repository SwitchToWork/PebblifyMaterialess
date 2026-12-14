package app.exteraless.appearance

import androidx.core.graphics.ColorUtils

object M3ListItems {

    @JvmStatic
    fun enabled(): Boolean = AppearanceConfig.m3ListItems()

    @JvmStatic
    fun rowHeight(stockDp: Int): Int = if (stockDp == 50 && enabled()) 56 else stockDp

    @JvmStatic
    fun detailRowHeight(stockDp: Int): Int = if (stockDp == 64 && enabled()) 72 else stockDp

    @JvmStatic
    fun shadowHeight(nextIsHeader: Boolean, stockDp: Int): Int {
        if (!enabled()) return stockDp
        return if (nextIsHeader) 10 else 16
    }

    @JvmStatic
    fun tonalBackground(top: Int, bottom: Int): Int = tone(top, bottom, 0.82f)

    @JvmStatic
    fun tonalForeground(top: Int, bottom: Int): Int {
        val background = tonalBackground(top, bottom) or 0xff000000.toInt()
        val ink = tone(top, bottom, 0.32f)
        if (ColorUtils.calculateContrast(ink, background) >= 4.5) return ink
        return tone(top, bottom, 0.19f)
    }

    private fun tone(top: Int, bottom: Int, lightness: Float): Int {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(ColorUtils.blendARGB(top, bottom, 0.5f), hsl)
        hsl[1] = hsl[1].coerceIn(0.55f, 1f)
        hsl[2] = lightness
        return ColorUtils.HSLToColor(hsl)
    }
}
