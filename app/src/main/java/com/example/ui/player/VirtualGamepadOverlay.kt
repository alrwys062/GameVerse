package com.example.ui.player

import android.view.KeyEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ButtonShape
import com.example.data.model.ControlMode
import com.example.data.model.GameControlLayout
import com.example.data.model.LayoutPreset
import com.example.data.model.TouchControlConfig
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentGold
import com.example.ui.theme.AccentGreen
import com.example.ui.theme.AccentOrange
import com.example.ui.theme.AccentPink
import com.example.ui.theme.CosmicBackground
import com.example.ui.theme.CosmicCard
import com.example.ui.theme.PrimaryPurple
import kotlin.math.hypot
import kotlin.math.roundToInt

data class KeyRemapOption(
    val label: String,
    val androidKeyCode: Int,
    val jsKey: String,
    val jsCode: String
)

val availableKeyRemapOptions = listOf(
    KeyRemapOption("Space (قفز)", KeyEvent.KEYCODE_SPACE, " ", "Space"),
    KeyRemapOption("Enter", KeyEvent.KEYCODE_ENTER, "Enter", "Enter"),
    KeyRemapOption("Shift", KeyEvent.KEYCODE_SHIFT_RIGHT, "Shift", "ShiftRight"),
    KeyRemapOption("Ctrl (انحناء)", KeyEvent.KEYCODE_CTRL_LEFT, "Control", "ControlLeft"),
    KeyRemapOption("Z", KeyEvent.KEYCODE_Z, "z", "KeyZ"),
    KeyRemapOption("X", KeyEvent.KEYCODE_X, "x", "KeyX"),
    KeyRemapOption("A", KeyEvent.KEYCODE_A, "a", "KeyA"),
    KeyRemapOption("S", KeyEvent.KEYCODE_S, "s", "KeyS"),
    KeyRemapOption("Q", KeyEvent.KEYCODE_Q, "q", "KeyQ"),
    KeyRemapOption("E", KeyEvent.KEYCODE_E, "e", "KeyE"),
    KeyRemapOption("R (تلقيم)", KeyEvent.KEYCODE_R, "r", "KeyR"),
    KeyRemapOption("F", KeyEvent.KEYCODE_F, "f", "KeyF"),
    KeyRemapOption("1", KeyEvent.KEYCODE_1, "1", "Digit1"),
    KeyRemapOption("2", KeyEvent.KEYCODE_2, "2", "Digit2"),
    KeyRemapOption("Esc", KeyEvent.KEYCODE_ESCAPE, "Escape", "Escape"),
    KeyRemapOption("Mouse Left (إطلاق)", KeyEvent.KEYCODE_BUTTON_R1, "MOUSE_LEFT", "MouseLeft"),
    KeyRemapOption("Mouse Right (تصويب)", KeyEvent.KEYCODE_BUTTON_L1, "MOUSE_RIGHT", "MouseRight")
)

private fun shapeForConfig(shape: ButtonShape): Shape = when (shape) {
    ButtonShape.CIRCLE -> CircleShape
    ButtonShape.ROUNDED_SQUARE -> RoundedCornerShape(14.dp)
    ButtonShape.PILL -> RoundedCornerShape(24.dp)
}

