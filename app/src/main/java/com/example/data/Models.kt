package com.example.data

import androidx.annotation.Keep
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.ui.theme.CatCareer
import com.example.ui.theme.CatConfidence
import com.example.ui.theme.CatDiscipline
import com.example.ui.theme.CatFinance
import com.example.ui.theme.CatFitness
import com.example.ui.theme.CatLearning
import com.example.ui.theme.CatPersonal
import com.example.ui.theme.CatTimeManagement
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class GrowthCategory(
    val displayName: String,
    val color: Color,
    val icon: ImageVector
) {
    CAREER("Career", CatCareer, Icons.Outlined.WorkOutline),
    DISCIPLINE("Discipline", CatDiscipline, Icons.Outlined.Shield),
    FITNESS("Fitness", CatFitness, Icons.Outlined.FitnessCenter),
    FINANCE("Finance", CatFinance, Icons.Outlined.AccountBalanceWallet),
    LEARNING("Learning", CatLearning, Icons.Outlined.MenuBook),
    CONFIDENCE("Confidence", CatConfidence, Icons.Outlined.LocalFireDepartment),
    TIME_MANAGEMENT("Time Management", CatTimeManagement, Icons.Outlined.Schedule),
    PERSONAL("Personal", CatPersonal, Icons.Outlined.AutoAwesome);

    companion object {
        val allowedNames: List<String> = entries.map { it.displayName }

        fun fromName(raw: String): GrowthCategory =
            entries.firstOrNull { it.displayName.equals(raw, ignoreCase = true) } ?: PERSONAL
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    val userId: String = "",
    val displayName: String = "Explorer",
    val totalXp: Long = 0L,
    val lastActiveDate: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MissionTask(
    @DocumentId val id: String = "",
    val date: String = "",
    val title: String = "",
    val category: String = GrowthCategory.PERSONAL.displayName,
    val xp: Long = 20L,
    val done: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DailyHabit(
    @DocumentId val id: String = "",
    val name: String = "",
    val category: String = GrowthCategory.PERSONAL.displayName,
    val lastCompletedDate: String = "",
    val streakCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun isDoneOn(date: String): Boolean = lastCompletedDate == date
}

@Keep
@IgnoreExtraProperties
data class DailyHistory(
    @DocumentId val id: String = "",
    val date: String = "",
    val score: Long = 0L,
    val completed: Long = 0L,
    val total: Long = 0L,
    val xpEarned: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class JournalEntry(
    @DocumentId val id: String = "",
    val date: String = "",
    val achieved: String = "",
    val improve: String = "",
    val tomorrow: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class SeedMission(val title: String, val category: String, val xp: Long)
data class SeedHabit(val name: String, val category: String)

object DefaultSeeds {
    val missions = listOf(
        SeedMission("Complete my most important work task", "Career", 30L),
        SeedMission("Learn a new skill for 30 minutes", "Learning", 25L),
        SeedMission("Exercise or workout", "Fitness", 25L),
        SeedMission("Read for 15 minutes", "Learning", 15L),
        SeedMission("Track today's expenses", "Finance", 15L),
        SeedMission("Start the day on time", "Discipline", 20L),
        SeedMission("Finish one task without procrastinating", "Discipline", 20L),
        SeedMission("Practice communication", "Confidence", 15L)
    )

    val habits = listOf(
        SeedHabit("Exercise", "Fitness"),
        SeedHabit("Read 15 minutes", "Learning"),
        SeedHabit("Learn something new", "Career"),
        SeedHabit("Avoid unnecessary scrolling", "Discipline")
    )

    val xpOptions = listOf(10L, 15L, 20L, 25L, 30L, 50L, 100L)
}

object DateUtils {
    private const val ISO_PATTERN = "yyyy-MM-dd"
    private const val DISPLAY_PATTERN = "d MMM yyyy"
    private const val SHORT_PATTERN = "d MMM"

    fun todayIso(): String = formatIso(Date())

    fun formatIso(date: Date): String =
        SimpleDateFormat(ISO_PATTERN, Locale.US).format(date)

    fun parseIso(iso: String): Date? = try {
        SimpleDateFormat(ISO_PATTERN, Locale.US).apply { isLenient = false }.parse(iso)
    } catch (_: Exception) {
        null
    }

    fun formatDisplay(iso: String): String {
        val parsed = parseIso(iso) ?: return iso
        return SimpleDateFormat(DISPLAY_PATTERN, Locale.getDefault()).format(parsed)
    }

    fun formatShort(iso: String): String {
        val parsed = parseIso(iso) ?: return iso
        return SimpleDateFormat(SHORT_PATTERN, Locale.getDefault()).format(parsed)
    }

    fun addDays(iso: String, deltaDays: Int): String {
        val cal = Calendar.getInstance()
        cal.time = parseIso(iso) ?: Date()
        cal.add(Calendar.DAY_OF_YEAR, deltaDays)
        return formatIso(cal.time)
    }

    fun computeStreak(todayIso: String, todayScore: Int, todayTotal: Int, history: List<DailyHistory>): Int {
        val scoreMap = history.associate { it.date to it.score.toInt() }.toMutableMap()
        if (todayTotal > 0) {
            scoreMap[todayIso] = todayScore
        }
        var count = 0
        var cursor = todayIso
        var guard = 0
        while (scoreMap[cursor] == 100 && guard < 3650) {
            count++
            cursor = addDays(cursor, -1)
            guard++
        }
        return count
    }
}
