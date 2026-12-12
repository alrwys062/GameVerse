package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.ai.AiResult
import com.example.data.ai.GeminiAiService
import com.example.data.local.SecureKeyManager
import com.example.data.local.SettingsDataStore
import com.example.data.model.ControlMode
import com.example.data.model.GamepadProfile
import com.example.data.model.SiteCategory
import com.example.data.repository.ControlLayoutRepository
import com.example.data.repository.SitesRepository
import com.example.ui.player.BrowserSecurityHelper
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

    @Test
    fun `app name is GameVerse`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("GameVerse", appName)
    }

    @Test
    fun `sites repository loads defaults including IGI 1 and classic PC sites and supports CRUD`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = SitesRepository(context)
        repo.loadSites()
        val initial = repo.sites.value
        assertTrue(initial.size >= 30)
        assertTrue(initial.any { it.id == "poki" && it.category == SiteCategory.BROWSER })
        assertTrue(initial.any { it.id == "now_gg" && it.category == SiteCategory.ANDROID_ONLINE })
        assertTrue(initial.any { it.id == "geforcenow" && it.category == SiteCategory.CLOUD_PC })
        assertTrue(initial.any { it.id == "dos_zone" && it.category == SiteCategory.CLASSIC_PC })
        assertTrue(initial.any { it.id == "newgrounds" && it.category == SiteCategory.FLASH })

        // Newly added Classic PC / IGI 1 sites
        val igi = initial.firstOrNull { it.id == "igi_1" }
        assertTrue(igi != null && igi.category == SiteCategory.CLASSIC_PC && igi.requiresPcControls)
        assertEquals("https://playigi.com", igi?.url)
        assertTrue(initial.any { it.id == "easy_games" && it.url == "https://easy-games.io/" })
        assertTrue(initial.any { it.id == "play_games" && it.url == "https://www.play-games.com/" })

        repo.addSite("Test Arcade", "example.com", SiteCategory.BROWSER)
        val added = repo.sites.value.first()
        assertEquals("Test Arcade", added.name)
        assertEquals("https://example.com", added.url)

        repo.updateSite(added.id, "Updated Arcade", "updated.com", SiteCategory.FLASH)
        val updated = repo.sites.value.first { it.id == added.id }
        assertEquals("Updated Arcade", updated.name)
        assertEquals("https://updated.com", updated.url)
        assertEquals(SiteCategory.FLASH, updated.category)

        repo.deleteSite(added.id)
        assertFalse(repo.sites.value.any { it.id == added.id })
    }

    @Test
    fun `settings pin verification works`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = SettingsDataStore(context)
        store.enableParentalLock("1234")
        val digest = java.security.MessageDigest.getInstance("SHA-256")
            .digest("gv_salt_1234".toByteArray())
            .joinToString("") { "%02x".format(it) }
        assertTrue(store.verifyPin("1234", digest))
        assertFalse(store.verifyPin("0000", digest))
    }

    @Test
    fun `control layout repository saves resets and persists gamepad profile`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = ControlLayoutRepository(context)
        val layout = repo.getControlLayout("igi_1", ControlMode.PC)
        assertEquals(ControlMode.PC, layout.mode)
        assertEquals(6, layout.buttons.size)

        val modified = layout.copy(globalScale = 1.25f, globalAlpha = 0.7f)
        repo.saveControlLayout(modified)
        val reloaded = repo.getControlLayout("igi_1", ControlMode.PC)
        assertEquals(1.25f, reloaded.globalScale, 0.01f)
        assertEquals(0.7f, reloaded.globalAlpha, 0.01f)

        val reset = repo.resetControlLayout("igi_1", ControlMode.PC)
        assertEquals(1.0f, reset.globalScale, 0.01f)

        val pad = GamepadProfile(gameId = "igi_1", leftStickAsWasd = true, rightStickAsMouse = true, deadzone = 0.2f)
        repo.saveGamepadProfile(pad)
        val loadedPad = repo.getGamepadProfile("igi_1", preferPc = true)
        assertEquals(0.2f, loadedPad.deadzone, 0.01f)
        assertTrue(loadedPad.leftStickAsWasd)
    }

    @Test
    fun `browser security helper filters ads detects unsafe links and pc sites`() {
        assertTrue(BrowserSecurityHelper.shouldBlockAdRequest("https://pagead2.googlesyndication.com/pagead/js/adsbygoogle.js"))
        assertFalse(BrowserSecurityHelper.shouldBlockAdRequest("https://playigi.com/game.js"))
        assertTrue(BrowserSecurityHelper.isUnsafeUrl("javascript:alert(1)"))
        assertTrue(BrowserSecurityHelper.isUnsafeUrl("https://evil-phishing-site.com/login"))
        assertFalse(BrowserSecurityHelper.isUnsafeUrl("https://easy-games.io/"))
        assertTrue(BrowserSecurityHelper.isPcGameSiteUrl("https://playigi.com"))
        assertTrue(BrowserSecurityHelper.isPcGameSiteUrl("https://www.play-games.com/"))
    }

    @Test
    fun `gemini ai service returns graceful error when api key is missing`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val keyManager = SecureKeyManager(context)
        keyManager.clearGeminiApiKey()
        val service = GeminiAiService(context, keyManager)
        val result = service.recommendGames("action", emptyList(), emptyList(), isArabic = true)
        assertTrue(result is AiResult.Error)
        val err = result as AiResult.Error
        assertTrue(err.messageAr.contains("Gemini"))
    }
}
