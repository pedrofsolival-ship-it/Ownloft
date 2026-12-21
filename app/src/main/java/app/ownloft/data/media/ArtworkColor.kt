package app.ownloft.data.media

import kotlin.math.pow

/** Calculo da cor de fundo a partir dos pixeis de uma capa (sem dependencias do Android). */
object ArtworkColor {
    /** Violeta escuro, usado quando nao ha capa. */
    const val FALLBACK: Int = 0xFF3D2475.toInt()

    private const val MAX_LUMINANCE = 0.09

    /** Media dos pixeis, com mais peso para os de cor viva. */
    fun dominant(pixels: IntArray): Int {
        var r = 0L
        var g = 0L
        var b = 0L
        var total = 0L
        for (p in pixels) {
            if ((p ushr 24) < 128) continue
            val pr = (p shr 16) and 0xFF
            val pg = (p shr 8) and 0xFF
            val pb = p and 0xFF
            val saturation = maxOf(pr, pg, pb) - minOf(pr, pg, pb)
            val weight = 1L + saturation * saturation / 256
            r += pr * weight
            g += pg * weight
            b += pb * weight
            total += weight
        }
        if (total == 0L) return FALLBACK
        return argb((r / total).toInt(), (g / total).toInt(), (b / total).toInt())
    }

    /** Escurece ate o texto branco ter bom contraste; capas quase pretas usam o violeta. */
    fun backdrop(color: Int): Int {
        var r = (color shr 16) and 0xFF
        var g = (color shr 8) and 0xFF
        var b = color and 0xFF
        if (maxOf(r, g, b) < 40) return FALLBACK
        while (luminance(argb(r, g, b)) > MAX_LUMINANCE) {
            r = r * 9 / 10
            g = g * 9 / 10
            b = b * 9 / 10
        }
        return argb(r, g, b)
    }

    /** Luminancia relativa (WCAG). */
    fun luminance(color: Int): Double {
        fun channel(v: Int): Double {
            val s = v / 255.0
            return if (s <= 0.04045) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel((color shr 16) and 0xFF) +
            0.7152 * channel((color shr 8) and 0xFF) +
            0.0722 * channel(color and 0xFF)
    }

    private fun argb(r: Int, g: Int, b: Int): Int = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
}