@Composable
fun VirtualGamepadOverlay(
    layout: GameControlLayout,
    isEditMode: Boolean,
    hapticEnabled: Boolean,
    isArabic: Boolean,
    onUpdateLayout: (GameControlLayout) -> Unit,
    onSelectPreset: (LayoutPreset) -> Unit = {},
    onSaveLayout: (GameControlLayout) -> Unit,
    onResetLayout: () -> Unit,
    onExitEditMode: () -> Unit,
    onDispatchKey: (androidKeyCode: Int, jsKey: String, jsCode: String, isDown: Boolean) -> Unit,
    onMouseLookDelta: (dx: Float, dy: Float) -> Unit,
    onMouseButton: (buttonIndex: Int, isDown: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    // Force LTR inside controller overlay so D-pad / Left Stick is ALWAYS on left and Action buttons ALWAYS on right
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        val haptic = LocalHapticFeedback.current
        var selectedButtonId by remember(layout.mode) { mutableStateOf<String?>(null) }

        fun triggerHaptic() {
            if (hapticEnabled) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
        }

        fun fireButton(cfg: TouchControlConfig, isDown: Boolean) {
            if (isDown) triggerHaptic()
            when (cfg.jsKey) {
                "MOUSE_LEFT" -> onMouseButton(0, isDown)
                "MOUSE_RIGHT" -> onMouseButton(2, isDown)
                else -> onDispatchKey(cfg.androidKeyCode, cfg.jsKey, cfg.jsCode, isDown)
            }
        }

        fun updateButton(id: String, transform: (TouchControlConfig) -> TouchControlConfig) {
            val updated = layout.buttons.map { if (it.id == id) transform(it) else it }
            onUpdateLayout(layout.copy(buttons = updated))
        }

        BoxWithConstraints(modifier = modifier.fillMaxSize()) {
            val density = LocalDensity.current
            val screenW = maxWidth
            val screenH = maxHeight
            val isLandscape = screenW > screenH

            val btnSize: Dp = remember(screenW, layout.globalScale) {
                val base = when {
                    screenW < 380.dp -> 48.dp
                    screenW < 580.dp -> 50.dp
                    else -> 54.dp
                }
                (base * layout.globalScale).coerceIn(48.dp, 76.dp)
            }

            if (layout.mode == ControlMode.PC) {
                PcControlsLayer(
                    layout = layout,
                    btnSize = btnSize,
                    screenW = screenW,
                    screenH = screenH,
                    isLandscape = isLandscape,
                    isEditMode = isEditMode,
                    selectedButtonId = selectedButtonId,
                    onSelectButton = { selectedButtonId = it },
                    onDragButton = { id, dxPx, dyPx ->
                        if (layout.isLayoutLocked) return@PcControlsLayer
                        val dxDp = with(density) { dxPx.toDp().value }
                        val dyDp = with(density) { dyPx.toDp().value }
                        updateButton(id) { it.copy(offsetX = it.offsetX + dxDp, offsetY = it.offsetY + dyDp) }
                    },
                    onFireButton = ::fireButton,
                    onDispatchKey = { code, k, c, down ->
                        if (down) triggerHaptic()
                        onDispatchKey(code, k, c, down)
                    },
                    onMouseLookDelta = { dx, dy ->
                        onMouseLookDelta(dx * layout.aimSensitivity, dy * layout.aimSensitivity)
                    }
                )
            } else {
                ConsoleControlsLayer(
                    layout = layout,
                    btnSize = btnSize,
                    screenW = screenW,
                    screenH = screenH,
                    isLandscape = isLandscape,
                    isEditMode = isEditMode,
                    selectedButtonId = selectedButtonId,
                    onSelectButton = { selectedButtonId = it },
                    onDragButton = { id, dxPx, dyPx ->
                        if (layout.isLayoutLocked) return@ConsoleControlsLayer
                        val dxDp = with(density) { dxPx.toDp().value }
                        val dyDp = with(density) { dyPx.toDp().value }
                        updateButton(id) { it.copy(offsetX = it.offsetX + dxDp, offsetY = it.offsetY + dyDp) }
                    },
                    onFireButton = ::fireButton,
                    onDispatchKey = { code, k, c, down ->
                        if (down) triggerHaptic()
                        onDispatchKey(code, k, c, down)
                    }
                )
            }

            // Rich In-Game Control Layout Editor Bar
            if (isEditMode) {
                val selectedBtn = layout.buttons.firstOrNull { it.id == selectedButtonId }
                ControlLayoutEditorBar(
                    isArabic = isArabic,
                    layout = layout,
                    selectedButton = selectedBtn,
                    onSelectPreset = onSelectPreset,
                    onUpdateLayout = onUpdateLayout,
                    onUpdateSelectedButton = { transform ->
                        selectedBtn?.let { sb -> updateButton(sb.id, transform) }
                    },
                    onReset = onResetLayout,
                    onSaveDone = {
                        onSaveLayout(layout)
                        onExitEditMode()
                    },
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 60.dp, start = 10.dp, end = 10.dp)
                )
            }
        }
    }
}

