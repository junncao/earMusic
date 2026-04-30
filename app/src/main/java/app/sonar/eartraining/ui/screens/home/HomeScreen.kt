package app.sonar.eartraining.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.clickable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.sonar.eartraining.ui.components.GlassCard
import app.sonar.eartraining.ui.components.PlasmaButton
import app.sonar.eartraining.ui.nav.Routes
import app.sonar.eartraining.ui.theme.SonarColors
import app.sonar.eartraining.ui.theme.SonarGradients

private data class TrainingTile(
    val title: String,
    val subtitle: String,
    val route: String,
    val gradient: Brush,
    val tag: String? = null,
)

@Composable
fun HomeScreen(onTrainingClick: (route: String) -> Unit, onSettingsClick: () -> Unit) {
    val tiles = listOf(
        TrainingTile("旋律", "形状评分", Routes.MELODY, SonarGradients.Aurora, tag = "★ 招牌"),
        TrainingTile("音程", "12 种音程", Routes.INTERVAL, SonarGradients.Sonar),
        TrainingTile("和弦", "三/七 + 转位", Routes.CHORD, SonarGradients.Plasma),
        TrainingTile("单音", "绝对/相对", Routes.PITCH, SonarGradients.Cherry),
        TrainingTile("音阶", "17 种音阶", Routes.SCALE, Brush.linearGradient(listOf(SonarColors.Lemon, SonarColors.Sonar))),
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SonarColors.Ink)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(56.dp))
        Header(onSettingsClick = onSettingsClick)
        Spacer(Modifier.height(28.dp))
        DailyHeroCard(onClick = { onTrainingClick(Routes.MELODY) })
        Spacer(Modifier.height(28.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "训练模块",
                color = SonarColors.Pearl,
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.SemiBold),
            )
            Spacer(Modifier.weight(1f))
            Text(
                "5 个模块",
                color = SonarColors.Ash,
                style = MaterialTheme.typography.labelLarge,
            )
        }
        Spacer(Modifier.height(16.dp))

        // Custom grid (we keep it inside the parent scroll, so use chunked rows).
        tiles.chunked(2).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                row.forEach { tile ->
                    Box(modifier = Modifier.weight(1f)) {
                        TrainingCard(tile = tile, onClick = { onTrainingClick(tile.route) })
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
            Spacer(Modifier.height(14.dp))
        }
        Spacer(Modifier.height(28.dp))
        InsightsTeaser()
        Spacer(Modifier.height(40.dp))
    }
}

@Composable
private fun Header(onSettingsClick: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(SonarGradients.Plasma),
            contentAlignment = Alignment.Center,
        ) {
            Text("S", color = SonarColors.Pearl, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(
                "Sonar",
                color = SonarColors.Pearl,
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            )
            Text(
                "听不准没关系，先听对形状",
                color = SonarColors.Ash,
                style = MaterialTheme.typography.labelLarge,
            )
        }
        Spacer(Modifier.weight(1f))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(20.dp))
                .background(SonarColors.Slate)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                "🔥 7 天",
                color = SonarColors.Lemon,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
            )
        }
        Spacer(Modifier.width(12.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(20.dp))
                .background(SonarColors.Slate)
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .clickable(onClick = onSettingsClick),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                "⚙",
                color = SonarColors.Pearl,
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

@Composable
private fun DailyHeroCard(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(36.dp))
            .background(SonarGradients.Aurora)
            .clickable(onClick = onClick)
            .padding(24.dp)
    ) {
        Column {
            Text(
                "TODAY · DAILY",
                color = SonarColors.Pearl.copy(alpha = 0.8f),
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 2.sp),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "5 分钟，听 6 段旋律",
                color = SonarColors.Pearl,
                style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "今日重点：形状识别 + 中国五声音阶",
                color = SonarColors.Pearl.copy(alpha = 0.85f),
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.height(20.dp))
            PlasmaButton(
                text = "开始今日训练",
                onClick = onClick,
                gradient = Brush.horizontalGradient(
                    listOf(Color.Black.copy(alpha = 0.5f), Color.Black.copy(alpha = 0.3f))
                ),
            )
        }
    }
}

@Composable
private fun TrainingCard(tile: TrainingTile, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(RoundedCornerShape(28.dp))
            .background(tile.gradient)
            .clickable(onClick = onClick)
            .padding(18.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
            tile.tag?.let {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color.Black.copy(alpha = 0.4f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(it, color = SonarColors.Pearl, style = MaterialTheme.typography.labelSmall)
                }
            } ?: Spacer(Modifier.height(0.dp))
            Column {
                Text(
                    tile.title,
                    color = SonarColors.Pearl,
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    tile.subtitle,
                    color = SonarColors.Pearl.copy(alpha = 0.8f),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@Composable
private fun InsightsTeaser() {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 28.dp,
        contentPadding = 22.dp,
    ) {
        Column {
            Text(
                "本周诊断",
                color = SonarColors.Pearl,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "你的「形状」识别能力比上周提高了 12% —\n但「大七度」仍然是你最难的音程。",
                color = SonarColors.Ash,
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill("形状 +12%", SonarColors.Sonar)
                Pill("M7 弱项", SonarColors.Cherry)
                Pill("连击 7 天", SonarColors.Lemon)
            }
        }
    }
}

@Composable
private fun Pill(label: String, accent: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(accent.copy(alpha = 0.15f))
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(label, color = accent, style = MaterialTheme.typography.labelLarge)
    }
}

