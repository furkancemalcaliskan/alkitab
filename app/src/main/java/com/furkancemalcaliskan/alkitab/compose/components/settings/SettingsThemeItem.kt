package com.furkancemalcaliskan.alkitab.compose.components.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.furkancemalcaliskan.alkitab.compose.screens.settings.ThemeItem
import com.furkancemalcaliskan.alkitab.compose.theme.alpha

@Composable
fun SettingsThemeItem(
    themeItem: ThemeItem,
    isDarkTheme: Boolean,
    currentThemeColor: String,
    modifier: Modifier = Modifier,
    onChange: (String) -> Unit
) {
    val colorScheme =
        if (isDarkTheme) themeItem.color.darkColors() else themeItem.color.lightColors()
    ThemePaletteCard(themeItem.title, colorScheme, currentThemeColor == themeItem.id, modifier) {
        onChange(themeItem.id)
    }
}

@Composable
internal fun ThemePaletteCard(
    title: Int,
    colorScheme: ColorScheme,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .height(100.dp)
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .selectable(selected = isSelected, onClick = onClick)
            .border(
                2.dp,
                colorScheme.primary.alpha(if (isSelected) 1f else 0.2f),
                MaterialTheme.shapes.medium
            )
            .background(
                if (isSelected) colorScheme.primary.alpha(0.2f).compositeOver(colorScheme.surface)
                else colorScheme.surface
            )
            .padding(PaddingValues(15.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(id = title),
            color = if (isSelected) colorScheme.onSurface else colorScheme.primary,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.labelMedium,
        )
    }
}