@Composable
private fun ConsoleControlsLayer(
    layout: GameControlLayout,
    btnSize: Dp,
    screenW: Dp,
    screenH: Dp,
    isLandscape: Boolean,
    isEditMode: Boolean,
    selectedButtonId: String?,
    onSelectButton: (String) -> Unit,
    onDragButton: (String, Float, Float) -> Unit,
    onFireButton: (TouchControlConfig, Boolean) -> Unit,
    onDispatchKey: (Int, String, String, Boolean) -> Unit
) {
    val extraSpacing = (4.dp * layout.buttonSpacing).coerceIn(2.dp, 22.dp)
    val step = btnSize + extraSpacing
    val clusterExtent = step * 2 + btnSize
    val sideMargin = 14.dp
    val bottomMargin = if (isLandscape) 14.dp else 18.dp

    val clusterTopY = screenH - bottomMargin - clusterExtent
    val shoulderY = if (isLandscape || screenW >= 540.dp) {
        clusterTopY - 48.dp - 20.dp
    } else {
        clusterTopY - 48.dp - 16.dp - 48.dp - 16.dp
    }
    val selectStartY = if (isLandscape || screenW >= 540.dp) {
        clusterTopY + clusterExtent / 2f - 24.dp
    } else {
        shoulderY + 48.dp + 16.dp
    }

    val btnMap = layout.buttons.associateBy { it.id }
    val btnL = btnMap["btn_l"] ?: TouchControlConfig("btn_l", "L", KeyEvent.KEYCODE_BUTTON_L1, "q", "KeyQ")
    val btnR = btnMap["btn_r"] ?: TouchControlConfig("btn_r", "R", KeyEvent.KEYCODE_BUTTON_R1, "e", "KeyE")
    val btnSelect = btnMap["btn_select"] ?: TouchControlConfig("btn_select", "SELECT", KeyEvent.KEYCODE_SHIFT_RIGHT, "Shift", "ShiftRight")
    val btnStart = btnMap["btn_start"] ?: TouchControlConfig("btn_start", "START", KeyEvent.KEYCODE_ENTER, "Enter", "Enter")
    val btnY = btnMap["btn_y"] ?: TouchControlConfig("btn_y", "Y", KeyEvent.KEYCODE_BUTTON_Y, "a", "KeyA")
    val btnB = btnMap["btn_b"] ?: TouchControlConfig("btn_b", "B", KeyEvent.KEYCODE_BUTTON_B, "x", "KeyX")
    val btnX = btnMap["btn_x"] ?: TouchControlConfig("btn_x", "X", KeyEvent.KEYCODE_BUTTON_X, "s", "KeyS")
    val btnA = btnMap["btn_a"] ?: TouchControlConfig("btn_a", "A", KeyEvent.KEYCODE_BUTTON_A, "z", "KeyZ")

    val alpha = layout.globalAlpha

    Box(modifier = Modifier.fillMaxSize()) {
        // L & R Shoulder Buttons
        if (btnL.visible || isEditMode) {
            PlacedPillButton(
                config = btnL,
                baseX = sideMargin,
                baseY = shoulderY,
                width = 76.dp,
                height = 48.dp,
                alpha = if (btnL.visible) alpha else alpha * 0.35f,
                accentColor = btnL.colorHex?.let { Color(it) } ?: PrimaryPurple,
                isEditMode = isEditMode,
                isSelected = selectedButtonId == btnL.id,
                onSelect = { onSelectButton(btnL.id) },
                onDrag = { dx, dy -> onDragButton(btnL.id, dx, dy) },
                onPressChange = { onFireButton(btnL, it) }
            )
        }

        if (btnR.visible || isEditMode) {
            PlacedPillButton(
                config = btnR,
                baseX = screenW - sideMargin - 76.dp,
                baseY = shoulderY,
                width = 76.dp,
                height = 48.dp,
                alpha = if (btnR.visible) alpha else alpha * 0.35f,
                accentColor = btnR.colorHex?.let { Color(it) } ?: PrimaryPurple,
                isEditMode = isEditMode,
                isSelected = selectedButtonId == btnR.id,
                onSelect = { onSelectButton(btnR.id) },
                onDrag = { dx, dy -> onDragButton(btnR.id, dx, dy) },
                onPressChange = { onFireButton(btnR, it) }
            )
        }

        // SELECT & START Buttons
        val centerBtnW = 72.dp
        val selectX = screenW / 2f - centerBtnW - 8.dp
        val startX = screenW / 2f + 8.dp

        if (btnSelect.visible || isEditMode) {
            PlacedPillButton(
                config = btnSelect,
                baseX = selectX,
                baseY = selectStartY,
                width = centerBtnW,
                height = 48.dp,
                alpha = if (btnSelect.visible) alpha else alpha * 0.35f,
                accentColor = btnSelect.colorHex?.let { Color(it) } ?: CosmicCard,
                isEditMode = isEditMode,
                isSelected = selectedButtonId == btnSelect.id,
                onSelect = { onSelectButton(btnSelect.id) },
                onDrag = { dx, dy -> onDragButton(btnSelect.id, dx, dy) },
                onPressChange = { onFireButton(btnSelect, it) }
            )
        }

        if (btnStart.visible || isEditMode) {
            PlacedPillButton(
                config = btnStart,
                baseX = startX,
                baseY = selectStartY,
                width = centerBtnW,
                height = 48.dp,
                alpha = if (btnStart.visible) alpha else alpha * 0.35f,
                accentColor = btnStart.colorHex?.let { Color(it) } ?: CosmicCard,
                isEditMode = isEditMode,
                isSelected = selectedButtonId == btnStart.id,
                onSelect = { onSelectButton(btnStart.id) },
                onDrag = { dx, dy -> onDragButton(btnStart.id, dx, dy) },
                onPressChange = { onFireButton(btnStart, it) }
            )
        }

        // Left D-Pad Diamond
        val dpadLeftX = sideMargin
        DPadCell(
            icon = Icons.Default.KeyboardArrowUp,
            contentDescription = "Up",
            x = dpadLeftX + step,
            y = clusterTopY,
            size = btnSize,
            alpha = alpha,
            enabled = !isEditMode,
            onPressChange = { onDispatchKey(KeyEvent.KEYCODE_DPAD_UP, "ArrowUp", "ArrowUp", it) }
        )
        DPadCell(
            icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
            contentDescription = "Left",
            x = dpadLeftX,
            y = clusterTopY + step,
            size = btnSize,
            alpha = alpha,
            enabled = !isEditMode,
            onPressChange = { onDispatchKey(KeyEvent.KEYCODE_DPAD_LEFT, "ArrowLeft", "ArrowLeft", it) }
        )
        DPadCell(
            icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = "Right",
            x = dpadLeftX + step * 2,
            y = clusterTopY + step,
            size = btnSize,
            alpha = alpha,
            enabled = !isEditMode,
            onPressChange = { onDispatchKey(KeyEvent.KEYCODE_DPAD_RIGHT, "ArrowRight", "ArrowRight", it) }
        )
        DPadCell(
            icon = Icons.Default.KeyboardArrowDown,
            contentDescription = "Down",
            x = dpadLeftX + step,
            y = clusterTopY + step * 2,
            size = btnSize,
            alpha = alpha,
            enabled = !isEditMode,
            onPressChange = { onDispatchKey(KeyEvent.KEYCODE_DPAD_DOWN, "ArrowDown", "ArrowDown", it) }
        )

        // Right ABXY Diamond
        val abxyLeftX = screenW - sideMargin - clusterExtent
        val shapeY = btnY.shape ?: layout.defaultShape
        val shapeX = btnX.shape ?: layout.defaultShape
        val shapeB = btnB.shape ?: layout.defaultShape
        val shapeA = btnA.shape ?: layout.defaultShape

        if (btnY.visible || isEditMode) {
            PlacedActionButton(
                config = btnY,
                baseX = abxyLeftX + step,
                baseY = clusterTopY,
                size = btnSize,
                alpha = if (btnY.visible) alpha else alpha * 0.35f,
                color = btnY.colorHex?.let { Color(it) } ?: AccentGold,
                textColor = CosmicBackground,
                shape = shapeForConfig(shapeY),
                isEditMode = isEditMode,
                isSelected = selectedButtonId == btnY.id,
                onSelect = { onSelectButton(btnY.id) },
                onDrag = { dx, dy -> onDragButton(btnY.id, dx, dy) },
                onPressChange = { onFireButton(btnY, it) }
            )
        }
        if (btnX.visible || isEditMode) {
            PlacedActionButton(
                config = btnX,
                baseX = abxyLeftX,
                baseY = clusterTopY + step,
                size = btnSize,
                alpha = if (btnX.visible) alpha else alpha * 0.35f,
                color = btnX.colorHex?.let { Color(it) } ?: AccentCyan,
                textColor = CosmicBackground,
                shape = shapeForConfig(shapeX),
                isEditMode = isEditMode,
                isSelected = selectedButtonId == btnX.id,
                onSelect = { onSelectButton(btnX.id) },
                onDrag = { dx, dy -> onDragButton(btnX.id, dx, dy) },
                onPressChange = { onFireButton(btnX, it) }
            )
        }
        if (btnB.visible || isEditMode) {
            PlacedActionButton(
                config = btnB,
                baseX = abxyLeftX + step * 2,
                baseY = clusterTopY + step,
                size = btnSize,
                alpha = if (btnB.visible) alpha else alpha * 0.35f,
                color = btnB.colorHex?.let { Color(it) } ?: AccentPink,
                textColor = Color.White,
                shape = shapeForConfig(shapeB),
                isEditMode = isEditMode,
                isSelected = selectedButtonId == btnB.id,
                onSelect = { onSelectButton(btnB.id) },
                onDrag = { dx, dy -> onDragButton(btnB.id, dx, dy) },
                onPressChange = { onFireButton(btnB, it) }
            )
        }
        if (btnA.visible || isEditMode) {
            PlacedActionButton(
                config = btnA,
                baseX = abxyLeftX + step,
                baseY = clusterTopY + step * 2,
                size = btnSize,
                alpha = if (btnA.visible) alpha else alpha * 0.35f,
                color = btnA.colorHex?.let { Color(it) } ?: PrimaryPurple,
                textColor = Color.White,
                shape = shapeForConfig(shapeA),
                isEditMode = isEditMode,
                isSelected = selectedButtonId == btnA.id,
                onSelect = { onSelectButton(btnA.id) },
                onDrag = { dx, dy -> onDragButton(btnA.id, dx, dy) },
                onPressChange = { onFireButton(btnA, it) }
            )
        }
    }
}

