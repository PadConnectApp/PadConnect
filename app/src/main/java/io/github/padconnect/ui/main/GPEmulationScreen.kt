/*
 * Copyright (C) 2026 Ishan
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, version 3 only.
 *
 * This program is distributed without any warranty. See the GNU General Public License for more details.
 */


package io.github.padconnect.ui.main

import android.annotation.SuppressLint
import android.app.Activity
import android.content.pm.ActivityInfo
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.padconnect.dialogs.AlertDialogQueue
import io.github.padconnect.dialogs.AppDialog
import io.github.padconnect.dialogs.EditPanel
import io.github.padconnect.ui.main.elements.AnalogStick
import io.github.padconnect.ui.main.elements.DPad
import io.github.padconnect.ui.main.elements.GamepadButton
import io.github.padconnect.utils.AnalogStickElement
import io.github.padconnect.utils.ButtonElement
import io.github.padconnect.utils.ControllerElement
import io.github.padconnect.utils.ControllerLayout
import io.github.padconnect.utils.DPadElement
import io.github.padconnect.utils.LayoutStorage
import io.github.padconnect.utils.LayoutStorage.updateElement
import io.github.padconnect.utils.settings.GlobalConfig
import io.github.padconnect.viewmodel.GPEmulationViewModel
import kotlin.math.abs
import kotlin.math.roundToInt

