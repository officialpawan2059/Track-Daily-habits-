package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiCoachRepository"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class AiCoachRepository {

    private val habitSuggestionSchema = Schema.obj(
        properties = mapOf(
            "suggestions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "Short habit name (2-5 words)"),
                        "habitType" to Schema.enumeration(
                            values = listOf("GOOD", "BAD"),
                            description = "GOOD for positive habits to build, BAD for undesirable habits to cut down"
                        ),
                        "unit" to Schema.string(description = "Short unit like drinks, mins, sessions, chapters, cups, cigarettes"),
                        "dailyTarget" to Schema.integer(description = "Daily target >=1 for GOOD habits, or daily max limit >=0 for BAD habits"),
                        "category" to Schema.string(description = "One word category like Fitness, Health, Learning, Lifestyle, Mindfulness"),
                        "reason" to Schema.string(description = "1 short sentence explaining why this habit helps the user")
                    )
                ),
                description = "4 to 6 personalized good and bad habit suggestions"
            )
        )
    )

    private val weeklyInsightSchema = Schema.obj(
        properties = mapOf(
            "headline" to Schema.string(description = "Punchy 1-line summary headline of the 7-day week"),
            "summaryText" to Schema.string(description = "Warm, candid 2-4 sentence review mentioning exact habit counts and comparison vs last week"),
            "highlights" to Schema.array(
                items = Schema.string(),
                description = "3 to 4 crisp bullet points on wins and areas needing attention"
            ),
            "actionTip" to Schema.string(description = "1 concrete, realistic action tip for next week")
        )
    )

    private fun habitSuggestionConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = habitSuggestionSchema
        maxOutputTokens = 4096
        thinkingConfig = com.google.firebase.ai.type.thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun weeklyInsightConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = weeklyInsightSchema
        maxOutputTokens = 4096
        thinkingConfig = com.google.firebase.ai.type.thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primarySuggestionModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = habitSuggestionConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackSuggestionModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = habitSuggestionConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val primaryWeeklyModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = weeklyInsightConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackWeeklyModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = weeklyInsightConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun suggestHabits(
        userPrompt: String,
        existingHabitTitles: List<String>,
        language: AppLanguage
    ): List<AiHabitSuggestion> {
        val langInstruction = when (language) {
            AppLanguage.EN -> "Write all habit titles, units, and reasons in crisp, natural English."
            AppLanguage.HINGLISH -> "Write reasons in friendly everyday Hinglish (Roman Hindi+English script, no Devanagari). Keep habit titles short and clean in English/Hinglish."
        }
        val prompt = buildString {
            appendLine("You are DailyGoal AI, a practical habit coach.")
            appendLine("Analyze the user's request/routine and capture both GOOD habits to build and BAD habits to track/reduce.")
            appendLine(langInstruction)
            if (existingHabitTitles.isNotEmpty()) {
                appendLine("Already tracked by user (avoid exact duplicates unless user specifically asks to track something new): ${existingHabitTitles.joinToString(", ")}")
            }
            appendLine("User input: \"$userPrompt\"")
            appendLine("Return 4 to 5 well-structured suggestions mixing GOOD and BAD habits where relevant.")
        }

        val rawJson = runWithFallback(primarySuggestionModel, fallbackSuggestionModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (rawJson.isBlank()) {
            throw IllegalStateException("Gemini returned an empty response.")
        }

        val root = JSONObject(extractJsonObject(rawJson))
        val array = root.getJSONArray("suggestions")
        return (0 until array.length()).map { idx ->
            val obj = array.getJSONObject(idx)
            val type = HabitType.fromRaw(obj.optString("habitType", "GOOD"))
            val rawTarget = obj.optInt("dailyTarget", if (type == HabitType.GOOD) 1 else 0)
            AiHabitSuggestion(
                title = obj.optString("title", "New Habit").trim().take(60),
                habitType = type,
                unit = obj.optString("unit", "times").trim().ifBlank { "times" }.take(20),
                dailyTarget = if (type == HabitType.GOOD) rawTarget.coerceIn(1, 100) else rawTarget.coerceIn(0, 50),
                category = obj.optString("category", "Lifestyle").trim().ifBlank { "Lifestyle" }.take(30),
                reason = obj.optString("reason", "").trim()
            )
        }.filter { it.title.isNotBlank() }
    }

    suspend fun generateWeeklySummary(
        report: WeeklyReport,
        language: AppLanguage
    ): GeneratedWeeklyInsight {
        val langInstruction = when (language) {
            AppLanguage.EN -> "Write headline, summaryText, highlights, and actionTip in crisp, motivating English."
            AppLanguage.HINGLISH -> "Write headline, summaryText, highlights, and actionTip in friendly, motivating Hinglish (Roman script, e.g. 'Iss hafte aapne...', NO Devanagari Hindi)."
        }

        val habitBreakdown = report.habitComparisons.joinToString("\n") { item ->
            val kind = if (item.habit.typeEnum() == HabitType.GOOD) "GOOD" else "BAD"
            val verdict = if (item.isGreenPerformance) "GREEN (on track/improved)" else "RED (needs attention/worsened)"
            "- ${item.habit.title} [$kind]: This week = ${item.thisWeekTotal} ${item.habit.unit}, Last week = ${item.prevWeekTotal} ${item.habit.unit}, Days on track = ${item.daysOnTrack}/7, Status = $verdict"
        }

        val prompt = buildString {
            appendLine("You are DailyGoal Weekly Coach.")
            appendLine(langInstruction)
            appendLine("Summarize the user's 7-day habit performance (${report.weekRangeLabel}).")
            appendLine("Overall Week Verdict: ${report.overallStatus.name} (Score: ${report.scorePercent}%)")
            appendLine("Good habit goals met: ${report.goodDaysHit} / ${report.goodDaysPossible} opportunities")
            appendLine("Bad habit total logged this week: ${report.badTotalThisWeek} vs last week: ${report.badTotalPrevWeek}")
            appendLine("Per-habit breakdown:")
            appendLine(habitBreakdown.ifBlank { "No habits tracked yet." })
            appendLine("Mention specific numbers (e.g., drinks or workouts) and compare with last week clearly.")
        }

        val rawJson = runWithFallback(primaryWeeklyModel, fallbackWeeklyModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (rawJson.isBlank()) {
            throw IllegalStateException("Gemini returned an empty weekly summary.")
        }

        val root = JSONObject(extractJsonObject(rawJson))
        val highlightsArr = root.optJSONArray("highlights")
        val highlights = if (highlightsArr != null) {
            (0 until highlightsArr.length()).mapNotNull { i ->
                highlightsArr.optString(i).trim().takeIf { it.isNotEmpty() }
            }
        } else {
            emptyList()
        }

        return GeneratedWeeklyInsight(
            headline = root.optString("headline", "Weekly Summary").trim(),
            summaryText = root.optString("summaryText", "").trim(),
            highlights = highlights,
            actionTip = root.optString("actionTip", "").trim()
        )
    }

    private fun extractJsonObject(raw: String): String {
        val trimmed = raw.trim()
        val start = trimmed.indexOf('{')
        val end = trimmed.lastIndexOf('}')
        return if (start >= 0 && end > start) trimmed.substring(start, end + 1) else trimmed
    }
}
