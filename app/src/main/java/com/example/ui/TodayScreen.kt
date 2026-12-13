package com.example.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalBar
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SmokingRooms
import androidx.compose.material.icons.rounded.SportsBar
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.AppCopy
import com.example.core.DateLogic
import com.example.core.copyFor
import com.example.data.AppLanguage
import com.example.data.Habit
import com.example.data.HabitType
import com.example.ui.theme.GlassActiveThumb
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GlassRecessedTrack
import com.example.ui.theme.GlassSpecHighlight
import com.example.ui.theme.LiquidGlassPillButton
import com.example.ui.theme.LocalHabitColors
import com.example.ui.theme.MontserratFamily
import com.example.ui.theme.OasisGreen
import com.example.ui.theme.SmokeRedDarkBg
import com.example.ui.theme.SmokeRedLightBg
import com.example.ui.theme.SpaceGroteskFamily

@Composable
fun TodayScreen(
    state: DashboardUiState.Success,
    onAdjustCount: (habitId: String, delta: Int) -> Unit,
    onEditHabit: (Habit) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAiCoach: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier
) {
    val habitColors = LocalHabitColors.current
    val currentLanguage = state.settings.languageEnum()
    val copy = copyFor(currentLanguage)

    val goodHabits = state.habits.filter { it.typeEnum() == HabitType.GOOD }
    val badHabits = state.habits.filter { it.typeEnum() == HabitType.BAD }

    val goodDoneCount = goodHabits.count { h ->
        (state.todayLogsByHabit[h.id] ?: 0) >= h.dailyTarget.toInt().coerceAtLeast(1)
    }
    val badOnTrackCount = badHabits.count { h ->
        (state.todayLogsByHabit[h.id] ?: 0) <= h.dailyTarget.toInt()
    }
    val totalTrackable = (goodHabits.size + badHabits.size).coerceAtLeast(1)
    val todayCompletionPercent = (((goodDoneCount + badOnTrackCount) * 100f) / totalTrackable).toInt().coerceIn(0, 100)

    val drinkingHabit = badHabits.firstOrNull { it.isDrinkingMlHabit() }
    val todayDrinkMl = drinkingHabit?.let { state.todayLogsByHabit[it.id] ?: 0 } ?: 0
    val smokingHabit = badHabits.firstOrNull { it.isSmokingHabit() }
    val todaySmokeCount = smokingHabit?.let { state.todayLogsByHabit[it.id] ?: 0 } ?: 0
    val smokingLimit = smokingHabit?.dailyTarget?.toInt()?.coerceAtLeast(1) ?: 4
    val badOverLimitCount = badHabits.count { h ->
        (state.todayLogsByHabit[h.id] ?: 0) > h.dailyTarget.toInt()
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
            // Oasis Photo-Matched Header with Pure White Golden-Ring Goal Logo + EN/Hinglish Switcher
            item(key = "header") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            // User's custom 3D Liquid Glass Calendar App Logo
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White,
                                shadowElevation = 6.dp,
                                border = BorderStroke(1.dp, GlassSpecHighlight),
                                modifier = Modifier.size(46.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_dailygoal_app_logo),
                                    contentDescription = "DailyGoal Logo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            Column {
                                Text(
                                    text = "DAILYGOAL",
                                    fontFamily = MontserratFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 19.sp,
                                    letterSpacing = 1.2.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Box {
                                    Text(
                                        text = copy.brandSubtitle,
                                        fontFamily = MontserratFamily,
                                        fontWeight = FontWeight.Normal,
                                        fontSize = 11.sp,
                                        letterSpacing = 0.8.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    // Subtle Oasis green swoop underline from reference photo
                                    Canvas(
                                        modifier = Modifier
                                            .matchParentSize()
                                            .padding(top = 11.dp)
                                    ) {
                                        val path = Path().apply {
                                            moveTo(0f, size.height * 0.55f)
                                            quadraticTo(
                                                size.width * 0.45f,
                                                size.height * 1.1f,
                                                size.width * 0.88f,
                                                size.height * 0.25f
                                            )
                                        }
                                        drawPath(
                                            path = path,
                                            color = OasisGreen.copy(alpha = 0.55f),
                                            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        GlassCard(
                            shape = CircleShape,
                            elevation = 4.dp
                        ) {
                            IconButton(
                                onClick = onOpenSettings,
                                modifier = Modifier.testTag("settings_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Settings,
                                    contentDescription = copy.settingsTitle,
                                    tint = MaterialTheme.colorScheme.onBackground
                                )
                            }
                        }
                    }

                    // Date + midnight reset + EN/Hinglish switcher cleanly arranged without squeezing
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = DateLogic.formatTodayHeader(state.logicalToday),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            GlassCard(
                                shape = RoundedCornerShape(50.dp),
                                elevation = 2.dp
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.NightsStay,
                                        contentDescription = null,
                                        tint = habitColors.amber,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "${copy.resetsPrefix} ${DateLogic.formatResetHourLabel(state.settings.resetHour.toInt())} • ${state.resetCountdown}",
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        // iOS 26/27 Liquid Glass segmented capsule toggle (recessed well + glowing active glass thumb)
                        GlassCard(
                            shape = RoundedCornerShape(50),
                            containerColor = GlassRecessedTrack,
                            elevation = 4.dp,
                            modifier = Modifier.testTag("language_toggle_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                LanguageChip(
                                    label = "EN",
                                    selected = currentLanguage == AppLanguage.EN,
                                    onClick = { onSelectLanguage(AppLanguage.EN) },
                                    testTag = "lang_en_chip"
                                )
                                LanguageChip(
                                    label = "Hinglish",
                                    selected = currentLanguage == AppLanguage.HINGLISH,
                                    onClick = { onSelectLanguage(AppLanguage.HINGLISH) },
                                    testTag = "lang_hinglish_chip"
                                )
                            }
                        }
                    }
                }
            }

            // Signature Oasis Photo-Matched Hero Card (Left Cropped Progress Arc + Right Stats + Mood)
            item(key = "oasis_hero") {
                OasisHeroCard(
                    completionPercent = todayCompletionPercent,
                    goodDoneCount = goodDoneCount,
                    goodTotal = goodHabits.size,
                    todayDrinkMl = todayDrinkMl,
                    todaySmokeCount = todaySmokeCount,
                    smokingLimit = smokingLimit,
                    badOverLimitCount = badOverLimitCount,
                    copy = copy
                )
            }

            // Gemini AI Shortcut Liquid-Glass Banner
            item(key = "ai_banner") {
                GlassCard(
                    onClick = onOpenAiCoach,
                    shape = RoundedCornerShape(22.dp),
                    elevation = 5.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_discover_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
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
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = copy.aiBannerTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = copy.aiBannerSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Bad Habits & Limits Section (Drinking Spirits+Beer & Progressive Red Smoking)
            item(key = "bad_section_title") {
                SectionHeader(
                    title = copy.badSectionTitle,
                    subtitle = copy.badSectionSubtitle,
                    accentColor = if (badOverLimitCount > 0) habitColors.bad else habitColors.good
                )
            }

            if (badHabits.isEmpty()) {
                item(key = "bad_empty") {
                    EmptyHabitsCard(message = copy.emptyBadHabits)
                }
            } else {
                items(badHabits, key = { "bad_${it.id}" }) { habit ->
                    val count = state.todayLogsByHabit[habit.id] ?: 0
                    when {
                        habit.isDrinkingMlHabit() -> {
                            DrinkingMlHabitCard(
                                habit = habit,
                                todayMl = count,
                                copy = copy,
                                onAdjustMl = { delta -> onAdjustCount(habit.id, delta) },
                                onEdit = { onEditHabit(habit) }
                            )
                        }
                        habit.isSmokingHabit() -> {
                            SmokingHabitCard(
                                habit = habit,
                                todayCount = count,
                                copy = copy,
                                onIncrement = { onAdjustCount(habit.id, 1) },
                                onDecrement = { onAdjustCount(habit.id, -1) },
                                onEdit = { onEditHabit(habit) }
                            )
                        }
                        else -> {
                            GenericBadHabitCard(
                                habit = habit,
                                todayCount = count,
                                copy = copy,
                                onIncrement = { onAdjustCount(habit.id, 1) },
                                onDecrement = { onAdjustCount(habit.id, -1) },
                                onEdit = { onEditHabit(habit) }
                            )
                        }
                    }
                }
            }

            // Good Habits Section
            item(key = "good_section_title") {
                Spacer(modifier = Modifier.height(4.dp))
                SectionHeader(
                    title = copy.goodSectionTitle,
                    subtitle = copy.goodSectionSubtitle,
                    accentColor = habitColors.good
                )
            }

            if (goodHabits.isEmpty()) {
                item(key = "good_empty") {
                    EmptyHabitsCard(message = copy.emptyGoodHabits)
                }
            } else {
                items(goodHabits, key = { "good_${it.id}" }) { habit ->
                    val count = state.todayLogsByHabit[habit.id] ?: 0
                    GoodHabitCard(
                        habit = habit,
                        todayCount = count,
                        copy = copy,
                        onIncrement = { onAdjustCount(habit.id, 1) },
                        onDecrement = { onAdjustCount(habit.id, -1) },
                        onEdit = { onEditHabit(habit) }
                    )
                }
            }
        }
    }
}

@Composable
private fun LanguageChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val habitColors = LocalHabitColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) GlassActiveThumb else Color.Transparent,
        shadowElevation = if (selected) 4.dp else 0.dp,
        border = if (selected) BorderStroke(1.dp, GlassSpecHighlight) else null,
        modifier = Modifier.testTag(testTag)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) habitColors.goodDeep else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun OasisHeroCard(
    completionPercent: Int,
    goodDoneCount: Int,
    goodTotal: Int,
    todayDrinkMl: Int,
    todaySmokeCount: Int,
    smokingLimit: Int,
    badOverLimitCount: Int,
    copy: AppCopy
) {
    val habitColors = LocalHabitColors.current
    val animatedSweep by animateFloatAsState(
        targetValue = (completionPercent / 100f).coerceIn(0f, 1f) * 220f,
        animationSpec = spring(),
        label = "oasisSweep"
    )
    val arcColor = if (badOverLimitCount > 0 && todaySmokeCount >= 7) habitColors.bad else habitColors.good
    val moodEmoji = when {
        badOverLimitCount > 0 && todaySmokeCount >= 7 -> "\uD83D\uDE23"
        badOverLimitCount > 0 || todayDrinkMl > 0 -> "\uD83D\uDE10"
        else -> "\uD83D\uDE0A"
    }

    GlassCard(
        shape = RoundedCornerShape(30.dp),
        elevation = 10.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("oasis_hero_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 18.dp, bottom = 18.dp, end = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left-cropped oversized Oasis progress ring matching reference photo
            Box(
                modifier = Modifier
                    .width(168.dp)
                    .height(196.dp)
                    .clipToBounds(),
                contentAlignment = Alignment.CenterStart
            ) {
                val trackColor = habitColors.trackGreen
                Canvas(
                    modifier = Modifier
                        .size(216.dp)
                        .padding(start = 0.dp)
                ) {
                    val strokeW = 28.dp.toPx()
                    // Shift circle center left so the left side crops off-card smoothly like the photo
                    val leftShift = -size.width * 0.22f
                    val arcTopLeft = Offset(leftShift + strokeW / 2f, strokeW / 2f)
                    val arcSize = Size(size.width - strokeW, size.height - strokeW)
                    drawArc(
                        color = trackColor,
                        startAngle = -110f,
                        sweepAngle = 220f,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )
                    if (animatedSweep > 1f) {
                        drawArc(
                            color = arcColor,
                            startAngle = -110f,
                            sweepAngle = animatedSweep.coerceIn(6f, 220f),
                            useCenter = false,
                            topLeft = arcTopLeft,
                            size = arcSize,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round)
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(start = 18.dp)
                ) {
                    Text(
                        text = "$completionPercent%",
                        fontFamily = MontserratFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 26.sp,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = copy.completedLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Right-side stacked stats matching Oasis screenshot
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = copy.todayLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "$todayDrinkMl ml",
                        fontFamily = MontserratFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 26.sp,
                        color = if (todayDrinkMl > 0) habitColors.bad else habitColors.good
                    )
                    Text(
                        text = "${copy.goalPrefix}: $goodDoneCount/$goodTotal • ≤$smokingLimit cigs",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.Medium
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "$goodDoneCount / $goodTotal",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = copy.goodHabitsTitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "$todaySmokeCount / $smokingLimit cigs",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (todaySmokeCount > smokingLimit) habitColors.bad else MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = if (badOverLimitCount == 0) copy.withinLimitLabel else "$badOverLimitCount ${copy.overLimitSuffix}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Mood orb matching the expressive face in the photo
                Surface(
                    shape = CircleShape,
                    color = if (badOverLimitCount > 0) habitColors.badContainer else habitColors.amberContainer,
                    shadowElevation = 2.dp
                ) {
                    Text(
                        text = moodEmoji,
                        fontSize = 24.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    subtitle: String,
    accentColor: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.padding(top = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(22.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(accentColor)
        )
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun DrinkingMlHabitCard(
    habit: Habit,
    todayMl: Int,
    copy: AppCopy,
    onAdjustMl: (Int) -> Unit,
    onEdit: () -> Unit
) {
    val habitColors = LocalHabitColors.current
    val isLogged = todayMl > habit.dailyTarget.toInt()

    val cardColor by animateColorAsState(
        targetValue = if (isLogged) habitColors.badGlass else habitColors.glassFill,
        animationSpec = spring(),
        label = "drinkCardColor"
    )
    val accent = if (isLogged) habitColors.bad else habitColors.good

    GlassCard(
        containerColor = cardColor,
        accentBorderColor = accent,
        shape = RoundedCornerShape(26.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("drinking_ml_card_${habit.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isLogged) habitColors.badContainer else habitColors.goodContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalBar,
                        contentDescription = null,
                        tint = if (isLogged) habitColors.bad else habitColors.goodDeep,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = habit.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (todayMl == 0) copy.cleanDayDrink else "$todayMl ${copy.loggedTodaySuffix}",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isLogged) habitColors.bad else habitColors.goodDeep,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                if (todayMl > 0) {
                    IconButton(
                        onClick = { onAdjustMl(-90) },
                        modifier = Modifier.testTag("drink_undo_${habit.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = "Subtract 90 ml",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Surface(
                    color = if (isLogged) habitColors.bad else habitColors.goodContainer,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        text = "$todayMl ml",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isLogged) Color.White else habitColors.onGoodContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }

                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("edit_drink_${habit.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Edit ${habit.title}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Section 1: Hard Drink / Spirits (90 ml & 180 ml columns)
            Text(
                text = copy.spiritsSectionLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LiquidGlassPillButton(
                    onClick = { onAdjustMl(90) },
                    containerColor = GlassActiveThumb,
                    elevation = 5.dp,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("drink_plus_90_${habit.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = habitColors.goodDeep,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "90 ml",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }

                LiquidGlassPillButton(
                    onClick = { onAdjustMl(180) },
                    containerColor = habitColors.good,
                    accentBorderColor = GlassSpecHighlight,
                    elevation = 6.dp,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("drink_plus_180_${habit.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "180 ml",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Section 2: Beer Section (330 ml Pint/Can & 650 ml Full Bottle) inside recessed Liquid Glass tray
            GlassCard(
                containerColor = GlassRecessedTrack,
                shape = RoundedCornerShape(20.dp),
                elevation = 0.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SportsBar,
                            contentDescription = null,
                            tint = habitColors.amber,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = copy.beerSectionLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LiquidGlassPillButton(
                            onClick = { onAdjustMl(330) },
                            containerColor = GlassActiveThumb,
                            elevation = 4.dp,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 54.dp)
                                .testTag("beer_plus_330_${habit.id}")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "+ 330 ml",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1
                                )
                                Text(
                                    text = copy.beerPintLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }

                        LiquidGlassPillButton(
                            onClick = { onAdjustMl(650) },
                            containerColor = habitColors.amberContainer.copy(alpha = 0.92f),
                            accentBorderColor = GlassSpecHighlight,
                            elevation = 4.dp,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 54.dp)
                                .testTag("beer_plus_650_${habit.id}")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "+ 650 ml",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF78350F),
                                    maxLines = 1
                                )
                                Text(
                                    text = copy.beerBottleLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF92400E),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SmokingHabitCard(
    habit: Habit,
    todayCount: Int,
    copy: AppCopy,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onEdit: () -> Unit
) {
    val habitColors = LocalHabitColors.current
    val dailyLimit = habit.dailyTarget.toInt().coerceAtLeast(1) // 4 cigarettes
    val extraOverLimit = (todayCount - dailyLimit).coerceAtLeast(0)
    val isOverLimit = extraOverLimit > 0

    // Progressive red severity: 0.0 at 4 cigs -> light red at 5 -> deep dark red at 10+
    val severity = (extraOverLimit / 6f).coerceIn(0f, 1f)
    val targetSectionBg = if (!isOverLimit) {
        habitColors.goodGlass
    } else {
        lerp(SmokeRedLightBg, SmokeRedDarkBg, severity)
    }

    val cardColor by animateColorAsState(
        targetValue = targetSectionBg,
        animationSpec = spring(),
        label = "smokeCardColor"
    )

    val isDarkRed = isOverLimit && severity >= 0.45f
    val primaryTextColor by animateColorAsState(
        targetValue = when {
            !isOverLimit -> MaterialTheme.colorScheme.onSurface
            isDarkRed -> Color.White
            else -> habitColors.onBadContainer
        },
        animationSpec = spring(),
        label = "smokePrimaryText"
    )
    val secondaryTextColor by animateColorAsState(
        targetValue = when {
            !isOverLimit -> habitColors.onGoodContainer
            isDarkRed -> Color.White.copy(alpha = 0.88f)
            else -> habitColors.onBadContainer.copy(alpha = 0.85f)
        },
        animationSpec = spring(),
        label = "smokeSecondaryText"
    )
    val accent = when {
        !isOverLimit -> habitColors.good
        isDarkRed -> Color(0xFF991B1B)
        else -> habitColors.bad
    }

    // Progressive boldness & font size from 4 -> 10+ cigarettes
    val dynamicWeight = when {
        todayCount <= dailyLimit -> FontWeight.Medium
        todayCount == dailyLimit + 1 -> FontWeight.SemiBold
        todayCount <= dailyLimit + 3 -> FontWeight.Bold
        todayCount <= dailyLimit + 5 -> FontWeight.ExtraBold
        else -> FontWeight.Black
    }
    val targetFontSize = if (!isOverLimit) {
        20f
    } else {
        (24f + extraOverLimit * 4f).coerceAtMost(48f)
    }
    val animatedFontSize by animateFloatAsState(
        targetValue = targetFontSize,
        animationSpec = spring(),
        label = "smokingFontSize"
    )

    GlassCard(
        containerColor = cardColor,
        accentBorderColor = if (isOverLimit) lerp(habitColors.bad, SmokeRedDarkBg, severity) else habitColors.good,
        shape = RoundedCornerShape(26.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("smoking_card_${habit.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            when {
                                !isOverLimit -> habitColors.goodContainer
                                isDarkRed -> Color.White.copy(alpha = 0.18f)
                                else -> Color.White.copy(alpha = 0.72f)
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SmokingRooms,
                        contentDescription = null,
                        tint = if (isDarkRed) Color.White else accent,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = habit.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = if (todayCount >= 10) FontWeight.ExtraBold else FontWeight.SemiBold,
                        color = primaryTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = when {
                            todayCount >= 10 -> copy.smokingDarkAlert
                            isOverLimit -> "+$extraOverLimit ${copy.smokingOverPrefix}"
                            else -> "$todayCount / $dailyLimit ${habit.unit} • ${copy.smokingLimitSuffix}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = secondaryTextColor,
                        fontWeight = if (isOverLimit) FontWeight.Bold else FontWeight.SemiBold
                    )
                }

                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("edit_smoke_${habit.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Edit ${habit.title}",
                        tint = secondaryTextColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "$todayCount / $dailyLimit ${habit.unit}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (isOverLimit) FontWeight.Bold else FontWeight.Medium,
                    color = secondaryTextColor
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = onDecrement,
                        enabled = todayCount > 0,
                        modifier = Modifier.testTag("smoke_minus_${habit.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = "Subtract 1 cigarette",
                            tint = if (todayCount > 0) primaryTextColor else primaryTextColor.copy(alpha = 0.35f)
                        )
                    }

                    Surface(
                        color = if (isDarkRed) Color.Black.copy(alpha = 0.32f) else accent,
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(
                            text = "$todayCount",
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = dynamicWeight,
                            fontSize = animatedFontSize.sp,
                            lineHeight = (animatedFontSize + 4f).sp,
                            color = Color.White,
                            modifier = Modifier
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                                .testTag("smoking_count_text")
                        )
                    }

                    FilledIconButton(
                        onClick = onIncrement,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = if (isDarkRed) Color.White else accent,
                            contentColor = if (isDarkRed) SmokeRedDarkBg else Color.White
                        ),
                        modifier = Modifier.testTag("smoke_plus_${habit.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Log +1 cigarette"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GenericBadHabitCard(
    habit: Habit,
    todayCount: Int,
    copy: AppCopy,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onEdit: () -> Unit
) {
    val habitColors = LocalHabitColors.current
    val dailyLimit = habit.dailyTarget.toInt()
    val isOverOrLogged = todayCount > dailyLimit
    val accent = if (isOverOrLogged) habitColors.bad else habitColors.good

    val bgColor by animateColorAsState(
        targetValue = if (isOverOrLogged) habitColors.badGlass else habitColors.glassFill,
        animationSpec = spring(),
        label = "badBg"
    )

    GlassCard(
        containerColor = bgColor,
        accentBorderColor = accent,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("bad_habit_card_${habit.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isOverOrLogged) habitColors.badContainer else habitColors.goodContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isOverOrLogged) Icons.Rounded.WarningAmber else Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = if (isOverOrLogged) habitColors.bad else habitColors.goodDeep,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = habit.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (todayCount == 0) copy.cleanSlate else "$todayCount ${habit.unit} / $dailyLimit",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isOverOrLogged) habitColors.bad else habitColors.goodDeep,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("edit_bad_habit_${habit.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Edit ${habit.title}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = onDecrement,
                        enabled = todayCount > 0,
                        modifier = Modifier.testTag("bad_minus_${habit.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = "Subtract 1 ${habit.unit}",
                            tint = if (todayCount > 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                        )
                    }

                    Surface(
                        color = if (isOverOrLogged) habitColors.bad else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = "$todayCount",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (isOverOrLogged) Color.White else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }

                    FilledIconButton(
                        onClick = onIncrement,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = habitColors.bad,
                            contentColor = Color.White
                        ),
                        modifier = Modifier.testTag("bad_plus_${habit.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Log +1 ${habit.unit}"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GoodHabitCard(
    habit: Habit,
    todayCount: Int,
    copy: AppCopy,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onEdit: () -> Unit
) {
    val habitColors = LocalHabitColors.current
    val target = habit.dailyTarget.toInt().coerceAtLeast(1)
    val isDone = todayCount >= target
    val progress = (todayCount.toFloat() / target.toFloat()).coerceIn(0f, 1f)

    val containerColor by animateColorAsState(
        targetValue = if (isDone) habitColors.goodGlass else habitColors.glassFill,
        animationSpec = spring(),
        label = "goodCardColor"
    )

    GlassCard(
        containerColor = containerColor,
        accentBorderColor = if (isDone) habitColors.good else null,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("good_habit_card_${habit.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(if (isDone) habitColors.good else habitColors.trackGreen)
                        .clickable {
                            if (target == 1 && isDone) onDecrement() else onIncrement()
                        }
                        .testTag("good_toggle_${habit.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    if (isDone) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = copy.completedLabel,
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Log ${habit.title}",
                            tint = habitColors.goodDeep,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = habit.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (isDone) {
                            "${copy.donePrefix}: $todayCount / $target ${habit.unit}"
                        } else {
                            "$todayCount / $target ${habit.unit} • ${habit.category}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isDone) habitColors.goodDeep else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (isDone) FontWeight.SemiBold else FontWeight.Normal
                    )
                }

                if (todayCount > 0 && target > 1) {
                    IconButton(
                        onClick = onDecrement,
                        modifier = Modifier.testTag("good_minus_${habit.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = "Decrease ${habit.title}",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("edit_habit_${habit.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Edit ${habit.title}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (target > 1) {
                Spacer(modifier = Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    color = habitColors.good,
                    trackColor = habitColors.trackGreen,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                )
            }
        }
    }
}

@Composable
private fun EmptyHabitsCard(message: String) {
    GlassCard(
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(18.dp)
        )
    }
}
