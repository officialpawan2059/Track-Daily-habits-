package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.AppCopy
import com.example.core.copyFor
import com.example.data.DailyBarPoint
import com.example.data.HabitType
import com.example.data.HabitWeeklyComparison
import com.example.data.WeekStatus
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GlassRecessedTrack
import com.example.ui.theme.GlassSheenTop
import com.example.ui.theme.GlassSpecHighlight
import com.example.ui.theme.LiquidGlassPillButton
import com.example.ui.theme.LocalHabitColors
import com.example.ui.theme.OasisGreen
import com.example.ui.theme.OasisGreenDeep

@Composable
fun WeeklyScreen(
    state: DashboardUiState.Success,
    weeklyAiState: WeeklyAiUiState,
    onSelectWeekOffset: (Int) -> Unit,
    onGenerateAiReview: () -> Unit,
    modifier: Modifier = Modifier
) {
    val habitColors = LocalHabitColors.current
    val copy = copyFor(state.settings.languageEnum())
    val report = state.weeklyReport
    val isGreenWeek = report.overallStatus == WeekStatus.GREEN

    val weekLabel = when (state.selectedWeekOffset) {
        0 -> copy.thisWeek
        -1 -> copy.lastWeek
        else -> "${-state.selectedWeekOffset} ${copy.weeksAgoSuffix}"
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
            item(key = "week_nav") {
                GlassCard(
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = { onSelectWeekOffset(state.selectedWeekOffset - 1) },
                            enabled = state.selectedWeekOffset > -4,
                            modifier = Modifier.testTag("prev_week_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                contentDescription = "Previous week"
                            )
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = weekLabel,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (report.isCompletedWeek) {
                                    Surface(
                                        color = habitColors.goodContainer,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = copy.sevenDaysComplete,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = habitColors.goodDeep,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = report.weekRangeLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        IconButton(
                            onClick = { onSelectWeekOffset(state.selectedWeekOffset + 1) },
                            enabled = state.selectedWeekOffset < 0,
                            modifier = Modifier.testTag("next_week_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = "Next week"
                            )
                        }
                    }
                }
            }

            item(key = "hero_verdict") {
                val gradientColors = if (isGreenWeek) {
                    listOf(OasisGreen, OasisGreenDeep)
                } else {
                    listOf(Color(0xFFDC2626), Color(0xFF991B1B))
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(30.dp))
                        .background(Brush.linearGradient(gradientColors))
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.White.copy(alpha = 0.24f), Color.Transparent)
                            )
                        )
                        .border(
                            BorderStroke(
                                1.4.dp,
                                Brush.linearGradient(
                                    listOf(GlassSpecHighlight.copy(alpha = 0.78f), Color.White.copy(alpha = 0.2f))
                                )
                            ),
                            RoundedCornerShape(30.dp)
                        )
                        .padding(20.dp)
                        .testTag("weekly_verdict_card")
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = Color.White.copy(alpha = 0.24f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isGreenWeek) Icons.Rounded.Verified else Icons.Rounded.WarningAmber,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (isGreenWeek) copy.greenVerdict else copy.redVerdict,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Text(
                                text = "${report.scorePercent}%",
                                style = MaterialTheme.typography.displaySmall,
                                color = Color.White
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                color = Color.White.copy(alpha = 0.20f),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = copy.goodGoalsMet,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.9f)
                                    )
                                    Text(
                                        text = "${report.goodDaysHit} / ${report.goodDaysPossible}",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = Color.White
                                    )
                                }
                            }

                            Surface(
                                color = Color.White.copy(alpha = 0.20f),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = copy.badLogsVsPrev,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.9f)
                                    )
                                    Text(
                                        text = "${report.badTotalThisWeek} (vs ${report.badTotalPrevWeek})",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "seven_day_chart") {
                SevenDayChartCard(bars = report.dailyBars, copy = copy)
            }

            item(key = "ai_weekly_summary") {
                val review = state.savedWeeklyReview
                GlassCard(
                    shape = RoundedCornerShape(26.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(habitColors.goodContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = habitColors.goodDeep,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = copy.geminiWeeklyTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        if (weeklyAiState is WeeklyAiUiState.Error) {
                            Surface(
                                color = habitColors.badContainer,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ErrorOutline,
                                        contentDescription = null,
                                        tint = habitColors.bad,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = weeklyAiState.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = habitColors.onBadContainer
                                    )
                                }
                            }
                        }

                        if (review != null) {
                            Text(
                                text = review.headline,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (review.statusEnum() == WeekStatus.GREEN) habitColors.goodDeep else habitColors.bad
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = review.summaryText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (review.highlights.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                review.highlights.forEach { bullet ->
                                    Row(
                                        verticalAlignment = Alignment.Top,
                                        modifier = Modifier.padding(vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "• ",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = habitColors.goodDeep,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = bullet,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            if (review.actionTip.isNotBlank()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "${copy.nextWeekTipPrefix} ${review.actionTip}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                        } else {
                            Text(
                                text = copy.weeklySummaryPrompt,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                        }

                        LiquidGlassPillButton(
                            onClick = {
                                if (weeklyAiState !is WeeklyAiUiState.Loading) {
                                    onGenerateAiReview()
                                }
                            },
                            containerColor = if (weeklyAiState is WeeklyAiUiState.Loading) {
                                habitColors.good.copy(alpha = 0.65f)
                            } else {
                                habitColors.good
                            },
                            accentBorderColor = GlassSpecHighlight,
                            elevation = 6.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .testTag("generate_weekly_ai_button")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (weeklyAiState is WeeklyAiUiState.Loading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = Color.White
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = copy.analyzing7Days,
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
                                        text = if (review == null) copy.generateWeeklyBtn else copy.refreshWeeklyBtn,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "habit_breakdown_title") {
                Text(
                    text = copy.weekOverWeekTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            items(report.habitComparisons, key = { "cmp_${it.habit.id}" }) { comparison ->
                HabitComparisonCard(item = comparison, copy = copy)
            }
        }
    }
}

@Composable
private fun SevenDayChartCard(bars: List<DailyBarPoint>, copy: AppCopy) {
    val habitColors = LocalHabitColors.current
    GlassCard(
        shape = RoundedCornerShape(26.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = copy.sevenDayPulseTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LegendDot(color = habitColors.good, label = copy.goodLegend)
                    LegendDot(color = habitColors.bad, label = copy.badLegend)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            val maxGood = (bars.maxOfOrNull { it.goodTotalCount } ?: 1).coerceAtLeast(1)
            val maxBad = (bars.maxOfOrNull { it.badOverLimitCount } ?: 1).coerceAtLeast(1)
            val goodColor = habitColors.good
            val badColor = habitColors.bad
            val trackColor = habitColors.trackGreen

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
            ) {
                val count = bars.size.coerceAtLeast(1)
                val slotWidth = size.width / count
                val barWidth = (slotWidth * 0.28f).coerceAtMost(22.dp.toPx())
                val gap = 4.dp.toPx()
                val maxH = size.height

                bars.forEachIndexed { index, point ->
                    val centerX = slotWidth * index + slotWidth / 2f
                    val goodFraction = (point.goodMetCount.toFloat() / maxGood.toFloat()).coerceIn(0f, 1f)
                    val badFraction = (point.badOverLimitCount.toFloat() / maxBad.toFloat()).coerceIn(0f, 1f)

                    drawRoundRect(
                        color = trackColor,
                        topLeft = Offset(centerX - barWidth - gap / 2f, 0f),
                        size = Size(barWidth, maxH),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                    drawRoundRect(
                        color = trackColor,
                        topLeft = Offset(centerX + gap / 2f, 0f),
                        size = Size(barWidth, maxH),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )

                    val goodH = (maxH * goodFraction).coerceAtLeast(if (point.goodMetCount > 0) 8.dp.toPx() else 0f)
                    if (goodH > 0f) {
                        drawRoundRect(
                            color = goodColor,
                            topLeft = Offset(centerX - barWidth - gap / 2f, maxH - goodH),
                            size = Size(barWidth, goodH),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        )
                    }

                    val badH = (maxH * badFraction).coerceAtLeast(if (point.badOverLimitCount > 0) 8.dp.toPx() else 0f)
                    if (badH > 0f) {
                        drawRoundRect(
                            color = badColor,
                            topLeft = Offset(centerX + gap / 2f, maxH - badH),
                            size = Size(barWidth, badH),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(modifier = Modifier.fillMaxWidth()) {
                bars.forEach { bar ->
                    Text(
                        text = bar.dayLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun HabitComparisonCard(item: HabitWeeklyComparison, copy: AppCopy) {
    val habitColors = LocalHabitColors.current
    val isGoodHabit = item.habit.typeEnum() == HabitType.GOOD
    val statusColor = if (item.isGreenPerformance) habitColors.goodDeep else habitColors.bad
    val statusBg = if (item.isGreenPerformance) habitColors.goodContainer else habitColors.badContainer
    val onStatusBg = if (item.isGreenPerformance) habitColors.onGoodContainer else habitColors.onBadContainer

    val deltaText = when {
        item.delta > 0 -> "+${item.delta} ${item.habit.unit}"
        item.delta < 0 -> "${item.delta} ${item.habit.unit}"
        else -> copy.sameLabel
    }

    GlassCard(
        accentBorderColor = if (item.isGreenPerformance) habitColors.good else habitColors.bad,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(statusBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (item.isGreenPerformance) {
                            if (isGoodHabit) Icons.Rounded.CheckCircle else Icons.AutoMirrored.Rounded.TrendingDown
                        } else {
                            if (isGoodHabit) Icons.AutoMirrored.Rounded.TrendingDown else Icons.AutoMirrored.Rounded.TrendingUp
                        },
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.habit.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${copy.thisWeekLabel}: ${item.thisWeekTotal} ${item.habit.unit} • ${copy.lastWeekLabel}: ${item.prevWeekTotal}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${item.daysOnTrack}${copy.daysOnTargetSuffix}",
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor
                    )
                }

                Surface(
                    color = statusBg,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = deltaText,
                        style = MaterialTheme.typography.labelMedium,
                        color = onStatusBg,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            if (item.dayByDayEntries.isNotEmpty() && !isGoodHabit) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val limit = item.habit.dailyTarget.toInt()
                    item.dayByDayEntries.forEach { (dayLabel, value) ->
                        val over = value > limit
                        val pillBg = if (over) habitColors.badContainer else habitColors.goodContainer.copy(alpha = 0.78f)
                        val pillFg = if (over) habitColors.onBadContainer else habitColors.onGoodContainer
                        Surface(
                            color = pillBg,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(vertical = 6.dp, horizontal = 2.dp)
                            ) {
                                Text(
                                    text = dayLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = pillFg.copy(alpha = 0.78f)
                                )
                                Text(
                                    text = "$value",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = pillFg
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
