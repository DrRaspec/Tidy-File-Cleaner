package dev.bunleng.tidyfilecleaner

import android.os.Build
import android.app.Application
import android.media.MediaScannerConnection
import androidx.lifecycle.AndroidViewModel
import dev.bunleng.tidyfilecleaner.data.AppSettings
import dev.bunleng.tidyfilecleaner.data.BrowserSort
import dev.bunleng.tidyfilecleaner.data.BrowserState
import dev.bunleng.tidyfilecleaner.data.CategoryType
import dev.bunleng.tidyfilecleaner.data.SettingsStore
import dev.bunleng.tidyfilecleaner.data.listDirectory
import dev.bunleng.tidyfilecleaner.data.toFileItem
import dev.bunleng.tidyfilecleaner.data.ReviewGroup
import dev.bunleng.tidyfilecleaner.data.ScanProgress
import dev.bunleng.tidyfilecleaner.data.ScanResult
import dev.bunleng.tidyfilecleaner.data.isOsRestricted
import dev.bunleng.tidyfilecleaner.data.safeToRemove
import dev.bunleng.tidyfilecleaner.data.Scanner
import dev.bunleng.tidyfilecleaner.data.Screen
import dev.bunleng.tidyfilecleaner.data.Storage
import dev.bunleng.tidyfilecleaner.data.StorageInfo
import dev.bunleng.tidyfilecleaner.data.TrashEntry
import dev.bunleng.tidyfilecleaner.data.TrashStore
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class UiState(
    val screen: Screen = Screen.Access,
    val storage: StorageInfo = StorageInfo(0, 0),
    val scan: ScanProgress = ScanProgress(),
    /** Null until a scan has finished (or when the user skipped / stopped it). */
    val result: ScanResult? = null,
    val reviewType: CategoryType = CategoryType.Duplicates,
    val selected: Set<String> = emptySet(),
    val busy: Boolean = false,
    val movedBytes: Long = 0,
    val trash: List<TrashEntry> = emptyList(),
    val message: String? = null,
    /** True after files were restored, so the results no longer match the disk. */
    val stale: Boolean = false,
    val settings: AppSettings = AppSettings(),
    val browser: BrowserState = BrowserState(),
    val hasAccess: Boolean = false,
)

/** Holds scan results, selection and Trash. Survives rotation; a scan is restarted if the process dies. */
class TidyViewModel(app: Application) : AndroidViewModel(app) {
    private val appContext = app.applicationContext
    private val trashStore = TrashStore(File(appContext.getExternalFilesDir(null) ?: appContext.filesDir, "trash"))
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val settingsStore = SettingsStore(appContext)
    private val _state = MutableStateFlow(
        Storage.hasAccess(appContext).let { access ->
            val settings = settingsStore.load()
            UiState(
                screen = if (access && !settings.scanOnLaunch) Screen.Home else Screen.Access,
                storage = Storage.info(),
                settings = settings,
                hasAccess = access,
            )
        },
    )
    val state: StateFlow<UiState> = _state.asStateFlow()
    private var scanJob: Job? = null

    init {
        scope.launch {
            val trash = withContext(Dispatchers.IO) { trashStore.purgeExpired(); trashStore.entries() }
            _state.update { it.copy(trash = trash) }
        }
        if (_state.value.hasAccess && _state.value.settings.scanOnLaunch) startScan()
    }

    fun startScan() {
        if (!Storage.hasAccess(appContext)) return
        scanJob?.cancel()
        _state.update { it.copy(screen = Screen.Scanning, scan = ScanProgress(), message = null, stale = false, hasAccess = true) }
        scanJob = scope.launch {
            try {
                val skip = listOfNotNull(appContext.getExternalFilesDir(null)?.canonicalFile)
                val cfg = _state.value.settings
                val result = Scanner(Storage.root(), skip, cfg.largeFileMb * 1024L * 1024L, cfg.oldDownloadDays * 24L * 60 * 60 * 1000, cfg.similarPhotoLimit).scan { p -> _state.update { it.copy(scan = p) } }
                _state.update { it.copy(result = result, storage = Storage.info(), screen = Screen.Home) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(screen = Screen.Home, message = appContext.getString(R.string.msg_scan_failed)) }
            }
        }
    }

