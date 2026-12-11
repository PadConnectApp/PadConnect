/*
 * Copyright (C) 2026 Ishan
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, version 3 only.
 *
 * This program is distributed without any warranty. See the GNU General Public License for more details.
 */


package io.github.padconnect.ui.main

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.padconnect.BuildConfig
import io.github.padconnect.R
import io.github.padconnect.utils.ReceiverReleaseResolver
import io.github.padconnect.viewmodel.GPEmulationViewModel
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

data class SetupStep(
    val title: String,
    val subtitle: String,
    val buttonText: String? = null,
    val buttonAction: (() -> Unit)? = null,
    val url: String? = null,
    val urlLabel: String? = null
)

@Preview
@Composable
fun SetupScreen(viewModel: GPEmulationViewModel? = null, navigateTo: ((String) -> Unit)? = null) {
    val isTransportConnected by viewModel!!.isTransportConnected.collectAsState(false)
    val receiverUrl by produceState(initialValue = ReceiverReleaseResolver.FALLBACK_URL) {
        value = ReceiverReleaseResolver.getCompatibleReceiverUrl(BuildConfig.VERSION_NAME)
    }

    val steps = listOf(
        SetupStep(
            title = "Setup required on your PC",
            subtitle = "Download PadConnectReceiver on your PC",
            buttonText = null,
            url = receiverUrl,
            urlLabel = "Receiver Link"
        ),
        SetupStep(
            title = "Install Driver",
            subtitle = "Install ViGEm driver (required only for windows users)",
            buttonText = null,
            url = "https://github.com/nefarius/ViGEmBus/releases/latest",
            urlLabel = "Driver Link"
        ),
        SetupStep(
            title = "Run Receiver",
            subtitle = "Open PadConnectReceiver on your PC",
            buttonText = null,
            url = null
        ),
        SetupStep(
            title = "Connect Devices",
            subtitle = "Make sure both devices are on the same WiFi network",
            buttonText = "Done",
            buttonAction = {
                navigateTo?.invoke("GUIDE")
            },
            url = null
        )
    )

    var currentStep by rememberSaveable { mutableIntStateOf(0) }

    val step = steps[currentStep]

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        topBar = {
            TopAppBar(
                title = { Text("Setup") },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 24.dp, vertical = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {

                Text(
                    text = step.title,
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = step.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(24.dp))
            }

            if (step.buttonText == "Done") {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp)
                        .fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    LoadingToCheckmark(isTransportConnected)
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(24.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                step.url?.let {
                    val clipboardManager = LocalClipboardManager.current
                    var copied by remember { mutableStateOf(false) }

                    LaunchedEffect(copied) {
                        if (copied) {
                            delay(2000.milliseconds)
                            copied = false
                        }
                    }

                    OutlinedTextField(
                        value = it,
                        onValueChange = {},
                        readOnly = true,
                        singleLine = true,
                        label = { Text(step.urlLabel ?: "") },
                        shape = RoundedCornerShape(16.dp),
                        trailingIcon = {
                            IconButton(
                                onClick = {
                                    clipboardManager.setText(AnnotatedString(it))
                                    copied = true
                                }
                            ) {
                                Icon(
                                    painter = painterResource(if (copied) R.drawable.ic_check else R.drawable.ic_copy),
                                    contentDescription = if (copied) "Copied" else "Copy URL",
                                    tint = if (copied) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp)
                    )
                }

                step.buttonText?.let {
                    Button(
                        enabled = it != "Done" || isTransportConnected,
                        onClick = {
                            step.buttonAction?.let { action ->
                                action.invoke()
                                return@Button
                            }
                        },
                        shapes = ButtonDefaults.shapes()
                    ) {
                        Text(
                            if (it == "Done") {
                                if (isTransportConnected) it else "Connecting"
                            } else it
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    IconButton(
                        onClick = {
                            if (currentStep > 0) currentStep--
                        },
                        enabled = currentStep > 0
                    ) {
                        Icon(painter = painterResource(R.drawable.ic_keyboard_arrow_left), contentDescription = "Previous")
                    }

                    Text(
                        text = "${currentStep + 1} / ${steps.size}",
                        style = MaterialTheme.typography.bodySmall
                    )

                    IconButton(
                        onClick = {
                            if (currentStep < steps.lastIndex) currentStep++
                        },
                        enabled = currentStep < steps.lastIndex
                    ) {
                        Icon(painter = painterResource(R.drawable.ic_keyboard_arrow_right), contentDescription = "Next")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LoadingToCheckmark(
    isDone: Boolean,
    modifier: Modifier = Modifier
) {
    val spatialSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val effectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()

    AnimatedContent(
        targetState = isDone,
        modifier = modifier.size(128.dp),
        transitionSpec = {
            (scaleIn(animationSpec = spatialSpec, initialScale = 0.6f) +
                    fadeIn(animationSpec = effectsSpec))
                .togetherWith(
                    scaleOut(animationSpec = spatialSpec, targetScale = 0.6f) +
                            fadeOut(animationSpec = effectsSpec)
                )
        },
        contentAlignment = Alignment.Center,
        label = "LoadingToCheckmark"
    ) { done ->
        if (done) {
            Box(
                modifier = Modifier
                    .size(128.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_check),
                    contentDescription = "Done",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(36.dp)
                )
            }
        } else {
            LoadingIndicator(
                modifier = Modifier.size(128.dp)
            )
        }
    }
}