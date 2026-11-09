package dev.ali.stash.glyph

import dev.ali.stash.widget.DotMatrix
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.roundToInt

/**
 * Design A for the Phone (3) Glyph Matrix (25x25 disc): an outer ring lit clockwise from the top for the share of
 * the month's money that's left, dollars left in dot digits in the middle, days left underneath.
 */
object GlyphRing {
    const val SIZE = 25
    const val BRIGHT = 255
    const val MID = 140
    const val DIM = 40
    private const val C = 12
    private const val R = 12.5
    private const val RING_INNER = 10.5

    private val small = mapOf(
        '0' to listOf("###", "#.#", "#.#", "#.#", "###"), '1' to listOf(".#.", "##.", ".#.", ".#.", "###"),
        '2' to listOf("##.", "..#", ".#.", "#..", "###"), '3' to listOf("##.", "..#", ".#.", "..#", "##."),
        '4' to listOf("#.#", "#.#", "###", "..#", "..#"), '5' to listOf("###", "#..", "##.", "..#", "##."),
        '6' to listOf("###", "#..", "###", "#.#", "###"), '7' to listOf("###", "..#", ".#.", ".#.", ".#."),
        '8' to listOf("###", "#.#", "###", "#.#", "###"), '9' to listOf("###", "#.#", "###", "..#", "###"),
        'd' to listOf("..#", "..#", "###", "#.#", "###"),
    )

    fun isDisc(x: Int, y: Int) = ((x - C) * (x - C) + (y - C) * (y - C)).toDouble() <= R * R
    fun isRing(x: Int, y: Int) = isDisc(x, y) && ((x - C) * (x - C) + (y - C) * (y - C)).toDouble() >= RING_INNER * RING_INNER

    /** Whole dollars, capped to fit: "134", "999", "-12". */
    fun label(leftCents: Long): String =
        if (leftCents < 0) "-" + minOf(-leftCents / 100, 99) else minOf(leftCents / 100, 999).toString()

    /** Brightness per LED, [row][column], 0 = off. */
    fun grid(leftCents: Long, moneyCents: Long, daysLeft: Int): Array<IntArray> {
        val g = Array(SIZE) { IntArray(SIZE) }
        val ring = (0 until SIZE).flatMap { y -> (0 until SIZE).map { x -> x to y } }.filter { (x, y) -> isRing(x, y) }
            .sortedBy { (x, y) -> (atan2((x - C).toDouble(), -(y - C).toDouble()) + 2 * PI) % (2 * PI) }
        val fraction = if (moneyCents <= 0) 0.0 else (leftCents.toDouble() / moneyCents).coerceIn(0.0, 1.0)
        val lit = (fraction * ring.size).roundToInt()
        ring.forEachIndexed { i, (x, y) -> g[y][x] = if (i < lit) BRIGHT else DIM }

        val text = label(leftCents)
        draw(g, text, { DotMatrix.glyph(it) }, C - DotMatrix.columns(text) / 2, 6, BRIGHT)
        val days = "${daysLeft.coerceIn(0, 99)}d"
        val daysWidth = days.sumOf { small.getValue(it)[0].length } + days.length - 1
        draw(g, days, { small[it] }, C - daysWidth / 2, 15, MID)
        return g
    }

    /** Row-major copy for APIs that take a flat 625-value array. */
    fun flat(grid: Array<IntArray>): IntArray = IntArray(SIZE * SIZE) { grid[it / SIZE][it % SIZE] }

    private fun draw(g: Array<IntArray>, text: String, font: (Char) -> List<String>?, x0: Int, y0: Int, value: Int) {
        var x = x0
        text.forEach { c ->
            val glyph = font(c) ?: return@forEach
            glyph.forEachIndexed { r, line ->
                line.forEachIndexed { col, cell ->
                    val gx = x + col; val gy = y0 + r
                    if (cell == '#' && gy in 0 until SIZE && gx in 0 until SIZE && isDisc(gx, gy) && !isRing(gx, gy)) g[gy][gx] = value
                }
            }
            x += glyph[0].length + 1
        }
    }
}
