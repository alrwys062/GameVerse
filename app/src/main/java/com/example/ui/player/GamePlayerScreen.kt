package com.example.ui.player

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.ActivityInfo
import android.graphics.Bitmap
import android.hardware.input.InputManager
import android.net.Uri
import android.os.Build
import android.os.Message
import android.view.Choreographer
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.PointerIcon
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.CookieManager
import android.webkit.URLUtil
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.FilterCenterFocus
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Mouse
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ScreenLockRotation
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.UsbOff
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.data.local.BookmarkEntity
import com.example.data.local.DownloadRecordEntity
import com.example.data.model.AppSettings
import com.example.data.model.AspectRatioMode
import com.example.data.model.ControlMode
import com.example.data.model.GameControlLayout
import com.example.data.model.GamepadProfile
import com.example.data.model.GamingModeConfig
import com.example.data.model.HardwareDeviceType
import com.example.data.model.KeyboardMappingProfile
import com.example.data.model.MouseControlProfile
import com.example.data.model.SiteOverrideSettings
import com.example.data.model.VideoFilterMode
import com.example.ui.navigation.PlayerLaunchArgs
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentGold
import com.example.ui.theme.AccentGreen
import com.example.ui.theme.AccentPink
import com.example.ui.theme.CosmicBackground
import com.example.ui.theme.CosmicCard
import com.example.ui.theme.PrimaryPurple
import com.example.ui.viewmodel.GameVerseViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

private const val DESKTOP_USER_AGENT =
    "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"

