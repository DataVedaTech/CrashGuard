package com.dataveda.crashguard.ui.crash

import android.os.Build
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Emergency
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MedicalInformation
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dataveda.crashguard.R
import com.dataveda.crashguard.core.emergency.AlertMessageBuilder
import com.dataveda.crashguard.core.emergency.EmergencyCaller
import com.dataveda.crashguard.core.emergency.EmergencyState
import com.dataveda.crashguard.data.local.AlertDeliveryEntity
import com.dataveda.crashguard.domain.models.DeliveryStatus
import com.dataveda.crashguard.domain.models.GeoFix
import com.dataveda.crashguard.domain.models.UserResponse
import com.dataveda.crashguard.ui.CrashGuardViewModel
import com.dataveda.crashguard.ui.theme.CrashGuardTheme
import com.dataveda.crashguard.ui.theme.EmergencyRed
import com.dataveda.crashguard.ui.theme.IconBadge
import com.dataveda.crashguard.ui.theme.SafeGreen
import com.dataveda.crashguard.ui.theme.StatusPill
import com.dataveda.crashguard.ui.theme.WarningAmber
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class CrashAlertActivity : ComponentActivity() {

    private val vm: CrashGuardViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureEmergencyWindow()
        setContent {
            CrashGuardTheme(darkTheme = true) {
                val state by vm.emergencyState.collectAsState()
                LaunchedEffect(state) {
                    if (state is EmergencyState.Idle) finish()
                }
                when (val s = state) {
                    is EmergencyState.CheckIn -> CrashCheckInScreen(
                        state = s,
                        onOkay = { vm.respondToCrash(UserResponse.OKAY) },
                        onNeedHelp = { vm.respondToCrash(UserResponse.NEED_HELP) },
                        onFalseAlarm = { vm.respondToCrash(UserResponse.FALSE_ALARM) },
                    )
                    is EmergencyState.Escalated -> SosActiveScreen(
                        state = s,
                        vm = vm,
                    )
                    EmergencyState.Idle -> Box(Modifier.fillMaxSize().background(Color(0xFF121212)))
                }
            }
        }
    }

    private fun configureEmergencyWindow() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.attributes = window.attributes.apply { screenBrightness = 1.0f }
    }
}

