package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.SettingsDataStore
import com.example.data.model.SiteCategory
import com.example.data.repository.SitesRepository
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
    fun `sites repository loads defaults and supports add update delete`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = SitesRepository(context)
        repo.loadSites()
        val initial = repo.sites.value
        assertTrue(initial.size >= 27)
        assertTrue(initial.any { it.id == "poki" && it.category == SiteCategory.BROWSER })
        assertTrue(initial.any { it.id == "now_gg" && it.category == SiteCategory.ANDROID_ONLINE })
        assertTrue(initial.any { it.id == "geforcenow" && it.category == SiteCategory.CLOUD_PC })
        assertTrue(initial.any { it.id == "dos_zone" && it.category == SiteCategory.CLASSIC_PC })
        assertTrue(initial.any { it.id == "newgrounds" && it.category == SiteCategory.FLASH })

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
}