private class GameVerseWebView(context: Context) : WebView(context) {
    var onGamepadKey: ((KeyEvent) -> Boolean)? = null
    var onKeyboardKey: ((KeyEvent) -> Boolean)? = null
    var onGamepadMotion: ((MotionEvent) -> Boolean)? = null
    var onMouseMotion: ((MotionEvent) -> Boolean)? = null
    var onCapturedMouseEvent: ((MotionEvent) -> Boolean)? = null

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (event != null) {
            if (onGamepadKey?.invoke(event) == true) return true
            if (onKeyboardKey?.invoke(event) == true) return true
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean {
        if (event != null) {
            if (onGamepadKey?.invoke(event) == true) return true
            if (onKeyboardKey?.invoke(event) == true) return true
        }
        return super.onKeyUp(keyCode, event)
    }

    override fun onGenericMotionEvent(event: MotionEvent?): Boolean {
        if (event != null) {
            if (onGamepadMotion?.invoke(event) == true) return true
            if (onMouseMotion?.invoke(event) == true) return true
        }
        return super.onGenericMotionEvent(event)
    }

    override fun onCapturedPointerEvent(event: MotionEvent?): Boolean {
        if (event != null && onCapturedMouseEvent?.invoke(event) == true) return true
        return super.onCapturedPointerEvent(event)
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun GamePlayerScreen(
    args: PlayerLaunchArgs,
    settings: AppSettings,
    viewModel: GameVerseViewModel,
    bookmarks: List<BookmarkEntity>,
    downloads: List<DownloadRecordEntity>,
    onExit: (elapsedSeconds: Long) -> Unit,
    onNavigateToOffline: () -> Unit
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val rootView = LocalView.current
    val scope = rememberCoroutineScope()
    val isArabic = settings.isArabicRtl
    val isOnlineSite = args.itemType == "SITE"
    val isConnected by rememberNetworkConnectivity()
    val aiState by viewModel.aiState.collectAsStateWithLifecycle()

    val isPcSite = remember(args) {
        args.requiresPcControls || BrowserSecurityHelper.isPcGameSiteUrl(args.url)
    }
    val hasNativeTouchGameUi = remember(args.url) {
        args.url.contains("playigi.com", ignoreCase = true)
    }

    val startTimeMs = remember { mutableLongStateOf(System.currentTimeMillis()) }

    var webViewRef by remember { mutableStateOf<GameVerseWebView?>(null) }
    var customFullscreenView by remember { mutableStateOf<View?>(null) }
    var customViewCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }

    // Per-site overrides, control layout, and gamepad profile
    var siteOverride by remember(args.itemId) { mutableStateOf(SiteOverrideSettings(siteId = args.itemId)) }
    var activeMode by remember(args.itemId) {
        mutableStateOf(
            when {
                isPcSite || settings.defaultControlMode == "PC" -> ControlMode.PC
                else -> ControlMode.CONSOLE
            }
        )
    }
    var controlLayout by remember(args.itemId) {
        mutableStateOf(viewModel.controlLayoutRepository.defaultLayoutFor(args.itemId, activeMode))
    }
    var gamepadProfile by remember(args.itemId) {
        mutableStateOf(
            GamepadProfile(
                gameId = args.itemId,
                leftStickAsWasd = isPcSite,
                rightStickAsMouse = isPcSite,
                deadzone = settings.gamepadDeadzone,
                sensitivity = settings.gamepadSensitivity
            )
        )
    }
    var keyboardProfile by remember(args.itemId) { mutableStateOf(KeyboardMappingProfile(gameId = args.itemId)) }
    var mouseProfile by remember(args.itemId) { mutableStateOf(MouseControlProfile(gameId = args.itemId)) }
    val globalGamingMode by viewModel.globalGamingMode.collectAsStateWithLifecycle()
    val allProfiles by viewModel.profiles.collectAsStateWithLifecycle()
    var gamingModeConfig by remember(args.itemId) { mutableStateOf(globalGamingMode) }

    var isFullscreen by remember { mutableStateOf(true) }
    var isToolbarLocked by remember(args.itemId) { mutableStateOf(false) }
    var isImmersiveCleanMode by remember(args.itemId) { mutableStateOf(false) }
    var isHudVisible by remember(args.itemId) { mutableStateOf(true) }
    var hudInteractionTick by remember { mutableIntStateOf(0) }
    var isDesktopMode by remember(args.itemId) { mutableStateOf(settings.defaultDesktopMode || isPcSite) }
    var isKeepScreenOn by remember { mutableStateOf(settings.keepScreenOn) }
    var isAutoRotate by remember { mutableStateOf(settings.autoRotateInPlayer) }
    var forceLandscape by remember(args.itemId) { mutableStateOf(isPcSite) }
    var isMuted by remember { mutableStateOf(!settings.soundEnabled) }
    var isPointerCaptured by remember { mutableStateOf(false) }
    var disconnectedDeviceNotice by remember { mutableStateOf<String?>(null) }

    val allConnectedDevices by viewModel.connectedDevices.collectAsStateWithLifecycle()
    var connectedPads by remember { mutableStateOf(GamepadUtils.getConnectedGamepads(context)) }
    var liveGamepadState by remember { mutableStateOf(LiveGamepadState()) }
    var showVirtualGamepad by remember(args.itemId) {
        val hasPad = connectedPads.isNotEmpty()
        mutableStateOf((args.itemType == "OFFLINE" || (isPcSite && !hasNativeTouchGameUi)) && !(hasPad && settings.autoHideTouchOnGamepad))
    }
    var isEditLayoutMode by remember { mutableStateOf(false) }
    var isTouchLocked by remember { mutableStateOf(false) }

    // Visual, speed, FPS, capture states
    var videoFilter by remember {
        mutableStateOf(runCatching { VideoFilterMode.valueOf(settings.videoFilter) }.getOrDefault(VideoFilterMode.NONE))
    }
    var aspectRatio by remember {
        mutableStateOf(runCatching { AspectRatioMode.valueOf(settings.aspectRatio) }.getOrDefault(AspectRatioMode.FIT))
    }
    var speedMultiplier by remember { mutableFloatStateOf(1.0f) }
    var currentFps by remember { mutableIntStateOf(60) }
    val screenRecorder = remember(context) { WebViewScreenRecorder(context) }
    var isRecording by remember { mutableStateOf(false) }
    var shareReadyUri by remember { mutableStateOf<Pair<Uri, String>?>(null) }

    // Browser multi-tab & dialogs state
    var tabs by remember(args.itemId) { mutableStateOf(listOf(BrowserTab(args.itemId, args.title, args.url))) }
    var activeTabId by remember(args.itemId) { mutableStateOf(args.itemId) }
    var textZoomPercent by remember { mutableIntStateOf(100) }
    var findInPageVisible by remember { mutableStateOf(false) }
    var findQuery by remember { mutableStateOf("") }

    var showMoreToolsDialog by remember { mutableStateOf(false) }
    var showTabsDialog by remember { mutableStateOf(false) }
    var showBookmarksDialog by remember { mutableStateOf(false) }
    var showDownloadsDialog by remember { mutableStateOf(false) }
    var showSiteOverrideDialog by remember { mutableStateOf(false) }
    var showGamepadDialog by remember { mutableStateOf(false) }
    var showAiDialog by remember { mutableStateOf(false) }
    var unsafeUrlPrompt by remember { mutableStateOf<String?>(null) }

    var loadProgress by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(true) }
    var retryAttempts by remember { mutableIntStateOf(0) }
    var pageErrorMessage by remember { mutableStateOf<String?>(null) }
    var statusNotice by remember { mutableStateOf<String?>(null) }

    val assetLoader = remember(context) { GameWebViewAssetHelper.createAssetLoader(context) }

    fun persistPerGamePlayerState(
        locked: Boolean = isToolbarLocked,
        showControls: Boolean? = showVirtualGamepad,
        cleanMode: Boolean = isImmersiveCleanMode
    ) {
        val updated = siteOverride.copy(
            toolbarLocked = locked,
            showVirtualControls = showControls,
            immersiveCleanMode = cleanMode
        )
        siteOverride = updated
        viewModel.saveSiteOverride(updated)
    }

    fun lockToolbarAndHide(cleanMode: Boolean = isImmersiveCleanMode) {
        isToolbarLocked = true
        isImmersiveCleanMode = cleanMode
        isHudVisible = false
        isEditLayoutMode = false
        findInPageVisible = false
        if (cleanMode) isFullscreen = true
        persistPerGamePlayerState(locked = true, cleanMode = cleanMode)
    }

    fun unlockToolbarAndShow() {
        isToolbarLocked = false
        isImmersiveCleanMode = false
        isHudVisible = true
        hudInteractionTick++
        persistPerGamePlayerState(locked = false, cleanMode = false)
    }

    // Load saved layout, gamepad, keyboard, mouse, assigned profile, and gaming mode per game
    LaunchedEffect(args.itemId) {
        val loadedOverride = viewModel.loadSiteOverride(args.itemId)
        siteOverride = loadedOverride
        val assignedProfile = allProfiles.firstOrNull {
            it.id == (loadedOverride.assignedProfileId ?: settings.activeProfileId)
        }
        val effectiveGm = loadedOverride.gamingMode ?: assignedProfile?.gamingMode ?: globalGamingMode
        gamingModeConfig = effectiveGm

        val resolvedMode = when (loadedOverride.controlMode) {
            "PC" -> ControlMode.PC
            "CONSOLE" -> ControlMode.CONSOLE
            else -> when {
                isPcSite || settings.defaultControlMode == "PC" -> ControlMode.PC
                assignedProfile != null -> assignedProfile.controlMode
                else -> ControlMode.CONSOLE
            }
        }
        activeMode = resolvedMode
        val loadedLayout = viewModel.loadControlLayout(args.itemId, resolvedMode)
        controlLayout = loadedLayout.copy(
            globalScale = if (loadedLayout.globalScale == 1f) (assignedProfile?.touchScale ?: settings.controlScale) else loadedLayout.globalScale,
            globalAlpha = if (loadedLayout.globalAlpha == 0.88f) (assignedProfile?.touchAlpha ?: settings.controlAlpha) else loadedLayout.globalAlpha,
            isLayoutLocked = loadedLayout.isLayoutLocked || effectiveGm.lockControlLayout
        )
        gamepadProfile = viewModel.loadGamepadProfile(args.itemId, resolvedMode == ControlMode.PC)
        keyboardProfile = viewModel.loadKeyboardProfile(args.itemId)
        mouseProfile = viewModel.loadMouseProfile(args.itemId)
        loadedOverride.desktopMode?.let { isDesktopMode = it }
        isMuted = loadedOverride.muted || !settings.soundEnabled
        when (loadedOverride.orientation) {
            "LANDSCAPE" -> forceLandscape = true
            "PORTRAIT" -> forceLandscape = false
        }
        isFullscreen = effectiveGm.fullscreenEnabled
        isToolbarLocked = loadedOverride.toolbarLocked || effectiveGm.hideToolbar
        isImmersiveCleanMode = loadedOverride.immersiveCleanMode || effectiveGm.hideMenusAndBadges
        if (isToolbarLocked || isImmersiveCleanMode) {
            isHudVisible = false
            isFullscreen = true
        }
        val explicitTouch = loadedOverride.showVirtualControls
        if (explicitTouch != null) {
            showVirtualGamepad = explicitTouch
        } else if (effectiveGm.hideTouchControls || (effectiveGm.gamepadWithoutTouch && connectedPads.isNotEmpty())) {
            showVirtualGamepad = false
        }
    }

    fun finishSessionAndExit() {
        screenRecorder.release()
        val elapsed = ((System.currentTimeMillis() - startTimeMs.longValue) / 1000L).coerceAtLeast(1L)
        onExit(elapsed)
    }

    fun injectHelperScript(wv: WebView?) {
        WebGlStabilityHelper.injectFallback(wv)
        val script = """
            (function(){
                if (!window.__gvHelpersReady) {
                    window.__gvHelpersReady = true;
                    window.__gvSpeed = $speedMultiplier;
                    var origRaf = window.requestAnimationFrame.bind(window);
                    var virtNow = performance.now();
                    var lastReal = virtNow;
                    window.__gvOrigNow = performance.now.bind(performance);
                    performance.now = function() {
                        var real = window.__gvOrigNow();
                        virtNow += (real - lastReal) * (window.__gvSpeed || 1);
                        lastReal = real;
                        return virtNow;
                    };
                    if (!Element.prototype.requestPointerLock) {
                        Element.prototype.requestPointerLock = function(){};
                    }
                    window.__gvMouseX = window.innerWidth / 2;
                    window.__gvMouseY = window.innerHeight / 2;
                    window.__gvMoveMouse = function(dx, dy) {
                        window.__gvMouseX = Math.max(0, Math.min(window.innerWidth, window.__gvMouseX + dx));
                        window.__gvMouseY = Math.max(0, Math.min(window.innerHeight, window.__gvMouseY + dy));
                        var target = document.pointerLockElement || document.querySelector('canvas') || document.body;
                        if (target) {
                            target.dispatchEvent(new MouseEvent('mousemove', {
                                clientX: window.__gvMouseX,
                                clientY: window.__gvMouseY,
                                movementX: dx,
                                movementY: dy,
                                bubbles: true
                            }));
                        }
                    };
                    window.__gvMouseBtn = function(btn, down) {
                        var target = document.pointerLockElement || document.querySelector('canvas') || document.body;
                        if (target) {
                            target.dispatchEvent(new MouseEvent(down ? 'mousedown' : 'mouseup', {
                                button: btn,
                                buttons: down ? (btn === 0 ? 1 : 2) : 0,
                                clientX: window.__gvMouseX,
                                clientY: window.__gvMouseY,
                                bubbles: true
                            }));
                        }
                    };
                    window.__gvSetMuted = function(m) {
                        document.querySelectorAll('audio,video').forEach(function(el){ el.muted = m; });
                    };
                }
                window.__gvSetMuted && window.__gvSetMuted($isMuted);
            })();
        """.trimIndent()
        wv?.evaluateJavascript(script, null)
    }

    fun dispatchKeyToGame(androidKeyCode: Int, jsKey: String, jsCode: String, isDown: Boolean) {
        val wv = webViewRef ?: return
        val action = if (isDown) KeyEvent.ACTION_DOWN else KeyEvent.ACTION_UP
        wv.dispatchKeyEvent(KeyEvent(action, androidKeyCode))
        val eventName = if (isDown) "keydown" else "keyup"
        val keyCodeNum = mapJsKeyCode(jsKey)
        val escapedKey = if (jsKey == "'") "\\'" else jsKey
        val script = """
            (function(){
                var ev = new KeyboardEvent('$eventName', {
                    key: '$escapedKey',
                    code: '$jsCode',
                    keyCode: $keyCodeNum,
                    which: $keyCodeNum,
                    bubbles: true,
                    cancelable: true
                });
                document.dispatchEvent(ev);
                window.dispatchEvent(ev);
                var c = document.querySelector('canvas');
                if (c) c.dispatchEvent(ev);
            })();
        """.trimIndent()
        wv.evaluateJavascript(script, null)
    }

    fun dispatchMouseDelta(dx: Float, dy: Float) {
        webViewRef?.evaluateJavascript("window.__gvMoveMouse && window.__gvMoveMouse($dx, $dy);", null)
    }

    fun dispatchMouseButton(buttonIndex: Int, isDown: Boolean) {
        webViewRef?.evaluateJavascript("window.__gvMouseBtn && window.__gvMouseBtn($buttonIndex, $isDown);", null)
    }

    fun dispatchMouseWheel(deltaY: Float) {
        val script = """
            (function(){
                var target = document.pointerLockElement || document.querySelector('canvas') || document.body;
                if (target) {
                    target.dispatchEvent(new WheelEvent('wheel', { deltaY: ${-deltaY * 40f}, bubbles: true }));
                }
            })();
        """.trimIndent()
        webViewRef?.evaluateJavascript(script, null)
    }

    fun togglePointerCaptureMode() {
        val wv = webViewRef ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (isPointerCaptured) {
                wv.releasePointerCapture()
                isPointerCaptured = false
                statusNotice = if (isArabic) "تم تحرير مؤشر الماوس" else "Mouse capture released"
            } else {
                wv.requestFocus()
                wv.requestPointerCapture()
                isPointerCaptured = true
                statusNotice = if (isArabic) "تم تفعيل وضع FPS Capture للماوس (Alt+M للإلغاء)" else "FPS Mouse Capture active (Alt+M to release)"
            }
        } else {
            statusNotice = if (isArabic) "ميزة حصر الماوس تتطلب Android 8+" else "Pointer capture requires Android 8+"
        }
    }

