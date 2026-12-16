package dev.bunleng.tidyfilecleaner.ui.components

import androidx.annotation.StringRes
import androidx.compose.ui.res.stringResource
import dev.bunleng.tidyfilecleaner.R
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

enum class Tab(@StringRes val labelRes: Int, val icon: ImageVector) {
    Clean(R.string.nav_clean, TidyIcons.Sparkle),
    Files(R.string.nav_files, TidyIcons.Folder),
    Settings(R.string.nav_settings, TidyIcons.Sliders),
}

/** Floating pill with the three top-level tabs. The selected tab shows its label. */
@Composable
fun BottomNav(selected: Tab, onSelect: (Tab) -> Unit, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = CircleShape, color = MaterialTheme.colorScheme.surface, shadowElevation = 8.dp) {
        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Tab.entries.forEach { tab ->
                val label = stringResource(tab.labelRes)
                val isSelected = tab == selected
                Surface(
                    onClick = { if (!isSelected) onSelect(tab) },
                    shape = CircleShape,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else androidx.compose.ui.graphics.Color.Transparent,
                    contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.semantics { role = Role.Tab; this.selected = isSelected },
                ) {
                    Row(
                        Modifier.heightIn(min = 48.dp).padding(horizontal = if (isSelected) 18.dp else 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(tab.icon, contentDescription = if (isSelected) null else label, modifier = Modifier.size(22.dp))
                        if (isSelected) Text(label, style = MaterialTheme.typography.labelLarge.copy(fontSize = MaterialTheme.typography.titleSmall.fontSize))
                    }
                }
            }
        }
    }
}
