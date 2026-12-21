package fr.lecnote.data

import fr.lecnote.music.ClefMode
import fr.lecnote.notes.NoteKind
import fr.lecnote.notes.SessionMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import fr.lecnote.platform.Storage
import fr.lecnote.platform.localDate
import fr.lecnote.platform.nowMillis
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import kotlinx.serialization.json.put

/** Compteurs pour une note donnée (clé = « TREBLE:TREBLE:diatonique:altération »). */
data class NoteCounter(val attempts: Int = 0, val errors: Int = 0, val totalMs: Long = 0) {
    val errorRate: Double get() = if (attempts == 0) 0.0 else errors.toDouble() / attempts
}

data class ClefStats(val attempts: Int = 0, val correct: Int = 0, val totalMs: Long = 0, val sessions: Int = 0) {
    val successRate get() = if (attempts == 0) 0.0 else correct.toDouble() / attempts
    val meanMs get() = if (correct == 0) 0L else totalMs / correct
}

data class RhythmStats(val sessions: Int = 0, val totalPercent: Long = 0, val best: Int = 0) {
    val mean get() = if (sessions == 0) 0 else (totalPercent / sessions).toInt()
}

/** Une journée d'entraînement. */
data class DayStats(val practiceMs: Long = 0, val attempts: Int = 0, val correct: Int = 0) {
    val successRate get() = if (attempts == 0) null else correct.toDouble() / attempts
}

data class SessionRecord(val time: Long, val kind: String, val detail: String, val score: Int)

data class Stats(
    val clefs: Map<ClefMode, ClefStats> = emptyMap(),
    val notes: Map<String, NoteCounter> = emptyMap(),
    /** Clé : « TAP:L1 », « PITCHED:L2 », « DICTATION:L1 »… */
    val rhythm: Map<String, RhythmStats> = emptyMap(),
    val timedBest: Map<String, Int> = emptyMap(),
    /** Accords : séances par « EXERCICE:Lniveau ». */
    val chords: Map<String, RhythmStats> = emptyMap(),
    /** Accords : réussite par « EXERCICE:TYPE ». */
    val chordQualities: Map<String, NoteCounter> = emptyMap(),
    val days: Map<String, DayStats> = emptyMap(),
    val history: List<SessionRecord> = emptyList(),
) {
    /** Statistiques du jour situé [daysAgo] jours en arrière (0 = aujourd'hui). */
    fun day(daysAgo: Int) = days[localDate(daysAgo)] ?: DayStats()

    /** Jours consécutifs où l'objectif a été atteint (aujourd'hui compte s'il est déjà atteint). */
    fun streak(goalMs: Long): Int {
        var d = if (day(0).practiceMs >= goalMs) 0 else 1
        var n = 0
        while (day(d).practiceMs >= goalMs) { n++; d++ }
        return n
    }
}

class StatsRepository {
    private val _stats = MutableStateFlow(load())
    val stats: StateFlow<Stats> = _stats.asStateFlow()

    fun noteKey(mode: ClefMode, clefName: String, diatonic: Int, accidental: Int) =
        "${mode.name}:$clefName:$diatonic:$accidental"

    private fun today() = localDate(0)

    /** Enregistre une réponse. [key] = note seule (null pour intervalles, accords, mélodies). */
    fun recordNote(mode: ClefMode, key: String?, correctFirstTry: Boolean, ms: Long) {
        val s = _stats.value
        val c = s.clefs[mode] ?: ClefStats()
        val newC = c.copy(
            attempts = c.attempts + 1,
            correct = c.correct + if (correctFirstTry) 1 else 0,
            totalMs = c.totalMs + if (correctFirstTry) ms else 0,
        )
        val notes = if (key == null) s.notes else {
            val n = s.notes[key] ?: NoteCounter()
            s.notes + (key to n.copy(
                attempts = n.attempts + 1,
                errors = n.errors + if (correctFirstTry) 0 else 1,
                totalMs = n.totalMs + ms,
            ))
        }
        val d = s.days[today()] ?: DayStats()
        val newD = d.copy(attempts = d.attempts + 1, correct = d.correct + if (correctFirstTry) 1 else 0)
        save(s.copy(clefs = s.clefs + (mode to newC), notes = notes, days = s.days + (today() to newD)), persist = false)
    }

    /** Temps d'entraînement actif. */
    fun addPractice(ms: Long) {
        if (ms <= 0) return
        val s = _stats.value
        val d = s.days[today()] ?: DayStats()
        save(s.copy(days = s.days + (today() to d.copy(practiceMs = d.practiceMs + ms))), persist = false)
    }

    fun recordNoteSession(mode: ClefMode, kind: NoteKind, session: SessionMode, percent: Int, questions: Int) {
        val s = _stats.value
        val c = s.clefs[mode] ?: ClefStats()
        val detail = buildString {
            append(mode.label)
            if (kind != NoteKind.SINGLE) append(" · ").append(kind.label)
            if (session != SessionMode.COUNT) append(" · ").append(session.label)
            append(" · $questions ${kind.unit}")
        }
        save(
            s.copy(
                clefs = s.clefs + (mode to c.copy(sessions = c.sessions + 1)),
                history = (listOf(SessionRecord(nowMillis(), "notes", detail, percent)) + s.history).take(40),
            )
        )
    }

    /** Retourne true si c'est un nouveau record. */
    fun recordTimed(key: String, score: Int): Boolean {
        val s = _stats.value
        val prev = s.timedBest[key] ?: 0
        if (score <= prev) return false
        save(s.copy(timedBest = s.timedBest + (key to score)))
        return true
    }