    val gamepadProcessor = remember(args.itemId) {
        GamepadInputProcessor(
            onKeyMapped = { code, jsKey, jsCode, mouseAct, down ->
                when (mouseAct) {
                    "LEFT_CLICK" -> dispatchMouseButton(0, down)
                    "RIGHT_CLICK" -> dispatchMouseButton(2, down)
                    else -> dispatchKeyToGame(code, jsKey, jsCode, down)
                }
            },
            onMouseLookDelta = ::dispatchMouseDelta,
            onLiveStateChanged = { state ->
                liveGamepadState = state
                val padCount = if (gamepadProfile.multiControllerEnabled) connectedPads.size.coerceAtLeast(1) else 1
                webViewRef?.evaluateJavascript(GamepadUtils.buildGamepadApiSyncScript(state, padCount), null)
            }
        )
    }

    val keyboardProcessor = remember(args.itemId) {
        KeyboardInputProcessor(
            onKeyMapped = { code, jsKey, jsCode, mouseAct, down ->
                when (mouseAct) {
                    "LEFT_CLICK" -> dispatchMouseButton(0, down)
                    "RIGHT_CLICK" -> dispatchMouseButton(2, down)
                    else -> dispatchKeyToGame(code, jsKey, jsCode, down)
                }
            },
            onToggleHudShortcut = {
                if (isToolbarLocked) unlockToolbarAndShow() else lockToolbarAndHide(cleanMode = isImmersiveCleanMode)
            },
            onToggleMouseCaptureShortcut = ::togglePointerCaptureMode
        )
    }

    val mouseProcessor = remember(args.itemId) {
        MouseInputProcessor(
            onMouseMoveDelta = ::dispatchMouseDelta,
            onMouseButtonAction = { action, down ->
                when (action) {
                    "LEFT_CLICK" -> dispatchMouseButton(0, down)
                    "RIGHT_CLICK" -> dispatchMouseButton(2, down)
                    "MIDDLE_CLICK", "KEY_R" -> dispatchKeyToGame(KeyEvent.KEYCODE_R, "r", "KeyR", down)
                    "KEY_SPACE" -> dispatchKeyToGame(KeyEvent.KEYCODE_SPACE, " ", "Space", down)
                    "KEY_E" -> dispatchKeyToGame(KeyEvent.KEYCODE_E, "e", "KeyE", down)
                }
            },
            onMouseWheel = ::dispatchMouseWheel
        )
    }

    // Track previous external device count to raise a non-blocking alert when a device disconnects mid-game
    var prevExternalCount by remember(args.itemId) { mutableIntStateOf(allConnectedDevices.size) }
    LaunchedEffect(allConnectedDevices) {
        viewModel.refreshConnectedDevices()
        val nowCount = allConnectedDevices.size
        if (nowCount < prevExternalCount && settings.disconnectAlertEnabled) {
            disconnectedDeviceNotice = if (isArabic) {
                "تم فصل جهاز تحكم خارجي — يمكنك إعادة توصيله دون إغلاق اللعبة"
            } else {
                "External input device disconnected — reconnect anytime without closing game"
            }
        } else if (nowCount > prevExternalCount) {
            disconnectedDeviceNotice = null
        }
        prevExternalCount = nowCount
    }

    // InputManager hot-plug listener for Bluetooth / USB controllers, keyboards & mice
    DisposableEffect(context) {
        val im = context.getSystemService(Context.INPUT_SERVICE) as? InputManager
        val listener = object : InputManager.InputDeviceListener {
            private fun syncDevices(added: Boolean? = null) {
                viewModel.refreshConnectedDevices()
                val pads = GamepadUtils.getConnectedGamepads(context)
                connectedPads = pads
                val allExt = ExternalDeviceScanner.scanAllConnectedDevices(context)
                if (added == true && allExt.isNotEmpty()) {
                    disconnectedDeviceNotice = null
                    val latest = allExt.first()
                    statusNotice = if (isArabic) "تم التوصيل: ${latest.name}" else "Connected: ${latest.name}"
                    if ((settings.autoHideTouchOnGamepad || gamingModeConfig.gamepadWithoutTouch) && pads.isNotEmpty() && !isEditLayoutMode) {
                        showVirtualGamepad = false
                    }
                } else if (added == false) {
                    if (settings.disconnectAlertEnabled) {
                        disconnectedDeviceNotice = if (isArabic) {
                            "تم فصل الجهاز الخارجي — أعد توصيله عبر البلوتوث أو USB دون إغلاق اللعبة"
                        } else {
                            "External device disconnected — reconnect Bluetooth/USB without exiting"
                        }
                    }
                    val allowAutoRestore = siteOverride.showVirtualControls ?: !hasNativeTouchGameUi
                    if (pads.isEmpty() && allowAutoRestore && (args.itemType == "OFFLINE" || isPcSite)) {
                        showVirtualGamepad = true
                    }
                }
            }
            override fun onInputDeviceAdded(deviceId: Int) = syncDevices(true)
            override fun onInputDeviceRemoved(deviceId: Int) = syncDevices(false)
            override fun onInputDeviceChanged(deviceId: Int) = syncDevices(null)
        }
        im?.registerInputDeviceListener(listener, null)
        onDispose { im?.unregisterInputDeviceListener(listener) }
    }

