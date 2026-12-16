package dev.bunleng.tidyfilecleaner.ui.screens

import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import dev.bunleng.tidyfilecleaner.R
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.bunleng.tidyfilecleaner.data.CategoryType
import dev.bunleng.tidyfilecleaner.data.FileItem
import dev.bunleng.tidyfilecleaner.data.ReviewGroup
import dev.bunleng.tidyfilecleaner.data.formatBytes
import dev.bunleng.tidyfilecleaner.ui.components.ConfirmTrashSheet
import dev.bunleng.tidyfilecleaner.ui.components.FilePreviewSheet
import dev.bunleng.tidyfilecleaner.ui.components.FileRow
import dev.bunleng.tidyfilecleaner.ui.components.PrimaryButton
import dev.bunleng.tidyfilecleaner.ui.components.QuietButton
import dev.bunleng.tidyfilecleaner.ui.components.ScreenHeader
import dev.bunleng.tidyfilecleaner.ui.components.TidyIcons
import dev.bunleng.tidyfilecleaner.ui.components.TidyScreen
import dev.bunleng.tidyfilecleaner.ui.components.sliceShape
import dev.bunleng.tidyfilecleaner.ui.theme.tidy
import kotlinx.coroutines.launch

/** One lazy list line. Big result sets stay smooth because every file is its own item. */
private sealed interface Line {
    val key: String

    data class Heading(override val key: String, val name: String, val count: Int, val similar: Boolean) : Line
    data class Item(override val key: String, val file: FileItem, val keeper: Boolean, val first: Boolean, val last: Boolean) : Line
    data class Gap(override val key: String) : Line
}

private fun buildLines(type: CategoryType, groups: List<ReviewGroup>): List<Line> = buildList {
    groups.forEachIndexed { gi, g ->
        if (g.hasKeeper) add(Line.Heading("h-${g.id}-$gi", g.files.first().name, g.files.size, similar = type != CategoryType.Duplicates))
        g.files.forEachIndexed { i, f ->
            add(Line.Item("f-${f.path}", f, keeper = g.hasKeeper && i == 0, first = !g.hasKeeper && i == 0, last = i == g.files.lastIndex))
        }
        if (gi != groups.lastIndex) add(Line.Gap("g-${g.id}-$gi"))
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ReviewScreen(
    type: CategoryType,
    groups: List<ReviewGroup>,
    selected: Set<String>,
    busy: Boolean,
    onToggle: (String) -> Unit,
    onSmartSelect: () -> Unit,
    onSelectNone: () -> Unit,
    onMoveToTrash: () -> Unit,
    onBack: () -> Unit,
) {
    var showConfirm by rememberSaveable { mutableStateOf(false) }
    var previewPath by rememberSaveable { mutableStateOf<String?>(null) }
    val lines = remember(type, groups) { buildLines(type, groups) }
    val totalFiles = remember(groups) { groups.sumOf { it.files.size } }
    val reclaimable = remember(groups) { groups.sumOf { g -> g.removable.sumOf { it.sizeBytes } } }
    val picked = remember(groups, selected) {
        val files = groups.flatMap { it.removable }.filter { it.path in selected }
        files.size to files.sumOf { it.sizeBytes }
    }
    val (selectedCount, selectedBytes) = picked

    TidyScreen {
        Column(Modifier.fillMaxSize()) {
            ScreenHeader(stringResource(type.titleRes), onBack)
            if (groups.isEmpty()) {
                EmptyState(type, onBack, Modifier.weight(1f))
            } else {
                LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 12.dp)) {
                    item(key = "summary") {
                        Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                if (type.grouped) pluralStringResource(R.plurals.review_summary_groups, groups.size, totalFiles, groups.size) else pluralStringResource(R.plurals.unit_files, totalFiles, totalFiles),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Normal),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                            Text(formatBytes(reclaimable), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold))
                        }
                    }
                    item(key = "toolbar") {
                        FlowRow(Modifier.padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = onSmartSelect,
                                modifier = Modifier.heightIn(min = 48.dp),
                                shape = CircleShape,
                                border = BorderStroke(2.dp, MaterialTheme.colorScheme.onBackground),
                                colors = ButtonDefaults.outlinedButtonColors(containerColor = MaterialTheme.tidy.yellow, contentColor = MaterialTheme.tidy.onAccent),
                            ) {
                                Icon(TidyIcons.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (type.grouped) stringResource(R.string.review_smart_select) else stringResource(R.string.review_select_all), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold))
                            }
                            OutlinedButton(
                                onClick = onSelectNone,
                                modifier = Modifier.heightIn(min = 48.dp),
                                shape = CircleShape,
                                border = BorderStroke(2.dp, MaterialTheme.colorScheme.outline),
                                colors = ButtonDefaults.outlinedButtonColors(containerColor = MaterialTheme.colorScheme.surface, contentColor = MaterialTheme.colorScheme.onSurface),
                            ) { Text(stringResource(R.string.review_select_none), style = MaterialTheme.typography.titleSmall) }
                        }
                    }
                    items(lines, key = { it.key }) { line ->
                        when (line) {
                            is Line.Gap -> Spacer(Modifier.height(12.dp))
                            is Line.Heading -> Surface(
                                shape = sliceShape(first = true, last = false),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    if (line.similar) pluralStringResource(R.plurals.heading_similar, line.count, line.count)
                                    else pluralStringResource(R.plurals.heading_copies, line.count, line.name.uppercase(), line.count),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp),
                                )
                            }
                            is Line.Item -> FileLine(line, checked = line.file.path in selected, onToggle = { onToggle(line.file.path) }, onOpen = { previewPath = line.file.path })
                        }
                    }
                }
                BottomBar(
                    count = selectedCount,
                    bytes = selectedBytes,
                    keepsOne = type.grouped,
                    busy = busy,
                    onClick = { showConfirm = true },
                )
            }
        }
    }

    previewPath?.let { path ->
        val item = lines.firstOrNull { it is Line.Item && it.file.path == path } as Line.Item?
        if (item == null) previewPath = null else FilePreviewSheet(
            file = item.file,
            checked = if (item.keeper) null else path in selected,
            onToggle = { onToggle(path) },
            onDismiss = { previewPath = null },
        )
    }

    if (showConfirm) {
        ConfirmTrashSheet(
            count = selectedCount,
            bytes = selectedBytes,
            keepsOne = type.grouped,
            onConfirm = onMoveToTrash,
            onDismiss = { showConfirm = false },
        )
    }
}

