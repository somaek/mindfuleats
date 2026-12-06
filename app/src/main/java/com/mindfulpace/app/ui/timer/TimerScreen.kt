package com.mindfulpace.app.ui.timer

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mindfulpace.app.domain.model.HungerScale
import com.mindfulpace.app.domain.model.MealTags
import com.mindfulpace.app.timer.MealTimerPhase
import com.mindfulpace.app.timer.MealTimerState
import com.mindfulpace.app.timer.MindfulMealCues
import com.mindfulpace.app.ui.components.ZenCard
import com.mindfulpace.app.ui.components.formatDurationBrief
import kotlinx.coroutines.delay

@Composable
fun TimerScreen(
    uiState: TimerUiState,
    onStartMeal: (Int?) -> Unit,
    onTogglePauseResume: () -> Unit,
    onSkipPhase: () -> Unit,
    onContinueToFinal: () -> Unit,
    onEndMealSatisfied: () -> Unit,
    onReset: () -> Unit,
    onToggleMuteChime: () -> Unit,
    onSelectEndHunger: (Int) -> Unit,
    onToggleTag: (String) -> Unit,
    onSaveMeal: () -> Unit,
    onDismissPostMealSheet: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val timerState = uiState.timerState

    // Keep screen awake while Timer screen is visible and actively running
    DisposableEffect(timerState.isActivelyCounting) {
        val window = context.findActivity()?.window
        if (timerState.isActivelyCounting) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (timerState.phase == MealTimerPhase.IDLE) {
            PreMealSanctuaryView(
                phase1Minutes = uiState.settings.phase1Minutes,
                pauseMinutes = uiState.settings.pauseMinutes,
                phase3Minutes = uiState.settings.phase3Minutes,
                onStartMeal = onStartMeal
            )
        } else {
            ActiveTimerSanctuaryView(
                timerState = timerState,
                onTogglePauseResume = onTogglePauseResume,
                onSkipPhase = onSkipPhase,
                onContinueToFinal = onContinueToFinal,
                onEndMealSatisfied = onEndMealSatisfied,
                onReset = onReset,
                onToggleMuteChime = onToggleMuteChime
            )
        }
    }

    if (timerState.phase == MealTimerPhase.POST_MEAL_LOG) {
        PostMealQuickLogSheet(
            timerState = timerState,
            selectedEndHunger = uiState.selectedEndHunger,
            selectedTags = uiState.selectedTags,
            onSelectEndHunger = onSelectEndHunger,
            onToggleTag = onToggleTag,
            onSaveMeal = onSaveMeal,
            onDismissWithoutSaving = onDismissPostMealSheet
        )
    }
}

