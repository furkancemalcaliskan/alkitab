package com.furkancemalcaliskan.alkitab.compose.components.common

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ListItem as MaterialListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.dp

@Composable
fun ListItem(
    modifier: Modifier = Modifier,
    title: Int,
    subtitle: Int? = null,
    subtitleStr: String? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val supportingText = subtitleStr?.takeIf { it.isNotEmpty() }
        ?: subtitle?.let { stringResource(it) }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = colorScheme.surfaceContainerLow,
        shadowElevation = 2.dp,
    ) {
        MaterialListItem(
            modifier = Modifier.clickable(enabled = enabled, role = Role.Button, onClick = onClick),
            headlineContent = {
                Text(
                    text = stringResource(title),
                    style = MaterialTheme.typography.labelLarge,
                )
            },
            supportingContent = supportingText?.let { text ->
                { Text(text, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Normal) }
            },
            leadingContent = leading,
            trailingContent = trailing,
            colors = ListItemDefaults.colors(containerColor = colorScheme.surfaceContainerLow),
        )
    }
}

@Composable
fun ListItemContent(
    title: Int? = null,
    titleStr: String? = null,
    subtitle: Int? = null,
    subtitleStr: String? = null,
    modifier: Modifier
) {
    val titleText = titleStr ?: if (title != null) stringResource(title) else null
    val subtitleText = subtitleStr.takeIf { !it.isNullOrEmpty() }
        ?: if (subtitle != null) stringResource(subtitle) else null

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        if (titleText != null) {
            Text(
                text = titleText,
                style = MaterialTheme.typography.labelLarge.copy(
                    lineHeightStyle = LineHeightStyle.Default.copy(
                        mode = LineHeightStyle.Mode.Tight,
                        alignment = LineHeightStyle.Alignment.Center,
                    )
                ),
                color = colorScheme.onSurface
            )
        }

        if (subtitleText != null) {
            Text(
                text = subtitleText,
                style = MaterialTheme.typography.labelMedium.copy(
                    lineHeightStyle = LineHeightStyle.Default.copy(
                        mode = LineHeightStyle.Mode.Tight,
                        alignment = LineHeightStyle.Alignment.Center,
                    )
                ),
                fontWeight = FontWeight.Normal,
                modifier = Modifier
                    .alpha(0.75f),
            )
        }
    }
}
