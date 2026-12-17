package dev.bunleng.tidyfilecleaner

import androidx.compose.ui.res.stringResource
import dev.bunleng.tidyfilecleaner.R
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.bunleng.tidyfilecleaner.ui.components.BottomNav
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import dev.bunleng.tidyfilecleaner.data.CategoryType
import dev.bunleng.tidyfilecleaner.data.Storage
import dev.bunleng.tidyfilecleaner.data.ScanResult
import dev.bunleng.tidyfilecleaner.data.Screen
import dev.bunleng.tidyfilecleaner.data.formatBytes
import dev.bunleng.tidyfilecleaner.ui.screens.AccessScreen
import dev.bunleng.tidyfilecleaner.ui.screens.CategorySummary
import dev.bunleng.tidyfilecleaner.ui.components.Tab
import dev.bunleng.tidyfilecleaner.ui.screens.DoneScreen
import dev.bunleng.tidyfilecleaner.ui.screens.FilesScreen
import dev.bunleng.tidyfilecleaner.ui.screens.SettingsScreen
import dev.bunleng.tidyfilecleaner.ui.screens.HomeScreen
import dev.bunleng.tidyfilecleaner.ui.screens.ReviewScreen
import dev.bunleng.tidyfilecleaner.ui.screens.ScanningScreen
import dev.bunleng.tidyfilecleaner.ui.screens.StorageBreakdown
import dev.bunleng.tidyfilecleaner.ui.screens.TrashScreen

private fun summaries(result: ScanResult?): List<CategorySummary> = CategoryType.entries.map { type ->
    if (result == null) CategorySummary(type, null, "—")
    else CategorySummary(type, result.removableCount(type), formatBytes(result.removableBytes(type)))
}

@Composable
fun TidyApp(vm: TidyViewModel, onRequestAccess: () -> Unit, onManageAccess: () -> Unit, onOpenSystemFiles: (String) -> Unit = {}) {
    val state by vm.state.collectAsState()
    val context = LocalContext.current
    val goToTab: (Tab) -> Unit = { tab ->
        when (tab) {
            Tab.Clean -> vm.goHome()
            Tab.Files -> vm.openFiles()
            Tab.Settings -> vm.openSettings()
        }
    }

    BackHandler(enabled = state.screen == Screen.Review || state.screen == Screen.Trash) { vm.goHome() }
    BackHandler(enabled = state.screen == Screen.Done) { vm.doneBack() }
    BackHandler(enabled = state.screen == Screen.Scanning) { vm.stopScan() }
    BackHandler(enabled = state.screen == Screen.Files) { vm.filesBack() }
    BackHandler(enabled = state.screen == Screen.Settings) { vm.goHome() }

    Box {
    Crossfade(targetState = state.screen, label = "screen") { current ->
        when (current) {
            Screen.Access -> AccessScreen(onAllow = onRequestAccess, onSkip = vm::skipAccess)

            Screen.Scanning -> ScanningScreen(progress = state.scan, onStop = vm::stopScan)

            Screen.Home -> {
                val result = state.result
                val total = state.storage.totalBytes.coerceAtLeast(1).toFloat()
                val breakdown = remember(result, state.storage) {
                    if (result == null) {
                        StorageBreakdown(0f, 0f, 0f, state.storage.usedBytes / total)
                    } else {
                        val classified = result.imageBytes + result.videoBytes + result.otherBytes
                        StorageBreakdown(
                            photos = result.imageBytes / total,
                            videos = result.videoBytes / total,
                            files = result.otherBytes / total,
                            system = (state.storage.usedBytes - classified).coerceAtLeast(0) / total,
                        )
                    }
                }
                HomeScreen(
                    categories = remember(result) { summaries(result) },
                    storage = state.storage,
                    breakdown = breakdown,
                    freeable = result?.let { formatBytes(it.safeBytes) },
                    onOpenCategory = vm::openCategory,
                    onScan = onRequestAccess,
                    onOpenTrash = vm::openTrash,
                    )
            }

            Screen.Review -> ReviewScreen(
                type = state.reviewType,
                groups = state.result?.groupsFor(state.reviewType).orEmpty(),
                selected = state.selected,
                busy = state.busy,
                onToggle = vm::toggle,
                onSmartSelect = vm::smartSelect,
                onSelectNone = vm::selectNone,
                onMoveToTrash = vm::moveToTrash,
                onBack = vm::goHome,
            )

            Screen.Done -> {
                val next = remember(state.result, state.reviewType) {
                    summaries(state.result)
                        .filter { it.type != state.reviewType && (state.result?.removableCount(it.type) ?: 0) > 0 }
                        .maxByOrNull { state.result?.removableBytes(it.type) ?: 0 }
                }
                DoneScreen(
                    movedBytes = state.movedBytes,
                    storage = state.storage,
                    trashBytes = state.trash.sumOf { it.sizeBytes },
                    next = next,
                    onDone = vm::goHome,
                    onUndo = vm::openTrash,
                    onNext = { next?.let { vm.openCategory(it.type) } },
                )
            }

            Screen.Files -> FilesScreen(
                state = state.browser,
                rootPath = remember { Storage.root().path },
                busy = state.busy,
                onOpenFolder = vm::browse,
                onUp = vm::filesBack,
                onToggle = vm::toggleBrowse,
                onSort = vm::sortBrowser,
                onMoveToTrash = vm::moveBrowserSelection,
                onGrantAccess = onRequestAccess,
                onOpenSystemFiles = { onOpenSystemFiles(state.browser.path) },
            )

            Screen.Settings -> SettingsScreen(
                settings = state.settings,
                hasAccess = state.hasAccess,
                trashCount = state.trash.size,
                trashBytes = state.trash.sumOf { it.sizeBytes },
                versionName = remember { runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty() },
                onChange = vm::updateSettings,
                onOpenTrash = vm::openTrash,
                onManageAccess = onManageAccess,
            )

            Screen.Trash -> TrashScreen(
                items = state.trash,
                now = System.currentTimeMillis(),
                onBack = vm::goHome,
                onRestore = vm::restore,
                onRestoreAll = vm::restoreAll,
                onEmpty = vm::emptyTrash,
            )
        }
    }

    val navTab = when (state.screen) {
        Screen.Home -> Tab.Clean
        Screen.Files -> Tab.Files
        Screen.Settings -> Tab.Settings
        else -> null
    }
    val showNav = navTab != null && !(state.screen == Screen.Files && state.browser.selected.isNotEmpty())
    var lastTab by remember { mutableStateOf(Tab.Clean) }
    if (navTab != null) lastTab = navTab
    AnimatedVisibility(
        visible = showNav,
        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 20.dp),
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut() + slideOutVertically { it / 2 },
    ) { BottomNav(lastTab, goToTab) }
    }

    state.message?.let { message ->
        AlertDialog(
            onDismissRequest = vm::dismissMessage,
            text = { Text(message) },
            confirmButton = { TextButton(onClick = vm::dismissMessage) { Text(stringResource(R.string.common_ok)) } },
        )
    }
}
