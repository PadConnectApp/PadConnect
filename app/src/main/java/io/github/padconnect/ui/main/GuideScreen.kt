/*
 * Copyright (C) 2026 Ishan
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, version 3 only.
 *
 * This program is distributed without any warranty. See the GNU General Public License for more details.
 */

package io.github.padconnect.ui.main

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.padconnect.R
import kotlinx.coroutines.launch

private data class Tip(@DrawableRes val icon: Int?, val label: String, val text: String)

private data class GuidePage(
    val title: String,
    val body: String,
    val tips: List<Tip> = emptyList(),
    val visual: @Composable () -> Unit
)

private fun guidePages(): List<GuidePage> = listOf(
    GuidePage(
        title = "Welcome!",
        body = "Setup's done, so your phone can now work as a game controller for your PC. " +
                "Here's a quick 1-minute tour so you know what everything does.",
        visual = { WelcomeVisual() }
    ),
    GuidePage(
        title = "Connection status",
        body = "The little pill in the top-right corner tells you if your phone is connected to your PC.",
        tips = listOf(
            Tip(null, "Green · Online", "Connected to PadConnectReceiver. Pick a layout and start playing."),
            Tip(null, "Red · Offline", "Not connected. Open PadConnectReceiver on your PC and make sure your phone and PC are on the same Wi-Fi."),
            Tip(null, "Just a dot?", "The label hides after a few seconds. Tap the dot to see it again.")
        ),
        visual = { StatusVisual() }
    ),
    GuidePage(
        title = "Your layouts",
        body = "A layout is a controller design: which buttons you have and where they sit on screen. Each card on the home screen is one layout.",
        tips = listOf(
            Tip(null, "Tap a card", "Start using that layout as your controller."),
            Tip(null, "Press and hold a card", "Opens more options (next page).")
        ),
        visual = { LayoutsVisual() }
    ),
    GuidePage(
        title = "Hold a card for options",
        body = "Press and hold any layout card to open this menu.",
        tips = listOf(
            Tip(R.drawable.ic_edit, "Edit", "Move, resize, add or remove buttons."),
            Tip(R.drawable.ic_download, "Export", "Save the layout as a file to back it up or share it."),
            Tip(R.drawable.ic_delete, "Delete", "Removes the layout for good. This can't be undone!")
        ),
        visual = { CardMenuVisual() }
    ),
    GuidePage(
        title = "The + button",
        body = "The round button in the bottom-right corner is how you add new layouts.",
        tips = listOf(
            Tip(R.drawable.ic_add, "Create Layout", "Start a new layout. Give it a name that isn't already used."),
            Tip(R.drawable.ic_upload, "Import Layout", "Open a layout file (.json) that you exported or someone shared with you.")
        ),
        visual = { FabMenuVisual() }
    ),
    GuidePage(
        title = "You're all set",
        body = "Create your first layout with the + button, or tap an existing one to start playing. Have fun!",
        visual = { ReadyVisual() }
    )
)

@Composable
fun GuideScreen(onFinish: () -> Unit) {
    val pages = remember { guidePages() }
    val pagerState = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()
    val isLast = pagerState.currentPage == pages.lastIndex

    BackHandler(enabled = pagerState.currentPage > 0) {
        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        bottomBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.weight(1f)) {
                    TextButton(
                        onClick = onFinish,
                        enabled = !isLast,
                        modifier = Modifier.alpha(if (isLast) 0f else 1f)
                    ) { Text("Skip") }
                }

                PageDots(count = pages.size, current = pagerState.currentPage)

                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                    Button(onClick = {
                        if (isLast) onFinish()
                        else scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                    }) {
                        Text(if (isLast) "Get started" else "Next")
                    }
                }
            }
        }
    ) { padding ->
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) { index ->
            GuidePageContent(pages[index])
        }
    }
}

