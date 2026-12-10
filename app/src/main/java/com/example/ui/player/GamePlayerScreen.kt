package com.example.ui.player

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.graphics.Bitmap
import android.os.Message
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.CookieManager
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
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ScreenLockRotation
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.onPreviewKeyEvent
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
import com.example.data.model.AppSettings
import com.example.ui.navigation.PlayerLaunchArgs
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentGold
import com.example.ui.theme.AccentPink
import com.example.ui.theme.CosmicBackground
import com.example.ui.theme.CosmicCard
import com.example.ui.theme.PrimaryPurple

private const val DESKTOP_USER_AGENT =
    "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun GamePlayerScreen(
    args: PlayerLaunchArgs,
    settings: AppSettings,
    onExit: (elapsedSeconds: Long) -> Unit,
    onNavigateToOffline: () -> Unit
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val rootView = LocalView.current
    val isArabic = settings.isArabicRtl
    val isOnlineSite = args.itemType == "SITE"
    val isConnected by rememberNetworkConnectivity()

    val startTimeMs = remember { mutableLongStateOf(System.currentTimeMillis()) }

    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var customFullscreenView by remember { mutableStateOf<View?>(null) }
    var customViewCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }

    var isFullscreen by remember { mutableStateOf(true) }
    var isHudVisible by remember { mutableStateOf(true) }
    var isDesktopMode by remember { mutableStateOf(settings.defaultDesktopMode) }
    var isKeepScreenOn by remember { mutableStateOf(settings.keepScreenOn) }
    var isAutoRotate by remember { mutableStateOf(settings.autoRotateInPlayer) }
    var showVirtualGamepad by remember { mutableStateOf(args.itemType == "OFFLINE") }

    var loadProgress by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(true) }
    var pageErrorMessage by remember { mutableStateOf<String?>(null) }
    var popupNotice by remember { mutableStateOf<String?>(null) }

    val assetLoader = remember(context) { GameWebViewAssetHelper.createAssetLoader(context) }

    fun finishSessionAndExit() {
        val elapsed = ((System.currentTimeMillis() - startTimeMs.longValue) / 1000L).coerceAtLeast(1L)
        onExit(elapsed)
    }

    // Handle system Back button: close custom fullscreen -> go back in WebView -> exit player
    BackHandler {
        val customCb = customViewCallback
        val webView = webViewRef
        when {
            customFullscreenView != null && customCb != null -> {
                customCb.onCustomViewHidden()
                customFullscreenView = null
                customViewCallback = null
            }
            webView != null && webView.canGoBack() -> {
                webView.goBack()
            }
            else -> finishSessionAndExit()
        }
    }

    // Immersive fullscreen & keep screen on & rotation management
    LaunchedEffect(isFullscreen, isKeepScreenOn, isAutoRotate) {
        val window = activity?.window ?: return@LaunchedEffect
        val controller = WindowCompat.getInsetsController(window, rootView)
        if (isFullscreen) {
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }

        if (isKeepScreenOn) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }

        activity.requestedOrientation = if (isAutoRotate) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR
        } else {
            ActivityInfo.SCREEN_ORIENTATION_LOCKED
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            val window = activity?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, rootView)
                    .show(WindowInsetsCompat.Type.systemBars())
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            webViewRef?.apply {
                stopLoading()
                destroy()
            }
        }
    }

    // Auto-clear popup notice
    LaunchedEffect(popupNotice) {
        if (popupNotice != null) {
            kotlinx.coroutines.delay(2500)
            popupNotice = null
        }
    }

    fun dispatchVirtualOrHardwareKey(androidKeyCode: Int, jsKey: String, jsCode: String, isDown: Boolean) {
        val wv = webViewRef ?: return
        val action = if (isDown) KeyEvent.ACTION_DOWN else KeyEvent.ACTION_UP
        wv.dispatchKeyEvent(KeyEvent(action, androidKeyCode))
        val eventName = if (isDown) "keydown" else "keyup"
        val keyCodeNum = mapJsKeyCode(jsKey)
        val script = """
            (function(){
                var ev = new KeyboardEvent('$eventName', {
                    key: '$jsKey',
                    code: '$jsCode',
                    keyCode: $keyCodeNum,
                    which: $keyCodeNum,
                    bubbles: true,
                    cancelable: true
                });
                document.dispatchEvent(ev);
                window.dispatchEvent(ev);
            })();
        """.trimIndent()
        wv.evaluateJavascript(script, null)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .onPreviewKeyEvent { keyEvent ->
                // Forward hardware gamepad / keyboard events cleanly into WebView
                val nativeEvent = keyEvent.nativeKeyEvent
                val keyCode = nativeEvent.keyCode
                if (keyCode != KeyEvent.KEYCODE_BACK && keyCode != KeyEvent.KEYCODE_VOLUME_UP && keyCode != KeyEvent.KEYCODE_VOLUME_DOWN) {
                    webViewRef?.dispatchKeyEvent(nativeEvent)
                }
                false
            }
    ) {
        val showOfflineScreen = isOnlineSite && (!isConnected || pageErrorMessage != null)

        if (!showOfflineScreen) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        setLayerType(View.LAYER_TYPE_HARDWARE, null)
                        isFocusable = true
                        isFocusableInTouchMode = true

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
                            setSupportMultipleWindows(true)
                            javaScriptCanOpenWindowsAutomatically = !appSettings.blockPopups
                            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                            allowFileAccess = false
                            allowContentAccess = true
                            if (isDesktopMode) {
                                userAgentString = DESKTOP_USER_AGENT
                            }
                        }

                        CookieManager.getInstance().setAcceptCookie(true)
                        CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)

                        webViewClient = object : WebViewClient() {
                            override fun shouldInterceptRequest(
                                view: WebView?,
                                request: WebResourceRequest?
                            ): WebResourceResponse? {
                                val uri = request?.url ?: return null
                                if (uri.host == "appassets.androidplatform.net") {
                                    return assetLoader.shouldInterceptRequest(uri)
                                }
                                return super.shouldInterceptRequest(view, request)
                            }

                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                request: WebResourceRequest?
                            ): Boolean {
                                val targetUrl = request?.url?.toString() ?: return false
                                if (CustomTabsHelper.requiresExternalCustomTab(targetUrl)) {
                                    CustomTabsHelper.openInCustomTab(ctx, targetUrl)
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
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                isLoading = false
                                loadProgress = 100
                            }

                            override fun onReceivedError(
                                view: WebView?,
                                request: WebResourceRequest?,
                                error: WebResourceError?
                            ) {
                                if (request?.isForMainFrame == true && isOnlineSite) {
                                    val code = error?.errorCode ?: 0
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

                            override fun onCreateWindow(
                                view: WebView?,
                                isDialog: Boolean,
                                isUserGesture: Boolean,
                                resultMsg: Message?
                            ): Boolean {
                                val hitTest = view?.hitTestResult
                                val targetUrl = hitTest?.extra
                                if (targetUrl != null && CustomTabsHelper.requiresExternalCustomTab(targetUrl)) {
                                    CustomTabsHelper.openInCustomTab(ctx, targetUrl)
                                    return false
                                }
                                if (settings.blockPopups) {
                                    popupNotice = if (isArabic) "تم حظر نافذة منبثقة" else "Popup blocked"
                                    return false
                                }
                                if (targetUrl != null && isUserGesture) {
                                    view.loadUrl(targetUrl)
                                }
                                return false
                            }
                        }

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
                        wv.settings.useWideViewPort = true
                        wv.settings.loadWithOverviewMode = true
                        wv.reload()
                    }
                }
            )
        } else {
            // Friendly Offline Fallback Screen with button to go straight to Offline Games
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

        // HTML5 Fullscreen custom video/canvas view container
        customFullscreenView?.let { fsView ->
            AndroidView(
                factory = { fsCtx ->
                    FrameLayout(fsCtx).apply {
                        setBackgroundColor(android.graphics.Color.BLACK)
                        (fsView.parent as? ViewGroup)?.removeView(fsView)
                        addView(
                            fsView,
                            FrameLayout.LayoutParams(
                                FrameLayout.LayoutParams.MATCH_PARENT,
                                FrameLayout.LayoutParams.MATCH_PARENT
                            )
                        )
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        // Virtual Touch Gamepad Overlay (Movable)
        if (showVirtualGamepad && !showOfflineScreen) {
            VirtualGamepadOverlay(
                onDispatchKey = ::dispatchVirtualOrHardwareKey
            )
        }

        // Loading progress bar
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

        // Popup blocked notice
        popupNotice?.let { msg ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CosmicCard.copy(alpha = 0.92f),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 24.dp)
            ) {
                Text(
                    text = msg,
                    color = AccentGold,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }

        // Floating HUD Toolbar (Collapsible)
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AnimatedVisibility(visible = isHudVisible) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = CosmicBackground.copy(alpha = 0.88f),
                    shadowElevation = 6.dp
                ) {
                    Row(
                        modifier = Modifier
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        // Exit Player
                        HudIconButton(
                            icon = Icons.Default.Close,
                            label = if (isArabic) "إغلاق" else "Close",
                            tint = AccentPink,
                            onClick = ::finishSessionAndExit,
                            testTag = "player_close_button"
                        )
                        // WebView Back
                        HudIconButton(
                            icon = Icons.AutoMirrored.Filled.ArrowBack,
                            label = if (isArabic) "رجوع" else "Back",
                            onClick = {
                                val wv = webViewRef
                                if (wv != null && wv.canGoBack()) wv.goBack() else finishSessionAndExit()
                            }
                        )
                        // Reload
                        HudIconButton(
                            icon = Icons.Default.Refresh,
                            label = if (isArabic) "تحديث" else "Reload",
                            onClick = {
                                pageErrorMessage = null
                                webViewRef?.reload()
                            }
                        )
                        // Fullscreen toggle
                        HudIconButton(
                            icon = if (isFullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                            label = if (isArabic) "شاشة" else "Screen",
                            tint = if (isFullscreen) AccentCyan else Color.White,
                            onClick = { isFullscreen = !isFullscreen }
                        )
                        // Auto-Rotate toggle
                        HudIconButton(
                            icon = if (isAutoRotate) Icons.Default.ScreenRotation else Icons.Default.ScreenLockRotation,
                            label = if (isArabic) "تدوير" else "Rotate",
                            tint = if (isAutoRotate) AccentCyan else Color.White,
                            onClick = { isAutoRotate = !isAutoRotate }
                        )
                        // Keep Screen On toggle
                        HudIconButton(
                            icon = Icons.Default.WbSunny,
                            label = if (isArabic) "إضاءة" else "Awake",
                            tint = if (isKeepScreenOn) AccentGold else Color.White,
                            onClick = { isKeepScreenOn = !isKeepScreenOn }
                        )
                        // Desktop Mode toggle (relevant for online sites)
                        if (isOnlineSite) {
                            HudIconButton(
                                icon = Icons.Default.DesktopWindows,
                                label = if (isArabic) "سطح مكتب" else "Desktop",
                                tint = if (isDesktopMode) AccentCyan else Color.White,
                                onClick = { isDesktopMode = !isDesktopMode }
                            )
                        }
                        // Virtual Gamepad toggle
                        HudIconButton(
                            icon = Icons.Default.Gamepad,
                            label = if (isArabic) "تحكم" else "Pad",
                            tint = if (showVirtualGamepad) PrimaryPurple else Color.White,
                            onClick = { showVirtualGamepad = !showVirtualGamepad },
                            testTag = "player_gamepad_toggle"
                        )
                        // Open in Chrome Custom Tabs (for sites that refuse WebView / Google Sign-in)
                        if (isOnlineSite) {
                            HudIconButton(
                                icon = Icons.Default.OpenInBrowser,
                                label = if (isArabic) "متصفح" else "Chrome",
                                onClick = { CustomTabsHelper.openInCustomTab(context, webViewRef?.url ?: args.url) }
                            )
                        }
                        // Hide HUD
                        HudIconButton(
                            icon = Icons.Default.VisibilityOff,
                            label = if (isArabic) "إخفاء" else "Hide",
                            onClick = { isHudVisible = false }
                        )
                    }
                }
            }

            if (!isHudVisible) {
                Box(
                    modifier = Modifier
                        .align(Alignment.End)
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(CosmicBackground.copy(alpha = 0.65f))
                        .clickable { isHudVisible = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Visibility,
                        contentDescription = if (isArabic) "إظهار الأدوات" else "Show Controls",
                        tint = AccentCyan,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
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
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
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
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = CosmicCard,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(AccentPink.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.WifiOff,
                        contentDescription = null,
                        tint = AccentPink,
                        modifier = Modifier.size(36.dp)
                    )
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
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AccentCyan,
                        contentColor = CosmicBackground
                    ),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("offline_fallback_go_offline")
                ) {
                    Text(
                        text = if (isArabic) "الانتقال إلى ألعاب أوفلاين" else "Go to Offline Games",
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onRetry,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (isArabic) "إعادة المحاولة" else "Retry", color = Color.White)
                    }
                    OutlinedButton(
                        onClick = onOpenChrome,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (isArabic) "Chrome" else "Chrome", color = AccentGold)
                    }
                }

                OutlinedButton(
                    onClick = onBack,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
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
    " " -> 32
    "z", "Z" -> 90
    "x", "X" -> 88
    "a", "A" -> 65
    "s", "S" -> 83
    else -> 0
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