@Composable
fun CrashCheckInScreen(
    state: EmergencyState.CheckIn,
    onOkay: () -> Unit,
    onNeedHelp: () -> Unit,
    onFalseAlarm: () -> Unit,
) {
    val bgBrush = Brush.verticalGradient(
        colors = listOf(Color(0xFF2B0709), Color(0xFF160405), Color(0xFF0E0507))
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush)
            .padding(horizontal = 24.dp, vertical = 32.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    color = Color(0xFFFF5252).copy(alpha = 0.18f),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, Color(0xFFFF5252).copy(alpha = 0.5f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = Color(0xFFFF8A80),
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "CONFIDENCE SCORE ${state.confidence}/100",
                            color = Color(0xFFFFCDD2),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.crash_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color(0xFFFF8A80),
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = stringResource(R.string.crash_are_you_okay),
                    fontSize = 34.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                )
            }

            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(240.dp)) {
                val progress = if (state.totalSeconds > 0) {
                    state.secondsLeft.toFloat() / state.totalSeconds.toFloat()
                } else 0f
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        color = Color(0xFFFF5252).copy(alpha = 0.12f),
                        radius = size.minDimension / 2f,
                    )
                    val stroke = Stroke(width = 18.dp.toPx(), cap = StrokeCap.Round)
                    drawArc(
                        color = Color(0xFF4A1518),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = stroke,
                    )
                    drawArc(
                        color = Color(0xFFFF5252),
                        startAngle = -90f,
                        sweepAngle = 360f * progress,
                        useCenter = false,
                        style = stroke,
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = state.secondsLeft.toString(),
                        fontSize = 76.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                    )
                    Text(
                        text = "SECONDS LEFT",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        color = Color(0xFFFFCDD2),
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = stringResource(R.string.crash_countdown_copy, state.secondsLeft),
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                    color = Color(0xFFFFEBEE),
                )
                Surface(
                    color = Color.White.copy(alpha = 0.08f),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            Icons.Default.GpsFixed,
                            contentDescription = null,
                            tint = if (state.fix != null) Color(0xFF4ADE80) else WarningAmber,
                            modifier = Modifier.size(16.dp),
                        )
                        LocationStatusLine(fix = state.fix, locating = state.locating)
                    }
                }
            }

            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Bystander Guidance Banner on Check-In Screen so a passerby doesn't press "I'm Okay"
                Surface(
                    onClick = onNeedHelp,
                    color = WarningAmber.copy(alpha = 0.20f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Default.MedicalInformation, contentDescription = null, tint = Color(0xFFFDE68A), modifier = Modifier.size(22.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "BYSTANDER / PASSERBY? TAP HERE TO HELP",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFFFDE68A),
                            )
                            Text(
                                text = "Do NOT tap 'I'm Okay' if the victim is injured. Tap here or 'NEED HELP' to view Medical Info & Call Family / 108 Ambulance.",
                                fontSize = 11.sp,
                                color = Color.White,
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Button(
                        onClick = onOkay,
                        modifier = Modifier.weight(1f).height(80.dp),
                        shape = RoundedCornerShape(20.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SafeGreen, contentColor = Color.White),
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(24.dp))
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.crash_im_okay).uppercase(),
                                fontSize = 17.sp,
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                    Button(
                        onClick = onNeedHelp,
                        modifier = Modifier.weight(1f).height(80.dp),
                        shape = RoundedCornerShape(20.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EmergencyRed, contentColor = Color.White),
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.Emergency, contentDescription = null, modifier = Modifier.size(24.dp))
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.crash_need_help).uppercase(),
                                fontSize = 17.sp,
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
                OutlinedButton(
                    onClick = onFalseAlarm,
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, Color(0xFFFFCDD2).copy(alpha = 0.4f)),
                ) {
                    Icon(Icons.Default.Close, contentDescription = null, tint = Color(0xFFFFCDD2), modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.crash_false_alarm),
                        color = Color(0xFFFFCDD2),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SosActiveScreen(
    state: EmergencyState.Escalated,
    vm: CrashGuardViewModel,
) {
    val context = LocalContext.current
    val contacts by vm.contacts.collectAsState()
    val profile by vm.profile.collectAsState()
    val sirenActive by vm.sirenActive.collectAsState()
    val incident by vm.observeIncident(state.incidentId).collectAsState(initial = null)
    val deliveries by vm.observeDeliveries(state.incidentId).collectAsState(initial = emptyList())
    val primaryContact = contacts.firstOrNull { it.isPrimary } ?: contacts.firstOrNull()

    // Bystander first-aid guide overlay. Pure UI state: opening/closing it never touches the
    // EmergencyEscalationManager, so the SOS session, auto-call countdown, SMS and live location
    // keep running. Keyed to the incident so it survives recomposition/rotation of the same SOS.
    var bystanderGuideOpen by rememberSaveable(state.incidentId) { mutableStateOf(false) }
    // System Back while the guide is open returns to the SOS screen instead of leaving it.
    BackHandler(enabled = bystanderGuideOpen) { bystanderGuideOpen = false }

    // Offline Text-To-Speech voice helper for bystanders
    var ttsEngine by remember { mutableStateOf<TextToSpeech?>(null) }
    val bystanderSpeechText = remember(profile.name, profile.bloodGroup) {
        buildString {
            append("Emergency! The owner of this phone")
            if (profile.name.isNotBlank()) append(", ${profile.name},")
            append(" has been in an accident or emergency. ")
            if (profile.bloodGroup.isNotBlank()) append("Blood group is ${profile.bloodGroup}. ")
            append("If you are a bystander nearby, please look at the phone screen and tap Call Family or Call 108 Ambulance.")
        }
    }

    DisposableEffect(context) {
        var engine: TextToSpeech? = null
        engine = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                engine?.language = java.util.Locale.ENGLISH
                ttsEngine = engine
            }
        }
        onDispose {
            runCatching {
                engine?.stop()
                engine?.shutdown()
            }
        }
    }

    val quickNotes = listOf(
        "Unsafe Cab / Auto",
        "Being Followed",
        "Send Police Immediately",
        stringResource(R.string.note_injured),
        stringResource(R.string.note_other_injured),
        stringResource(R.string.note_fire),
        stringResource(R.string.note_trapped),
        stringResource(R.string.note_hazard),
        stringResource(R.string.note_ambulance),
    )

    Box(modifier = Modifier.fillMaxSize()) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color(0xFF0E131A),
        contentColor = Color.White,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(EmergencyRed.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Default.Emergency, contentDescription = null, tint = Color(0xFFFF6B6B), modifier = Modifier.size(28.dp))
                }
                Column {
                    StatusPill(text = "SOS ESCALATED", color = Color(0xFFFF6B6B))
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.sos_title),
                        style = MaterialTheme.typography.headlineLarge,
                        color = Color.White,
                    )
                }
            }

            Text(
                text = if (contacts.isNotEmpty()) stringResource(R.string.sos_subtitle_shared)
                else stringResource(R.string.sos_subtitle_no_contacts),
                style = MaterialTheme.typography.bodyLarge,
                color = Color(0xFFCBD5E1),
            )

            // National emergency number 112 (dials 112 itself)
            Call112Button(onClick = { EmergencyCaller.callNational112(context) })

            // Primary Dual Indian Emergency Call Row: 108 Ambulance & 100 Police
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = { EmergencyCaller.callAmbulance108(context) },
                    modifier = Modifier.weight(1f).height(74.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmergencyRed, contentColor = Color.White),
                ) {
                    Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text("CALL 108", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                        Text("AMBULANCE", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFFCDD2))
                    }
                }
                Button(
                    onClick = { EmergencyCaller.callPolice100(context) },
                    modifier = Modifier.weight(1f).height(74.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E3A8A), contentColor = Color.White),
                ) {
                    Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text("CALL 100", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                        Text("POLICE", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFFBFDBFE))
                    }
                }
            }

            // Indian Highway & Women's Emergency Helplines Strip (1033, 1091, 181, 101)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                listOf(
                    "1033" to "Highway Amb",
                    "1091" to "Women Police",
                    "181" to "Women Help",
                    "101" to "Fire Brigade",
                ).forEach { (num, label) ->
                    OutlinedButton(
                        onClick = { EmergencyCaller.callNumber(context, num) },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, EmergencyRed.copy(alpha = 0.7f)),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("CALL $num", color = Color(0xFFFF8A80), fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                            Text(label, color = Color(0xFFCBD5E1), fontSize = 10.sp, maxLines = 1)
                        }
                    }
                }
            }

            // Bystander help button: opens the offline first-aid guide on the lock screen
            BystanderHelpButton(onClick = { bystanderGuideOpen = true })

            // BYSTANDER / PASSERBY RESCUE INSTRUCTIONS & VICTIM MEDICAL CARD
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1C160B)),
                border = BorderStroke(1.5.dp, WarningAmber),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            IconBadge(Icons.Default.MedicalInformation, tint = WarningAmber, size = 42.dp, iconSize = 22.dp)
                            Column {
                                StatusPill(text = "FOR BYSTANDER / HELPER", color = WarningAmber)
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "Found This Person? Please Help!",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                )
                            }
                        }
                    }

                    // Silence Siren (without closing SOS) + Speak Instructions Aloud
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        if (sirenActive) {
                            Button(
                                onClick = { vm.stopDeterrentSiren() },
                                colors = ButtonDefaults.buttonColors(containerColor = WarningAmber, contentColor = Color.Black),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.AutoMirrored.Filled.VolumeOff, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Silence Siren Only", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                vm.stopDeterrentSiren()
                                ttsEngine?.speak(bystanderSpeechText, TextToSpeech.QUEUE_FLUSH, null, "bystander_guide")
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, WarningAmber),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = Color(0xFFFDE68A), modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Speak Audio Guide", color = Color(0xFFFDE68A), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }

                    // Victim Identity & Consented Medical Card
                    Surface(
                        color = Color(0xFF0E131A),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, Color(0xFF334155)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Default.Person, contentDescription = null, tint = Color(0xFF67E8F9), modifier = Modifier.size(18.dp))
                                    Text(
                                        text = profile.name.ifBlank { "Phone Owner (Victim)" },
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White,
                                        fontSize = 15.sp,
                                    )
                                }
                                if (profile.bloodGroup.isNotBlank()) {
                                    StatusPill(text = "BLOOD: ${profile.bloodGroup}", color = EmergencyRed)
                                }
                            }
                            if (profile.allergies.isNotBlank()) {
                                Text("• Allergies: ${profile.allergies}", color = Color(0xFFFCA5A5), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                            if (profile.conditions.isNotBlank()) {
                                Text("• Medical Conditions: ${profile.conditions}", color = Color(0xFFFDE68A), fontSize = 12.sp)
                            }
                            if (profile.medications.isNotBlank()) {
                                Text("• Medications: ${profile.medications}", color = Color(0xFFCBD5E1), fontSize = 12.sp)
                            }
                            if (profile.insurance.isNotBlank()) {
                                Text("• Insurance: ${profile.insurance}", color = Color(0xFF93C5FD), fontSize = 12.sp)
                            }
                            if (profile.abhaId.isNotBlank()) {
                                Text("• ABHA Health ID: ${profile.abhaId}", color = Color(0xFF67E8F9), fontSize = 12.sp)
                            }
                        }
                    }

                    // 1-Tap Call Primary Family Contact Button for Bystander
                    if (primaryContact != null) {
                        Button(
                            onClick = { EmergencyCaller.dial(context, primaryContact.phone) },
                            colors = ButtonDefaults.buttonColors(containerColor = SafeGreen, contentColor = Color.White),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(54.dp),
                        ) {
                            Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "CALL FAMILY: ${primaryContact.name.uppercase()} (${primaryContact.phone})",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp,
                            )
                        }
                    }

                    // Bystander Guided CPR launcher
                    androidx.compose.material3.Button(
                        onClick = { context.startActivity(com.dataveda.crashguard.ui.cpr.CprGuideActivity.intent(context)) },
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = EmergencyRed),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("NOT BREATHING? START GUIDED CPR", fontWeight = FontWeight.ExtraBold)
                    }

                    // 4-Panel Visual Cartoon First-Aid Guide for Panicked Bystanders
                    Text(
                        text = "VISUAL FIRST-AID GUIDE (DO'S & DON'TS)",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFFFDE68A),
                        letterSpacing = 0.5.sp,
                    )

                    BystanderFirstAidSteps()
                }
            }

            state.autoCallSecondsLeft?.let { sec ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF4A1818)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(R.string.sos_autocall_banner, sec),
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = { vm.cancelAutoCall() }) {
                            Text(stringResource(R.string.sos_cancel_autocall), color = Color(0xFFFFCDD2))
                        }
                    }
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF17202B)),
                border = BorderStroke(1.dp, Color(0xFF283545)),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            IconBadge(
                                icon = Icons.Default.LocationOn,
                                tint = if (state.sharingActive) Color(0xFF4ADE80) else Color.Gray,
                                size = 40.dp,
                                iconSize = 22.dp,
                            )
                            Text(
                                text = if (state.sharingActive) stringResource(R.string.sos_sharing_active)
                                else stringResource(R.string.sos_sharing_stopped),
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                            )
                        }
                    }
                    LocationStatusLine(fix = state.fix, locating = state.locating)
                    state.fix?.let { fix ->
                        Surface(
                            color = Color(0xFF0E1620),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, Color(0xFF233243)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = fix.mapsLink,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFF67E8F9),
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }
                    if (state.sharingActive) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = { vm.stopSharing() },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, Color(0xFF475569)),
                            ) {
                                Icon(Icons.Default.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.sos_stop_sharing), color = Color.White)
                            }
                            OutlinedButton(
                                onClick = { vm.extendSharing() },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, Color(0xFF475569)),
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.sos_extend_sharing), color = Color.White)
                            }
                        }
                    }
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF17202B)),
                border = BorderStroke(1.dp, Color(0xFF283545)),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        IconBadge(Icons.Default.EditNote, tint = Color(0xFF60A5FA), size = 38.dp, iconSize = 20.dp)
                        Text(stringResource(R.string.sos_quick_notes), style = MaterialTheme.typography.titleMedium)
                    }
                    if (!incident?.notes.isNullOrBlank()) {
                        Surface(
                            color = WarningAmber.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = incident?.notes.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFFDE68A),
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        quickNotes.forEach { note ->
                            AssistChip(
                                onClick = { vm.addQuickNote(note) },
                                label = { Text(note, color = Color.White) },
                                colors = AssistChipDefaults.assistChipColors(containerColor = Color(0xFF243242)),
                            )
                        }
                    }
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF17202B)),
                border = BorderStroke(1.dp, Color(0xFF283545)),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.sos_contacts_status), style = MaterialTheme.typography.titleMedium)
                    if (deliveries.isEmpty()) {
                        contacts.forEach { c ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("${c.name} (${c.phone})")
                                IconButton(onClick = { EmergencyCaller.dial(context, c.phone) }) {
                                    Icon(Icons.Default.Call, contentDescription = stringResource(R.string.contacts_call))
                                }
                            }
                        }
                    } else {
                        deliveries.forEach { d ->
                            DeliveryRow(
                                delivery = d,
                                onCall = { EmergencyCaller.dial(context, d.phone) },
                                onRetry = { vm.retrySms(d.id) },
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (contacts.isNotEmpty()) {
                            OutlinedButton(
                                onClick = { vm.openSmsComposer(context) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Icon(Icons.Default.Sms, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.sos_send_sms_app), color = Color.White)
                            }
                        }
                        incident?.let { inc ->
                            OutlinedButton(
                                onClick = { vm.shareIncidentText(context, inc, deliveries) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.sos_share_report), color = Color.White)
                            }
                        }
                    }
                }
            }

            Button(
                onClick = { vm.closeIncident(markSafe = true) },
                modifier = Modifier.fillMaxWidth().height(60.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SafeGreen, contentColor = Color.White),
            ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null)
                Spacer(Modifier.width(10.dp))
                Text(stringResource(R.string.sos_im_safe_close), style = MaterialTheme.typography.labelLarge)
            }

            Text(
                text = stringResource(R.string.disclaimer_primary),
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFF94A3B8),
            )
        }
    }

    // Drawn on top of the SOS screen (which stays composed underneath), so returning is instant
    // and lands on the same SOS session and scroll position.
    if (bystanderGuideOpen) {
        BystanderGuideScreen(
            autoCallSecondsLeft = state.autoCallSecondsLeft,
            onCall112 = { EmergencyCaller.callNational112(context) },
            onBackToSos = { bystanderGuideOpen = false },
        )
    }
    }
}

