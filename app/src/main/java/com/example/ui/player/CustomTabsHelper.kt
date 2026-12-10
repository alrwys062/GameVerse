package com.example.ui.player

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.browser.customtabs.CustomTabColorSchemeParams
import androidx.browser.customtabs.CustomTabsIntent
import androidx.core.graphics.toColorInt

object CustomTabsHelper {

    private val externalAuthHosts = listOf(
        "accounts.google.com",
        "accounts.youtube.com",
        "appleid.apple.com",
        "login.live.com",
        "login.microsoftonline.com",
        "auth.xboxlive.com",
        "sisu.xboxlive.com",
        "oauth.googleusercontent.com",
        "discord.com/oauth2",
        "facebook.com/login",
        "api.twitter.com/oauth",
        "id.twitch.tv"
    )

    fun requiresExternalCustomTab(url: String): Boolean {
        val lower = url.lowercase()
        return externalAuthHosts.any { lower.contains(it) }
    }

    fun openInCustomTab(context: Context, url: String) {
        runCatching {
            val toolbarColor = "#15103A".toColorInt()
            val colorScheme = CustomTabColorSchemeParams.Builder()
                .setToolbarColor(toolbarColor)
                .setNavigationBarColor(toolbarColor)
                .build()

            val intent = CustomTabsIntent.Builder()
                .setDefaultColorSchemeParams(colorScheme)
                .setShowTitle(true)
                .setUrlBarHidingEnabled(true)
                .build()

            intent.launchUrl(context, Uri.parse(url))
        }.onFailure {
            runCatching {
                val fallback = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(fallback)
            }
        }
    }
}
