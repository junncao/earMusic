package app.sonar.eartraining.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * Acoustic Mesh palette — see DESIGN_SPEC.md for usage rules.
 * The full system is intentionally hand-tuned and not driven by Material dynamic color.
 */
object SonarColors {
    // Primary — Electric purple
    val Plasma = Color(0xFF7C5BFF)
    val PlasmaSoft = Color(0xFFA68DFF)
    val PlasmaDeep = Color(0xFF4A2DC9)

    // Secondary — Sonar cyan (used for the "Shape" axis)
    val Sonar = Color(0xFF00E5C7)
    val SonarSoft = Color(0xFF6FFFE3)

    // Accent — Cherry pink (used for "Pitch" axis and celebrations)
    val Cherry = Color(0xFFFF4D8D)
    val CherrySoft = Color(0xFFFF8AB1)

    // Tertiary — Lemon (Interval axis, optional)
    val Lemon = Color(0xFFFFD93D)

    // Neutrals
    val Ink = Color(0xFF0A0A0F)
    val Slate = Color(0xFF14141C)
    val Mist = Color(0xFF2A2A38)
    val Ash = Color(0xFF6B6B7B)
    val Pearl = Color(0xFFE8E8F0)

    // Semantic
    val Success = Color(0xFF34D399)
    val Warning = Color(0xFFFBBF24)
    val Error = Color(0xFFF87171)
}

object SonarGradients {
    val Plasma = Brush.linearGradient(listOf(SonarColors.Plasma, SonarColors.Cherry))
    val Sonar = Brush.linearGradient(listOf(SonarColors.Sonar, SonarColors.Plasma))
    val Cherry = Brush.linearGradient(listOf(SonarColors.Cherry, SonarColors.PlasmaSoft))
    val Night = Brush.verticalGradient(listOf(SonarColors.Slate, SonarColors.Ink))
    val Aurora = Brush.linearGradient(
        listOf(SonarColors.Sonar, SonarColors.Plasma, SonarColors.Cherry)
    )
}