@Composable
private fun LocationStatusLine(fix: GeoFix?, locating: Boolean) {
    val text = when {
        fix != null && fix.isLastKnown -> stringResource(
            R.string.crash_location_last_known,
            AlertMessageBuilder.timestamp(fix.timeMillis),
        )
        fix != null -> stringResource(
            R.string.crash_location_ready,
            "%.4f, %.4f".format(java.util.Locale.US, fix.latitude, fix.longitude),
        )
        locating -> stringResource(R.string.crash_locating)
        else -> stringResource(R.string.crash_location_unavailable)
    }
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = if (fix?.isLastKnown == true) Color(0xFFFBBF24) else Color(0xFFCBD5E1),
    )
}

@Composable
private fun DeliveryRow(
    delivery: AlertDeliveryEntity,
    onCall: () -> Unit,
    onRetry: () -> Unit,
) {
    val badgeColor = when (delivery.status) {
        DeliveryStatus.DELIVERED, DeliveryStatus.SENT -> SafeGreen
        DeliveryStatus.SENDING, DeliveryStatus.QUEUED -> WarningAmber
        DeliveryStatus.FAILED, DeliveryStatus.MANUAL_REQUIRED -> EmergencyRed
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(delivery.contactName, fontWeight = FontWeight.Bold, color = Color.White)
            Text(
                text = "${delivery.phone} • ${delivery.status.name} (attempt ${delivery.attempts})",
                style = MaterialTheme.typography.bodyMedium,
                color = badgeColor,
            )
        }
        Row {
            if (delivery.status == DeliveryStatus.FAILED) {
                IconButton(onClick = onRetry) {
                    Icon(Icons.Default.Refresh, contentDescription = "Retry", tint = Color.White)
                }
            }
            IconButton(onClick = onCall) {
                Icon(Icons.Default.Call, contentDescription = "Call", tint = Color.White)
            }
        }
    }
}

