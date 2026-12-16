package dev.bunleng.tidyfilecleaner.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import java.io.File

object Storage {
    /** Root of shared storage, with symlinks resolved so directory walking can detect loops. */
    fun root(): File = Environment.getExternalStorageDirectory().canonicalFile

    /** Android 11+: "All files access". Older: the legacy storage permissions. */
    fun hasAccess(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            context.checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED &&
                context.checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
        }

    fun info(): StorageInfo {
        val stat = StatFs(root().path)
        val total = stat.blockCountLong * stat.blockSizeLong
        val free = stat.availableBlocksLong * stat.blockSizeLong
        return StorageInfo(totalBytes = total, usedBytes = (total - free).coerceAtLeast(0))
    }
}
