package com.example.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.DevicesOther
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Mouse
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SettingsBluetooth
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ExternalInputDeviceInfo
import com.example.data.model.HardwareDeviceType
import com.example.data.model.TransportType
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentGold
import com.example.ui.theme.AccentGreen
import com.example.ui.theme.CosmicBackground
import com.example.ui.theme.PrimaryPurple

@Composable
fun ConnectedDevicesScreen(
    isArabic: Boolean,
    connectedDevices: List<ExternalInputDeviceInfo>,
    disconnectAlertEnabled: Boolean,
    onToggleDisconnectAlert: (Boolean) -> Unit,
    onRefreshDevices: () -> Unit,
    onTestDeviceType: (HardwareDeviceType) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 780.dp)
            .testTag("connected_devices_screen"),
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
                            text = "CONNECTED DEVICES",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = AccentGreen
                        )
                        Text(
                            text = if (isArabic) "مدير وحدات التحكم والكيبورد والماوس" else "External Bluetooth & USB Input Devices",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onRefreshDevices) {
                    Icon(Icons.Default.Refresh, contentDescription = "Scan", tint = AccentCyan)
                }
            }
        }

        // Summary chips
        item {
            val padCount = connectedDevices.count { it.deviceType == HardwareDeviceType.GAMEPAD }
            val kbCount = connectedDevices.count { it.deviceType == HardwareDeviceType.KEYBOARD }
            val mouseCount = connectedDevices.count { it.deviceType == HardwareDeviceType.MOUSE }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DeviceSummaryTile(
                    icon = Icons.Default.Gamepad,
                    label = if (isArabic) "يد تحكم" else "Gamepad",
                    count = padCount,
                    tint = AccentGreen,
                    modifier = Modifier.weight(1f)
                )
                DeviceSummaryTile(
                    icon = Icons.Default.Keyboard,
                    label = if (isArabic) "كيبورد" else "Keyboard",
                    count = kbCount,
                    tint = AccentCyan,
                    modifier = Modifier.weight(1f)
                )
                DeviceSummaryTile(
                    icon = Icons.Default.Mouse,
                    label = if (isArabic) "ماوس" else "Mouse",
                    count = mouseCount,
                    tint = PrimaryPurple,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Disconnect Alert Toggle
        item {
            Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isArabic) "التنبيه عند فصل جهاز أثناء اللعب" else "In-Game Disconnect Alert",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = if (isArabic) "إظهار تنبيه وإعادة الاتصال دون إغلاق اللعبة" else "Notify and reconnect cleanly without closing the game",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = disconnectAlertEnabled, onCheckedChange = onToggleDisconnectAlert)
                }
            }
        }

        if (connectedDevices.isEmpty()) {
            item {
                Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.DevicesOther, contentDescription = null, tint = AccentGold, modifier = Modifier.size(36.dp))
                        Text(
                            text = if (isArabic) "لا توجد أجهزة خارجية متصلة حالياً" else "No external devices currently connected",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isArabic) {
                                "اربط يد التحكم أو الكيبورد أو الماوس عبر إعدادات البلوتوث في Android أو منفذ USB OTG."
                            } else {
                                "Pair a Bluetooth controller, keyboard, or mouse in Android Settings or plug in via USB OTG."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(connectedDevices, key = { it.id }) { dev ->
                val icon = when (dev.deviceType) {
                    HardwareDeviceType.GAMEPAD -> Icons.Default.Gamepad
                    HardwareDeviceType.KEYBOARD -> Icons.Default.Keyboard
                    HardwareDeviceType.MOUSE -> Icons.Default.Mouse
                }
                Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(dev.deviceType.accent.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(icon, contentDescription = null, tint = dev.deviceType.accent)
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(dev.name, fontWeight = FontWeight.Bold)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(
                                    imageVector = if (dev.transport == TransportType.USB) Icons.Default.Usb else Icons.Default.Bluetooth,
                                    contentDescription = null,
                                    tint = AccentCyan,
                                    modifier = Modifier.size(14.dp)
                                )
                                val bat = dev.batteryPercent?.let { " • 🔋$it%" } ?: ""
                                Text(
                                    text = "${if (isArabic) dev.deviceType.arabicLabel else dev.deviceType.englishLabel} • ${if (isArabic) dev.transport.arabicLabel else dev.transport.englishLabel}$bat",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AccentCyan
                                )
                            }
                            Text(
                                text = if (isArabic) "الحالة: متصل وجاهز ✓" else "Status: Connected & Ready ✓",
                                style = MaterialTheme.typography.labelSmall,
                                color = AccentGreen
                            )
                        }
                        Button(
                            onClick = { onTestDeviceType(dev.deviceType) },
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(if (isArabic) "اختبار" else "Test")
                        }
                    }
                }
            }
        }

        // Android Pairing Guide & Bluetooth Settings Launch
        item {
            Surface(shape = RoundedCornerShape(20.dp), color = CosmicBackground) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (isArabic) "تعليمات ربط الأجهزة الخارجية" else "Hardware Pairing Guide",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = AccentGold
                    )
                    Text(
                        text = if (isArabic) {
                            "1. البلوتوث: فعّل وضع الاقتران في يد التحكم (Xbox / PS / Android) أو الكيبورد/الماوس ثم افتح إعدادات البلوتوث.\n2. USB: استخدم محول OTG لتوصيل اليد أو الماوس أو الكيبورد مباشرة.\n3. بمجرد التوصيل، يكتشف التطبيق الجهاز تلقائياً دون أي صلاحيات إضافية."
                        } else {
                            "1. Bluetooth: Put your Gamepad (Xbox/PS/Android), Keyboard, or Mouse in pairing mode and pair in Android Bluetooth Settings.\n2. USB: Connect via USB OTG adapter for instant zero-latency detection.\n3. Devices appear automatically once connected."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.SettingsBluetooth, contentDescription = null, tint = AccentCyan)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isArabic) "فتح إعدادات Bluetooth في Android" else "Open Android Bluetooth Settings", color = AccentCyan)
                    }
                }
            }
        }
    }
}

@Composable
private fun DeviceSummaryTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    count: Int,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = tint)
            Text(count.toString(), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold), color = tint)
            Text(label, style = MaterialTheme.typography.labelSmall)
        }
    }
}
