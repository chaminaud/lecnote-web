package fr.lecnote.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import fr.lecnote.ui.text.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import fr.lecnote.LecNoteApplication
import fr.lecnote.audio.SoundEngine
import fr.lecnote.music.NoteNaming
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(app: LecNoteApplication, onBack: () -> Unit) {
    val s by app.settings.settings.collectAsState()
    var calibrating by remember { mutableStateOf(false) }

    Scaffold(topBar = { BackTopBar("Réglages", onBack) }) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            Section("Objectif quotidien") {
                ChipChoice(listOf(5, 10, 15, 20, 30), s.dailyGoalMin, { "$it min" }) { v -> app.settings.update { it.copy(dailyGoalMin = v) } }
            }
            Section("Piano électronique (MIDI)") {
                val devices by app.midi.devices.collectAsState()
                val status by app.midi.status.collectAsState()
                Text(
                    when {
                        status == "unsupported" -> "Ce navigateur ne gère pas le MIDI. Utilise Chrome, Edge, Opera ou Firefox (Safari ne le permet pas)."
                        status == "denied" -> "L'accès MIDI a été refusé. Autorise-le dans les réglages du site (icône à gauche de l'adresse), puis réessaie."
                        status == "pending" -> "Autorisation MIDI en attente : accepte la demande du navigateur."
                        devices.isEmpty() -> "Aucun clavier détecté. Branche ton piano en USB : il sera reconnu automatiquement, même en cours d'exercice."
                        else -> "Clavier connecté : " + devices.joinToString()
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (status == "denied" || status == "idle") {
                    OutlinedButton(onClick = { app.midi.start() }, modifier = Modifier.fillMaxWidth()) { Text("Activer le MIDI") }
                }
                SwitchRow("Son de l'appli avec le clavier MIDI", s.midiEcho, "À activer si ton clavier ne produit pas de son lui-même") { v ->
                    app.settings.update { it.copy(midiEcho = v) }
                }
                Text(
                    "Astuce : pour les exercices de rythme sans piano, tu peux aussi taper avec la barre d'espace.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Section("Nom des notes") {
                ChipChoice(NoteNaming.entries, s.naming, { it.label }) { n -> app.settings.update { it.copy(naming = n) } }
                Text(
                    if (s.naming == NoteNaming.LATIN) "Le Do central s'appelle Do3." else "Middle C is C4.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Section("Clavier") {
                SwitchRow("Afficher le nom des touches", s.showKeyNames, "Plus facile, mais on apprend moins…") { v ->
                    app.settings.update { it.copy(showKeyNames = v) }
                }
            }
            Section("Volume : ${(s.volume * 100).roundToInt()} %") {
                Slider(
                    value = s.volume,
                    onValueChange = { v -> app.settings.update { it.copy(volume = v) }; app.sound.volume = v },
                    onValueChangeFinished = { app.sound.playPiano(60) },
                )
            }
            Section("Rythme : compensation de latence (${s.latencyMs} ms)") {
                Text(
                    "L'écran tactile et le haut-parleur introduisent un petit retard. " +
                        "La calibration le mesure : tape en même temps que les clics.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Slider(
                    value = s.latencyMs.toFloat(),
                    onValueChange = { v -> app.settings.update { it.copy(latencyMs = (v / 5).roundToInt() * 5) } },
                    valueRange = -100f..250f,
                )
                OutlinedButton(onClick = { calibrating = true }, modifier = Modifier.fillMaxWidth()) { Text("Calibrer") }
            }
            Section("À propos") {
                Text(
                    "Symboles musicaux : police Bravura (Steinberg), licence SIL Open Font License 1.1.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (calibrating) {
        CalibrationDialog(app.sound, onDone = { ms ->
            if (ms != null) app.settings.update { it.copy(latencyMs = ms) }
            calibrating = false
        })
    }
}

/** 16 clics à 100 BPM ; on mesure l'écart moyen (médian) des frappes sur les 12 derniers. */
@Composable
private fun CalibrationDialog(sound: SoundEngine, onDone: (Int?) -> Unit) {
    val scope = rememberCoroutineScope()
    var result by remember { mutableStateOf<Int?>(null) }
    var running by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("Appuie sur Démarrer puis tape sur le pavé en même temps que chaque clic.") }
    val taps = remember { ArrayList<Long>() }
    val clicks = remember { ArrayList<Long>() }

    fun start() {
        taps.clear(); clicks.clear(); result = null
        running = true
        message = "Écoute les 4 premiers clics, puis tape avec eux."
        val beat = sound.sampleRate * 60L / 100
        val first = sound.nowFrame(200)
        val frames = (0 until 16).map { first + it * beat }
        frames.forEachIndexed { i, f -> sound.playClick(i % 4 == 0, f, 0.7f) }
        scope.launch {
            delay(16 * 600L + 500)
            clicks += frames.drop(4).map { sound.frameToNanos(it) }
            val deltas = clicks.mapNotNull { c ->
                taps.map { (it - c) / 1_000_000.0 }.filter { abs(it) < 250 }.minByOrNull { abs(it) }
            }
            running = false
            if (deltas.size < 6) {
                message = "Pas assez de frappes reconnues (${deltas.size}/12). Réessaie."
            } else {
                val median = deltas.sorted()[deltas.size / 2].roundToInt()
                result = median
                message = "Latence mesurée : $median ms (${deltas.size} frappes)."
            }
        }
    }

    AlertDialog(
        onDismissRequest = { sound.cancelScheduled(); onDone(null) },
        title = { Text("Calibration") },
        text = {
            Column {
                Text(message)
                Spacer(Modifier.height(12.dp))
                TapPad(active = running, onTap = { n -> if (running) { taps += n; sound.playTap() } }, modifier = Modifier.fillMaxWidth().height(140.dp))
            }
        },
        confirmButton = {
            if (result != null) TextButton(onClick = { onDone(result) }) { Text("Appliquer") }
            else TextButton(onClick = { start() }, enabled = !running) { Text("Démarrer") }
        },
        dismissButton = { TextButton(onClick = { sound.cancelScheduled(); onDone(null) }) { Text("Annuler") } },
    )
}
