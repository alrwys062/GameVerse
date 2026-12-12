package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.unit.dp
import com.example.data.model.ControlMode
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentGold
import com.example.ui.theme.AccentGreen
import com.example.ui.theme.AccentPink
import com.example.ui.theme.CosmicBackground
import com.example.ui.theme.CosmicCard
import com.example.ui.theme.PrimaryPurple
import com.example.ui.viewmodel.AiAssistantUiState

private enum class AiToolTab(val ar: String, val en: String, val hintAr: String, val hintEn: String) {
    RECOMMEND("توصية ألعاب", "Recommend", "مثال: أريد لعبة تصويب سريعة أو ألغاز هادئة", "e.g. Fast shooter or chill puzzle"),
    SEARCH("بحث ذكي", "Smart Search", "مثال: ألعاب سيارات أو ألعاب كمبيوتر قديمة", "e.g. racing games or retro DOS"),
    CONTROLS("شرح التحكم", "Controls", "اكتب اسم اللعبة (مثلاً IGI 1 أو 2048)", "Game name (e.g. IGI 1 or 2048)"),
    TROUBLESHOOT("حل المشاكل", "Troubleshoot", "صف المشكلة (مثلاً الشاشة سوداء أو بطء)", "Describe issue (e.g. lag or black screen)")
}

@Composable
fun AiAssistantDialog(
    isArabic: Boolean,
    hasGeminiKey: Boolean,
    aiState: AiAssistantUiState,
    onRecommend: (String) -> Unit,
    onSmartSearch: (String) -> Unit,
    onExplainControls: (String) -> Unit,
    onTroubleshoot: (String) -> Unit,
    onApplyPreset: (ControlMode) -> Unit,
    onOpenSettingsForKey: () -> Unit,
    onDismiss: () -> Unit
) {
    var selectedTab by remember { mutableStateOf(AiToolTab.RECOMMEND) }
    var promptText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CosmicCard,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = AccentGold)
                Text(if (isArabic) "مساعد الألعاب الذكي AI" else "GameVerse AI Assistant")
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!hasGeminiKey) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = AccentGold.copy(alpha = 0.16f)
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (isArabic) {
                                    "أضف مفتاح Gemini API الخاص بك في الإعدادات لتفعيل الذكاء الاصطناعي."
                                } else {
                                    "Enter your Gemini API key in Settings to enable AI features."
                                },
                                color = AccentGold,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            TextButton(onClick = {
                                onDismiss()
                                onOpenSettingsForKey()
                            }) {
                                Text(if (isArabic) "الانتقال إلى الإعدادات ←" else "Go to Settings ->", color = AccentCyan)
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AiToolTab.entries.forEach { tab ->
                        FilterChip(
                            selected = selectedTab == tab,
                            onClick = { selectedTab = tab },
                            label = { Text(if (isArabic) tab.ar else tab.en) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PrimaryPurple,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }

                OutlinedTextField(
                    value = promptText,
                    onValueChange = { promptText = it },
                    placeholder = { Text(if (isArabic) selectedTab.hintAr else selectedTab.hintEn) },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = {
                        val input = promptText.trim().ifBlank {
                            if (selectedTab == AiToolTab.CONTROLS) "IGI 1"
                            else if (isArabic) "اقترح لي لعبة ممتعة" else "Suggest a fun game"
                        }
                        when (selectedTab) {
                            AiToolTab.RECOMMEND -> onRecommend(input)
                            AiToolTab.SEARCH -> onSmartSearch(input)
                            AiToolTab.CONTROLS -> onExplainControls(input)
                            AiToolTab.TROUBLESHOOT -> onTroubleshoot(input)
                        }
                    },
                    enabled = !aiState.isLoading,
                    colors = ButtonDefaults.buttonColors(containerColor = AccentCyan, contentColor = CosmicBackground),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isArabic) "اسأل المساعد" else "Ask AI")
                }

                if (aiState.isLoading) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(color = AccentCyan)
                    }
                }

                aiState.errorText?.let { err ->
                    Surface(shape = RoundedCornerShape(12.dp), color = AccentPink.copy(alpha = 0.16f)) {
                        Text(text = err, color = AccentPink, modifier = Modifier.padding(12.dp))
                    }
                }

                aiState.responseText?.let { resp ->
                    Surface(shape = RoundedCornerShape(14.dp), color = CosmicBackground) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(text = resp, color = Color.White, style = MaterialTheme.typography.bodyMedium)
                            aiState.suggestedControlPreset?.let { preset ->
                                Button(
                                    onClick = { onApplyPreset(preset.recommendedMode) },
                                    colors = ButtonDefaults.buttonColors(containerColor = AccentGreen, contentColor = CosmicBackground),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(if (isArabic) "تفعيل كافتراضي: ${preset.actionSummary}" else "Set Default: ${preset.actionSummary}")
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isArabic) "إغلاق" else "Close")
            }
        }
    )
}
