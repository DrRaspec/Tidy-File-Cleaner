package dev.bunleng.tidyfilecleaner.data

import android.content.Context
import java.io.File
import java.text.DateFormat
import java.util.Date

class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    fun load() = AppSettings(
        largeFileMb = prefs.getInt("largeFileMb", 100),
        oldDownloadDays = prefs.getInt("oldDownloadDays", 90),
        scanOnLaunch = prefs.getBoolean("scanOnLaunch", true),
        similarPhotoLimit = prefs.getInt("similarPhotoLimit", 1500),
    )

    fun save(s: AppSettings) {
        prefs.edit().putInt("largeFileMb", s.largeFileMb).putInt("oldDownloadDays", s.oldDownloadDays)
            .putBoolean("scanOnLaunch", s.scanOnLaunch).putInt("similarPhotoLimit", s.similarPhotoLimit).apply()
    }
}

/** Lists one folder for the Files tab. Hidden (dot) entries are left out. */
fun listDirectory(dir: File, sort: BrowserSort): List<BrowserEntry> {
    val date = DateFormat.getDateInstance(DateFormat.MEDIUM)
    val all = dir.listFiles().orEmpty().filter { !it.name.startsWith(".") }.map { f ->
        if (f.isDirectory) {
            BrowserEntry(f.path, f.name, true, 0, f.lastModified(), FileKind.Folder, f.list()?.count { !it.startsWith(".") } ?: 0)
        } else {
            BrowserEntry(f.path, f.name, false, f.length(), f.lastModified(), kindOf(f.name), 0)
        }
    }
    val files = when (sort) {
        BrowserSort.Name -> all.filter { !it.isDir }.sortedBy { it.name.lowercase() }
        BrowserSort.Size -> all.filter { !it.isDir }.sortedByDescending { it.sizeBytes }
        BrowserSort.Newest -> all.filter { !it.isDir }.sortedByDescending { it.modified }
    }
    return all.filter { it.isDir }.sortedBy { it.name.lowercase() } + files
}

fun BrowserEntry.detail(): String =
    if (isDir) "$itemCount ${if (itemCount == 1) "item" else "items"}"
    else "${DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(modified))} · ${formatBytes(sizeBytes)}"

fun BrowserEntry.toFileItem() = FileItem(path, name, detail(), sizeBytes, kind)
