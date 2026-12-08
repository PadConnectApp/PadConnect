/*
 * Copyright (C) 2026 Ishan
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, version 3 only.
 *
 * This program is distributed without any warranty. See the GNU General Public License for more details.
 */

package io.github.padconnect.ui.main

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import io.github.padconnect.dialogs.AlertDialogQueue
import io.github.padconnect.dialogs.AppDialog
import io.github.padconnect.utils.ControllerLayout
import io.github.padconnect.utils.LayoutStorage
import io.github.padconnect.viewmodel.GPEmulationViewModel
import kotlinx.coroutines.delay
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

    Scaffold(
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
                scrollBehavior = scrollBehavior
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    AlertDialogQueue.show(
                        AppDialog.Input(
                            title = "Create Layout",
                            placeholder = "Name",
                            isValid = { name -> name.isNotBlank() && layouts.find { it.name == name.trim() } == null },
                            confirmText = "Create",
                            onConfirm = { name ->
                                val all = LayoutStorage.load(context)
                                all.add(LayoutStorage.createDefault(name.trim()))
                                LayoutStorage.save(context, all)
                                reload()
                            }
                        )
                    )
                }
            ) {
                Icon(painter = painterResource(R.drawable.ic_add), contentDescription = "Create Layout")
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
                        layout,
                        { navigateTo.invoke("emulation/${it.name}/${false}") },
                        onDelete = { target ->
                            val all = LayoutStorage.load(context)
                            all.removeAll { it.name == target.name }
                            LayoutStorage.save(context, all)
                            reload()
                        },
                        onEdit = {
                            navigateTo.invoke("emulation/${it.name}/${true}")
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
    onDelete: (ControllerLayout) -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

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
                )
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(layout.name, style = MaterialTheme.typography.titleMedium)
            }

            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false }
            ) {
                DropdownMenuItem(
                    leadingIcon = { Icon(painter = painterResource(R.drawable.ic_edit), contentDescription = "Rename Layout") },
                    text = { Text("Edit") },
                    onClick = {
                        menuExpanded = false
                        onEdit(layout)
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
