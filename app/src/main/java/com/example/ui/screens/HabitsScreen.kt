package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.DailyHabit
import com.example.data.GrowthCategory
import com.example.ui.components.EmptyGrowthState
import com.example.ui.components.GrowthProgressBar
import com.example.ui.theme.CatConfidence
import com.example.ui.theme.ElectricLimeDeep
import com.example.ui.theme.LimeProgress
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.SoftLimeBg
import com.example.ui.theme.SoftLimeChecked
import com.example.viewmodel.LevelUpSnapshot

@Composable
fun HabitsScreen(
    snapshot: LevelUpSnapshot,
    onAddHabit: () -> Unit,
    onToggleHabit: (DailyHabit) -> Unit,
    onDeleteHabit: (DailyHabit) -> Unit,
    modifier: Modifier = Modifier
) {
    val totalHabits = snapshot.habits.size
    val doneHabits = snapshot.habitsDoneToday
    val habitProgress = if (totalHabits > 0) doneHabits.toFloat() / totalHabits else 0f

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
                    Text("Daily Habits", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Consistency is more powerful than intensity.",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = onAddHabit,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MidnightNavy,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("habits_add_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = stringResource(R.string.cd_add_habit),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Add", fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(Modifier.height(18.dp))

            // Habit Summary Banner
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SoftLimeBg,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "$doneHabits/$totalHabits",
                        style = MaterialTheme.typography.displaySmall.copy(
                            color = ElectricLimeDeep,
                            fontSize = 36.sp
                        )
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Habits completed today",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = ElectricLimeDeep.copy(alpha = 0.85f)
                        )
                    )
                    Spacer(Modifier.height(12.dp))
                    GrowthProgressBar(
                        progress = habitProgress,
                        color = LimeProgress,
                        trackColor = Color(0xFFDCECC9),
                        height = 10.dp
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            if (snapshot.habits.isEmpty()) {
                EmptyGrowthState("No habits yet. Build your first daily ritual!")
            } else {
                snapshot.habits.forEachIndexed { index, habit ->
                    val done = habit.isDoneOn(snapshot.todayDate)
                    val cat = GrowthCategory.fromName(habit.category)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleHabit(habit) }
                            .padding(vertical = 10.dp)
                            .testTag("habit_row_${habit.id}")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(cat.color.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = cat.icon,
                                contentDescription = null,
                                tint = cat.color,
                                modifier = Modifier.size(21.dp)
                            )
                        }

                        Spacer(Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = habit.name,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    color = if (done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                    textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None
                                )
                            )
                            Spacer(Modifier.height(3.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = cat.displayName,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 11.sp
                                    )
                                )
                                if (habit.streakCount > 0L) {
                                    Spacer(Modifier.width(8.dp))
                                    Icon(
                                        imageVector = Icons.Outlined.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = CatConfidence,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(Modifier.width(2.dp))
                                    Text(
                                        text = "${habit.streakCount}d",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            color = CatConfidence,
                                            fontSize = 11.sp
                                        )
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.width(6.dp))

                        Surface(
                            onClick = { onToggleHabit(habit) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (done) SoftLimeChecked else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.testTag("habit_toggle_${habit.id}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                if (done) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = stringResource(R.string.cd_toggle_habit),
                                        tint = ElectricLimeDeep,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                }
                                Text(
                                    text = if (done) "Done" else "Mark done",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = if (done) ElectricLimeDeep else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                        }

                        IconButton(
                            onClick = { onDeleteHabit(habit) },
                            modifier = Modifier.testTag("habit_delete_${habit.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = stringResource(R.string.cd_delete_habit),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    if (index < snapshot.habits.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        }
    }
}