@Composable
private fun PreMealSanctuaryView(
    phase1Minutes: Int,
    pauseMinutes: Int,
    phase3Minutes: Int,
    onStartMeal: (Int?) -> Unit
) {
    Spacer(modifier = Modifier.height(8.dp))
    Text(
        text = "10-5-10 Meal Sanctuary",
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onBackground,
        textAlign = TextAlign.Center
    )
    Spacer(modifier = Modifier.height(6.dp))
    Text(
        text = "${phase1Minutes}m eat slowly · ${pauseMinutes}m pause · ${phase3Minutes}m mindful finish",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center
    )

    Spacer(modifier = Modifier.height(24.dp))

    ZenCard {
        Text(
            text = "Starting Hunger",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Tap a number to begin your meal immediately",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(16.dp))

        // Single-tap 0-5 selector row (minimum 48.dp touch targets)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HungerScale.levels.forEach { level ->
                val isIdeal = level.isIdealZone
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 60.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onStartMeal(level.rating) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isIdeal) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                    },
                    border = BorderStroke(
                        1.dp,
                        if (isIdeal) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        }
                    )
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(vertical = 8.dp)
                    ) {
                        Text(
                            text = level.rating.toString(),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = if (isIdeal) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                        if (level.rating == 2) {
                            Text(
                                text = "Ready",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        } else if (level.rating == 3) {
                            Text(
                                text = "Calm",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = { onStartMeal(null) },
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Start without rating", style = MaterialTheme.typography.titleMedium)
        }
    }

    Spacer(modifier = Modifier.height(18.dp))

    ZenCard(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)) {
        Text(
            text = "How 10-5-10 works",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(8.dp))
        PhaseGuideRow("1", "Eat slowly for $phase1Minutes minutes", "Set down utensils between bites and savor flavors.")
        Spacer(modifier = Modifier.height(8.dp))
        PhaseGuideRow("2", "Pause for $pauseMinutes minutes", "A gentle bell invites your brain and stomach to check in.")
        Spacer(modifier = Modifier.height(8.dp))
        PhaseGuideRow("3", "Finish mindfully ($phase3Minutes min)", "Stop if satisfied, or continue slowly until comfortable.")
    }
}

@Composable
private fun PhaseGuideRow(step: String, title: String, detail: String) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = step,
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Serif),
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ActiveTimerSanctuaryView(
    timerState: MealTimerState,
    onTogglePauseResume: () -> Unit,
    onSkipPhase: () -> Unit,
    onContinueToFinal: () -> Unit,
    onEndMealSatisfied: () -> Unit,
    onReset: () -> Unit,
    onToggleMuteChime: () -> Unit
) {
    val cues = when (timerState.phase) {
        MealTimerPhase.EAT_SLOWLY -> MindfulMealCues.eatSlowlyCues
        MealTimerPhase.PAUSE -> MindfulMealCues.pauseCues
        MealTimerPhase.MINDFUL_FINISH -> MindfulMealCues.finishCues
        else -> emptyList()
    }
    var cueIndex by remember(timerState.phase) { mutableIntStateOf(0) }
    LaunchedEffect(timerState.phase, timerState.isPaused) {
        while (cues.isNotEmpty() && !timerState.isPaused) {
            delay(18_000L)
            cueIndex = (cueIndex + 1) % cues.size
        }
    }

    // Phase indicator bar
    PhaseProgressPills(currentPhase = timerState.phase)

    Spacer(modifier = Modifier.height(18.dp))

    Text(
        text = timerState.phase.title,
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onBackground,
        textAlign = TextAlign.Center
    )
    Spacer(modifier = Modifier.height(4.dp))
    Text(
        text = if (timerState.pauseCountdownFinished) {
            "Your ${timerState.pauseMinutes}-minute pause is complete"
        } else {
            timerState.phase.subtitle
        },
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center
    )

    Spacer(modifier = Modifier.height(22.dp))

    // Large circular breathing Canvas progress ring
    BreathingTimerRing(
        progress = timerState.progressFraction,
        formattedTime = timerState.formattedRemaining,
        isActivelyCounting = timerState.isActivelyCounting,
        isPausePhase = timerState.phase == MealTimerPhase.PAUSE,
        statusCaption = when {
            timerState.pauseCountdownFinished -> "Check in with fullness"
            timerState.isPaused -> "Paused"
            timerState.startHunger != null -> "Started at hunger ${timerState.startHunger}"
            else -> "Breathe & savor"
        }
    )

    Spacer(modifier = Modifier.height(18.dp))

    // Calm rotating mindful cue
    if (cues.isNotEmpty()) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        ) {
            AnimatedContent(
                targetState = cues[cueIndex % cues.size],
                transitionSpec = {
                    fadeIn(tween(700)) togetherWith fadeOut(tween(500))
                },
                label = "mindful_cue"
            ) { cueText ->
                Text(
                    text = "“$cueText”",
                    style = MaterialTheme.typography.bodyLarge.copy(fontFamily = FontFamily.Serif),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                )
            }
        }
    }

    Spacer(modifier = Modifier.height(20.dp))

    // During The 5-Minute Pause: two clear mindful decision buttons
    if (timerState.phase == MealTimerPhase.PAUSE) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onEndMealSatisfied,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("I'm Satisfied — End Meal", style = MaterialTheme.typography.titleMedium)
            }

            OutlinedButton(
                onClick = onContinueToFinal,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
            ) {
                Text(
                    text = "Continue to Final ${timerState.phase3Minutes}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }

    // Standard controls: Pause/Resume, Skip Phase, Reset, Mute Chime
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (!timerState.pauseCountdownFinished) {
            FilledTonalButton(
                onClick = onTogglePauseResume,
                modifier = Modifier
                    .weight(1.3f)
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            ) {
                Icon(
                    imageVector = if (timerState.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                    contentDescription = null
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (timerState.isPaused) "Resume" else "Pause",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }

        OutlinedButton(
            onClick = onSkipPhase,
            modifier = Modifier
                .weight(1f)
                .height(52.dp),
            shape = RoundedCornerShape(16.dp),
            contentPadding = PaddingValues(horizontal = 10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.SkipNext,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text("Skip", style = MaterialTheme.typography.labelLarge)
        }
    }

    Spacer(modifier = Modifier.height(10.dp))

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedButton(
            onClick = onToggleMuteChime,
            modifier = Modifier
                .weight(1f)
                .height(48.dp),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(
                1.dp,
                if (timerState.isChimeMuted) {
                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.6f)
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                }
            )
        ) {
            Icon(
                imageVector = if (timerState.isChimeMuted) {
                    Icons.Outlined.NotificationsOff
                } else {
                    Icons.Outlined.NotificationsActive
                },
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = if (timerState.isChimeMuted) {
                    MaterialTheme.colorScheme.secondary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (timerState.isChimeMuted) "Chime Muted" else "Chime On",
                style = MaterialTheme.typography.labelMedium,
                color = if (timerState.isChimeMuted) {
                    MaterialTheme.colorScheme.secondary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }

        TextButton(
            onClick = onReset,
            modifier = Modifier
                .weight(1f)
                .height(48.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Reset",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PhaseProgressPills(currentPhase: MealTimerPhase) {
    val steps = listOf(
        MealTimerPhase.EAT_SLOWLY to "1 · Eat",
        MealTimerPhase.PAUSE to "2 · Pause",
        MealTimerPhase.MINDFUL_FINISH to "3 · Finish"
    )
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        steps.forEach { (phase, label) ->
            val active = phase == currentPhase
            val bg = when {
                active && phase == MealTimerPhase.PAUSE -> MaterialTheme.colorScheme.secondaryContainer
                active -> MaterialTheme.colorScheme.primaryContainer
                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            }
            val fg = when {
                active && phase == MealTimerPhase.PAUSE -> MaterialTheme.colorScheme.onSecondaryContainer
                active -> MaterialTheme.colorScheme.onPrimaryContainer
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = bg
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = fg,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun BreathingTimerRing(
    progress: Float,
    formattedTime: String,
    isActivelyCounting: Boolean,
    isPausePhase: Boolean,
    statusCaption: String
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "timer_arc_progress"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "breathing_ring")
    val breathScale by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.03f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breath_scale"
    )
    val effectiveBreath = if (isActivelyCounting) breathScale else 0.97f

    val accentColor = if (isPausePhase) {
        MaterialTheme.colorScheme.secondary
    } else {
        MaterialTheme.colorScheme.primary
    }
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val haloColor = accentColor.copy(alpha = if (isActivelyCounting) 0.13f else 0.06f)

    Box(
        modifier = Modifier.size(260.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val strokeWidthPx = 12.dp.toPx()
            val ringRadius = (size.minDimension / 2f) - 24.dp.toPx()

            // Soft breathing aura
            drawCircle(
                color = haloColor,
                radius = ringRadius * effectiveBreath,
                center = center
            )

            val arcSize = Size(ringRadius * 2f, ringRadius * 2f)
            val topLeft = Offset(center.x - ringRadius, center.y - ringRadius)

            // Calm background track
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidthPx, cap = StrokeCap.Round)
            )

            // Active progress sweep
            drawArc(
                color = accentColor,
                startAngle = -90f,
                sweepAngle = 360f * animatedProgress,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidthPx, cap = StrokeCap.Round)
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = formattedTime,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontFamily = FontFamily.Serif
                ),
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = statusCaption,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun PostMealQuickLogSheet(
    timerState: MealTimerState,
    selectedEndHunger: Int?,
    selectedTags: Set<String>,
    onSelectEndHunger: (Int) -> Unit,
    onToggleTag: (String) -> Unit,
    onSaveMeal: () -> Unit,
    onDismissWithoutSaving: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val durationSeconds = (timerState.totalActiveElapsedMillis / 1000L).toInt().coerceAtLeast(1)

    ModalBottomSheet(
        onDismissRequest = onDismissWithoutSaving,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column {
                Text(
                    text = "Meal Complete",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = buildString {
                        append("Duration: ${formatDurationBrief(durationSeconds)}")
                        if (timerState.startHunger != null) {
                            append(" · Started at ${timerState.startHunger}")
                        }
                        if (timerState.pauseCompleted) {
                            append(" · Pause completed")
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Ending Hunger (optional)",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HungerScale.levels.forEach { level ->
                        val isSelected = selectedEndHunger == level.rating
                        val isIdeal = level.isIdealZone
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 54.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelectEndHunger(level.rating) },
                            shape = RoundedCornerShape(14.dp),
                            color = when {
                                isSelected -> MaterialTheme.colorScheme.primary
                                isIdeal -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                else -> MaterialTheme.colorScheme.surface
                            },
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant
                            )
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = level.rating.toString(),
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = FontFamily.Serif,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = when {
                                        isSelected -> MaterialTheme.colorScheme.onPrimary
                                        isIdeal -> MaterialTheme.colorScheme.onPrimaryContainer
                                        else -> MaterialTheme.colorScheme.onSurface
                                    }
                                )
                            }
                        }
                    }
                }
                if (selectedEndHunger != null) {
                    val level = HungerScale.of(selectedEndHunger)
                    Text(
                        text = "${level.rating} — ${level.title}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Reflections (optional)",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MealTags.defaults.forEach { tag ->
                        val selected = tag in selectedTags
                        FilterChip(
                            selected = selected,
                            onClick = { onToggleTag(tag) },
                            label = { Text(tag, style = MaterialTheme.typography.labelMedium) },
                            modifier = Modifier.heightIn(min = 48.dp),
                            shape = RoundedCornerShape(999.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = onSaveMeal,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
            ) {
                Text("Save Meal", style = MaterialTheme.typography.titleMedium)
            }

            TextButton(
                onClick = onDismissWithoutSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                Text("Close without saving", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
