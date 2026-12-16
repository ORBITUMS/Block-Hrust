package com.example.mobilegame

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlin.random.Random

val GAME_COLORS = listOf(
    Color(0xFF00E5FF), Color(0xFFFF5252), Color(0xFFFFD740),
    Color(0xFF69F0AE), Color(0xFFE040FB), Color(0xFFFF4081), Color(0xFF448AFF)
)
const val INFINITE_PROMO_CODE = "2022"
const val RESET_PROMO_CODE = "0000"
const val SECRET_PROMO_RESET_CODE = "4321"
const val ADMIN_PROMO_CODE = "7070"

data class PromoReward(
    val lives: Int = 0,
    val points: Int = 0,
    val resetAll: Boolean = false,
    val resetPromos: Boolean = false,
    val openAdmin: Boolean = false
)

val PROMO_CODES: Map<String, PromoReward> = mapOf(
    "даша" to PromoReward(lives = 3),
    "алиса" to PromoReward(lives = 3),
    "паша" to PromoReward(lives = 3),
    "соня" to PromoReward(lives = 3),
    "инна" to PromoReward(lives = 3),
    "2026" to PromoReward(lives = 2),
    "777" to PromoReward(lives = 3),
    INFINITE_PROMO_CODE to PromoReward(lives = 5, points = 10_000),
    "инопланетяшка" to PromoReward(lives = 2),
    "котик" to PromoReward(points = 10_000),
    SECRET_PROMO_RESET_CODE to PromoReward(points = 2_500, resetPromos = true),
    RESET_PROMO_CODE to PromoReward(resetAll = true),
    ADMIN_PROMO_CODE to PromoReward(openAdmin = true)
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


enum class PetSkin(val displayName: String, val price: Int, val subtitle: String) {
    CLASSIC("Обычный", 0, "Космический пушистик"),
    PIXEL("Пиксельный", 5_000, "Ретро 8-бит"),
    ASTRONAUT("Космонавт", 10_000, "В стеклянном шлеме"),
    GOLDEN("Золотой", 30_000, "С короной и блеском")
}

enum class BlockSkin(val displayName: String, val lockHint: String = "") {
    CLASSIC("Классика"),
    GLOSSY("Глянец"),
    MONOCHROME("Монохром"),
    CUTE("Милашки"),
    NEON("Неон"),
    PIXEL("Пиксель", "Поймай глитч в Сюжете"),
    GLASS("Стекло"),
    COMIC("Комикс"),
    AURORA("Сияние", "Встреть гостя в Сюжете"),
    DIAMOND("Алмаз", "Купить в лавке")
}

enum class StartMode(val displayName: String) {
    CLASSIC("Классика"),
    ARCADE("Аркада")
}

enum class Screen { MENU, GAME, SHOP }

data class SavedGame(
    val board: Array<Array<Color?>>,
    val score: Int,
    val tray: List<Piece?>,
    val hasUsedRevive: Boolean,
    val comboStreak: Int = 0,
    val hasMadeMove: Boolean = false,
    val bankedScore: Int = 0,
    val specialCells: Map<Pair<Int, Int>, SpecialCell> = emptyMap()
)

enum class AchievementStyle(val displayName: String) {
    MINECRAFT("Minecraft"),
    MACOS("Обычный")
}
enum class SpecialCellType { FROZEN, STAR }

data class SpecialCell(
    val type: SpecialCellType,
    val movesLeft: Int = 5
)