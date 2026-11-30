package com.dataveda.crashguard.ui.cpr

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dataveda.crashguard.ui.theme.CrashGuardTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Phases of the Bystander Guided CPR flow. */
enum class CprPhase { CHECK_RESPONSIVE, CALL_HELP, COMPRESSIONS, BREATHS }

const val CPR_COMPRESSIONS_PER_CYCLE = 30
const val CPR_DEFAULT_BPM = 110

/** Pure state machine for CPR guidance (unit-testable). */
data class CprState(
    val phase: CprPhase = CprPhase.CHECK_RESPONSIVE,
    val compression: Int = 0,
    val cycle: Int = 0,
) {
    fun onBeat(): CprState = if (phase != CprPhase.COMPRESSIONS) this else {
        val next = compression + 1
        if (next >= CPR_COMPRESSIONS_PER_CYCLE) copy(compression = CPR_COMPRESSIONS_PER_CYCLE, phase = CprPhase.BREATHS)
        else copy(compression = next)
    }

    fun onBreathsDone(): CprState = copy(phase = CprPhase.COMPRESSIONS, compression = 0, cycle = cycle + 1)
}

/** Standalone host so CPR can be launched from the crash alert screen (even over lock screen). */
class CprGuideActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true); setTurnScreenOn(true)
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContent { CrashGuardTheme { CprGuideScreen(onBack = { finish() }) } }
    }

    companion object {
        fun intent(context: Context) = Intent(context, CprGuideActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CprGuideScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var state by remember { mutableStateOf(CprState()) }
    var soundOn by remember { mutableStateOf(true) }
    var vibrateOn by remember { mutableStateOf(true) }
    val pulse = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    val tone = remember { runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 90) }.getOrNull() }
    val vibrator = remember { context.vibrator() }
    DisposableEffect(Unit) { onDispose { tone?.release() } }

    // Metronome: ~110 BPM beat during compression phase.
    LaunchedEffect(state.phase) {
        if (state.phase != CprPhase.COMPRESSIONS) return@LaunchedEffect
        val interval = 60_000L / CPR_DEFAULT_BPM
        while (state.phase == CprPhase.COMPRESSIONS) {
            state = state.onBeat()
            if (soundOn) tone?.startTone(ToneGenerator.TONE_PROP_BEEP, 60)
            if (vibrateOn) vibrator?.pulse()
            scope.launch {
                pulse.snapTo(1.25f); pulse.animateTo(1f, tween((interval * 0.8).toInt()))
            }
            delay(interval)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Bystander Guided CPR", fontWeight = FontWeight.Bold) },
                navigationIcon = { TextButton(onClick = onBack) { Text("Back") } },
            )
        }
    ) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            StepIndicator(state.phase)
            when (state.phase) {
                CprPhase.CHECK_RESPONSIVE -> InstructionCard(
                    "Step 1: Check responsiveness",
                    "Make sure the scene is safe: fast traffic, fire, exposed wires. Tap the person's shoulders and shout \"Are you OK?\". " +
                        "Look, listen and feel for normal breathing for no more than 10 seconds. Gasping is not normal breathing. " +
                        "At the same time, feel for a pulse with two fingers on the side of the neck beside the windpipe. " +
                        "No normal breathing and no pulse: start CPR. If you are not sure whether you can feel a pulse, start CPR.",
                ) {
                    Button(onClick = { state = state.copy(phase = CprPhase.CALL_HELP) }, Modifier.fillMaxWidth()) {
                        Text("No breathing and no pulse – start CPR")
                    }
                }
                CprPhase.CALL_HELP -> InstructionCard(
                    "Step 2: Call 112 and get an AED",
                    "Call 112 now, or ask someone nearby to call and put the phone on speaker. " +
                        "Ask someone to look for an AED (defibrillator). Lay the person flat on their back on a firm surface. " +
                        "If a rider is wearing a helmet, remove it only now that CPR is needed, with two people: one holds the head and neck still and in line.",
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { context.dial("112") }, Modifier.weight(1f)) { Text("Call 112") }
                        Button(onClick = { context.dial("108") }, Modifier.weight(1f)) { Text("Call 108") }
                    }
                    Button(
                        onClick = { state = state.copy(phase = CprPhase.COMPRESSIONS, compression = 0) },
                        Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    ) { Text("Start chest compressions") }
                }
                CprPhase.COMPRESSIONS -> {
                    InstructionCard(
                        "Step 3: 30 chest compressions",
                        "Heel of one hand on the centre of the chest (lower half of the breastbone), other hand on top, fingers locked. " +
                            "Shoulders straight above your hands, elbows locked. Push hard 5–6 cm deep at 100–120 per minute, " +
                            "following the beat. Let the chest fully rise between pushes. If someone can help, swap every 2 minutes.",
                    )
                    Box(
                        Modifier.size(200.dp).scale(pulse.value).background(MaterialTheme.colorScheme.error, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${state.compression}", color = Color.White, fontSize = 64.sp, fontWeight = FontWeight.Bold)
                            Text("of $CPR_COMPRESSIONS_PER_CYCLE  •  PUSH", color = Color.White)
                        }
                    }
                }
                CprPhase.BREATHS -> InstructionCard(
                    "Step 4: 2 rescue breaths",
                    "Only if trained: tilt head back, lift chin, pinch the nose, seal your mouth over theirs and give 2 breaths " +
                        "(1 second each) watching the chest rise. If a neck or spine injury is possible, do NOT tilt the head. " +
                        "If untrained, unsure or unwilling, skip breaths and continue compressions only.",
                ) {
                    Button(onClick = { state = state.onBreathsDone() }, Modifier.fillMaxWidth()) {
                        Text("Breaths done – next cycle")
                    }
                }
            }
            Text("Cycles completed: ${state.cycle}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Beep"); Switch(checked = soundOn, onCheckedChange = { soundOn = it })
                Text("Vibrate"); Switch(checked = vibrateOn, onCheckedChange = { vibrateOn = it })
            }
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)) {
                Text(
                    "AED tip: As soon as an AED arrives, switch it on and follow its voice prompts. Attach pads to bare chest, " +
                        "stand clear during analysis/shock, then resume compressions immediately. Continue CPR until help " +
                        "arrives or the person shows signs of life (breathes normally, has a pulse, moves, opens eyes). If they start breathing " +
                        "normally and have a pulse, roll them onto their side (recovery position) and keep checking their breathing and pulse.",
                    Modifier.padding(12.dp),
                )
            }
            OutlinedButton(
                onClick = { state = CprState(); onBack() },
                Modifier.fillMaxWidth(),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) { Text("Stop CPR", fontWeight = FontWeight.Bold) }
        }
    }
}

@Composable
private fun StepIndicator(phase: CprPhase) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        CprPhase.values().forEach { p ->
            AssistChip(onClick = {}, label = { Text("${p.ordinal + 1}") }, enabled = p == phase)
        }
    }
}

@Composable
private fun InstructionCard(title: String, body: String, actions: @Composable ColumnScope.() -> Unit = {}) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(body)
            actions()
        }
    }
}

private fun Context.dial(number: String) {
    runCatching { startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}

@Suppress("DEPRECATION")
private fun Context.vibrator(): Vibrator? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
        (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
    else getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator

@Suppress("DEPRECATION")
private fun Vibrator.pulse() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) vibrate(VibrationEffect.createOneShot(40, VibrationEffect.DEFAULT_AMPLITUDE))
    else vibrate(40)
}
