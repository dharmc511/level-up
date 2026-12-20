package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DateUtils
import com.example.data.JournalEntry
import com.example.ui.theme.ElectricLimeDeep
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.SoftLimeBg
import com.example.viewmodel.UiState

@Composable
fun JournalScreen(
    selectedDate: String,
    todayDate: String,
    journalState: UiState<JournalEntry?>,
    isSaving: Boolean,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onJumpToday: () -> Unit,
    onSave: (achieved: String, improve: String, tomorrow: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val loadedEntry = (journalState as? UiState.Success)?.data
    var achieved by remember(selectedDate) { mutableStateOf("") }
    var improve by remember(selectedDate) { mutableStateOf("") }
    var tomorrow by remember(selectedDate) { mutableStateOf("") }

    // Hydrate fields whenever the selected date's entry arrives from Firestore
    LaunchedEffect(selectedDate, loadedEntry?.updatedAt, loadedEntry?.achieved, loadedEntry?.improve, loadedEntry?.tomorrow) {
        if (loadedEntry != null) {
            achieved = loadedEntry.achieved
            improve = loadedEntry.improve
            tomorrow = loadedEntry.tomorrow
        }
    }

    val isToday = selectedDate == todayDate

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.EditNote,
                    contentDescription = null,
                    tint = ElectricLimeDeep,
                    modifier = Modifier.size(26.dp)
                )
                Spacer(Modifier.width(8.dp))
                Column {
                    Text("Daily Reflection", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "Understand yourself. Learn from every day.",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            // Date Navigator Pill
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SoftLimeBg
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onPreviousDay,
                            modifier = Modifier.testTag("journal_prev_day")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "Previous day",
                                tint = ElectricLimeDeep
                            )
                        }
                        Text(
                            text = DateUtils.formatDisplay(selectedDate),
                            style = MaterialTheme.typography.labelLarge.copy(
                                color = ElectricLimeDeep
                            )
                        )
                        IconButton(
                            onClick = onNextDay,
                            enabled = !isToday,
                            modifier = Modifier.testTag("journal_next_day")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Next day",
                                tint = if (isToday) ElectricLimeDeep.copy(alpha = 0.3f) else ElectricLimeDeep
                            )
                        }
                    }
                }
                if (!isToday) {
                    TextButton(onClick = onJumpToday) {
                        Text("Today", color = ElectricLimeDeep, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            if (journalState is UiState.Loading) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(28.dp))
                }
            } else {
                Text("What did I achieve today?", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = achieved,
                    onValueChange = { if (it.length <= 2000) achieved = it },
                    placeholder = { Text("Today I completed...") },
                    minLines = 3,
                    maxLines = 6,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("journal_achieved_input")
                )

                Spacer(Modifier.height(18.dp))
                Text("What could I have done better?", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = improve,
                    onValueChange = { if (it.length <= 2000) improve = it },
                    placeholder = { Text("I could improve...") },
                    minLines = 3,
                    maxLines = 6,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("journal_improve_input")
                )

                Spacer(Modifier.height(18.dp))
                Text("My priority for tomorrow", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = tomorrow,
                    onValueChange = { if (it.length <= 2000) tomorrow = it },
                    placeholder = { Text("Tomorrow I will...") },
                    minLines = 3,
                    maxLines = 6,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("journal_tomorrow_input")
                )

                Spacer(Modifier.height(22.dp))
                Button(
                    onClick = { onSave(achieved, improve, tomorrow) },
                    enabled = !isSaving,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MidnightNavy,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("save_journal_button")
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.save_reflection),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}