    fun recordRhythmSession(key: String, label: String, detail: String, percent: Int) {
        val s = _stats.value
        val r = s.rhythm[key] ?: RhythmStats()
        save(
            s.copy(
                rhythm = s.rhythm + (key to RhythmStats(r.sessions + 1, r.totalPercent + percent, maxOf(r.best, percent))),
                history = (listOf(SessionRecord(nowMillis(), "rythme", "$label · $detail", percent)) + s.history).take(40),
            )
        )
    }

    fun recordChord(exercise: String, quality: String, correctFirstTry: Boolean) {
        val s = _stats.value
        val key = "$exercise:$quality"
        val n = s.chordQualities[key] ?: NoteCounter()
        val d = s.days[today()] ?: DayStats()
        save(
            s.copy(
                chordQualities = s.chordQualities + (key to n.copy(attempts = n.attempts + 1, errors = n.errors + if (correctFirstTry) 0 else 1)),
                days = s.days + (today() to d.copy(attempts = d.attempts + 1, correct = d.correct + if (correctFirstTry) 1 else 0)),
            ),
            persist = false,
        )
    }

    fun recordChordSession(key: String, label: String, questions: Int, percent: Int) {
        val s = _stats.value
        val r = s.chords[key] ?: RhythmStats()
        save(
            s.copy(
                chords = s.chords + (key to RhythmStats(r.sessions + 1, r.totalPercent + percent, maxOf(r.best, percent))),
                history = (listOf(SessionRecord(nowMillis(), "accords", "Accords · $label · $questions accords", percent)) + s.history).take(40),
            )
        )
    }

    fun reset() = save(Stats())

    /** Écrit sur disque (les réponses individuelles sont groupées : écriture au plus toutes les 5 s). */
    private var lastWrite = 0L

    fun flush() = write(_stats.value)

    private fun save(s: Stats, persist: Boolean = true) {
        _stats.value = s
        val now = nowMillis()
        if (persist || now - lastWrite > 5000) write(s)
    }

    private fun write(s: Stats) {
        lastWrite = nowMillis()
        fun nums(vararg v: Number) = buildJsonArray { v.forEach { add(JsonPrimitive(it)) } }
        val o = buildJsonObject {
            put("v", 2)
            put("clefs", buildJsonObject { s.clefs.forEach { (k, v) -> put(k.name, nums(v.attempts, v.correct, v.totalMs, v.sessions)) } })
            put("notes", buildJsonObject { s.notes.forEach { (k, v) -> put(k, nums(v.attempts, v.errors, v.totalMs)) } })
            put("rhythm", buildJsonObject { s.rhythm.forEach { (k, v) -> put(k, nums(v.sessions, v.totalPercent, v.best)) } })
            put("timed", buildJsonObject { s.timedBest.forEach { (k, v) -> put(k, v) } })
            put("chords", buildJsonObject { s.chords.forEach { (k, v) -> put(k, nums(v.sessions, v.totalPercent, v.best)) } })
            put("chordQ", buildJsonObject { s.chordQualities.forEach { (k, v) -> put(k, nums(v.attempts, v.errors, v.totalMs)) } })
            put("days", buildJsonObject { s.days.forEach { (k, v) -> put(k, nums(v.practiceMs, v.attempts, v.correct)) } })
            put("history", buildJsonArray {
                s.history.forEach { h ->
                    add(buildJsonObject { put("t", h.time); put("k", h.kind); put("d", h.detail); put("s", h.score) })
                }
            })
        }
        Storage.set("stats", o.toString())
    }

    private fun load(): Stats {
        val raw = Storage.get("stats") ?: return Stats()
        return try {
            val o = Json.parseToJsonElement(raw).jsonObject
            fun obj(name: String): Map<String, JsonArray> =
                (o[name] as? JsonObject)?.mapValues { it.value.jsonArray } ?: emptyMap()
            fun JsonArray.i(n: Int) = this[n].jsonPrimitive.int
            fun JsonArray.l(n: Int) = this[n].jsonPrimitive.long
            val clefs = obj("clefs").mapNotNull { (k, a) ->
                val mode = ClefMode.entries.firstOrNull { it.name == k } ?: return@mapNotNull null
                mode to ClefStats(a.i(0), a.i(1), a.l(2), a.i(3))
            }.toMap()
            val notes = obj("notes").mapValues { (_, a) -> NoteCounter(a.i(0), a.i(1), a.l(2)) }
            val rhythm = obj("rhythm").mapValues { (_, a) -> RhythmStats(a.i(0), a.l(1), a.i(2)) }
            val timed = (o["timed"] as? JsonObject)?.mapValues { it.value.jsonPrimitive.int } ?: emptyMap()
            val chords = obj("chords").mapValues { (_, a) -> RhythmStats(a.i(0), a.l(1), a.i(2)) }
            val chordQ = obj("chordQ").mapValues { (_, a) -> NoteCounter(a.i(0), a.i(1), a.l(2)) }
            val days = obj("days").mapValues { (_, a) -> DayStats(a.l(0), a.i(1), a.i(2)) }
            val history = (o["history"] as? JsonArray)?.map { e ->
                val h = e.jsonObject
                SessionRecord(h["t"]!!.jsonPrimitive.long, h["k"]!!.jsonPrimitive.content, h["d"]!!.jsonPrimitive.content, h["s"]!!.jsonPrimitive.int)
            } ?: emptyList()
            Stats(clefs, notes, rhythm, timed, chords, chordQ, days, history)
        } catch (e: Exception) {
            Stats()
        }
    }
}
