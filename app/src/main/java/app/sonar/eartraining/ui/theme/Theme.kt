package app.sonar.eartraining.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val SonarDarkColorScheme = darkColorScheme(
    primary = SonarColors.Plasma,
    onPrimary = SonarColors.Pearl,
    primaryContainer = SonarColors.PlasmaDeep,
    onPrimaryContainer = SonarColors.Pearl,
    secondary = SonarColors.Sonar,
    onSecondary = SonarColors.Ink,
    tertiary = SonarColors.Cherry,
    onTertiary = SonarColors.Pearl,
    background = SonarColors.Ink,
    onBackground = SonarColors.Pearl,
    surface = SonarColors.Slate,
    onSurface = SonarColors.Pearl,
    surfaceVariant = SonarColors.Mist,
    onSurfaceVariant = SonarColors.Ash,
    outline = SonarColors.Mist,
    error = SonarColors.Error,
)

@Composable
fun SonarTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SonarDarkColorScheme,
        typography = SonarTypography,
        shapes = SonarShapes,
        content = content
    )
}
