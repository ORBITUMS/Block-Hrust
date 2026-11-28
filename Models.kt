package com.example.mobilegame

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlin.random.Random

val GAME_COLORS = listOf(
    Color(0xFF00E5FF), Color(0xFFFF5252), Color(0xFFFFD740),
    Color(0xFF69F0AE), Color(0xFFE040FB), Color(0xFFFF4081), Color(0xFF448AFF)
)

const val INFINITE_PROMO_CODE = "8888"

val PROMO_CODES: Map<String, Int> = mapOf(
    "даша" to 3,
    "алиса" to 3,
    "паша" to 3,
    "2026" to 2,
    "777" to 3,
    INFINITE_PROMO_CODE to 5,
    "инопланетяшка" to 2,
    "котик" to 2
)

data class Piece(
    val id: Int = Random.nextInt(),
    val shape: List<List<Int>>,
    val color: Color
) {
    val rows: Int get() = shape.size
    val cols: Int get() = shape[0].size
}

data class FloatingScore(
    val id: Long = System.nanoTime(),
    val text: String,
    val x: Float,
    val y: Float,
    val color: Color = Color(0xFFFFD740)
)

val spacingDp = 4.dp

enum class BlockSkin(val displayName: String, val lockHint: String = "") {
    CLASSIC("Классика"),
    GLOSSY("Глянец"),
    MONOCHROME("Монохром"),
    CUTE("Милашки"),
    NEON("Неон"),
    PIXEL("Пиксель", "Поймай глитч в Сюжете"),
    GLASS("Стекло"),
    COMIC("Комикс"),
    AURORA("Сияние", "Встреть гостя в Сюжете")
}

enum class StartMode(val displayName: String) {
    CLASSIC("Классика"),
    ARCADE("Аркада")
}

enum class Screen { MENU, GAME }

data class SavedGame(
    val board: Array<Array<Color?>>,
    val score: Int,
    val tray: List<Piece?>,
    val hasUsedRevive: Boolean,
    val comboStreak: Int = 0,
    val hasMadeMove: Boolean = false
)