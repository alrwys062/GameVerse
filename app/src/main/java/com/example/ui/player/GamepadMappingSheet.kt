package com.example.ui.player

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.GamepadProfile
import com.example.data.model.StickCalibration
import com.example.data.model.defaultGamepadBindings
import com.example.data.repository.ControlLayoutRepository
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentGold
import com.example.ui.theme.AccentGreen
import com.example.ui.theme.CosmicBackground
import com.example.ui.theme.CosmicCard
import com.example.ui.theme.PrimaryPurple
import kotlinx.coroutines.launch

@Composable
fun GamepadMappingDialog(
    gameTitle: String,
    profile: GamepadProfile,
    connectedPads: List<ConnectedGamepadInfo>,
    liveState: LiveGamepadState,
    controlLayoutRepository: ControlLayoutRepository,
    isArabic: Boolean,
    onUpdateProfile: (GamepadProfile) -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var draftProfile by remember(profile.gameId) { mutableStateOf(profile) }
    var statusMsg by remember { mutableStateOf<String?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = controlLayoutRepository.exportGamepadProfileToUri(draftProfile, uri)
                statusMsg = res.fold(
                    onSuccess = { if (isArabic) "تم تصدير ملف التعيين" else "Profile exported" },
                    onFailure = { it.localizedMessage }
                )
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = controlLayoutRepository.importGamepadProfileFromUri(draftProfile.gameId, uri)
                res.fold(
                    onSuccess = {
                        draftProfile = it
                        onUpdateProfile(it)
                        statusMsg = if (isArabic) "تم استيراد ملف التعيين" else "Profile imported"
                    },
                    onFailure = { statusMsg = it.localizedMessage }
                )
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CosmicCard,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Gamepad, contentDescription = null, tint = AccentCyan)
                Text(
                    text = if (isArabic) "تخصيص ومعاينة يد التحكم" else "Gamepad Remap & Preview",
                    style = MaterialTheme.typography.titleLarge
                )
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(430.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = CosmicBackground
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (connectedPads.isEmpty()) {
                                    if (isArabic) "لا توجد يد متصلة حالياً (بلوتوث / USB)" else "No controller connected (Bluetooth / USB)"
                                } else {
                                    connectedPads.joinToString("\n") { pad ->
                                        val bat = pad.batteryPercent?.let { " • 🔋$it%" } ?: ""
                                        "• ${pad.name} (${pad.brandHint} • ${if (isArabic) pad.transport.arabicLabel else pad.transport.englishLabel}$bat)"
                                    }
                                },
                                color = if (connectedPads.isEmpty()) AccentGold else AccentGreen,
                                style = MaterialTheme.typography.labelLarge
                            )
                            Text(
                                text = String.format(
                                    "L: (%.2f, %.2f) | R: (%.2f, %.2f) | L2: %.2f R2: %.2f",
                                    liveState.leftX, liveState.leftY, liveState.rightX, liveState.rightY,
                                    liveState.l2Value, liveState.r2Value
                                ),
                                color = AccentCyan,
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                text = if (liveState.pressedButtons.isEmpty()) {
                                    if (isArabic) "اضغط أي زر على اليد لاختباره..." else "Press any controller button to test..."
                                } else {
                                    (if (isArabic) "أزرار مضغوطة: " else "Pressed: ") + liveState.pressedButtons.joinToString(", ")
                                },
                                color = Color.White,
                                style = MaterialTheme.typography.bodyMedium
                            )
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
                                        statusMsg = if (isArabic) "تمت معايرة مركز العصا في المعاينة" else "Stick center calibrated in preview"
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(if (isArabic) "معايرة المركز" else "Calibrate Center")
                                }
                                OutlinedButton(
                                    onClick = {
                                        draftProfile = GamepadProfile(
                                            gameId = draftProfile.gameId,
                                            bindings = defaultGamepadBindings()
                                        )
                                        statusMsg = if (isArabic) "تمت استعادة التعيين الافتراضي (اضغط حفظ)" else "Defaults loaded (tap Save)"
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(if (isArabic) "افتراضي" else "Reset")
                                }
                            }
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isArabic) "العصا اليسرى كـ WASD" else "Left Stick as WASD",
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = draftProfile.leftStickAsWasd,
                            onCheckedChange = { draftProfile = draftProfile.copy(leftStickAsWasd = it) }
                        )
                    }
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isArabic) "العصا اليمنى ككاميرا الماوس" else "Right Stick as Mouse Look",
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = draftProfile.rightStickAsMouse,
                            onCheckedChange = { draftProfile = draftProfile.copy(rightStickAsMouse = it) }
                        )
                    }
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isArabic) "دعم تعدد وحدات التحكم" else "Multi-Controller Support",
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = draftProfile.multiControllerEnabled,
                            onCheckedChange = { draftProfile = draftProfile.copy(multiControllerEnabled = it) }
                        )
                    }
                }

                item {
                    Column {
                        Text(
                            text = (if (isArabic) "المنطقة الميتة (Deadzone): " else "Deadzone: ") +
                                String.format("%.2f", draftProfile.deadzone),
                            style = MaterialTheme.typography.labelMedium
                        )
                        Slider(
                            value = draftProfile.deadzone,
                            onValueChange = { draftProfile = draftProfile.copy(deadzone = it) },
                            valueRange = 0.02f..0.45f,
                            colors = SliderDefaults.colors(thumbColor = AccentCyan, activeTrackColor = PrimaryPurple)
                        )
                        Text(
                            text = (if (isArabic) "حساسية العصا: " else "Stick Sensitivity: ") +
                                String.format("%.1fx", draftProfile.sensitivity),
                            style = MaterialTheme.typography.labelMedium
                        )
                        Slider(
                            value = draftProfile.sensitivity,
                            onValueChange = { draftProfile = draftProfile.copy(sensitivity = it) },
                            valueRange = 0.4f..2.8f,
                            colors = SliderDefaults.colors(thumbColor = AccentGold, activeTrackColor = PrimaryPurple)
                        )
                    }
                }

                items(draftProfile.bindings, key = { it.gamepadButtonName }) { binding ->
                    var menuOpen by remember { mutableStateOf(false) }
                    val isLivePressed = liveState.pressedButtons.contains(binding.gamepadButtonName)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isLivePressed) AccentGreen.copy(alpha = 0.25f) else CosmicBackground
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (isLivePressed) AccentGreen else PrimaryPurple)
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    binding.gamepadButtonName,
                                    color = if (isLivePressed) CosmicBackground else Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Box {
                                TextButton(onClick = { menuOpen = true }) {
                                    Text(
                                        text = if (binding.targetMouseAction != "NONE") binding.targetMouseAction else binding.targetJsCode,
                                        color = AccentCyan
                                    )
                                }
                                DropdownMenu(
                                    expanded = menuOpen,
                                    onDismissRequest = { menuOpen = false }
                                ) {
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
                                                val updatedBindings = draftProfile.bindings.map {
                                                    if (it.gamepadButtonName == binding.gamepadButtonName) {
                                                        it.copy(
                                                            targetAndroidKeyCode = opt.androidKeyCode,
                                                            targetJsKey = opt.jsKey,
                                                            targetJsCode = opt.jsCode,
                                                            targetMouseAction = mouseAct
                                                        )
                                                    } else it
                                                }
                                                draftProfile = draftProfile.copy(bindings = updatedBindings)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { exportLauncher.launch("${gameTitle.take(16)}_gamepad.json") },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (isArabic) "تصدير" else "Export")
                        }
                        OutlinedButton(
                            onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (isArabic) "استيراد" else "Import")
                        }
                    }
                }

                statusMsg?.let { msg ->
                    item {
                        Text(msg, color = AccentCyan, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onUpdateProfile(draftProfile)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple)
            ) {
                Text(if (isArabic) "حفظ وتطبيق" else "Save & Apply")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isArabic) "إلغاء" else "Cancel")
            }
        }
    )
}
