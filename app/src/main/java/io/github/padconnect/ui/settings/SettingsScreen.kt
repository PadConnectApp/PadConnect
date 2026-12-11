/*
 * Copyright (C) 2026 Ishan
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, version 3 only.
 *
 * This program is distributed without any warranty. See the GNU General Public License for more details.
 */

package io.github.padconnect.ui.settings

import androidx.annotation.ArrayRes
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.padconnect.R
import io.github.padconnect.ui.settings.core.PreferenceSubtitle
import io.github.padconnect.ui.settings.preference.HomePreference
import io.github.padconnect.ui.settings.preference.RegularPreference
import io.github.padconnect.ui.settings.preference.SingleSelectionDialog
import io.github.padconnect.ui.settings.preference.SliderPreference
import io.github.padconnect.ui.settings.preference.SwitchPreference
import io.github.padconnect.utils.settings.GlobalConfig

data class IntOption(
    val value: Int,
    val label: String
)

@Preview
@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    navigateTo: ((String) -> Unit)? = null
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.surfaceContainer
    ) { contentPadding ->
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .padding(contentPadding)
        ) {
            item {
                Spacer(modifier = Modifier.height(16.dp))
            }

            homePreference("advanced_settings", R.string.advanced_settings,
                R.string.advanced_settings_description, R.drawable.ic_tune
            ) { navigateTo?.invoke("advanced_settings") }

            homePreference("theme_settings", R.string.theme_settings,
                R.string.theme_settings_description, R.drawable.ic_palette
            ) { navigateTo?.invoke("theme_settings") }

            homePreference("about", R.string.about,
                R.string.about_desc, R.drawable.ic_info
            ) { navigateTo?.invoke("about") }
        }
    }
}

@Preview
@Composable
fun AdvancedSettingsScreen(
    modifier: Modifier = Modifier,
    navigateTo: ((String) -> Unit)? = null,
    navigateBack: (() -> Unit)? = null
) = SettingsPage(stringResource(R.string.advanced_settings), modifier, navigateBack) {
    navPreference("core_settings", R.string.core_settings) { navigateTo?.invoke("core_settings") }
    navPreference("display_settings", R.string.display_settings) { navigateTo?.invoke("display_settings") }
}

@Composable
fun CoreSettingsScreen(
    modifier: Modifier = Modifier,
    navigateBack: (() -> Unit)? = null
) = SettingsPage(stringResource(R.string.core_settings), modifier, navigateBack) {
    intSetting(
        key = "input_update_rate",
        title = "Input update rate",
        summary = "How many times per second input is sent",
        setting = GlobalConfig.INPUT_UPDATE_RATE,
        labelsId = R.array.input_update_rate_labels,
        valuesId = R.array.input_update_rate_values
    )
    switchSetting(
        key = "enable_rumble",
        title = "Enable Haptic Feedback",
        summary = "Uses your phone's vibration to simulate controller rumble (may vary by device)",
        setting = GlobalConfig.ENABLE_RUMBLE
    )
}

@Composable
fun DisplaySettingsScreen(
    modifier: Modifier = Modifier,
    navigateBack: (() -> Unit)? = null
) {
    val isStmcDisabled by GlobalConfig.DISABLE_STMC.flow.collectAsStateWithLifecycle(
        initialValue = GlobalConfig.DISABLE_STMC.value
    )

    SettingsPage(stringResource(R.string.display_settings), modifier, navigateBack) {
        switchSetting(
            "show_latency",
            "Show Latency",
            GlobalConfig.SHOW_LATENCY
        )
        intSetting(
            key = "orientation_mode",
            title = "Orientation",
            setting = GlobalConfig.ORIENTATION_MODE,
            labelsId = R.array.orientation_mode_labels,
            valuesId = R.array.orientation_mode_values
        )
        switchSetting(
            "disable_stmc",
            "Disable swipe to move camera (STMC)",
            GlobalConfig.DISABLE_STMC
        )

        floatSetting(
            enabled = !isStmcDisabled,
            key = "stmc_sensitivity",
            title = "Swipe to move camera sensitivity",
            summary = "Controls how fast the camera turns when you swipe on the screen. Higher values turn the camera more for the same swipe; lower values give finer, more precise control",
            setting = GlobalConfig.STMC_SENSITIVITY
        )
    }
}

