package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.data.ai.configureAppCheck
import com.example.ui.GameVerseApp
import com.example.ui.navigation.PlayerLaunchArgs
import com.example.ui.player.BrowserSecurityHelper
import com.example.ui.viewmodel.GameVerseViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: GameVerseViewModel by viewModels()
    private var shortcutLaunchArgs by mutableStateOf<PlayerLaunchArgs?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        shortcutLaunchArgs = parseShortcutIntent(intent)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            GameVerseApp(
                viewModel = viewModel,
                pendingShortcutLaunch = shortcutLaunchArgs,
                onConsumeShortcutLaunch = { shortcutLaunchArgs = null }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        parseShortcutIntent(intent)?.let { shortcutLaunchArgs = it }
    }

    private fun parseShortcutIntent(intent: Intent?): PlayerLaunchArgs? {
        val url = intent?.getStringExtra(BrowserSecurityHelper.EXTRA_LAUNCH_URL) ?: return null
        val id = intent.getStringExtra(BrowserSecurityHelper.EXTRA_LAUNCH_ID) ?: return null
        return PlayerLaunchArgs(
            itemId = id,
            itemType = intent.getStringExtra(BrowserSecurityHelper.EXTRA_LAUNCH_TYPE) ?: "SITE",
            title = intent.getStringExtra(BrowserSecurityHelper.EXTRA_LAUNCH_TITLE) ?: "GameVerse",
            subtitle = intent.getStringExtra(BrowserSecurityHelper.EXTRA_LAUNCH_SUBTITLE) ?: "",
            url = url,
            requiresPcControls = intent.getBooleanExtra(BrowserSecurityHelper.EXTRA_REQUIRES_PC, false)
        )
    }
}
