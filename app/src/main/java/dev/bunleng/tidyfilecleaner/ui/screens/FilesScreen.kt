package dev.bunleng.tidyfilecleaner.ui.screens

import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import dev.bunleng.tidyfilecleaner.R
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.bunleng.tidyfilecleaner.data.BrowserSort
import dev.bunleng.tidyfilecleaner.data.BrowserState
import dev.bunleng.tidyfilecleaner.data.detail
import dev.bunleng.tidyfilecleaner.data.toFileItem
import dev.bunleng.tidyfilecleaner.data.formatBytes
import dev.bunleng.tidyfilecleaner.ui.components.ConfirmTrashSheet
import dev.bunleng.tidyfilecleaner.ui.components.FilePreviewSheet
import dev.bunleng.tidyfilecleaner.ui.components.FileRow
import dev.bunleng.tidyfilecleaner.ui.components.PrimaryButton
import dev.bunleng.tidyfilecleaner.ui.components.TidyIcons
import dev.bunleng.tidyfilecleaner.ui.components.TidyScreen
import dev.bunleng.tidyfilecleaner.ui.components.sliceShape
import dev.bunleng.tidyfilecleaner.ui.theme.tidy
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FilesScreen(
    state: BrowserState,
    rootPath: String,
    busy: Boolean,
    onOpenFolder: (String) -> Unit,
    onUp: () -> Unit,
    onToggle: (String) -> Unit,
    onSort: (BrowserSort) -> Unit,
    onMoveToTrash: () -> Unit,
    onGrantAccess: () -> Unit,
    onOpenSystemFiles: () -> Unit = {},
) {
    var showConfirm by rememberSaveable { mutableStateOf(false) }
    var previewPath by rememberSaveable { mutableStateOf<String?>(null) }
    val atRoot = state.path == rootPath
    val picked = remember(state.entries, state.selected) {
        val files = state.entries.filter { it.path in state.selected }
        files.size to files.sumOf { it.sizeBytes }
    }
    val hasFolders = remember(state.entries, state.selected) { state.entries.any { it.isDir && it.path in state.selected } }

    TidyScreen {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().padding(start = if (atRoot) 16.dp else 8.dp, end = 16.dp, top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (!atRoot) {
                    androidx.compose.material3.IconButton(onClick = onUp, modifier = Modifier.size(48.dp)) {
                        Icon(TidyIcons.Back, contentDescription = stringResource(R.string.files_up_cd))
                    }
                }
                Column(Modifier.padding(start = if (atRoot) 0.dp else 4.dp, top = if (atRoot) 12.dp else 0.dp)) {
                    Text(
                        if (atRoot || state.path.isEmpty()) stringResource(R.string.files_title) else File(state.path).name,
                        style = if (atRoot) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!atRoot && state.path.isNotEmpty()) {
                        Text(
                            state.path.removePrefix(rootPath).ifEmpty { "/" },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            when {
                state.restricted -> Column(
                    Modifier.weight(1f).fillMaxWidth().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(stringResource(R.string.files_restricted_title), style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                    Text(
                        stringResource(R.string.files_restricted_body),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 8.dp, bottom = 24.dp),
                    )
                    PrimaryButton(stringResource(R.string.files_open_system), onOpenSystemFiles)
                }

                state.denied -> Column(
                    Modifier.weight(1f).fillMaxWidth().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(stringResource(R.string.files_denied_title), style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                    Text(
                        stringResource(R.string.files_denied_body),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 8.dp, bottom = 24.dp),
                    )
                    PrimaryButton(stringResource(R.string.common_allow_access), onGrantAccess)
                }

                else -> {
                    FlowRow(
                        Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        BrowserSort.entries.forEach { sort ->
                            FilterChip(
                                selected = state.sort == sort,
                                onClick = { onSort(sort) },
                                label = { Text(stringResource(sort.labelRes)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.tidy.yellow,
                                    selectedLabelColor = MaterialTheme.tidy.onAccent,
                                ),
                            )
                        }
                    }
                    if (state.loading && state.entries.isEmpty()) {
                        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                    } else if (state.entries.isEmpty()) {
                        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Text(stringResource(R.string.files_empty), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    } else {
                        LazyColumn(
                            Modifier.weight(1f),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
                        ) {
                            itemsIndexed(state.entries, key = { _, e -> e.path }) { index, entry ->
                                val checked = entry.path in state.selected
                                Surface(
                                    shape = sliceShape(first = index == 0, last = index == state.entries.lastIndex),
                                    color = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    val rowModifier = if (entry.isDir) {
                                        Modifier.clickable(role = Role.Button) { onOpenFolder(entry.path) }
                                    } else {
                                        Modifier.clickable(onClickLabel = stringResource(R.string.preview_tap_hint), role = Role.Button) { previewPath = entry.path }
                                    }
                                    FileRow(modifier = rowModifier, kind = entry.kind, name = entry.name, detail = entry.detail(), minHeight = 72.dp, path = entry.path) {
                                        if (entry.isDir) {
                                            // The top-level folders (Download, DCIM, Android...) stay protected.
                                            if (File(entry.path).parent != rootPath) {
                                                Checkbox(
                                                    checked = checked,
                                                    onCheckedChange = { onToggle(entry.path) },
                                                    colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary, checkmarkColor = MaterialTheme.colorScheme.onPrimary),
                                                )
                                            }
                                            Icon(TidyIcons.Chevron, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(end = 12.dp).size(22.dp))
                                        } else {
                                            Checkbox(
                                                checked = checked,
                                                onCheckedChange = { onToggle(entry.path) },
                                                colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary, checkmarkColor = MaterialTheme.colorScheme.onPrimary),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (picked.first > 0) {
            Surface(
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 8.dp,
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
            ) {
                Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PrimaryButton(
                        text = if (busy) stringResource(R.string.review_moving) else pluralStringResource(R.plurals.files_move, picked.first, picked.first),
                        onClick = { showConfirm = true },
                        icon = TidyIcons.Trash,
                        enabled = !busy,
                    )
                    Text(
                        if (hasFolders) stringResource(R.string.files_bar_folders) else stringResource(R.string.review_bar_restore, formatBytes(picked.second)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }

    previewPath?.let { path ->
        val entry = state.entries.firstOrNull { it.path == path && !it.isDir }
        if (entry == null) previewPath = null else FilePreviewSheet(
            file = entry.toFileItem(),
            checked = path in state.selected,
            onToggle = { onToggle(path) },
            onDismiss = { previewPath = null },
        )
    }

    if (showConfirm) {
        ConfirmTrashSheet(
            count = picked.first,
            bytes = picked.second,
            keepsOne = false,
            note = if (hasFolders) stringResource(R.string.confirm_folders_note) else null,
            onConfirm = onMoveToTrash,
            onDismiss = { showConfirm = false },
        )
    }
}
