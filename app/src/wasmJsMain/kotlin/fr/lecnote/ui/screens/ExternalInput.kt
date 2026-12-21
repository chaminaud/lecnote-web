package fr.lecnote.ui.screens

import androidx.compose.material3.MaterialTheme
import fr.lecnote.ui.text.Text
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import fr.lecnote.LecNoteApplication
import fr.lecnote.input.NoteInput

/** Branche l'écran sur le clavier MIDI tant qu'il est affiché. ([enableMic] : sans effet sur le web.) */
@Composable
fun ExternalNotes(app: LecNoteApplication, enableMic: Boolean = true, onNote: (NoteInput) -> Unit) {
    val current by rememberUpdatedState(onNote)
    LaunchedEffect(Unit) {
        app.noteInputs.collect { current(it) }
    }
}

/** Indicateur « MIDI » dans la barre du haut quand un clavier est branché. */
@Composable
fun InputStatus(app: LecNoteApplication, enableMic: Boolean = true) {
    val devices by app.midi.devices.collectAsState()
    if (devices.isNotEmpty()) {
        Text("MIDI", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(end = 12.dp))
    }
}
