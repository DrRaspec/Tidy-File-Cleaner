package dev.bunleng.tidyfilecleaner.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import dev.bunleng.tidyfilecleaner.ui.theme.tidy

private fun svgPath(d: String): Path = PathParser().parsePathString(d).toPath()

private fun DrawScope.sparkle(path: Path, color: Color) = drawPath(path, color, style = Fill)

/** Phone + shield + floating files. Drawn in a 390x300 space and scaled to the width. */
@Composable
fun AccessIllustration(modifier: Modifier = Modifier) {
    val t = MaterialTheme.tidy
    val ink = t.onAccent
    val shield = remember { svgPath("M195 106l26 10v18c0 16-11 28-26 34-15-6-26-18-26-34v-18z") }
    val tick = remember { svgPath("m184 138 8 8 14-16") }
    val play = remember { svgPath("M86 201v14l12-7z") }
    val s1 = remember { svgPath("M312 176l4 11 11 4-11 4-4 11-4-11-11-4 11-4z") }
    val s2 = remember { svgPath("M60 140l3 8 8 3-8 3-3 8-3-8-8-3 8-3z") }
    Canvas(
        modifier.aspectRatio(390f / 300f).semantics { contentDescription = "A phone holding a shield, with files floating around it" },
    ) {
        scale(size.width / 390f, size.width / 390f, pivot = Offset.Zero) {
            drawCircle(t.yellow, 118f, Offset(195f, 150f))
            drawRoundRect(ink, Offset(150f, 62f), Size(90f, 170f), CornerRadius(20f))
            drawRoundRect(Color.White, Offset(157f, 76f), Size(76f, 142f), CornerRadius(12f))
            drawPath(shield, t.mint)
            drawPath(shield, ink, style = Stroke(3f, join = StrokeJoin.Round))
            drawPath(tick, ink, style = Stroke(4f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            rotate(-12f, Offset(96f, 96f)) {
                drawRoundRect(t.blue, Offset(66f, 66f), Size(60f, 60f), CornerRadius(16f))
                drawCircle(Color.White, 6f, Offset(108f, 84f))
            }
            rotate(10f, Offset(300f, 90f)) {
                drawRoundRect(t.coral, Offset(270f, 60f), Size(60f, 60f), CornerRadius(16f))
                drawRoundRect(Color.White, Offset(286f, 74f), Size(28f, 32f), CornerRadius(4f))
                for (i in 0..2) {
                    drawLine(ink.copy(alpha = 0.45f), Offset(292f, 84f + i * 7f), Offset(if (i == 2) 302f else 308f, 84f + i * 7f), 2.5f, StrokeCap.Round)
                }
            }
            rotate(8f, Offset(92f, 210f)) {
                drawRoundRect(t.lilac, Offset(62f, 180f), Size(56f, 56f), CornerRadius(16f))
                drawCircle(ink.copy(alpha = 0.75f), 13f, Offset(90f, 208f))
                drawPath(play, Color.White)
            }
            sparkle(s1, ink)
            sparkle(s2, ink)
        }
    }
}

/** Big green check with sparkles. Drawn in a 260x230 space. */
@Composable
fun DoneIllustration(modifier: Modifier = Modifier) {
    val t = MaterialTheme.tidy
    val check = remember { svgPath("m98 116 22 22 44-48") }
    val sparkles = remember {
        listOf(
            svgPath("M36 52l5 14 14 5-14 5-5 14-5-14-14-5 14-5z"),
            svgPath("M224 40l4 11 11 4-11 4-4 11-4-11-11-4 11-4z"),
            svgPath("M230 170l3 8 8 3-8 3-3 8-3-8-8-3 8-3z"),
            svgPath("M26 168l3 8 8 3-8 3-3 8-3-8-8-3 8-3z"),
        )
    }
    val colors = listOf(t.yellow, t.blue, t.coral, t.lilac)
    Canvas(
        modifier.aspectRatio(260f / 230f).semantics { contentDescription = "A big green check with sparkles" },
    ) {
        scale(size.width / 260f, size.width / 260f, pivot = Offset.Zero) {
            drawCircle(t.mint, 92f, Offset(130f, 115f))
            drawCircle(Color.White, 66f, Offset(130f, 115f))
            drawPath(check, t.onAccent, style = Stroke(12f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            sparkles.forEachIndexed { i, p -> sparkle(p, colors[i]) }
        }
    }
}
