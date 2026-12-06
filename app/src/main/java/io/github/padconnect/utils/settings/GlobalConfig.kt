/*
 * Copyright (C) 2026 Ishan
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, version 3 only.
 *
 * This program is distributed without any warranty. See the GNU General Public License for more details.
 */


package io.github.padconnect.utils.settings

import android.content.Context
import android.util.Log
import io.github.padconnect.BuildConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File

@Serializable
data class ConfigModel(
    // Setup
    val initialSetupFinished: Boolean = BuildConfig.DEBUG,
    // Advanced Settings (Core)
    val inputUpdateRate: Int = 500,
    val enableRumble: Boolean = true,
    // Advanced Settings (Display)
    val showLatency: Boolean = true,
    val orientationMode: Int = 0,
    val disableStmc: Boolean = false,
    val stmcSensitivity: Float = 0.06f,
    // Theme Settings
    val themeMode: Int = 0
)

object GlobalConfig {
    private const val LOG_TAG = "GlobalConfig"

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    private lateinit var configFile: File

    private val _configFlow = MutableStateFlow(ConfigModel())
    val configFlow: StateFlow<ConfigModel> = _configFlow.asStateFlow()

    fun init(context: Context) {
        configFile = File(context.getExternalFilesDir(null), "config.json")

        if (configFile.exists()) {
            runCatching { json.decodeFromString<ConfigModel>(configFile.readText()) }
                .onSuccess { _configFlow.value = it }
                .onFailure { Log.e(LOG_TAG, "Failed to read config, using defaults", it) }
        } else {
            save()
        }

        Log.i(LOG_TAG, "Initialized")
    }

    @Synchronized
    private fun save() {
        configFile.writeText(json.encodeToString(_configFlow.value))
    }

    private fun update(transform: ConfigModel.() -> ConfigModel) {
        _configFlow.update { it.transform() }
        save()
    }

    class Setting<T>(
        private val getter: (ConfigModel) -> T,
        private val setter: ConfigModel.(T) -> ConfigModel
    ) {
        var value: T
            get() = getter(_configFlow.value)
            set(newValue) = update { setter(newValue) }

        val flow: Flow<T> = _configFlow.map(getter).distinctUntilChanged()
    }

    // Setup
    val INITIAL_SETUP_FINISHED = Setting({ it.initialSetupFinished }) { copy(initialSetupFinished = it) }

    // Advanced Settings (Core)
    val INPUT_UPDATE_RATE = Setting({ it.inputUpdateRate }) { copy(inputUpdateRate = it) }
    val ENABLE_RUMBLE = Setting({ it.enableRumble }) { copy(enableRumble = it) }

    // Advanced Settings (Display)
    val SHOW_LATENCY = Setting({ it.showLatency }) { copy(showLatency = it) }
    val ORIENTATION_MODE = Setting({ it.orientationMode }) { copy(orientationMode = it) }
    val DISABLE_STMC = Setting({ it.disableStmc }) { copy(disableStmc = it) }
    val STMC_SENSITIVITY = Setting({ it.stmcSensitivity }) { copy(stmcSensitivity = it) }

    // Theme Settings
    val THEME_MODE = Setting({ it.themeMode }) { copy(themeMode = it) }
}