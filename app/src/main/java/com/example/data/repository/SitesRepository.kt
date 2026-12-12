package com.example.data.repository

import android.content.Context
import com.example.data.model.GameSite
import com.example.data.model.SiteCategory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID

class SitesRepository(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }

    private val sitesFile: File
        get() = File(context.filesDir, "sites.json")

    private val deletedDefaultsFile: File
        get() = File(context.filesDir, "deleted_default_sites.json")

    private val _sites = MutableStateFlow<List<GameSite>>(emptyList())
    val sites: StateFlow<List<GameSite>> = _sites.asStateFlow()

    suspend fun loadSites() = withContext(Dispatchers.IO) {
        val assetSites = readAssetSites()
        if (!sitesFile.exists()) {
            sitesFile.writeText(json.encodeToString(assetSites))
            _sites.value = assetSites
            return@withContext
        }
        val content = runCatching { sitesFile.readText() }.getOrDefault("[]")
        val existing = runCatching { json.decodeFromString<List<GameSite>>(content) }.getOrNull()
        if (existing.isNullOrEmpty()) {
            sitesFile.writeText(json.encodeToString(assetSites))
            _sites.value = assetSites
            return@withContext
        }

        // Merge any newly added default sites (like igi_1, easy_games, play_games) not deleted by user
        val deletedIds = readDeletedDefaultIds()
        val existingMap = existing.associateBy { it.id }
        val newDefaults = assetSites.filter { it.id !in existingMap && it.id !in deletedIds }
        val updatedExisting = existing.map { site ->
            val assetMatch = assetSites.firstOrNull { it.id == site.id }
            if (assetMatch != null && !site.isCustom) {
                site.copy(
                    requiresPcControls = assetMatch.requiresPcControls,
                    descriptionAr = site.descriptionAr ?: assetMatch.descriptionAr,
                    descriptionEn = site.descriptionEn ?: assetMatch.descriptionEn,
                    featuredBadge = site.featuredBadge ?: assetMatch.featuredBadge
                )
            } else site
        }
        val merged = newDefaults + updatedExisting
        if (newDefaults.isNotEmpty() || updatedExisting != existing) {
            sitesFile.writeText(json.encodeToString(merged))
        }
        _sites.value = merged
    }

    private fun readAssetSites(): List<GameSite> {
        val assetJson = context.assets.open("sites.json").bufferedReader().use { it.readText() }
        return runCatching { json.decodeFromString<List<GameSite>>(assetJson) }.getOrDefault(emptyList())
    }

    private fun readDeletedDefaultIds(): Set<String> {
        if (!deletedDefaultsFile.exists()) return emptySet()
        return runCatching {
            json.decodeFromString<Set<String>>(deletedDefaultsFile.readText())
        }.getOrDefault(emptySet())
    }

    private fun saveDeletedDefaultIds(ids: Set<String>) {
        deletedDefaultsFile.writeText(json.encodeToString(ids))
    }

    private suspend fun persistSites(list: List<GameSite>) = withContext(Dispatchers.IO) {
        val encoded = json.encodeToString(list)
        sitesFile.writeText(encoded)
        _sites.value = list
    }

    suspend fun addSite(name: String, rawUrl: String, category: SiteCategory, requiresPcControls: Boolean = false) {
        val normalizedUrl = normalizeUrl(rawUrl)
        val newSite = GameSite(
            id = "custom_${UUID.randomUUID().toString().take(8)}",
            name = name.trim(),
            url = normalizedUrl,
            category = category,
            isCustom = true,
            requiresPcControls = requiresPcControls
        )
        persistSites(listOf(newSite) + _sites.value)
    }

    suspend fun updateSite(id: String, name: String, rawUrl: String, category: SiteCategory) {
        val normalizedUrl = normalizeUrl(rawUrl)
        val updated = _sites.value.map { site ->
            if (site.id == id) {
                site.copy(name = name.trim(), url = normalizedUrl, category = category)
            } else site
        }
        persistSites(updated)
    }

    suspend fun deleteSite(id: String) = withContext(Dispatchers.IO) {
        val target = _sites.value.firstOrNull { it.id == id }
        if (target != null && !target.isCustom) {
            val deleted = readDeletedDefaultIds() + id
            saveDeletedDefaultIds(deleted)
        }
        val filtered = _sites.value.filterNot { it.id == id }
        persistSites(filtered)
    }

    suspend fun resetDefaults() = withContext(Dispatchers.IO) {
        if (deletedDefaultsFile.exists()) deletedDefaultsFile.delete()
        val assetSites = readAssetSites()
        sitesFile.writeText(json.encodeToString(assetSites))
        _sites.value = assetSites
    }

    suspend fun replaceAllSites(sitesList: List<GameSite>) {
        persistSites(sitesList)
    }

    fun normalizeUrl(raw: String): String {
        val trimmed = raw.trim()
        return when {
            trimmed.startsWith("https://", ignoreCase = true) -> trimmed
            trimmed.startsWith("http://", ignoreCase = true) -> trimmed.replaceFirst("http://", "https://", ignoreCase = true)
            else -> "https://$trimmed"
        }
    }
}
