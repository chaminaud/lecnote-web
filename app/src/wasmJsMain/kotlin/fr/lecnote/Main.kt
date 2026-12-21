package fr.lecnote

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import fr.lecnote.ui.text.LocalTextMusicFamily
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.platform.Font
import androidx.compose.ui.window.ComposeViewport
import fr.lecnote.platform.hideLoading
import fr.lecnote.platform.onPageHidden
import fr.lecnote.ui.LecNoteApp
import fr.lecnote.ui.staff.LocalMusicFamily
import fr.lecnote.ui.theme.LecNoteTheme
import kotlinx.browser.document
import kotlinx.browser.window
import kotlinx.coroutines.await
import org.khronos.webgl.ArrayBuffer
import org.khronos.webgl.Int8Array
import org.khronos.webgl.toByteArray
import org.w3c.fetch.Response

private suspend fun fetchBytes(url: String): ByteArray {
    val r = window.fetch(url).await<Response>()
    return Int8Array(r.arrayBuffer().await<ArrayBuffer>()).toByteArray()
}

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    val app = LecNoteApplication()
    onPageHidden { app.stats.flush() }
    ComposeViewport(document.getElementById("app") ?: document.body!!) {
        var family by remember { mutableStateOf<FontFamily?>(null) }
        var textFamily by remember { mutableStateOf<FontFamily?>(null) }
        LaunchedEffect(Unit) {
            val f = FontFamily(Font("Bravura", fetchBytes("bravura.otf")))
            family = f
            // ♯ ♭ ♮ dans les textes : variante de Bravura dessinée pour le texte.
            textFamily = runCatching { FontFamily(Font("BravuraText", fetchBytes("bravura-text.otf"))) }.getOrNull()
            hideLoading()
        }
        CompositionLocalProvider(LocalMusicFamily provides family, LocalTextMusicFamily provides textFamily) {
            LecNoteTheme { LecNoteApp(app) }
        }
    }
}