@Composable
private fun BystanderVisualCartoonCard(
    stepBadge: String,
    badgeColor: Color,
    imageRes: Int,
    title: String,
    subtitle: String,
) {
    Surface(
        color = Color(0xFF0E131A),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            StatusPill(text = stepBadge, color = badgeColor)
            Image(
                painter = painterResource(id = imageRes),
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(175.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White),
            )
            Text(
                text = title,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 15.sp,
                color = Color.White,
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = Color(0xFFCBD5E1),
            )
        }
    }
}

/** The existing 4-panel visual first-aid guide, shared by the SOS screen and the full guide. Bundled drawables only, so it works offline. */
@Composable
private fun BystanderFirstAidSteps() {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        BystanderVisualCartoonCard(
            stepBadge = "STEP 1 • NECK & HELMET SAFETY",
            badgeColor = EmergencyRed,
            imageRes = R.drawable.bystander_step1_helmet,
            title = "DO NOT Pull Off Helmet or Bend Neck!",
            subtitle = "Forcefully removing a helmet can paralyze a spine injury. Keep the head & neck straight and still unless there is fire.",
        )

        BystanderVisualCartoonCard(
            stepBadge = "STEP 2 • BREATHING & BLEEDING",
            badgeColor = SafeGreen,
            imageRes = R.drawable.bystander_step2_bleeding,
            title = "Check Breathing & Press Cloth on Bleeding",
            subtitle = "Check if the chest rises. If there is bleeding, press a clean cloth firmly on the wound to stop blood loss.",
        )

        BystanderVisualCartoonCard(
            stepBadge = "STEP 3 • CALL 108 & SHARE GPS",
            badgeColor = WarningAmber,
            imageRes = R.drawable.bystander_step3_call108,
            title = "Tap 'CALL 108' & Read GPS Location Below",
            subtitle = "Call 108 Ambulance and the Victim's Family button above. Tell the operator the exact GPS coordinates shown below.",
        )

        BystanderVisualCartoonCard(
            stepBadge = "PROTECTED BY SUPREME COURT LAW",
            badgeColor = SafeGreen,
            imageRes = R.drawable.bystander_step4_samaritan,
            title = "Good Samaritan Law: ₹0 Cost & Zero Police Trouble",
            subtitle = "In India, helpers cannot be forced to pay hospital bills or be detained by police for helping an accident victim.",
        )
    }
}

