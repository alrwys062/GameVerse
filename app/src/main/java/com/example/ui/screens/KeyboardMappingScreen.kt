package com.example.ui.screens

import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Keyboard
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.data.model.ExternalInputDeviceInfo
import com.example.data.model.GameSite
import com.example.data.model.HardwareDeviceType
import com.example.data.model.KeyboardActionBinding
import com.example.data.model.KeyboardMappingProfile
import com.example.data.model.LiveKeyPressRecord
import com.example.ui.player.HardwareInputCaptureHost
import com.example.ui.player.KeyboardInputProcessor
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentGold
import com.example.ui.theme.AccentGreen
import com.example.ui.theme.CosmicBackground
import com.example.ui.theme.PrimaryPurple
import com.example.ui.viewmodel.GameVerseViewModel
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KeyboardMappingScreen(
    isArabic: Boolean,
    connectedDevices: List<ExternalInputDeviceInfo>,
    sites: List<GameSite>,
    viewModel: GameVerseViewModel,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val keyboards = remember(connectedDevices) {
        connectedDevices.filter { it.deviceType == HardwareDeviceType.KEYBOARD }
    }

    var selectedGameId by remember { mutableStateOf("global_default") }
    var profile by remember { mutableStateOf(KeyboardMappingProfile(gameId = "global_default")) }
    var listeningActionId by remember { mutableStateOf<String?>(null) }
    var recentKeys by remember { mutableStateOf<List<LiveKeyPressRecord>>(emptyList()) }
    var statusText by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(selectedGameId) {
        profile = viewModel.loadKeyboardProfile(selectedGameId)
        listeningActionId = null
    }

    val quickKeyOptions = remember {
        listOf(
            KeyEvent.KEYCODE_W to "W",
            KeyEvent.KEYCODE_A to "A",
            KeyEvent.KEYCODE_S to "S",
            KeyEvent.KEYCODE_D to "D",
            KeyEvent.KEYCODE_SPACE to "Space",
            KeyEvent.KEYCODE_SHIFT_LEFT to "Shift",
            KeyEvent.KEYCODE_CTRL_LEFT to "Ctrl",
            KeyEvent.KEYCODE_R to "R",
            KeyEvent.KEYCODE_E to "E",
            KeyEvent.KEYCODE_F to "F",
            KeyEvent.KEYCODE_C to "C",
            KeyEvent.KEYCODE_J to "J",
            KeyEvent.KEYCODE_K to "K",
            KeyEvent.KEYCODE_F1 to "F1",
            KeyEvent.KEYCODE_F5 to "F5",
            KeyEvent.KEYCODE_TAB to "Tab"
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        HardwareInputCaptureHost(
            modifier = Modifier.size(1.dp),
            onKeyEventCaptured = { ev ->
                if (ev.action == KeyEvent.ACTION_DOWN && ev.repeatCount == 0) {
                    val (jsKey, jsCode) = KeyboardInputProcessor.keyCodeToReadableName(ev.keyCode)
                    val label = KeyEvent.keyCodeToString(ev.keyCode).removePrefix("KEYCODE_")
                    val record = LiveKeyPressRecord(
                        keyCode = ev.keyCode,
                        keyName = label,
                        jsCode = jsCode,
                        sourceLabel = ev.device?.name ?: "Keyboard",
                        timestampMs = System.currentTimeMillis()
                    )
                    recentKeys = (listOf(record) + recentKeys).take(12)

                    val targetId = listeningActionId
                    if (targetId != null) {
                        val updated = profile.bindings.map { b ->
                            if (b.actionId == targetId) {
                                b.copy(
                                    primaryKeyCode = ev.keyCode,
                                    primaryKeyName = label,
                                    targetJsKey = if (b.targetMouseAction == "NONE") jsKey else b.targetJsKey,
                                    targetJsCode = if (b.targetMouseAction == "NONE") jsCode else b.targetJsCode
                                )
                            } else b
                        }
                        profile = profile.copy(bindings = updated)
                        listeningActionId = null
                        statusText = if (isArabic) "تم ربط الإجراء بالمفتاح: $label" else "Bound action to key: $label"
                        return@HardwareInputCaptureHost true
                    }
                }
                false
            }
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 780.dp)
                .testTag("keyboard_mapping_screen"),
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
                                text = "KEYBOARD MAPPING",
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = AccentCyan
                            )
                            Text(
                                text = if (isArabic) "تخصيص الكيبورد الخارجي والمحرر المرئي" else "External Keyboard & Visual Key Mapper",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Button(
                        onClick = {
                            viewModel.saveKeyboardProfile(profile)
                            statusText = if (isArabic) "تم حفظ تخطيط الكيبورد ✓" else "Keyboard mapping saved ✓"
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AccentGreen, contentColor = CosmicBackground)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (isArabic) "حفظ" else "Save", fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Connected Keyboards + Live Key Press Monitor
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.Keyboard, contentDescription = null, tint = AccentCyan)
                                Text(
                                    text = if (isArabic) "لوحات المفاتيح المتصلة (${keyboards.size})" else "Connected Keyboards (${keyboards.size})",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                            TextButton(onClick = { viewModel.refreshConnectedDevices() }) {
                                Text(if (isArabic) "فحص" else "Scan", color = AccentGreen)
                            }
                        }

                        if (keyboards.isEmpty()) {
                            Text(
                                text = if (isArabic) "صِل كيبورد USB أو Bluetooth لعرض اسمه ومراقبة المفاتيح الحية." else "Connect a USB or Bluetooth keyboard for live key monitoring.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            keyboards.forEach { kb ->
                                Text(
                                    text = "• ${kb.name} (${if (isArabic) kb.transport.arabicLabel else kb.transport.englishLabel})",
                                    color = AccentGreen,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Text(
                            text = if (recentKeys.isEmpty()) {
                                if (isArabic) "اضغط أي مفتاح على الكيبورد لمراقبته هنا..." else "Press any physical key to inspect live input..."
                            } else {
                                if (isArabic) "المفاتيح المضغوطة مؤخراً:" else "Recent live keystrokes:"
                            },
                            color = AccentGold,
                            style = MaterialTheme.typography.labelMedium
                        )

                        if (recentKeys.isNotEmpty()) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                recentKeys.forEach { rec ->
                                    Surface(shape = RoundedCornerShape(8.dp), color = CosmicBackground) {
                                        Text(
                                            text = "${rec.keyName} (${rec.jsCode})",
                                            color = AccentCyan,
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Target Game & General Options
            item {
                var gameMenuOpen by remember { mutableStateOf(false) }
                val gameTitle = if (selectedGameId == "global_default") {
                    if (isArabic) "التخطيط العام" else "Global Default"
                } else sites.firstOrNull { it.id == selectedGameId }?.name ?: selectedGameId

                Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(if (isArabic) "اللعبة المستهدفة:" else "Game Layout:", fontWeight = FontWeight.Bold)
                            Box {
                                FilterChip(
                                    selected = true,
                                    onClick = { gameMenuOpen = true },
                                    label = { Text(gameTitle) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = PrimaryPurple, selectedLabelColor = Color.White)
                                )
                                DropdownMenu(expanded = gameMenuOpen, onDismissRequest = { gameMenuOpen = false }) {
                                    DropdownMenuItem(
                                        text = { Text(if (isArabic) "التخطيط العام" else "Global Default") },
                                        onClick = { selectedGameId = "global_default"; gameMenuOpen = false }
                                    )
                                    sites.take(20).forEach { site ->
                                        DropdownMenuItem(
                                            text = { Text(site.name) },
                                            onClick = { selectedGameId = site.id; gameMenuOpen = false }
                                        )
                                    }
                                }
                            }
                        }

                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(if (isArabic) "استخدام الأسهم كبديل لـ WASD" else "Use Arrow Keys as WASD")
                            Switch(checked = profile.useArrowsInsteadOfWasd, onCheckedChange = {
                                profile = profile.copy(useArrowsInsteadOfWasd = it)
                            })
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(if (isArabic) "تفعيل مفاتيح الوظائف F1–F12" else "Enable Function Keys F1–F12")
                            Switch(checked = profile.functionKeysEnabled, onCheckedChange = {
                                profile = profile.copy(functionKeysEnabled = it)
                            })
                        }
                        Text(
                            text = if (isArabic) "اختصارات الكيبورد: ${profile.hudToggleShortcut} (الشريط) • ${profile.mouseCaptureShortcut} (الماوس)"
                            else "Shortcuts: ${profile.hudToggleShortcut} (HUD) • ${profile.mouseCaptureShortcut} (Mouse)",
                            color = AccentCyan,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }

            // Visual Draggable Keyboard Mapping Canvas
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = CosmicBackground,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, AccentCyan.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (isArabic) "محرر ربط المفاتيح المرئي (اسحب الأزرار)" else "Visual Key Mapping Canvas (Drag buttons)",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = AccentGreen
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        val nextIndex = profile.bindings.size + 1
                                        val added = KeyboardActionBinding(
                                            actionId = "custom_$nextIndex",
                                            actionLabelAr = "زر $nextIndex",
                                            actionLabelEn = "Btn $nextIndex",
                                            primaryKeyCode = KeyEvent.KEYCODE_1 + (nextIndex % 8),
                                            primaryKeyName = "${nextIndex % 9}",
                                            targetJsKey = "${nextIndex % 9}",
                                            targetJsCode = "Digit${nextIndex % 9}"
                                        )
                                        profile = profile.copy(bindings = profile.bindings + added)
                                    }
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text(if (isArabic) "زر" else "Add")
                                }
                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            profile = viewModel.resetKeyboardProfile(selectedGameId)
                                        }
                                    }
                                ) {
                                    Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(210.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(PrimaryPurple.copy(alpha = 0.12f))
                                .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(16.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            profile.bindings.forEach { binding ->
                                val isListening = listeningActionId == binding.actionId
                                Box(
                                    modifier = Modifier
                                        .offset {
                                            IntOffset(
                                                with(density) { binding.virtualOffsetX.dp.roundToPx() },
                                                with(density) { binding.virtualOffsetY.dp.roundToPx() }
                                            )
                                        }
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isListening) AccentGold else PrimaryPurple)
                                        .border(1.5.dp, Color.White.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                                        .pointerInput(binding.actionId) {
                                            detectDragGestures { change, dragAmount ->
                                                change.consume()
                                                val dx = with(density) { dragAmount.x.toDp().value }
                                                val dy = with(density) { dragAmount.y.toDp().value }
                                                profile = profile.copy(
                                                    bindings = profile.bindings.map {
                                                        if (it.actionId == binding.actionId) {
                                                            it.copy(
                                                                virtualOffsetX = (it.virtualOffsetX + dx).coerceIn(-150f, 150f),
                                                                virtualOffsetY = (it.virtualOffsetY + dy).coerceIn(-75f, 75f)
                                                            )
                                                        } else it
                                                    }
                                                )
                                            }
                                        }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = "${binding.primaryKeyName} • ${if (isArabic) binding.actionLabelAr else binding.actionLabelEn}",
                                        color = if (isListening) CosmicBackground else Color.White,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Key Bindings List
            items(profile.bindings, key = { it.actionId }) { binding ->
                val isListening = listeningActionId == binding.actionId
                var menuOpen by remember { mutableStateOf(false) }

                Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isArabic) binding.actionLabelAr else binding.actionLabelEn,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (binding.targetMouseAction != "NONE") binding.targetMouseAction else binding.targetJsCode,
                                style = MaterialTheme.typography.bodySmall,
                                color = AccentCyan
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedButton(
                                onClick = { listeningActionId = if (isListening) null else binding.actionId }
                            ) {
                                Text(
                                    text = if (isListening) {
                                        if (isArabic) "اضغط مفتاحاً..." else "Press key..."
                                    } else binding.primaryKeyName,
                                    color = if (isListening) AccentGold else AccentGreen
                                )
                            }
                            Box {
                                TextButton(onClick = { menuOpen = true }) {
                                    Text(if (isArabic) "قائمة" else "List", color = AccentCyan)
                                }
                                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                    quickKeyOptions.forEach { (kc, label) ->
                                        DropdownMenuItem(
                                            text = { Text(label) },
                                            onClick = {
                                                menuOpen = false
                                                val (jsKey, jsCode) = KeyboardInputProcessor.keyCodeToReadableName(kc)
                                                profile = profile.copy(
                                                    bindings = profile.bindings.map {
                                                        if (it.actionId == binding.actionId) {
                                                            it.copy(
                                                                primaryKeyCode = kc,
                                                                primaryKeyName = label,
                                                                targetJsKey = if (it.targetMouseAction == "NONE") jsKey else it.targetJsKey,
                                                                targetJsCode = if (it.targetMouseAction == "NONE") jsCode else it.targetJsCode
                                                            )
                                                        } else it
                                                    }
                                                )
                                            }
                                        )
                                    }
                                }
                            }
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