@Composable
private fun FileLine(line: Line.Item, checked: Boolean, onToggle: () -> Unit, onOpen: () -> Unit) {
    Surface(
        shape = sliceShape(first = line.first, last = line.last),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth(),
    ) {
        val rowModifier = Modifier.clickable(onClickLabel = stringResource(R.string.preview_tap_hint), role = Role.Button, onClick = onOpen)
        Column(Modifier.padding(bottom = if (line.last) 6.dp else 0.dp, top = if (line.first) 6.dp else 0.dp)) {
            FileRow(modifier = rowModifier, kind = line.file.kind, name = line.file.name, detail = line.file.detail, minHeight = 72.dp, path = line.file.path) {
                if (line.keeper) {
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(end = 8.dp)) {
                        Text(
                            stringResource(R.string.review_keep),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                } else {
                    Checkbox(
                        checked = checked,
                        onCheckedChange = { onToggle() },
                        colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary, checkmarkColor = MaterialTheme.colorScheme.onPrimary),
                    )
                }
            }
        }
    }
}

@Composable
private fun BottomBar(count: Int, bytes: Long, keepsOne: Boolean, busy: Boolean, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 8.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PrimaryButton(
                text = when {
                    busy -> stringResource(R.string.review_moving)
                    count > 0 -> pluralStringResource(R.plurals.review_move, count, count)
                    else -> stringResource(R.string.review_select_prompt)
                },
                onClick = onClick,
                icon = TidyIcons.Trash,
                enabled = count > 0 && !busy,
            )
            Text(
                if (keepsOne) stringResource(R.string.review_bar_keeps, formatBytes(bytes)) else stringResource(R.string.review_bar_restore, formatBytes(bytes)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun EmptyState(type: CategoryType, onBack: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(stringResource(R.string.review_empty_title), style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
        Text(
            stringResource(R.string.review_empty_body, stringResource(type.titleRes).lowercase()),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp, bottom = 24.dp),
        )
        PrimaryButton(stringResource(R.string.review_back_home), onBack)
    }
}