    fun stopScan() {
        scanJob?.cancel()
        _state.update { it.copy(screen = Screen.Home) }
    }

    /** Called when the user comes back from Android's access settings. */
    fun onAccessChanged(granted: Boolean) {
        val st = _state.value
        _state.update { it.copy(hasAccess = granted) }
        when {
            granted && (st.screen == Screen.Access || (st.screen == Screen.Home && st.result == null)) -> startScan()
            granted && st.screen == Screen.Files -> openFiles()
            !granted && st.screen == Screen.Access -> skipAccess()
        }
    }

    fun skipAccess() = _state.update { it.copy(screen = Screen.Home) }
    fun goHome() {
        // Restored files are missing from the results, so look again instead of showing stale numbers.
        if (_state.value.stale && Storage.hasAccess(appContext)) startScan() else _state.update { it.copy(screen = Screen.Home) }
    }
    fun doneBack() {
        val st = _state.value
        val left = st.result?.removableCount(st.reviewType) ?: 0
        if (left > 0) _state.update { it.copy(screen = Screen.Review, selected = emptySet()) } else goHome()
    }
    fun openTrash() = _state.update { it.copy(screen = Screen.Trash) }
    fun dismissMessage() = _state.update { it.copy(message = null) }

    fun openCategory(type: CategoryType) {
        val result = _state.value.result ?: return
        // Exact duplicates are safe to pre-select. Everything else is the user's call.
        val initial = if (type == CategoryType.Duplicates) removablePaths(result.groupsFor(type)) else emptySet()
        _state.update { it.copy(screen = Screen.Review, reviewType = type, selected = initial) }
    }

    fun toggle(path: String) = _state.update { it.copy(selected = if (path in it.selected) it.selected - path else it.selected + path) }

    fun smartSelect() = _state.update { st ->
        st.copy(selected = removablePaths(st.result?.groupsFor(st.reviewType).orEmpty()))
    }

    fun selectNone() = _state.update { it.copy(selected = emptySet()) }

    fun moveToTrash() {
        val st = _state.value
        val result = st.result ?: return
        val items = safeToRemove(result.groupsFor(st.reviewType), st.selected) { File(it).exists() }
        if (items.isEmpty() || st.busy) return
        _state.update { it.copy(busy = true) }
        scope.launch {
            val outcome = withContext(Dispatchers.IO) { trashStore.trash(items) }
            val entries = withContext(Dispatchers.IO) { trashStore.entries() }
            rescan(items.map { it.path })
            val movedBytes = outcome.movedBytes
            _state.update {
                it.copy(
                    busy = false,
                    result = it.result?.without(outcome.movedPaths),
                    selected = it.selected - outcome.movedPaths,
                    trash = entries,
                    storage = Storage.info(),
                    movedBytes = movedBytes,
                    screen = if (outcome.movedPaths.isNotEmpty()) Screen.Done else Screen.Review,
                    message = if (outcome.failed > 0) appContext.resources.getQuantityString(R.plurals.msg_move_failed, outcome.failed, outcome.failed) else null,
                )
            }
        }
    }

    // ---- Settings ----
    fun updateSettings(new: AppSettings) {
        val old = _state.value.settings
        settingsStore.save(new)
        val affectsScan = new.largeFileMb != old.largeFileMb || new.oldDownloadDays != old.oldDownloadDays ||
            new.similarPhotoLimit != old.similarPhotoLimit
        _state.update { it.copy(settings = new, stale = it.stale || affectsScan) }
    }

    fun openSettings() = _state.update { it.copy(screen = Screen.Settings, hasAccess = Storage.hasAccess(appContext)) }

    // ---- Files tab ----
    fun openFiles() {
        val access = Storage.hasAccess(appContext)
        _state.update { it.copy(screen = Screen.Files, hasAccess = access, browser = it.browser.copy(denied = !access)) }
        if (access) browse(_state.value.browser.path.ifEmpty { Storage.root().path })
    }

