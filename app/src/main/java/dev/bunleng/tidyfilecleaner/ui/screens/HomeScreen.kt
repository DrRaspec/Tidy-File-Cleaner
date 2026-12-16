package dev.bunleng.tidyfilecleaner.ui.screens

import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import dev.bunleng.tidyfilecleaner.R
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.bunleng.tidyfilecleaner.data.CategoryType
import dev.bunleng.tidyfilecleaner.data.StorageInfo
import dev.bunleng.tidyfilecleaner.data.formatBytes
import dev.bunleng.tidyfilecleaner.ui.components.BottomNav
import dev.bunleng.tidyfilecleaner.ui.components.SizeBadge
import dev.bunleng.tidyfilecleaner.ui.components.Tab
import dev.bunleng.tidyfilecleaner.ui.components.StorageBar
import dev.bunleng.tidyfilecleaner.ui.components.TidyIcons
import dev.bunleng.tidyfilecleaner.ui.components.TidyScreen
import dev.bunleng.tidyfilecleaner.ui.components.color
import dev.bunleng.tidyfilecleaner.ui.theme.tidy

/** [count] is null until a scan has run. */
data class CategorySummary(val type: CategoryType, val count: Int?, val size: String)

/** Photos, videos, other files and apps/system, as fractions of total storage. */
data class StorageBreakdown(val photos: Float, val videos: Float, val files: Float, val system: Float)

@Composable
fun HomeScreen(
    categories: List<CategorySummary>,
    storage: StorageInfo,
    breakdown: StorageBreakdown,
    freeable: String?,
    onOpenCategory: (CategoryType) -> Unit,
    onScan: () -> Unit,
    onOpenTrash: () -> Unit,
    onSelectTab: (Tab) -> Unit,
) {
    TidyScreen {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 20.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.home_title), style = MaterialTheme.typography.headlineLarge)
                    Text(if (freeable != null) pluralStringResource(R.plurals.home_ways, categories.size, categories.size) else stringResource(R.string.home_scan_hint), style = MaterialTheme.typography.titleSmall.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Normal), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surface, shadowElevation = 1.dp) {
                    IconButton(onClick = onOpenTrash, modifier = Modifier.size(48.dp)) {
                        Icon(TidyIcons.Trash, contentDescription = stringResource(R.string.home_open_trash), modifier = Modifier.size(22.dp))
                    }
                }
            }
            // Adaptive columns: 2 on phones, 3 on wide screens (same rule as the mockup's auto-fit grid).
            LazyVerticalGrid(
                columns = GridCells.Adaptive(128.dp),
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 104.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    StorageCard(
                        storage = storage,
                        breakdown = breakdown,
                        freeable = freeable,
                        onAction = { if (freeable != null) onOpenCategory(CategoryType.Duplicates) else onScan() },
                    )
                }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Text(stringResource(R.string.home_what_to_clean), style = MaterialTheme.typography.titleMedium)
                }
                itemsIndexed(categories) { index, category ->
                    CategoryCard(category, Modifier.padding(top = if (index % 2 == 1) 20.dp else 0.dp), onClick = { if (freeable != null) onOpenCategory(category.type) else onScan() })
                }
            }
        }
        BottomNav(Tab.Clean, onSelectTab, Modifier.align(Alignment.BottomCenter).padding(bottom = 20.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StorageCard(storage: StorageInfo, breakdown: StorageBreakdown, freeable: String?, onAction: () -> Unit) {
    val muted = MaterialTheme.colorScheme.inverseOnSurface.copy(alpha = 0.75f)
    val t = MaterialTheme.tidy
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.inverseSurface,
        contentColor = MaterialTheme.colorScheme.inverseOnSurface,
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stringResource(R.string.home_phone_storage), style = MaterialTheme.typography.bodyMedium, color = muted)
                Text(stringResource(R.string.home_storage_used, formatBytes(storage.usedBytes), formatBytes(storage.totalBytes)), style = MaterialTheme.typography.bodyMedium, color = muted)
            }
            StorageBar(
                segments = listOf(breakdown.photos to t.blue, breakdown.videos to t.coral, breakdown.files to t.yellow, breakdown.system to t.lilac),
                trackColor = Color.White.copy(alpha = 0.18f),
            )
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                itemVerticalAlignment = Alignment.Bottom,
            ) {
                Column {
                    Text(freeable ?: stringResource(R.string.home_not_scanned), style = MaterialTheme.typography.displayMedium, color = t.yellow)
                    Text(if (freeable != null) stringResource(R.string.home_freeable) else stringResource(R.string.home_yet), style = MaterialTheme.typography.bodyMedium, color = muted)
                }
                Button(
                    onClick = onAction,
                    modifier = Modifier.heightIn(min = 48.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = t.yellow, contentColor = t.onAccent),
                ) { Text(if (freeable != null) stringResource(R.string.home_review) else stringResource(R.string.home_scan), style = MaterialTheme.typography.labelLarge.copy(fontSize = MaterialTheme.typography.bodyLarge.fontSize)) }
            }
        }
    }
}

@Composable
private fun CategoryCard(category: CategorySummary, modifier: Modifier, onClick: () -> Unit) {
    val accent = category.type.accent.color()
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val tabWidth = minOf(70.dp, maxWidth * 0.46f)
        // Two paper "tabs" peeking out behind the card.
        Box(
            Modifier.offset(x = maxWidth * 0.12f, y = (-12).dp).width(tabWidth).height(44.dp)
                .rotate(-6f).background(accent.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
        )
        Box(
            Modifier.offset(x = maxWidth * 0.46f, y = (-8).dp).width(tabWidth).height(44.dp)
                .rotate(5f).background(accent.copy(alpha = 0.7f), RoundedCornerShape(12.dp)),
        )
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(26.dp),
            color = accent,
            contentColor = MaterialTheme.tidy.onAccent,
            modifier = Modifier.fillMaxWidth().heightIn(min = 112.dp),
        ) {
            Box(Modifier.padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 12.dp)) {
                SizeBadge(category.size, Modifier.align(Alignment.TopEnd))
                Column(Modifier.align(Alignment.BottomStart).padding(top = 40.dp)) {
                    Text(stringResource(category.type.titleRes), style = MaterialTheme.typography.titleMedium, overflow = TextOverflow.Ellipsis, maxLines = 2)
                    Text(
                        when {
                            category.count == null -> stringResource(R.string.cat_not_scanned)
                            category.count == 0 -> stringResource(R.string.cat_nothing_found)
                            else -> pluralStringResource(category.type.unitRes, category.count, category.count)
                        },
                        style = MaterialTheme.typography.bodySmall, maxLines = 2)
                }
            }
        }
    }
}