@Composable
private fun PcControlsLayer(
    layout: GameControlLayout,
    btnSize: Dp,
    screenW: Dp,
    screenH: Dp,
    isLandscape: Boolean,
    isEditMode: Boolean,
    selectedButtonId: String?,
    onSelectButton: (String) -> Unit,
    onDragButton: (String, Float, Float) -> Unit,
    onFireButton: (TouchControlConfig, Boolean) -> Unit,
    onDispatchKey: (Int, String, String, Boolean) -> Unit,
    onMouseLookDelta: (dx: Float, dy: Float) -> Unit
) {
    val alpha = layout.globalAlpha
    val btnMap = layout.buttons.associateBy { it.id }
    val btnJump = btnMap["pc_jump"] ?: TouchControlConfig("pc_jump", "قفز", KeyEvent.KEYCODE_SPACE, " ", "Space")
    val btnFire = btnMap["pc_fire"] ?: TouchControlConfig("pc_fire", "إطلاق", KeyEvent.KEYCODE_BUTTON_R1, "MOUSE_LEFT", "MouseLeft")
    val btnAim = btnMap["pc_aim"] ?: TouchControlConfig("pc_aim", "تصويب", KeyEvent.KEYCODE_BUTTON_L1, "MOUSE_RIGHT", "MouseRight")
    val btnReload = btnMap["pc_reload"] ?: TouchControlConfig("pc_reload", "تلقيم", KeyEvent.KEYCODE_R, "r", "KeyR")
    val btnCrouch = btnMap["pc_crouch"] ?: TouchControlConfig("pc_crouch", "انحناء", KeyEvent.KEYCODE_CTRL_LEFT, "Control", "ControlLeft")
    val btnSwitch = btnMap["pc_switch"] ?: TouchControlConfig("pc_switch", "سلاح", KeyEvent.KEYCODE_1, "1", "Digit1")

    Box(modifier = Modifier.fillMaxSize()) {
        // Right half camera look touchpad
        if (!isEditMode) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxWidth(0.5f)
                    .fillMaxHeight(0.75f)
                    .pointerInput(layout.aimSensitivity) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            onMouseLookDelta(dragAmount.x * 1.25f, dragAmount.y * 1.25f)
                        }
                    }
            )
        }

        // Left Analog Joystick for WASD movement (scalable with layout.joystickScale & moveSensitivity)
        val stickSize = ((if (isLandscape) 126.dp else 116.dp) * layout.joystickScale).coerceIn(88.dp, 168.dp)
        VirtualWasdJoystick(
            size = stickSize,
            alpha = alpha,
            sensitivity = layout.moveSensitivity,
            onUpdateKeys = { w, a, s, d ->
                onDispatchKey(KeyEvent.KEYCODE_W, "w", "KeyW", w)
                onDispatchKey(KeyEvent.KEYCODE_A, "a", "KeyA", a)
                onDispatchKey(KeyEvent.KEYCODE_S, "s", "KeyS", s)
                onDispatchKey(KeyEvent.KEYCODE_D, "d", "KeyD", d)
            },
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 20.dp, bottom = 24.dp)
        )

        val rightEdge = screenW - 16.dp
        val bottomY = screenH - 20.dp - btnSize
        val step = btnSize + (14.dp * layout.buttonSpacing).coerceIn(10.dp, 26.dp)

        data class PcSlot(val cfg: TouchControlConfig, val bx: Dp, val by: Dp, val col: Color, val tc: Color)
        val slots = listOf(
            PcSlot(btnFire, rightEdge - btnSize, bottomY, AccentPink, Color.White),
            PcSlot(btnJump, rightEdge - btnSize - step, bottomY, AccentCyan, CosmicBackground),
            PcSlot(btnAim, rightEdge - btnSize, bottomY - step, AccentGold, CosmicBackground),
            PcSlot(btnReload, rightEdge - btnSize - step, bottomY - step, PrimaryPurple, Color.White),
            PcSlot(btnCrouch, rightEdge - btnSize - step * 2, bottomY, AccentOrange, CosmicBackground),
            PcSlot(btnSwitch, rightEdge - btnSize - step * 2, bottomY - step, AccentGreen, CosmicBackground)
        )

        slots.forEach { slot ->
            if (slot.cfg.visible || isEditMode) {
                PlacedActionButton(
                    config = slot.cfg,
                    baseX = slot.bx,
                    baseY = slot.by,
                    size = (btnSize * slot.cfg.scale).coerceIn(48.dp, 80.dp),
                    alpha = if (slot.cfg.visible) alpha else alpha * 0.35f,
                    color = slot.cfg.colorHex?.let { Color(it) } ?: slot.col,
                    textColor = slot.tc,
                    shape = shapeForConfig(slot.cfg.shape ?: layout.defaultShape),
                    isEditMode = isEditMode,
                    isSelected = selectedButtonId == slot.cfg.id,
                    onSelect = { onSelectButton(slot.cfg.id) },
                    onDrag = { dx, dy -> onDragButton(slot.cfg.id, dx, dy) },
                    onPressChange = { onFireButton(slot.cfg, it) }
                )
            }
        }
    }
}

