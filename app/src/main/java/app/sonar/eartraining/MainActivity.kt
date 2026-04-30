package app.sonar.eartraining

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.sonar.eartraining.ui.nav.SonarNavGraph
import app.sonar.eartraining.ui.theme.SonarColors
import app.sonar.eartraining.ui.theme.SonarTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { App() }
    }
}

@Composable
private fun App() {
    SonarTheme {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .background(SonarColors.Ink),
            color = SonarColors.Ink
        ) {
            SonarNavGraph()
        }
    }
}
