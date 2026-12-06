package com.furkancemalcaliskan.alkitab.compose.components.common

import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

@Composable
fun SwitchItem(
    modifier: Modifier = Modifier,
    title: Int,
    subtitle: Int? = null,
    checked: Boolean,
    enabled: Boolean = true,
    shape: Shape = MaterialTheme.shapes.small,
    onCheckedChange: (Boolean) -> Unit
) {
    SwitchItem(
        modifier,
        title = stringResource(title),
        subtitle = subtitle?.let { stringResource(it) },
        checked = checked,
        enabled = enabled,
        shape = shape,
        onCheckedChange = onCheckedChange,
    )
}

@Composable
fun SwitchItem(
    modifier: Modifier = Modifier,
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    enabled: Boolean = true,
    shape: Shape = MaterialTheme.shapes.small,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = modifier
            .clip(shape)
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
    ) {
        ListItemContent(
            titleStr = title,
            subtitleStr = subtitle,
            modifier = Modifier.weight(1f)
        )

        Switch(
            modifier = Modifier.padding(start = 16.dp),
            checked = checked,
            onCheckedChange = null,
            enabled = enabled,
        )
    }
}
