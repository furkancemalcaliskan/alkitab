package com.furkancemalcaliskan.alkitab.compose.components.common

import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

@Composable
fun RadioItem(
    modifier: Modifier = Modifier,
    title: Int? = null,
    titleStr: String? = null,
    subtitle: Int? = null,
    subtitleStr: String? = null,
    selected: Boolean,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .clip(MaterialTheme.shapes.small)
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .padding(contentPadding),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
    ) {
        ListItemContent(
            title = title,
            titleStr = titleStr,
            subtitle = subtitle,
            subtitleStr = subtitleStr,
            modifier = Modifier.weight(1f)
        )
        RadioButton(
            modifier = Modifier.padding(start = 16.dp),
            selected = selected,
            enabled = enabled,
            onClick = null,
        )
    }
}