@Composable
private fun Call112Button(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Button(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().height(74.dp),
        shape = RoundedCornerShape(20.dp),
        colors = ButtonDefaults.buttonColors(containerColor = EmergencyRed, contentColor = Color.White),
    ) {
        Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(26.dp))
        Spacer(Modifier.width(10.dp))
        Column {
            Text(stringResource(R.string.sos_call_national_112), fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
            Text(
                stringResource(R.string.sos_call_national_112_sub),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFFFCDD2),
            )
        }
    }
}

/** Bystander entry point. The label is intentionally long and must wrap, never truncate (no maxLines, no fixed height). */
@Composable
private fun BystanderHelpButton(onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp),
        shape = RoundedCornerShape(20.dp),
        colors = ButtonDefaults.buttonColors(containerColor = WarningAmber, contentColor = Color.Black),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Icon(Icons.Default.MedicalInformation, contentDescription = null, modifier = Modifier.size(28.dp))
        Spacer(Modifier.width(12.dp))
        Text(
            text = stringResource(R.string.sos_bystander_help_button),
            modifier = Modifier.weight(1f),
            fontSize = 17.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Start,
            softWrap = true,
        )
    }
}

/**
 * Full-screen bystander guide shown over the lock-screen SOS. Offline-only content.
 * CALL 112 and Back to SOS stay pinned at the bottom; the guide itself scrolls.
 */
