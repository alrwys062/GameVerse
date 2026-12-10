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

    private val _sites = MutableStateFlow<List<GameSite>>(emptyList())
    val sites: StateFlow<List<GameSite>> = _sites.asStateFlow()

    suspend fun loadSites() = withContext(Dispatchers.IO) {
        if (!sitesFile.exists()) {
            seedFromAssets()
        }
        val content = runCatching { sitesFile.readText() }.getOrDefault("[]")
        val parsed = runCatching { json.decodeFromString<List<GameSite>>(content) }.getOrNull()
        if (parsed.isNullOrEmpty()) {
            seedFromAssets()
            val reRead = runCatching { sitesFile.readText() }.getOrDefault("[]")
            _sites.value = runCatching { json.decodeFromString<List<GameSite>>(reRead) }.getOrDefault(emptyList())
        } else {
            _sites.value = parsed
        }
    }

    private fun seedFromAssets() {
        val assetJson = context.assets.open("sites.json").bufferedReader().use { it.readText() }
        sitesFile.writeText(assetJson)
    }

    private suspend fun persistSites(list: List<GameSite>) = withContext(Dispatchers.IO) {
        val encoded = json.encodeToString(list)
        sitesFile.writeText(encoded)
        _sites.value = list
    }

    suspend fun addSite(name: String, rawUrl: String, category: SiteCategory) {
        val normalizedUrl = normalizeUrl(rawUrl)
        val newSite = GameSite(
            id = "custom_${UUID.randomUUID().toString().take(8)}",
            name = name.trim(),
            url = normalizedUrl,
            category = category,
            isCustom = true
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

    suspend fun deleteSite(id: String) {
        val filtered = _sites.value.filterNot { it.id == id }
        persistSites(filtered)
    }

    suspend fun resetDefaults() = withContext(Dispatchers.IO) {
        seedFromAssets()
        val reRead = runCatching { sitesFile.readText() }.getOrDefault("[]")
        _sites.value = runCatching { json.decodeFromString<List<GameSite>>(reRead) }.getOrDefault(emptyList())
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
