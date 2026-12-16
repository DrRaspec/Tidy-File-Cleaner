package dev.bunleng.tidyfilecleaner.ui.components

import android.content.ActivityNotFoundException
import android.content.Intent
import android.text.format.DateFormat
import android.webkit.MimeTypeMap
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import dev.bunleng.tidyfilecleaner.R
import dev.bunleng.tidyfilecleaner.data.FileItem
import dev.bunleng.tidyfilecleaner.data.FileKind
import dev.bunleng.tidyfilecleaner.data.formatBytes
import dev.bunleng.tidyfilecleaner.data.rememberThumbnail
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Date

private data class FileFacts(val exists: Boolean, val bytes: Long, val modified: Long)

/**
 * Look at a file before deciding. [checked] is null when the file cannot be removed (the copy that stays),
 * otherwise it says whether the file is selected and [onToggle] flips that.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilePreviewSheet(file: FileItem, checked: Boolean?, onToggle: () -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    fun close() { scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() } }

    val facts by produceState<FileFacts?>(null, file.path) {
        value = withContext(Dispatchers.IO) { File(file.path).let { FileFacts(it.isFile, it.length(), it.lastModified()) } }
    }
    val ext = file.name.substringAfterLast('.', "").lowercase()
    val mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
    val px = with(LocalDensity.current) { 360.dp.roundToPx() * 2 }
    val bitmap by rememberThumbnail(file.path, file.kind, px)

    fun open() {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", File(file.path))
        val intent = Intent(Intent.ACTION_VIEW).setDataAndType(uri, mime ?: "*/*").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        try { context.startActivity(intent) } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, R.string.preview_open_failed, Toast.LENGTH_SHORT).show()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
    ) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                Modifier.fillMaxWidth().height(260.dp).clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                val image = bitmap
                if (image != null) {
                    Image(image, contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxWidth().height(260.dp))
                    if (file.kind == FileKind.Video) {
                        Icon(TidyIcons.Play, contentDescription = stringResource(R.string.preview_play_cd), tint = Color.White, modifier = Modifier.size(64.dp))
                    }
                } else {
                    FileThumb(file.kind, path = file.path, modifier = Modifier.size(96.dp))
                }
            }
            Text(file.name, style = MaterialTheme.typography.titleLarge, maxLines = 3, overflow = TextOverflow.Ellipsis)

            val f = facts
            if (f != null && !f.exists) {
                Text(stringResource(R.string.preview_missing), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.error)
            } else {
                Fact(stringResource(R.string.preview_location), File(file.path).parent.orEmpty())
                Fact(stringResource(R.string.preview_size), formatBytes(f?.bytes ?: file.sizeBytes))
                if (f != null) Fact(stringResource(R.string.preview_modified), DateFormat.getMediumDateFormat(context).format(Date(f.modified)) + " · " + DateFormat.getTimeFormat(context).format(Date(f.modified)))
                Fact(stringResource(R.string.preview_type), mime ?: ext.uppercase().ifEmpty { "—" })
            }

            if (f == null || f.exists) OutlineButton(stringResource(R.string.preview_open), ::open)
            when (checked) {
                null -> Text(stringResource(R.string.preview_keeper), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                false -> PrimaryButton(stringResource(R.string.preview_select), { onToggle(); close() }, icon = TidyIcons.Trash)
                true -> OutlineButton(stringResource(R.string.preview_unselect), { onToggle(); close() })
            }
            QuietButton(stringResource(R.string.preview_close), ::close)
        }
    }
}

@Composable
private fun Fact(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(0.3f))
        Text(value, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(0.7f))
    }
}
