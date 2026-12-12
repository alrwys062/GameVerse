package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ExternalInputDeviceInfo
import com.example.data.model.GameSite
import com.example.data.model.GamepadProfile
import com.example.data.model.HardwareDeviceType
import com.example.data.model.StickCalibration
import com.example.data.model.TransportType
import com.example.ui.player.GamepadInputProcessor
import com.example.ui.player.HardwareInputCaptureHost
import com.example.ui.player.LiveGamepadState
import com.example.ui.player.availableKeyRemapOptions
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentGold
import com.example.ui.theme.AccentGreen
import com.example.ui.theme.CosmicBackground
import com.example.ui.theme.PrimaryPurple
import com.example.ui.viewmodel.GameVerseViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GamepadCenterScreen(
    isArabic: Boolean,
    connectedDevices: List<ExternalInputDeviceInfo>,
    sites: List<GameSite>,
    viewModel: GameVerseViewModel,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val scope = rememberCoroutineScope()
    val gamepads = remember(connectedDevices) {
        connectedDevices.filter { it.deviceType == HardwareDeviceType.GAMEPAD }
    }

    var selectedGameId by remember { mutableStateOf("global_default") }
    var draftProfile by remember { mutableStateOf(GamepadProfile(gameId = "global_default")) }
    var hasPendingChanges by remember { mutableStateOf(false) }
    var liveState by remember { mutableStateOf(LiveGamepadState()) }
    var statusText by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(selectedGameId) {
        draftProfile = viewModel.loadGamepadProfile(selectedGameId, preferPc = false)
        hasPendingChanges = false
    }

    val processor = remember {
        GamepadInputProcessor(
            onKeyMapped = { _, _, _, _, _ -> },
            onMouseLookDelta = { _, _ -> },
            onLiveStateChanged = { liveState = it }
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Real hardware event capture for live Gamepad button + analog stick testing
        HardwareInputCaptureHost(
            modifier = Modifier.size(1.dp),
            onKeyEventCaptured = { ev -> processor.handleKeyEvent(ev, draftProfile) },
            onMotionEventCaptured = { ev -> processor.handleMotionEvent(ev, draftProfile) }
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 780.dp)
                .testTag("gamepad_center_screen"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = AccentCyan)
                        }
                        Column {
                            Text(
                                text = "GAMEPAD CENTER",
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = AccentGreen
                            )
                            Text(
                                text = if (isArabic) "مركز وحدات التحكم والمعايرة" else "Controllers, Tester & Calibration",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (hasPendingChanges) {
                        Button(
                            onClick = {
                                viewModel.saveGamepadProfile(draftProfile)
                                hasPendingChanges = false
                                statusText = if (isArabic) "تم حفظ إعدادات اليد بنجاح ✓" else "Gamepad settings saved ✓"
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AccentGreen, contentColor = CosmicBackground)
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (isArabic) "حفظ" else "Save", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Connected Controllers Section
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isArabic) "وحدات التحكم المتصلة (${gamepads.size})" else "Connected Gamepads (${gamepads.size})",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = AccentCyan
                            )
                            TextButton(onClick = { viewModel.refreshConnectedDevices() }) {
                                Text(if (isArabic) "تحديث" else "Scan", color = AccentGreen)
                            }
                        }
                        if (gamepads.isEmpty()) {
                            Text(
                                text = if (isArabic) {
                                    "لم يتم اكتشاف يد تحكم خارجية الآن. صِل يد Xbox / PlayStation / Android عبر Bluetooth أو USB وستظهر تلقائياً."
                                } else {
                                    "No external gamepad detected. Pair Xbox / PlayStation / Android controller via Bluetooth or USB."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            gamepads.forEach { pad ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = CosmicBackground,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(Icons.Default.Gamepad, contentDescription = null, tint = AccentGreen)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(pad.name, fontWeight = FontWeight.Bold, color = Color.White)
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = if (pad.transport == TransportType.USB) Icons.Default.Usb else Icons.Default.Bluetooth,
                                                    contentDescription = null,
                                                    tint = AccentCyan,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = "${pad.brandHint} • ${if (isArabic) pad.transport.arabicLabel else pad.transport.englishLabel}",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = AccentCyan
                                                )
                                            }
                                        }
                                        pad.batteryPercent?.let { pct ->
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Default.BatteryChargingFull, contentDescription = null, tint = AccentGreen, modifier = Modifier.size(16.dp))
                                                Text("$pct%", color = AccentGreen, style = MaterialTheme.typography.labelLarge)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Live Analog Stick & Trigger & 16-Button Tester
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, PrimaryPurple.copy(alpha = 0.5f), RoundedCornerShape(20.dp)),
                    shape = RoundedCornerShape(20.dp),
                    color = CosmicBackground
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = if (isArabic) "اختبار حي للأزرار وعصا Analog" else "Live Button & Analog Stick Tester",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = AccentGold
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StickRadarPad(
                                label = "L-Stick",
                                x = liveState.leftX,
                                y = liveState.leftY,
                                accent = AccentCyan
                            )
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.width(100.dp)
                            ) {
                                Text("L2: ${(liveState.l2Value * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = AccentCyan)
                                LinearProgressIndicator(
                                    progress = { liveState.l2Value.coerceIn(0f, 1f) },
                                    color = AccentCyan,
                                    trackColor = PrimaryPurple.copy(alpha = 0.25f),
                                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("R2: ${(liveState.r2Value * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = AccentGreen)
                                LinearProgressIndicator(
                                    progress = { liveState.r2Value.coerceIn(0f, 1f) },
                                    color = AccentGreen,
                                    trackColor = PrimaryPurple.copy(alpha = 0.25f),
                                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                                )
                            }
                            StickRadarPad(
                                label = "R-Stick",
                                x = liveState.rightX,
                                y = liveState.rightY,
                                accent = AccentGreen
                            )
                        }

                        val allButtons = listOf(
                            "A", "B", "X", "Y",
                            "L1", "R1", "L2", "R2",
                            "L3", "R3", "START", "SELECT",
                            "DPAD_UP", "DPAD_DOWN", "DPAD_LEFT", "DPAD_RIGHT"
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            allButtons.forEach { btn ->
                                val active = liveState.pressedButtons.contains(btn)
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (active) AccentGreen else MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(
                                        text = btn,
                                        color = if (active) CosmicBackground else Color.White.copy(alpha = 0.85f),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    draftProfile = draftProfile.copy(
                                        calibration = StickCalibration(
                                            leftCenterX = liveState.rawLeftX,
                                            leftCenterY = liveState.rawLeftY,
                                            rightCenterX = liveState.rawRightX,
                                            rightCenterY = liveState.rawRightY,
                                            invertRightY = draftProfile.calibration.invertRightY
                                        )
                                    )
                                    hasPendingChanges = true
                                    statusText = if (isArabic) "تمت معايرة نقطة المنتصف لعصا التحكم" else "Analog sticks center calibrated"
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (isArabic) "معايرة Analog" else "Calibrate Sticks")
                            }
                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        draftProfile = viewModel.resetGamepadProfile(selectedGameId, preferPc = false)
                                        hasPendingChanges = false
                                        statusText = if (isArabic) "تمت استعادة الإعدادات الافتراضية" else "Restored default mapping"
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (isArabic) "افتراضي" else "Restore Defaults")
                            }
                        }
                    }
                }
            }

            // Target Game / Profile Selector
            item {
                var menuOpen by remember { mutableStateOf(false) }
                val selectedTitle = if (selectedGameId == "global_default") {
                    if (isArabic) "الإعداد العام الافتراضي" else "Global Default Profile"
                } else {
                    sites.firstOrNull { it.id == selectedGameId }?.name ?: selectedGameId
                }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(if (isArabic) "تخصيص للعبة:" else "Target Game:", fontWeight = FontWeight.Bold)
                        Box {
                            FilterChip(
                                selected = true,
                                onClick = { menuOpen = true },
                                label = { Text(selectedTitle) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = PrimaryPurple, selectedLabelColor = Color.White)
                            )
                            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                DropdownMenuItem(
                                    text = { Text(if (isArabic) "الإعداد العام الافتراضي" else "Global Default") },
                                    onClick = { selectedGameId = "global_default"; menuOpen = false }
                                )
                                sites.take(20).forEach { s ->
                                    DropdownMenuItem(
                                        text = { Text(s.name) },
                                        onClick = { selectedGameId = s.id; menuOpen = false }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Analog & Multi-Controller Config
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(if (isArabic) "العصا اليسرى ← WASD" else "Left Analog -> WASD")
                            Switch(checked = draftProfile.leftStickAsWasd, onCheckedChange = {
                                draftProfile = draftProfile.copy(leftStickAsWasd = it); hasPendingChanges = true
                            })
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(if (isArabic) "العصا اليمنى ← كاميرا الماوس" else "Right Analog -> Mouse Look")
                            Switch(checked = draftProfile.rightStickAsMouse, onCheckedChange = {
                                draftProfile = draftProfile.copy(rightStickAsMouse = it); hasPendingChanges = true
                            })
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(if (isArabic) "عكس محور Y للعصا اليمنى" else "Invert Right Analog Y")
                            Switch(checked = draftProfile.calibration.invertRightY, onCheckedChange = {
                                draftProfile = draftProfile.copy(calibration = draftProfile.calibration.copy(invertRightY = it))
                                hasPendingChanges = true
                            })
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(if (isArabic) "دعم تعدد وحدات التحكم" else "Multi-Controller Support")
                            Switch(checked = draftProfile.multiControllerEnabled, onCheckedChange = {
                                draftProfile = draftProfile.copy(multiControllerEnabled = it); hasPendingChanges = true
                            })
                        }
                        Text(
                            text = (if (isArabic) "Deadzone: " else "Deadzone: ") + String.format("%.2f", draftProfile.deadzone),
                            style = MaterialTheme.typography.labelMedium
                        )
                        Slider(
                            value = draftProfile.deadzone,
                            onValueChange = { draftProfile = draftProfile.copy(deadzone = it); hasPendingChanges = true },
                            valueRange = 0.02f..0.45f,
                            colors = SliderDefaults.colors(thumbColor = AccentCyan, activeTrackColor = PrimaryPurple)
                        )
                        Text(
                            text = (if (isArabic) "حساسية العصا: " else "Sensitivity: ") + String.format("%.1fx", draftProfile.sensitivity),
                            style = MaterialTheme.typography.labelMedium
                        )
                        Slider(
                            value = draftProfile.sensitivity,
                            onValueChange = { draftProfile = draftProfile.copy(sensitivity = it); hasPendingChanges = true },
                            valueRange = 0.4f..2.8f,
                            colors = SliderDefaults.colors(thumbColor = AccentGreen, activeTrackColor = PrimaryPurple)
                        )
                    }
                }
            }

            // Per-button Remap List with Live Preview
            item {
                Text(
                    text = if (isArabic) "تخصيص الأزرار (معاينة قبل الحفظ)" else "Button Remapping (Live Preview)",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = AccentCyan
                )
            }

            items(draftProfile.bindings, key = { it.gamepadButtonName }) { binding ->
                var menuOpen by remember { mutableStateOf(false) }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(PrimaryPurple)
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(binding.gamepadButtonName, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                        Box {
                            TextButton(onClick = { menuOpen = true }) {
                                val targetLabel = if (binding.targetMouseAction != "NONE") binding.targetMouseAction else binding.targetJsCode
                                Text("← $targetLabel", color = AccentGreen, fontWeight = FontWeight.Bold)
                            }
                            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                availableKeyRemapOptions.forEach { opt ->
                                    DropdownMenuItem(
                                        text = { Text(opt.label) },
                                        onClick = {
                                            menuOpen = false
                                            val mouseAct = when (opt.jsKey) {
                                                "MOUSE_LEFT" -> "LEFT_CLICK"
                                                "MOUSE_RIGHT" -> "RIGHT_CLICK"
                                                else -> "NONE"
                                            }
                                            draftProfile = draftProfile.copy(
                                                bindings = draftProfile.bindings.map {
                                                    if (it.gamepadButtonName == binding.gamepadButtonName) {
                                                        it.copy(
                                                            targetAndroidKeyCode = opt.androidKeyCode,
                                                            targetJsKey = opt.jsKey,
                                                            targetJsCode = opt.jsCode,
                                                            targetMouseAction = mouseAct
                                                        )
                                                    } else it
                                                }
                                            )
                                            hasPendingChanges = true
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            statusText?.let { msg ->
                item {
                    Text(msg, color = AccentGreen, style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}

@Composable
private fun StickRadarPad(
    label: String,
    x: Float,
    y: Float,
    accent: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(92.dp)
                .clip(CircleShape)
                .background(PrimaryPurple.copy(alpha = 0.14f))
                .border(1.5.dp, accent.copy(alpha = 0.7f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val r = size.minDimension * 0.38f
                drawLine(Color.White.copy(alpha = 0.2f), Offset(cx, 8f), Offset(cx, size.height - 8f), strokeWidth = 1.5f)
                drawLine(Color.White.copy(alpha = 0.2f), Offset(8f, cy), Offset(size.width - 8f, cy), strokeWidth = 1.5f)
                drawCircle(Color.White.copy(alpha = 0.15f), radius = r, style = Stroke(width = 1.5f))
                drawCircle(
                    color = accent,
                    radius = 10f,
                    center = Offset(cx + x * r, cy + y * r)
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = accent)
    }
}