@Composable
private fun VirtualWasdJoystick(
    size: Dp,
    alpha: Float,
    sensitivity: Float,
    onUpdateKeys: (w: Boolean, a: Boolean, s: Boolean, d: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val radiusPx = with(density) { (size / 2f).toPx() }
    val maxThumbTravel = radiusPx * 0.6f
    var knobX by remember { mutableFloatStateOf(0f) }
    var knobY by remember { mutableFloatStateOf(0f) }
    var activeState by remember { mutableStateOf(listOf(false, false, false, false)) }

    fun emitDirection(x: Float, y: Float) {
        val threshold = (maxThumbTravel * 0.38f / sensitivity.coerceIn(0.6f, 2f)).coerceIn(8f, maxThumbTravel * 0.7f)
        val w = y < -threshold
        val s = y > threshold
        val a = x < -threshold
        val d = x > threshold
        val next = listOf(w, a, s, d)
        if (next != activeState) {
            activeState = next
            onUpdateKeys(w, a, s, d)
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .alpha(alpha)
            .clip(CircleShape)
            .background(CosmicBackground.copy(alpha = 0.55f))
            .border(2.dp, AccentCyan.copy(alpha = 0.65f), CircleShape)
            .pointerInput(sensitivity) {
                detectDragGestures(
                    onDragEnd = {
                        knobX = 0f
                        knobY = 0f
                        emitDirection(0f, 0f)
                    },
                    onDragCancel = {
                        knobX = 0f
                        knobY = 0f
                        emitDirection(0f, 0f)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val nx = knobX + dragAmount.x
                        val ny = knobY + dragAmount.y
                        val dist = hypot(nx, ny)
                        if (dist > maxThumbTravel && dist > 0f) {
                            knobX = nx * (maxThumbTravel / dist)
                            knobY = ny * (maxThumbTravel / dist)
                        } else {
                            knobX = nx
                            knobY = ny
                        }
                        emitDirection(knobX, knobY)
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "WASD",
            color = Color.White.copy(alpha = 0.35f),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
        Box(
            modifier = Modifier
                .offset { IntOffset(knobX.roundToInt(), knobY.roundToInt()) }
                .size(48.dp)
                .clip(CircleShape)
                .background(PrimaryPurple)
                .border(2.dp, Color.White, CircleShape)
        )
    }
}

@Composable
private fun DPadCell(
    icon: ImageVector,
    contentDescription: String,
    x: Dp,
    y: Dp,
    size: Dp,
    alpha: Float,
    enabled: Boolean,
    onPressChange: (Boolean) -> Unit
) {
    var pressed by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .offset(x = x, y = y)
            .size(size)
            .alpha(alpha)
            .clip(RoundedCornerShape(16.dp))
            .background(if (pressed) AccentCyan else CosmicCard.copy(alpha = 0.85f))
            .border(1.5.dp, Color.White.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    onPressChange(true)
                    waitForUpOrCancellation()
                    pressed = false
                    onPressChange(false)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (pressed) CosmicBackground else Color.White,
            modifier = Modifier.size(28.dp)
        )
    }
}

@Composable
private fun PlacedActionButton(
    config: TouchControlConfig,
    baseX: Dp,
    baseY: Dp,
    size: Dp,
    alpha: Float,
    color: Color,
    textColor: Color,
    shape: Shape,
    isEditMode: Boolean,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onDrag: (Float, Float) -> Unit,
    onPressChange: (Boolean) -> Unit
) {
    var pressed by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .offset(x = baseX + config.offsetX.dp, y = baseY + config.offsetY.dp)
            .size(size)
            .alpha(alpha)
            .clip(shape)
            .background(if (pressed) color else color.copy(alpha = 0.88f))
            .border(
                width = if (isSelected) 2.5.dp else 1.5.dp,
                color = if (isSelected) Color.White else Color.White.copy(alpha = 0.45f),
                shape = shape
            )
            .pointerInput(isEditMode, config.id) {
                if (isEditMode) {
                    detectDragGestures(
                        onDragStart = { onSelect() },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            onDrag(dragAmount.x, dragAmount.y)
                        }
                    )
                } else {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        pressed = true
                        onPressChange(true)
                        waitForUpOrCancellation()
                        pressed = false
                        onPressChange(false)
                    }
                }
            }
            .let { if (isEditMode) it.clickable { onSelect() } else it },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = config.label,
            color = textColor,
            fontWeight = FontWeight.ExtraBold,
            fontSize = if (config.label.length > 2) 11.sp else 16.sp,
            maxLines = 1
        )
    }
}

