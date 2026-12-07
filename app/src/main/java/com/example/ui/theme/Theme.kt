package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val RongKartLightColorScheme = lightColorScheme(
    primary = RongBluePrimary,
    onPrimary = RongWhite,
    primaryContainer = RongBlueContainer,
    onPrimaryContainer = RongBlueDeep,
    secondary = RongOrangeAccent,
    onSecondary = RongWhite,
    secondaryContainer = RongOrangeContainer,
    onSecondaryContainer = RongOrangeDeep,
    tertiary = RongBlueDeep,
    onTertiary = RongWhite,
    background = RongWhite,
    onBackground = RongInk,
    surface = RongWhite,
    onSurface = RongInk,
    surfaceVariant = RongSurfaceVariant,
    onSurfaceVariant = RongInkSecondary,
    surfaceContainerLowest = RongWhite,
    surfaceContainerLow = RongOffWhite,
    surfaceContainer = RongSurfaceVariant,
    surfaceContainerHigh = RongBlueContainer,
    outline = RongCardBorder,
    outlineVariant = RongCardBorder,
    error = RongError,
    onError = RongWhite,
    errorContainer = RongErrorContainer,
    onErrorContainer = RongError
)

private val RongKartDarkColorScheme = darkColorScheme(
    primary = RongBlueLight,
    onPrimary = RongDarkBg,
    primaryContainer = RongBlueDeep,
    onPrimaryContainer = RongWhite,
    secondary = RongOrangeLight,
    onSecondary = RongDarkBg,
    secondaryContainer = RongOrangeDeep,
    onSecondaryContainer = RongWhite,
    background = RongDarkBg,
    onBackground = RongWhite,
    surface = RongDarkSurface,
    onSurface = RongWhite,
    surfaceVariant = RongDarkSurfaceVariant,
    onSurfaceVariant = Color(0xFFCBD5E1),
    outline = Color(0xFF28354F),
    error = Color(0xFFF97066),
    onError = RongDarkBg
)

val RongKartShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun RongKartTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) RongKartDarkColorScheme else RongKartLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = RongKartTypography,
        shapes = RongKartShapes,
        content = content
    )
}
