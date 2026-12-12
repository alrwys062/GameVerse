package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Mouse
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ExternalInputDeviceInfo
import com.example.data.model.GameSite
import com.example.data.model.HardwareDeviceType
import com.example.data.model.LiveMouseMonitorState
import com.example.data.model.MouseControlProfile
import com.example.ui.player.HardwareInputCaptureHost
import com.example.ui.player.MouseInputProcessor
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentGold
import com.example.ui.theme.AccentGreen
import com.example.ui.theme.CosmicBackground
import com.example.ui.theme.PrimaryPurple
import com.example.ui.viewmodel.GameVerseViewModel
import kotlinx.coroutines.launch

@Composable
fun MouseControlScreen(
    isArabic: Boolean,
    connectedDevices: List<ExternalInputDeviceInfo>,
    sites: List<GameSite>,
    viewModel: GameVerseViewModel,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val scope = rememberCoroutineScope()
    val mice = remember(connectedDevices) {
        connectedDevices.filter { it.deviceType == HardwareDeviceType.MOUSE }
    }

    var selectedGameId by remember { mutableStateOf("global_default") }
    var profile by remember { mutableStateOf(MouseControlProfile(gameId = "global_default")) }
    var mouseMonitor by remember { mutableStateOf(LiveMouseMonitorState()) }
    var statusText by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(selectedGameId) {
        profile = viewModel.loadMouseProfile(selectedGameId)
    }

    val mouseProcessor = remember {
        MouseInputProcessor(
            onMouseMoveDelta = { dx, dy ->
                mouseMonitor = mouseMonitor.copy(lastDeltaX = dx, lastDeltaY = dy)
            },
            onMouseButtonAction = { act, down ->
                val set = mouseMonitor.pressedButtons.toMutableSet()
                if (down) set.add(act) else set.remove(act)
                mouseMonitor = mouseMonitor.copy(pressedButtons = set)
            },
            onMouseWheel = { delta ->
                mouseMonitor = mouseMonitor.copy(lastScrollY = delta)
            }
        )
    }

    val buttonActionOptions = remember(isArabic) {
        listOf(
            "LEFT_CLICK" to (if (isArabic) "إطلاق / نقر أيسر" else "Left Click / Fire"),
            "RIGHT_CLICK" to (if (isArabic) "تصويب / نقر أيمن" else "Right Click / Aim"),
            "MIDDLE_CLICK" to (if (isArabic) "زر وسط" else "Middle Click"),
            "KEY_R" to (if (isArabic) "إعادة تلقيم (R)" else "Reload (R)"),
            "KEY_SPACE" to (if (isArabic) "قفز (Space)" else "Jump (Space)"),
            "KEY_E" to (if (isArabic) "تفاعل (E)" else "Interact (E)"),
            "WHEEL_UP" to (if (isArabic) "السلاح السابق" else "Previous Weapon"),
            "WHEEL_DOWN" to (if (isArabic) "السلاح التالي" else "Next Weapon")
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        HardwareInputCaptureHost(
            modifier = Modifier.size(1.dp),
            onMotionEventCaptured = { ev -> mouseProcessor.handleGenericMotion(ev, profile) },
            onCapturedPointerEvent = { ev -> mouseProcessor.handleCapturedPointerEvent(ev, profile) }
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 780.dp)
                .testTag("mouse_control_screen"),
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
                                text = "MOUSE CONTROL",
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = PrimaryPurple
                            )
                            Text(
                                text = if (isArabic) "تحكم الماوس الخارجي، الحساسية، والتقاط التصويب FPS" else "External Mouse, Aim Sensitivity & Pointer Capture",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Button(
                        onClick = {
                            viewModel.saveMouseProfile(profile)
                            statusText = if (isArabic) "تم حفظ إعدادات الماوس ✓" else "Mouse profile saved ✓"
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AccentGreen, contentColor = CosmicBackground)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (isArabic) "حفظ" else "Save", fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Connected Mice & Live Diagnostic Card
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.Mouse, contentDescription = null, tint = PrimaryPurple)
                                Text(
                                    text = if (isArabic) "أجهزة الماوس المتصلة (${mice.size})" else "Connected Mice (${mice.size})",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                            TextButton(onClick = { viewModel.refreshConnectedDevices() }) {
                                Text(if (isArabic) "فحص" else "Scan", color = AccentCyan)
                            }
                        }
                        if (mice.isEmpty()) {
                            Text(
                                text = if (isArabic) "لم يتم اكتشاف ماوس USB أو Bluetooth حالياً." else "No USB or Bluetooth mouse connected.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            mice.forEach { mouse ->
                                Text(
                                    text = "• ${mouse.name} (${if (isArabic) mouse.transport.arabicLabel else mouse.transport.englishLabel}) • Pointer Capture ${if (mouse.supportsPointerCapture) "✓" else "✗"}",
                                    color = AccentGreen,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        Surface(shape = RoundedCornerShape(12.dp), color = CosmicBackground) {
                            Text(
                                text = String.format(
                                    "ΔX: %.1f | ΔY: %.1f | Scroll: %.1f | Active: %s",
                                    mouseMonitor.lastDeltaX,
                                    mouseMonitor.lastDeltaY,
                                    mouseMonitor.lastScrollY,
                                    mouseMonitor.pressedButtons.ifEmpty { setOf("-") }.joinToString()
                                ),
                                color = AccentCyan,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.fillMaxWidth().padding(10.dp)
                            )
                        }
                    }
                }
            }

            // Target Game & Toggles
            item {
                var gameMenuOpen by remember { mutableStateOf(false) }
                val gameTitle = if (selectedGameId == "global_default") {
                    if (isArabic) "الإعداد العام للماوس" else "Global Default"
                } else sites.firstOrNull { it.id == selectedGameId }?.name ?: selectedGameId

                Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(if (isArabic) "تخصيص للعبة:" else "Target Game:", fontWeight = FontWeight.Bold)
                            Box {
                                FilterChip(
                                    selected = true,
                                    onClick = { gameMenuOpen = true },
                                    label = { Text(gameTitle) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = PrimaryPurple, selectedLabelColor = Color.White)
                                )
                                DropdownMenu(expanded = gameMenuOpen, onDismissRequest = { gameMenuOpen = false }) {
                                    DropdownMenuItem(
                                        text = { Text(if (isArabic) "الإعداد العام" else "Global Default") },
                                        onClick = { selectedGameId = "global_default"; gameMenuOpen = false }
                                    )
                                    sites.take(20).forEach { s ->
                                        DropdownMenuItem(
                                            text = { Text(s.name) },
                                            onClick = { selectedGameId = s.id; gameMenuOpen = false }
                                        )
                                    }
                                }
                            }
                        }

                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(if (isArabic) "وضع التصويب FPS (Pointer Capture)" else "FPS Pointer Capture")
                            Switch(checked = profile.enablePointerCapture, onCheckedChange = {
                                profile = profile.copy(enablePointerCapture = it)
                            })
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(if (isArabic) "إخفاء المؤشر أثناء اللعب" else "Hide Cursor During Gameplay")
                            Switch(checked = profile.hideCursorInGame, onCheckedChange = {
                                profile = profile.copy(hideCursorInGame = it)
                            })
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(if (isArabic) "تحويل الحركة لتصويب الكاميرا (FPS)" else "Direct Camera Look Mode")
                            Switch(checked = profile.fpsMode, onCheckedChange = {
                                profile = profile.copy(fpsMode = it)
                            })
                        }
                    }
                }
            }

            // Sensitivities
            item {
                Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text((if (isArabic) "سرعة المؤشر: " else "Pointer Speed: ") + String.format("%.2fx", profile.pointerSpeed))
                        Slider(
                            value = profile.pointerSpeed,
                            onValueChange = { profile = profile.copy(pointerSpeed = it) },
                            valueRange = 0.3f..3.0f,
                            colors = SliderDefaults.colors(thumbColor = AccentCyan, activeTrackColor = PrimaryPurple)
                        )
                        Text((if (isArabic) "حساسية الحركة: " else "Movement Sensitivity: ") + String.format("%.2fx", profile.moveSensitivity))
                        Slider(
                            value = profile.moveSensitivity,
                            onValueChange = { profile = profile.copy(moveSensitivity = it) },
                            valueRange = 0.3f..3.0f,
                            colors = SliderDefaults.colors(thumbColor = AccentGold, activeTrackColor = PrimaryPurple)
                        )
                        Text((if (isArabic) "حساسية التصويب FPS: " else "Aim Sensitivity: ") + String.format("%.2fx", profile.aimSensitivity))
                        Slider(
                            value = profile.aimSensitivity,
                            onValueChange = { profile = profile.copy(aimSensitivity = it) },
                            valueRange = 0.3f..3.5f,
                            colors = SliderDefaults.colors(thumbColor = AccentGreen, activeTrackColor = PrimaryPurple)
                        )
                    }
                }
            }

            // Mouse Button & Scroll Wheel Bindings
            item {
                Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = if (isArabic) "تعيين أزرار الماوس والعجلة" else "Mouse Buttons & Scroll Wheel",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = AccentCyan
                        )
                        MouseBindingRow(
                            label = if (isArabic) "الزر الأيسر (Left)" else "Left Click",
                            currentValue = profile.leftButtonAction,
                            options = buttonActionOptions,
                            onSelect = { profile = profile.copy(leftButtonAction = it) }
                        )
                        MouseBindingRow(
                            label = if (isArabic) "الزر الأيمن (Right)" else "Right Click",
                            currentValue = profile.rightButtonAction,
                            options = buttonActionOptions,
                            onSelect = { profile = profile.copy(rightButtonAction = it) }
                        )
                        MouseBindingRow(
                            label = if (isArabic) "الزر الأوسط (Middle)" else "Middle Click",
                            currentValue = profile.middleButtonAction,
                            options = buttonActionOptions,
                            onSelect = { profile = profile.copy(middleButtonAction = it) }
                        )
                        MouseBindingRow(
                            label = if (isArabic) "عجلة التمرير للأعلى" else "Scroll Up",
                            currentValue = profile.scrollUpAction,
                            options = buttonActionOptions,
                            onSelect = { profile = profile.copy(scrollUpAction = it) }
                        )
                        MouseBindingRow(
                            label = if (isArabic) "عجلة التمرير للأسفل" else "Scroll Down",
                            currentValue = profile.scrollDownAction,
                            options = buttonActionOptions,
                            onSelect = { profile = profile.copy(scrollDownAction = it) }
                        )

                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    profile = viewModel.resetMouseProfile(selectedGameId)
                                    statusText = if (isArabic) "تمت استعادة الإعدادات الافتراضية للماوس" else "Mouse settings reset"
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isArabic) "إعادة تعيين وظائف الماوس" else "Reset Mouse Bindings")
                        }
                    }
                }
            }

            statusText?.let { msg ->
                item { Text(msg, color = AccentGreen, style = MaterialTheme.typography.titleMedium) }
            }
        }
    }
}

@Composable
private fun MouseBindingRow(
    label: String,
    currentValue: String,
    options: List<Pair<String, String>>,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val displayLabel = options.firstOrNull { it.first == currentValue }?.second ?: currentValue

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(CosmicBackground, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = Color.White, fontWeight = FontWeight.Medium)
        Box {
            TextButton(onClick = { expanded = true }) {
                Text(displayLabel, color = AccentGreen)
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                options.forEach { (key, title) ->
                    DropdownMenuItem(
                        text = { Text(title) },
                        onClick = { expanded = false; onSelect(key) }
                    )
                }
            }
        }
    }
}