@Composable
private fun PlacedPillButton(
    config: TouchControlConfig,
    baseX: Dp,
    baseY: Dp,
    width: Dp,
    height: Dp,
    alpha: Float,
    accentColor: Color,
    isEditMode: Boolean,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onDrag: (Float, Float) -> Unit,
    onPressChange: (Boolean) -> Unit
) {
    var pressed by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .offset(x = baseX + config.offsetX.dp, y = baseY + config.offsetY.dp)
            .size(width = width, height = height)
            .alpha(alpha)
            .clip(RoundedCornerShape(18.dp))
            .background(if (pressed) AccentCyan else accentColor.copy(alpha = 0.9f))
            .border(
                width = if (isSelected) 2.5.dp else 1.5.dp,
                color = if (isSelected) Color.White else Color.White.copy(alpha = 0.35f),
                shape = RoundedCornerShape(18.dp)
            )
            .pointerInput(isEditMode, config.id) {
                if (isEditMode) {
                    detectDragGestures(
                        onDragStart = { onSelect() },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            onDrag(dragAmount.x, dragAmount.y)
                        }
                    )
                } else {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        pressed = true
                        onPressChange(true)
                        waitForUpOrCancellation()
                        pressed = false
                        onPressChange(false)
                    }
                }
            }
            .let { if (isEditMode) it.clickable { onSelect() } else it },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = config.label,
            color = if (pressed) CosmicBackground else Color.White,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 12.sp
        )
    }
}

