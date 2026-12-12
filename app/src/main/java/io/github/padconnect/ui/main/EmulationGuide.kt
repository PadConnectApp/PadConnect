package io.github.padconnect.ui.main

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import io.github.padconnect.R

object TourPrefs {
    private const val PREFS = "onboarding"
    const val PLAY = "tour_play_v1"
    const val EDIT = "tour_edit_v1"

    fun isDone(context: Context, key: String): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(key, false)

    fun markDone(context: Context, key: String) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit { putBoolean(key, true) }

    fun resetAll(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit { remove(PLAY).remove(EDIT) }
}

data class CoachStep(
    val icon: Int,
    val title: String,
    val body: String,
    val alignment: Alignment = Alignment.Center
)

fun playModeSteps(showLatency: Boolean, cameraEnabled: Boolean): List<CoachStep> = buildList {
    add(
        CoachStep(
            R.drawable.ic_controller, "This is your controller",
            "Press the buttons on screen just like a real controller. " +
                "You can slide your finger from one button to another without lifting it."
        )
    )
    if (cameraEnabled) add(
        CoachStep(
            R.drawable.ic_swipe, "Swipe to look around",
            "Swipe on any empty part of the screen to move the camera (works like the right stick). " +
                "Lift your finger to stop."
        )
    )
    if (showLatency) add(
        CoachStep(
            R.drawable.ic_clock, "Delay meter",
            "The number in the top-left corner is the delay between your phone and PC, in milliseconds. " +
                "Lower is better. If it's high or jumping around, move closer to your Wi-Fi router.",
            alignment = Alignment.TopStart
        )
    )
    add(
        CoachStep(
            R.drawable.ic_keyboard_arrow_left, "How to leave",
            "The screen hides your phone's navigation bar so you don't tap it by accident. " +
                "Swipe in from the edge of the screen to bring it back, then press Back."
        )
    )
    add(
        CoachStep(
            R.drawable.ic_edit, "Want buttons somewhere else?",
            "Go back to your layouts, press and hold this layout's card, and choose Edit."
        )
    )
}

fun editModeSteps(): List<CoachStep> = listOf(
    CoachStep(
        R.drawable.ic_edit, "Edit mode",
        "Here you can change where your controls are and how they look. Nothing is sent to your PC while editing."
    ),
    CoachStep(
        R.drawable.ic_swipe, "Select and move",
        "Tap a control to select it, then drag it to move it. Tap an empty spot to unselect."
    ),
    CoachStep(
        R.drawable.ic_panel, "The panel",
        "Use the panel at the bottom to change size, see-through-ness, or turn a control off. " +
            "With nothing selected, changes apply to every control at once.",
        alignment = Alignment.TopCenter
    ),
    CoachStep(
        R.drawable.ic_grid, "Grid",
        "Turn on the grid to snap controls into neat lines.",
        alignment = Alignment.TopCenter
    ),
    CoachStep(
        R.drawable.ic_reset, "Reset",
        "Reset puts the selected control back to how it started. " +
            "With nothing selected, it resets the whole layout.",
        alignment = Alignment.TopCenter
    ),
    CoachStep(
        R.drawable.ic_save, "Saving is automatic",
        "There's no save button. Your changes are saved when you leave this screen."
    )
)

@Composable
fun CoachMarkTour(
    steps: List<CoachStep>,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (steps.isEmpty()) {
        LaunchedEffect(Unit) { onFinish() }
        return
    }

    var index by rememberSaveable { mutableIntStateOf(0) }
    val safeIndex = index.coerceIn(0, steps.lastIndex)

    BackHandler {
        if (safeIndex > 0) index = safeIndex - 1 else onFinish()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.65f))
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        awaitPointerEvent().changes.forEach {
                            if (it.changedToDown()) it.consume()
                        }
                    }
                }
            }
    ) {
        AnimatedContent(
            targetState = safeIndex,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            modifier = Modifier.fillMaxSize(),
            label = "CoachStep"
        ) { i ->
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 32.dp)
            ) {
                CoachCard(
                    step = steps[i],
                    position = i,
                    count = steps.size,
                    onSkip = onFinish,
                    onNext = { if (i >= steps.lastIndex) onFinish() else index = i + 1 },
                    modifier = Modifier.align(steps[i].alignment)
                )
            }
        }
    }
}

@Composable
private fun CoachCard(
    step: CoachStep,
    position: Int,
    count: Int,
    onSkip: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isLast = position == count - 1

    Card(
        modifier = modifier.widthIn(max = 380.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        )
    ) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(painterResource(step.icon), contentDescription = step.title)
                }
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(
                        "${position + 1} of $count",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        step.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            Text(
                step.body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(16.dp))

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!isLast) TextButton(onClick = onSkip) { Text("Skip tour") } else Spacer(Modifier)
                Button(onClick = onNext) { Text(if (isLast) "Got it" else "Next") }
            }
        }
    }
}
