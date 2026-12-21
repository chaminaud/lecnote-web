package fr.lecnote.platform

import kotlinx.browser.window

/** Horloge haute précision (performance.now), en nanosecondes. Même base que les événements MIDI. */
@JsFun("() => performance.now()")
external fun perfNowMs(): Double

fun nowNanos(): Long = (perfNowMs() * 1_000_000.0).toLong()

@JsFun("() => Date.now()")
external fun epochMs(): Double

fun nowMillis(): Long = epochMs().toLong()

/** Date locale du jour, « AAAA-MM-JJ ». */
@JsFun("""(offset) => { const d = new Date(); d.setDate(d.getDate() - offset);
  return d.getFullYear() + '-' + String(d.getMonth() + 1).padStart(2, '0') + '-' + String(d.getDate()).padStart(2, '0'); }""")
external fun localDate(daysAgo: Int): String

/** « 21 » (jour du mois) d'une date AAAA-MM-JJ. */
fun dayOfMonth(date: String): String = date.substringAfterLast('-').trimStart('0')

@JsFun("(s) => new Date(s + 'T12:00:00').toLocaleDateString('fr-FR', { weekday: 'long', day: 'numeric', month: 'long' })")
external fun longDayLabel(date: String): String

@JsFun("(ms) => new Date(ms).toLocaleString('fr-FR', { dateStyle: 'short', timeStyle: 'short' })")
external fun dateTimeLabel(ms: Double): String

/** Nombre avec une décimale, à la française. */
fun fmt1(x: Double): String {
    val r = kotlin.math.round(x * 10).toLong()
    val sign = if (r < 0) "-" else ""
    val a = kotlin.math.abs(r)
    return "$sign${a / 10},${a % 10}"
}

fun fmt0(x: Double): String = kotlin.math.round(x).toLong().toString()

/** Petit stockage clé / valeur persistant (localStorage). */
object Storage {
    fun get(key: String): String? = runCatching { window.localStorage.getItem("lecnote.$key") }.getOrNull()
    fun set(key: String, value: String?) {
        runCatching {
            if (value == null) window.localStorage.removeItem("lecnote.$key")
            else window.localStorage.setItem("lecnote.$key", value)
        }
    }
}

/** Bouton « précédent » du navigateur : chaque écran empile une entrée d'historique. */
@JsFun("() => history.pushState({ lecnote: true }, '')")
external fun historyPush()

@JsFun("() => history.back()")
external fun historyBack()

@JsFun("(cb) => window.addEventListener('popstate', () => cb())")
external fun onPopState(cb: () -> Unit)

/** Appelé quand la page est masquée ou fermée (pour enregistrer). */
@JsFun("(cb) => { document.addEventListener('visibilitychange', () => { if (document.visibilityState === 'hidden') cb(); }); window.addEventListener('pagehide', () => cb()); }")
external fun onPageHidden(cb: () -> Unit)

@JsFun("() => { const l = document.getElementById('loading'); if (l) l.remove(); }")
external fun hideLoading()

@JsFun("() => window.matchMedia && window.matchMedia('(prefers-color-scheme: dark)').matches")
external fun prefersDark(): Boolean