@Composable
private fun ControlLayoutEditorBar(
    isArabic: Boolean,
    layout: GameControlLayout,
    selectedButton: TouchControlConfig?,
    onSelectPreset: (LayoutPreset) -> Unit,
    onUpdateLayout: (GameControlLayout) -> Unit,
    onUpdateSelectedButton: ((TouchControlConfig) -> TouchControlConfig) -> Unit,
    onReset: () -> Unit,
    onSaveDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    var remapMenuOpen by remember { mutableStateOf(false) }
    val colorOptions = listOf(0xFF7C5CFF, 0xFF22D3EE, 0xFFFF5C8A, 0xFFFFC53D, 0xFF34D399, 0xFFFF8C42)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("control_layout_editor_bar"),
        shape = RoundedCornerShape(20.dp),
        color = CosmicBackground.copy(alpha = 0.95f),
        shadowElevation = 8.dp
    ) {
        Column(
            modifier = Modifier
                .padding(12.dp)
                .heightIn(max = 260.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.Tune, contentDescription = null, tint = AccentCyan, modifier = Modifier.size(18.dp))
                    Text(
                        text = if (layout.isLayoutLocked) {
                            if (isArabic) "التخطيط مقفل" else "Layout Locked"
                        } else {
                            if (isArabic) "محرر التحكم (اسحب أي زر)" else "Control Editor (Drag buttons)"
                        },
                        color = Color.White,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { onUpdateLayout(layout.copy(isLayoutLocked = !layout.isLayoutLocked)) },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = if (layout.isLayoutLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                            contentDescription = "Lock Layout",
                            tint = if (layout.isLayoutLocked) AccentGold else Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    TextButton(onClick = onReset) {
                        Icon(Icons.Default.RestartAlt, contentDescription = null, tint = AccentGold, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(if (isArabic) "افتراضي" else "Reset", color = AccentGold)
                    }
                    TextButton(onClick = onSaveDone) {
                        Icon(Icons.Default.Check, contentDescription = null, tint = AccentCyan, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(if (isArabic) "حفظ" else "Save", color = AccentCyan)
                    }
                }
            }

            // 6 Presets strip
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                LayoutPreset.entries.forEach { preset ->
                    FilterChip(
                        selected = layout.preset == preset,
                        onClick = { onSelectPreset(preset) },
                        label = {
                            Text(
                                text = if (isArabic) preset.arabicLabel else preset.englishLabel,
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PrimaryPurple,
                            selectedLabelColor = Color.White,
                            containerColor = CosmicCard
                        )
                    )
                }
            }

            // Size & Alpha Sliders
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(if (isArabic) "حجم" else "Size", color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(38.dp))
                Slider(
                    value = layout.globalScale,
                    onValueChange = { onUpdateLayout(layout.copy(globalScale = it)) },
                    valueRange = 0.85f..1.40f,
                    modifier = Modifier.weight(1f),
                    colors = SliderDefaults.colors(thumbColor = AccentCyan, activeTrackColor = PrimaryPurple)
                )
                Text(if (isArabic) "شفافية" else "Alpha", color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(44.dp))
                Slider(
                    value = layout.globalAlpha,
                    onValueChange = { onUpdateLayout(layout.copy(globalAlpha = it)) },
                    valueRange = 0.30f..1.0f,
                    modifier = Modifier.weight(1f),
                    colors = SliderDefaults.colors(thumbColor = AccentGold, activeTrackColor = PrimaryPurple)
                )
            }

            // Spacing & Joystick Size Sliders
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(if (isArabic) "تباعد" else "Gap", color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(38.dp))
                Slider(
                    value = layout.buttonSpacing,
                    onValueChange = { onUpdateLayout(layout.copy(buttonSpacing = it)) },
                    valueRange = 0.6f..2.2f,
                    modifier = Modifier.weight(1f),
                    colors = SliderDefaults.colors(thumbColor = AccentGreen, activeTrackColor = PrimaryPurple)
                )
                Text(if (isArabic) "العصا" else "Stick", color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(44.dp))
                Slider(
                    value = layout.joystickScale,
                    onValueChange = { onUpdateLayout(layout.copy(joystickScale = it)) },
                    valueRange = 0.75f..1.45f,
                    modifier = Modifier.weight(1f),
                    colors = SliderDefaults.colors(thumbColor = AccentPink, activeTrackColor = PrimaryPurple)
                )
            }

            // Sensitivity Sliders & Default Shape
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(if (isArabic) "حركة" else "Move", color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(38.dp))
                Slider(
                    value = layout.moveSensitivity,
                    onValueChange = { onUpdateLayout(layout.copy(moveSensitivity = it)) },
                    valueRange = 0.5f..2.2f,
                    modifier = Modifier.weight(1f)
                )
                Text(if (isArabic) "تصويب" else "Aim", color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(44.dp))
                Slider(
                    value = layout.aimSensitivity,
                    onValueChange = { onUpdateLayout(layout.copy(aimSensitivity = it)) },
                    valueRange = 0.5f..2.5f,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(if (isArabic) "الشكل:" else "Shape:", color = AccentCyan, style = MaterialTheme.typography.labelSmall)
                ButtonShape.entries.forEach { sh ->
                    FilterChip(
                        selected = (selectedButton?.shape ?: layout.defaultShape) == sh,
                        onClick = {
                            if (selectedButton != null) {
                                onUpdateSelectedButton { it.copy(shape = sh) }
                            } else {
                                onUpdateLayout(layout.copy(defaultShape = sh))
                            }
                        },
                        label = { Text(if (isArabic) sh.arabicLabel else sh.englishLabel, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            if (selectedButton != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${selectedButton.label} ← (${selectedButton.jsCode})",
                        color = AccentGold,
                        style = MaterialTheme.typography.labelMedium
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        colorOptions.forEach { hex ->
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .border(
                                        width = if (selectedButton.colorHex == hex) 2.dp else 0.dp,
                                        color = Color.White,
                                        shape = CircleShape
                                    )
                                    .clickable {
                                        onUpdateSelectedButton { it.copy(colorHex = hex) }
                                    }
                            )
                        }
                        IconButton(
                            onClick = { onUpdateSelectedButton { it.copy(visible = !it.visible) } },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = if (selectedButton.visible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                contentDescription = "Toggle visibility",
                                tint = if (selectedButton.visible) AccentCyan else AccentPink,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Box {
                            TextButton(onClick = { remapMenuOpen = true }) {
                                Text(if (isArabic) "تغيير" else "Remap", color = AccentCyan)
                            }
                            DropdownMenu(
                                expanded = remapMenuOpen,
                                onDismissRequest = { remapMenuOpen = false }
                            ) {
                                availableKeyRemapOptions.forEach { opt ->
                                    DropdownMenuItem(
                                        text = { Text(opt.label) },
                                        onClick = {
                                            remapMenuOpen = false
                                            onUpdateSelectedButton {
                                                it.copy(
                                                    androidKeyCode = opt.androidKeyCode,
                                                    jsKey = opt.jsKey,
                                                    jsCode = opt.jsCode
                                                )
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
