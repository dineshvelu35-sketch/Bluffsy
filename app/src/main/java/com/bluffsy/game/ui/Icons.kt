package com.bluffsy.game.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** Line icons drawn for Bluffsy on a 24-unit grid (round caps, 2.0 stroke). Tinted by Icon(). */
object Ic {
    private val cache = HashMap<String, ImageVector>()

    private fun line(name: String, vararg paths: String, filled: List<String> = emptyList()): ImageVector =
        cache.getOrPut(name) {
            val b = ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f)
            paths.forEach { d ->
                b.addPath(
                    pathData = addPathNodes(d), stroke = SolidColor(Color.Black), strokeLineWidth = 2f,
                    strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
                )
            }
            filled.forEach { d -> b.addPath(pathData = addPathNodes(d), fill = SolidColor(Color.Black)) }
            b.build()
        }

    val home get() = line("home", "M3 11 L12 4 L21 11", "M5 9.5 V20 H10 V14.5 H14 V20 H19 V9.5")
    val clock get() = line("clock", "M12 3 a9 9 0 1 0 0.01 0 Z", "M12 7 V12 L15 14")
    val gear get() = line("gear", "M12 8.8 a3.2 3.2 0 1 0 0.01 0 Z", "M12 2.5 V5.5 M12 18.5 V21.5 M4.6 4.6 L6.7 6.7 M17.3 17.3 L19.4 19.4 M2.5 12 H5.5 M18.5 12 H21.5 M4.6 19.4 L6.7 17.3 M17.3 6.7 L19.4 4.6")
    val play get() = line("play", filled = listOf("M8 5 L19 12 L8 19 Z"))
    val book get() = line("book", "M12 6 C10 4.5 7 4 4 4.5 V18.5 C7 18 10 18.5 12 20 C14 18.5 17 18 20 18.5 V4.5 C17 4 14 4.5 12 6 Z", "M12 6 V20")
    val pen get() = line("pen", "M4 20 L8.5 19 L19 8.5 L15.5 5 L5 15.5 Z", "M13.5 7 L17 10.5")
    val dice get() = line("dice", "M7 4 H17 C18.7 4 20 5.3 20 7 V17 C20 18.7 18.7 20 17 20 H7 C5.3 20 4 18.7 4 17 V7 C4 5.3 5.3 4 7 4 Z", filled = listOf("M9 8 a1.1 1.1 0 1 0 0.01 0 Z", "M15 8 a1.1 1.1 0 1 0 0.01 0 Z", "M12 11 a1.1 1.1 0 1 0 0.01 0 Z", "M9 14 a1.1 1.1 0 1 0 0.01 0 Z", "M15 14 a1.1 1.1 0 1 0 0.01 0 Z"))
    val chat get() = line("chat", "M5 19 L6.3 15.4 C5.5 14.2 5 12.7 5 11.2 C5 6.9 8.6 3.5 13 3.5 C17.4 3.5 21 6.9 21 11.2 C21 15.5 17.4 19 13 19 C11.4 19 9.9 18.6 8.7 17.8 Z", "M10 9.5 C10.3 11.5 12 13.3 14 14 L15.2 12.8 L17.2 13.8")
    val back get() = line("back", "M15 5 L8 12 L15 19")
    val chev get() = line("chev", "M9 5 L16 12 L9 19")
    val plus get() = line("plus", "M12 5 V19 M5 12 H19")
    val close get() = line("close", "M6 6 L18 18 M18 6 L6 18")
    val people get() = line("people", "M9 4.8 a3.2 3.2 0 1 0 0.01 0 Z", "M3 20 C3 16.7 5.7 14 9 14 C12.3 14 15 16.7 15 20", "M16 4.6 C17.7 4.6 19.2 6 19.2 7.8 C19.2 9.6 17.7 11 16 11", "M21 20 C21 17.6 19.6 15.5 17.4 14.5")
    val bell get() = line("bell", "M6 16 V11 C6 7.7 8.7 5 12 5 C15.3 5 18 7.7 18 11 V16 L20 18 H4 Z", "M10 21 H14")
    val lens get() = line("lens", "M10 4 a6 6 0 1 0 0.01 0 Z", "M14.5 14.5 L20 20")
    val pause get() = line("pause", "M8 5 V19 M16 5 V19")
    val trash get() = line("trash", "M4 7 H20", "M9 7 V4 H15 V7", "M6 7 L7 20 H17 L18 7")
    val text get() = line("text", "M4 18 L9 6 L14 18 M5.8 14 H12.2", "M15 18 L18 11 L21 18 M15.9 16 H20.1")
    val buzz get() = line("buzz", "M8 4 H16 V20 H8 Z", "M4 9 V15 M20 9 V15")
    val share get() = line("share", "M12 15 V3.5", "M7.5 8 L12 3.5 L16.5 8", "M5 12 V19 C5 19.6 5.4 20 6 20 H18 C18.6 20 19 19.6 19 19 V12")
    val store get() = line("store", "M4 9 L5.5 4 H18.5 L20 9", "M4 9 C4 10.7 5.3 12 7 12 C8.7 12 10 10.7 10 9 C10 10.7 11.3 12 12 12 C12.7 12 14 10.7 14 9 C14 10.7 15.3 12 17 12 C18.7 12 20 10.7 20 9", "M5.5 12 V20 H18.5 V12")
    val sound get() = line("sound", "M4 9.5 H8 L13 5.5 V18.5 L8 14.5 H4 Z", "M16.5 9 C17.5 10 17.5 14 16.5 15", "M19 6.5 C21.3 9 21.3 15 19 17.5")
}
