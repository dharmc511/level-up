package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.GrowthCategory
import com.example.data.MissionTask
import com.example.ui.components.EmptyGrowthState
import com.example.ui.components.MissionTaskRow
import com.example.ui.theme.ElectricLime
import com.example.ui.theme.ElectricLimeDeep
import com.example.ui.theme.MidnightNavy
import com.example.viewmodel.LevelUpSnapshot

@Composable
fun MissionsScreen(
    snapshot: LevelUpSnapshot,
    selectedFilter: String,
    onSelectFilter: (String) -> Unit,
    onAddTask: () -> Unit,
    onToggleTask: (MissionTask) -> Unit,
    onEditTask: (MissionTask) -> Unit,
    onDeleteTask: (MissionTask) -> Unit,
    modifier: Modifier = Modifier
) {
    val filteredTasks = remember(snapshot.tasks, selectedFilter) {
        if (selectedFilter == "All") snapshot.tasks
        else snapshot.tasks.filter { it.category.equals(selectedFilter, ignoreCase = true) }
    }
    val filters = remember { listOf("All") + GrowthCategory.allowedNames }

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
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Mission Control", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Take action. Earn XP. Level up.",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = onAddTask,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MidnightNavy,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("missions_add_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = stringResource(R.string.cd_add_mission),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("New", fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(Modifier.height(16.dp))

            // Scrollable category filter chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                filters.forEach { category ->
                    val active = selectedFilter == category
                    FilterChip(
                        selected = active,
                        onClick = { onSelectFilter(category) },
                        label = { Text(category) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MidnightNavy,
                            selectedLabelColor = ElectricLime
                        ),
                        modifier = Modifier.testTag("filter_chip_${category.lowercase().replace(" ", "_")}")
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Summary strip
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    SummaryMetric(
                        label = "Completed",
                        value = "${snapshot.completedCount}/${snapshot.totalCount}"
                    )
                    SummaryMetric(
                        label = "Remaining",
                        value = "${(snapshot.totalCount - snapshot.completedCount).coerceAtLeast(0)}"
                    )
                    SummaryMetric(
                        label = "Earned today",
                        value = "${snapshot.earnedTodayXp} XP",
                        valueColor = ElectricLimeDeep
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            if (filteredTasks.isEmpty()) {
                EmptyGrowthState("No missions in this category yet.")
            } else {
                filteredTasks.forEachIndexed { index, task ->
                    MissionTaskRow(
                        task = task,
                        onToggle = { onToggleTask(task) },
                        onEdit = { onEditTask(task) },
                        onDelete = { onDeleteTask(task) },
                        detailed = true
                    )
                    if (index < filteredTasks.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryMetric(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                color = valueColor,
                fontWeight = FontWeight.Bold
            )
        )
    }
}
