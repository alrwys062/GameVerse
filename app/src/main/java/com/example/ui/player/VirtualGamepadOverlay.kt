package com.example.ui.player

import android.view.KeyEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentGold
import com.example.ui.theme.AccentPink
import com.example.ui.theme.CosmicBackground
import com.example.ui.theme.PrimaryPurple
import kotlin.math.roundToInt

data class VirtualButtonSpec(
    val label: String,
    val androidKeyCode: Int,
    val jsKey: String,
    val jsCode: String,
    val color: Color
)

@Composable
fun VirtualGamepadOverlay(
    onDispatchKey: (androidKeyCode: Int, jsKey: String, jsCode: String, isDown: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val maxW = with(density) { maxWidth.toPx() }
        val maxH = with(density) { maxHeight.toPx() }

        var dpadOffsetX by remember { mutableFloatStateOf(24f) }
        var dpadOffsetY by remember { mutableFloatStateOf((maxH - 460f).coerceAtLeast(120f)) }

        var abxyOffsetX by remember { mutableFloatStateOf((maxW - 430f).coerceAtLeast(180f)) }
        var abxyOffsetY by remember { mutableFloatStateOf((maxH - 460f).coerceAtLeast(120f)) }

        var startOffsetX by remember { mutableFloatStateOf((maxW / 2f - 140f).coerceAtLeast(80f)) }
        var startOffsetY by remember { mutableFloatStateOf((maxH - 140f).coerceAtLeast(80f)) }

        // Draggable D-Pad Cluster
        Column(
            modifier = Modifier
                .offset { IntOffset(dpadOffsetX.roundToInt(), dpadOffsetY.roundToInt()) },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Drag handle
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(CosmicBackground.copy(alpha = 0.65f))
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            dpadOffsetX = (dpadOffsetX + dragAmount.x).coerceIn(0f, (maxW - 360f).coerceAtLeast(0f))
                            dpadOffsetY = (dpadOffsetY + dragAmount.y).coerceIn(0f, (maxH - 360f).coerceAtLeast(0f))
                        }
                    }
                    .padding(horizontal = 10.dp, vertical = 2.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.DragIndicator,
                    contentDescription = "Move D-Pad",
                    tint = Color.White.copy(alpha = 0.8f),
                    modifier = Modifier.size(16.dp)
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                DPadButton(
                    icon = Icons.Default.KeyboardArrowUp,
                    contentDescription = "Up",
                    onPressChange = { down ->
                        onDispatchKey(KeyEvent.KEYCODE_DPAD_UP, "ArrowUp", "ArrowUp", down)
                    }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(44.dp)) {
                    DPadButton(
                        icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Left",
                        onPressChange = { down ->
                            onDispatchKey(KeyEvent.KEYCODE_DPAD_LEFT, "ArrowLeft", "ArrowLeft", down)
                        }
                    )
                    DPadButton(
                        icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Right",
                        onPressChange = { down ->
                            onDispatchKey(KeyEvent.KEYCODE_DPAD_RIGHT, "ArrowRight", "ArrowRight", down)
                        }
                    )
                }
                DPadButton(
                    icon = Icons.Default.KeyboardArrowDown,
                    contentDescription = "Down",
                    onPressChange = { down ->
                        onDispatchKey(KeyEvent.KEYCODE_DPAD_DOWN, "ArrowDown", "ArrowDown", down)
                    }
                )
            }
        }

        // Draggable ABXY Cluster
        Column(
            modifier = Modifier
                .offset { IntOffset(abxyOffsetX.roundToInt(), abxyOffsetY.roundToInt()) },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(CosmicBackground.copy(alpha = 0.65f))
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            abxyOffsetX = (abxyOffsetX + dragAmount.x).coerceIn(0f, (maxW - 360f).coerceAtLeast(0f))
                            abxyOffsetY = (abxyOffsetY + dragAmount.y).coerceIn(0f, (maxH - 360f).coerceAtLeast(0f))
                        }
                    }
                    .padding(horizontal = 10.dp, vertical = 2.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.DragIndicator,
                    contentDescription = "Move Action Buttons",
                    tint = Color.White.copy(alpha = 0.8f),
                    modifier = Modifier.size(16.dp)
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ActionCircleButton(
                    spec = VirtualButtonSpec("Y", KeyEvent.KEYCODE_BUTTON_Y, "a", "KeyA", AccentGold),
                    onPressChange = { down -> onDispatchKey(KeyEvent.KEYCODE_BUTTON_Y, "a", "KeyA", down) }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(42.dp)) {
                    ActionCircleButton(
                        spec = VirtualButtonSpec("X", KeyEvent.KEYCODE_BUTTON_X, "s", "KeyS", AccentCyan),
                        onPressChange = { down -> onDispatchKey(KeyEvent.KEYCODE_BUTTON_X, "s", "KeyS", down) }
                    )
                    ActionCircleButton(
                        spec = VirtualButtonSpec("B", KeyEvent.KEYCODE_BUTTON_B, "x", "KeyX", AccentPink),
                        onPressChange = { down -> onDispatchKey(KeyEvent.KEYCODE_BUTTON_B, "x", "KeyX", down) }
                    )
                }
                ActionCircleButton(
                    spec = VirtualButtonSpec("A", KeyEvent.KEYCODE_BUTTON_A, "z", "KeyZ", PrimaryPurple),
                    onPressChange = { down -> onDispatchKey(KeyEvent.KEYCODE_BUTTON_A, "z", "KeyZ", down) }
                )
            }
        }

        // Draggable Start / Select Pill
        Row(
            modifier = Modifier
                .offset { IntOffset(startOffsetX.roundToInt(), startOffsetY.roundToInt()) }
                .clip(RoundedCornerShape(18.dp))
                .background(CosmicBackground.copy(alpha = 0.55f))
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        startOffsetX = (startOffsetX + dragAmount.x).coerceIn(0f, (maxW - 260f).coerceAtLeast(0f))
                        startOffsetY = (startOffsetY + dragAmount.y).coerceIn(0f, (maxH - 100f).coerceAtLeast(0f))
                    }
                }
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PillSystemButton(
                label = "SELECT",
                onPressChange = { down -> onDispatchKey(KeyEvent.KEYCODE_SHIFT_RIGHT, "Shift", "ShiftRight", down) }
            )
            PillSystemButton(
                label = "START",
                onPressChange = { down -> onDispatchKey(KeyEvent.KEYCODE_ENTER, "Enter", "Enter", down) }
            )
        }
    }
}

@Composable
private fun DPadButton(
    icon: ImageVector,
    contentDescription: String,
    onPressChange: (Boolean) -> Unit
) {
    var pressed by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (pressed) AccentCyan.copy(alpha = 0.85f) else CosmicBackground.copy(alpha = 0.55f))
            .border(1.5.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            .pointerInput(Unit) {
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
private fun ActionCircleButton(
    spec: VirtualButtonSpec,
    onPressChange: (Boolean) -> Unit
) {
    var pressed by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(if (pressed) spec.color else spec.color.copy(alpha = 0.55f))
            .border(1.5.dp, Color.White.copy(alpha = 0.6f), CircleShape)
            .pointerInput(spec.label) {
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
        Text(
            text = spec.label,
            color = Color.White,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 15.sp
        )
    }
}

@Composable
private fun PillSystemButton(
    label: String,
    onPressChange: (Boolean) -> Unit
) {
    var pressed by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (pressed) PrimaryPurple else Color.White.copy(alpha = 0.22f))
            .pointerInput(label) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    onPressChange(true)
                    waitForUpOrCancellation()
                    pressed = false
                    onPressChange(false)
                }
            }
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