@Preview
@Composable
fun ThemeSettingsScreen(
    modifier: Modifier = Modifier,
    navigateBack: (() -> Unit)? = null
) = SettingsPage(stringResource(R.string.theme_settings), modifier, navigateBack) {
    intSetting(
        key = "theme_mode",
        title = "Theme mode",
        setting = GlobalConfig.THEME_MODE,
        labelsId = R.array.theme_mode_labels,
        valuesId = R.array.theme_mode_values
    )
}

@Composable
fun SettingsPage(
    title: String,
    modifier: Modifier = Modifier,
    navigateBack: (() -> Unit)? = null,
    content: LazyListScope.() -> Unit
) {
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    Scaffold(
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .nestedScroll(scrollBehavior.nestedScrollConnection)
            .then(modifier),
        topBar = {
            MediumFlexibleTopAppBar(
                title = { Text(title) },
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest
                ),
                navigationIcon = {
                    if (navigateBack != null) {
                        IconButton(onClick = navigateBack) {
                            Icon(painterResource(R.drawable.ic_keyboard_arrow_left), null)
                        }
                    }
                }
            )
        }
    ) { contentPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding),
            content = content
        )
    }
}

fun LazyListScope.homePreference(
    key: String,
    @StringRes title: Int,
    @StringRes description: Int,
    @DrawableRes icon: Int,
    onClick: () -> Unit
) = item(key = key) {
    HomePreference(
        title = stringResource(title),
        icon = { Icon(painterResource(icon), null) },
        description = stringResource(description),
        onClick = onClick
    )
}

fun LazyListScope.navPreference(
    key: String,
    @StringRes title: Int,
    onClick: () -> Unit
) = item(key = key) {
    RegularPreference(title = stringResource(title), onClick = onClick)
}

fun LazyListScope.intSetting(
    key: String,
    title: String,
    setting: GlobalConfig.Setting<Int>,
    @ArrayRes labelsId: Int,
    @ArrayRes valuesId: Int,
    summary: String? = null
) = item(key = key) {
    IntSetting(title, setting, labelsId, valuesId, summary)
}

fun LazyListScope.floatSetting(
    key: String,
    title: String,
    setting: GlobalConfig.Setting<Float>,
    summary: String? = null,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f
) = item(key = key) {
    FloatSetting(title, setting, summary, enabled, valueRange)
}

fun LazyListScope.switchSetting(
    key: String,
    title: String,
    setting: GlobalConfig.Setting<Boolean>,
    summary: String? = null,
    enabled: Boolean = true
) = item(key = key) {
    SwitchSetting(title, setting, summary, enabled)
}

@Composable
fun IntSetting(
    title: String,
    setting: GlobalConfig.Setting<Int>,
    @ArrayRes labelsId: Int,
    @ArrayRes valuesId: Int,
    summary: String? = null
) {
    val context = LocalContext.current
    val options = remember(labelsId, valuesId) {
        val labels = context.resources.getStringArray(labelsId)
        context.resources.getIntArray(valuesId).mapIndexed { index, value ->
            IntOption(value, labels.getOrElse(index) { value.toString() })
        }
    }

    val current by setting.flow.collectAsState(initial = setting.value)

    SingleSelectionDialog(
        currentValue = options.firstOrNull { it.value == current } ?: options.first(),
        values = options,
        icon = null,
        title = title,
        onValueChange = { option: IntOption -> setting.value = option.value },
        subtitle = summary?.let { { PreferenceSubtitle(it) } },
        valueToText = { option -> option.label }
    )
}

@Composable
fun FloatSetting(
    title: String,
    setting: GlobalConfig.Setting<Float>,
    summary: String? = null,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f
) {
    val current by setting.flow.collectAsState(initial = setting.value)

    SliderPreference(
        enabled = enabled,
        title = title,
        value = current,
        onValueChange = { setting.value = it },
        subtitle = summary,
        valueRange = valueRange,
    )
}

@Composable
fun SwitchSetting(
    title: String,
    setting: GlobalConfig.Setting<Boolean>,
    summary: String? = null,
    enabled: Boolean = true
) {
    val checked by setting.flow.collectAsState(initial = setting.value)

    SwitchPreference(
        enabled = enabled,
        checked = checked,
        title = title,
        onClick = { setting.value = !checked }
    )
}