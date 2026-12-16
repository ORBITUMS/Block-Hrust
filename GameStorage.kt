package com.example.mobilegame

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb


class GameStorage(context: Context) {
    private val prefs = context.getSharedPreferences("game_prefs", Context.MODE_PRIVATE)

    fun resetAllData() {
        prefs.edit().clear().apply()
    }
    var isRandomColor: Boolean
        get() = prefs.getBoolean("random_color", true)
        set(value) = prefs.edit().putBoolean("random_color", value).apply()

    var isDarkTheme: Boolean
        get() = prefs.getBoolean("dark_theme", true)
        set(value) = prefs.edit().putBoolean("dark_theme", value).apply()

    var noSound: Boolean
        get() = prefs.getBoolean("no_sound", false)
        set(value) = prefs.edit().putBoolean("no_sound", value).apply()
    var noSfx: Boolean
        get() = prefs.getBoolean("no_sfx", false)
        set(value) = prefs.edit().putBoolean("no_sfx", value).apply()
    var isRandomBg: Boolean
        get() = prefs.getBoolean("random_bg", true)
        set(value) = prefs.edit().putBoolean("random_bg", value).apply()

    var isTrayAnimEnabled: Boolean
        get() = prefs.getBoolean("tray_anim", true)
        set(value) = prefs.edit().putBoolean("tray_anim", value).apply()

    var isTrayPetEnabled: Boolean
        get() = prefs.getBoolean("tray_pet_enabled", false)
        set(value) = prefs.edit().putBoolean("tray_pet_enabled", value).apply()
    var isFallingBgEnabled: Boolean
        get() = prefs.getBoolean("falling_bg", true)
        set(value) = prefs.edit().putBoolean("falling_bg", value).apply()

    var fallingBgSpeed: Float
        get() = prefs.getFloat("falling_bg_speed", 1f)
        set(value) = prefs.edit().putFloat("falling_bg_speed", value).apply()

    var blockSkin: BlockSkin
        get() = runCatching {
            BlockSkin.valueOf(prefs.getString("block_skin", "CLASSIC") ?: "CLASSIC")
        }.getOrDefault(BlockSkin.CLASSIC)
        set(value) = prefs.edit().putString("block_skin", value.name).apply()

    var startMode: StartMode
        get() = runCatching {
            StartMode.valueOf(prefs.getString("start_mode", "CLASSIC") ?: "CLASSIC")
        }.getOrDefault(StartMode.CLASSIC)
        set(value) = prefs.edit()
            .putString("start_mode", value.name)
            .putBoolean("has_saved_game", false)
            .putBoolean("has_used_revive", false)
            .putBoolean("has_made_move", false)
            .apply()

    var isStoryMode: Boolean
        get() = prefs.getBoolean("is_story_mode", false)
        set(value) = prefs.edit()
            .putBoolean("is_story_mode", value)
            .putBoolean("has_saved_game", false)
            .putBoolean("has_used_revive", false)
            .putBoolean("has_made_move", false)
            .apply()

    var isEndlessMode: Boolean
        get() = prefs.getBoolean("is_endless_mode", false)
        set(value) = prefs.edit()
            .putBoolean("is_endless_mode", value)
            .putBoolean("has_saved_game", false)
            .putBoolean("has_used_revive", false)
            .putBoolean("has_made_move", false)
            .apply()

    var highScore: Int
        get() = prefs.getInt("high_score", 0)
        set(value) = prefs.edit().putInt("high_score", value).apply()

    var bestScoreRevive: Int
        get() = prefs.getInt("best_score_revive", 0)
        set(value) = prefs.edit().putInt("best_score_revive", value).apply()

    var bestScoreNoRevive: Int
        get() = prefs.getInt("best_score_no_revive", 0)
        set(value) = prefs.edit().putInt("best_score_no_revive", value).apply()

    var bestScoreEndless: Int
        get() = prefs.getInt("best_score_endless", 0)
        set(value) = prefs.edit().putInt("best_score_endless", value).apply()

    var totalRevivesSpent: Int
        get() = prefs.getInt("total_revives_spent", 0)
        set(value) = prefs.edit().putInt("total_revives_spent", value).apply()

    var totalPlayTime: Long
        get() = prefs.getLong("total_play_time", 0L)
        set(value) = prefs.edit().putLong("total_play_time", value).apply()

    var lives: Int
        get() = prefs.getInt("lives", 0)
        set(value) = prefs.edit().putInt("lives", value).apply()

