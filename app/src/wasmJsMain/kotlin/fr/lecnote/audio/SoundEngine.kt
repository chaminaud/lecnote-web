package fr.lecnote.audio

import fr.lecnote.platform.nowNanos

@JsFun("() => LecAudio.sampleRate()") private external fun jsSampleRate(): Double
@JsFun("() => LecAudio.now()") private external fun jsNow(): Double
@JsFun("(v) => LecAudio.setVolume(v)") private external fun jsSetVolume(v: Double)
@JsFun("(m, t, g) => LecAudio.playPiano(m, t, g)") private external fun jsPlayPiano(midi: Int, time: Double, gain: Double)
@JsFun("(a, t, g) => LecAudio.playClick(a, t, g)") private external fun jsPlayClick(accent: Boolean, time: Double, gain: Double)
@JsFun("(t, g) => LecAudio.playTap(t, g)") private external fun jsPlayTap(time: Double, gain: Double)
@JsFun("() => LecAudio.cancel()") private external fun jsCancel()
@JsFun("(t) => LecAudio.toPerfMs(t)") private external fun jsToPerfMs(t: Double): Double
@JsFun("(lo, hi) => LecAudio.preload(lo, hi)") private external fun jsPreload(lo: Int, hi: Int)

/**
 * Même interface que la version Android : les « trames » sont l'horloge de l'AudioContext
 * multipliée par la fréquence d'échantillonnage, ce qui permet de garder le code des exercices.
 */
class SoundEngine {
    val sampleRate: Int get() = jsSampleRate().toInt()

    var volume: Float = 0.8f
        set(v) { field = v; jsSetVolume(v.toDouble()) }

    fun start() {}
    fun stop() = jsCancel()

    private fun secondsOf(frame: Long) = frame.toDouble() / sampleRate

    fun nowFrame(marginMs: Int = 30): Long = ((jsNow() + marginMs / 1000.0) * sampleRate).toLong()

    /** Instant (horloge [nowNanos]) où la trame [frame] sort du haut-parleur. */
    fun frameToNanos(frame: Long): Long = (jsToPerfMs(secondsOf(frame)) * 1_000_000.0).toLong()

    fun framesForMs(ms: Double): Long = (ms * sampleRate / 1000.0).toLong()

    fun playPiano(midi: Int, atFrame: Long = nowFrame(0), gain: Float = 0.6f) = jsPlayPiano(midi, secondsOf(atFrame), gain.toDouble())
    fun playClick(accent: Boolean, atFrame: Long, gain: Float = 0.6f) = jsPlayClick(accent, secondsOf(atFrame), gain.toDouble())
    fun playTap(atFrame: Long = nowFrame(0), gain: Float = 0.7f) = jsPlayTap(secondsOf(atFrame), gain.toDouble())

    fun cancelScheduled() = jsCancel()

    fun preload(midiRange: IntRange) = jsPreload(midiRange.first, midiRange.last)

}
