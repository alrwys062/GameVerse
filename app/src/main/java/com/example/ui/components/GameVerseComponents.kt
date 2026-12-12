package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import kotlinx.coroutines.launch
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Games
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Games
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.GameSite
import com.example.data.model.SiteCategory
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentGold
import com.example.ui.theme.AccentPink
import com.example.ui.theme.CosmicBackground
import com.example.ui.theme.PrimaryPurple

/**
 * Custom drawn signature GameVerse gamepad icon matching the attached app icon & style mockup:
 * white rounded silhouette with dark indigo D-pad and 4 colored ABXY dots.
 */
@Composable
fun GameVerseControllerGraphic(
    modifier: Modifier = Modifier,
    bodyColor: Color = Color.White,
    dpadColor: Color = CosmicBackground
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Left & right angled grips + central rounded bridge
        val path = Path().apply {
            moveTo(w * 0.24f, h * 0.22f)
            lineTo(w * 0.76f, h * 0.22f)
            cubicTo(w * 0.92f, h * 0.22f, w * 0.98f, h * 0.45f, w * 0.94f, h * 0.72f)
            cubicTo(w * 0.91f, h * 0.87f, w * 0.78f, h * 0.90f, w * 0.70f, h * 0.76f)
            lineTo(w * 0.64f, h * 0.66f)
            lineTo(w * 0.36f, h * 0.66f)
            lineTo(w * 0.30f, h * 0.76f)
            cubicTo(w * 0.22f, h * 0.90f, w * 0.09f, h * 0.87f, w * 0.06f, h * 0.72f)
            cubicTo(w * 0.02f, h * 0.45f, w * 0.08f, h * 0.22f, w * 0.24f, h * 0.22f)
            close()
        }
        drawPath(path = path, color = bodyColor)

        // D-pad on left
        val dpadThickness = w * 0.075f
        val dpadLength = w * 0.20f
        val dpadCenterX = w * 0.27f
        val dpadCenterY = h * 0.46f
        drawRoundRect(
            color = dpadColor,
            topLeft = Offset(dpadCenterX - dpadLength / 2f, dpadCenterY - dpadThickness / 2f),
            size = Size(dpadLength, dpadThickness),
            cornerRadius = CornerRadius(dpadThickness * 0.35f)
        )
        drawRoundRect(
            color = dpadColor,
            topLeft = Offset(dpadCenterX - dpadThickness / 2f, dpadCenterY - dpadLength / 2f),
            size = Size(dpadThickness, dpadLength),
            cornerRadius = CornerRadius(dpadThickness * 0.35f)
        )

        // 4 colored ABXY dots on right
        val dotRadius = w * 0.048f
        val abxyX = w * 0.73f
        val abxyY = h * 0.46f
        val offset = w * 0.095f

        drawCircle(color = AccentGold, radius = dotRadius, center = Offset(abxyX, abxyY - offset))
        drawCircle(color = AccentCyan, radius = dotRadius, center = Offset(abxyX - offset, abxyY))
        drawCircle(color = AccentPink, radius = dotRadius, center = Offset(abxyX + offset, abxyY))
        drawCircle(color = PrimaryPurple, radius = dotRadius, center = Offset(abxyX, abxyY + offset))
    }
}

@Composable
fun GameVerseSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    testTag: String = "search_input"
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp),
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        tonalElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = placeholder,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                androidx.compose.foundation.text.BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    cursorBrush = androidx.compose.ui.graphics.SolidColor(AccentCyan),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(testTag)
                )
            }
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Clear",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

