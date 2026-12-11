package io.github.padconnect.ui.settings.preference

import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import io.github.compose_preferences.util.ComposePreview
import io.github.padconnect.R
import io.github.padconnect.ui.settings.core.PreferenceIcon
import io.github.padconnect.ui.settings.core.PreferenceSubtitle
import io.github.padconnect.ui.settings.core.PreferenceTitle

@Composable
fun SwitchPreference(
    modifier: Modifier = Modifier,
    checked: Boolean,
    title: @Composable () -> Unit,
    leadingIcon: @Composable (() -> Unit)? = null,
    subtitle: @Composable (() -> Unit)? = null,
    enabled: Boolean = true,
    onClick: (Boolean) -> Unit,
    onLongClick: () -> Unit = {}
) {
    RegularPreference(
        title = title,
        subtitle = subtitle,
        modifier = modifier,
        leadingIcon = leadingIcon,
        trailingContent = {
            Switch(
                checked = checked,
                onCheckedChange = { onClick(it) },
                enabled = enabled
            )
        },
        enabled = enabled,
        onClick = {
            onClick(!checked)
        },
        onLongClick = onLongClick
    )
}

@Composable
fun SwitchPreference(
    modifier: Modifier = Modifier,
    checked: Boolean,
    title: String,
    leadingIcon: ImageVector? = null,
    subtitle: @Composable (() -> Unit)? = null,
    enabled: Boolean = true,
    onClick: (Boolean) -> Unit,
    onLongClick: () -> Unit = {}
) {
    SwitchPreference(
        checked = checked,
        title = { PreferenceTitle(title = title) },
        leadingIcon = { PreferenceIcon(icon = leadingIcon) },
        modifier = modifier,
        subtitle = subtitle,
        enabled = enabled,
        onClick = onClick,
        onLongClick = onLongClick
    )
}

@PreviewLightDark
@Composable
private fun SwitchPreview() {
    ComposePreview {
        var switchState by remember { mutableStateOf(true) }
        SwitchPreference(
            checked = switchState,
            title = { Text("Enable Something") },
            subtitle = {
                PreferenceSubtitle(
                    text = "Lorem ipsum dolor sit amet, consectetur adipiscing elit."
                )
            },
            //leadingIcon = { Icon(painterResource(id = R.drawable.ic_build), contentDescription = "Build") },
            onClick = {
                switchState = it
            }
        )
    }
}

@PreviewLightDark
@Composable
private fun SwitchDisabledPreview() {
    ComposePreview {
        var switchState by remember { mutableStateOf(true) }
        SwitchPreference(
            checked = switchState,
            title = { Text("Enable Something") },
            subtitle = {
                PreferenceSubtitle(
                    text = "Lorem ipsum dolor sit amet, consectetur adipiscing elit."
                )
            },
            leadingIcon = {
                Icon(
                    painterResource(id = R.drawable.ic_build),
                    contentDescription = "Build"
                )
            },
            enabled = false,
            onClick = {
                switchState = it
            }
        )
    }
}
