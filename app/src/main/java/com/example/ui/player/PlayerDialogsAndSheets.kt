package com.example.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddToHomeScreen
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.FilterCenterFocus
import androidx.compose.material.icons.filled.FindInPage
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tab
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.BookmarkEntity
import com.example.data.local.DownloadRecordEntity
import com.example.data.model.AspectRatioMode
import com.example.data.model.ControlMode
import com.example.data.model.SiteOverrideSettings
import com.example.data.model.VideoFilterMode
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentGold
import com.example.ui.theme.AccentGreen
import com.example.ui.theme.AccentOrange
import com.example.ui.theme.AccentPink
import com.example.ui.theme.CosmicBackground
import com.example.ui.theme.CosmicCard
import com.example.ui.theme.PrimaryPurple
import com.example.ui.viewmodel.AiAssistantUiState

data class BrowserTab(
    val id: String,
    val title: String,
    val url: String
)

@Composable
fun PlayerMoreToolsDialog(
    isArabic: Boolean,
    isOnlineSite: Boolean,
    isMuted: Boolean,
    isRecording: Boolean,
    showVirtualGamepad: Boolean,
    isToolbarLocked: Boolean,
    isImmersiveCleanMode: Boolean,
    controlMode: ControlMode,
    speedMultiplier: Float,
    videoFilter: VideoFilterMode,
    aspectRatio: AspectRatioMode,
    tabCount: Int,
    onDismiss: () -> Unit,
    onToggleVirtualControls: () -> Unit,
    onToggleToolbarLock: () -> Unit,
    onToggleImmersiveCleanMode: () -> Unit,
    onToggleControlMode: () -> Unit,
    onOpenLayoutEditor: () -> Unit,
    onOpenGamepadMapping: () -> Unit,
    onCycleSpeed: () -> Unit,
    onCycleFilter: () -> Unit,
    onCycleAspectRatio: () -> Unit,
    onSaveState: () -> Unit,
    onLoadState: () -> Unit,
    onTakeScreenshot: () -> Unit,
    onToggleScreenRecord: () -> Unit,
    onLockScreenTouch: () -> Unit,
    onToggleMute: () -> Unit,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onOpenTabs: () -> Unit,
    onAddBookmark: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenFindInPage: () -> Unit,
    onOpenSiteOverrides: () -> Unit,
    onCreateShortcut: () -> Unit,
    onOpenAiAssistant: () -> Unit,
    onOpenChrome: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CosmicCard,
        title = {
            Text(
                text = if (isArabic) "أدوات اللعب والمتصفح" else "Player & Browser Tools",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(430.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CompactToolTile(
                            icon = if (showVirtualGamepad) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            tint = AccentCyan,
                            label = if (showVirtualGamepad) {
                                if (isArabic) "إخفاء الأزرار" else "Hide Pad"
                            } else {
                                if (isArabic) "إظهار الأزرار" else "Show Pad"
                            },
                            onClick = { onToggleVirtualControls() },
                            modifier = Modifier.weight(1f)
                        )
                        CompactToolTile(
                            icon = if (isToolbarLocked) Icons.Default.LockOpen else Icons.Default.Lock,
                            tint = AccentGold,
                            label = if (isArabic) "قفل الشريط" else "Lock Bar",
                            onClick = { onDismiss(); onToggleToolbarLock() },
                            modifier = Modifier.weight(1f)
                        )
                        CompactToolTile(
                            icon = Icons.Default.FilterCenterFocus,
                            tint = if (isImmersiveCleanMode) AccentGreen else PrimaryPurple,
                            label = if (isArabic) "لعب نظيف" else "Clean Mode",
                            onClick = { onDismiss(); onToggleImmersiveCleanMode() },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                item {
                    ToolRowItem(
                        icon = Icons.Default.AutoAwesome,
                        tint = AccentGold,
                        title = if (isArabic) "مساعد الألعاب الذكي (AI)" else "AI Game Assistant",
                        subtitle = if (isArabic) "شرح التحكم، ترجمة الصفحة، وحل المشاكل" else "Explain controls, translate, troubleshoot",
                        onClick = { onDismiss(); onOpenAiAssistant() }
                    )
                }
                item {
                    ToolRowItem(
                        icon = Icons.Default.Gamepad,
                        tint = AccentCyan,
                        title = if (isArabic) {
                            "نمط لوحة اللمس: ${if (controlMode == ControlMode.PC) "كمبيوتر (WASD + ماوس)" else "كونسول (ABXY)"}"
                        } else {
                            "Touch Layout: ${if (controlMode == ControlMode.PC) "PC (WASD + Mouse)" else "Console (ABXY)"}"
                        },
                        subtitle = if (isArabic) "انقر للتبديل بين الكمبيوتر والكونسول" else "Tap to switch PC / Console mode",
                        onClick = { onToggleControlMode() }
                    )
                }
                item {
                    ToolRowItem(
                        icon = Icons.Default.Tune,
                        tint = PrimaryPurple,
                        title = if (isArabic) "محرر تخطيط الأزرار" else "Edit Touch Layout",
                        subtitle = if (isArabic) "سحب، تكبير، شفافية، وتعيين المفاتيح" else "Drag, resize, opacity, remap keys",
                        onClick = { onDismiss(); onOpenLayoutEditor() }
                    )
                }
                item {
                    ToolRowItem(
                        icon = Icons.Default.Gamepad,
                        tint = AccentGreen,
                        title = if (isArabic) "إعداد يد التحكم (Gamepad)" else "Gamepad Mapping & Tester",
                        subtitle = if (isArabic) "بلوتوث / USB، اختبار حي، واستيراد/تصدير" else "Bluetooth/USB mapping, live tester, JSON",
                        onClick = { onDismiss(); onOpenGamepadMapping() }
                    )
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CompactToolTile(
                            icon = Icons.Default.CameraAlt,
                            tint = AccentCyan,
                            label = if (isArabic) "لقطة شاشة" else "Screenshot",
                            onClick = { onDismiss(); onTakeScreenshot() },
                            modifier = Modifier.weight(1f)
                        )
                        CompactToolTile(
                            icon = if (isRecording) Icons.Default.Stop else Icons.Default.FiberManualRecord,
                            tint = AccentPink,
                            label = if (isRecording) {
                                if (isArabic) "إيقاف التسجيل" else "Stop Rec"
                            } else {
                                if (isArabic) "تسجيل فيديو" else "Record"
                            },
                            onClick = { onDismiss(); onToggleScreenRecord() },
                            modifier = Modifier.weight(1f)
                        )
                        CompactToolTile(
                            icon = Icons.Default.Lock,
                            tint = AccentGold,
                            label = if (isArabic) "قفل اللمس" else "Touch Lock",
                            onClick = { onDismiss(); onLockScreenTouch() },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CompactToolTile(
                            icon = Icons.Default.Save,
                            tint = AccentGreen,
                            label = if (isArabic) "حفظ الحالة" else "Save State",
                            onClick = { onDismiss(); onSaveState() },
                            modifier = Modifier.weight(1f)
                        )
                        CompactToolTile(
                            icon = Icons.Default.Restore,
                            tint = AccentCyan,
                            label = if (isArabic) "استرجاع" else "Load State",
                            onClick = { onDismiss(); onLoadState() },
                            modifier = Modifier.weight(1f)
                        )
                        CompactToolTile(
                            icon = Icons.Default.Speed,
                            tint = AccentOrange,
                            label = "${speedMultiplier}x",
                            onClick = onCycleSpeed,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CompactToolTile(
                            icon = Icons.Default.Palette,
                            tint = PrimaryPurple,
                            label = if (isArabic) videoFilter.arabicLabel else videoFilter.englishLabel,
                            onClick = onCycleFilter,
                            modifier = Modifier.weight(1f)
                        )
                        CompactToolTile(
                            icon = Icons.Default.AspectRatio,
                            tint = AccentGold,
                            label = if (isArabic) aspectRatio.arabicLabel else aspectRatio.englishLabel,
                            onClick = onCycleAspectRatio,
                            modifier = Modifier.weight(1f)
                        )
                        CompactToolTile(
                            icon = if (isMuted) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                            tint = if (isMuted) AccentPink else AccentCyan,
                            label = if (isMuted) (if (isArabic) "مكتوم" else "Muted") else (if (isArabic) "الصوت" else "Sound"),
                            onClick = onToggleMute,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                if (isOnlineSite) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CompactToolTile(
                                icon = Icons.Default.Tab,
                                tint = AccentCyan,
                                label = if (isArabic) "تبويبات ($tabCount)" else "Tabs ($tabCount)",
                                onClick = { onDismiss(); onOpenTabs() },
                                modifier = Modifier.weight(1f)
                            )
                            CompactToolTile(
                                icon = Icons.Default.BookmarkAdd,
                                tint = AccentGold,
                                label = if (isArabic) "حفظ علامة" else "Bookmark",
                                onClick = { onAddBookmark() },
                                modifier = Modifier.weight(1f)
                            )
                            CompactToolTile(
                                icon = Icons.Default.Bookmark,
                                tint = PrimaryPurple,
                                label = if (isArabic) "المفضلة/علامات" else "Bookmarks",
                                onClick = { onDismiss(); onOpenBookmarks() },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CompactToolTile(
                                icon = Icons.Default.FindInPage,
                                tint = AccentCyan,
                                label = if (isArabic) "بحث بالصفحة" else "Find",
                                onClick = { onDismiss(); onOpenFindInPage() },
                                modifier = Modifier.weight(1f)
                            )
                            CompactToolTile(
                                icon = Icons.Default.ZoomOut,
                                tint = Color.White,
                                label = if (isArabic) "تصغير" else "Zoom -",
                                onClick = onZoomOut,
                                modifier = Modifier.weight(1f)
                            )
                            CompactToolTile(
                                icon = Icons.Default.ZoomIn,
                                tint = Color.White,
                                label = if (isArabic) "تكبير" else "Zoom +",
                                onClick = onZoomIn,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    item {
                        ToolRowItem(
                            icon = Icons.Default.Download,
                            tint = AccentGreen,
                            title = if (isArabic) "مدير التنزيلات" else "Downloads Manager",
                            subtitle = if (isArabic) "عرض الملفات المحمّلة من المتصفح" else "View files downloaded in browser",
                            onClick = { onDismiss(); onOpenDownloads() }
                        )
                    }
                    item {
                        ToolRowItem(
                            icon = Icons.Default.Tune,
                            tint = AccentOrange,
                            title = if (isArabic) "إعدادات مخصصة لهذا الموقع" else "Per-Site Settings",
                            subtitle = if (isArabic) "سطح المكتب، التدوير، الصوت، ونوع التحكم" else "Desktop mode, orientation, mute, controls",
                            onClick = { onDismiss(); onOpenSiteOverrides() }
                        )
                    }
                    item {
                        ToolRowItem(
                            icon = Icons.Default.OpenInBrowser,
                            tint = AccentCyan,
                            title = if (isArabic) "فتح في متصفح Chrome" else "Open in Chrome Custom Tab",
                            subtitle = if (isArabic) "مفيد لتسجيل الدخول أو المواقع المقيدة" else "Recommended for logins or restricted sites",
                            onClick = { onDismiss(); onOpenChrome() }
                        )
                    }
                }
                item {
                    ToolRowItem(
                        icon = Icons.Default.AddToHomeScreen,
                        tint = AccentPink,
                        title = if (isArabic) "تثبيت اختصار على الشاشة الرئيسية" else "Pin Shortcut to Home Screen",
                        subtitle = if (isArabic) "تشغيل هذه اللعبة بنقرة واحدة" else "Launch this game with one tap",
                        onClick = { onDismiss(); onCreateShortcut() }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple)
            ) {
                Text(if (isArabic) "إغلاق" else "Close")
            }
        }
    )
}

@Composable
private fun ToolRowItem(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = CosmicBackground
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(tint.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, color = Color.White, style = MaterialTheme.typography.labelLarge)
                Text(
                    text = subtitle,
                    color = Color.White.copy(alpha = 0.7f),
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun CompactToolTile(
    icon: ImageVector,
    tint: Color,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = CosmicBackground
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
            Text(
                text = label,
                color = Color.White,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun MultiTabsDialog(
    tabs: List<BrowserTab>,
    activeTabId: String,
    isArabic: Boolean,
    onSelectTab: (BrowserTab) -> Unit,
    onCloseTab: (BrowserTab) -> Unit,
    onNewTab: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var newUrl by remember { mutableStateOf("https://easy-games.io/") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CosmicCard,
        title = { Text(if (isArabic) "التبويبات المفتوحة (${tabs.size})" else "Open Tabs (${tabs.size})") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(tabs, key = { it.id }) { tab ->
                        val active = tab.id == activeTabId
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelectTab(tab); onDismiss() },
                            color = if (active) PrimaryPurple.copy(alpha = 0.35f) else CosmicBackground
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(tab.title, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(tab.url, color = AccentCyan, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                if (tabs.size > 1) {
                                    IconButton(onClick = { onCloseTab(tab) }, modifier = Modifier.size(32.dp)) {
                                        Icon(Icons.Default.Close, contentDescription = "Close", tint = AccentPink, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = newUrl,
                    onValueChange = { newUrl = it },
                    label = { Text(if (isArabic) "رابط تبويب جديد" else "New Tab URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (newUrl.isNotBlank()) {
                        onNewTab(newUrl.trim())
                        onDismiss()
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(if (isArabic) "فتح تبويب" else "Open Tab")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isArabic) "إغلاق" else "Close")
            }
        }
    )
}

@Composable
fun BookmarksListDialog(
    bookmarks: List<BookmarkEntity>,
    isArabic: Boolean,
    onOpenUrl: (String) -> Unit,
    onDeleteBookmark: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CosmicCard,
        title = { Text(if (isArabic) "الإشارات المرجعية (${bookmarks.size})" else "Bookmarks (${bookmarks.size})") },
        text = {
            if (bookmarks.isEmpty()) {
                Text(if (isArabic) "لا توجد إشارات محفوظة بعد." else "No saved bookmarks yet.")
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(280.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(bookmarks, key = { it.id }) { bm ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onOpenUrl(bm.url); onDismiss() },
                            color = CosmicBackground
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(bm.title, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(bm.url, color = AccentCyan, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                IconButton(onClick = { onDeleteBookmark(bm.id) }) {
                                    Icon(Icons.Default.Close, contentDescription = "Delete", tint = AccentPink, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isArabic) "إغلاق" else "Close")
            }
        }
    )
}

@Composable
fun DownloadsListDialog(
    downloads: List<DownloadRecordEntity>,
    isArabic: Boolean,
    onClearAll: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CosmicCard,
        title = { Text(if (isArabic) "التنزيلات (${downloads.size})" else "Downloads (${downloads.size})") },
        text = {
            if (downloads.isEmpty()) {
                Text(if (isArabic) "لا توجد ملفات محملة حالياً." else "No downloads yet.")
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(280.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(downloads, key = { it.id }) { item ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = CosmicBackground
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(item.fileName, color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    text = "${item.status} • ${(item.sizeBytes / 1024L).coerceAtLeast(1L)} KB",
                                    color = AccentGreen,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isArabic) "تم" else "Done")
            }
        },
        dismissButton = {
            if (downloads.isNotEmpty()) {
                TextButton(onClick = onClearAll) {
                    Text(if (isArabic) "مسح السجل" else "Clear", color = AccentPink)
                }
            }
        }
    )
}

@Composable
fun FindInPageBar(
    isArabic: Boolean,
    query: String,
    onQueryChange: (String) -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        shape = RoundedCornerShape(18.dp),
        color = CosmicBackground.copy(alpha = 0.94f),
        shadowElevation = 6.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text(if (isArabic) "بحث في الصفحة..." else "Find in page...") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onPrev) {
                Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Previous", tint = AccentCyan)
            }
            IconButton(onClick = onNext) {
                Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Next", tint = AccentCyan)
            }
            IconButton(onClick = onClose) {
                Icon(Icons.Default.Close, contentDescription = "Close", tint = AccentPink)
            }
        }
    }
}

@Composable
fun SiteOverrideDialog(
    override: SiteOverrideSettings,
    isArabic: Boolean,
    onSave: (SiteOverrideSettings) -> Unit,
    onDismiss: () -> Unit
) {
    var desktopOverride by remember(override) { mutableStateOf(override.desktopMode ?: true) }
    var muted by remember(override) { mutableStateOf(override.muted) }
    var orientation by remember(override) { mutableStateOf(override.orientation) }
    var controlMode by remember(override) { mutableStateOf(override.controlMode) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CosmicCard,
        title = { Text(if (isArabic) "إعدادات الموقع المخصصة" else "Per-Site Settings") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(if (isArabic) "وضع سطح المكتب" else "Desktop Mode")
                    Switch(checked = desktopOverride, onCheckedChange = { desktopOverride = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(if (isArabic) "كتم الصوت" else "Mute Audio")
                    Switch(checked = muted, onCheckedChange = { muted = it })
                }
                Text(if (isArabic) "التدوير:" else "Orientation:", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("AUTO" to if (isArabic) "تلقائي" else "Auto", "LANDSCAPE" to if (isArabic) "أفقي" else "Landscape", "PORTRAIT" to if (isArabic) "عمودي" else "Portrait").forEach { (key, label) ->
                        FilterChip(
                            selected = orientation == key,
                            onClick = { orientation = key },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = AccentCyan, selectedLabelColor = CosmicBackground)
                        )
                    }
                }
                Text(if (isArabic) "نمط التحكم:" else "Control Mode:", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("AUTO" to if (isArabic) "تلقائي" else "Auto", "CONSOLE" to "ABXY", "PC" to "PC").forEach { (key, label) ->
                        FilterChip(
                            selected = controlMode == key,
                            onClick = { controlMode = key },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = PrimaryPurple, selectedLabelColor = Color.White)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        override.copy(
                            desktopMode = desktopOverride,
                            muted = muted,
                            orientation = orientation,
                            controlMode = controlMode
                        )
                    )
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple)
            ) {
                Text(if (isArabic) "حفظ" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isArabic) "إلغاء" else "Cancel")
            }
        }
    )
}

@Composable
fun InPlayerAiDialog(
    gameTitle: String,
    isArabic: Boolean,
    aiState: AiAssistantUiState,
    onExplainControls: () -> Unit,
    onTranslatePage: () -> Unit,
    onTroubleshoot: (String) -> Unit,
    onApplyPreset: (ControlMode) -> Unit,
    onDismiss: () -> Unit
) {
    var issueText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CosmicCard,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = AccentGold)
                Text(if (isArabic) "مساعد الذكاء الاصطناعي" else "AI Game Assistant")
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(380.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onExplainControls,
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (isArabic) "شرح التحكم" else "Controls", maxLines = 1)
                        }
                        Button(
                            onClick = onTranslatePage,
                            colors = ButtonDefaults.buttonColors(containerColor = AccentCyan, contentColor = CosmicBackground),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Translate, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (isArabic) "ترجمة للعربية" else "Translate", maxLines = 1)
                        }
                    }
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = issueText,
                            onValueChange = { issueText = it },
                            placeholder = { Text(if (isArabic) "مشكلة في التشغيل؟ اكتبها..." else "Describe issue...") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                val q = issueText.ifBlank { if (isArabic) "اللعبة بطيئة أو لا تستجيب للتحكم" else "Game is laggy or controls not responding" }
                                onTroubleshoot(q)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AccentGold, contentColor = CosmicBackground)
                        ) {
                            Text(if (isArabic) "حل" else "Fix")
                        }
                    }
                }

                if (aiState.isLoading) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            CircularProgressIndicator(color = AccentCyan)
                        }
                    }
                }

                aiState.errorText?.let { err ->
                    item {
                        Surface(shape = RoundedCornerShape(12.dp), color = AccentPink.copy(alpha = 0.18f)) {
                            Text(err, color = AccentPink, modifier = Modifier.padding(12.dp))
                        }
                    }
                }

                aiState.responseText?.let { resp ->
                    item {
                        Surface(shape = RoundedCornerShape(14.dp), color = CosmicBackground) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(resp, color = Color.White, style = MaterialTheme.typography.bodyMedium)
                                aiState.suggestedControlPreset?.let { preset ->
                                    Button(
                                        onClick = {
                                            onApplyPreset(preset.recommendedMode)
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = AccentGreen, contentColor = CosmicBackground),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            if (isArabic) "تفعيل: ${preset.actionSummary}" else "Apply: ${preset.actionSummary}"
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isArabic) "إغلاق" else "Close")
            }
        }
    )
}

@Composable
fun UnsafeUrlWarningDialog(
    url: String,
    isArabic: Boolean,
    onContinueAnyway: () -> Unit,
    onBlock: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onBlock,
        containerColor = CosmicCard,
        icon = { Icon(Icons.Default.Warning, contentDescription = null, tint = AccentPink, modifier = Modifier.size(36.dp)) },
        title = { Text(if (isArabic) "تحذير أمني (Safe Browsing)" else "Security Warning") },
        text = {
            Text(
                if (isArabic) {
                    "الرابط التالي يبدو مشبوهاً أو غير آمن:\n$url\nهل تريد حظره لحمايتك؟"
                } else {
                    "This URL looks suspicious or unsafe:\n$url\nBlock it for your safety?"
                }
            )
        },
        confirmButton = {
            Button(onClick = onBlock, colors = ButtonDefaults.buttonColors(containerColor = AccentCyan, contentColor = CosmicBackground)) {
                Text(if (isArabic) "حظر والعودة" else "Block & Back")
            }
        },
        dismissButton = {
            TextButton(onClick = onContinueAnyway) {
                Text(if (isArabic) "متابعة على مسؤوليتي" else "Proceed Anyway", color = AccentPink)
            }
        }
    )
}
