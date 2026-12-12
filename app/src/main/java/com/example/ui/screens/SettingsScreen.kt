package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.FilterCenterFocus
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mouse
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.ScreenLockRotation
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.UsbOff
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AppSettings
import com.example.data.model.AspectRatioMode
import com.example.data.model.GamepadProfile
import com.example.data.model.PerformanceQuality
import com.example.data.model.VideoFilterMode
import com.example.ui.components.ParentalPinDialog
import com.example.ui.player.GamepadMappingDialog
import com.example.ui.player.GamepadUtils
import com.example.ui.player.LiveGamepadState
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentGold
import com.example.ui.theme.AccentGreen
import com.example.ui.theme.AccentOrange
import com.example.ui.theme.AccentPink
import com.example.ui.theme.CosmicBackground
import com.example.ui.theme.PrimaryPurple
import com.example.ui.viewmodel.GameVerseViewModel

@Composable
fun SettingsScreen(
    settings: AppSettings,
    hasGeminiKey: Boolean,
    cacheSizeBytes: Long,
    statusBanner: String?,
    viewModel: GameVerseViewModel,
    onOpenAiAssistant: () -> Unit,
    onOpenGamepadCenter: () -> Unit = {},
    onOpenKeyboardMapping: () -> Unit = {},
    onOpenMouseControl: () -> Unit = {},
    onOpenConnectedDevices: () -> Unit = {},
    onOpenProfiles: () -> Unit = {},
    onOpenGamingMode: () -> Unit = {},
    onDismissStatusBanner: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isArabic = settings.isArabicRtl
    var showSetPinDialog by remember { mutableStateOf(false) }
    var showVerifyToDisablePin by remember { mutableStateOf(false) }
    var showGamepadDialog by remember { mutableStateOf(false) }
    var geminiKeyInput by remember { mutableStateOf("") }
    var modelInput by remember(settings.geminiRestModel) { mutableStateOf(settings.geminiRestModel) }
    val keyTestState by viewModel.keyTestState.collectAsStateWithLifecycle()

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> uri?.let(viewModel::exportFullBackup) }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let(viewModel::importFullBackup) }

    LaunchedEffect(Unit) {
        viewModel.refreshCacheSize()
    }

    val formattedCacheSize = remember(cacheSizeBytes) {
        String.format("%.2f MB", cacheSizeBytes / (1024.0 * 1024.0))
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 760.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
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

        // 1. Controls
        item { SectionTitle(if (isArabic) "1. التحكم وأزرار اللمس" else "1. Touch Controls") }
        item {
            SettingToggleCard(
                icon = Icons.Default.Vibration,
                iconTint = AccentCyan,
                title = if (isArabic) "الاهتزاز عند اللمس" else "Haptic Feedback",
                subtitle = if (isArabic) "اهتزاز خفيف عند ضغط الأزرار الافتراضية" else "Vibrate slightly on virtual button press",
                checked = settings.hapticFeedbackEnabled,
                onCheckedChange = viewModel::setHapticEnabled
            )
        }
        item {
            ChipChoiceCard(
                icon = Icons.Default.TouchApp,
                iconTint = PrimaryPurple,
                title = if (isArabic) "نمط التحكم الافتراضي" else "Default Control Mode",
                options = listOf(
                    "AUTO" to (if (isArabic) "تلقائي" else "Auto"),
                    "CONSOLE" to "ABXY",
                    "PC" to (if (isArabic) "كمبيوتر WASD" else "PC WASD")
                ),
                selectedKey = settings.defaultControlMode,
                onSelect = viewModel::setDefaultControlMode
            )
        }
        item {
            SliderSettingCard(
                title = (if (isArabic) "الحجم الافتراضي للأزرار: " else "Default Scale: ") + String.format("%.2fx", settings.controlScale),
                value = settings.controlScale,
                valueRange = 0.85f..1.35f,
                onValueChange = viewModel::setControlScale
            )
        }
        item {
            SliderSettingCard(
                title = (if (isArabic) "شفافية الأزرار: " else "Button Opacity: ") + "${(settings.controlAlpha * 100).toInt()}%",
                value = settings.controlAlpha,
                valueRange = 0.35f..1.0f,
                onValueChange = viewModel::setControlAlpha
            )
        }

        // 2. Gamepad, Keyboard, Mouse & Profiles Hubs
        item { SectionTitle(if (isArabic) "2. الأجهزة والتحكم الخارجي" else "2. External Hardware & Profiles") }
        item {
            SettingToggleCard(
                icon = Icons.Default.Gamepad,
                iconTint = AccentGreen,
                title = if (isArabic) "إخفاء أزرار اللمس عند توصيل اليد" else "Auto-Hide Touch on Gamepad",
                subtitle = if (isArabic) "إخفاء اللوحة الافتراضية تلقائياً عند اتصال يد بلوتوث/USB" else "Hide touch overlay when Bluetooth/USB gamepad connects",
                checked = settings.autoHideTouchOnGamepad,
                onCheckedChange = viewModel::setAutoHideTouchOnGamepad
            )
        }
        item {
            SettingToggleCard(
                icon = Icons.Default.UsbOff,
                iconTint = AccentPink,
                title = if (isArabic) "تنبيه فصل الجهاز الخارجي أثناء اللعب" else "External Device Disconnect Alert",
                subtitle = if (isArabic) "تنبيه فوري غير مزعج دون إغلاق اللعبة" else "Non-blocking alert on Bluetooth/USB disconnect",
                checked = settings.disconnectAlertEnabled,
                onCheckedChange = viewModel::setDisconnectAlertEnabled
            )
        }
        item {
            SliderSettingCard(
                title = (if (isArabic) "المنطقة الميتة للعصا (Deadzone): " else "Deadzone: ") + String.format("%.2f", settings.gamepadDeadzone),
                value = settings.gamepadDeadzone,
                valueRange = 0.05f..0.40f,
                onValueChange = viewModel::setGamepadDeadzone
            )
        }
        item {
            SliderSettingCard(
                title = (if (isArabic) "حساسية العصا: " else "Sensitivity: ") + String.format("%.1fx", settings.gamepadSensitivity),
                value = settings.gamepadSensitivity,
                valueRange = 0.5f..2.5f,
                onValueChange = viewModel::setGamepadSensitivity
            )
        }
        item {
            SettingActionCard(
                icon = Icons.Default.Gamepad,
                iconTint = AccentGreen,
                title = "GAMEPAD CENTER",
                subtitle = if (isArabic) "اختبار 16 زراً، معايرة Analog، وتخصيص اليد" else "16-button tester, analog calibration & remapping",
                actionLabel = if (isArabic) "فتح" else "Open",
                onClick = onOpenGamepadCenter
            )
        }
        item {
            SettingActionCard(
                icon = Icons.Default.Keyboard,
                iconTint = AccentCyan,
                title = "KEYBOARD MAPPING",
                subtitle = if (isArabic) "كيبورد USB/Bluetooth، سحب وإفلات، واختصارات F1-F12" else "Physical keyboard remapping & shortcuts",
                actionLabel = if (isArabic) "فتح" else "Open",
                onClick = onOpenKeyboardMapping
            )
        }
        item {
            SettingActionCard(
                icon = Icons.Default.Mouse,
                iconTint = PrimaryPurple,
                title = "MOUSE CONTROL",
                subtitle = if (isArabic) "سرعة المؤشر، إخفاء المؤشر، وحصر Pointer Capture" else "Pointer speed, sensitivity & FPS capture",
                actionLabel = if (isArabic) "فتح" else "Open",
                onClick = onOpenMouseControl
            )
        }
        item {
            SettingActionCard(
                icon = Icons.Default.BluetoothConnected,
                iconTint = AccentGold,
                title = "CONNECTED DEVICES",
                subtitle = if (isArabic) "عرض وفحص أجهزة Bluetooth وUSB المتصلة" else "Scan & test connected Bluetooth/USB devices",
                actionLabel = if (isArabic) "فتح" else "Open",
                onClick = onOpenConnectedDevices
            )
        }
        item {
            SettingActionCard(
                icon = Icons.Default.Tune,
                iconTint = AccentPink,
                title = "PROFILES",
                subtitle = if (isArabic) "FPS PRO، RACING PRO، وبروفايلات مخصصة لكل لعبة" else "Manage & assign built-in and custom profiles",
                actionLabel = if (isArabic) "فتح" else "Open",
                onClick = onOpenProfiles
            )
        }
        item {
            SettingActionCard(
                icon = Icons.Default.FilterCenterFocus,
                iconTint = AccentGreen,
                title = "GAMING MODE",
                subtitle = if (isArabic) "إخفاء القوائم، قفل التخطيط، ووضع اللعب النظيف" else "Clean distraction-free gameplay configuration",
                actionLabel = if (isArabic) "فتح" else "Open",
                onClick = onOpenGamingMode
            )
        }
        item {
            SettingActionCard(
                icon = Icons.Default.Gamepad,
                iconTint = AccentCyan,
                title = if (isArabic) "محرر يد التحكم السريع (JSON)" else "Quick Gamepad Dialog (JSON)",
                subtitle = if (isArabic) "تصدير واستيراد ملفات اليد" else "Import / Export gamepad JSON",
                actionLabel = if (isArabic) "فتح" else "Open",
                onClick = { showGamepadDialog = true }
            )
        }

        // 3. Browser
        item { SectionTitle(if (isArabic) "3. المتصفح والحماية" else "3. Browser & Protection") }
        item {
            SettingToggleCard(
                icon = Icons.Default.Shield,
                iconTint = AccentPink,
                title = if (isArabic) "مانع الإعلانات" else "Ad Blocker",
                subtitle = if (isArabic) "تصفية نطاقات الإعلانات والمتتبعات المزعجة" else "Filter ad and tracker domains in WebView",
                checked = settings.adBlockerEnabled,
                onCheckedChange = viewModel::setAdBlockerEnabled
            )
        }
        item {
            SettingToggleCard(
                icon = Icons.Default.Security,
                iconTint = AccentGreen,
                title = if (isArabic) "الحماية من الروابط الضارة (Safe Browsing)" else "Safe Browsing Protection",
                subtitle = if (isArabic) "التنبيه قبل فتح الروابط المشبوهة" else "Warn before opening suspicious URLs",
                checked = settings.safeBrowsingEnabled,
                onCheckedChange = viewModel::setSafeBrowsingEnabled
            )
        }
        item {
            SettingToggleCard(
                icon = Icons.Default.Public,
                iconTint = PrimaryPurple,
                title = if (isArabic) "مانع النوافذ المنبثقة" else "Popup Blocker",
                subtitle = if (isArabic) "حظر النوافذ المنبثقة المزعجة" else "Block popup windows",
                checked = settings.blockPopups,
                onCheckedChange = viewModel::setBlockPopups
            )
        }
        item {
            SettingToggleCard(
                icon = Icons.Default.DesktopWindows,
                iconTint = AccentGold,
                title = if (isArabic) "وضع سطح المكتب افتراضياً" else "Default Desktop Mode",
                subtitle = if (isArabic) "تحميل نسخة الكمبيوتر للمواقع" else "Request desktop mode by default",
                checked = settings.defaultDesktopMode,
                onCheckedChange = viewModel::setDefaultDesktopMode
            )
        }
        item {
            SettingToggleCard(
                icon = Icons.Default.Speed,
                iconTint = AccentCyan,
                title = if (isArabic) "تسريع الكاش" else "Cache Boost",
                subtitle = if (isArabic) "الاحتفاظ ببيانات المواقع لتسريع التحميل" else "Enable aggressive web caching",
                checked = settings.cacheBoostEnabled,
                onCheckedChange = viewModel::setCacheBoostEnabled
            )
        }
        item {
            SettingToggleCard(
                icon = Icons.Default.Refresh,
                iconTint = AccentOrange,
                title = if (isArabic) "إعادة المحاولة التلقائية عند الفشل" else "Auto-Retry on Failure",
                subtitle = if (isArabic) "إعادة تحميل الصفحة تلقائياً عند تعثر الاتصال" else "Automatically retry failed page loads",
                checked = settings.autoRetryOnFailure,
                onCheckedChange = viewModel::setAutoRetryOnFailure
            )
        }
        item {
            SettingActionCard(
                icon = Icons.Default.CleaningServices,
                iconTint = AccentCyan,
                title = if (isArabic) "مسح الكاش وملفات الارتباط" else "Clear Cache & Cookies",
                subtitle = if (isArabic) "الحجم الحالي: $formattedCacheSize" else "Current size: $formattedCacheSize",
                actionLabel = if (isArabic) "مسح" else "Clear",
                onClick = viewModel::clearCache,
                testTag = "setting_clear_cache"
            )
        }

        // 4. Performance
        item { SectionTitle(if (isArabic) "4. الأداء" else "4. Performance") }
        item {
            SettingToggleCard(
                icon = Icons.Default.Speed,
                iconTint = AccentGreen,
                title = if (isArabic) "إظهار عداد FPS" else "Show FPS Counter",
                subtitle = if (isArabic) "عرض معدل الإطارات الحي أثناء اللعب" else "Display live frame rate in player",
                checked = settings.showFpsCounter,
                onCheckedChange = viewModel::setShowFpsCounter
            )
        }
        item {
            SettingToggleCard(
                icon = Icons.Default.BatterySaver,
                iconTint = AccentGold,
                title = if (isArabic) "وضع توفير البطارية" else "Battery Saver Mode",
                subtitle = if (isArabic) "تقليل استهلاك المعالج والرسوميات" else "Reduce GPU load to save battery",
                checked = settings.batterySaverMode,
                onCheckedChange = viewModel::setBatterySaverMode
            )
        }
        item {
            ChipChoiceCard(
                icon = Icons.Default.Speed,
                iconTint = PrimaryPurple,
                title = if (isArabic) "جودة الأداء" else "Performance Quality",
                options = PerformanceQuality.entries.map { it.name to (if (isArabic) it.arabicLabel else it.englishLabel) },
                selectedKey = settings.performanceQuality,
                onSelect = viewModel::setPerformanceQuality
            )
        }

        // 5. Screen & Audio
        item { SectionTitle(if (isArabic) "5. الشاشة والصوت" else "5. Screen & Audio") }
        item {
            SettingToggleCard(
                icon = Icons.Default.WbSunny,
                iconTint = AccentGold,
                title = if (isArabic) "إبقاء الشاشة مضاءة" else "Keep Screen On",
                subtitle = if (isArabic) "منع انطفاء الشاشة أثناء اللعب" else "Keep display awake during gameplay",
                checked = settings.keepScreenOn,
                onCheckedChange = viewModel::setKeepScreenOn
            )
        }
        item {
            SettingToggleCard(
                icon = Icons.Default.ScreenLockRotation,
                iconTint = AccentCyan,
                title = if (isArabic) "تدوير تلقائي في المشغل" else "Auto-Rotate in Player",
                subtitle = if (isArabic) "دعم الوضعين الأفقي والعمودي تلقائياً" else "Allow automatic screen rotation",
                checked = settings.autoRotateInPlayer,
                onCheckedChange = viewModel::setAutoRotateInPlayer
            )
        }
        item {
            SettingToggleCard(
                icon = Icons.Default.VolumeUp,
                iconTint = AccentGreen,
                title = if (isArabic) "تفعيل الصوت" else "Enable Sound",
                subtitle = if (isArabic) "تشغيل أو كتم الصوت افتراضياً في المشغل" else "Enable or mute game audio by default",
                checked = settings.soundEnabled,
                onCheckedChange = viewModel::setSoundEnabled
            )
        }
        item {
            ChipChoiceCard(
                icon = Icons.Default.Palette,
                iconTint = AccentPink,
                title = if (isArabic) "فلتر العرض الافتراضي" else "Default Video Filter",
                options = VideoFilterMode.entries.map { it.name to (if (isArabic) it.arabicLabel else it.englishLabel) },
                selectedKey = settings.videoFilter,
                onSelect = viewModel::setVideoFilter
            )
        }
        item {
            ChipChoiceCard(
                icon = Icons.Default.AspectRatio,
                iconTint = AccentCyan,
                title = if (isArabic) "نسبة العرض الافتراضية" else "Default Aspect Ratio",
                options = AspectRatioMode.entries.map { it.name to (if (isArabic) it.arabicLabel else it.englishLabel) },
                selectedKey = settings.aspectRatio,
                onSelect = viewModel::setAspectRatio
            )
        }

        // 6. AI (Dual Mode: Encrypted Gemini REST API Key OR Firebase AI Logic Fallback)
        item { SectionTitle(if (isArabic) "6. الذكاء الاصطناعي (Gemini AI)" else "6. Artificial Intelligence") }
        item {
            val presetModels = listOf(
                "gemini-2.5-flash",
                "gemini-2.5-flash-lite",
                "gemini-2.5-pro",
                "gemini-2.0-flash"
            )
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Key, contentDescription = null, tint = AccentGold)
                        Text(
                            text = if (hasGeminiKey) {
                                if (isArabic) {
                                    "الوضع النشط: مفتاح Gemini API المباشر (مشفّر) ✓"
                                } else {
                                    "Active Mode: Direct Gemini API Key (Encrypted) ✓"
                                }
                            } else {
                                if (isArabic) {
                                    "الوضع النشط: Firebase AI Logic التلقائي ✓"
                                } else {
                                    "Active Mode: Automatic Firebase AI Logic ✓"
                                }
                            },
                            color = if (hasGeminiKey) AccentGreen else AccentCyan,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Text(
                        text = if (isArabic) {
                            "أدخل مفتاح Gemini API لاستخدام واجهة REST الرسمية مباشرةً (يُشفّر عبر Android Keystore)، أو اتركه فارغاً لاستخدام Firebase AI Logic تلقائياً."
                        } else {
                            "Enter a Gemini API key to route via official REST API (encrypted with Android Keystore), or leave empty to use Firebase AI Logic."
                        },
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall
                    )

                    OutlinedTextField(
                        value = geminiKeyInput,
                        onValueChange = { geminiKeyInput = it },
                        label = { Text(if (isArabic) "مفتاح Gemini API (اختياري)" else "Gemini API Key (Optional)") },
                        placeholder = { Text("AIza...") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("gemini_key_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                if (geminiKeyInput.isNotBlank()) {
                                    viewModel.saveGeminiApiKey(geminiKeyInput)
                                    geminiKeyInput = ""
                                }
                            },
                            enabled = geminiKeyInput.isNotBlank() && !keyTestState.isTesting,
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("save_gemini_key_button")
                        ) {
                            Text(if (isArabic) "حفظ مشفّر" else "Save Encrypted", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                viewModel.testGeminiApiKey(
                                    rawKeyInput = geminiKeyInput.takeIf { it.isNotBlank() },
                                    modelOverride = modelInput.takeIf { it.isNotBlank() }
                                )
                            },
                            enabled = !keyTestState.isTesting && (geminiKeyInput.isNotBlank() || hasGeminiKey),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("test_gemini_key_button")
                        ) {
                            if (keyTestState.isTesting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = AccentCyan
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                            Text(
                                text = if (isArabic) "اختبار المفتاح" else "Test Key",
                                color = AccentCyan,
                                maxLines = 1
                            )
                        }
                    }

                    keyTestState.message?.let { msg ->
                        val bg = if (keyTestState.isSuccess) AccentGreen.copy(alpha = 0.16f) else AccentPink.copy(alpha = 0.16f)
                        val fg = if (keyTestState.isSuccess) AccentGreen else AccentPink
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = bg,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("gemini_key_test_result")
                        ) {
                            Text(
                                text = msg,
                                color = fg,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    if (hasGeminiKey) {
                        OutlinedButton(
                            onClick = viewModel::clearGeminiApiKey,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("clear_gemini_key_button")
                        ) {
                            Text(
                                text = if (isArabic) "حذف المفتاح والعودة لـ Firebase AI Logic" else "Clear Key & Use Firebase AI Logic",
                                color = AccentPink
                            )
                        }
                    }

                    Text(
                        text = if (isArabic) "نموذج Gemini لمفتاحك (REST):" else "Gemini Model (for your API key):",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        presetModels.forEach { preset ->
                            val selected = settings.geminiRestModel.equals(preset, ignoreCase = true)
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    modelInput = preset
                                    viewModel.setGeminiRestModel(preset)
                                },
                                label = { Text(preset) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AccentCyan,
                                    selectedLabelColor = CosmicBackground
                                )
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = modelInput,
                            onValueChange = { modelInput = it },
                            label = { Text(if (isArabic) "اسم النموذج" else "Model Name") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("gemini_model_input")
                        )
                        Button(
                            onClick = { viewModel.setGeminiRestModel(modelInput) },
                            colors = ButtonDefaults.buttonColors(containerColor = AccentCyan, contentColor = CosmicBackground),
                            modifier = Modifier.testTag("save_gemini_model_button")
                        ) {
                            Text(if (isArabic) "حفظ" else "Save")
                        }
                    }

                    OutlinedButton(
                        onClick = onOpenAiAssistant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("open_ai_assistant_settings")
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = AccentGold, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isArabic) "فتح مساعد الألعاب الذكي" else "Open AI Assistant", color = AccentCyan)
                    }
                }
            }
        }

        // 7. Appearance, Language & Safety
        item { SectionTitle(if (isArabic) "7. المظهر واللغة والأمان" else "7. Appearance, Language & Safety") }
        item {
            SettingToggleCard(
                icon = Icons.Default.DarkMode,
                iconTint = PrimaryPurple,
                title = if (isArabic) "الوضع الداكن" else "Dark Mode",
                subtitle = if (isArabic) "المظهر الكوني الداكن المريح للعين" else "Cosmic dark gaming theme",
                checked = settings.darkMode,
                onCheckedChange = viewModel::setDarkMode,
                testTag = "setting_dark_mode"
            )
        }
        item {
            SettingToggleCard(
                icon = Icons.Default.Translate,
                iconTint = AccentCyan,
                title = if (isArabic) "واجهة عربية (RTL)" else "Arabic RTL Interface",
                subtitle = if (isArabic) "التبديل بين العربية والإنجليزية" else "Switch between Arabic RTL and English LTR",
                checked = settings.isArabicRtl,
                onCheckedChange = viewModel::setArabicRtl,
                testTag = "setting_arabic_rtl"
            )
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
                    if (enable) showSetPinDialog = true else showVerifyToDisablePin = true
                },
                testTag = "setting_parental_lock"
            )
        }

        // 8. Backup & Restore
        item { SectionTitle(if (isArabic) "8. النسخ الاحتياطي والاستعادة" else "8. Backup & Restore") }
        item {
            SettingActionCard(
                icon = Icons.Default.Backup,
                iconTint = AccentGreen,
                title = if (isArabic) "تصدير نسخة احتياطية كاملة" else "Export Full Backup (JSON)",
                subtitle = if (isArabic) "حفظ الإعدادات، المواقع، المفضلة، وتخطيطات التحكم" else "Export settings, sites, favorites & layouts",
                actionLabel = if (isArabic) "تصدير" else "Export",
                onClick = { exportBackupLauncher.launch("gameverse_backup.json") }
            )
        }
        item {
            SettingActionCard(
                icon = Icons.Default.Restore,
                iconTint = AccentCyan,
                title = if (isArabic) "استيراد نسخة احتياطية" else "Import Backup (JSON)",
                subtitle = if (isArabic) "استرجاع بياناتك من ملف JSON" else "Restore data from backup file",
                actionLabel = if (isArabic) "استيراد" else "Import",
                onClick = { importBackupLauncher.launch(arrayOf("application/json", "*/*")) }
            )
        }
        item {
            SettingActionCard(
                icon = Icons.Default.Restore,
                iconTint = AccentGold,
                title = if (isArabic) "استعادة المواقع الافتراضية" else "Restore Default Sites",
                subtitle = if (isArabic) "إرجاع قائمة المواقع المدمجة" else "Reset built-in sites list",
                actionLabel = if (isArabic) "استعادة" else "Reset",
                onClick = viewModel::resetDefaultSites
            )
        }

        // 9. About
        item { SectionTitle(if (isArabic) "9. حول التطبيق" else "9. About") }
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(Icons.Default.Info, contentDescription = null, tint = AccentCyan)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(text = "GameVerse v2.0", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = if (isArabic) {
                                "جميع البيانات محفوظة محلياً ومشفّرة على جهازك. لا يضمّن التطبيق ملفات BIOS أو ألعاب محمية بحقوق النشر."
                            } else {
                                "All data is stored locally on your device. No copyrighted ROMs or BIOS files are bundled."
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
                viewModel.enableParentalLock(pin)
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
                val ok = viewModel.verifyParentalPin(pin)
                if (ok) {
                    viewModel.disableParentalLock()
                    showVerifyToDisablePin = false
                }
                ok
            }
        )
    }

    if (showGamepadDialog) {
        var defaultPadProfile by remember {
            mutableStateOf(
                GamepadProfile(
                    gameId = "global_default",
                    deadzone = settings.gamepadDeadzone,
                    sensitivity = settings.gamepadSensitivity
                )
            )
        }
        GamepadMappingDialog(
            gameTitle = "Default",
            profile = defaultPadProfile,
            connectedPads = GamepadUtils.getConnectedGamepads(context),
            liveState = LiveGamepadState(),
            controlLayoutRepository = viewModel.controlLayoutRepository,
            isArabic = isArabic,
            onUpdateProfile = {
                defaultPadProfile = it
                viewModel.saveGamepadProfile(it)
            },
            onDismiss = { showGamepadDialog = false }
        )
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        color = AccentCyan,
        modifier = Modifier.padding(top = 6.dp)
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
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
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
                colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = PrimaryPurple)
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
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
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

@Composable
private fun SliderSettingCard(
    title: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Text(text = title, style = MaterialTheme.typography.labelLarge)
            Slider(
                value = value,
                onValueChange = onValueChange,
                valueRange = valueRange,
                colors = SliderDefaults.colors(thumbColor = AccentCyan, activeTrackColor = PrimaryPurple)
            )
        }
    }
}

@Composable
private fun ChipChoiceCard(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    options: List<Pair<String, String>>,
    selectedKey: String,
    onSelect: (String) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(18.dp))
                Text(text = title, style = MaterialTheme.typography.titleMedium)
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                options.forEach { (key, label) ->
                    FilterChip(
                        selected = selectedKey == key,
                        onClick = { onSelect(key) },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PrimaryPurple,
                            selectedLabelColor = Color.White,
                            containerColor = CosmicBackground
                        )
                    )
                }
            }
        }
    }
}
