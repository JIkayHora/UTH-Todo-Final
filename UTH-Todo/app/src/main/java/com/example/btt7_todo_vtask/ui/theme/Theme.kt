package com.example.btt7_todo_vtask.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.example.btt7_todo_vtask.model.AppDefaults

@Composable
fun Btt7_todo_vtaskTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    accentColor: Color = AppDefaults.DEFAULT_ACCENT_COLOR,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = accentColor,
            secondary = accentColor,
            tertiary = Pink80
        )
    } else {
        lightColorScheme(
            primary = accentColor,
            secondary = accentColor,
            tertiary = Pink40
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
