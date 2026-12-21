package fr.lecnote.ui.staff

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

/** Alignement horizontal d'un glyphe par rapport à son abscisse. */
enum class Align { LEFT, CENTER, RIGHT }

/** Glyphes SMuFL de la police Bravura. */
object Glyph {
    const val G_CLEF = "\uE050"
    const val F_CLEF = "\uE062"
    const val C_CLEF = "\uE05C"
    const val BRACE = "\uE000"
    const val HEAD_WHOLE = "\uE0A2"
    const val HEAD_HALF = "\uE0A3"
    const val HEAD_BLACK = "\uE0A4"
    const val FLAT = "\uE260"
    const val NATURAL = "\uE261"
    const val SHARP = "\uE262"
    const val DOT = "\uE1E7"
    const val FLAG_8_UP = "\uE240"
    const val FLAG_16_UP = "\uE242"
    const val REST_WHOLE = "\uE4E3"
    const val REST_HALF = "\uE4E4"
    const val REST_QUARTER = "\uE4E5"
    const val REST_8 = "\uE4E6"
    const val REST_16 = "\uE4E7"
    const val TUPLET_3 = "\uE883"

    fun timeSigDigit(d: Int) = (0xE080 + d).toChar().toString()
}

/** Police Bravura chargée au démarrage (null tant qu'elle n'est pas prête). */
val LocalMusicFamily = staticCompositionLocalOf<FontFamily?> { null }

/** Dessine des glyphes Bravura ; la taille de police vaut 4 interlignes (convention SMuFL). */
class MusicFont(private val measurer: TextMeasurer, private val family: FontFamily?, private val density: Density) {
    private fun size(space: Float): TextUnit = with(density) { (space * 4).toSp() }

    private fun layout(glyph: String, space: Float): TextLayoutResult =
        measurer.measure(glyph, TextStyle(fontFamily = family, fontSize = size(space), lineHeight = size(space) * 2))

    fun width(glyph: String, space: Float): Float = layout(glyph, space).size.width.toFloat()

    /** Dessine [glyph] avec son origine SMuFL (ligne de base) en (x, y). */
    fun draw(scope: DrawScope, glyph: String, x: Float, y: Float, space: Float, color: Color, align: Align = Align.LEFT) {
        if (family == null) return
        val r = layout(glyph, space)
        val w = r.size.width.toFloat()
        val dx = when (align) { Align.LEFT -> 0f; Align.CENTER -> w / 2; Align.RIGHT -> w }
        scope.drawText(r, color = color, topLeft = Offset(x - dx, y - r.firstBaseline))
    }
}

@Composable
fun rememberMusicFont(): MusicFont {
    val measurer = rememberTextMeasurer(256)
    val family = LocalMusicFamily.current
    val density = LocalDensity.current
    return remember(measurer, family, density) { MusicFont(measurer, family, density) }
}

/** Texte ordinaire dessiné dans un Canvas (étiquettes du clavier, des graphiques). */
class CanvasText(private val measurer: TextMeasurer) {
    fun draw(scope: DrawScope, text: String, x: Float, baseline: Float, sizeSp: Float, color: Color, align: Align = Align.LEFT, bold: Boolean = false) {
        val r = measurer.measure(
            text,
            TextStyle(fontSize = sizeSp.sp, fontWeight = if (bold) androidx.compose.ui.text.font.FontWeight.Bold else null),
        )
        val w = r.size.width.toFloat()
        val dx = when (align) { Align.LEFT -> 0f; Align.CENTER -> w / 2; Align.RIGHT -> w }
        scope.drawText(r, color = color, topLeft = Offset(x - dx, baseline - r.firstBaseline))
    }
}

@Composable
fun rememberCanvasText(): CanvasText {
    val m = rememberTextMeasurer(128)
    return remember(m) { CanvasText(m) }
}
