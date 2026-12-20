package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DateUtils
import com.example.ui.components.EmptyGrowthState
import com.example.ui.components.GrowthProgressBar
import com.example.ui.components.StatCard
import com.example.ui.theme.CatConfidence
import com.example.ui.theme.CatDiscipline
import com.example.ui.theme.CatFitness
import com.example.ui.theme.CatTimeManagement
import com.example.ui.theme.LimeProgress
import com.example.viewmodel.LevelUpSnapshot

@Composable
fun ProgressScreen(
    snapshot: LevelUpSnapshot,
    isWideScreen: Boolean,
    modifier: Modifier = Modifier
) {
    // Combine last 7 days including today for the live chart
    val last7Days = remember(snapshot.history, snapshot.todayDate, snapshot.dailyScore) {
        val histMap = snapshot.history.associate { it.date to it.score.toInt() }.toMutableMap()
        if (snapshot.totalCount > 0) {
            histMap[snapshot.todayDate] = snapshot.dailyScore
        }
        (6 downTo 0).map { daysAgo ->
            val date = DateUtils.addDays(snapshot.todayDate, -daysAgo)
            date to (histMap[date] ?: 0)
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // KPI Strip
        if (isWideScreen) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                StatCard("Lifetime XP", "${snapshot.totalXp}", "Total earned", Icons.Outlined.Bolt, CatDiscipline, Modifier.weight(1f))
                StatCard("Level", "${snapshot.level}", "${snapshot.levelProgress}/200 XP", Icons.Outlined.EmojiEvents, CatTimeManagement, Modifier.weight(1f))
                StatCard("Streak", "${snapshot.streak}", "Perfect days", Icons.Outlined.LocalFireDepartment, CatConfidence, Modifier.weight(1f))
                StatCard("Today", "${snapshot.dailyScore}%", "Completion rate", Icons.Outlined.TrackChanges, CatFitness, Modifier.weight(1f))
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatCard("Lifetime XP", "${snapshot.totalXp}", "Total earned", Icons.Outlined.Bolt, CatDiscipline, Modifier.weight(1f))
                    StatCard("Level", "${snapshot.level}", "${snapshot.levelProgress}/200 XP", Icons.Outlined.EmojiEvents, CatTimeManagement, Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatCard("Streak", "${snapshot.streak}", "Perfect days", Icons.Outlined.LocalFireDepartment, CatConfidence, Modifier.weight(1f))
                    StatCard("Today", "${snapshot.dailyScore}%", "Completion", Icons.Outlined.TrackChanges, CatFitness, Modifier.weight(1f))
                }
            }
        }

        // 7-day Performance Bar Chart
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text("7-Day Consistency", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Your daily mission completion scores over the past week.",
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
                Spacer(Modifier.height(20.dp))

                val barColor = LimeProgress
                val trackColor = MaterialTheme.colorScheme.outlineVariant

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                ) {
                    val count = last7Days.size
                    val slotWidth = size.width / count
                    val barWidth = (slotWidth * 0.48f).coerceAtMost(32.dp.toPx())
                    val corner = CornerRadius(8.dp.toPx(), 8.dp.toPx())

                    last7Days.forEachIndexed { idx, (_, score) ->
                        val left = idx * slotWidth + (slotWidth - barWidth) / 2f
                        // Background track
                        drawRoundRect(
                            color = trackColor,
                            topLeft = Offset(left, 0f),
                            size = Size(barWidth, size.height),
                            cornerRadius = corner
                        )
                        // Filled score bar
                        val fraction = (score / 100f).coerceIn(0f, 1f)
                        if (fraction > 0f) {
                            val barHeight = (size.height * fraction).coerceAtLeast(8.dp.toPx())
                            drawRoundRect(
                                color = barColor,
                                topLeft = Offset(left, size.height - barHeight),
                                size = Size(barWidth, barHeight),
                                cornerRadius = corner
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    last7Days.forEach { (date, score) ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "$score%",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = MaterialTheme.colorScheme.onSurface,
                                    letterSpacing = 0.sp
                                ),
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = DateUtils.formatShort(date),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 10.sp
                                ),
                                maxLines = 1,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }

        // Category Performance Breakdown
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text("Category Performance", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(14.dp))
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    snapshot.categoryStats.forEach { stat ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = stat.category.icon,
                                contentDescription = null,
                                tint = stat.category.color,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stat.category.displayName,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.width(116.dp)
                            )
                            GrowthProgressBar(
                                progress = stat.fraction,
                                color = stat.category.color,
                                height = 7.dp,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "${stat.percent}%",
                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                                textAlign = TextAlign.End,
                                modifier = Modifier.width(38.dp)
                            )
                        }
                    }
                }
            }
        }

        // Daily History List
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text("Daily History", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Synced record of your daily scores.",
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
                Spacer(Modifier.height(12.dp))

                val historyItems = snapshot.history.take(14)
                if (historyItems.isEmpty()) {
                    EmptyGrowthState("Your daily history will appear here as you complete missions.")
                } else {
                    historyItems.forEachIndexed { index, record ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp)
                        ) {
                            Column(modifier = Modifier.width(96.dp)) {
                                Text(
                                    text = DateUtils.formatDisplay(record.date),
                                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                                    maxLines = 1
                                )
                                Text(
                                    text = "${record.completed}/${record.total} done",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 10.sp
                                    )
                                )
                            }
                            GrowthProgressBar(
                                progress = (record.score / 100f).coerceIn(0f, 1f),
                                color = LimeProgress,
                                height = 7.dp,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = "${record.score}%",
                                style = MaterialTheme.typography.labelLarge,
                                textAlign = TextAlign.End,
                                modifier = Modifier.width(42.dp)
                            )
                        }
                        if (index < historyItems.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                }
            }
        }
    }
}
