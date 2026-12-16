package dev.bunleng.tidyfilecleaner.ui.screens

import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import dev.bunleng.tidyfilecleaner.R
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.bunleng.tidyfilecleaner.data.TrashEntry
import dev.bunleng.tidyfilecleaner.data.formatBytes
import dev.bunleng.tidyfilecleaner.ui.components.DangerButton
import dev.bunleng.tidyfilecleaner.ui.components.FileRow
import dev.bunleng.tidyfilecleaner.ui.components.PrimaryButton
import dev.bunleng.tidyfilecleaner.ui.components.ScreenHeader
import dev.bunleng.tidyfilecleaner.ui.components.TidyIcons
import dev.bunleng.tidyfilecleaner.ui.components.TidyScreen
import dev.bunleng.tidyfilecleaner.ui.components.sliceShape
import dev.bunleng.tidyfilecleaner.ui.theme.tidy

@Composable
fun TrashScreen(
    items: List<TrashEntry>,
    now: Long,
    onBack: () -> Unit,
    onRestore: (String) -> Unit,
    onRestoreAll: () -> Unit,
    onEmpty: () -> Unit,
) {
    var confirmEmpty by rememberSaveable { mutableStateOf(false) }

    TidyScreen {
        Column(Modifier.fillMaxSize()) {
            ScreenHeader(stringResource(R.string.trash_title), onBack)
            LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 12.dp)) {
                item(key = "banner") {
                    Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.tidy.yellow, contentColor = MaterialTheme.tidy.onAccent, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                        Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(TidyIcons.Info, contentDescription = null, modifier = Modifier.size(22.dp))
                            Text(stringResource(R.string.trash_banner), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                if (items.isEmpty()) {
                    item(key = "empty") {
                        Column(Modifier.fillMaxWidth().padding(vertical = 48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(stringResource(R.string.trash_empty_title), style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
                            Text(
                                stringResource(R.string.trash_empty_body),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(top = 8.dp),
                            )
                        }
                    }
                } else {
                    item(key = "summary") {
                        Row(Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(pluralStringResource(R.plurals.unit_items, items.size, items.size), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Normal), color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(formatBytes(items.sumOf { it.sizeBytes }), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold))
                        }
                    }
                    itemsIndexed(items, key = { _, e -> e.id }) { index, entry ->
                        Surface(
                            shape = sliceShape(first = index == 0, last = index == items.lastIndex),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column {
                                if (index > 0) HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                                FileRow(kind = entry.kind, name = entry.name, detail = pluralStringResource(R.plurals.trash_days_left, entry.daysLeft(now), entry.folder, entry.daysLeft(now)), minHeight = 72.dp) {
                                    IconButton(onClick = { onRestore(entry.id) }, modifier = Modifier.size(48.dp)) {
                                        Icon(TidyIcons.Restore, contentDescription = stringResource(R.string.trash_restore_cd, entry.name), modifier = Modifier.size(22.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PrimaryButton(stringResource(R.string.trash_restore_all), onRestoreAll, enabled = items.isNotEmpty())
                if (items.isNotEmpty()) DangerButton(stringResource(R.string.trash_empty_action), onClick = { confirmEmpty = true })
            }
        }
    }

    if (confirmEmpty) {
        AlertDialog(
            onDismissRequest = { confirmEmpty = false },
            title = { Text(pluralStringResource(R.plurals.trash_dialog_title, items.size, items.size)) },
            text = { Text(stringResource(R.string.trash_dialog_body, formatBytes(items.sumOf { it.sizeBytes }))) },
            confirmButton = {
                TextButton(onClick = { confirmEmpty = false; onEmpty() }) { Text(stringResource(R.string.common_delete), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmEmpty = false }) { Text(stringResource(R.string.common_cancel)) } },
        )
    }
}