@SuppressLint("UnusedBoxWithConstraintsScope", "SourceLockedOrientationActivity")
@Composable
fun GPEmulationScreen(
    layout: ControllerLayout,
    viewModel: GPEmulationViewModel,
    isEditMode: Boolean = false
) {
    val context = LocalContext.current

    val transport by viewModel.transport.collectAsStateWithLifecycle()

    val orientationMode by GlobalConfig.ORIENTATION_MODE.flow.collectAsState(0)

    var eLayout by remember {
        mutableStateOf(layout)
    }

    val defaultLayout = remember { LayoutStorage.createDefault(layout.name) }

    val controlPointers = remember { mutableSetOf<PointerId>() }
    val buttonBounds = remember { mutableStateMapOf<ButtonElement, Rect>() }
    val activeButtonPointers = remember { mutableStateMapOf<PointerId, ButtonElement>() }

    var selectedElementId by remember {
        mutableStateOf<String?>(null)
    }

    val selectedElement = remember(selectedElementId, eLayout) {
        eLayout.elements.firstOrNull {
            it.id == selectedElementId
        }
    }

    var isGridMode by remember { mutableStateOf(false) }
    val gridColumns = 24
    val gridRows = 12

    LaunchedEffect(isEditMode) {
        if (!isEditMode) isGridMode = false
    }

    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner, isEditMode, eLayout) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && isEditMode) {
                val layouts = LayoutStorage.load(context)

                val index = layouts.indexOfFirst {
                    it.name == eLayout.name
                }

                if (index != -1) {
                    layouts[index] = eLayout
                    LayoutStorage.save(context, layouts)
                }
            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    DisposableEffect(orientationMode) {
        val activity = context as? Activity ?: return@DisposableEffect onDispose {}
        val originalOrientation = activity.requestedOrientation

        when (orientationMode) {
            0 -> activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            1 -> activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            2 -> activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            3 -> activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_REVERSE_LANDSCAPE
            4 -> activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
            5 -> activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            6 -> activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_REVERSE_PORTRAIT
        }

        onDispose {
            activity.requestedOrientation = originalOrientation
        }
    }

    val showLatencyIndicator by GlobalConfig.SHOW_LATENCY.flow.collectAsState(true)

    val tourKey = if (isEditMode) TourPrefs.EDIT else TourPrefs.PLAY
    var showTour by remember(isEditMode) { mutableStateOf(!TourPrefs.isDone(context, tourKey)) }

    FullScreen()
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(isEditMode) {
                if (isEditMode) {
                    detectTapGestures(
                        onTap = {
                            selectedElementId = null
                        }
                    )
                }
            }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    var cameraPointer: PointerId? = null

                    val sensitivity = GlobalConfig.STMC_SENSITIVITY.value
                    val smoothing = 0.5f
                    val deadZonePx = 0.5f
                    val idleTimeoutMs = 32L

                    var smoothX = 0f
                    var smoothY = 0f

                    while (true) {
                        if (isEditMode) return@awaitPointerEventScope

                        val event = if (cameraPointer != null) {
                            withTimeoutOrNull(idleTimeoutMs) { awaitPointerEvent() }
                        } else {
                            awaitPointerEvent()
                        }

                        if (event == null) {
                            smoothX = 0f; smoothY = 0f
                            transport?.setRightAxis(0f, 0f)
                            continue
                        }

                        var cameraMovedThisEvent = false

                        event.changes.forEach { change ->
                            if (change.changedToDown()) {
                                val hit = buttonBounds.entries
                                    .firstOrNull { it.value.contains(change.position) }
                                    ?.key

                                if (hit != null) {
                                    activeButtonPointers[change.id] = hit
                                    transport?.setButton(hit.key.id, true)
                                    controlPointers.add(change.id)
                                    change.consume()
                                    return@forEach
                                }
                            }

                            if (change.pressed && activeButtonPointers.containsKey(change.id)) {
                                val oldButton = activeButtonPointers[change.id]

                                val hit = buttonBounds.entries
                                    .firstOrNull { it.value.contains(change.position) }
                                    ?.key

                                if (hit != null && hit != oldButton) {
                                    oldButton?.let { transport?.setButton(it.key.id, false) }
                                    if (hit.enabled) transport?.setButton(hit.key.id, true)
                                    activeButtonPointers[change.id] = hit
                                }
                                change.consume()
                                return@forEach
                            }

                            if (change.changedToUp() && activeButtonPointers.containsKey(change.id)) {
                                activeButtonPointers[change.id]?.let {
                                    transport?.setButton(it.key.id, false)
                                }
                                activeButtonPointers.remove(change.id)
                                controlPointers.remove(change.id)
                                change.consume()
                                return@forEach
                            }

                            if (GlobalConfig.DISABLE_STMC.value) return@forEach

                            if (cameraPointer == null && change.changedToDown() && !controlPointers.contains(
                                    change.id
                                )
                            ) {
                                cameraPointer = change.id
                                smoothX = 0f; smoothY = 0f
                            }

                            if (change.id == cameraPointer) {
                                if (change.pressed) {
                                    val delta = change.position - change.previousPosition
                                    val dx = if (abs(delta.x) < deadZonePx) 0f else delta.x
                                    val dy = if (abs(delta.y) < deadZonePx) 0f else delta.y

                                    val targetX = (dx * sensitivity).coerceIn(-1f, 1f)
                                    val targetY = (-dy * sensitivity).coerceIn(-1f, 1f)

                                    smoothX = smoothX * smoothing + targetX * (1f - smoothing)
                                    smoothY = smoothY * smoothing + targetY * (1f - smoothing)

                                    transport?.setRightAxis(smoothX, smoothY)
                                    cameraMovedThisEvent = true
                                    change.consume()
                                } else {
                                    cameraPointer = null
                                    smoothX = 0f; smoothY = 0f
                                    transport?.setRightAxis(0f, 0f)
                                }
                            }
                        }
                    }
                }
            }
    ) {
        if (showLatencyIndicator) LatencyIndicator(
            viewModel,
            modifier = Modifier.align(Alignment.TopStart)
        )

        if (isEditMode && isGridMode) {
            GridOverlay(
                columns = gridColumns,
                rows = gridRows,
                modifier = Modifier.fillMaxSize()
            )
        }

        eLayout.elements.forEach { element ->
            when (element) {
                is ButtonElement -> GamepadButton(
                    modifier = Modifier,
                    button = element,
                    screenWidth = maxWidth,
                    screenHeight = maxHeight,
                    buttonBounds = buttonBounds,
                    isPressed = activeButtonPointers.containsValue(element),
                    isEditMode = isEditMode,
                    isSelected = selectedElementId == element.id,
                    onSelect = {
                        selectedElementId = element.id
                    },
                    onUpdate = { updated ->
                        eLayout = applyEditUpdate(eLayout, updated, isGridMode, gridColumns, gridRows)
                    }
                )

                is AnalogStickElement -> AnalogStick(
                    dpad = element,
                    transport = transport,
                    screenWidth = maxWidth,
                    screenHeight = maxHeight,
                    controlPointers = controlPointers,
                    isEditMode = isEditMode,
                    isSelected = selectedElementId == element.id,
                    onSelect = {
                        selectedElementId = element.id
                    },
                    onUpdate = { updated ->
                        eLayout = applyEditUpdate(eLayout, updated, isGridMode, gridColumns, gridRows)
                    }
                )

                is DPadElement -> DPad(
                    dpad = element,
                    transport = transport,
                    screenWidth = maxWidth,
                    screenHeight = maxHeight,
                    controlPointers = controlPointers,
                    isEditMode = isEditMode,
                    isSelected = selectedElementId == element.id,
                    onSelect = { selectedElementId = element.id },
                    onUpdate = { updated ->
                        eLayout = applyEditUpdate(eLayout, updated, isGridMode, gridColumns, gridRows)
                    }
                )
            }
        }

        if (isEditMode) {
            EditPanel(
                element = selectedElement,
                allElements = eLayout.elements,
                onUpdate = { updated ->
                    eLayout = applyEditUpdate(eLayout, updated, isGridMode, gridColumns, gridRows)
                },
                onUpdateAll = { size, opacity, enabled ->
                    var tempLayout = eLayout
                    eLayout.elements.forEach { el ->
                        val updated = when (el) {
                            is ButtonElement -> el.copy(
                                size = size ?: el.size,
                                opacity = opacity ?: el.opacity,
                                enabled = enabled ?: el.enabled
                            )

                            is AnalogStickElement -> el.copy(
                                size = size ?: el.size,
                                opacity = opacity ?: el.opacity,
                                enabled = enabled ?: el.enabled
                            )

                            is DPadElement -> el.copy(
                                size = size ?: el.size,
                                opacity = opacity ?: el.opacity,
                                enabled = enabled ?: el.enabled
                            )
                        }
                        tempLayout = applyEditUpdate(tempLayout, updated, isGridMode, gridColumns, gridRows)
                    }
                    eLayout = tempLayout
                },
                onReset = {
                    AlertDialogQueue.show(
                        AppDialog.Message(
                            title = "Reset Button: ${selectedElement?.id ?: "All"}",
                            message = "Are you sure you want to reset this button?",
                            onConfirm = {
                                if (selectedElementId != null) {
                                    val defaultElement =
                                        defaultLayout.elements.firstOrNull { it.id == selectedElementId }
                                    if (defaultElement != null) {
                                        eLayout =
                                            eLayout.updateElement(selectedElementId!!) { defaultElement }
                                    }
                                } else {
                                    eLayout = defaultLayout
                                }
                            }
                        )
                    )
                },
                onGridModeToggle = { gridMode ->
                    isGridMode = gridMode
                    if (gridMode) {
                        var snappedLayout = eLayout
                        eLayout.elements.forEach { el ->
                            snappedLayout = applyEditUpdate(snappedLayout, el, true, gridColumns, gridRows)
                        }
                        eLayout = snappedLayout
                    }
                },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }

        if (showTour) {
            CoachMarkTour(
                steps = if (isEditMode) editModeSteps()
                else playModeSteps(
                    showLatency = showLatencyIndicator,
                    cameraEnabled = !GlobalConfig.DISABLE_STMC.value
                ),
                onFinish = {
                    TourPrefs.markDone(context, tourKey)
                    showTour = false
                }
            )
        }
    }
}


