/*
 * Copyright (C) 2026 Ishan
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, version 3 only.
 *
 * This program is distributed without any warranty. See the GNU General Public License for more details.
 */

package io.github.padconnect.ui.main

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButtonMenu
import androidx.compose.material3.FloatingActionButtonMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleFloatingActionButton
import androidx.compose.material3.ToggleFloatingActionButtonDefaults.animateIcon
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.github.padconnect.R
import io.github.padconnect.cardContainerColor
import io.github.padconnect.dialogs.AlertDialogQueue
import io.github.padconnect.dialogs.AppDialog
import io.github.padconnect.utils.ControllerLayout
import io.github.padconnect.utils.LayoutStorage
import io.github.padconnect.viewmodel.GPEmulationViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun LayoutsScreen(navigateTo: (String) -> Unit, viewModel: GPEmulationViewModel) {
    val context = LocalContext.current
    val layouts = remember {
        mutableStateListOf<ControllerLayout>().apply {
            addAll(LayoutStorage.load(context))
        }
    }

    fun reload() {
        layouts.clear()
        layouts.addAll(LayoutStorage.load(context))
    }

    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) reload()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    var fabMenuExpanded by rememberSaveable { mutableStateOf(false) }

    var selectedLayoutForExport by remember { mutableStateOf<ControllerLayout?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        uri?.let {
            selectedLayoutForExport?.let { exportLayout ->
                CoroutineScope(Dispatchers.Main).launch {
                    LayoutStorage.exportLayout(context, it, exportLayout)
                        .onFailure({ error ->
                            Toast.makeText(
                                context,
                                "Failed to export layout: ${error.message}",
                                Toast.LENGTH_LONG
                            ).show()
                        })
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let {
            CoroutineScope(Dispatchers.Main).launch {
                LayoutStorage.importLayout(context, it)
                    .onSuccess({ layout ->
                        reload()
                        Toast.makeText(
                            context,
                            "Successfully imported layout: ${layout.name}",
                            Toast.LENGTH_SHORT
                        ).show()
                    })
                    .onFailure({ error ->
                        Toast.makeText(
                            context,
                            "Failed to import layout: ${error.message}",
                            Toast.LENGTH_LONG
                        ).show()
                    })
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            val isActive by viewModel.isReceiverActive.collectAsState()
            var expanded by remember { mutableStateOf(true) }

            LaunchedEffect(isActive, expanded) {
                if (expanded) {
                    delay(3000.milliseconds)
                    expanded = false
                }
            }

            MediumFlexibleTopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                actions = {
                    Box(modifier = Modifier.padding(end = 12.dp)) {
                        ReceiverStatusChip(
                            isActive = isActive,
                            expanded = expanded,
                            onExpandRequest = { expanded = true }
                        )
                    }
                },
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor =  MaterialTheme.colorScheme.surfaceContainer,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest
                )
            )
        },
        floatingActionButton = {
            FloatingActionButtonMenu(
                expanded = fabMenuExpanded,
                button = {
                    ToggleFloatingActionButton(
                        checked = fabMenuExpanded,
                        onCheckedChange = { fabMenuExpanded = !fabMenuExpanded }
                    ) {
                        val iconRes by remember {
                            derivedStateOf {
                                if (checkedProgress > 0.5f) R.drawable.ic_close else R.drawable.ic_add
                            }
                        }
                        Icon(
                            painter = painterResource(iconRes),
                            contentDescription = if (fabMenuExpanded) "Close menu" else "Open Menu",
                            modifier = Modifier.animateIcon({ checkedProgress })
                        )
                    }
                }
            ) {
                FloatingActionButtonMenuItem(
                    onClick = {
                        fabMenuExpanded = false
                        AlertDialogQueue.show(
                            AppDialog.Input(
                                title = "Create Layout",
                                placeholder = "Name",
                                isValid = { name -> name.isNotBlank() && layouts.none { it.name == name.trim() } },
                                confirmText = "Create",
                                onConfirm = { name ->
                                    val all = LayoutStorage.load(context)
                                    all.add(LayoutStorage.createDefault(name.trim()))
                                    LayoutStorage.save(context, all)
                                    reload()
                                }
                            )
                        )
                    },
                    icon = { Icon(painterResource(R.drawable.ic_add), contentDescription = null) },
                    text = { Text("Create Layout") }
                )

                FloatingActionButtonMenuItem(
                    onClick = {
                        fabMenuExpanded = false
                        importLauncher.launch(arrayOf("application/json"))
                    },
                    icon = { Icon(painterResource(R.drawable.ic_upload), contentDescription = null) },
                    text = { Text("Import Layout") }
                )
            }
        }
    ) { padding ->
        if (layouts.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text("No layouts yet")
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(160.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(layouts) { layout ->
                    LayoutCard(
                        layout = layout,
                        onClick = { navigateTo.invoke("emulation/${it.name}/${false}") },
                        onEdit = {
                            navigateTo.invoke("emulation/${it.name}/${true}")
                        },
                        onRename = { layout ->
                            AlertDialogQueue.show(
                                AppDialog.Input(
                                    title = "Rename Layout",
                                    placeholder = layout.name,
                                    isValid = { name -> name.isNotBlank() && layouts.none { it.name == name.trim() } },
                                    confirmText = "Rename",
                                    onConfirm = { name ->
                                        val all = LayoutStorage.load(context)
                                        all.removeAll { it.name == layout.name }
                                        all.add(layout.copy(name = name))
                                        LayoutStorage.save(context, all)
                                        reload()
                                    }
                                )
                            )
                        },
                        onExport = {
                            selectedLayoutForExport = it
                            exportLauncher.launch("${it.name}.json")
                        },
                        onDelete = { target ->
                            val all = LayoutStorage.load(context)
                            all.removeAll { it.name == target.name }
                            LayoutStorage.save(context, all)
                            reload()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun LayoutCard(
    layout: ControllerLayout,
    onClick: (ControllerLayout) -> Unit,
    onEdit: (ControllerLayout) -> Unit,
    onRename: (ControllerLayout) -> Unit,
    onExport: (ControllerLayout) -> Unit,
    onDelete: (ControllerLayout) -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    val isDark = isSystemInDarkTheme()
    val cardColors = CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.cardContainerColor
    )

    val menuContainerColor = if (isDark) {
        MaterialTheme.colorScheme.surfaceContainerHighest
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }

    Box {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.2f)
                .combinedClickable(
                    onClick = {
                        onClick(layout)
                    },
                    onLongClick = {
                        menuExpanded = true
                    }
                ),
            colors = cardColors
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(layout.name, style = MaterialTheme.typography.titleMedium)
            }

            DropdownMenu(
                containerColor = menuContainerColor,
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false }
            ) {
                DropdownMenuItem(
                    leadingIcon = { Icon(painter = painterResource(R.drawable.ic_edit), contentDescription = "Edit Layout") },
                    text = { Text("Edit") },
                    onClick = {
                        menuExpanded = false
                        onEdit(layout)
                    }
                )
                HorizontalDivider()
                DropdownMenuItem(
                    leadingIcon = { Icon(painter = painterResource(R.drawable.ic_rename), contentDescription = "Rename Layout") },
                    text = { Text("Rename") },
                    onClick = {
                        menuExpanded = false
                        onRename(layout)
                    }
                )
                HorizontalDivider()
                DropdownMenuItem(
                    leadingIcon = { Icon(painter = painterResource(R.drawable.ic_download), contentDescription = "Export Layout") },
                    text = { Text("Export") },
                    onClick = {
                        menuExpanded = false
                        onExport(layout)
                    }
                )
                HorizontalDivider()
                DropdownMenuItem(
                    leadingIcon = { Icon(painter = painterResource(R.drawable.ic_delete), contentDescription = "Delete Layout") },
                    text = { Text("Delete") },
                    onClick = {
                        menuExpanded = false
                        onDelete(layout)
                    }
                )
            }
        }
    }
}

@Composable
fun ReceiverStatusChip(
    isActive: Boolean,
    expanded: Boolean,
    onExpandRequest: () -> Unit
) {
    val color = if (isActive) Color(0xFF4CAF50) else Color(0xFFF44336)
    val text = if (isActive) "Online" else "Offline"

    Surface(
        modifier = Modifier
            .clickable { onExpandRequest() },
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = 0.15f)
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = if (expanded) 12.dp else 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(color, CircleShape)
            )

            AnimatedVisibility(visible = expanded) {
                Row {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text,
                        color = color,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }
}
