package com.dataveda.crashguard.ui.crash

import androidx.annotation.ArrayRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MedicalInformation
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dataveda.crashguard.R
import com.dataveda.crashguard.core.emergency.AlertMessageBuilder
import com.dataveda.crashguard.data.local.ContactEntity
import com.dataveda.crashguard.domain.models.EmergencyProfile
import com.dataveda.crashguard.domain.models.GeoFix
import com.dataveda.crashguard.ui.cpr.CprGuideActivity
import com.dataveda.crashguard.ui.theme.EmergencyRed
import com.dataveda.crashguard.ui.theme.SafeGreen
import com.dataveda.crashguard.ui.theme.StatusPill
import com.dataveda.crashguard.ui.theme.WarningAmber

/**
 * The only bystander element on the SOS screen: one big question button.
 * Tapping it opens [BystanderGuideScreen]; the SOS screen itself carries no first-aid content.
 */
@Composable
internal fun BystanderHelpButton(onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp),
        shape = RoundedCornerShape(24.dp),
        colors = ButtonDefaults.buttonColors(containerColor = WarningAmber, contentColor = Color.Black),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = stringResource(R.string.bystander_ask_title),
                fontSize = 24.sp,
                lineHeight = 30.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
            )
            Surface(color = Color.Black, contentColor = Color.White, shape = RoundedCornerShape(50)) {
                Text(
                    text = stringResource(R.string.bystander_ask_yes),
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
internal fun Call112Button(onClick: () -> Unit, modifier: Modifier = Modifier) {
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

/**
 * Full-screen bystander guide shown over the lock-screen SOS. Offline-only content (strings + bundled images).
 * Follows crashfreeindia.org/blog/first-aid-guide. CALL 112 and Back to SOS stay pinned at the bottom.
 * Pure UI: opening or closing it never touches the SOS session or its countdowns.
 */
@Composable
internal fun BystanderGuideScreen(
    profile: EmergencyProfile,
    primaryContact: ContactEntity?,
    fix: GeoFix?,
    crashDetectedAt: Long?,
    autoCallSecondsLeft: Int?,
    onSpeak: () -> Unit,
    onCall112: () -> Unit,
    onCallFamily: (String) -> Unit,
    onBackToSos: () -> Unit,
) {
    val context = LocalContext.current
    val openCpr = { context.startActivity(CprGuideActivity.intent(context)) }

    Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFF0E131A), contentColor = Color.White) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 8.dp, end = 12.dp, top = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onBackToSos) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = Color(0xFFFDE68A))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.bystander_guide_back), color = Color(0xFFFDE68A), fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.weight(1f))
                OutlinedButton(
                    onClick = onSpeak,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, WarningAmber),
                ) {
                    Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = Color(0xFFFDE68A), modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.bystander_guide_speak), color = Color(0xFFFDE68A), fontSize = 12.sp)
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = stringResource(R.string.bystander_guide_title),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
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

                // Fast path for the most time-critical case.
                Button(
                    onClick = openCpr,
                    colors = ButtonDefaults.buttonColors(containerColor = EmergencyRed, contentColor = Color.White),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp),
                ) {
                    Icon(Icons.Default.Favorite, contentDescription = null)
                    Spacer(Modifier.width(10.dp))
                    Text(stringResource(R.string.bystander_cpr_quick), fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, textAlign = TextAlign.Center)
                }

                GuideSection(1, R.string.bystander_s1_title, WarningAmber, R.array.bystander_s1_points, imageRes = R.drawable.bystander_scene_safety)

                GuideSection(2, R.string.bystander_s2_title, EmergencyRed, R.array.bystander_s2_points, imageRes = R.drawable.bystander_call_112) {
                    LocationForOperator(fix)
                    if (primaryContact != null && primaryContact.phone.isNotBlank()) {
                        Button(
                            onClick = { onCallFamily(primaryContact.phone) },
                            colors = ButtonDefaults.buttonColors(containerColor = SafeGreen, contentColor = Color.White),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                        ) {
                            Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                stringResource(R.string.bystander_s2_call_family, "${primaryContact.name} (${primaryContact.phone})"),
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }

                GuideSection(3, R.string.bystander_s3_title, Color(0xFF67E8F9), null) {
                    VictimMedicalCard(profile)
                }

                GuideSection(4, R.string.bystander_s4_title, SafeGreen, R.array.bystander_s4_points, imageRes = R.drawable.bystander_airway_breathing)

                GuideSection(5, R.string.bystander_s5_title, EmergencyRed, R.array.bystander_s5_points, imageRes = R.drawable.bystander_cpr_compressions) {
                    Button(
                        onClick = openCpr,
                        colors = ButtonDefaults.buttonColors(containerColor = EmergencyRed, contentColor = Color.White),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                    ) {
                        Text(stringResource(R.string.bystander_cpr_open), fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
                    }
                }

                GuideSection(6, R.string.bystander_s6_title, Color(0xFF60A5FA), R.array.bystander_s6_points, imageRes = R.drawable.bystander_recovery_position)

                GuideSection(7, R.string.bystander_s7_title, EmergencyRed, R.array.bystander_s7_points, imageRes = R.drawable.bystander_step2_bleeding)

                GuideSection(8, R.string.bystander_s8_title, WarningAmber, R.array.bystander_s8_points, imageRes = R.drawable.bystander_step1_helmet)

                GuideSection(9, R.string.bystander_s9_title, SafeGreen, R.array.bystander_s9_points, imageRes = R.drawable.bystander_comfort_time) {
                    if (crashDetectedAt != null) {
                        Text(
                            stringResource(R.string.bystander_s9_detected, AlertMessageBuilder.timestamp(crashDetectedAt)),
                            color = Color(0xFFFDE68A),
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                GuideSection(10, R.string.bystander_s10_title, EmergencyRed, R.array.bystander_s10_points, imageRes = R.drawable.bystander_donts)

                GuideSection(11, R.string.bystander_s11_title, SafeGreen, R.array.bystander_s11_points, imageRes = R.drawable.bystander_step4_samaritan)

                Spacer(Modifier.height(8.dp))
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0B1016))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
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

@Composable
private fun GuideSection(
    number: Int,
    title: Int,
    accent: Color,
    @ArrayRes points: Int?,
    imageRes: Int? = null,
    extra: @Composable ColumnScope.() -> Unit = {},
) {
    Surface(
        color = Color(0xFF151C26),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(color = accent, shape = CircleShape, modifier = Modifier.size(30.dp)) {
                    Column(verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$number", color = Color.Black, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                    }
                }
                Text(
                    stringResource(title),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 17.sp,
                    lineHeight = 22.sp,
                    color = Color.White,
                    modifier = Modifier.weight(1f),
                )
            }
            if (imageRes != null) {
                val painter = painterResource(id = imageRes)
                val size = painter.intrinsicSize
                val ratio = if (size.width > 0f && size.height > 0f) size.width / size.height else 4f / 3f
                Image(
                    painter = painter,
                    contentDescription = stringResource(title),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(ratio)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White),
                )
            }
            if (points != null) {
                stringArrayResource(points).forEach { point ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("•", color = accent, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                        Text(point, color = Color(0xFFE2E8F0), fontSize = 15.sp, lineHeight = 21.sp, modifier = Modifier.weight(1f))
                    }
                }
            }
            extra()
        }
    }
}

@Composable
private fun LocationForOperator(fix: GeoFix?) {
    Surface(
        color = Color(0xFF0E1620),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Color(0xFF233243)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (fix != null) {
                Text(stringResource(R.string.bystander_s2_location), color = Color(0xFFCBD5E1), fontSize = 13.sp)
                Text(
                    "%.5f, %.5f".format(java.util.Locale.US, fix.latitude, fix.longitude),
                    color = Color(0xFF67E8F9),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 20.sp,
                )
            } else {
                Text(stringResource(R.string.bystander_s2_location_missing), color = Color(0xFFFBBF24), fontSize = 14.sp)
            }
        }
    }
}

@Composable
private fun VictimMedicalCard(profile: EmergencyProfile) {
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
                    Text(profile.name.ifBlank { "Phone Owner (Victim)" }, fontWeight = FontWeight.ExtraBold, color = Color.White, fontSize = 15.sp)
                }
                if (profile.bloodGroup.isNotBlank()) StatusPill(text = "BLOOD: ${profile.bloodGroup}", color = EmergencyRed)
            }
            if (profile.allergies.isNotBlank()) Text("• Allergies: ${profile.allergies}", color = Color(0xFFFCA5A5), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            if (profile.conditions.isNotBlank()) Text("• Medical Conditions: ${profile.conditions}", color = Color(0xFFFDE68A), fontSize = 13.sp)
            if (profile.medications.isNotBlank()) Text("• Medications: ${profile.medications}", color = Color(0xFFCBD5E1), fontSize = 13.sp)
            if (profile.insurance.isNotBlank()) Text("• Insurance: ${profile.insurance}", color = Color(0xFF93C5FD), fontSize = 13.sp)
            if (profile.abhaId.isNotBlank()) Text("• ABHA Health ID: ${profile.abhaId}", color = Color(0xFF67E8F9), fontSize = 13.sp)
            if (listOf(profile.allergies, profile.conditions, profile.medications).all { it.isBlank() }) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.MedicalInformation, contentDescription = null, tint = Color(0xFF94A3B8), modifier = Modifier.size(16.dp))
                    Text("No medical details saved.", color = Color(0xFF94A3B8), fontSize = 13.sp)
                }
            }
        }
    }
}
