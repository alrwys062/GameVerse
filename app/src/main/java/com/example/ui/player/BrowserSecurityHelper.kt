package com.example.ui.player

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.webkit.WebResourceResponse
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.example.MainActivity
import com.example.R
import java.io.ByteArrayInputStream

object BrowserSecurityHelper {

    const val EXTRA_LAUNCH_ID = "gv_launch_id"
    const val EXTRA_LAUNCH_TYPE = "gv_launch_type"
    const val EXTRA_LAUNCH_TITLE = "gv_launch_title"
    const val EXTRA_LAUNCH_SUBTITLE = "gv_launch_subtitle"
    const val EXTRA_LAUNCH_URL = "gv_launch_url"
    const val EXTRA_REQUIRES_PC = "gv_requires_pc"

    private val adHostFragments = listOf(
        "doubleclick.net",
        "googlesyndication.com",
        "googleadservices.com",
        "adservice.google.",
        "pagead2.googlesyndication.com",
        "adsafeprotected.com",
        "adnxs.com",
        "rubiconproject.com",
        "pubmatic.com",
        "taboola.com",
        "outbrain.com",
        "criteo.com",
        "openx.net",
        "popads.net",
        "popcash.net",
        "propellerads.com",
        "adsterra.com",
        "exoclick.com",
        "mgid.com",
        "revcontent.com",
        "scorecardresearch.com",
        "quantserve.com",
        "moatads.com",
        "amazon-adsystem.com",
        "yandex.ru/ads",
        "applovin.com",
        "unityads.unity3d.com"
    )

    private val unsafeUrlPatterns = listOf(
        "phishing",
        "malware",
        "keylogger",
        "trojan",
        "ransomware",
        "free-robux",
        "free-vbucks",
        "giftcard-generator",
        ".apk?download=",
        "bit.ly/virus"
    )

    private val pcGameHostFragments = listOf(
        "playigi.com",
        "easy-games.io",
        "play-games.com",
        "dos.zone",
        "playclassic.games",
        "classicreload.com"
    )

    fun isPcGameSiteUrl(url: String): Boolean {
        val lower = url.lowercase()
        return pcGameHostFragments.any { lower.contains(it) }
    }

    fun shouldBlockAdRequest(url: String): Boolean {
        val lower = url.lowercase()
        return adHostFragments.any { lower.contains(it) }
    }

    fun emptyBlockedResponse(): WebResourceResponse = WebResourceResponse(
        "text/plain",
        "utf-8",
        ByteArrayInputStream(ByteArray(0))
    )

    fun isUnsafeUrl(url: String): Boolean {
        val lower = url.trim().lowercase()
        if (lower.startsWith("javascript:") || lower.startsWith("vbscript:") || lower.startsWith("data:text/html")) {
            return true
        }
        val host = runCatching { Uri.parse(lower).host.orEmpty() }.getOrDefault("")
        if (host.endsWith(".tk") || host.endsWith(".gq") || host.endsWith(".cf")) {
            return true
        }
        return unsafeUrlPatterns.any { lower.contains(it) }
    }

    fun createHomeShortcut(
        context: Context,
        itemId: String,
        itemType: String,
        title: String,
        subtitle: String,
        url: String,
        requiresPcControls: Boolean
    ): Boolean {
        if (!ShortcutManagerCompat.isRequestPinShortcutSupported(context)) return false
        val intent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            putExtra(EXTRA_LAUNCH_ID, itemId)
            putExtra(EXTRA_LAUNCH_TYPE, itemType)
            putExtra(EXTRA_LAUNCH_TITLE, title)
            putExtra(EXTRA_LAUNCH_SUBTITLE, subtitle)
            putExtra(EXTRA_LAUNCH_URL, url)
            putExtra(EXTRA_REQUIRES_PC, requiresPcControls)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        val shortcut = ShortcutInfoCompat.Builder(context, "gv_${itemId.take(40)}")
            .setShortLabel(title.take(24).ifBlank { "GameVerse" })
            .setLongLabel(title.take(48).ifBlank { "GameVerse" })
            .setIcon(IconCompat.createWithResource(context, R.mipmap.ic_launcher))
            .setIntent(intent)
            .build()

        return ShortcutManagerCompat.requestPinShortcut(context, shortcut, null)
    }
}
