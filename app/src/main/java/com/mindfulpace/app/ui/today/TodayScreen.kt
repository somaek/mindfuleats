package com.mindfulpace.app.ui.today

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mindfulpace.app.domain.model.CompletedMeal
import com.mindfulpace.app.domain.model.HungerEntry
import com.mindfulpace.app.domain.model.HydrationPaceStatus
import com.mindfulpace.app.domain.model.formatHourShort
import com.mindfulpace.app.ui.components.HungerCheckInBottomSheet
import com.mindfulpace.app.ui.components.ZenCard
import com.mindfulpace.app.ui.components.formatDurationBrief
import com.mindfulpace.app.ui.components.formatEpochTime
import com.mindfulpace.app.ui.components.formatFriendlyDate
import com.mindfulpace.app.ui.components.formatSubtitleDate
import java.time.LocalDate

@Composable
fun TodayScreen(
    uiState: TodayUiState,
    showNotificationPermissionBanner: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onDismissNotificationBanner: () -> Unit,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onGoToToday: () -> Unit,
    onStartMealClick: () -> Unit,
    onOpenHungerSheet: (Int) -> Unit,
    onDismissHungerSheet: () -> Unit,
    onSelectHungerRating: (Int, Int) -> Unit,
    onClearHungerRating: (Int) -> Unit,
    onAddWater: (Int) -> Unit,
    onUndoWater: () -> Unit,
    onDeleteMeal: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var mealToDelete by remember { mutableStateOf<CompletedMeal?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (showNotificationPermissionBanner && !uiState.notificationBannerDismissed) {
            item(key = "notification_banner") {
                NotificationPermissionBanner(
                    onAllow = onRequestNotificationPermission,
                    onDismiss = onDismissNotificationBanner
                )
            }
        }

        item(key = "date_header") {
            DateHeaderRow(
                selectedDate = uiState.selectedDate,
                isToday = uiState.isToday,
                onPreviousDay = onPreviousDay,
                onNextDay = onNextDay,
                onGoToToday = onGoToToday
            )
        }

        item(key = "primary_cta") {
            Button(
                onClick = onStartMealClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Start 10-5-10 Meal",
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }

        item(key = "hunger_strip") {
            HourlyHungerCheckInCard(
                hours = uiState.settings.checkInHours,
                hungerByHour = uiState.summary.hungerByHour,
                currentHour = if (uiState.isToday) uiState.currentHour else null,
                onSlotTap = onOpenHungerSheet
            )
        }

        item(key = "hydration_tracker") {
            HydrationCard(
                totalOz = uiState.summary.totalWaterOz,
                goalOz = uiState.summary.waterGoalOz,
                canUndo = uiState.summary.waterLogs.isNotEmpty(),
                paceStatus = uiState.hydrationPace,
                showPaceCue = uiState.isToday && uiState.hydrationPace.isBehindPace,
                onAddWater = onAddWater,
                onUndoWater = onUndoWater
            )
        }

        item(key = "meals_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (uiState.isToday) "Today's Meals" else "Logged Meals",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                if (uiState.summary.meals.isNotEmpty()) {
                    Text(
                        text = "${uiState.summary.meals.size} logged",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (uiState.summary.meals.isEmpty()) {
            item(key = "meals_empty") {
                ZenCard(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.SelfImprovement,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Column {
                            Text(
                                text = "No meals logged yet",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "When you're ready to eat, start the 10-5-10 timer for a calm pace.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        } else {
            items(uiState.summary.meals, key = { it.id }) { meal ->
                MealSummaryCard(
                    meal = meal,
                    onRequestDelete = { mealToDelete = meal }
                )
            }
        }

        item(key = "bottom_spacer") {
            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    val activeHour = uiState.activeHungerSheetHour
    if (activeHour != null) {
        HungerCheckInBottomSheet(
            hour = activeHour,
            existingRating = uiState.summary.hungerByHour[activeHour]?.rating,
            onSelectRating = { rating -> onSelectHungerRating(activeHour, rating) },
            onClearRating = { onClearHungerRating(activeHour) },
            onDismiss = onDismissHungerSheet
        )
    }

    val deletingMeal = mealToDelete
    if (deletingMeal != null) {
        AlertDialog(
            onDismissRequest = { mealToDelete = null },
            title = { Text("Remove meal entry?", style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    "This removes the ${formatEpochTime(deletingMeal.startedAtEpochMs)} meal from your local journal.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteMeal(deletingMeal.id)
                        mealToDelete = null
                    }
                ) {
                    Text("Remove", color = MaterialTheme.colorScheme.secondary)
                }
            },
            dismissButton = {
                TextButton(onClick = { mealToDelete = null }) {
                    Text("Keep")
                }
            }
        )
    }
}

@Composable
private fun NotificationPermissionBanner(
    onAllow: () -> Unit,
    onDismiss: () -> Unit
) {
    ZenCard(
        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.NotificationsActive,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 2.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Gentle reminders (optional)",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Enable notifications for quiet hourly hunger check-ins, hydration nudges, and the 10-5-10 timer.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(
                        onClick = onAllow,
                        modifier = Modifier.heightIn(min = 48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Enable")
                    }
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Not now", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun DateHeaderRow(
    selectedDate: LocalDate,
    isToday: Boolean,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onGoToToday: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        IconButton(
            onClick = onPreviousDay,
            modifier = Modifier.size(48.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                contentDescription = "Previous day",
                tint = MaterialTheme.colorScheme.onBackground
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .clickable(enabled = !isToday, onClick = onGoToToday)
                .padding(vertical = 4.dp)
        ) {
            Text(
                text = formatFriendlyDate(selectedDate),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = if (isToday) formatSubtitleDate(selectedDate) else "Tap to return to Today",
                style = MaterialTheme.typography.bodySmall,
                color = if (isToday) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.primary
                }
            )
        }

        IconButton(
            onClick = onNextDay,
            enabled = !isToday,
            modifier = Modifier.size(48.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "Next day",
                tint = if (isToday) {
                    MaterialTheme.colorScheme.outline
                } else {
                    MaterialTheme.colorScheme.onBackground
                }
            )
        }
    }
}

@Composable
private fun HourlyHungerCheckInCard(
    hours: List<Int>,
    hungerByHour: Map<Int, HungerEntry>,
    currentHour: Int?,
    onSlotTap: (Int) -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "hour_pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.28f,
        targetValue = 0.92f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    ZenCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Hourly Hunger Check-In",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${hungerByHour.keys.count { it in hours }}/${hours.size}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Tap an hour to log 0–5 · Ideal zone is 2 (ready) to 3 (satisfied)",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(14.dp))

        // Compact 4-column grid of generous >=48.dp touch targets
        val rows = hours.chunked(4)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            rows.forEach { rowHours ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowHours.forEach { hour ->
                        val entry = hungerByHour[hour]
                        val isCurrentUnlogged = currentHour == hour && entry == null
                        HungerSlotTile(
                            hour = hour,
                            rating = entry?.rating,
                            isCurrentUnlogged = isCurrentUnlogged,
                            pulseAlpha = pulseAlpha,
                            onClick = { onSlotTap(hour) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    repeat(4 - rowHours.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun HungerSlotTile(
    hour: Int,
    rating: Int?,
    isCurrentUnlogged: Boolean,
    pulseAlpha: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isIdeal = rating == 2 || rating == 3
    val containerColor = when {
        rating == null && isCurrentUnlogged ->
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
        rating == null ->
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        isIdeal ->
            MaterialTheme.colorScheme.primaryContainer
        rating == 0 || rating == 5 ->
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f)
        else ->
            MaterialTheme.colorScheme.surfaceVariant
    }

    val borderStroke = when {
        isCurrentUnlogged -> BorderStroke(
            width = 2.dp,
            color = MaterialTheme.colorScheme.primary.copy(alpha = pulseAlpha)
        )
        isIdeal -> BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
        )
        else -> BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant
        )
    }

    val ratingColor = when {
        isIdeal -> MaterialTheme.colorScheme.onPrimaryContainer
        rating == 0 || rating == 5 -> MaterialTheme.colorScheme.onSecondaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }

    Surface(
        modifier = modifier
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = borderStroke
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = formatHourShort(hour),
                style = MaterialTheme.typography.labelSmall,
                color = if (isCurrentUnlogged) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = rating?.toString() ?: "·",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = FontFamily.Serif,
                    fontWeight = if (rating != null) FontWeight.SemiBold else FontWeight.Normal
                ),
                color = if (rating != null) ratingColor else MaterialTheme.colorScheme.outline
            )
        }
    }
}

@Composable
private fun HydrationCard(
    totalOz: Int,
    goalOz: Int,
    canUndo: Boolean,
    paceStatus: HydrationPaceStatus,
    showPaceCue: Boolean,
    onAddWater: (Int) -> Unit,
    onUndoWater: () -> Unit
) {
    val targetFraction = if (goalOz > 0) (totalOz.toFloat() / goalOz.toFloat()).coerceIn(0f, 1f) else 0f
    val animatedProgress by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "water_progress"
    )

    ZenCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.WaterDrop,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Hydration",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = "$totalOz / $goalOz oz",
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Serif),
                color = MaterialTheme.colorScheme.primary
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Calm smooth rounded progress bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedProgress)
                    .height(10.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(MaterialTheme.colorScheme.primary)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilledTonalButton(
                onClick = { onAddWater(8) },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            ) {
                Text("+8 oz", style = MaterialTheme.typography.labelLarge)
            }

            OutlinedButton(
                onClick = { onAddWater(16) },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Text("+16 oz", style = MaterialTheme.typography.labelLarge)
            }

            IconButton(
                onClick = onUndoWater,
                enabled = canUndo,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(
                        if (canUndo) {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
                        }
                    )
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Undo,
                    contentDescription = "Undo last water entry",
                    tint = if (canUndo) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.outline
                    }
                )
            }
        }

        AnimatedVisibility(
            visible = showPaceCue,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                border = BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Pause for a slow glass of water",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = "Around ${paceStatus.expectedOz} oz is typical by this hour",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Button(
                        onClick = { onAddWater(8) },
                        modifier = Modifier.heightIn(min = 48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text("+8 oz", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MealSummaryCard(
    meal: CompletedMeal,
    onRequestDelete: () -> Unit
) {
    ZenCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = formatEpochTime(meal.startedAtEpochMs),
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Serif),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = buildString {
                        append(formatDurationBrief(meal.durationSeconds))
                        if (meal.pauseCompleted) append(" · 5m pause completed")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (meal.startHunger != null || meal.endHunger != null) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                    ) {
                        Text(
                            text = "${meal.startHunger?.toString() ?: "–"} → ${meal.endHunger?.toString() ?: "–"}",
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = FontFamily.Serif),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
                IconButton(
                    onClick = onRequestDelete,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Remove meal",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        if (meal.tags.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                meal.tags.forEach { tag ->
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = tag,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }
    }
}
