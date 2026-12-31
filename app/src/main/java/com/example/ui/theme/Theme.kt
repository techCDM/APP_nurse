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

/**
 * [파일 역할]
 * 앱의 Material 3 테마(라이트/다크 색상, 글꼴, 둥근 모서리 스타일)를 하나로 묶어 적용합니다.
 *
 * [수정할 때 건드려야 할 곳]
 * 카드나 버튼의 모서리 둥근 정도를 바꾸려면 `AppShapes`를, 색상을 바꾸려면 `Color.kt`를 수정하세요.
 */
private val LightColors = lightColorScheme(
    primary = ClinicalTeal,
    onPrimary = Color.White,
    primaryContainer = TealMist,
    onPrimaryContainer = OnTealMist,
    secondary = SlateSteel,
    onSecondary = Color.White,
    secondaryContainer = SlateMist,
    onSecondaryContainer = OnSlateMist,
    tertiary = ClinicalAmber,
    onTertiary = Color.White,
    tertiaryContainer = AmberMist,
    onTertiaryContainer = OnAmberMist,
    error = AlertCrimson,
    onError = Color.White,
    errorContainer = AlertCrimsonMist,
    onErrorContainer = OnAlertCrimsonMist,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline
)

private val DarkColors = darkColorScheme(
    primary = DarkTealPrimary,
    onPrimary = DarkOnTealPrimary,
    primaryContainer = DarkTealContainer,
    onPrimaryContainer = DarkOnTealContainer,
    secondary = DarkSlateSecondary,
    onSecondary = Color(0xFF0A2535),
    secondaryContainer = DarkSlateContainer,
    onSecondaryContainer = DarkOnSlateContainer,
    tertiary = DarkAmberTertiary,
    onTertiary = Color(0xFF422100),
    tertiaryContainer = DarkAmberContainer,
    onTertiaryContainer = DarkOnAmberContainer,
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF5C1518),
    onErrorContainer = Color(0xFFFFDAD6),
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun DialysisGuideTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
