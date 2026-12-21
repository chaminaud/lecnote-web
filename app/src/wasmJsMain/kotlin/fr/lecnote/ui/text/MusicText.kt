package fr.lecnote.ui.text

import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle

/** Police Bravura Text (pour ♯ ♭ ♮ dans les textes), null tant qu'elle n'est pas chargée. */
val LocalTextMusicFamily = staticCompositionLocalOf<FontFamily?> { null }

private const val MUSIC_CHARS = "♯♭♮"

/** Texte où les signes d'altération sont dessinés avec une vraie police musicale. */
fun musicAnnotated(text: String, family: FontFamily?): AnnotatedString = buildAnnotatedString {
    for (ch in text) {
        if (family != null && ch in MUSIC_CHARS) withStyle(SpanStyle(fontFamily = family)) { append(ch) }
        else append(ch)
    }
}

/** Remplace material3.Text : même usage, avec les altérations bien dessinées. */
@Composable
fun Text(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    style: TextStyle = LocalTextStyle.current,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    maxLines: Int = Int.MAX_VALUE,
    softWrap: Boolean = true,
) {
    val family = LocalTextMusicFamily.current
    if (family == null || text.none { it in MUSIC_CHARS }) {
        androidx.compose.material3.Text(text, modifier, color = color, style = style, fontWeight = fontWeight, textAlign = textAlign, maxLines = maxLines, softWrap = softWrap)
    } else {
        androidx.compose.material3.Text(musicAnnotated(text, family), modifier, color = color, style = style, fontWeight = fontWeight, textAlign = textAlign, maxLines = maxLines, softWrap = softWrap)
    }
}
