package app.sonar.eartraining.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.sonar.eartraining.audio.InstrumentManager
import app.sonar.eartraining.audio.InstrumentType

/**
 * Settings screen for instrument type selection.
 */
@Composable
fun SettingsScreen(
    onBackClick: () -> Unit,
) {
    val instrumentType by InstrumentManager.currentType.collectAsState()

    SettingsContent(
        selectedType = instrumentType,
        onTypeSelected = { type ->
            InstrumentManager.setInstrumentType(type)
        },
        onBackClick = onBackClick,
    )
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun SettingsContent(
    selectedType: InstrumentType,
    onTypeSelected: (InstrumentType) -> Unit,
    onBackClick: () -> Unit,
) {
    val scrollState = rememberScrollState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("设置") },
                navigationIcon = { TextButton(onClick = onBackClick) { Text("←") } },
            )
        },
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(scrollState),
        ) {
            InstrumentType.entries.forEach { type ->
                InstrumentCard(
                    type = type,
                    isSelected = type == selectedType,
                    onClick = { onTypeSelected(type) },
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            Spacer(modifier = Modifier.weight(1f))

            Text(
                text = "提示：更改音色后需要重启应用才能生效",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(16.dp),
            )
        }
    }
}

@Composable
private fun InstrumentCard(
    type: InstrumentType,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected)
                MaterialTheme.colorScheme.primaryContainer
            else
                MaterialTheme.colorScheme.surface,
        ),
        shape = RoundedCornerShape(12.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RadioButton(
                selected = isSelected,
                onClick = onClick,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = type.displayName,
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = type.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private val InstrumentType.displayName: String
    get() = when (this) {
        InstrumentType.PIANO -> "钢琴 (标准)"
        InstrumentType.SOFT -> "钢琴 (柔和)"
        InstrumentType.BRIGHT -> "钢琴 (明亮)"
        InstrumentType.ORGAN -> "风琴"
        InstrumentType.SINE -> "正弦波 (纯音)"
    }

private val InstrumentType.description: String
    get() = when (this) {
        InstrumentType.PIANO -> "标准钢琴音色，适合大多数场景"
        InstrumentType.SOFT -> "柔和的钢琴音色，适合长时间练习"
        InstrumentType.BRIGHT -> "明亮的钢琴音色，谐波更丰富"
        InstrumentType.ORGAN -> "类似风琴的持续音色，无锤击瞬态"
        InstrumentType.SINE -> "纯正弦波��纯净无谐波"
    }
