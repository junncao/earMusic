package app.sonar.eartraining.ui.nav

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import app.sonar.eartraining.ui.screens.home.HomeScreen
import app.sonar.eartraining.ui.screens.interval.IntervalTrainingScreen
import app.sonar.eartraining.ui.screens.melody.MelodyTrainingScreen
import app.sonar.eartraining.ui.screens.settings.SettingsScreen

object Routes {
    const val HOME = "home"
    const val INTERVAL = "train/interval"
    const val MELODY = "train/melody"
    const val PITCH = "train/pitch"
    const val CHORD = "train/chord"
    const val SCALE = "train/scale"
    const val SETTINGS = "settings"
}

@Composable
fun SonarNavGraph() {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = Routes.HOME) {
        composable(Routes.HOME) {
            HomeScreen(
                onTrainingClick = { route -> navController.navigate(route) },
                onSettingsClick = { navController.navigate(Routes.SETTINGS) },
            )
        }
        composable(Routes.INTERVAL) {
            IntervalTrainingScreen(onBack = { navController.popBackStack() })
        }
        composable(Routes.MELODY) {
            MelodyTrainingScreen(onBack = { navController.popBackStack() })
        }
        composable(Routes.PITCH) {
            // Placeholder for now.
            IntervalTrainingScreen(onBack = { navController.popBackStack() })
        }
        composable(Routes.CHORD) {
            IntervalTrainingScreen(onBack = { navController.popBackStack() })
        }
        composable(Routes.SCALE) {
            IntervalTrainingScreen(onBack = { navController.popBackStack() })
        }
        composable(Routes.SETTINGS) {
            SettingsScreen(onBackClick = { navController.popBackStack() })
        }
    }
}
