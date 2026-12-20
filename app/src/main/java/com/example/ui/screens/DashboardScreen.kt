package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.MissionTask
import com.example.ui.components.EmptyGrowthState
import com.example.ui.components.GrowthProgressBar
import com.example.ui.components.MissionTaskRow
import com.example.ui.components.StatCard
import com.example.ui.theme.CatConfidence
import com.example.ui.theme.CatDiscipline
import com.example.ui.theme.CatFitness
import com.example.ui.theme.CatTimeManagement
import com.example.ui.theme.ElectricLime
import com.example.ui.theme.ElectricLimeDeep
import com.example.ui.theme.LimeProgress
import com.example.ui.theme.MidnightNavy
import com.example.viewmodel.CategoryStat
import com.example.viewmodel.LevelUpSnapshot

@Composable
fun DashboardScreen(
    snapshot: LevelUpSnapshot,
    isWideScreen: Boolean,
    onViewAllTasks: () -> Unit,
    onToggleTask: (MissionTask) -> Unit,
    onEditTask: (MissionTask) -> Unit,
    onDeleteTask: (MissionTask) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Hero Welcome Banner with generated artwork
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(MidnightNavy)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_hero_growth_1797776093730),
                contentDescription = stringResource(R.string.cd_hero_banner),
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                MidnightNavy.copy(alpha = 0.94f),
                                MidnightNavy.copy(alpha = 0.72f),
                                MidnightNavy.copy(alpha = 0.25f)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth(if (isWideScreen) 0.65f else 0.88f)
                    .padding(horizontal = 24.dp, vertical = 26.dp)
            ) {
                Text(
                    text = stringResource(R.string.hero_eyebrow),
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = ElectricLime,
                        letterSpacing = 1.4.sp
                    )
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.hero_title),
                    style = MaterialTheme.typography.displaySmall.copy(
                        color = Color.White,
                        lineHeight = 35.sp
                    )
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.hero_subtitle),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = Color(0xFFD0DAE5),
                        lineHeight = 19.sp
                    )
                )
                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = onViewAllTasks,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricLime,
                        contentColor = MidnightNavy
                    ),
                    modifier = Modifier.testTag("hero_view_missions_button")
                ) {
                    Text(
                        text = stringResource(R.string.hero_cta),
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        // KPI Stats Grid (4 across on wide screens, 2x2 on phones)
        if (isWideScreen) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                StatCard(
                    title = "Total XP",
                    value = "${snapshot.totalXp}",
                    subtitle = "Lifetime experience",
                    icon = Icons.Outlined.Bolt,
                    accentColor = CatDiscipline,
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    title = "Day streak",
                    value = "${snapshot.streak}",
                    subtitle = "Perfect days in a row",
                    icon = Icons.Outlined.LocalFireDepartment,
                    accentColor = CatConfidence,
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    title = "Daily score",
                    value = "${snapshot.dailyScore}%",
                    subtitle = "${snapshot.completedCount}/${snapshot.totalCount} done today",
                    icon = Icons.Outlined.TrackChanges,
                    accentColor = CatFitness,
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    title = "Current level",
                    value = "LVL ${snapshot.level}",
                    subtitle = "${snapshot.levelProgress}/200 XP to next",
                    icon = Icons.Outlined.EmojiEvents,
                    accentColor = CatTimeManagement,
                    modifier = Modifier.weight(1f)
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatCard(
                        title = "Total XP",
                        value = "${snapshot.totalXp}",
                        subtitle = "Lifetime XP",
                        icon = Icons.Outlined.Bolt,
                        accentColor = CatDiscipline,
                        modifier = Modifier.weight(1f)
                    )
                    StatCard(
                        title = "Day streak",
                        value = "${snapshot.streak}",
                        subtitle = "Perfect days",
                        icon = Icons.Outlined.LocalFireDepartment,
                        accentColor = CatConfidence,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatCard(
                        title = "Daily score",
                        value = "${snapshot.dailyScore}%",
                        subtitle = "${snapshot.completedCount}/${snapshot.totalCount} done",
                        icon = Icons.Outlined.TrackChanges,
                        accentColor = CatFitness,
                        modifier = Modifier.weight(1f)
                    )
                    StatCard(
                        title = "Current level",
                        value = "LVL ${snapshot.level}",
                        subtitle = "${snapshot.levelProgress}/200 XP",
                        icon = Icons.Outlined.EmojiEvents,
                        accentColor = CatTimeManagement,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Main Split Content (Side-by-side on wide screens, stacked on phones)
        if (isWideScreen) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.Top
            ) {
                TodayMissionsPanel(
                    snapshot = snapshot,
                    onViewAllTasks = onViewAllTasks,
                    onToggleTask = onToggleTask,
                    onEditTask = onEditTask,
                    onDeleteTask = onDeleteTask,
                    modifier = Modifier.weight(1.45f)
                )
                GrowthAreasPanel(
                    categoryStats = snapshot.categoryStats,
                    modifier = Modifier.weight(1f)
                )
            }
        } else {
            TodayMissionsPanel(
                snapshot = snapshot,
                onViewAllTasks = onViewAllTasks,
                onToggleTask = onToggleTask,
                onEditTask = onEditTask,
                onDeleteTask = onDeleteTask
            )
            GrowthAreasPanel(categoryStats = snapshot.categoryStats)
        }
    }
}

@Composable
private fun TodayMissionsPanel(
    snapshot: LevelUpSnapshot,
    onViewAllTasks: () -> Unit,
    onToggleTask: (MissionTask) -> Unit,
    onEditTask: (MissionTask) -> Unit,
    onDeleteTask: (MissionTask) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Today's Missions", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Every completed task moves you forward.",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }
                TextButton(
                    onClick = onViewAllTasks,
                    modifier = Modifier.testTag("view_all_missions_text_btn")
                ) {
                    Text(
                        text = "View all",
                        color = ElectricLimeDeep,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${snapshot.completedCount} of ${snapshot.totalCount} completed",
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
                Text(
                    text = "${snapshot.dailyScore}%",
                    style = MaterialTheme.typography.labelLarge
                )
            }
            Spacer(Modifier.height(8.dp))
            GrowthProgressBar(
                progress = snapshot.dailyScore / 100f,
                color = LimeProgress,
                height = 9.dp
            )
            Spacer(Modifier.height(12.dp))

            val previewTasks = snapshot.tasks.take(5)
            if (previewTasks.isEmpty()) {
                EmptyGrowthState("No missions yet. Add your first task!")
            } else {
                previewTasks.forEachIndexed { index, task ->
                    MissionTaskRow(
                        task = task,
                        onToggle = { onToggleTask(task) },
                        onEdit = { onEditTask(task) },
                        onDelete = { onDeleteTask(task) }
                    )
                    if (index < previewTasks.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            OutlinedButton(
                onClick = onViewAllTasks,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("see_all_missions_button")
            ) {
                Text("See all missions", color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

@Composable
private fun GrowthAreasPanel(
    categoryStats: List<CategoryStat>,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text("Your Growth Areas", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(2.dp))
            Text(
                text = "Build a balanced life across 8 pillars.",
                style = MaterialTheme.typography.bodySmall.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
            Spacer(Modifier.height(18.dp))

            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                categoryStats.forEach { stat ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(stat.category.color.copy(alpha = 0.13f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = stat.category.icon,
                                contentDescription = null,
                                tint = stat.category.color,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = stat.category.displayName,
                                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp)
                                )
                                Text(
                                    text = "${stat.completed}/${stat.total}",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            GrowthProgressBar(
                                progress = stat.fraction,
                                color = stat.category.color,
                                height = 6.dp
                            )
                        }
                    }
                }
            }
        }
    }
}