    // Optional real FPS counter via Choreographer
    DisposableEffect(settings.showFpsCounter) {
        if (!settings.showFpsCounter) {
            onDispose { }
        } else {
            var frameCount = 0
            var lastNs = System.nanoTime()
            val callback = object : Choreographer.FrameCallback {
                override fun doFrame(frameTimeNanos: Long) {
                    frameCount++
                    val elapsed = frameTimeNanos - lastNs
                    if (elapsed >= 1_000_000_000L) {
                        currentFps = ((frameCount * 1_000_000_000L) / elapsed).toInt().coerceIn(1, 120)
                        frameCount = 0
                        lastNs = frameTimeNanos
                    }
                    Choreographer.getInstance().postFrameCallback(this)
                }
            }
            Choreographer.getInstance().postFrameCallback(callback)
            onDispose { Choreographer.getInstance().removeFrameCallback(callback) }
        }
    }

    // Auto-hide HUD after 3 seconds of inactivity (paused when editing layout or dialogs open)
    val anyDialogOpen = showMoreToolsDialog || showGamepadDialog || showAiDialog ||
        showSiteOverrideDialog || showTabsDialog || showBookmarksDialog || showDownloadsDialog
    LaunchedEffect(isHudVisible, hudInteractionTick, isEditLayoutMode, anyDialogOpen, isToolbarLocked) {
        if (isHudVisible && !isEditLayoutMode && !anyDialogOpen && !isToolbarLocked) {
            delay(3000L)
            isHudVisible = false
        }
    }

    // Back handler
    BackHandler {
        val customCb = customViewCallback
        val wv = webViewRef
        when {
            isTouchLocked -> statusNotice = if (isArabic) "انقر مرتين على زر القفل لفتحه" else "Double-tap unlock pill"
            isEditLayoutMode -> isEditLayoutMode = false
            customFullscreenView != null && customCb != null -> {
                customCb.onCustomViewHidden()
                customFullscreenView = null
                customViewCallback = null
            }
            wv != null && wv.canGoBack() -> wv.goBack()
            else -> finishSessionAndExit()
        }
    }

