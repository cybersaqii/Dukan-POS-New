package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object DukanInputDefaults {
    val inputTextStyle: TextStyle = TextStyle(
        color = Color(0xFF111827),
        fontSize = 15.sp,
        fontWeight = FontWeight.Normal
    )

    @Composable
    fun outlinedTextFieldColors(
        focusedContainerColor: Color = Color(0xFFF9FAFB),
        unfocusedContainerColor: Color = Color(0xFFF9FAFB),
        focusedBorderColor: Color = Color(0xFF7C3AED),
        unfocusedBorderColor: Color = Color(0xFFE5E7EB),
        focusedLabelColor: Color = Color(0xFF7C3AED),
        unfocusedLabelColor: Color = Color(0xFF6B7280)
    ) = OutlinedTextFieldDefaults.colors(
        focusedTextColor = Color(0xFF111827),
        unfocusedTextColor = Color(0xFF111827),
        disabledTextColor = Color(0xFF6B7280),
        errorTextColor = DangerRed,
        focusedContainerColor = focusedContainerColor,
        unfocusedContainerColor = unfocusedContainerColor,
        focusedBorderColor = focusedBorderColor,
        unfocusedBorderColor = unfocusedBorderColor,
        focusedLabelColor = focusedLabelColor,
        unfocusedLabelColor = unfocusedLabelColor,
        cursorColor = Color(0xFF6D28D9),
        focusedPlaceholderColor = Color(0xFF9CA3AF),
        unfocusedPlaceholderColor = Color(0xFF9CA3AF),
        focusedLeadingIconColor = Color(0xFF7C3AED),
        unfocusedLeadingIconColor = Color(0xFF6B7280),
        focusedTrailingIconColor = Color(0xFF7C3AED),
        unfocusedTrailingIconColor = Color(0xFF9CA3AF)
    )

    @Composable
    fun textFieldColors(
        focusedContainerColor: Color = Color(0xFFF9FAFB),
        unfocusedContainerColor: Color = Color(0xFFF9FAFB)
    ) = TextFieldDefaults.colors(
        focusedTextColor = Color(0xFF111827),
        unfocusedTextColor = Color(0xFF111827),
        disabledTextColor = Color(0xFF6B7280),
        errorTextColor = DangerRed,
        focusedContainerColor = focusedContainerColor,
        unfocusedContainerColor = unfocusedContainerColor,
        focusedIndicatorColor = Color(0xFF7C3AED),
        unfocusedIndicatorColor = Color(0xFFE5E7EB),
        cursorColor = Color(0xFF6D28D9),
        focusedPlaceholderColor = Color(0xFF9CA3AF),
        unfocusedPlaceholderColor = Color(0xFF9CA3AF),
        focusedLeadingIconColor = Color(0xFF7C3AED),
        unfocusedLeadingIconColor = Color(0xFF6B7280),
        focusedTrailingIconColor = Color(0xFF7C3AED),
        unfocusedTrailingIconColor = Color(0xFF9CA3AF)
    )
}

private val LightColorScheme = lightColorScheme(
    primary = PurplePrimary,
    onPrimary = Color.White,
    primaryContainer = PurpleLight,
    onPrimaryContainer = PurplePrimaryVariant,
    secondary = PurpleAccent,
    onSecondary = Color.White,
    secondaryContainer = PurpleLightContainer,
    onSecondaryContainer = PurplePrimary,
    tertiary = SuccessGreen,
    onTertiary = Color.White,
    tertiaryContainer = SuccessGreenLight,
    onTertiaryContainer = SuccessGreen,
    background = BackgroundLight,
    onBackground = TextPrimaryLight,
    surface = SurfaceLight,
    onSurface = TextPrimaryLight,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = TextMutedLight,
    error = DangerRed,
    errorContainer = DangerRedLight,
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = PurpleAccent,
    onPrimary = Color.White,
    primaryContainer = PurplePrimaryVariant,
    onPrimaryContainer = PurpleLight,
    secondary = PurplePrimary,
    onSecondary = Color.White,
    secondaryContainer = SurfaceVariantDark,
    onSecondaryContainer = PurpleLight,
    tertiary = SuccessGreen,
    onTertiary = Color.Black,
    background = BackgroundDark,
    onBackground = TextPrimaryDark,
    surface = SurfaceDark,
    onSurface = TextPrimaryDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = TextMutedDark,
    error = DangerRed,
    errorContainer = DangerRed,
    onError = Color.White
)

@Composable
fun DukanTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    DukanTheme(darkTheme = darkTheme, dynamicColor = dynamicColor, content = content)
}
