package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.AppCopy
import com.example.core.copyFor
import com.example.data.AiHabitSuggestion
import com.example.data.HabitType
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GlassSpecHighlight
import com.example.ui.theme.LiquidGlassPillButton
import com.example.ui.theme.LocalHabitColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiCoachScreen(
    state: DashboardUiState.Success,
    aiState: AiSuggestionsUiState,
    addedTitles: Set<String>,
    onAskGemini: (String) -> Unit,
    onAddSuggestion: (AiHabitSuggestion) -> Unit,
    modifier: Modifier = Modifier
) {
    val habitColors = LocalHabitColors.current
    val copy = copyFor(state.settings.languageEnum())
    var promptText by rememberSaveable { mutableStateOf("") }

    val quickPrompts = if (copy.isHinglish) {
        listOf(
            "Mujhe smoking aur beer kam karni hai aur morning workout shuru karna hai",
            "Focus improve karne aur late night scrolling kam karne ki habits batao",
            "Balanced health, sleep aur daily reading habits suggest karo"
        )
    } else {
        listOf(
            "I want to cut down on drinking & smoking, and build a morning workout routine",
            "Suggest habits to improve focus and reduce late-night screen scrolling",
            "Give me balanced health, sleep, and daily reading habits"
        )
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .navigationBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 124.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "coach_header") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(habitColors.goodContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = habitColors.goodDeep,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = copy.coachTitle,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = copy.coachSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item(key = "prompt_box") {
                GlassCard(
                    shape = RoundedCornerShape(26.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        OutlinedTextField(
                            value = promptText,
                            onValueChange = { promptText = it },
                            label = { Text(copy.coachInputLabel) },
                            placeholder = { Text(copy.coachInputPlaceholder) },
                            minLines = 3,
                            maxLines = 5,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ai_prompt_input")
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            quickPrompts.forEachIndexed { idx, chipPrompt ->
                                AssistChip(
                                    onClick = {
                                        promptText = chipPrompt
                                        onAskGemini(chipPrompt)
                                    },
                                    label = {
                                        val shortChip = when (idx) {
                                            0 -> if (copy.isHinglish) "Smoking/Beer + Fitness" else "Cut smoking + Fitness"
                                            1 -> if (copy.isHinglish) "Focus + Screen kam" else "Focus + Screen time"
                                            else -> if (copy.isHinglish) "Sleep + Reading" else "Sleep + Reading"
                                        }
                                        Text(shortChip)
                                    }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        val canAsk = promptText.isNotBlank() && aiState !is AiSuggestionsUiState.Loading
                        LiquidGlassPillButton(
                            onClick = { if (canAsk) onAskGemini(promptText) },
                            containerColor = if (canAsk) habitColors.good else habitColors.good.copy(alpha = 0.45f),
                            accentBorderColor = GlassSpecHighlight,
                            elevation = if (canAsk) 6.dp else 0.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .testTag("ask_gemini_button")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (aiState is AiSuggestionsUiState.Loading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp,
                                        color = Color.White
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = copy.coachLoadingBtn,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.White
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = copy.coachSuggestBtn,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }

            when (aiState) {
                is AiSuggestionsUiState.Idle -> {
                    item(key = "ai_idle") {
                        GlassCard(
                            shape = RoundedCornerShape(22.dp),
                            elevation = 3.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = copy.coachIdleHint,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }

                is AiSuggestionsUiState.Loading -> {
                    item(key = "ai_loading") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = habitColors.good)
                        }
                    }
                }

                is AiSuggestionsUiState.Error -> {
                    item(key = "ai_error") {
                        GlassCard(
                            containerColor = habitColors.badGlass,
                            accentBorderColor = habitColors.bad,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = habitColors.bad
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = aiState.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = habitColors.onBadContainer
                                )
                            }
                        }
                    }
                }

                is AiSuggestionsUiState.Success -> {
                    items(
                        count = aiState.suggestions.size,
                        key = { index ->
                            val s = aiState.suggestions[index]
                            "${index}_${s.habitType.name}_${s.title}"
                        }
                    ) { index ->
                        val suggestion = aiState.suggestions[index]
                        val isAdded = addedTitles.contains(suggestion.title) ||
                            state.habits.any { it.title.equals(suggestion.title, ignoreCase = true) }
                        SuggestionCard(
                            suggestion = suggestion,
                            isAdded = isAdded,
                            copy = copy,
                            onAdd = { onAddSuggestion(suggestion) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SuggestionCard(
    suggestion: AiHabitSuggestion,
    isAdded: Boolean,
    copy: AppCopy,
    onAdd: () -> Unit
) {
    val habitColors = LocalHabitColors.current
    val isGood = suggestion.habitType == HabitType.GOOD
    val accent = if (isGood) habitColors.goodDeep else habitColors.bad
    val badgeBg = if (isGood) habitColors.goodContainer else habitColors.badContainer
    val onBadgeBg = if (isGood) habitColors.onGoodContainer else habitColors.onBadContainer

    GlassCard(
        accentBorderColor = if (isGood) habitColors.good else habitColors.bad,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(color = badgeBg, shape = RoundedCornerShape(8.dp)) {
                    Text(
                        text = if (isGood) "GOOD • ${suggestion.category}" else "BAD • ${suggestion.category}",
                        style = MaterialTheme.typography.labelSmall,
                        color = onBadgeBg,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                Text(
                    text = if (isGood) {
                        "${suggestion.dailyTarget} ${suggestion.unit}/day"
                    } else {
                        "Max ${suggestion.dailyTarget} ${suggestion.unit}/day"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = accent
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = suggestion.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (suggestion.reason.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = suggestion.reason,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            LiquidGlassPillButton(
                onClick = { if (!isAdded) onAdd() },
                containerColor = if (isAdded) habitColors.goodContainer else accent.copy(alpha = 0.16f),
                accentBorderColor = accent.copy(alpha = 0.55f),
                elevation = if (isAdded) 0.dp else 3.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("add_suggestion_${suggestion.title}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isAdded) Icons.Rounded.Check else Icons.Rounded.Add,
                        contentDescription = null,
                        tint = if (isAdded) habitColors.goodDeep else accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isAdded) copy.addedToTracker else copy.addToHabits,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isAdded) habitColors.goodDeep else accent
                    )
                }
            }
        }
    }
}
