package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.ai.AiResult
import com.example.data.ai.GeminiAiService
import com.example.data.local.SecureKeyManager
import com.example.data.local.SettingsDataStore
import com.example.data.model.ControlMode
import com.example.data.model.GameGenreTag
import com.example.data.model.GamepadProfile
import com.example.data.model.GamingModeConfig
import com.example.data.model.KeyboardMappingProfile
import com.example.data.model.LayoutPreset
import com.example.data.model.MouseControlProfile
import com.example.data.model.SiteCategory
import com.example.data.model.StickCalibration
import com.example.data.repository.ControlLayoutRepository
import com.example.data.repository.InputProfilesRepository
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
    fun `sites repository loads defaults including all 15 requested game websites and supports rich CRUD`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = SitesRepository(context)
        repo.loadSites()
        val initial = repo.sites.value
        assertTrue(initial.size >= 30)

        val expectedDomains = listOf(
            "itch.io",
            "crazygames.com",
            "poki.com",
            "y8.com",
            "gamepix.com",
            "kongregate.com",
            "armorgames.com",
            "newgrounds.com",
            "miniplay.com",
            "addictinggames.com",
            "gamejolt.com",
            "lagged.com",
            "playhop.com",
            "html5games.com",
            "gameflare.com"
        )
        expectedDomains.forEach { domain ->
            assertTrue("Missing site for domain $domain", initial.any { it.url.contains(domain, ignoreCase = true) })
        }

        // All 15 genre tags exist
        assertEquals(15, GameGenreTag.entries.size)

        // Existing sites preserved
        assertTrue(initial.any { it.id == "now_gg" && it.category == SiteCategory.ANDROID_ONLINE })
        assertTrue(initial.any { it.id == "geforcenow" && it.category == SiteCategory.CLOUD_PC })
        assertTrue(initial.any { it.id == "dos_zone" && it.category == SiteCategory.CLASSIC_PC })
        val igi = initial.firstOrNull { it.id == "igi_1" }
        assertTrue(igi != null && igi.category == SiteCategory.CLASSIC_PC && igi.requiresPcControls)
        assertEquals("https://playigi.com", igi?.url)
        assertTrue(initial.any { it.id == "easy_games" && it.url == "https://easy-games.io/" })
        assertTrue(initial.any { it.id == "play_games" && it.url == "https://www.play-games.com/" })

        repo.addSite(
            name = "Test Arcade",
            rawUrl = "example.com",
            category = SiteCategory.BROWSER,
            requiresPcControls = true,
            descriptionAr = "وصف تجريبي",
            genreTags = listOf(GameGenreTag.ACTION_FIGHTING, GameGenreTag.HTML5),
            iconSymbol = "TA",
            customAccentColorHex = 0xFF22D3EE,
            openExternalBrowser = true
        )
        val added = repo.sites.value.first()
        assertEquals("Test Arcade", added.name)
        assertEquals("https://example.com", added.url)
        assertEquals("TA", added.initialLetter())
        assertTrue(added.openExternalBrowser)
        assertEquals(2, added.genreTags.size)

        repo.updateSite(
            id = added.id,
            name = "Updated Arcade",
            rawUrl = "updated.com",
            category = SiteCategory.FLASH,
            openExternalBrowser = false
        )
        val updated = repo.sites.value.first { it.id == added.id }
        assertEquals("Updated Arcade", updated.name)
        assertEquals("https://updated.com", updated.url)
        assertEquals(SiteCategory.FLASH, updated.category)
        assertFalse(updated.openExternalBrowser)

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
    fun `control layout repository handles all 6 presets and 16-button gamepad calibration`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = ControlLayoutRepository(context)

        LayoutPreset.entries.forEach { preset ->
            val presetLayout = repo.layoutForPreset("igi_1", preset)
            assertEquals(preset, presetLayout.preset)
            assertTrue("Preset $preset should contain buttons", presetLayout.buttons.isNotEmpty())
        }

        val layout = repo.getControlLayout("igi_1", ControlMode.PC)
        assertEquals(ControlMode.PC, layout.mode)
        assertEquals(6, layout.buttons.size)

        val modified = layout.copy(
            globalScale = 1.25f,
            globalAlpha = 0.7f,
            joystickScale = 1.3f,
            buttonSpacing = 1.2f,
            isLayoutLocked = true
        )
        repo.saveControlLayout(modified)
        val reloaded = repo.getControlLayout("igi_1", ControlMode.PC)
        assertEquals(1.25f, reloaded.globalScale, 0.01f)
        assertEquals(0.7f, reloaded.globalAlpha, 0.01f)
        assertEquals(1.3f, reloaded.joystickScale, 0.01f)
        assertTrue(reloaded.isLayoutLocked)

        val reset = repo.resetControlLayout("igi_1", ControlMode.PC)
        assertEquals(1.0f, reset.globalScale, 0.01f)
        assertFalse(reset.isLayoutLocked)

        val pad = GamepadProfile(
            gameId = "igi_1",
            leftStickAsWasd = true,
            rightStickAsMouse = true,
            deadzone = 0.2f,
            multiControllerEnabled = true,
            calibration = StickCalibration(leftCenterX = 0.04f, leftCenterY = -0.02f, invertRightY = true)
        )
        assertEquals(16, pad.bindings.size)
        repo.saveGamepadProfile(pad)
        val loadedPad = repo.getGamepadProfile("igi_1", preferPc = true)
        assertEquals(0.2f, loadedPad.deadzone, 0.01f)
        assertTrue(loadedPad.leftStickAsWasd)
        assertEquals(0.04f, loadedPad.calibration.leftCenterX, 0.001f)
        assertTrue(loadedPad.calibration.invertRightY)
    }

    @Test
    fun `input profiles repository loads 6 built-in profiles and persists keyboard mouse and gaming mode`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = InputProfilesRepository(context)
        repo.loadAll()

        val profiles = repo.profiles.value
        assertEquals(6, profiles.size)
        val expectedNames = listOf(
            "FPS PRO",
            "RACING PRO",
            "GAMEPAD PRO",
            "KEYBOARD + MOUSE",
            "TOUCH CONTROL",
            "CUSTOM PROFILE"
        )
        expectedNames.forEach { name ->
            assertTrue("Missing built-in profile $name", profiles.any { it.nameEn == name })
        }

        val custom = repo.createCustomProfile("ملفي الخاص", "My Pro Profile", profiles.first())
        assertTrue(repo.profiles.value.any { it.id == custom.id && !it.isBuiltIn })
        repo.deleteProfile(custom.id)
        assertFalse(repo.profiles.value.any { it.id == custom.id })

        val kb = KeyboardMappingProfile(gameId = "igi_1", useArrowsInsteadOfWasd = true, functionKeysEnabled = true)
        repo.saveKeyboardProfile(kb)
        val loadedKb = repo.getKeyboardProfile("igi_1")
        assertTrue(loadedKb.useArrowsInsteadOfWasd)
        assertEquals(11, loadedKb.bindings.size)
        val resetKb = repo.resetKeyboardProfile("igi_1")
        assertFalse(resetKb.useArrowsInsteadOfWasd)

        val mouse = MouseControlProfile(gameId = "igi_1", aimSensitivity = 1.85f, hideCursorInGame = true)
        repo.saveMouseProfile(mouse)
        val loadedMouse = repo.getMouseProfile("igi_1")
        assertEquals(1.85f, loadedMouse.aimSensitivity, 0.01f)
        assertTrue(loadedMouse.hideCursorInGame)
        val resetMouse = repo.resetMouseProfile("igi_1")
        assertEquals(1.2f, resetMouse.aimSensitivity, 0.01f)

        val gaming = GamingModeConfig(hideToolbar = true, hideMenusAndBadges = true, preventAccidentalTouches = true)
        repo.saveGlobalGamingMode(gaming)
        assertTrue(repo.globalGamingMode.value.hideToolbar)
        assertTrue(repo.globalGamingMode.value.hideMenusAndBadges)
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
    fun `gemini ai service defaults to gemini-3_5-flash-lite and persists custom model selection`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val keyManager = SecureKeyManager(context)
        val settingsStore = SettingsDataStore(context)
        assertEquals("gemini-3.5-flash-lite", settingsStore.getCurrent().geminiRestModel)

        settingsStore.setGeminiRestModel("gemini-3.8-flash")
        val reloadedStore = SettingsDataStore(context)
        assertEquals("gemini-3.8-flash", reloadedStore.getCurrent().geminiRestModel)

        val service = GeminiAiService(context, keyManager, reloadedStore)
        assertEquals("gemini-3.5-flash-lite", service.sanitizeModelName(""))
        assertEquals("gemini-3.8-flash", service.sanitizeModelName("models/gemini-3.8-flash"))

        val emptyTestResult = service.testApiKey(rawKeyOverride = "")
        assertTrue(emptyTestResult is AiResult.Error)
        val emptyErr = emptyTestResult as AiResult.Error
        assertTrue(emptyErr.messageAr.contains("Gemini"))

        val translateErr = service.translatePageTextToArabic("")
        assertTrue(translateErr is AiResult.Error)
    }

    @Test
    fun `per game toolbar lock virtual controls visibility and immersive mode persist independently`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = ControlLayoutRepository(context)

        val igiOverride = com.example.data.model.SiteOverrideSettings(
            siteId = "igi_1",
            toolbarLocked = true,
            showVirtualControls = false,
            immersiveCleanMode = true
        )
        val snakeOverride = com.example.data.model.SiteOverrideSettings(
            siteId = "snake",
            toolbarLocked = false,
            showVirtualControls = true,
            immersiveCleanMode = false
        )
        repo.saveSiteOverride(igiOverride)
        repo.saveSiteOverride(snakeOverride)

        val loadedIgi = repo.getSiteOverride("igi_1")
        val loadedSnake = repo.getSiteOverride("snake")

        assertTrue(loadedIgi.toolbarLocked)
        assertEquals(false, loadedIgi.showVirtualControls)
        assertTrue(loadedIgi.immersiveCleanMode)

        assertFalse(loadedSnake.toolbarLocked)
        assertEquals(true, loadedSnake.showVirtualControls)
        assertFalse(loadedSnake.immersiveCleanMode)
    }

    @Test
    fun `webgl stability guard covers drawArrays drawElements instanced and attaches safely`() {
        val script = com.example.ui.player.WebGlStabilityHelper.WEBGL_ZERO_COUNT_GUARD_SCRIPT
        assertTrue(script.contains("WebGLRenderingContext"))
        assertTrue(script.contains("WebGL2RenderingContext"))
        assertTrue(script.contains("drawArrays"))
        assertTrue(script.contains("drawElements"))
        assertTrue(script.contains("drawArraysInstanced"))
        assertTrue(script.contains("drawElementsInstanced"))
        assertTrue(script.contains("ANGLE_instanced_arrays"))

        val context = ApplicationProvider.getApplicationContext<Context>()
        val webView = android.webkit.WebView(context)
        com.example.ui.player.WebGlStabilityHelper.attachDocumentStartGuard(webView)
        com.example.ui.player.WebGlStabilityHelper.injectFallback(webView)
        webView.destroy()
    }
}