@Composable
private fun BystanderGuideScreen(
    autoCallSecondsLeft: Int?,
    onCall112: () -> Unit,
    onBackToSos: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color(0xFF0E131A),
        contentColor = Color.White,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 8.dp, end = 16.dp, top = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onBackToSos) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = Color(0xFFFDE68A))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.bystander_guide_back), color = Color(0xFFFDE68A), fontWeight = FontWeight.Bold)
                }
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(R.string.bystander_guide_title),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                )
                Text(
                    text = stringResource(R.string.bystander_guide_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFCBD5E1),
                )
                Surface(
                    color = EmergencyRed.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, EmergencyRed.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = autoCallSecondsLeft?.let { stringResource(R.string.sos_autocall_banner, it) }
                            ?: stringResource(R.string.bystander_guide_sos_active),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFFFFCDD2),
                        modifier = Modifier.padding(12.dp),
                    )
                }
                // Guided CPR opens in the emergency task, so closing it returns here (also over the lock screen).
                val ctx = LocalContext.current
                Button(
                    onClick = { ctx.startActivity(com.dataveda.crashguard.ui.cpr.CprGuideActivity.intent(ctx)) },
                    colors = ButtonDefaults.buttonColors(containerColor = EmergencyRed, contentColor = Color.White),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                ) {
                    Text("NOT BREATHING? START GUIDED CPR", fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
                }
                BystanderFirstAidSteps()
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0B1016))
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Call112Button(onClick = onCall112)
                OutlinedButton(
                    onClick = onBackToSos,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, Color(0xFFFDE68A).copy(alpha = 0.7f)),
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = Color(0xFFFDE68A), modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.bystander_guide_back), color = Color(0xFFFDE68A), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
