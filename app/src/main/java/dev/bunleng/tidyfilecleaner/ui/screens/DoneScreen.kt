package dev.bunleng.tidyfilecleaner.ui.screens

import androidx.compose.ui.res.stringResource
import dev.bunleng.tidyfilecleaner.R
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import dev.bunleng.tidyfilecleaner.data.StorageInfo
import dev.bunleng.tidyfilecleaner.data.formatBytes
import dev.bunleng.tidyfilecleaner.ui.components.DoneIllustration
import dev.bunleng.tidyfilecleaner.ui.components.PrimaryButton
import dev.bunleng.tidyfilecleaner.ui.components.QuietButton
import dev.bunleng.tidyfilecleaner.ui.components.StorageBar
import dev.bunleng.tidyfilecleaner.ui.components.TidyIcons
import dev.bunleng.tidyfilecleaner.ui.components.TidyScreen
import dev.bunleng.tidyfilecleaner.ui.theme.tidy

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DoneScreen(
    movedBytes: Long,
    storage: StorageInfo,
    trashBytes: Long,
    next: CategorySummary?,
    onDone: () -> Unit,
    onUndo: () -> Unit,
    onNext: () -> Unit,
) {
    val t = MaterialTheme.tidy
    val total = storage.totalBytes.coerceAtLeast(1).toFloat()
    val afterEmpty = (storage.usedBytes - trashBytes).coerceAtLeast(0)

    TidyScreen {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val showHero = maxHeight >= 420.dp
            val heroHeight = (maxHeight * 0.27f).coerceIn(120.dp, 230.dp)
            Column(Modifier.fillMaxSize()) {
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
                    if (showHero) {
                        Box(Modifier.padding(top = 24.dp, start = 16.dp, end = 16.dp).height(heroHeight)) {
                            DoneIllustration(Modifier.fillMaxHeight())
                        }
                    }
                    Text(formatBytes(movedBytes), style = MaterialTheme.typography.displayLarge, modifier = Modifier.padding(top = 8.dp), textAlign = TextAlign.Center)
                    Text(stringResource(R.string.done_moved), style = MaterialTheme.typography.titleMedium.copy(fontSize = MaterialTheme.typography.bodyLarge.fontSize * 1.25f, fontWeight = FontWeight.SemiBold))

                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 24.dp),
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(stringResource(R.string.done_storage_used), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    buildAnnotatedString {
                                        withStyle(SpanStyle(fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface)) { append(formatBytes(storage.usedBytes)) }
                                        append(stringResource(R.string.done_of_total, formatBytes(storage.totalBytes)))
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            StorageBar(
                                segments = listOf(afterEmpty / total to t.blue, trashBytes / total to t.coral),
                                trackColor = MaterialTheme.colorScheme.outlineVariant,
                            )
                            Text(
                                stringResource(R.string.done_waiting, formatBytes(trashBytes)),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (next != null) Surface(
                        onClick = onNext,
                        shape = MaterialTheme.shapes.medium,
                        color = t.blue,
                        contentColor = t.onAccent,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    ) {
                        Row(
                            Modifier.heightIn(min = 72.dp).padding(start = 12.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(Modifier.size(48.dp).background(androidx.compose.ui.graphics.Color.White, RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
                                Icon(TidyIcons.Photo, contentDescription = null, modifier = Modifier.size(24.dp))
                            }
                            Column(Modifier.weight(1f)) {
                                Text(stringResource(R.string.done_next_up), style = MaterialTheme.typography.bodySmall)
                                Text(stringResource(R.string.done_next_value, next?.type?.let { stringResource(it.titleRes) }.orEmpty(), next?.size.orEmpty()), style = MaterialTheme.typography.titleMedium.copy(fontSize = MaterialTheme.typography.bodyLarge.fontSize))
                            }
                            Icon(TidyIcons.Chevron, contentDescription = null, modifier = Modifier.padding(end = 8.dp).size(22.dp))
                        }
                    }
                }
                Column(Modifier.padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 16.dp)) {
                    PrimaryButton(stringResource(R.string.done_done), onDone)
                    QuietButton(stringResource(R.string.done_undo), onUndo)
                }
            }
        }
    }
}
