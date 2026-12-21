package fr.lecnote

import fr.lecnote.audio.SoundEngine
import fr.lecnote.data.SettingsRepository
import fr.lecnote.data.StatsRepository
import fr.lecnote.input.MidiInput
import fr.lecnote.input.NoteInput
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow

/** Équivalent web de l'Application Android : services partagés par tous les écrans. */
class LecNoteApplication {
    val settings = SettingsRepository()
    val stats = StatsRepository()
    val sound = SoundEngine()

    private val _noteInputs = MutableSharedFlow<NoteInput>(extraBufferCapacity = 64, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    /** Notes jouées sur un clavier MIDI. */
    val noteInputs: SharedFlow<NoteInput> get() = _noteInputs

    val midi = MidiInput(_noteInputs)

    init {
        sound.volume = settings.settings.value.volume
        sound.preload(36..96)
        midi.start()
    }
}
