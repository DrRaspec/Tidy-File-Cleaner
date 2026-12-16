package dev.bunleng.tidyfilecleaner.ui.components

import androidx.compose.ui.res.stringResource
import dev.bunleng.tidyfilecleaner.R
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import dev.bunleng.tidyfilecleaner.data.rememberThumbnail
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.bunleng.tidyfilecleaner.data.Accent
import dev.bunleng.tidyfilecleaner.data.FileKind
import dev.bunleng.tidyfilecleaner.ui.theme.tidy

/** Content never gets wider than this, so tablets and foldables get a centered column. */
val MaxContentWidth = 560.dp

private fun Modifier.dotPattern(color: Color): Modifier = drawBehind {
    val step = 22.dp.toPx()
    val radius = 1.2.dp.toPx()
    var y = 0f
    while (y < size.height) {
        var x = 0f
        while (x < size.width) {
            drawCircle(color, radius, Offset(x, y))
            x += step
        }
        y += step
    }
}

/** Dotted full-bleed background, system-bar safe, content centered and width-capped. */
@Composable
fun TidyScreen(content: @Composable BoxScope.() -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .dotPattern(MaterialTheme.colorScheme.outlineVariant)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter,
    ) {
        // A plain Box does not set the default text color, so unstyled text stayed black on the dark background.
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
            Box(Modifier.widthIn(max = MaxContentWidth).fillMaxSize(), content = content)
        }
    }
}

@Composable
fun Accent.color(): Color = with(MaterialTheme.tidy) {
    when (this@color) {
        Accent.Yellow -> yellow
        Accent.Blue -> blue
        Accent.Coral -> coral
        Accent.Lilac -> lilac
        Accent.Mint -> mint
        Accent.Orange -> orange
    }
}

@Composable
fun ScreenHeader(title: String, onBack: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(start = 8.dp, end = 16.dp, top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
            Icon(TidyIcons.Back, contentDescription = stringResource(R.string.common_back))
        }
        Spacer(Modifier.width(4.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.fillMaxWidth().heightIn(min = 56.dp),
        shape = CircleShape,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
    }
}

@Composable
fun OutlineButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().heightIn(min = 56.dp),
        shape = CircleShape,
        border = BorderStroke(2.dp, MaterialTheme.colorScheme.onBackground),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onBackground),
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
    }
}

@Composable
fun DangerButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().heightIn(min = 56.dp),
        shape = CircleShape,
        border = BorderStroke(2.dp, MaterialTheme.colorScheme.error),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge.copy(fontSize = 16.sp), textAlign = TextAlign.Center)
    }
}

@Composable
fun QuietButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, muted: Boolean = false) {
    TextButton(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().heightIn(min = 48.dp),
        colors = ButtonDefaults.textButtonColors(
            contentColor = if (muted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onBackground,
        ),
    ) {
        Text(text, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold), textAlign = TextAlign.Center)
    }
}

@Composable
fun SizeBadge(text: String, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = CircleShape, color = Color.White) {
        Text(
            text,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.tidy.onAccent,
            maxLines = 1,
        )
    }
}

/** Segmented storage meter. [segments] are (fraction of total, color). */
@Composable
fun StorageBar(segments: List<Pair<Float, Color>>, trackColor: Color, modifier: Modifier = Modifier) {
    val rest = (1f - segments.sumOf { it.first.toDouble() }.toFloat()).coerceAtLeast(0.001f)
    Row(
        modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(6.dp)).background(trackColor),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        segments.forEach { (fraction, color) ->
            Box(Modifier.weight(fraction.coerceAtLeast(0.001f)).fillMaxHeight().background(color))
        }
        Spacer(Modifier.weight(rest))
    }
}


/** Rounded corners for one row of a card that is split into lazy list items. */
fun sliceShape(first: Boolean, last: Boolean): androidx.compose.ui.graphics.Shape = RoundedCornerShape(
    topStart = if (first) 24.dp else 0.dp,
    topEnd = if (first) 24.dp else 0.dp,
    bottomStart = if (last) 24.dp else 0.dp,
    bottomEnd = if (last) 24.dp else 0.dp,
)

private val ThumbSize = 56.dp

@Composable
fun FileThumb(kind: FileKind, modifier: Modifier = Modifier, path: String? = null) {
    val (icon, color) = when (kind) {
        FileKind.Photo -> TidyIcons.Photo to MaterialTheme.tidy.blue
        FileKind.Document -> TidyIcons.Document to MaterialTheme.tidy.coral
        FileKind.Video -> TidyIcons.Play to MaterialTheme.tidy.lilac
        FileKind.Folder -> TidyIcons.Folder to MaterialTheme.tidy.yellow
    }
    val px = with(LocalDensity.current) { ThumbSize.roundToPx() * 2 }
    val bitmap by rememberThumbnail(path, kind, px)
    val tint = MaterialTheme.tidy.onAccent.copy(alpha = 0.7f)
    Box(
        modifier.size(ThumbSize).clip(RoundedCornerShape(14.dp)).background(color),
        contentAlignment = Alignment.Center,
    ) {
        val image = bitmap
        if (image != null) {
            Image(image, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            if (kind == FileKind.Video) {
                Icon(TidyIcons.Play, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
            }
        } else {
            val ext = if (kind == FileKind.Document && path != null) path.substringAfterLast('.', "").take(4).uppercase() else ""
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(if (ext.isEmpty()) 26.dp else 22.dp))
                if (ext.isNotEmpty()) Text(ext, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.ExtraBold), color = tint, maxLines = 1)
            }
        }
    }
}

/** One file line: thumbnail, name + detail (ellipsized), trailing action. */
@Composable
fun FileRow(
    modifier: Modifier = Modifier,
    kind: FileKind,
    name: String,
    detail: String,
    minHeight: Dp,
    path: String? = null,
    trailing: @Composable () -> Unit,
) {
    Row(
        modifier.fillMaxWidth().heightIn(min = minHeight).padding(start = 12.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        FileThumb(kind, path = path)
        Box(Modifier.weight(1f)) {
            Column {
                Text(name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        trailing()
    }
}
