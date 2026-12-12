package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ControlProfile
import com.example.data.model.GameSite
import com.example.data.model.LayoutPreset
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentGold
import com.example.ui.theme.AccentGreen
import com.example.ui.theme.AccentPink
import com.example.ui.theme.CosmicBackground
import com.example.ui.theme.PrimaryPurple

@Composable
fun ProfilesScreen(
    isArabic: Boolean,
    profiles: List<ControlProfile>,
    activeProfileId: String,
    sites: List<GameSite>,
    onActivateProfile: (String) -> Unit,
    onSaveProfile: (ControlProfile) -> Unit,
    onCreateCustomProfile: (nameAr: String, nameEn: String, base: ControlProfile?) -> Unit,
    onDeleteProfile: (String) -> Unit,
    onBindProfileToGame: (gameId: String, profileId: String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingProfile by remember { mutableStateOf<ControlProfile?>(null) }
    var bindingProfile by remember { mutableStateOf<ControlProfile?>(null) }
    var statusText by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 780.dp)
            .testTag("profiles_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = AccentCyan)
                    }
                    Column {
                        Text(
                            text = "PROFILES",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = AccentCyan
                        )
                        Text(
                            text = if (isArabic) "ملفات التحكم والحساسية وربطها بالألعاب" else "Control Profiles & Per-Game Binding",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Button(
                    onClick = { showCreateDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (isArabic) "ملف جديد" else "New")
                }
            }
        }

        statusText?.let { msg ->
            item {
                Surface(shape = RoundedCornerShape(14.dp), color = AccentGreen.copy(alpha = 0.2f)) {
                    Text(
                        text = msg,
                        color = AccentGreen,
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        items(profiles, key = { it.id }) { profile ->
            val isActive = profile.id == activeProfileId
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = if (isArabic) profile.nameAr else profile.nameEn,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = if (isActive) AccentGreen else Color.White
                                )
                                if (isActive) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = AccentGreen, modifier = Modifier.size(18.dp))
                                }
                            }
                            Text(
                                text = "${if (isArabic) profile.preset.arabicLabel else profile.preset.englishLabel} • Aim ${String.format("%.1fx", profile.aimSensitivity)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = AccentCyan
                            )
                        }
                        if (!isActive) {
                            Button(
                                onClick = {
                                    onActivateProfile(profile.id)
                                    statusText = if (isArabic) "تم تفعيل ملف ${profile.nameAr}" else "Activated ${profile.nameEn}"
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple)
                            ) {
                                Text(if (isArabic) "تفعيل" else "Activate")
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { editingProfile = profile }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (isArabic) "تعديل" else "Edit")
                        }
                        OutlinedButton(onClick = { bindingProfile = profile }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (isArabic) "ربط بلعبة" else "Bind Game")
                        }
                        if (!profile.isBuiltIn) {
                            IconButton(onClick = { onDeleteProfile(profile.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = AccentPink)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        var nameInput by remember { mutableStateOf("") }
        var selectedBase by remember { mutableStateOf(profiles.firstOrNull()) }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            title = { Text(if (isArabic) "إنشاء ملف تحكم جديد" else "Create Control Profile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text(if (isArabic) "اسم الملف (مثلاً: IGI Sniper)" else "Profile Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(if (isArabic) "نسخ من قالب:" else "Template:", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        profiles.take(3).forEach { p ->
                            FilterChip(
                                selected = selectedBase?.id == p.id,
                                onClick = { selectedBase = p },
                                label = { Text(p.nameEn) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = PrimaryPurple, selectedLabelColor = Color.White)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (nameInput.isNotBlank()) {
                            onCreateCustomProfile(nameInput, nameInput, selectedBase)
                            showCreateDialog = false
                            statusText = if (isArabic) "تم إنشاء وتفعيل الملف الجديد ✓" else "Created & activated profile ✓"
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentGreen, contentColor = CosmicBackground)
                ) {
                    Text(if (isArabic) "إنشاء" else "Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text(if (isArabic) "إلغاء" else "Cancel")
                }
            }
        )
    }

    editingProfile?.let { prof ->
        var draft by remember(prof.id) { mutableStateOf(prof) }
        AlertDialog(
            onDismissRequest = { editingProfile = null },
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            title = { Text(if (isArabic) "تعديل ${prof.nameAr}" else "Edit ${prof.nameEn}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text((if (isArabic) "حجم الأزرار: " else "Touch Scale: ") + String.format("%.2fx", draft.touchScale))
                    Slider(
                        value = draft.touchScale,
                        onValueChange = { draft = draft.copy(touchScale = it) },
                        valueRange = 0.75f..1.4f,
                        colors = SliderDefaults.colors(thumbColor = AccentCyan, activeTrackColor = PrimaryPurple)
                    )
                    Text((if (isArabic) "شفافية الأزرار: " else "Opacity: ") + "${(draft.touchAlpha * 100).toInt()}%")
                    Slider(
                        value = draft.touchAlpha,
                        onValueChange = { draft = draft.copy(touchAlpha = it) },
                        valueRange = 0.3f..1.0f,
                        colors = SliderDefaults.colors(thumbColor = AccentGold, activeTrackColor = PrimaryPurple)
                    )
                    Text((if (isArabic) "حساسية الحركة: " else "Move Sensitivity: ") + String.format("%.2fx", draft.moveSensitivity))
                    Slider(
                        value = draft.moveSensitivity,
                        onValueChange = { draft = draft.copy(moveSensitivity = it) },
                        valueRange = 0.4f..2.5f,
                        colors = SliderDefaults.colors(thumbColor = PrimaryPurple, activeTrackColor = AccentCyan)
                    )
                    Text((if (isArabic) "حساسية التصويب: " else "Aim Sensitivity: ") + String.format("%.2fx", draft.aimSensitivity))
                    Slider(
                        value = draft.aimSensitivity,
                        onValueChange = { draft = draft.copy(aimSensitivity = it) },
                        valueRange = 0.4f..3.0f,
                        colors = SliderDefaults.colors(thumbColor = AccentGreen, activeTrackColor = PrimaryPurple)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveProfile(draft)
                        editingProfile = null
                        statusText = if (isArabic) "تم حفظ تعديلات الملف ✓" else "Profile updated ✓"
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple)
                ) {
                    Text(if (isArabic) "حفظ" else "Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingProfile = null }) {
                    Text(if (isArabic) "إلغاء" else "Cancel")
                }
            }
        )
    }

    bindingProfile?.let { prof ->
        var expanded by remember { mutableStateOf(false) }
        var pickedSite by remember { mutableStateOf(sites.firstOrNull()) }
        AlertDialog(
            onDismissRequest = { bindingProfile = null },
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            title = { Text(if (isArabic) "ربط الملف بلعبة" else "Bind Profile to Game") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(if (isArabic) "سيتم تحميل ملف (${prof.nameAr}) تلقائياً عند فتح هذه اللعبة:" else "Auto-load (${prof.nameEn}) when launching:")
                    Box {
                        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
                            Text(pickedSite?.name ?: (if (isArabic) "اختر لعبة" else "Select Game"), color = AccentCyan)
                        }
                        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                            sites.take(25).forEach { site ->
                                DropdownMenuItem(
                                    text = { Text(site.name) },
                                    onClick = { pickedSite = site; expanded = false }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        pickedSite?.let { s ->
                            onBindProfileToGame(s.id, prof.id)
                            statusText = if (isArabic) "تم ربط (${prof.nameAr}) بـ ${s.name} ✓" else "Bound ${prof.nameEn} to ${s.name} ✓"
                        }
                        bindingProfile = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentGreen, contentColor = CosmicBackground)
                ) {
                    Text(if (isArabic) "ربط" else "Bind")
                }
            },
            dismissButton = {
                TextButton(onClick = { bindingProfile = null }) {
                    Text(if (isArabic) "إلغاء" else "Cancel")
                }
            }
        )
    }
}
