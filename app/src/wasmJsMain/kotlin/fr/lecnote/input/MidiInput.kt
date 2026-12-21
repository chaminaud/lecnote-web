package fr.lecnote.input

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

@JsFun("() => LecMidi.status()") private external fun jsStatus(): String
@JsFun("() => LecMidi.start()") private external fun jsStart()
@JsFun("(cb) => LecMidi.onNote((n, t) => cb(n, t))") private external fun jsOnNote(cb: (Int, Double) -> Unit)
@JsFun("(cb) => LecMidi.onDevices((s) => cb(s))") private external fun jsOnDevices(cb: (String) -> Unit)
@JsFun("(cb) => LecKeys.onSpace((t) => cb(t))") private external fun jsOnSpace(cb: (Double) -> Unit)

/**
 * Clavier MIDI via Web MIDI (Chrome, Edge, Opera, Firefox). Les notes sont horodatées
 * par le navigateur sur l'horloge performance.now, la même que celle des exercices.
 */
class MidiInput(private val out: MutableSharedFlow<NoteInput>) {
    private val _devices = MutableStateFlow<List<String>>(emptyList())
    val devices: StateFlow<List<String>> = _devices

    private val _status = MutableStateFlow(jsStatus())
    /** idle, pending, ok, denied, unsupported. */
    val status: StateFlow<String> = _status

    val available get() = jsStatus() != "unsupported"

    /** Frappes de la barre d'espace (rythme), en nanosecondes. */
    val spaceTaps = MutableSharedFlow<Long>(extraBufferCapacity = 16)

    init {
        jsOnNote { note, t -> out.tryEmit(NoteInput(note, (t * 1_000_000.0).toLong(), NoteInput.Source.MIDI)) }
        jsOnDevices { s ->
            _devices.value = s.split('\n').filter { it.isNotBlank() }
            _status.value = jsStatus()
        }
        jsOnSpace { t -> spaceTaps.tryEmit((t * 1_000_000.0).toLong()) }
    }

    fun start() {
        jsStart()
        _status.value = jsStatus()
    }

    fun stop() {}
}
