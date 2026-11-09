package dev.ali.stash.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint

/** A tiny 7-row dot font for widget numbers, drawn as dots like Nothing's own widgets. */
object DotMatrix {
    private val glyphs: Map<Char, List<String>> = mapOf(
        '0' to listOf(".###.", "#...#", "#..##", "#.#.#", "##..#", "#...#", ".###."),
        '1' to listOf("..#..", ".##..", "..#..", "..#..", "..#..", "..#..", ".###."),
        '2' to listOf(".###.", "#...#", "....#", "...#.", "..#..", ".#...", "#####"),
        '3' to listOf("#####", "...#.", "..#..", "...#.", "....#", "#...#", ".###."),
        '4' to listOf("...#.", "..##.", ".#.#.", "#..#.", "#####", "...#.", "...#."),
        '5' to listOf("#####", "#....", "####.", "....#", "....#", "#...#", ".###."),
        '6' to listOf("..##.", ".#...", "#....", "####.", "#...#", "#...#", ".###."),
        '7' to listOf("#####", "....#", "...#.", "..#..", ".#...", ".#...", ".#..."),
        '8' to listOf(".###.", "#...#", "#...#", ".###.", "#...#", "#...#", ".###."),
        '9' to listOf(".###.", "#...#", "#...#", ".####", "....#", "...#.", ".##.."),
        '$' to listOf("..#..", ".####", "#.#..", ".###.", "..#.#", "####.", "..#.."),
        '.' to listOf(".", ".", ".", ".", ".", ".", "#"),
        ',' to listOf("..", "..", "..", "..", "..", ".#", "#."),
        '-' to listOf("....", "....", "....", "####", "....", "....", "...."),
        '%' to listOf("##...", "##..#", "...#.", "..#..", ".#...", "#..##", "...##"),
        ' ' to listOf("..", "..", "..", "..", "..", "..", ".."),
    )

    fun glyph(c: Char): List<String>? = glyphs[c]

    /** Dot columns needed for [text], with one empty column between characters. */
    fun columns(text: String): Int {
        val widths = text.mapNotNull { glyphs[it]?.first()?.length }
        return widths.sum() + (widths.size - 1).coerceAtLeast(0)
    }

    fun render(text: String, dotPx: Int, gapPx: Int, color: Int): Bitmap {
        val pitch = dotPx + gapPx
        val bmp = Bitmap.createBitmap(maxOf(1, columns(text) * pitch), 7 * pitch, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
        val r = dotPx / 2f
        var x = 0
        text.forEach { c ->
            val g = glyphs[c] ?: return@forEach
            g.forEachIndexed { row, line ->
                line.forEachIndexed { col, cell ->
                    if (cell == '#') canvas.drawCircle((x + col) * pitch + r, row * pitch + r, r, paint)
                }
            }
            x += g.first().length + 1
        }
        return bmp
    }
}