@Composable
private fun GuidePageContent(page: GuidePage) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Box(contentAlignment = Alignment.Center) { page.visual() }
        }

        Spacer(Modifier.height(28.dp))

        Text(
            page.title,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(12.dp))
        Text(
            page.body,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        if (page.tips.isNotEmpty()) {
            Spacer(Modifier.height(20.dp))
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(vertical = 4.dp)) {
                    page.tips.forEachIndexed { i, tip ->
                        if (i > 0) HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                        TipRow(tip)
                    }
                }
            }
        }
    }
}

@Composable
private fun TipRow(tip: Tip) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.Top
    ) {
        if (tip.icon != null) {
            Icon(
                painterResource(tip.icon),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(14.dp))
        }
        Column {
            Text(tip.label, style = MaterialTheme.typography.titleSmall)
            Text(
                tip.text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PageDots(count: Int, current: Int) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        repeat(count) { i ->
            val selected = i == current
            val width by animateDpAsState(if (selected) 22.dp else 8.dp, label = "dot")
            Box(
                Modifier
                    .padding(horizontal = 3.dp)
                    .height(8.dp)
                    .width(width)
                    .clip(CircleShape)
                    .background(
                        if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outlineVariant
                    )
            )
        }
    }
}

@Composable
private fun WelcomeVisual() {
    Surface(
        shape = RoundedCornerShape(40.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier
            .width(240.dp)
            .height(120.dp)
    ) {
        Row(
            Modifier.padding(horizontal = 28.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val c = MaterialTheme.colorScheme.onPrimaryContainer
            Box(Modifier.size(56.dp), contentAlignment = Alignment.Center) {
                Box(Modifier.width(18.dp).height(56.dp).clip(RoundedCornerShape(4.dp)).background(c))
                Box(Modifier.width(56.dp).height(18.dp).clip(RoundedCornerShape(4.dp)).background(c))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                FaceButton(c)
                Row { FaceButton(c); Spacer(Modifier.width(18.dp)); FaceButton(c) }
                FaceButton(c)
            }
        }
    }
}

@Composable
private fun FaceButton(color: androidx.compose.ui.graphics.Color) {
    Box(Modifier.size(18.dp).clip(CircleShape).background(color))
}

@Composable
private fun StatusVisual() {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ReceiverStatusChip(isActive = true, expanded = true, onExpandRequest = {})
        ReceiverStatusChip(isActive = false, expanded = true, onExpandRequest = {})
        ReceiverStatusChip(isActive = true, expanded = false, onExpandRequest = {})
    }
}

@Composable
private fun MockLayoutCard(name: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier
            .width(120.dp)
            .aspectRatio(1.2f),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        )
    ) {
        Text(name, Modifier.padding(12.dp), style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun GestureLabel(text: String) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.tertiaryContainer
    ) {
        Text(
            text,
            Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onTertiaryContainer
        )
    }
}

@Composable
private fun LayoutsVisual() {
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            MockLayoutCard("Racing")
            Spacer(Modifier.height(10.dp))
            GestureLabel("Tap = Play")
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            MockLayoutCard("Retro")
            Spacer(Modifier.height(10.dp))
            GestureLabel("Hold = Options")
        }
    }
}

@Composable
private fun CardMenuVisual() {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        shadowElevation = 3.dp,
        modifier = Modifier.width(180.dp)
    ) {
        Column(Modifier.padding(vertical = 6.dp)) {
            MockMenuRow(R.drawable.ic_edit, "Edit")
            HorizontalDivider()
            MockMenuRow(R.drawable.ic_download, "Export")
            HorizontalDivider()
            MockMenuRow(R.drawable.ic_delete, "Delete")
        }
    }
}

@Composable
private fun MockMenuRow(@DrawableRes icon: Int, label: String) {
    Row(
        Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun FabMenuVisual() {
    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        MockFabItem(R.drawable.ic_add, "Create Layout")
        MockFabItem(R.drawable.ic_upload, "Import Layout")
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(56.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painterResource(R.drawable.ic_close),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary
                )
            }
        }
    }
}

@Composable
private fun MockFabItem(@DrawableRes icon: Int, label: String) {
    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painterResource(icon),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}

@Composable
private fun ReadyVisual() {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.size(120.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(painterResource(R.drawable.ic_controller), contentDescription = "Done")
        }
    }
}