    // System bars, keep screen on, orientation lock
    LaunchedEffect(isFullscreen, isKeepScreenOn, isAutoRotate, forceLandscape) {
        val window = activity?.window ?: return@LaunchedEffect
        val controller = WindowCompat.getInsetsController(window, rootView)
        if (isFullscreen) {
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
        if (isKeepScreenOn) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        activity.requestedOrientation = when {
            forceLandscape -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            isAutoRotate -> ActivityInfo.SCREEN_ORIENTATION_SENSOR
            else -> ActivityInfo.SCREEN_ORIENTATION_LOCKED
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            screenRecorder.release()
            activity?.window?.let { window ->
                WindowCompat.getInsetsController(window, rootView).show(WindowInsetsCompat.Type.systemBars())
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            webViewRef?.apply {
                stopLoading()
                destroy()
            }
        }
    }

    LaunchedEffect(statusNotice) {
        if (statusNotice != null) {
            delay(3000L)
            statusNotice = null
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .onPreviewKeyEvent { keyEvent ->
                val native = keyEvent.nativeKeyEvent
                when {
                    gamepadProcessor.handleKeyEvent(native, gamepadProfile) -> true
                    keyboardProcessor.handleKeyEvent(native, keyboardProfile) -> true
                    else -> {
                        val kc = native.keyCode
                        if (kc != KeyEvent.KEYCODE_BACK && kc != KeyEvent.KEYCODE_VOLUME_UP && kc != KeyEvent.KEYCODE_VOLUME_DOWN) {
                            webViewRef?.dispatchKeyEvent(native)
                        }
                        false
                    }
                }
            }
    ) {
        val showOfflineScreen = isOnlineSite && (!isConnected || pageErrorMessage != null)

        if (!showOfflineScreen) {
            val containerModifier = when (aspectRatio) {
                AspectRatioMode.RATIO_4_3 -> Modifier.aspectRatio(4f / 3f).fillMaxSize()
                AspectRatioMode.RATIO_16_9 -> Modifier.aspectRatio(16f / 9f).fillMaxSize()
                AspectRatioMode.FIT, AspectRatioMode.STRETCH -> Modifier.fillMaxSize()
            }

            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                AndroidView(
                    modifier = containerModifier,
                    factory = { ctx ->
                        GameVerseWebView(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                            val useSw = settings.batterySaverMode || settings.performanceQuality == "SAVER"
                            setLayerType(if (useSw) View.LAYER_TYPE_SOFTWARE else View.LAYER_TYPE_HARDWARE, null)
                            isFocusable = true
                            isFocusableInTouchMode = true

                            onGamepadKey = { ev -> gamepadProcessor.handleKeyEvent(ev, gamepadProfile) }
                            onKeyboardKey = { ev -> keyboardProcessor.handleKeyEvent(ev, keyboardProfile) }
                            onGamepadMotion = { ev -> gamepadProcessor.handleMotionEvent(ev, gamepadProfile) }
                            onMouseMotion = { ev -> mouseProcessor.handleGenericMotion(ev, mouseProfile) }
                            onCapturedMouseEvent = { ev -> mouseProcessor.handleCapturedPointerEvent(ev, mouseProfile) }

                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && mouseProfile.hideCursorInGame) {
                                pointerIcon = PointerIcon.getSystemIcon(ctx, PointerIcon.TYPE_NULL)
                            }

                            val appSettings = settings
                            this.settings.apply {
                                javaScriptEnabled = true
                                domStorageEnabled = true
                                databaseEnabled = true
                                mediaPlaybackRequiresUserGesture = false
                                useWideViewPort = true
                                loadWithOverviewMode = true
                                builtInZoomControls = true
                                displayZoomControls = false
                                textZoom = textZoomPercent
                                cacheMode = if (appSettings.cacheBoostEnabled) WebSettings.LOAD_DEFAULT else WebSettings.LOAD_NO_CACHE
                                setSupportMultipleWindows(true)
                                javaScriptCanOpenWindowsAutomatically = !appSettings.blockPopups
                                mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                                allowFileAccess = false
                                allowContentAccess = true
                                if (isDesktopMode) userAgentString = DESKTOP_USER_AGENT
                            }

                            CookieManager.getInstance().setAcceptCookie(true)
                            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)

                            setDownloadListener { dlUrl, _, contentDisposition, mimeType, _ ->
                                val fileName = URLUtil.guessFileName(dlUrl, contentDisposition, mimeType)
                                statusNotice = if (isArabic) "جاري تنزيل: $fileName" else "Downloading: $fileName"
                                scope.launch(Dispatchers.IO) {
                                    runCatching {
                                        val dir = File(ctx.filesDir, "downloads").apply { mkdirs() }
                                        val dest = File(dir, fileName)
                                        val conn = (URL(dlUrl).openConnection() as HttpURLConnection).apply {
                                            connectTimeout = 12_000
                                            readTimeout = 20_000
                                        }
                                        conn.inputStream.use { input ->
                                            dest.outputStream().use { out -> input.copyTo(out) }
                                        }
                                        viewModel.addDownloadRecord(fileName, dlUrl, dest.absolutePath, dest.length(), "مكتمل")
                                        withContext(Dispatchers.Main) {
                                            statusNotice = if (isArabic) "اكتمل التنزيل: $fileName" else "Downloaded: $fileName"
                                        }
                                    }.onFailure {
                                        withContext(Dispatchers.Main) {
                                            statusNotice = if (isArabic) "فشل التنزيل" else "Download failed"
                                        }
                                    }
                                }
                            }

                            webViewClient = object : WebViewClient() {
                                override fun shouldInterceptRequest(view: WebView?, request: WebResourceRequest?): WebResourceResponse? {
                                    val uri = request?.url ?: return null
                                    if (uri.host == "appassets.androidplatform.net") {
                                        return assetLoader.shouldInterceptRequest(uri)
                                    }
                                    if (settings.adBlockerEnabled && isOnlineSite && BrowserSecurityHelper.shouldBlockAdRequest(uri.toString())) {
                                        return BrowserSecurityHelper.emptyBlockedResponse()
                                    }
                                    return super.shouldInterceptRequest(view, request)
                                }

                                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                                    val targetUrl = request?.url?.toString() ?: return false
                                    if (CustomTabsHelper.requiresExternalCustomTab(targetUrl)) {
                                        CustomTabsHelper.openInCustomTab(ctx, targetUrl)
                                        return true
                                    }
                                    if (settings.safeBrowsingEnabled && BrowserSecurityHelper.isUnsafeUrl(targetUrl)) {
                                        unsafeUrlPrompt = targetUrl
                                        return true
                                    }
                                    if (!targetUrl.startsWith("http://") && !targetUrl.startsWith("https://")) {
                                        return true
                                    }
                                    return false
                                }

                                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                    isLoading = true
                                    pageErrorMessage = null
                                    WebGlStabilityHelper.injectFallback(view)
                                }

                                override fun onPageFinished(view: WebView?, url: String?) {
                                    isLoading = false
                                    loadProgress = 100
                                    retryAttempts = 0
                                    injectHelperScript(view)
                                    val currentUrl = url ?: return
                                    tabs = tabs.map {
                                        if (it.id == activeTabId) it.copy(url = currentUrl, title = view?.title?.takeIf { t -> t.isNotBlank() } ?: it.title)
                                        else it
                                    }
                                }

                                override fun onReceivedError(view: WebView?, request: WebResourceRequest?, error: WebResourceError?) {
                                    if (request?.isForMainFrame == true && isOnlineSite) {
                                        val code = error?.errorCode ?: 0
                                        if (settings.autoRetryOnFailure && retryAttempts < 1 && isConnected) {
                                            retryAttempts++
                                            view?.reload()
                                            return
                                        }
                                        if (code == ERROR_HOST_LOOKUP || code == ERROR_CONNECT || code == ERROR_TIMEOUT) {
                                            pageErrorMessage = error?.description?.toString()
                                        }
                                    }
                                }
                            }

                            webChromeClient = object : WebChromeClient() {
                                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                    loadProgress = newProgress
                                    if (newProgress >= 100) isLoading = false
                                }

                                override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                                    customFullscreenView = view
                                    customViewCallback = callback
                                }

                                override fun onHideCustomView() {
                                    customFullscreenView = null
                                    customViewCallback = null
                                }

                                override fun onCreateWindow(view: WebView?, isDialog: Boolean, isUserGesture: Boolean, resultMsg: Message?): Boolean {
                                    val targetUrl = view?.hitTestResult?.extra
                                    if (targetUrl != null && CustomTabsHelper.requiresExternalCustomTab(targetUrl)) {
                                        CustomTabsHelper.openInCustomTab(ctx, targetUrl)
                                        return false
                                    }
                                    if (settings.blockPopups) {
                                        statusNotice = if (isArabic) "تم حظر نافذة منبثقة" else "Popup blocked"
                                        return false
                                    }
                                    if (targetUrl != null && isUserGesture) {
                                        view.loadUrl(targetUrl)
                                    }
                                    return false
                                }
                            }

                            WebGlStabilityHelper.attachDocumentStartGuard(this)
                            webViewRef = this
                            if (CustomTabsHelper.requiresExternalCustomTab(args.url)) {
                                CustomTabsHelper.openInCustomTab(ctx, args.url)
                            } else {
                                loadUrl(args.url)
                            }
                        }
                    },
                    update = { wv ->
                        val defaultUa = WebSettings.getDefaultUserAgent(wv.context)
                        val desiredUa = if (isDesktopMode) DESKTOP_USER_AGENT else defaultUa
                        if (wv.settings.userAgentString != desiredUa) {
                            wv.settings.userAgentString = desiredUa
                            wv.reload()
                        }
                        if (wv.settings.textZoom != textZoomPercent) {
                            wv.settings.textZoom = textZoomPercent
                        }
                        wv.evaluateJavascript("window.__gvSetMuted && window.__gvSetMuted($isMuted);", null)
                    }
                )

                // Visual Filter Overlay (non-intercepting)
                if (videoFilter != VideoFilterMode.NONE) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        when (videoFilter) {
                            VideoFilterMode.CRT -> {
                                var y = 0f
                                while (y < size.height) {
                                    drawLine(
                                        color = Color.Black.copy(alpha = 0.22f),
                                        start = Offset(0f, y),
                                        end = Offset(size.width, y),
                                        strokeWidth = 2f
                                    )
                                    y += 6f
                                }
                            }
                            VideoFilterMode.RETRO -> drawRect(Color(0x1AFFB347))
                            VideoFilterMode.SMOOTH -> drawRect(Color(0x0AFFFFFF))
                            VideoFilterMode.NONE -> Unit
                        }
                    }
                }
            }
        } else {
            OfflineFallbackOverlay(
                isArabic = isArabic,
                onGoToOffline = onNavigateToOffline,
                onRetry = {
                    pageErrorMessage = null
                    webViewRef?.reload()
                },
                onOpenChrome = { CustomTabsHelper.openInCustomTab(context, args.url) },
                onBack = ::finishSessionAndExit
            )
        }

        // Fullscreen custom HTML5 video container
        customFullscreenView?.let { fsView ->
            AndroidView(
                factory = { fsCtx ->
                    FrameLayout(fsCtx).apply {
                        setBackgroundColor(android.graphics.Color.BLACK)
                        (fsView.parent as? ViewGroup)?.removeView(fsView)
                        addView(fsView, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        // Virtual Touch Controls Overlay
        if (showVirtualGamepad && !showOfflineScreen && !isTouchLocked) {
            VirtualGamepadOverlay(
                layout = controlLayout,
                isEditMode = isEditLayoutMode,
                hapticEnabled = settings.hapticFeedbackEnabled,
                isArabic = isArabic,
                onUpdateLayout = { controlLayout = it },
                onSelectPreset = { preset ->
                    controlLayout = viewModel.controlLayoutRepository.layoutForPreset(args.itemId, preset)
                    activeMode = controlLayout.mode
                    statusNotice = if (isArabic) "تم تطبيق: ${preset.arabicLabel}" else "Applied: ${preset.englishLabel}"
                },
                onSaveLayout = { updated ->
                    viewModel.saveControlLayout(updated)
                    statusNotice = if (isArabic) "تم حفظ تخطيط التحكم لهذه اللعبة" else "Control layout saved"
                },
                onResetLayout = {
                    scope.launch {
                        controlLayout = viewModel.resetControlLayout(args.itemId, activeMode)
                    }
                },
                onExitEditMode = { isEditLayoutMode = false },
                onDispatchKey = ::dispatchKeyToGame,
                onMouseLookDelta = ::dispatchMouseDelta,
                onMouseButton = ::dispatchMouseButton
            )
        }

        // FPS & Recording Badges (hidden in clean immersive mode unless recording)
        if (!isImmersiveCleanMode || isRecording) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .padding(start = 12.dp, top = 62.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (settings.showFpsCounter && !isImmersiveCleanMode) {
                    Surface(shape = RoundedCornerShape(10.dp), color = CosmicBackground.copy(alpha = 0.78f)) {
                        Text(
                            text = "$currentFps FPS",
                            color = AccentGreen,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                if (isRecording) {
                    Surface(shape = RoundedCornerShape(10.dp), color = AccentPink.copy(alpha = 0.85f)) {
                        Text(
                            text = if (isArabic) "● جاري التسجيل" else "● REC",
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        if (isLoading && !showOfflineScreen && loadProgress in 1..99) {
            LinearProgressIndicator(
                progress = { loadProgress / 100f },
                color = AccentCyan,
                trackColor = Color.Transparent,
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .height(3.dp)
            )
        }

        // Screen Touch Lock Overlay
        if (isTouchLocked) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.12f))
                    .pointerInput(Unit) { detectTapGestures { } }
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = CosmicBackground.copy(alpha = 0.9f),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 24.dp)
                        .pointerInput(Unit) {
                            detectTapGestures(onDoubleTap = {
                                isTouchLocked = false
                                statusNotice = if (isArabic) "تم فتح قفل الشاشة" else "Screen unlocked"
                            })
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.LockOpen, contentDescription = null, tint = AccentGold)
                        Text(
                            text = if (isArabic) "الشاشة مقفلة — انقر مرتين للفتح" else "Locked — Double-tap to unlock",
                            color = Color.White
                        )
                    }
                }
            }
        }

        // Non-blocking External Device Disconnect Alert
        disconnectedDeviceNotice?.let { disconnectMsg ->
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = CosmicCard.copy(alpha = 0.96f),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 78.dp, start = 16.dp, end = 16.dp)
                    .testTag("disconnect_alert_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.UsbOff, contentDescription = null, tint = AccentPink, modifier = Modifier.size(20.dp))
                    Text(
                        text = disconnectMsg,
                        color = Color.White,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = {
                        viewModel.refreshConnectedDevices()
                        connectedPads = GamepadUtils.getConnectedGamepads(context)
                        if (allConnectedDevices.isNotEmpty() || connectedPads.isNotEmpty()) {
                            disconnectedDeviceNotice = null
                            statusNotice = if (isArabic) "تمت إعادة الاتصال ✓" else "Reconnected ✓"
                        }
                    }) {
                        Text(if (isArabic) "فحص" else "Scan", color = AccentGreen)
                    }
                    TextButton(onClick = {
                        showVirtualGamepad = true
                        disconnectedDeviceNotice = null
                    }) {
                        Text(if (isArabic) "لمس" else "Touch", color = AccentCyan)
                    }
                }
            }
        }

        // Status / Share Toast Banner
        statusNotice?.let { msg ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CosmicCard.copy(alpha = 0.94f),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 24.dp, start = 16.dp, end = 16.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(text = msg, color = AccentGold, style = MaterialTheme.typography.labelLarge)
                    shareReadyUri?.let { (uri, mime) ->
                        TextButton(onClick = {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = mime
                                putExtra(Intent.EXTRA_STREAM, uri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, args.title))
                            shareReadyUri = null
                        }) {
                            Text(if (isArabic) "مشاركة" else "Share", color = AccentCyan)
                        }
                    }
                }
            }
        }

        // Floating HUD Toolbar (Scrollable without clipping; never pops up when locked or on accidental edge touch)
        if (!isTouchLocked) {
            if (isToolbarLocked) {
                // Small unobtrusive floating Lock button that unlocks & shows toolbar on tap
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = 4.dp)
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { unlockToolbarAndShow() }
                        .testTag("floating_toolbar_unlock_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = CircleShape,
                        color = CosmicBackground.copy(alpha = if (isImmersiveCleanMode) 0.48f else 0.72f),
                        shadowElevation = 4.dp
                    ) {
                        Box(
                            modifier = Modifier.size(34.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = if (isArabic) "فتح شريط التحكم" else "Unlock Control Bar",
                                tint = AccentGold,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    AnimatedVisibility(visible = isHudVisible) {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = CosmicBackground.copy(alpha = 0.90f),
                            shadowElevation = 6.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                HudIconButton(Icons.Default.Close, if (isArabic) "إغلاق" else "Close", AccentPink, { finishSessionAndExit() }, "player_close_button")
                                HudIconButton(Icons.AutoMirrored.Filled.ArrowBack, if (isArabic) "رجوع" else "Back", Color.White, {
                                    hudInteractionTick++
                                    val wv = webViewRef
                                    if (wv != null && wv.canGoBack()) wv.goBack() else finishSessionAndExit()
                                })
                                if (isOnlineSite) {
                                    HudIconButton(Icons.AutoMirrored.Filled.ArrowForward, if (isArabic) "تقدم" else "Forward", Color.White, {
                                        hudInteractionTick++
                                        val wv = webViewRef
                                        if (wv != null && wv.canGoForward()) wv.goForward()
                                    }, "player_forward_button")
                                }
                                HudIconButton(Icons.Default.Refresh, if (isArabic) "تحديث" else "Reload", Color.White, {
                                    hudInteractionTick++
                                    pageErrorMessage = null
                                    webViewRef?.reload()
                                })
                                HudIconButton(
                                    icon = Icons.Default.Mouse,
                                    label = if (isArabic) "ماوس FPS" else "Capture",
                                    tint = if (isPointerCaptured) AccentGreen else Color.White,
                                    onClick = {
                                        hudInteractionTick++
                                        togglePointerCaptureMode()
                                    },
                                    testTag = "player_mouse_capture_button"
                                )
                                HudIconButton(
                                    icon = if (showVirtualGamepad) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                    label = if (showVirtualGamepad) {
                                        if (isArabic) "إخفاء الأزرار" else "Hide Pad"
                                    } else {
                                        if (isArabic) "إظهار الأزرار" else "Show Pad"
                                    },
                                    tint = if (showVirtualGamepad) AccentCyan else Color.White.copy(alpha = 0.72f),
                                    onClick = {
                                        hudInteractionTick++
                                        val nextVisible = !showVirtualGamepad
                                        showVirtualGamepad = nextVisible
                                        if (!nextVisible) isEditLayoutMode = false
                                        persistPerGamePlayerState(showControls = nextVisible)
                                    },
                                    testTag = "player_gamepad_toggle"
                                )
                                HudIconButton(
                                    icon = Icons.Default.Lock,
                                    label = if (isArabic) "قفل الشريط" else "Lock Bar",
                                    tint = AccentGold,
                                    onClick = { lockToolbarAndHide(cleanMode = false) },
                                    testTag = "player_lock_toolbar_button"
                                )
                                HudIconButton(
                                    icon = Icons.Default.FilterCenterFocus,
                                    label = if (isArabic) "لعب نظيف" else "Clean",
                                    tint = if (isImmersiveCleanMode) AccentGreen else Color.White,
                                    onClick = { lockToolbarAndHide(cleanMode = true) },
                                    testTag = "player_immersive_clean_button"
                                )
                                HudIconButton(if (isFullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen, if (isArabic) "شاشة" else "Screen", if (isFullscreen) AccentCyan else Color.White, {
                                    hudInteractionTick++
                                    isFullscreen = !isFullscreen
                                })
                                HudIconButton(if (isAutoRotate || forceLandscape) Icons.Default.ScreenRotation else Icons.Default.ScreenLockRotation, if (isArabic) "تدوير" else "Rotate", if (forceLandscape) AccentGold else AccentCyan, {
                                    hudInteractionTick++
                                    forceLandscape = !forceLandscape
                                })
                                HudIconButton(Icons.Default.WbSunny, if (isArabic) "إضاءة" else "Awake", if (isKeepScreenOn) AccentGold else Color.White, {
                                    hudInteractionTick++
                                    isKeepScreenOn = !isKeepScreenOn
                                })
                                if (isOnlineSite) {
                                    HudIconButton(Icons.Default.DesktopWindows, if (isArabic) "كمبيوتر" else "Desktop", if (isDesktopMode) AccentCyan else Color.White, {
                                        hudInteractionTick++
                                        isDesktopMode = !isDesktopMode
                                    })
                                    HudIconButton(Icons.Default.OpenInBrowser, if (isArabic) "خارجي" else "Browser", AccentGold, {
                                        CustomTabsHelper.openInCustomTab(context, webViewRef?.url ?: args.url)
                                    }, "player_external_browser_button")
                                }
                                HudIconButton(Icons.Default.Tune, if (isArabic) "تخطيط" else "Edit", if (isEditLayoutMode) AccentGold else Color.White, {
                                    showVirtualGamepad = true
                                    isEditLayoutMode = !isEditLayoutMode
                                    persistPerGamePlayerState(showControls = true)
                                    hudInteractionTick++
                                }, "player_edit_layout_button")
                                HudIconButton(Icons.Default.MoreHoriz, if (isArabic) "المزيد" else "More", AccentCyan, {
                                    hudInteractionTick++
                                    showMoreToolsDialog = true
                                }, "player_more_button")
                                HudIconButton(Icons.Default.VisibilityOff, if (isArabic) "إخفاء" else "Hide", Color.White, {
                                    isHudVisible = false
                                }, "player_hide_hud_button")
                            }
                        }
                    }

                    if (!isHudVisible) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.End)
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable {
                                    isHudVisible = true
                                    hudInteractionTick++
                                }
                                .testTag("floating_show_hud_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(CosmicBackground.copy(alpha = 0.65f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Visibility,
                                    contentDescription = if (isArabic) "إظهار الأدوات" else "Show Controls",
                                    tint = AccentCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    if (findInPageVisible && isOnlineSite) {
                        FindInPageBar(
                            isArabic = isArabic,
                            query = findQuery,
                            onQueryChange = {
                                findQuery = it
                                webViewRef?.findAllAsync(it)
                            },
                            onNext = { webViewRef?.findNext(true) },
                            onPrev = { webViewRef?.findNext(false) },
                            onClose = {
                                findInPageVisible = false
                                webViewRef?.clearMatches()
                            }
                        )
                    }
                }
            }
        }
    }

    // --- Dialogs & Tools ---
    if (showMoreToolsDialog) {
        PlayerMoreToolsDialog(
            isArabic = isArabic,
            isOnlineSite = isOnlineSite,
            isMuted = isMuted,
            isRecording = isRecording,
            showVirtualGamepad = showVirtualGamepad,
            isToolbarLocked = isToolbarLocked,
            isImmersiveCleanMode = isImmersiveCleanMode,
            controlMode = activeMode,
            speedMultiplier = speedMultiplier,
            videoFilter = videoFilter,
            aspectRatio = aspectRatio,
            tabCount = tabs.size,
            onDismiss = { showMoreToolsDialog = false },
            onToggleVirtualControls = {
                val nextVisible = !showVirtualGamepad
                showVirtualGamepad = nextVisible
                if (!nextVisible) isEditLayoutMode = false
                persistPerGamePlayerState(showControls = nextVisible)
            },
            onToggleToolbarLock = {
                if (isToolbarLocked) unlockToolbarAndShow() else lockToolbarAndHide(cleanMode = false)
            },
            onToggleImmersiveCleanMode = {
                if (isImmersiveCleanMode) unlockToolbarAndShow() else lockToolbarAndHide(cleanMode = true)
            },
            onToggleControlMode = {
                val nextMode = if (activeMode == ControlMode.CONSOLE) ControlMode.PC else ControlMode.CONSOLE
                activeMode = nextMode
                showVirtualGamepad = true
                persistPerGamePlayerState(showControls = true)
                scope.launch {
                    val saved = viewModel.loadControlLayout(args.itemId, nextMode)
                    controlLayout = if (saved.mode == nextMode) saved else viewModel.controlLayoutRepository.defaultLayoutFor(args.itemId, nextMode)
                }
            },
            onOpenLayoutEditor = {
                showVirtualGamepad = true
                isEditLayoutMode = true
                persistPerGamePlayerState(showControls = true)
            },
            onOpenGamepadMapping = { showGamepadDialog = true },
            onCycleSpeed = {
                val next = when (speedMultiplier) {
                    0.5f -> 1.0f
                    1.0f -> 1.5f
                    1.5f -> 2.0f
                    else -> 0.5f
                }
                speedMultiplier = next
                webViewRef?.evaluateJavascript("window.__gvSpeed = $next;", null)
                statusNotice = if (isArabic) "السرعة: ${next}x" else "Speed: ${next}x"
            },
            onCycleFilter = {
                val all = VideoFilterMode.entries
                videoFilter = all[(all.indexOf(videoFilter) + 1) % all.size]
            },
            onCycleAspectRatio = {
                val all = AspectRatioMode.entries
                aspectRatio = all[(all.indexOf(aspectRatio) + 1) % all.size]
            },
            onSaveState = {
                webViewRef?.evaluateJavascript(
                    "(function(){ try { if (window.EJS_emulator && EJS_emulator.gameManager && EJS_emulator.gameManager.getState) { EJS_emulator.gameManager.saveState && EJS_emulator.gameManager.saveState(); } return JSON.stringify(localStorage); } catch(e){ return ''; } })();"
                ) { raw ->
                    scope.launch(Dispatchers.IO) {
                        val dir = File(context.filesDir, "savestates").apply { mkdirs() }
                        File(dir, "${args.itemId.replace(Regex("[^a-zA-Z0-9._-]"), "_")}.json").writeText(raw ?: "")
                        withContext(Dispatchers.Main) {
                            statusNotice = if (isArabic) "تم حفظ الحالة محلياً" else "State saved"
                        }
                    }
                }
            },
            onLoadState = {
                scope.launch(Dispatchers.IO) {
                    val f = File(File(context.filesDir, "savestates"), "${args.itemId.replace(Regex("[^a-zA-Z0-9._-]"), "_")}.json")
                    if (f.exists()) {
                        val content = f.readText()
                        withContext(Dispatchers.Main) {
                            webViewRef?.evaluateJavascript(
                                "(function(){ try { if (window.EJS_emulator && EJS_emulator.gameManager && EJS_emulator.gameManager.loadState) { EJS_emulator.gameManager.loadState(); } var d = JSON.parse($content); if (d && typeof d==='object') { Object.keys(d).forEach(function(k){ localStorage.setItem(k, d[k]); }); } } catch(e){} })();",
                                null
                            )
                            statusNotice = if (isArabic) "تم استرجاع الحالة" else "State loaded"
                        }
                    } else {
                        withContext(Dispatchers.Main) {
                            statusNotice = if (isArabic) "لا توجد حالة محفوظة لهذه اللعبة" else "No saved state found"
                        }
                    }
                }
            },
            onTakeScreenshot = {
                scope.launch {
                    val res = MediaCaptureHelper.captureWebViewScreenshot(activity, webViewRef, args.title)
                    res.fold(
                        onSuccess = { cap ->
                            shareReadyUri = cap.uri to "image/png"
                            statusNotice = if (isArabic) "تم حفظ لقطة الشاشة" else "Screenshot saved"
                        },
                        onFailure = {
                            statusNotice = if (isArabic) "تعذر التقاط الشاشة" else "Screenshot failed"
                        }
                    )
                }
            },
            onToggleScreenRecord = {
                if (!isRecording) {
                    val started = screenRecorder.start(activity, webViewRef, args.title, scope) { err ->
                        statusNotice = err
                    }
                    isRecording = started
                    if (started) statusNotice = if (isArabic) "بدأ تسجيل الفيديو" else "Recording started"
                } else {
                    scope.launch {
                        val cap = screenRecorder.stop()
                        isRecording = false
                        if (cap != null) {
                            shareReadyUri = cap.uri to "video/mp4"
                            statusNotice = if (isArabic) "تم حفظ الفيديو" else "Recording saved"
                        } else {
                            statusNotice = if (isArabic) "تم إيقاف التسجيل" else "Recording stopped"
                        }
                    }
                }
            },
            onLockScreenTouch = { isTouchLocked = true },
            onToggleMute = { isMuted = !isMuted },
            onZoomIn = { textZoomPercent = (textZoomPercent + 15).coerceAtMost(200) },
            onZoomOut = { textZoomPercent = (textZoomPercent - 15).coerceAtLeast(60) },
            onOpenTabs = { showTabsDialog = true },
            onAddBookmark = { viewModel.toggleBookmark(args.title, webViewRef?.url ?: args.url) },
            onOpenBookmarks = { showBookmarksDialog = true },
            onOpenDownloads = { showDownloadsDialog = true },
            onOpenFindInPage = { findInPageVisible = true },
            onOpenSiteOverrides = { showSiteOverrideDialog = true },
            onCreateShortcut = {
                val ok = BrowserSecurityHelper.createHomeShortcut(
                    context = context,
                    itemId = args.itemId,
                    itemType = args.itemType,
                    title = args.title,
                    subtitle = args.subtitle,
                    url = args.url,
                    requiresPcControls = isPcSite
                )
                statusNotice = if (ok) {
                    if (isArabic) "تم إرسال اختصار للشاشة الرئيسية" else "Shortcut added to home screen"
                } else {
                    if (isArabic) "جهازك لا يدعم تثبيت الاختصارات تلقائياً" else "Shortcut pinning unsupported"
                }
            },
            onOpenAiAssistant = {
                viewModel.clearAiState()
                showAiDialog = true
            },
            onOpenChrome = { CustomTabsHelper.openInCustomTab(context, webViewRef?.url ?: args.url) }
        )
    }

    if (showTabsDialog) {
        MultiTabsDialog(
            tabs = tabs,
            activeTabId = activeTabId,
            isArabic = isArabic,
            onSelectTab = { tab ->
                activeTabId = tab.id
                webViewRef?.loadUrl(tab.url)
            },
            onCloseTab = { tab ->
                val remaining = tabs.filterNot { it.id == tab.id }
                tabs = remaining
                if (activeTabId == tab.id && remaining.isNotEmpty()) {
                    activeTabId = remaining.first().id
                    webViewRef?.loadUrl(remaining.first().url)
                }
            },
            onNewTab = { urlInput ->
                val normalized = if (urlInput.startsWith("http")) urlInput else "https://$urlInput"
                val newTab = BrowserTab("tab_${System.currentTimeMillis()}", normalized.substringAfter("://").substringBefore("/"), normalized)
                tabs = tabs + newTab
                activeTabId = newTab.id
                webViewRef?.loadUrl(normalized)
            },
            onDismiss = { showTabsDialog = false }
        )
    }

    if (showBookmarksDialog) {
        BookmarksListDialog(
            bookmarks = bookmarks,
            isArabic = isArabic,
            onOpenUrl = { url -> webViewRef?.loadUrl(url) },
            onDeleteBookmark = viewModel::deleteBookmark,
            onDismiss = { showBookmarksDialog = false }
        )
    }

    if (showDownloadsDialog) {
        DownloadsListDialog(
            downloads = downloads,
            isArabic = isArabic,
            onClearAll = viewModel::clearDownloads,
            onDismiss = { showDownloadsDialog = false }
        )
    }

    if (showSiteOverrideDialog) {
        SiteOverrideDialog(
            override = siteOverride,
            isArabic = isArabic,
            onSave = { updated ->
                siteOverride = updated
                viewModel.saveSiteOverride(updated)
                updated.desktopMode?.let { isDesktopMode = it }
                isMuted = updated.muted
                when (updated.orientation) {
                    "LANDSCAPE" -> forceLandscape = true
                    "PORTRAIT" -> forceLandscape = false
                }
                when (updated.controlMode) {
                    "PC" -> activeMode = ControlMode.PC
                    "CONSOLE" -> activeMode = ControlMode.CONSOLE
                }
                statusNotice = if (isArabic) "تم حفظ إعدادات الموقع" else "Site settings saved"
            },
            onDismiss = { showSiteOverrideDialog = false }
        )
    }

    if (showGamepadDialog) {
        GamepadMappingDialog(
            gameTitle = args.title,
            profile = gamepadProfile,
            connectedPads = connectedPads,
            liveState = liveGamepadState,
            controlLayoutRepository = viewModel.controlLayoutRepository,
            isArabic = isArabic,
            onUpdateProfile = { updated ->
                gamepadProfile = updated
                viewModel.saveGamepadProfile(updated)
            },
            onDismiss = { showGamepadDialog = false }
        )
    }

    if (showAiDialog) {
        InPlayerAiDialog(
            gameTitle = args.title,
            isArabic = isArabic,
            aiState = aiState,
            onExplainControls = { viewModel.aiExplainGameControls(args.title, args.url) },
            onTranslatePage = {
                webViewRef?.evaluateJavascript("(function(){ return (document.body && document.body.innerText) ? document.body.innerText.slice(0, 1800) : ''; })();") { txt ->
                    val clean = txt?.trim('"')?.replace("\\n", "\n").orEmpty().ifBlank { args.title }
                    viewModel.aiTranslatePageText(clean)
                }
            },
            onTroubleshoot = { issue ->
                viewModel.aiTroubleshoot(issue, "${args.title} (${args.url})")
            },
            onApplyPreset = { mode ->
                activeMode = mode
                showVirtualGamepad = true
                scope.launch {
                    controlLayout = viewModel.controlLayoutRepository.defaultLayoutFor(args.itemId, mode)
                    viewModel.saveControlLayout(controlLayout)
                }
                statusNotice = if (isArabic) "تم تفعيل نمط ${mode.name}" else "${mode.name} preset applied"
                showAiDialog = false
            },
            onDismiss = { showAiDialog = false }
        )
    }

    unsafeUrlPrompt?.let { suspiciousUrl ->
        UnsafeUrlWarningDialog(
            url = suspiciousUrl,
            isArabic = isArabic,
            onContinueAnyway = {
                unsafeUrlPrompt = null
                webViewRef?.loadUrl(suspiciousUrl)
            },
            onBlock = {
                unsafeUrlPrompt = null
                statusNotice = if (isArabic) "تم حظر الرابط المشبوه" else "Unsafe link blocked"
            }
        )
    }
}