@Composable
fun FullScreen() {
    val context = LocalContext.current
    val window = (context as Activity).window
    val controller = remember {
        WindowCompat.getInsetsController(window, window.decorView)
    }

    DisposableEffect(Unit) {
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())

        onDispose {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }
}

@Composable
private fun LatencyIndicator(viewModel: GPEmulationViewModel, modifier: Modifier = Modifier) {
    val lastLatency by viewModel.lastLatency.collectAsState()
    Text(
        text = if (lastLatency != null) String.format("%.1f ms", lastLatency) else "",
        modifier = modifier.padding(start = 25.dp),
        color = Color.White
    )
}

private fun snapElementToGrid(
    element: ControllerElement,
    columns: Int,
    rows: Int
): ControllerElement {
    val stepX = 1f / columns
    val stepY = 1f / rows
    val snappedX = ((element.x / stepX).roundToInt() * stepX).coerceIn(0f, 1f)
    val snappedY = ((element.y / stepY).roundToInt() * stepY).coerceIn(0f, 1f)

    return when (element) {
        is ButtonElement -> element.copy(x = snappedX, y = snappedY)
        is AnalogStickElement -> element.copy(x = snappedX, y = snappedY)
        is DPadElement -> element.copy(x = snappedX, y = snappedY)
    }
}

private fun applyEditUpdate(
    currentLayout: ControllerLayout,
    updated: ControllerElement,
    snap: Boolean,
    columns: Int,
    rows: Int
): ControllerLayout {
    val finalElement = if (snap) snapElementToGrid(updated, columns, rows) else updated
    return currentLayout.updateElement(finalElement.id) { finalElement }
}
