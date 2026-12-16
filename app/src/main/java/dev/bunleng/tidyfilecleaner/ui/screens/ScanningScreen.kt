package dev.bunleng.tidyfilecleaner.ui.screens

import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import dev.bunleng.tidyfilecleaner.R
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.bunleng.tidyfilecleaner.data.CategoryType
import dev.bunleng.tidyfilecleaner.data.ScanProgress
import dev.bunleng.tidyfilecleaner.data.ScanStage
import dev.bunleng.tidyfilecleaner.ui.components.OutlineButton
import dev.bunleng.tidyfilecleaner.ui.components.TidyIcons
import dev.bunleng.tidyfilecleaner.ui.components.TidyScreen
import dev.bunleng.tidyfilecleaner.ui.components.color
import dev.bunleng.tidyfilecleaner.ui.theme.tidy

@Composable
fun ScanningScreen(progress: ScanProgress, onStop: () -> Unit) {
    val animated by animateFloatAsState(progress.fraction, label = "scan progress")

    TidyScreen {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            // Ring shrinks on short / narrow screens.
            val ring: Dp = minOf(220.dp, maxWidth * 0.56f, maxHeight * 0.30f)
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                Column(Modifier.padding(start = 24.dp, end = 24.dp, top = 32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(stringResource(R.string.scan_title), style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                    Text(
                        stringResource(R.string.scan_subtitle),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
                Box(Modifier.padding(vertical = 20.dp)) {
                    ProgressRing(animated, progress.stage, Modifier.size(ring))
                }
                Column(
                    Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CategoryType.entries.forEach { type ->
                        ScanRow(type, count = progress.counts[type], done = type in progress.done)
                    }
                }
                Box(Modifier.padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 16.dp)) {
                    OutlineButton(stringResource(R.string.scan_stop), onStop)
                }
            }
        }
    }
}

@Composable
private fun ProgressRing(progress: Float, stage: ScanStage, modifier: Modifier) {
    val track = MaterialTheme.colorScheme.outlineVariant
    val arc = MaterialTheme.tidy.yellow
    Box(
        modifier.semantics { progressBarRangeInfo = ProgressBarRangeInfo(progress, 0f..1f) },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = size.minDimension * 0.1f
            val inset = stroke / 2
            val arcSize = Size(size.width - stroke, size.height - stroke)
            drawArc(track, 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(stroke))
            drawArc(arc, -90f, 360f * progress, false, Offset(inset, inset), arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("${(progress * 100).toInt()}%", style = MaterialTheme.typography.displayLarge)
            Text(stringResource(stage.labelRes), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun ScanRow(type: CategoryType, count: Int?, done: Boolean) {
    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
        Row(
            Modifier.heightIn(min = 60.dp).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(Modifier.size(14.dp).background(type.accent.color(), CircleShape))
            Text(stringResource(type.titleRes), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            if (count != null) {
                Text(pluralStringResource(type.unitRes, count, count), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold), maxLines = 1)
            }
            if (done) {
                Box(Modifier.size(28.dp).background(MaterialTheme.tidy.mint, CircleShape), contentAlignment = Alignment.Center) {
                    Icon(TidyIcons.Check, contentDescription = stringResource(R.string.scan_done_cd), tint = MaterialTheme.tidy.onAccent, modifier = Modifier.size(16.dp))
                }
            } else {
                CircularProgressIndicator(
                    modifier = Modifier.size(28.dp),
                    strokeWidth = 4.dp,
                    color = MaterialTheme.colorScheme.onBackground,
                    trackColor = MaterialTheme.colorScheme.outlineVariant,
                )
            }
        }
    }
}
