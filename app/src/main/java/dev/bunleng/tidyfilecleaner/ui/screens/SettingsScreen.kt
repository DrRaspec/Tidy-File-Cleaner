package dev.bunleng.tidyfilecleaner.ui.screens

import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import dev.bunleng.tidyfilecleaner.R
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.bunleng.tidyfilecleaner.data.AppSettings
import dev.bunleng.tidyfilecleaner.data.formatBytes
import dev.bunleng.tidyfilecleaner.ui.components.TidyIcons
import dev.bunleng.tidyfilecleaner.ui.components.TidyScreen
import dev.bunleng.tidyfilecleaner.ui.theme.tidy

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    hasAccess: Boolean,
    trashCount: Int,
    trashBytes: Long,
    versionName: String,
    onChange: (AppSettings) -> Unit,
    onOpenTrash: () -> Unit,
    onManageAccess: () -> Unit,
) {
    TidyScreen {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.headlineLarge)

            Section(stringResource(R.string.settings_scanning)) {
                Choice(
                    title = stringResource(R.string.settings_large_files),
                    options = listOf(50, 100, 250, 500),
                    selected = settings.largeFileMb,
                    label = { stringResource(R.string.unit_mb, it) },
                    onSelect = { onChange(settings.copy(largeFileMb = it)) },
                )
                Choice(
                    title = stringResource(R.string.settings_old_downloads),
                    options = listOf(30, 90, 180),
                    selected = settings.oldDownloadDays,
                    label = { stringResource(R.string.unit_days, it) },
                    onSelect = { onChange(settings.copy(oldDownloadDays = it)) },
                )
                Choice(
                    title = stringResource(R.string.settings_photo_limit),
                    options = listOf(1000, 3000, 10000),
                    selected = settings.similarPhotoLimit,
                    label = { java.text.NumberFormat.getIntegerInstance().format(it) },
                    onSelect = { onChange(settings.copy(similarPhotoLimit = it)) },
                )
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 56.dp)
                        .toggleable(value = settings.scanOnLaunch, role = Role.Switch, onValueChange = { onChange(settings.copy(scanOnLaunch = it)) }),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.settings_scan_on_open), style = MaterialTheme.typography.titleSmall)
                        Text(stringResource(R.string.settings_scan_on_open_detail), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = settings.scanOnLaunch, onCheckedChange = null)
                }
                Text(
                    stringResource(R.string.settings_rescan_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Section(stringResource(R.string.settings_trash)) {
                LinkRow(
                    title = if (trashCount == 0) stringResource(R.string.trash_empty_title) else pluralStringResource(R.plurals.unit_items, trashCount, trashCount) + " · " + formatBytes(trashBytes),
                    detail = stringResource(R.string.settings_trash_detail),
                    onClick = onOpenTrash,
                )
            }

            Section(stringResource(R.string.settings_access)) {
                LinkRow(
                    title = stringResource(if (hasAccess) R.string.settings_access_on else R.string.settings_access_off),
                    detail = stringResource(if (hasAccess) R.string.settings_access_on_detail else R.string.settings_access_off_detail),
                    onClick = onManageAccess,
                )
            }

            Section(stringResource(R.string.settings_privacy)) {
                InfoRow(stringResource(R.string.settings_privacy_offline), stringResource(R.string.settings_privacy_offline_detail))
                InfoRow(stringResource(R.string.settings_privacy_access), stringResource(R.string.settings_privacy_access_detail))
                InfoRow(stringResource(R.string.settings_privacy_safe), stringResource(R.string.settings_privacy_safe_detail))
                val context = androidx.compose.ui.platform.LocalContext.current
                val open = { url: String ->
                    runCatching {
                        context.startActivity(
                            android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url))
                                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
                        )
                    }
                    Unit
                }
                LinkRow(
                    title = stringResource(R.string.settings_policy),
                    detail = stringResource(R.string.settings_policy_detail),
                    onClick = { open("https://tidy-file-cleaner-privacy-policy.bunleng.dev/privacy") },
                )
                LinkRow(
                    title = stringResource(R.string.settings_contact),
                    detail = "yong.bunleng.cs@gmail.com",
                    onClick = { open("mailto:yong.bunleng.cs@gmail.com") },
                )
                LinkRow(
                    title = stringResource(R.string.settings_developer),
                    detail = stringResource(R.string.settings_developer_detail),
                    onClick = { open("https://bunleng.dev") },
                )
            }

            Section(stringResource(R.string.settings_about)) {
                Text(stringResource(R.string.settings_about_title, versionName), style = MaterialTheme.typography.titleSmall)
                Text(
                    stringResource(R.string.settings_about_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 4.dp))
        Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) { content() }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> Choice(title: String, options: List<T>, selected: T, label: @Composable (T) -> String, onSelect: (T) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { option ->
                FilterChip(
                    selected = option == selected,
                    onClick = { onSelect(option) },
                    label = { Text(label(option), fontWeight = if (option == selected) FontWeight.ExtraBold else FontWeight.Normal) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.tidy.yellow,
                        selectedLabelColor = MaterialTheme.tidy.onAccent,
                    ),
                )
            }
        }
    }
}

@Composable
private fun InfoRow(title: String, detail: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall)
        Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun LinkRow(title: String, detail: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable(role = Role.Button, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(TidyIcons.Chevron, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(22.dp))
    }
}
