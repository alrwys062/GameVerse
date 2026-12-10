package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.ScreenLockRotation
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AppSettings
import com.example.ui.components.ParentalPinDialog
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentGold
import com.example.ui.theme.AccentPink
import com.example.ui.theme.PrimaryPurple

@Composable
fun SettingsScreen(
    settings: AppSettings,
    cacheSizeBytes: Long,
    statusBanner: String?,
    onRefreshCacheSize: () -> Unit,
    onToggleDarkMode: (Boolean) -> Unit,
    onToggleArabicRtl: (Boolean) -> Unit,
    onToggleKeepScreenOn: (Boolean) -> Unit,
    onToggleAutoRotate: (Boolean) -> Unit,
    onToggleBlockPopups: (Boolean) -> Unit,
    onToggleDefaultDesktopMode: (Boolean) -> Unit,
    onEnableParentalLock: (String) -> Unit,
    onDisableParentalLock: () -> Unit,
    onVerifyPin: (String) -> Boolean,
    onClearCache: () -> Unit,
    onResetDefaultSites: () -> Unit,
    onDismissStatusBanner: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isArabic = settings.isArabicRtl
    var showSetPinDialog by remember { mutableStateOf(false) }
    var showVerifyToDisablePin by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        onRefreshCacheSize()
    }

    val formattedCacheSize = remember(cacheSizeBytes) {
        val mb = cacheSizeBytes / (1024.0 * 1024.0)
        String.format("%.2f MB", mb)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 760.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = if (isArabic) "الإعدادات" else "Settings",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        if (statusBanner != null) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = AccentCyan.copy(alpha = 0.2f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = statusBanner, modifier = Modifier.weight(1f))
                        TextButton(onClick = onDismissStatusBanner) {
                            Text(if (isArabic) "إغلاق" else "Close", color = AccentCyan)
                        }
                    }
                }
            }
        }

        // Appearance & Language
        item {
            SectionTitle(if (isArabic) "المظهر واللغة" else "Appearance & Language")
        }
        item {
            SettingToggleCard(
                icon = Icons.Default.DarkMode,
                iconTint = PrimaryPurple,
                title = if (isArabic) "الوضع الداكن" else "Dark Mode",
                subtitle = if (isArabic) "المظهر الكوني الداكن المريح للعين" else "Cosmic dark gaming theme",
                checked = settings.darkMode,
                onCheckedChange = onToggleDarkMode,
                testTag = "setting_dark_mode"
            )
        }
        item {
            SettingToggleCard(
                icon = Icons.Default.Translate,
                iconTint = AccentCyan,
                title = if (isArabic) "واجهة عربية (RTL)" else "Arabic RTL Interface",
                subtitle = if (isArabic) "التبديل بين العربية (من اليمين لليسار) والإنجليزية" else "Switch between Arabic RTL and English LTR",
                checked = settings.isArabicRtl,
                onCheckedChange = onToggleArabicRtl,
                testTag = "setting_arabic_rtl"
            )
        }

        // Parental Lock
        item {
            SectionTitle(if (isArabic) "الحماية والأمان" else "Safety & Parental Control")
        }
        item {
            SettingToggleCard(
                icon = Icons.Default.Lock,
                iconTint = AccentPink,
                title = if (isArabic) "قفل الأطفال برمز سري" else "Parental Lock (PIN)",
                subtitle = if (settings.parentalLockEnabled) {
                    if (isArabic) "مفعّل — يطلب الرمز قبل فتح المواقع" else "Enabled — PIN required for online sites"
                } else {
                    if (isArabic) "غير مفعّل" else "Disabled"
                },
                checked = settings.parentalLockEnabled,
                onCheckedChange = { enable ->
                    if (enable) {
                        showSetPinDialog = true
                    } else {
                        showVerifyToDisablePin = true
                    }
                },
                testTag = "setting_parental_lock"
            )
        }

        // Player Preferences
        item {
            SectionTitle(if (isArabic) "إعدادات مشغل الألعاب" else "Game Player Settings")
        }
        item {
            SettingToggleCard(
                icon = Icons.Default.WbSunny,
                iconTint = AccentGold,
                title = if (isArabic) "إبقاء الشاشة مضاءة" else "Keep Screen On",
                subtitle = if (isArabic) "منع انطفاء الشاشة أثناء اللعب" else "Prevent screen sleep while playing",
                checked = settings.keepScreenOn,
                onCheckedChange = onToggleKeepScreenOn
            )
        }
        item {
            SettingToggleCard(
                icon = Icons.Default.ScreenLockRotation,
                iconTint = AccentCyan,
                title = if (isArabic) "تدوير تلقائي في المشغل" else "Auto-Rotate in Player",
                subtitle = if (isArabic) "السماح باللعب بالوضع الأفقي أو العمودي تلقائياً" else "Allow landscape & portrait rotation in player",
                checked = settings.autoRotateInPlayer,
                onCheckedChange = onToggleAutoRotate
            )
        }
        item {
            SettingToggleCard(
                icon = Icons.Default.Shield,
                iconTint = PrimaryPurple,
                title = if (isArabic) "مانع النوافذ المنبثقة" else "Popup Blocker",
                subtitle = if (isArabic) "حظر النوافذ الإعلانية المنبثقة داخل المواقع" else "Block unwanted popup windows in WebView",
                checked = settings.blockPopups,
                onCheckedChange = onToggleBlockPopups
            )
        }
        item {
            SettingToggleCard(
                icon = Icons.Default.DesktopWindows,
                iconTint = AccentGold,
                title = if (isArabic) "وضع سطح المكتب افتراضياً" else "Default Desktop Mode",
                subtitle = if (isArabic) "طلب نسخة الكمبيوتر للمواقع السحابية والمتصفح" else "Use desktop User-Agent by default",
                checked = settings.defaultDesktopMode,
                onCheckedChange = onToggleDefaultDesktopMode
            )
        }

        // Storage & Cache
        item {
            SectionTitle(if (isArabic) "التخزين والمواقع" else "Storage & Data")
        }
        item {
            SettingActionCard(
                icon = Icons.Default.CleaningServices,
                iconTint = AccentCyan,
                title = if (isArabic) "مسح الكاش وبيانات التصفح" else "Clear Cache",
                subtitle = if (isArabic) "الحجم الحالي: $formattedCacheSize" else "Current size: $formattedCacheSize",
                actionLabel = if (isArabic) "مسح" else "Clear",
                onClick = onClearCache,
                testTag = "setting_clear_cache"
            )
        }
        item {
            SettingActionCard(
                icon = Icons.Default.Restore,
                iconTint = AccentGold,
                title = if (isArabic) "استعادة المواقع الافتراضية" else "Restore Default Sites",
                subtitle = if (isArabic) "إرجاع قائمة sites.json إلى الإعداد الافتراضي" else "Reset sites.json to built-in list",
                actionLabel = if (isArabic) "استعادة" else "Reset",
                onClick = onResetDefaultSites
            )
        }

        // About & Compliance
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(Icons.Default.Info, contentDescription = null, tint = AccentCyan)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "GameVerse v1.0",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = if (isArabic) {
                                "جميع البيانات محفوظة محلياً على جهازك دون تسجيل دخول. التطبيق لا يضمّن أي ألعاب أو ملفات BIOS محمية بحقوق النشر."
                            } else {
                                "All data is stored locally on your device without login. No copyrighted games or BIOS files are bundled."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    if (showSetPinDialog) {
        ParentalPinDialog(
            isSettingPin = true,
            isArabic = isArabic,
            onDismiss = { showSetPinDialog = false },
            onVerifyOrSave = { pin ->
                onEnableParentalLock(pin)
                showSetPinDialog = false
                true
            }
        )
    }

    if (showVerifyToDisablePin) {
        ParentalPinDialog(
            isSettingPin = false,
            isArabic = isArabic,
            onDismiss = { showVerifyToDisablePin = false },
            onVerifyOrSave = { pin ->
                val ok = onVerifyPin(pin)
                if (ok) {
                    onDisableParentalLock()
                    showVerifyToDisablePin = false
                }
                ok
            }
        )
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        color = AccentCyan,
        modifier = Modifier.padding(top = 4.dp)
    )
}

@Composable
private fun SettingToggleCard(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String = ""
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconTint.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(22.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = PrimaryPurple
                )
            )
        }
    }
}

@Composable
private fun SettingActionCard(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    actionLabel: String,
    onClick: () -> Unit,
    testTag: String = ""
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .let { if (testTag.isNotEmpty()) it.testTag(testTag) else it },
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconTint.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(22.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge,
                color = AccentCyan,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
        }
    }
}
