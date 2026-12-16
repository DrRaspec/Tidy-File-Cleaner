package dev.bunleng.tidyfilecleaner.ui.screens

import androidx.compose.ui.res.stringResource
import dev.bunleng.tidyfilecleaner.R
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.bunleng.tidyfilecleaner.ui.components.AccessIllustration
import dev.bunleng.tidyfilecleaner.ui.components.PrimaryButton
import dev.bunleng.tidyfilecleaner.ui.components.QuietButton
import dev.bunleng.tidyfilecleaner.ui.components.TidyIcons
import dev.bunleng.tidyfilecleaner.ui.components.TidyScreen
import dev.bunleng.tidyfilecleaner.ui.theme.tidy

@Composable
fun AccessScreen(onAllow: () -> Unit, onSkip: () -> Unit) {
    TidyScreen {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            // The illustration shrinks first, and disappears on very short screens (landscape phones).
            val heroHeight: Dp = if (maxHeight < 480.dp) 0.dp else (maxHeight * 0.34f).coerceIn(140.dp, 320.dp)
            Column(Modifier.fillMaxSize()) {
                if (heroHeight > 0.dp) {
                    Box(Modifier.fillMaxWidth().height(heroHeight).padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
                        AccessIllustration(Modifier.fillMaxHeight())
                    }
                }
                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    Column {
                        Text(stringResource(R.string.access_title), style = MaterialTheme.typography.headlineMedium)
                        Text(
                            stringResource(R.string.access_subtitle),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                    Feature(MaterialTheme.tidy.blue, TidyIcons.Phone, stringResource(R.string.access_feature_local_title), stringResource(R.string.access_feature_local_detail))
                    Feature(MaterialTheme.tidy.mint, TidyIcons.Check, stringResource(R.string.access_feature_approve_title), stringResource(R.string.access_feature_approve_detail))
                    Feature(MaterialTheme.tidy.coral, TidyIcons.Trash, stringResource(R.string.access_feature_trash_title), stringResource(R.string.access_feature_trash_detail))
                }
                Column(Modifier.padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 16.dp)) {
                    PrimaryButton(stringResource(R.string.common_allow_access), onAllow)
                    QuietButton(stringResource(R.string.access_not_now), onSkip, muted = true)
                    Text(
                        stringResource(R.string.access_note),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun Feature(color: Color, icon: ImageVector, title: String, detail: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Box(Modifier.size(44.dp).clip(CircleShape).background(color), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.tidy.onAccent, modifier = Modifier.size(22.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
