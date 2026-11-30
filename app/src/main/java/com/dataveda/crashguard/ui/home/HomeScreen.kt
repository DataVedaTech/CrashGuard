package com.dataveda.crashguard.ui.home

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Emergency
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MedicalInformation
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.dataveda.crashguard.R
import com.dataveda.crashguard.core.emergency.EmergencyCaller
import com.dataveda.crashguard.core.emergency.EmergencyState
import com.dataveda.crashguard.core.permissions.AppPermission
import com.dataveda.crashguard.core.permissions.PermissionUtils
import com.dataveda.crashguard.core.trip.TripMode
import com.dataveda.crashguard.core.trip.TripState
import com.dataveda.crashguard.domain.models.TripRole
import com.dataveda.crashguard.ui.CrashGuardViewModel
import com.dataveda.crashguard.ui.theme.AccentIndigo
import com.dataveda.crashguard.ui.theme.AccentPurple
import com.dataveda.crashguard.ui.theme.EmergencyGradient
import com.dataveda.crashguard.ui.theme.EmergencyRed
import com.dataveda.crashguard.ui.theme.HeroArmedGradient
import com.dataveda.crashguard.ui.theme.HeroInactiveGradient
import com.dataveda.crashguard.ui.theme.HeroTealGradient
import com.dataveda.crashguard.ui.theme.IconBadge
import com.dataveda.crashguard.ui.theme.SafeGreen
import com.dataveda.crashguard.ui.theme.SafetyTeal
import com.dataveda.crashguard.ui.theme.StatusPill
import com.dataveda.crashguard.ui.theme.TelemetryTile
import com.dataveda.crashguard.ui.theme.WarningAmber
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    vm: CrashGuardViewModel,
    openDrawerOnLaunch: Boolean = false,
    onOpenContacts: () -> Unit,
    onOpenTestSos: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenCpr: () -> Unit = {},
) {
    val context = LocalContext.current
    val settings by vm.settings.collectAsState()
    val contacts by vm.contacts.collectAsState()
    val profile by vm.profile.collectAsState()
    val tripState by vm.tripState.collectAsState()
    val emergencyState by vm.emergencyState.collectAsState()
    val incidents by vm.incidents.collectAsState()
    val trips by vm.trips.collectAsState()
    val telemetry by vm.sensorTelemetry.collectAsState()
    val sirenActive by vm.sirenActive.collectAsState()
    val womenSafetyShakeArmed by vm.womenSafetyShakeArmed.collectAsState()
    val pocketTapForceG by vm.pocketTapForceG.collectAsState()
    val mandatoryPopupDismissed by vm.mandatoryPopupDismissedThisSession.collectAsState()

    val drawerState = rememberDrawerState(initialValue = if (openDrawerOnLaunch) DrawerValue.Open else DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val showHelpDialog = remember { mutableStateOf(false) }
    val permRefreshTick = remember { mutableIntStateOf(0) }
    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permRefreshTick.intValue++ }

    LaunchedEffect(openDrawerOnLaunch) {
        if (openDrawerOnLaunch) drawerState.open()
    }

    @Suppress("UNUSED_EXPRESSION") permRefreshTick.intValue
    val missingPerms = AppPermission.entries
        .filter { it.critical && it.applicable && !it.isGranted(context) }
        .flatMap { it.permissions }
    val missingCritical = missingPerms.isNotEmpty()
    val batteryRestricted = !vm.isIgnoringBatteryOptimizations()

    // =========================================================================
    // MANDATORY EMERGENCY & INSURANCE SETUP POPUP (EVERY APP ENTRY)
    // =========================================================================
    if (!mandatoryPopupDismissed) {
        val primaryContact = contacts.firstOrNull { it.isPrimary } ?: contacts.firstOrNull()
        // rememberSaveable: picking a language recreates the activity; typed values must survive it.
        var fullName by rememberSaveable(profile.name) { mutableStateOf(profile.name) }
        var bloodGroup by rememberSaveable(profile.bloodGroup) { mutableStateOf(profile.bloodGroup) }
        var insuranceDetails by rememberSaveable(profile.insurance) { mutableStateOf(profile.insurance) }
        var allergiesConditions by rememberSaveable(profile.allergies, profile.conditions) {
            mutableStateOf(
                listOf(profile.allergies, profile.conditions).filter { it.isNotBlank() }.joinToString(", ")
            )
        }
        var contactName by rememberSaveable(primaryContact?.name) { mutableStateOf(primaryContact?.name.orEmpty()) }
        var contactPhone by rememberSaveable(primaryContact?.phone) { mutableStateOf(primaryContact?.phone.orEmpty()) }
        var validationError by rememberSaveable { mutableStateOf<Int?>(null) }
        var selectedLanguage by remember { mutableStateOf(vm.currentLanguageTag()) }

        val bloodGroups = listOf("O+", "O-", "A+", "A-", "B+", "B-", "AB+", "AB-")

        AlertDialog(
            onDismissRequest = { /* Mandatory popup: user must confirm & save mandatory emergency details */ },
            properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Image(
                            painter = painterResource(id = R.drawable.app_logo),
                            contentDescription = "RakshaKavach Logo",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color.White),
                        )
                        Text(
                            text = stringResource(R.string.setup_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                    Text(
                        text = stringResource(R.string.setup_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    validationError?.let { errRes ->
                        Surface(
                            color = EmergencyRed.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, EmergencyRed),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = stringResource(errRes),
                                color = EmergencyRed,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(10.dp),
                            )
                        }
                    }

                    // Preferred language: chosen here at startup only (no language setting elsewhere).
                    Text(
                        text = stringResource(R.string.setup_language),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf(
                            "en" to stringResource(R.string.lang_en),
                            "hi" to stringResource(R.string.lang_hi),
                            "mr" to stringResource(R.string.lang_mr),
                        ).forEach { (tag, label) ->
                            FilterChip(
                                selected = selectedLanguage == tag,
                                onClick = {
                                    if (selectedLanguage != tag) {
                                        selectedLanguage = tag
                                        vm.setLanguage(tag) // persisted by AppCompat (autoStoreLocales)
                                    }
                                },
                                label = { Text(label, fontWeight = FontWeight.SemiBold) },
                            )
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))

                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it; validationError = null },
                        label = { Text(stringResource(R.string.setup_full_name)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Text(
                        text = stringResource(R.string.setup_blood_group),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        bloodGroups.forEach { bg ->
                            FilterChip(
                                selected = bloodGroup.equals(bg, ignoreCase = true),
                                onClick = { bloodGroup = bg; validationError = null },
                                label = { Text(bg, fontWeight = FontWeight.ExtraBold) },
                            )
                        }
                    }

                    OutlinedTextField(
                        value = insuranceDetails,
                        onValueChange = { insuranceDetails = it; validationError = null },
                        label = { Text(stringResource(R.string.setup_insurance)) },
                        placeholder = { Text(stringResource(R.string.setup_insurance_hint)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    OutlinedTextField(
                        value = allergiesConditions,
                        onValueChange = { allergiesConditions = it },
                        label = { Text(stringResource(R.string.setup_allergies)) },
                        placeholder = { Text(stringResource(R.string.setup_allergies_hint)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Text(
                        text = stringResource(R.string.setup_contact_header),
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp,
                        color = SafetyTeal,
                    )

                    OutlinedTextField(
                        value = contactName,
                        onValueChange = { contactName = it; validationError = null },
                        label = { Text(stringResource(R.string.setup_contact_name)) },
                        placeholder = { Text(stringResource(R.string.setup_contact_name_hint)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    OutlinedTextField(
                        value = contactPhone,
                        onValueChange = { contactPhone = it; validationError = null },
                        label = { Text(stringResource(R.string.setup_contact_phone)) },
                        placeholder = { Text(stringResource(R.string.setup_contact_phone_hint)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        when {
                            fullName.isBlank() -> validationError = R.string.setup_err_name
                            bloodGroup.isBlank() -> validationError = R.string.setup_err_blood
                            // Insurance / policy number is optional: many users don't have it handy.
                            contactName.isBlank() -> validationError = R.string.setup_err_contact_name
                            contactPhone.filter { it.isDigit() }.length < 10 ->
                                validationError = R.string.setup_err_contact_phone
                            else -> {
                                vm.saveProfile(
                                    profile.copy(
                                        name = fullName.trim(),
                                        bloodGroup = bloodGroup.trim(),
                                        insurance = insuranceDetails.trim(),
                                        allergies = if (allergiesConditions.isNotBlank()) allergiesConditions.trim() else profile.allergies,
                                        shareBloodGroup = true,
                                    )
                                )
                                vm.saveContact(
                                    id = primaryContact?.id,
                                    name = contactName.trim(),
                                    phone = contactPhone.trim(),
                                    primary = true,
                                )
                                if (missingPerms.isNotEmpty()) {
                                    permLauncher.launch(missingPerms.toTypedArray())
                                }
                                vm.dismissMandatoryPopupForSession()
                                Toast.makeText(context, context.getString(R.string.setup_saved_toast), Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmergencyRed, contentColor = Color.White),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                ) {
                    Text(stringResource(R.string.setup_save), fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                }
            },
        )
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                modifier = Modifier.width(325.dp),
                drawerContainerColor = MaterialTheme.colorScheme.surface,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        // Drawer Header with Driver Identity
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(HeroTealGradient)
                                .padding(20.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(52.dp)
                                            .clip(CircleShape)
                                            .background(Color.White),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Image(
                                            painter = painterResource(id = R.drawable.app_logo),
                                            contentDescription = "RakshaKavach Logo",
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.size(46.dp),
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = profile.name.ifBlank { "RakshaKavach User" },
                                            style = MaterialTheme.typography.titleLarge,
                                            color = Color.White,
                                        )
                                        Text(
                                            text = "${
                                                if (profile.bloodGroup.isNotBlank()) "Blood ${profile.bloodGroup}" else "Blood Group Unset"
                                            } • ${
                                                if (profile.insurance.isNotBlank()) "Insured" else "Add Insurance"
                                            }",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = Color.White.copy(alpha = 0.85f),
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "ALL SETTINGS & CONFIGURATION",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                        )

                        NavigationDrawerItem(
                            icon = { Icon(Icons.Default.Home, contentDescription = null) },
                            label = { Text("Home Cockpit", fontWeight = FontWeight.Bold) },
                            badge = {
                                StatusPill(
                                    text = if (settings.protectionEnabled) "ARMED" else "OFF",
                                    color = if (settings.protectionEnabled) SafeGreen else WarningAmber,
                                )
                            },
                            selected = true,
                            onClick = { scope.launch { drawerState.close() } },
                            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                        )

                        NavigationDrawerItem(
                            icon = { Icon(Icons.Default.MedicalInformation, contentDescription = null) },
                            label = { Text("Quick Emergency & Insurance Popup", fontWeight = FontWeight.SemiBold) },
                            badge = { StatusPill(text = "REQUIRED", color = EmergencyRed) },
                            selected = false,
                            onClick = {
                                scope.launch { drawerState.close() }
                                vm.reopenMandatoryPopup()
                            },
                            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                        )

                        NavigationDrawerItem(
                            icon = { Icon(Icons.Default.Contacts, contentDescription = null) },
                            label = { Text(stringResource(R.string.contacts_title), fontWeight = FontWeight.SemiBold) },
                            badge = {
                                StatusPill(
                                    text = "${contacts.size}/5",
                                    color = if (contacts.isNotEmpty()) SafeGreen else WarningAmber,
                                )
                            },
                            selected = false,
                            onClick = {
                                scope.launch { drawerState.close() }
                                onOpenContacts()
                            },
                            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                        )

                        NavigationDrawerItem(
                            icon = { Icon(Icons.Default.Person, contentDescription = null) },
                            label = { Text(stringResource(R.string.home_profile), fontWeight = FontWeight.SemiBold) },
                            badge = { StatusPill(text = "AES-256", color = SafeGreen) },
                            selected = false,
                            onClick = {
                                scope.launch { drawerState.close() }
                                onOpenProfile()
                            },
                            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                        )

                        NavigationDrawerItem(
                            icon = { Icon(Icons.Default.History, contentDescription = null) },
                            label = { Text(stringResource(R.string.history_title), fontWeight = FontWeight.SemiBold) },
                            badge = { StatusPill(text = "${incidents.size + trips.size}", color = AccentIndigo) },
                            selected = false,
                            onClick = {
                                scope.launch { drawerState.close() }
                                onOpenHistory()
                            },
                            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                        )

                        NavigationDrawerItem(
                            icon = { Icon(Icons.Default.Sensors, contentDescription = null) },
                            label = { Text(stringResource(R.string.home_test_sos), fontWeight = FontWeight.SemiBold) },
                            badge = { StatusPill(text = "9-AXIS", color = SafeGreen) },
                            selected = false,
                            onClick = {
                                scope.launch { drawerState.close() }
                                onOpenTestSos()
                            },
                            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                        )

                        NavigationDrawerItem(
                            icon = { Icon(Icons.Default.PrivacyTip, contentDescription = null) },
                            label = { Text(stringResource(R.string.home_privacy), fontWeight = FontWeight.SemiBold) },
                            selected = false,
                            onClick = {
                                scope.launch { drawerState.close() }
                                onOpenPrivacy()
                            },
                            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                        )

                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp, horizontal = 16.dp))
                        Text(
                            text = "QUICK PREFERENCES",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                        )

                        // 3-Tap Pocket Sensitivity Setting moved into Top-Left Corner Menu
                        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
                            Text(
                                text = "Women's 3-Tap Pocket Sensitivity",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(
                                    1.45f to "High (Pocket)",
                                    1.65f to "Standard",
                                    2.0f to "Firm",
                                ).forEach { (gVal, label) ->
                                    AssistChip(
                                        onClick = { vm.setPocketTapForceG(gVal) },
                                        label = {
                                            Text(
                                                label,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (pocketTapForceG == gVal) Color.White else MaterialTheme.colorScheme.onSurface,
                                            )
                                        },
                                        colors = AssistChipDefaults.assistChipColors(
                                            containerColor = if (pocketTapForceG == gVal) AccentPurple else Color.Transparent
                                        ),
                                    )
                                }
                            }
                        }

                        // Permission & Battery Fix inside Top-Left Corner Menu
                        if (missingCritical || batteryRestricted) {
                            Column(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                if (missingCritical) {
                                    OutlinedButton(
                                        onClick = { permLauncher.launch(missingPerms.toTypedArray()) },
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, EmergencyRed),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Icon(Icons.Default.Warning, contentDescription = null, tint = EmergencyRed, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Grant Missing Permissions", color = EmergencyRed, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                }
                                if (batteryRestricted) {
                                    OutlinedButton(
                                        onClick = { runCatching { context.startActivity(PermissionUtils.batteryOptimizationIntent(context)) } },
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, WarningAmber),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Icon(Icons.Default.BatteryAlert, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Allow Unrestricted Battery", color = WarningAmber, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }

                    // Emergency Quick Footer inside Drawer
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        HorizontalDivider()
                        Spacer(Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = {
                                    scope.launch { drawerState.close() }
                                    vm.triggerManualSos()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = EmergencyRed),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).height(46.dp),
                            ) {
                                Icon(Icons.Default.Emergency, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("SOS Alert", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = {
                                    if (!AppPermission.CALL.isGranted(context)) {
                                        permLauncher.launch(AppPermission.CALL.permissions.toTypedArray())
                                    }
                                    EmergencyCaller.callAmbulance108(context)
                                },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.5.dp, EmergencyRed),
                                modifier = Modifier.weight(1f).height(46.dp),
                            ) {
                                Icon(Icons.Default.Call, contentDescription = null, tint = EmergencyRed, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Call 108", color = EmergencyRed, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = onOpenCpr,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.5.dp, EmergencyRed),
                            modifier = Modifier.fillMaxWidth().height(46.dp),
                        ) {
                            Icon(Icons.Default.Favorite, contentDescription = null, tint = EmergencyRed, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Bystander Guided CPR", color = EmergencyRed, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                    ),
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(
                                Icons.Default.Menu,
                                contentDescription = "Open Settings & Menu",
                                tint = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                    },
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.app_logo),
                                contentDescription = "RakshaKavach Logo",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Color.White),
                            )
                            Text(
                                stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            StatusPill(
                                text = if (settings.protectionEnabled) "ARMED" else "STANDBY",
                                color = if (settings.protectionEnabled) SafeGreen else WarningAmber,
                            )
                        }
                    },
                    actions = {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(end = 8.dp),
                        ) {
                            IconButton(
                                onClick = { showHelpDialog.value = true },
                                modifier = Modifier.size(34.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                                    contentDescription = "Help & Safety Guide",
                                    tint = MaterialTheme.colorScheme.onBackground,
                                )
                            }
                            Surface(
                                onClick = {
                                    if (!AppPermission.CALL.isGranted(context)) {
                                        permLauncher.launch(AppPermission.CALL.permissions.toTypedArray())
                                    }
                                    EmergencyCaller.callAmbulance108(context)
                                },
                                color = EmergencyRed,
                                contentColor = Color.White,
                                shape = RoundedCornerShape(50),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Text("108", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                                }
                            }
                            Surface(
                                onClick = {
                                    if (!AppPermission.CALL.isGranted(context)) {
                                        permLauncher.launch(AppPermission.CALL.permissions.toTypedArray())
                                    }
                                    EmergencyCaller.callPolice100(context)
                                },
                                color = AccentIndigo,
                                contentColor = Color.White,
                                shape = RoundedCornerShape(50),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Text("100", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                                }
                            }
                        }
                    }
                )
            }
        ) { padding ->
            if (showHelpDialog.value) {
                AlertDialog(
                    onDismissRequest = { showHelpDialog.value = false },
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Shield, contentDescription = null, tint = SafetyTeal)
                            Text("RakshaKavach Safety Guide", fontWeight = FontWeight.ExtraBold)
                        }
                    },
                    text = {
                        Column(
                            modifier = Modifier.verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text("1. Road Crash Protection:", fontWeight = FontWeight.Bold, color = SafetyTeal)
                            Text(
                                "Keep Crash Protection ON or tap 'Start Driving Mode' when travelling. If a severe impact is detected, a 45-second alarm gives you time to tap 'I'm Okay' before automatically alerting your family with your GPS location.",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            Text("2. Women's Safety 3-Tap Pocket Shield:", fontWeight = FontWeight.Bold, color = AccentPurple)
                            Text(
                                "Turn ON the Women's Safety switch when commuting in a cab, auto, or walking alone. Tapping your phone firmly 3 times within 1 second—even while locked inside your pocket or bag—wakes the screen, sounds the loud siren, and activates live GPS SOS.",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            Text("3. Bystander Rescue Card & Indian Helplines:", fontWeight = FontWeight.Bold, color = WarningAmber)
                            Text(
                                "During an emergency, the lock screen displays your Blood Group, Insurance, critical medical info, a 1-tap 'Call Family' button, and direct buttons for 108 (Ambulance), 100 (Police), 1033 (Highway), and 1091/181 (Women's Helpline).",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            Text("4. Top-Left Menu (☰) Settings:", fontWeight = FontWeight.Bold, color = SafeGreen)
                            Text(
                                "Tap the top-left menu icon (☰) anytime to manage your Emergency Contacts, Medical & Insurance Profile, History Logs, Sensor Diagnostics, and Language settings.",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = { showHelpDialog.value = false },
                            colors = ButtonDefaults.buttonColors(containerColor = SafetyTeal),
                        ) {
                            Text("Got It", fontWeight = FontWeight.Bold)
                        }
                    },
                )
            }

            // ULTRA-CLEAN MAIN HOME COCKPIT (ZERO SETTINGS CLUTTER)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (emergencyState !is EmergencyState.Idle) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = EmergencyRed, contentColor = Color.White),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth().clickable { vm.openEmergencyScreen() },
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Default.Emergency, contentDescription = null, modifier = Modifier.size(28.dp))
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    text = stringResource(R.string.home_active_emergency_banner),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                )
                            }
                            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Color.White)
                        }
                    }
                }

                // 1. ROAD CRASH PROTECTION COCKPIT CARD
                Card(
                    shape = RoundedCornerShape(24.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (settings.protectionEnabled) HeroArmedGradient else HeroInactiveGradient)
                            .padding(20.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(56.dp)) {
                                        Canvas(modifier = Modifier.fillMaxSize()) {
                                            drawCircle(
                                                color = Color.White.copy(alpha = 0.12f),
                                                radius = size.minDimension / 2f,
                                            )
                                            drawCircle(
                                                color = Color(0xFF5EEAD4).copy(alpha = 0.35f),
                                                radius = size.minDimension / 2f,
                                                style = Stroke(width = 2.dp.toPx()),
                                            )
                                        }
                                        Icon(
                                            imageVector = if (settings.protectionEnabled) Icons.Default.VerifiedUser else Icons.Default.Shield,
                                            contentDescription = null,
                                            tint = if (settings.protectionEnabled) Color(0xFF5EEAD4) else Color.White.copy(alpha = 0.7f),
                                            modifier = Modifier.size(28.dp),
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = if (settings.protectionEnabled) stringResource(R.string.home_protection_on)
                                            else stringResource(R.string.home_protection_off),
                                            style = MaterialTheme.typography.titleLarge,
                                            color = Color.White,
                                        )
                                        Text(
                                            text = if (settings.protectionEnabled) stringResource(R.string.home_protection_sub_on)
                                            else stringResource(R.string.home_protection_sub_off),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = Color.White.copy(alpha = 0.80f),
                                        )
                                    }
                                }
                                Switch(
                                    checked = settings.protectionEnabled,
                                    onCheckedChange = { vm.setProtectionEnabled(it) },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = SafeGreen,
                                    ),
                                )
                            }

                            val speedVal = when (val t = tripState) {
                                is TripState.Active -> "%.0f km/h".format(Locale.US, t.speedKmh)
                                is TripState.Confirming -> "%.0f km/h".format(Locale.US, t.speedKmh)
                                TripState.Idle -> "0 km/h"
                            }
                            val tripLabel = when (val t = tripState) {
                                is TripState.Active -> "%.2f km".format(Locale.US, t.distanceKm)
                                is TripState.Confirming -> "Confirming"
                                TripState.Idle -> "Standby"
                            }
                            val gLabel = if (telemetry.active) {
                                "%.2fg".format(Locale.US, telemetry.accelG)
                            } else if (vm.hasAccelerometer) {
                                "Armed"
                            } else "Limited"

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                TelemetryTile(
                                    icon = Icons.Default.Speed,
                                    label = "Live Speed",
                                    value = speedVal,
                                    modifier = Modifier.weight(1f),
                                )
                                TelemetryTile(
                                    icon = Icons.Default.DirectionsCar,
                                    label = "Trip Status",
                                    value = tripLabel,
                                    modifier = Modifier.weight(1f),
                                )
                                TelemetryTile(
                                    icon = Icons.Default.Sensors,
                                    label = "G-Sensor",
                                    value = gLabel,
                                    modifier = Modifier.weight(1f),
                                )
                            }

                            if (tripState is TripState.Active) {
                                val active = tripState as TripState.Active
                                Surface(
                                    color = Color.White.copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = stringResource(R.string.role_question),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            AssistChip(
                                                onClick = { vm.setTripRole(TripRole.DRIVER) },
                                                label = { Text(stringResource(R.string.role_driver), color = Color.White) },
                                                colors = AssistChipDefaults.assistChipColors(
                                                    containerColor = if (active.role == TripRole.DRIVER) SafeGreen else Color.White.copy(alpha = 0.14f)
                                                ),
                                            )
                                            AssistChip(
                                                onClick = { vm.setTripRole(TripRole.PASSENGER) },
                                                label = { Text(stringResource(R.string.role_passenger), color = Color.White) },
                                                colors = AssistChipDefaults.assistChipColors(
                                                    containerColor = if (active.role == TripRole.PASSENGER) WarningAmber else Color.White.copy(alpha = 0.14f)
                                                ),
                                            )
                                        }
                                    }
                                }
                            }

                            if (tripState is TripState.Idle) {
                                Button(
                                    onClick = {
                                        if (missingPerms.isNotEmpty()) {
                                            permLauncher.launch(missingPerms.toTypedArray())
                                        }
                                        vm.startTrip(TripMode.MANUAL)
                                        Toast.makeText(
                                            context,
                                            "Driving protection active — monitoring motion sensors & GPS",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color.White,
                                        contentColor = Color(0xFF063B47),
                                    ),
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.home_start_manual_trip),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                    )
                                }
                            } else {
                                Button(
                                    onClick = { vm.stopTrip() },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color.White,
                                        contentColor = EmergencyRed,
                                    ),
                                ) {
                                    Icon(Icons.Default.Stop, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text(stringResource(R.string.home_stop_trip), fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    }
                }

                // 2. WOMEN'S PERSONAL SAFETY 3-TAP POCKET SHIELD CARD (CLEAN ACTION VIEW)
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(
                        1.5.dp,
                        if (womenSafetyShakeArmed || sirenActive) EmergencyRed else AccentPurple.copy(alpha = 0.55f)
                    ),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                                IconBadge(
                                    icon = Icons.Default.Shield,
                                    tint = if (womenSafetyShakeArmed) EmergencyRed else AccentPurple,
                                    size = 42.dp,
                                    iconSize = 22.dp,
                                )
                                Column {
                                    StatusPill(
                                        text = if (womenSafetyShakeArmed) "3x POCKET TAP ARMED" else "PERSONAL & CAB SAFETY",
                                        color = if (womenSafetyShakeArmed) EmergencyRed else AccentPurple,
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = "Women's Safety 3-Tap Pocket Shield",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                    )
                                }
                            }
                            Switch(
                                checked = womenSafetyShakeArmed,
                                onCheckedChange = { armed ->
                                    if (armed && missingPerms.isNotEmpty()) {
                                        permLauncher.launch(missingPerms.toTypedArray())
                                    }
                                    vm.setWomenSafetyShakeArmed(armed)
                                    Toast.makeText(
                                        context,
                                        if (armed) "3-Tap Pocket Shield Armed (works even when screen is locked in pocket)"
                                        else "3-Tap Pocket Shield disarmed",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                            )
                        }

                        Text(
                            text = "Tap the phone firmly 3 times within 1 second—even while locked inside your pocket or bag—to wake the screen, sound the siren, and activate live GPS SOS.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        // Clean 3-Tap Progress Bar (only shown when armed)
                        if (womenSafetyShakeArmed) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                (1..3).forEach { idx ->
                                    val hit = telemetry.pocketTapCount >= idx
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(8.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(
                                                if (hit) EmergencyRed
                                                else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                            )
                                    )
                                }
                            }
                        }

                        // Loud Deterrent Siren + Instant Women's SOS Buttons
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = { vm.toggleDeterrentSiren() },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (sirenActive) WarningAmber else MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = if (sirenActive) Color.Black else MaterialTheme.colorScheme.onSurface,
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).height(48.dp),
                            ) {
                                Icon(
                                    imageVector = if (sirenActive) Icons.Default.Stop else Icons.Default.Warning,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (sirenActive) "STOP SIREN" else "Loud Siren",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.sp,
                                )
                            }
                            Button(
                                onClick = {
                                    if (missingPerms.isNotEmpty()) {
                                        permLauncher.launch(missingPerms.toTypedArray())
                                    }
                                    vm.triggerWomenSafetySos()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = EmergencyRed, contentColor = Color.White),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).height(48.dp),
                            ) {
                                Icon(Icons.Default.Emergency, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Women SOS", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                            }
                        }

                        // 1-Tap Direct Indian Emergency & Women's Helplines (108, 100, 1091, 181)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            listOf(
                                "108" to "Ambulance",
                                "100" to "Police",
                                "1091" to "Women Pol",
                                "181" to "Women Help",
                            ).forEach { (num, label) ->
                                OutlinedButton(
                                    onClick = {
                                        if (!AppPermission.CALL.isGranted(context)) {
                                            permLauncher.launch(AppPermission.CALL.permissions.toTypedArray())
                                        }
                                        EmergencyCaller.callNumber(context, num)
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, EmergencyRed.copy(alpha = 0.6f)),
                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(num, color = EmergencyRed, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                                        Text(label, fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }

                // 3. MANUAL EMERGENCY SOS TRIGGER BAR
                Card(
                    shape = RoundedCornerShape(20.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                    modifier = Modifier.fillMaxWidth().clickable { vm.triggerManualSos() },
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(EmergencyGradient)
                            .padding(horizontal = 20.dp, vertical = 18.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        Icons.Default.Emergency,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(24.dp),
                                    )
                                }
                                Column {
                                    Text(
                                        text = stringResource(R.string.home_manual_sos),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = Color.White,
                                    )
                                    Text(
                                        text = "Instant alert + live GPS link to trusted contacts",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.White.copy(alpha = 0.85f),
                                    )
                                }
                            }
                            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Color.White)
                        }
                    }
                }

                // Subtle pointer to Top-Left Menu (☰) for all settings
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                        .clickable { scope.launch { drawerState.open() } },
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Default.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Tap the top-left menu (☰) for Emergency Contacts, Medical & Insurance Profile, History, Diagnostics & Settings.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(
                            Icons.Default.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ModeToggleRow(
    testerMode: Boolean,
    onSelectTesterMode: (Boolean) -> Unit,
    darkSurface: Boolean = true,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (darkSurface) Color.White.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Surface(
            onClick = { onSelectTesterMode(false) },
            color = if (!testerMode) SafeGreen else Color.Transparent,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.weight(1f),
        ) {
            Row(
                modifier = Modifier.padding(vertical = 8.dp, horizontal = 10.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Default.VerifiedUser,
                    contentDescription = null,
                    tint = if (!testerMode) Color.White else if (darkSurface) Color.White.copy(alpha = 0.75f) else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "LIVE MODE",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (!testerMode) Color.White else if (darkSurface) Color.White.copy(alpha = 0.75f) else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Surface(
            onClick = { onSelectTesterMode(true) },
            color = if (testerMode) AccentPurple else Color.Transparent,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.weight(1f),
        ) {
            Row(
                modifier = Modifier.padding(vertical = 8.dp, horizontal = 10.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Default.Sensors,
                    contentDescription = null,
                    tint = if (testerMode) Color.White else if (darkSurface) Color.White.copy(alpha = 0.75f) else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "DIAGNOSTICS",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (testerMode) Color.White else if (darkSurface) Color.White.copy(alpha = 0.75f) else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
