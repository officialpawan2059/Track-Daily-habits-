package com.example.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.DateLogic
import com.example.data.AppLanguage
import com.example.data.Habit
import com.example.data.HabitType
import com.example.data.UserSettings
import com.example.ui.theme.GlassWhiteStrong
import com.example.ui.theme.LocalHabitColors

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditHabitSheet(
    editingHabit: Habit?,
    onDismiss: () -> Unit,
    onSave: (title: String, type: HabitType, unit: String, dailyTarget: Int, category: String) -> Unit,
    onDelete: ((String) -> Unit)?
) {
    val habitColors = LocalHabitColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var title by remember(editingHabit) { mutableStateOf(editingHabit?.title.orEmpty()) }
    var habitType by remember(editingHabit) {
        mutableStateOf(editingHabit?.typeEnum() ?: HabitType.GOOD)
    }
    var unit by remember(editingHabit) {
        mutableStateOf(
            editingHabit?.unit ?: if (habitType == HabitType.GOOD) "session" else "cigs"
        )
    }
    var dailyTarget by remember(editingHabit) {
        mutableIntStateOf(
            editingHabit?.dailyTarget?.toInt() ?: if (habitType == HabitType.GOOD) 1 else 4
        )
    }
    var category by remember(editingHabit) {
        mutableStateOf(editingHabit?.category ?: "Lifestyle")
    }

    val quickUnits = if (habitType == HabitType.GOOD) {
        listOf("session", "day", "chapter", "mins", "glass", "km")
    } else {
        listOf("ml", "cigs", "snack", "mins", "cup")
    }
    val categories = listOf("Fitness", "Health", "Learning", "Routine", "Lifestyle")

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = GlassWhiteStrong,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (editingHabit != null) "Edit Habit" else "New Habit",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = habitType == HabitType.GOOD,
                    onClick = {
                        habitType = HabitType.GOOD
                        if (editingHabit == null) {
                            unit = "session"
                            dailyTarget = 1
                        } else if (dailyTarget < 1) {
                            dailyTarget = 1
                        }
                    },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = habitColors.goodContainer,
                        activeContentColor = habitColors.onGoodContainer
                    ),
                    modifier = Modifier.testTag("type_good_button")
                ) {
                    Text("Good Habit")
                }

                SegmentedButton(
                    selected = habitType == HabitType.BAD,
                    onClick = {
                        habitType = HabitType.BAD
                        if (editingHabit == null) {
                            unit = "cigs"
                            dailyTarget = 4
                        }
                    },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = habitColors.badContainer,
                        activeContentColor = habitColors.onBadContainer
                    ),
                    modifier = Modifier.testTag("type_bad_button")
                ) {
                    Text("Bad Habit")
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 60) title = it },
                label = { Text("Habit Name") },
                placeholder = {
                    Text(
                        if (habitType == HabitType.GOOD) "e.g., Morning Run, Read Chapter"
                        else "e.g., Smoking, Drinking, Late Snacks"
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("habit_title_input")
            )

            OutlinedTextField(
                value = unit,
                onValueChange = { if (it.length <= 20) unit = it },
                label = { Text("Tracking Unit") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("habit_unit_input")
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                quickUnits.forEach { preset ->
                    FilterChip(
                        selected = unit.equals(preset, ignoreCase = true),
                        onClick = { unit = preset },
                        label = { Text(preset) }
                    )
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (habitType == HabitType.GOOD) "Daily Target" else "Daily Max Limit",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = if (habitType == HabitType.BAD && dailyTarget == 0) {
                                "0 = avoid completely to stay green"
                            } else {
                                "$dailyTarget ${unit.ifBlank { "times" }} / day"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val minVal = if (habitType == HabitType.GOOD) 1 else 0
                        IconButton(
                            onClick = { if (dailyTarget > minVal) dailyTarget-- },
                            enabled = dailyTarget > minVal
                        ) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Decrease target")
                        }
                        Text(
                            text = "$dailyTarget",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                        IconButton(
                            onClick = { if (dailyTarget < 100) dailyTarget++ }
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Increase target")
                        }
                    }
                }
            }

            Text(
                text = "Category",
                style = MaterialTheme.typography.labelLarge
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                categories.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = {
                    onSave(
                        title.trim(),
                        habitType,
                        unit.trim().ifBlank { "times" },
                        dailyTarget,
                        category
                    )
                },
                enabled = title.trim().isNotEmpty(),
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (habitType == HabitType.GOOD) habitColors.good else habitColors.bad,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_habit_button")
            ) {
                Text(text = if (editingHabit != null) "Save Changes" else "Add Habit")
            }

            if (editingHabit != null && onDelete != null) {
                TextButton(
                    onClick = { onDelete(editingHabit.id) },
                    colors = ButtonDefaults.textButtonColors(contentColor = habitColors.bad),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("delete_habit_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Delete Habit")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsSheet(
    settings: UserSettings,
    userEmail: String?,
    onDismiss: () -> Unit,
    onSaveSettings: (resetHour: Int, language: AppLanguage) -> Unit,
    onSignOut: () -> Unit
) {
    val habitColors = LocalHabitColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedHour by remember(settings) { mutableIntStateOf(settings.resetHour.toInt().coerceIn(0, 4)) }
    var selectedLanguage by remember(settings) { mutableStateOf(settings.languageEnum()) }
    val copy = com.example.core.copyFor(selectedLanguage)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = GlassWhiteStrong,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = copy.settingsTitle,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = copy.languageTitle,
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = copy.languageDesc,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = selectedLanguage == AppLanguage.EN,
                        onClick = {
                            selectedLanguage = AppLanguage.EN
                            onSaveSettings(selectedHour, AppLanguage.EN)
                        },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = habitColors.goodContainer,
                            activeContentColor = habitColors.onGoodContainer
                        ),
                        modifier = Modifier.testTag("settings_lang_en")
                    ) {
                        Text("English")
                    }
                    SegmentedButton(
                        selected = selectedLanguage == AppLanguage.HINGLISH,
                        onClick = {
                            selectedLanguage = AppLanguage.HINGLISH
                            onSaveSettings(selectedHour, AppLanguage.HINGLISH)
                        },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = habitColors.goodContainer,
                            activeContentColor = habitColors.onGoodContainer
                        ),
                        modifier = Modifier.testTag("settings_lang_hinglish")
                    ) {
                        Text("Hinglish")
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = copy.resetTimeTitle,
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = copy.resetTimeDesc,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    (0..3).forEach { hour ->
                        FilterChip(
                            selected = selectedHour == hour,
                            onClick = {
                                selectedHour = hour
                                onSaveSettings(hour, selectedLanguage)
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = habitColors.goodContainer,
                                selectedLabelColor = habitColors.onGoodContainer
                            ),
                            label = { Text(DateLogic.formatResetHourLabel(hour)) },
                            modifier = Modifier.testTag("reset_hour_$hour")
                        )
                    }
                }
            }

            HorizontalDivider(color = habitColors.glassBorder)

            if (!userEmail.isNullOrBlank()) {
                Text(
                    text = "${copy.signedInAs} $userEmail",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            OutlinedButton(
                onClick = onSignOut,
                shape = RoundedCornerShape(50.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = habitColors.bad),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                    contentDescription = null
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(copy.signOutLabel)
            }
        }
    }
}