    // --- Скины ---
    var auroraSkinUnlocked: Boolean
        get() = prefs.getBoolean("aurora_skin_unlocked", false)
        set(value) = prefs.edit().putBoolean("aurora_skin_unlocked", value).apply()
    var diamondSkinUnlocked: Boolean
        get() = prefs.getBoolean("diamond_skin_unlocked", false)
        set(value) = prefs.edit().putBoolean("diamond_skin_unlocked", value).apply()

    var selectedPetSkin: PetSkin
        get() = runCatching {
            PetSkin.valueOf(prefs.getString("selected_pet_skin", "CLASSIC") ?: "CLASSIC")
        }.getOrDefault(PetSkin.CLASSIC)
        set(value) = prefs.edit().putString("selected_pet_skin", value.name).apply()

    fun getUnlockedPetSkins(): Set<PetSkin> {
        val saved = prefs.getStringSet("unlocked_pet_skins", emptySet()) ?: emptySet()
        val result = mutableSetOf(PetSkin.CLASSIC)
        saved.forEach { name ->
            runCatching { result.add(PetSkin.valueOf(name)) }
        }
        return result
    }

    fun unlockPetSkin(skin: PetSkin) {
        val current = prefs.getStringSet("unlocked_pet_skins", emptySet())?.toMutableSet() ?: mutableSetOf()
        current.add(skin.name)
        prefs.edit().putStringSet("unlocked_pet_skins", current).apply()
    }

    var bankPoints: Int
        get() = prefs.getInt("bank_points", 0)
        set(value) = prefs.edit().putInt("bank_points", value).apply()

    var hasOpenedShopTable: Boolean
        get() = prefs.getBoolean("has_opened_shop_table", false)
        set(value) = prefs.edit().putBoolean("has_opened_shop_table", value).apply()

    var pixelSkinUnlocked: Boolean
        get() = prefs.getBoolean("pixel_skin_unlocked", false)
        set(value) = prefs.edit().putBoolean("pixel_skin_unlocked", value).apply()

    // --- Инопланетянин ---
    var hasAlienVisited: Boolean
        get() = prefs.getBoolean("has_alien_visited", false)
        set(value) = prefs.edit().putBoolean("has_alien_visited", value).apply()

    val hasUnfinishedGame: Boolean
        get() = prefs.getBoolean("has_saved_game", false) && prefs.getBoolean("has_made_move", false)

    val savedScore: Int
        get() = if (hasUnfinishedGame) prefs.getInt("saved_score", 0) else 0

    fun getBestScoreForMode(isEndlessMode: Boolean, hasUsedRevive: Boolean): Int {
        return when {
            isEndlessMode -> bestScoreEndless
            hasUsedRevive -> bestScoreRevive
            else -> bestScoreNoRevive
        }
    }

    fun updateBestScore(score: Int, isEndlessMode: Boolean, hasUsedRevive: Boolean): Int {
        if (score > highScore) {
            highScore = score
        }
        return when {
            isEndlessMode -> {
                if (score > bestScoreEndless) bestScoreEndless = score
                bestScoreEndless
            }
            hasUsedRevive -> {
                if (score > bestScoreRevive) bestScoreRevive = score
                bestScoreRevive
            }
            else -> {
                if (score > bestScoreNoRevive) bestScoreNoRevive = score
                bestScoreNoRevive
            }
        }
    }

    // --- Одноразовые промокоды ---
    fun isPromoCodeUsed(code: String): Boolean {
        val used = prefs.getStringSet("used_promos", emptySet()) ?: emptySet()
        return used.contains(code.trim().lowercase())
    }

    fun markPromoCodeUsed(code: String) {
        val current = prefs.getStringSet("used_promos", emptySet())?.toMutableSet() ?: mutableSetOf()
        current.add(code.trim().lowercase())
        prefs.edit().putStringSet("used_promos", current).apply()
    }
    fun resetPromoCodesKeeping(codeToKeep: String) {
        prefs.edit()
            .putStringSet("used_promos", setOf(codeToKeep.trim().lowercase()))
            .apply()
    }

    fun clearSavedGame() {
        prefs.edit()
            .putBoolean("has_saved_game", false)
            .putBoolean("has_used_revive", false)
            .putBoolean("has_made_move", false)
            .putInt("saved_combo", 0)
            .putInt("saved_banked_score", 0)
            .remove("saved_specials")
            .apply()
    }

