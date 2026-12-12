package com.example.ui.player

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
    var statusMsg by remember { mutableStateOf<String?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = controlLayoutRepository.exportGamepadProfileToUri(profile, uri)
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
                val res = controlLayoutRepository.importGamepadProfileFromUri(profile.gameId, uri)
                res.fold(
                    onSuccess = {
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
                    text = if (isArabic) "إعداد وتعيين يد التحكم" else "Gamepad Mapping & Tester",
                    style = MaterialTheme.typography.titleLarge
                )
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(420.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Connected Controllers & Live Tester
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
                                    (if (isArabic) "متصل: " else "Connected: ") + connectedPads.joinToString { it.name }
                                },
                                color = if (connectedPads.isEmpty()) AccentGold else AccentGreen,
                                style = MaterialTheme.typography.labelLarge
                            )
                            Text(
                                text = String.format(
                                    "L-Stick: (%.2f, %.2f) | R-Stick: (%.2f, %.2f)",
                                    liveState.leftX, liveState.leftY, liveState.rightX, liveState.rightY
                                ),
                                color = AccentCyan,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = if (liveState.pressedButtons.isEmpty()) {
                                    if (isArabic) "اضغط أي زر على اليد لاختباره..." else "Press any button on controller to test..."
                                } else {
                                    (if (isArabic) "أزرار مضغوطة: " else "Pressed: ") + liveState.pressedButtons.joinToString(", ")
                                },
                                color = Color.White,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }

                // Stick mapping toggles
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
                            checked = profile.leftStickAsWasd,
                            onCheckedChange = { onUpdateProfile(profile.copy(leftStickAsWasd = it)) }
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
                            checked = profile.rightStickAsMouse,
                            onCheckedChange = { onUpdateProfile(profile.copy(rightStickAsMouse = it)) }
                        )
                    }
                }

                // Deadzone & Sensitivity
                item {
                    Column {
                        Text(
                            text = (if (isArabic) "المنطقة الميتة (Deadzone): " else "Deadzone: ") +
                                String.format("%.2f", profile.deadzone),
                            style = MaterialTheme.typography.labelMedium
                        )
                        Slider(
                            value = profile.deadzone,
                            onValueChange = { onUpdateProfile(profile.copy(deadzone = it)) },
                            valueRange = 0.05f..0.40f,
                            colors = SliderDefaults.colors(thumbColor = AccentCyan, activeTrackColor = PrimaryPurple)
                        )
                        Text(
                            text = (if (isArabic) "حساسية العصا: " else "Stick Sensitivity: ") +
                                String.format("%.1fx", profile.sensitivity),
                            style = MaterialTheme.typography.labelMedium
                        )
                        Slider(
                            value = profile.sensitivity,
                            onValueChange = { onUpdateProfile(profile.copy(sensitivity = it)) },
                            valueRange = 0.5f..2.5f,
                            colors = SliderDefaults.colors(thumbColor = AccentGold, activeTrackColor = PrimaryPurple)
                        )
                    }
                }

                // Per-button mapping
                items(profile.bindings, key = { it.gamepadButtonName }) { binding ->
                    var menuOpen by remember { mutableStateOf(false) }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CosmicBackground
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
                                    .background(PrimaryPurple)
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(binding.gamepadButtonName, color = Color.White, fontWeight = FontWeight.Bold)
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
                                                val updatedBindings = profile.bindings.map {
                                                    if (it.gamepadButtonName == binding.gamepadButtonName) {
                                                        it.copy(
                                                            targetAndroidKeyCode = opt.androidKeyCode,
                                                            targetJsKey = opt.jsKey,
                                                            targetJsCode = opt.jsCode,
                                                            targetMouseAction = mouseAct
                                                        )
                                                    } else it
                                                }
                                                onUpdateProfile(profile.copy(bindings = updatedBindings))
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Import / Export buttons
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
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple)
            ) {
                Text(if (isArabic) "تم" else "Done")
            }
        }
    )
}
