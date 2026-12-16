package dev.bunleng.tidyfilecleaner.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

private fun circle(cx: Float, cy: Float, r: Float) =
    "M${cx - r} ${cy}a$r $r 0 1 0 ${2 * r} 0a$r $r 0 1 0 ${-2 * r} 0"

private fun rrect(x: Float, y: Float, w: Float, h: Float, r: Float) =
    "M${x + r} ${y}h${w - 2 * r}a$r $r 0 0 1 $r $r" +
        "v${h - 2 * r}a$r $r 0 0 1 ${-r} ${r}h${-(w - 2 * r)}a$r $r 0 0 1 ${-r} ${-r}" +
        "v${-(h - 2 * r)}a$r $r 0 0 1 $r ${-r}z"

private fun icon(name: String, vararg paths: String): ImageVector =
    ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
        paths.forEach {
            addPath(
                pathData = addPathNodes(it),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }
    }.build()

/** Stroke icons drawn from the same paths as the design mockup. Tint with Icon(). */
object TidyIcons {
    val Trash = icon("Trash", "M4 7h16M9 7V4h6v3M6 7l1 13h10l1-13M10 11v6M14 11v6")
    val Back = icon("Back", "M15 5l-7 7 7 7")
    val Check = icon("Check", "m5 12.5 4.5 4.5L19 7.5")
    val Chevron = icon("Chevron", "m9 6 6 6-6 6")
    val Restore = icon("Restore", "M4 12a8 8 0 1 0 3-6.2M4 4v5h5")
    val Info = icon("Info", circle(12f, 12f, 9f), "M12 8h0M12 12v5")
    val Sparkle = icon("Sparkle", "M12 3l1.8 5.2L19 10l-5.2 1.8L12 17l-1.8-5.2L5 10l5.2-1.8zM18 16l.8 2.2L21 19l-2.2.8L18 22l-.8-2.2L15 19l2.2-.8z")
    val Folder = icon("Folder", "M3 7a2 2 0 0 1 2-2h4l2 2h8a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z")
    val Sliders = icon("Sliders", "M4 6h10M18 6h2M4 12h4M12 12h8M4 18h12M20 18h0", circle(16f, 6f, 2f), circle(10f, 12f, 2f), circle(18f, 18f, 2f))
    val Phone = icon("Phone", rrect(6f, 2f, 12f, 20f, 3f), "M11 18h2")
    val Photo = icon("Photo", rrect(3f, 3f, 18f, 18f, 4f), circle(9f, 9f, 2f), "m21 16-5-5-9 10")
    val Document = icon("Document", rrect(5f, 3f, 14f, 18f, 3f), "M9 9h6M9 13h6M9 17h3")
    val Play = icon("Play", circle(12f, 12f, 9f), "M10 8.5v7l6-3.5z")
}
