package dev.bunleng.tidyfilecleaner

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.ViewModelProvider
import dev.bunleng.tidyfilecleaner.data.Storage
import dev.bunleng.tidyfilecleaner.ui.theme.TidyFileCleanerTheme

class MainActivity : ComponentActivity() {
    private lateinit var viewModel: TidyViewModel

    // Android 11+: the user grants "All files access" on a Settings page and comes back here.
    private val settingsLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { afterAccessRequest() }

    // Android 10 and older: normal runtime permissions.
    private val permissionLauncher = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { afterAccessRequest() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        viewModel = ViewModelProvider(this)[TidyViewModel::class.java]
        setContent {
            TidyFileCleanerTheme {
                TidyApp(viewModel, onRequestAccess = ::requestAccess, onManageAccess = ::openAccessSettings, onOpenSystemFiles = ::openInSystemFiles)
            }
        }
    }

    private fun requestAccess() {
        when {
            Storage.hasAccess(this) -> viewModel.startScan()
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> settingsLauncher.launch(
                Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:$packageName")),
            )
            else -> permissionLauncher.launch(
                arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE),
            )
        }
    }

    /** Always opens the system page, so the user can also turn access off. */
    private fun openAccessSettings() {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:$packageName"))
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))
        }
        settingsLauncher.launch(intent)
    }

    /** Hands a folder the OS hides from apps over to the system Files app; falls back to Storage settings. */
    private fun openInSystemFiles(path: String) {
        val rel = path.removePrefix(Storage.root().path).trim('/')
        val docId = Uri.encode("primary:$rel")
        val view = Intent(Intent.ACTION_VIEW)
            .setDataAndType(Uri.parse("content://com.android.externalstorage.documents/document/$docId"), "vnd.android.document/directory")
        try {
            startActivity(view)
        } catch (e: Exception) {
            try { startActivity(Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS)) } catch (_: Exception) {}
        }
    }

    private fun afterAccessRequest() {
        if (Storage.hasAccess(this)) viewModel.onAccessChanged(granted = true) else viewModel.onAccessChanged(granted = false)
    }
}
