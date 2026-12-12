package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.filled.FilterCenterFocus
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.GameSite
import com.example.data.model.GamingModeConfig
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentGreen
import com.example.ui.theme.CosmicBackground
import com.example.ui.theme.PrimaryPurple
import com.example.ui.viewmodel.GameVerseViewModel

@Composable
fun GamingModeScreen(
    isArabic: Boolean,
    globalGamingMode: GamingModeConfig,
    sites: List<GameSite>,
    viewModel: GameVerseViewModel,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    var selectedGameId by remember { mutableStateOf("global_default") }
    var config by remember { mutableStateOf(globalGamingMode) }
    var statusText by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(selectedGameId, globalGamingMode) {
        config = if (selectedGameId == "global_default") {
            globalGamingMode
        } else {
            val ov = viewModel.loadSiteOverride(selectedGameId)
            ov.gamingMode ?: GamingModeConfig(
                hideToolbar = ov.toolbarLocked,
                hideMenusAndBadges = ov.immersiveCleanMode,
                hideTouchControls = ov.showVirtualControls == false
            )
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 780.dp)
            .testTag("gaming_mode_screen"),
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
                            text = "GAMING MODE",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = AccentGreen
                        )
                        Text(
                            text = if (isArabic) "وضع اللعب النظيف الاحترافي لكل لعبة" else "Pro Clean Gaming Mode & Per-Game Rules",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Button(
                    onClick = {
                        if (selectedGameId == "global_default") {
                            viewModel.saveGlobalGamingMode(config)
                        } else {
                            viewModel.saveProfileAndGamingModeForGame(selectedGameId, config)
                        }
                        statusText = if (isArabic) "تم حفظ إعدادات وضع اللعب ✓" else "Gaming mode saved ✓"
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentGreen, contentColor = CosmicBackground)
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (isArabic) "حفظ" else "Save", fontWeight = FontWeight.Bold)
                }
            }
        }

        item {
            var menuOpen by remember { mutableStateOf(false) }
            val title = if (selectedGameId == "global_default") {
                if (isArabic) "الوضع الافتراضي العام" else "Global Default"
            } else sites.firstOrNull { it.id == selectedGameId }?.name ?: selectedGameId

            Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.FilterCenterFocus, contentDescription = null, tint = AccentGreen)
                        Text(if (isArabic) "نطاق التطبيق:" else "Scope:", fontWeight = FontWeight.Bold)
                    }
                    Box {
                        FilterChip(
                            selected = true,
                            onClick = { menuOpen = true },
                            label = { Text(title) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = PrimaryPurple, selectedLabelColor = Color.White)
                        )
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            DropdownMenuItem(
                                text = { Text(if (isArabic) "الوضع الافتراضي العام" else "Global Default") },
                                onClick = { selectedGameId = "global_default"; menuOpen = false }
                            )
                            sites.take(20).forEach { site ->
                                DropdownMenuItem(
                                    text = { Text(site.name) },
                                    onClick = { selectedGameId = site.id; menuOpen = false }
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    GamingModeSwitch(
                        title = if (isArabic) "إخفاء شريط الأدوات العلوي وقفل ظهوره" else "Hide & Lock Top Toolbar",
                        subtitle = if (isArabic) "إبقاء زر قفل عائم صغير فقط لإظهاره" else "Keeps only a tiny floating unlock icon",
                        checked = config.hideToolbar,
                        onCheckedChange = { config = config.copy(hideToolbar = it) }
                    )
                    GamingModeSwitch(
                        title = if (isArabic) "إخفاء القوائم والشارات (FPS / الإشعارات)" else "Hide Menus & Overlay Badges",
                        subtitle = if (isArabic) "عرض شاشة اللعبة بدون أي تشتيت" else "Pure distraction-free game viewport",
                        checked = config.hideMenusAndBadges,
                        onCheckedChange = { config = config.copy(hideMenusAndBadges = it) }
                    )
                    GamingModeSwitch(
                        title = if (isArabic) "قفل تخطيط الكنترول لمنع تحريكه" else "Lock Control Layout",
                        subtitle = if (isArabic) "منع سحب أو تعديل أزرار اللمس أثناء اللعب" else "Prevent accidental layout dragging",
                        checked = config.lockControlLayout,
                        onCheckedChange = { config = config.copy(lockControlLayout = it) }
                    )
                    GamingModeSwitch(
                        title = if (isArabic) "إخفاء أزرار اللمس الافتراضية" else "Hide Touch Controls",
                        subtitle = if (isArabic) "اللعب بدون لوحة لمس (مناسب للألعاب المدمجة مثل IGI 1)" else "Hide virtual touch buttons cleanly",
                        checked = config.hideTouchControls,
                        onCheckedChange = { config = config.copy(hideTouchControls = it) }
                    )
                    GamingModeSwitch(
                        title = if (isArabic) "تشغيل وضع ملء الشاشة التلقائي" else "Auto Fullscreen Mode",
                        subtitle = if (isArabic) "إخفاء أشرطة النظام أثناء تشغيل اللعبة" else "Hide system status and nav bars",
                        checked = config.fullscreenEnabled,
                        onCheckedChange = { config = config.copy(fullscreenEnabled = it) }
                    )
                    GamingModeSwitch(
                        title = if (isArabic) "منع اللمسات غير المقصودة على الحواف" else "Block Accidental Edge Popups",
                        subtitle = if (isArabic) "تجاهل اللمسات العلوية ومنع انبثاق القوائم" else "Prevent accidental HUD triggers",
                        checked = config.preventAccidentalTouches,
                        onCheckedChange = { config = config.copy(preventAccidentalTouches = it) }
                    )
                    GamingModeSwitch(
                        title = if (isArabic) "استخدام Gamepad دون ظهور أدوات اللمس" else "Gamepad Without Touch Overlay",
                        subtitle = if (isArabic) "إخفاء أزرار اللمس تلقائياً عند وجود يد تحكم" else "Use hardware controller with clean screen",
                        checked = config.gamepadWithoutTouch,
                        onCheckedChange = { config = config.copy(gamepadWithoutTouch = it) }
                    )
                }
            }
        }

        // Shortcut selector
        item {
            val shortcuts = listOf("Alt+H", "F9", "F10", "Alt+L")
            Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (isArabic) "اختصار الكيبورد لإظهار/إخفاء الواجهة" else "Keyboard Shortcut to Toggle UI",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = AccentCyan
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        shortcuts.forEach { sc ->
                            FilterChip(
                                selected = config.hudToggleShortcut == sc,
                                onClick = { config = config.copy(hudToggleShortcut = sc) },
                                label = { Text(sc) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AccentGreen,
                                    selectedLabelColor = CosmicBackground
                                )
                            )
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

@Composable
private fun GamingModeSwitch(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