    fun browse(path: String) {
        val sort = _state.value.browser.sort
        if (isOsRestricted(path, Storage.root().path, Build.VERSION.SDK_INT)) {
            _state.update { it.copy(browser = it.browser.copy(path = path, entries = emptyList(), selected = emptySet(), loading = false, denied = false, restricted = true)) }
            return
        }
        _state.update { it.copy(browser = it.browser.copy(path = path, loading = true, denied = false, restricted = false)) }
        scope.launch {
            val entries = withContext(Dispatchers.IO) { listDirectory(File(path), sort) }
            _state.update { st ->
                if (st.browser.path != path) st else st.copy(browser = st.browser.copy(entries = entries, selected = emptySet(), loading = false))
            }
        }
    }

    /** One folder up, or back to Clean up from the top. */
    fun filesBack() {
        val path = _state.value.browser.path
        if (path.isEmpty() || path == Storage.root().path) goHome() else browse(File(path).parent ?: Storage.root().path)
    }

    fun toggleBrowse(path: String) = _state.update {
        val b = it.browser
        it.copy(browser = b.copy(selected = if (path in b.selected) b.selected - path else b.selected + path))
    }

    fun sortBrowser(sort: BrowserSort) {
        _state.update { it.copy(browser = it.browser.copy(sort = sort)) }
        browse(_state.value.browser.path)
    }

    fun moveBrowserSelection() {
        val st = _state.value
        val items = st.browser.entries.filter { it.path in st.browser.selected }.map { it.toFileItem() }
        if (items.isEmpty() || st.busy) return
        _state.update { it.copy(busy = true) }
        scope.launch {
            val outcome = withContext(Dispatchers.IO) { trashStore.trash(items) }
            val entries = withContext(Dispatchers.IO) { trashStore.entries() }
            rescan(items.map { it.path })
            val movedBytes = outcome.movedBytes
            _state.update {
                it.copy(
                    busy = false,
                    trash = entries,
                    storage = Storage.info(),
                    stale = it.stale || outcome.movedPaths.isNotEmpty(),
                    message = when {
                        outcome.failed > 0 -> appContext.resources.getQuantityString(R.plurals.msg_move_failed, outcome.failed, outcome.failed)
                        else -> appContext.resources.getQuantityString(R.plurals.msg_moved, outcome.movedPaths.size, outcome.movedPaths.size, dev.bunleng.tidyfilecleaner.data.formatBytes(movedBytes))
                    },
                )
            }
            browse(_state.value.browser.path)
        }
    }

    fun restore(id: String) = restoreIds(setOf(id))
    fun restoreAll() = restoreIds(_state.value.trash.map { it.id }.toSet())

    private fun restoreIds(ids: Set<String>) {
        if (ids.isEmpty()) return
        scope.launch {
            val outcome = withContext(Dispatchers.IO) { trashStore.restore(ids) }
            val entries = withContext(Dispatchers.IO) { trashStore.entries() }
            rescan(outcome.restoredPaths)
            _state.update {
                it.copy(
                    trash = entries,
                    storage = Storage.info(),
                    stale = it.stale || outcome.restoredPaths.isNotEmpty(),
                    message = if (outcome.failed > 0) appContext.resources.getQuantityString(R.plurals.msg_restore_failed, outcome.failed, outcome.failed) else null,
                )
            }
        }
    }

    fun emptyTrash() {
        scope.launch {
            withContext(Dispatchers.IO) { trashStore.delete() }
            val entries = withContext(Dispatchers.IO) { trashStore.entries() }
            _state.update { it.copy(trash = entries, storage = Storage.info()) }
        }
    }

    /** Tell the gallery and Files apps that these paths changed. */
    private fun rescan(paths: List<String>) {
        if (paths.isNotEmpty()) MediaScannerConnection.scanFile(appContext, paths.toTypedArray(), null, null)
    }

    private fun removablePaths(groups: List<ReviewGroup>): Set<String> =
        groups.flatMap { it.removable }.mapTo(HashSet()) { it.path }

    override fun onCleared() {
        scope.cancel()
    }
}
