package com.example.data.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentGold
import com.example.ui.theme.AccentGreen
import com.example.ui.theme.AccentOrange
import com.example.ui.theme.AccentPink
import com.example.ui.theme.PrimaryPurple
import kotlinx.serialization.Serializable

@Serializable
enum class SiteCategory(
    val arabicLabel: String,
    val englishLabel: String,
    val badgeColorHex: Long
) {
    BROWSER("متصفح", "Browser", 0xFFFF5C8A),
    ANDROID_ONLINE("أندرويد أونلاين", "Android Online", 0xFF22D3EE),
    CLOUD_PC("سحابي (كمبيوتر)", "Cloud PC", 0xFF34D399),
    CLASSIC_PC("كمبيوتر قديم", "Classic PC / DOS", 0xFFFFC53D),
    FLASH("فلاش", "Flash", 0xFFFF8C42);

    fun color(): Color = Color(badgeColorHex)
}

@Serializable
data class GameSite(
    val id: String,
    val name: String,
    val url: String,
    val category: SiteCategory,
    val isCustom: Boolean = false
) {
    fun initialLetter(): String {
        val clean = name.trim()
        return if (clean.isNotEmpty()) clean.first().toString() else "G"
    }

    fun accentColor(): Color {
        val palette = listOf(AccentCyan, AccentPink, AccentGold, PrimaryPurple, AccentOrange, AccentGreen)
        val index = kotlin.math.abs(id.hashCode()) % palette.size
        return palette[index]
    }
}

enum class OfflineGameType(
    val arabicLabel: String,
    val englishLabel: String,
    val badgeColor: Color
) {
    BUILTIN_HTML5("HTML5 مدمجة", "Built-in HTML5", AccentCyan),
    IMPORTED_HTML5("HTML5 مستوردة", "Imported HTML5", PrimaryPurple),
    SWF_RUFFLE("فلاش (Ruffle)", "Flash (SWF)", AccentOrange),
    DOS_JSDOS("دوس (js-dos)", "DOS (js-dos)", AccentGold),
    ROM_NES("NES", "NES", AccentPink),
    ROM_SNES("SNES", "SNES", PrimaryPurple),
    ROM_GBA("GBA", "GBA", AccentCyan),
    ROM_GENESIS("Genesis", "Genesis", AccentGreen),
    ROM_PS1("PS1", "PlayStation 1", AccentOrange)
}

data class OfflineGame(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val type: OfflineGameType,
    val launchUrl: String,
    val cardColor: Color,
    val isBuiltIn: Boolean = true,
    val fileSizeBytes: Long = 0L,
    val addedAt: Long = 0L
)

data class HomeCategoryTile(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val circleColor: Color,
    val siteCategory: SiteCategory? = null,
    val openOffline: Boolean = false
)

val defaultHomeCategories = listOf(
    HomeCategoryTile(
        id = "cat_android",
        titleAr = "ألعاب أندرويد",
        titleEn = "Android Games",
        circleColor = AccentCyan,
        siteCategory = SiteCategory.ANDROID_ONLINE
    ),
    HomeCategoryTile(
        id = "cat_browser",
        titleAr = "ألعاب متصفح",
        titleEn = "Browser Games",
        circleColor = AccentPink,
        siteCategory = SiteCategory.BROWSER
    ),
    HomeCategoryTile(
        id = "cat_classic",
        titleAr = "كمبيوتر قديمة",
        titleEn = "Classic PC",
        circleColor = AccentGold,
        siteCategory = SiteCategory.CLASSIC_PC
    ),
    HomeCategoryTile(
        id = "cat_retro",
        titleAr = "ألعاب ريترو",
        titleEn = "Retro & ROMs",
        circleColor = PrimaryPurple,
        openOffline = true
    ),
    HomeCategoryTile(
        id = "cat_flash",
        titleAr = "ألعاب فلاش",
        titleEn = "Flash Games",
        circleColor = AccentOrange,
        siteCategory = SiteCategory.FLASH
    ),
    HomeCategoryTile(
        id = "cat_cloud",
        titleAr = "ألعاب سحابية",
        titleEn = "Cloud Gaming",
        circleColor = AccentGreen,
        siteCategory = SiteCategory.CLOUD_PC
    )
)

data class AppSettings(
    val darkMode: Boolean = true,
    val isArabicRtl: Boolean = true,
    val parentalLockEnabled: Boolean = false,
    val parentalPinHash: String = "",
    val keepScreenOn: Boolean = true,
    val autoRotateInPlayer: Boolean = true,
    val blockPopups: Boolean = true,
    val defaultDesktopMode: Boolean = false
)
