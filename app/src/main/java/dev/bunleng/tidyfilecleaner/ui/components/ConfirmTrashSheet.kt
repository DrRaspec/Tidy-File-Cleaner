package dev.bunleng.tidyfilecleaner.ui.components

import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import dev.bunleng.tidyfilecleaner.R
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.bunleng.tidyfilecleaner.data.formatBytes
import dev.bunleng.tidyfilecleaner.ui.theme.tidy
import kotlinx.coroutines.launch

/** "Move N files to Trash?" sheet, shared by the review screens and the Files tab. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConfirmTrashSheet(
    count: Int,
    bytes: Long,
    keepsOne: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    note: String? = null,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    fun close(after: () -> Unit = {}) {
        scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss(); after() }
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
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Surface(shape = CircleShape, color = MaterialTheme.tidy.coral, modifier = Modifier.size(56.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(TidyIcons.Trash, contentDescription = null, tint = MaterialTheme.tidy.onAccent, modifier = Modifier.size(26.dp))
                    }
                }
                Text(
                    pluralStringResource(R.plurals.confirm_title, count, count),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f),
                )
            }
            Text(
                listOfNotNull(
                    stringResource(R.string.confirm_body, formatBytes(bytes)),
                    if (keepsOne) stringResource(R.string.confirm_keeps_one) else null,
                    note,
                ).joinToString(" "),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            PrimaryButton(stringResource(R.string.confirm_action), { close(onConfirm) })
            QuietButton(stringResource(R.string.common_cancel), { close() })
        }
    }
}