    fun saveGameState(
        board: Array<Array<Color?>>,
        score: Int,
        trayPieces: List<Piece?>,
        isGameOver: Boolean,
        hasUsedRevive: Boolean,
        comboStreak: Int,
        hasMadeMove: Boolean,
        bankedScore: Int = 0,
        specialCells: Map<Pair<Int, Int>, SpecialCell> = emptyMap()
    ) {
        if (isGameOver || !hasMadeMove) {
            clearSavedGame()
            return
        }
        val boardStr = board.joinToString(";") { row ->
            row.joinToString(",") { it?.toArgb()?.toString() ?: "null" }
        }
        val trayStr = trayPieces.joinToString(";") { piece ->
            if (piece == null) "null"
            else {
                val shapeStr = piece.shape.joinToString("|") { it.joinToString(",") }
                "$shapeStr:${piece.color.toArgb()}"
            }
        }
        val specialsStr = specialCells.entries.joinToString(";") { (coord, cell) ->
            "${coord.first},${coord.second},${cell.type.name},${cell.movesLeft}"
        }
        prefs.edit()
            .putBoolean("has_saved_game", true)
            .putBoolean("has_used_revive", hasUsedRevive)
            .putBoolean("has_made_move", hasMadeMove)
            .putInt("saved_score", score)
            .putInt("saved_combo", comboStreak)
            .putInt("saved_banked_score", bankedScore)
            .putString("saved_board", boardStr)
            .putString("saved_tray", trayStr)
            .putString("saved_specials", specialsStr)
            .apply()
    }

    fun loadGameState(): SavedGame? {
        if (!prefs.getBoolean("has_saved_game", false)) return null
        val boardStr = prefs.getString("saved_board", null) ?: return null
        val trayStr = prefs.getString("saved_tray", null) ?: return null
        val score = prefs.getInt("saved_score", 0)
        val hasUsedRevive = prefs.getBoolean("has_used_revive", false)
        val comboStreak = prefs.getInt("saved_combo", 0)
        val hasMadeMove = prefs.getBoolean("has_made_move", false)
        val bankedScore = prefs.getInt("saved_banked_score", 0)
        val specialsStr = prefs.getString("saved_specials", "") ?: ""

        val board = Array(8) { arrayOfNulls<Color>(8) }
        return try {
            val rows = boardStr.split(";")
            if (rows.size < 8) return null
            for (r in 0 until 8) {
                val cols = rows[r].split(",")
                if (cols.size < 8) return null
                for (c in 0 until 8) {
                    if (cols[c] != "null") board[r][c] = Color(cols[c].toInt())
                }
            }
            val trayPieces = mutableListOf<Piece?>()
            if (trayStr.isNotEmpty()) {
                val pieces = trayStr.split(";")
                for (p in pieces) {
                    if (p == "null") trayPieces.add(null)
                    else {
                        val parts = p.split(":")
                        val shape = parts[0].split("|").map { row -> row.split(",").map { it.toInt() } }
                        val color = Color(parts[1].toInt())
                        trayPieces.add(Piece(shape = shape, color = color))
                    }
                }
            }
            if (trayPieces.isEmpty() || trayPieces.all { it == null }) return null

            val specials = mutableMapOf<Pair<Int, Int>, SpecialCell>()
            if (specialsStr.isNotEmpty()) {
                specialsStr.split(";").forEach { entry ->
                    val parts = entry.split(",")
                    if (parts.size == 4) {
                        val r = parts[0].toIntOrNull()
                        val c = parts[1].toIntOrNull()
                        val type = runCatching { SpecialCellType.valueOf(parts[2]) }.getOrNull()
                        val moves = parts[3].toIntOrNull()
                        if (r != null && c != null && type != null && moves != null &&
                            r in 0 until 8 && c in 0 until 8 && board[r][c] != null
                        ) {
                            specials[r to c] = SpecialCell(type, moves)
                        }
                    }
                }
            }

            SavedGame(board, score, trayPieces, hasUsedRevive, comboStreak, hasMadeMove, bankedScore, specials)
        } catch (e: Exception) {
            null
        }
    }

    var achievementStyle: AchievementStyle
        get() = runCatching {
            AchievementStyle.valueOf(prefs.getString("achievement_style", "MACOS") ?: "MACOS")
        }.getOrDefault(AchievementStyle.MACOS)
        set(value) = prefs.edit().putString("achievement_style", value.name).apply()

    var petPetsCount: Int
        get() = prefs.getInt("pet_pets_count", 0)
        set(value) = prefs.edit().putInt("pet_pets_count", value).apply()

    fun getUnlockedAchievements(): Set<String> {
        return prefs.getStringSet("unlocked_achievements", emptySet())?.toSet() ?: emptySet()
    }

    fun unlockAchievement(id: String): Boolean {
        val current = prefs.getStringSet("unlocked_achievements", emptySet())?.toMutableSet() ?: mutableSetOf()
        if (id in current) return false
        current.add(id)
        prefs.edit().putStringSet("unlocked_achievements", current).apply()
        return true
    }

}