@Composable
private fun HudIconButton(
    icon: ImageVector,
    label: String,
    tint: Color = Color.White,
    onClick: () -> Unit,
    testTag: String = ""
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .let { if (testTag.isNotEmpty()) it.testTag(testTag) else it }
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
        Text(
            text = label,
            color = tint,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun OfflineFallbackOverlay(
    isArabic: Boolean,
    onGoToOffline: () -> Unit,
    onRetry: () -> Unit,
    onOpenChrome: () -> Unit,
    onBack: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CosmicBackground)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(shape = RoundedCornerShape(26.dp), color = CosmicCard, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier.size(72.dp).clip(CircleShape).background(AccentPink.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.WifiOff, contentDescription = null, tint = AccentPink, modifier = Modifier.size(36.dp))
                }
                Text(
                    text = if (isArabic) "لا يوجد اتصال بالإنترنت" else "No Internet Connection",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = if (isArabic) {
                        "لا يمكن تشغيل مواقع الأونلاين الآن. يمكنك اللعب فوراً في قسم الألعاب الأوفلاين!"
                    } else {
                        "Online sites require an internet connection. You can jump straight into offline games!"
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White.copy(alpha = 0.8f),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Button(
                    onClick = onGoToOffline,
                    colors = ButtonDefaults.buttonColors(containerColor = AccentCyan, contentColor = CosmicBackground),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth().testTag("offline_fallback_go_offline")
                ) {
                    Text(if (isArabic) "الانتقال إلى ألعاب أوفلاين" else "Go to Offline Games", style = MaterialTheme.typography.labelLarge)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onRetry, shape = RoundedCornerShape(16.dp), modifier = Modifier.weight(1f)) {
                        Text(if (isArabic) "إعادة المحاولة" else "Retry", color = Color.White)
                    }
                    OutlinedButton(onClick = onOpenChrome, shape = RoundedCornerShape(16.dp), modifier = Modifier.weight(1f)) {
                        Text("Chrome", color = AccentGold)
                    }
                }
                OutlinedButton(onClick = onBack, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(if (isArabic) "رجوع" else "Back", color = Color.White.copy(alpha = 0.8f))
                }
            }
        }
    }
}

private fun mapJsKeyCode(jsKey: String): Int = when (jsKey) {
    "ArrowLeft" -> 37
    "ArrowUp" -> 38
    "ArrowRight" -> 39
    "ArrowDown" -> 40
    "Enter" -> 13
    "Shift" -> 16
    "Control" -> 17
    "Escape" -> 27
    " " -> 32
    "Tab" -> 9
    "z", "Z" -> 90
    "x", "X" -> 88
    "a", "A" -> 65
    "s", "S" -> 83
    "w", "W" -> 87
    "d", "D" -> 68
    "q", "Q" -> 81
    "e", "E" -> 69
    "r", "R" -> 82
    "f", "F" -> 70
    "1" -> 49
    "2" -> 50
    else -> 0
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