enum class BottomNavTab(
    val route: String,
    val titleAr: String,
    val titleEn: String,
    val activeIcon: ImageVector,
    val inactiveIcon: ImageVector
) {
    HOME("home", "الرئيسية", "Home", Icons.Filled.Home, Icons.Outlined.Home),
    SITES("sites", "المواقع", "Sites", Icons.Filled.Language, Icons.Outlined.Language),
    OFFLINE("offline", "أوفلاين", "Offline", Icons.Filled.Games, Icons.Outlined.Games),
    FAVORITES("favorites", "المفضلة", "Favorites", Icons.Filled.Favorite, Icons.Outlined.FavoriteBorder),
    SETTINGS("settings", "الإعدادات", "Settings", Icons.Filled.Settings, Icons.Outlined.Settings)
}

@Composable
fun GameVerseBottomBar(
    currentRoute: String,
    isArabic: Boolean,
    onSelectTab: (BottomNavTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(24.dp)
                ),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            shadowElevation = 8.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BottomNavTab.entries.forEach { tab ->
                    val selected = currentRoute == tab.route
                    val contentColor = if (selected) AccentCyan else MaterialTheme.colorScheme.onSurfaceVariant
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onSelectTab(tab) }
                            .padding(vertical = 6.dp)
                            .testTag("nav_tab_${tab.route}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (selected) tab.activeIcon else tab.inactiveIcon,
                            contentDescription = if (isArabic) tab.titleAr else tab.titleEn,
                            tint = contentColor,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (isArabic) tab.titleAr else tab.titleEn,
                            color = contentColor,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 11.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun SiteEditorDialog(
    initialSite: GameSite?,
    isArabic: Boolean,
    onPickCoverImage: suspend (android.net.Uri) -> Result<String> = { Result.failure(IllegalStateException("Unavailable")) },
    onDismiss: () -> Unit,
    onConfirm: (SiteEditorDraft) -> Unit
) {
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var name by remember { mutableStateOf(initialSite?.name ?: "") }
    var url by remember { mutableStateOf(initialSite?.url ?: "") }
    var category by remember { mutableStateOf(initialSite?.category ?: SiteCategory.BROWSER) }
    var descriptionText by remember {
        mutableStateOf(
            if (isArabic) initialSite?.descriptionAr.orEmpty() else initialSite?.descriptionEn.orEmpty()
        )
    }
    var iconSymbol by remember { mutableStateOf(initialSite?.iconSymbol.orEmpty()) }
    var customAccentColorHex by remember { mutableStateOf(initialSite?.customAccentColorHex) }
    var imageUri by remember { mutableStateOf(initialSite?.imageUri) }
    var selectedGenres by remember { mutableStateOf(initialSite?.genreTags?.toSet() ?: emptySet()) }
    var requiresPcControls by remember { mutableStateOf(initialSite?.requiresPcControls ?: false) }
    var openExternalBrowser by remember { mutableStateOf(initialSite?.openExternalBrowser ?: false) }
    var expanded by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val coverPickerLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = onPickCoverImage(uri)
                res.onSuccess { localPath -> imageUri = localPath }
                    .onFailure { errorMsg = it.localizedMessage ?: "Failed to load cover" }
            }
        }
    }

    val colorSwatches = listOf(0xFF22D3EE, 0xFF7C5CFF, 0xFFFF5C8A, 0xFFFFC53D, 0xFF34D399, 0xFFFF8C42)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
        title = {
            Text(
                text = if (initialSite == null) {
                    if (isArabic) "إضافة موقع ألعاب" else "Add Game Site"
                } else {
                    if (isArabic) "تعديل وتخصيص الموقع" else "Edit & Customize Site"
                },
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            androidx.compose.foundation.lazy.LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    OutlinedTextField(
                        value = name,
                        onValueChange = {
                            name = it
                            errorMsg = null
                        },
                        label = { Text(if (isArabic) "اسم الموقع" else "Site Name") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("site_name_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AccentCyan,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                        )
                    )
                }

                item {
                    OutlinedTextField(
                        value = url,
                        onValueChange = {
                            url = it
                            errorMsg = null
                        },
                        label = { Text(if (isArabic) "رابط الموقع (URL)" else "Site URL") },
                        placeholder = { Text("https://example.com") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("site_url_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AccentCyan,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                        )
                    )
                }

                item {
                    ExposedDropdownMenuBox(
                        expanded = expanded,
                        onExpandedChange = { expanded = !expanded }
                    ) {
                        OutlinedTextField(
                            value = if (isArabic) category.arabicLabel else category.englishLabel,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(if (isArabic) "القسم" else "Category") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = AccentCyan,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline
                            )
                        )
                        ExposedDropdownMenu(
                            expanded = expanded,
                            onDismissRequest = { expanded = false }
                        ) {
                            SiteCategory.entries.forEach { cat ->
                                DropdownMenuItem(
                                    text = { Text(if (isArabic) cat.arabicLabel else cat.englishLabel) },
                                    onClick = {
                                        category = cat
                                        expanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                item {
                    OutlinedTextField(
                        value = descriptionText,
                        onValueChange = { descriptionText = it },
                        label = { Text(if (isArabic) "وصف قصير (اختياري)" else "Short Description (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = iconSymbol,
                            onValueChange = { if (it.length <= 2) iconSymbol = it },
                            label = { Text(if (isArabic) "أيقونة/حرف" else "Icon") },
                            placeholder = { Text("🎮") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        androidx.compose.material3.OutlinedButton(
                            onClick = {
                                coverPickerLauncher.launch(
                                    androidx.activity.result.PickVisualMediaRequest(
                                        androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly
                                    )
                                )
                            },
                            modifier = Modifier.weight(1.4f)
                        ) {
                            Text(
                                text = if (imageUri != null) {
                                    if (isArabic) "تغيير الغلاف ✓" else "Change Cover ✓"
                                } else {
                                    if (isArabic) "صورة غلاف" else "Cover Image"
                                }
                            )
                        }
                        if (imageUri != null) {
                            IconButton(onClick = { imageUri = null }) {
                                Icon(Icons.Default.Close, contentDescription = "Remove cover", tint = AccentPink)
                            }
                        }
                    }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (isArabic) "لون الأيقونة المميز:" else "Custom Accent Color:",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            colorSwatches.forEach { hex ->
                                val selected = customAccentColorHex == hex
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(Color(hex))
                                        .border(
                                            width = if (selected) 3.dp else 1.dp,
                                            color = if (selected) Color.White else Color.White.copy(alpha = 0.25f),
                                            shape = CircleShape
                                        )
                                        .clickable {
                                            customAccentColorHex = if (selected) null else hex
                                        }
                                )
                            }
                        }
                    }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (isArabic) "تصنيفات الموقع:" else "Genre Tags:",
                            style = MaterialTheme.typography.labelLarge
                        )
                        androidx.compose.foundation.layout.FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            com.example.data.model.GameGenreTag.entries.forEach { tag ->
                                val chosen = selectedGenres.contains(tag)
                                androidx.compose.material3.FilterChip(
                                    selected = chosen,
                                    onClick = {
                                        selectedGenres = if (chosen) selectedGenres - tag else selectedGenres + tag
                                    },
                                    label = {
                                        Text(
                                            text = if (isArabic) tag.arabicLabel else tag.englishLabel,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = tag.color(),
                                        selectedLabelColor = CosmicBackground
                                    )
                                )
                            }
                        }
                    }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(if (isArabic) "تفعيل تحكم الكمبيوتر (WASD + ماوس)" else "PC Controls (WASD + Mouse)")
                            androidx.compose.material3.Switch(
                                checked = requiresPcControls,
                                onCheckedChange = { requiresPcControls = it }
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(if (isArabic) "فتح في المتصفح الخارجي افتراضياً" else "Open in External Browser")
                            androidx.compose.material3.Switch(
                                checked = openExternalBrowser,
                                onCheckedChange = { openExternalBrowser = it }
                            )
                        }
                    }
                }

                if (errorMsg != null) {
                    item {
                        Text(
                            text = errorMsg!!,
                            color = AccentPink,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmedName = name.trim()
                    val trimmedUrl = url.trim()
                    when {
                        trimmedName.isEmpty() -> {
                            errorMsg = if (isArabic) "الرجاء إدخال اسم الموقع" else "Please enter site name"
                        }
                        trimmedUrl.isEmpty() || !trimmedUrl.contains(".") -> {
                            errorMsg = if (isArabic) "الرجاء إدخال رابط صحيح" else "Please enter a valid URL"
                        }
                        else -> onConfirm(
                            SiteEditorDraft(
                                name = trimmedName,
                                url = trimmedUrl,
                                category = category,
                                requiresPcControls = requiresPcControls,
                                description = descriptionText.trim().ifEmpty { null },
                                genreTags = selectedGenres.toList(),
                                iconSymbol = iconSymbol.trim().ifEmpty { null },
                                imageUri = imageUri,
                                customAccentColorHex = customAccentColorHex,
                                openExternalBrowser = openExternalBrowser
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple),
                modifier = Modifier.testTag("save_site_button")
            ) {
                Text(if (isArabic) "حفظ" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isArabic) "إلغاء" else "Cancel")
            }
        }
    )
}

data class SiteEditorDraft(
    val name: String,
    val url: String,
    val category: SiteCategory,
    val requiresPcControls: Boolean = false,
    val description: String? = null,
    val genreTags: List<com.example.data.model.GameGenreTag> = emptyList(),
    val iconSymbol: String? = null,
    val imageUri: String? = null,
    val customAccentColorHex: Long? = null,
    val openExternalBrowser: Boolean = false
)

@Composable
fun ParentalPinDialog(
    isSettingPin: Boolean,
    isArabic: Boolean,
    onDismiss: () -> Unit,
    onVerifyOrSave: (String) -> Boolean
) {
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
        icon = {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(PrimaryPurple.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = AccentCyan)
            }
        },
        title = {
            Text(
                text = if (isSettingPin) {
                    if (isArabic) "تعيين رمز قفل الأطفال" else "Set Parental Lock PIN"
                } else {
                    if (isArabic) "قفل الأطفال مفعّل" else "Parental Lock"
                },
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (isSettingPin) {
                        if (isArabic) "أدخل رمزاً مكوناً من 4 أرقام لحماية فتح المواقع." else "Enter a 4-digit PIN to protect online sites."
                    } else {
                        if (isArabic) "أدخل الرمز السري للمتابعة." else "Enter your 4-digit PIN to continue."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = pin,
                    onValueChange = { input ->
                        if (input.length <= 4 && input.all { it.isDigit() }) {
                            pin = input
                            error = false
                        }
                    },
                    label = { Text(if (isArabic) "الرمز (4 أرقام)" else "4-Digit PIN") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    isError = error,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pin_input")
                )
                if (error) {
                    Text(
                        text = if (isSettingPin) {
                            if (isArabic) "يجب أن يتكون الرمز من 4 أرقام" else "PIN must be 4 digits"
                        } else {
                            if (isArabic) "الرمز غير صحيح" else "Incorrect PIN"
                        },
                        color = AccentPink,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (pin.length < 4) {
                        error = true
                    } else {
                        val ok = onVerifyOrSave(pin)
                        if (!ok) error = true
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple)
            ) {
                Text(if (isArabic) "تأكيد" else "Confirm")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isArabic) "إلغاء" else "Cancel")
            }
        }
    )
}

fun formatDuration(seconds: Long, isArabic: Boolean): String {
    val mins = seconds / 60
    val hrs = mins / 60
    val remMins = mins % 60
    return when {
        hrs > 0 -> if (isArabic) "${hrs}س ${remMins}د" else "${hrs}h ${remMins}m"
        mins > 0 -> if (isArabic) "$mins دقيقة" else "${mins}m"
        else -> if (isArabic) "$seconds ثانية" else "${seconds}s"
    }
}
