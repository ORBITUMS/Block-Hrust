package com.example.mobilegame

import androidx.compose.ui.graphics.Color
import kotlin.random.Random

private val BASE_SHAPES: List<List<List<Int>>> = listOf(
    listOf(listOf(1)), listOf(listOf(1, 1)), listOf(listOf(1), listOf(1)),
    listOf(listOf(1, 1, 1)), listOf(listOf(1), listOf(1), listOf(1)),
    listOf(listOf(1, 1, 1, 1)), listOf(listOf(1), listOf(1), listOf(1), listOf(1)),
    listOf(listOf(1, 1), listOf(1, 1)),
    listOf(listOf(0, 1), listOf(1, 0)), listOf(listOf(1, 0), listOf(0, 1)),
    listOf(listOf(1, 1, 1), listOf(0, 1, 0)), listOf(listOf(0, 1, 0), listOf(1, 1, 1)),
    listOf(listOf(1, 0), listOf(1, 1), listOf(1, 0)), listOf(listOf(0, 1), listOf(1, 1), listOf(0, 1)),
    listOf(listOf(1, 1, 1), listOf(1, 0, 0)), listOf(listOf(1, 1, 1), listOf(0, 0, 1)),
    listOf(listOf(1, 0), listOf(1, 0), listOf(1, 1)), listOf(listOf(0, 1), listOf(0, 1), listOf(1, 1)),
    listOf(listOf(1, 1), listOf(1, 0), listOf(1, 0)), listOf(listOf(1, 1), listOf(0, 1), listOf(0, 1)),
    listOf(listOf(1, 1, 0), listOf(0, 1, 1)), listOf(listOf(0, 1, 1), listOf(1, 1, 0)),
    listOf(listOf(1, 0), listOf(1, 1), listOf(0, 1)), listOf(listOf(0, 1), listOf(1, 1), listOf(1, 0)),
    listOf(listOf(1, 1, 1), listOf(1, 1, 1), listOf(1, 1, 1))
)

private val RARE_SHAPES: List<List<List<Int>>> = listOf(
    listOf(listOf(1, 1, 1), listOf(1, 1, 1)),
    listOf(listOf(1, 1), listOf(1, 1), listOf(1, 1))
)

private val CROSS_SHAPE = listOf(listOf(0, 1, 0), listOf(1, 1, 1), listOf(0, 1, 0))

private const val RARE_SHAPE_CHANCE = 0.04f
private const val CROSS_CHANCE = 0.005f

private fun pickRandomRareShape(): List<List<Int>>? {
    val r = Random.nextFloat()
    return when {
        r < CROSS_CHANCE -> CROSS_SHAPE
        r < CROSS_CHANCE + RARE_SHAPE_CHANCE -> RARE_SHAPES.random()
        else -> null
    }
}

fun changeBoardColors(board: Array<Array<Color?>>, isRandom: Boolean): Array<Array<Color?>> {
    val newBoard = Array(8) { arrayOfNulls<Color>(8) }
    for (r in 0 until 8) {
        for (c in 0 until 8) {
            val currentColor = board[r][c]
            if (currentColor != null) {
                if (isRandom) {
                    newBoard[r][c] = GAME_COLORS.random()
                } else {
                    val currentIndex = GAME_COLORS.indexOf(currentColor)
                    newBoard[r][c] = if (currentIndex != -1) {
                        GAME_COLORS[(currentIndex + 1) % GAME_COLORS.size]
                    } else {
                        GAME_COLORS.random()
                    }
                }
            }
        }
    }
    return newBoard
}

fun clearLinesWithCoords(board: Array<Array<Color?>>): Triple<Array<Array<Color?>>, Int, Set<Pair<Int, Int>>> {
    val clearedCoords = mutableSetOf<Pair<Int, Int>>()
    val fullRows = mutableListOf<Int>()
    val fullCols = mutableListOf<Int>()

    for (r in 0 until 8) if (board[r].all { it != null }) fullRows.add(r)
    for (c in 0 until 8) if ((0 until 8).all { board[it][c] != null }) fullCols.add(c)

    val totalLinesCleared = fullRows.size + fullCols.size

    if (totalLinesCleared > 0) {
        for (r in fullRows) for (c in 0 until 8) clearedCoords.add(Pair(r, c))
        for (c in fullCols) for (r in 0 until 8) clearedCoords.add(Pair(r, c))
    }

    val newBoard = Array(8) { arrayOfNulls<Color>(8) }
    for (r in 0 until 8) {
        for (c in 0 until 8) {
            if (!clearedCoords.contains(Pair(r, c))) newBoard[r][c] = board[r][c]
        }
    }
    return Triple(newBoard, totalLinesCleared, clearedCoords)
}

fun getPreviewClearingCells(
    board: Array<Array<Color?>>,
    piece: Piece,
    row: Int,
    col: Int
): Set<Pair<Int, Int>> {
    if (!canPlacePiece(board, piece, row, col)) return emptySet()

    fun willBeFilled(r: Int, c: Int): Boolean {
        if (board[r][c] != null) return true
        val pr = r - row
        val pc = c - col
        return pr in 0 until piece.rows && pc in 0 until piece.cols && piece.shape[pr][pc] == 1
    }

    val cells = mutableSetOf<Pair<Int, Int>>()
    for (r in 0 until 8) {
        if ((0 until 8).all { c -> willBeFilled(r, c) }) {
            for (c in 0 until 8) cells.add(r to c)
        }
    }
    for (c in 0 until 8) {
        if ((0 until 8).all { r -> willBeFilled(r, c) }) {
            for (r in 0 until 8) cells.add(r to c)
        }
    }
    return cells
}

fun isBoardEmpty(board: Array<Array<Color?>>): Boolean {
    for (r in 0 until 8) {
        for (c in 0 until 8) {
            if (board[r][c] != null) return false
        }
    }
    return true
}

fun calculateLineClearPoints(linesCleared: Int, comboStreak: Int, isAllClear: Boolean): Int {
    if (linesCleared <= 0) return 0
    val base = when (linesCleared) {
        1 -> 10
        2 -> 25
        3 -> 45
        else -> linesCleared * 20
    }
    val multiplier = comboStreak.coerceAtLeast(1)
    val allClearBonus = if (isAllClear) 100 else 0
    return base * multiplier + allClearBonus
}

fun canAnyPieceBePlaced(board: Array<Array<Color?>>, pieces: List<Piece?>): Boolean {
    for (piece in pieces.filterNotNull()) {
        for (r in 0 until 8) {
            for (c in 0 until 8) {
                if (canPlacePiece(board, piece, r, c)) return true
            }
        }
    }
    return false
}

fun generateTray(colors: List<Color>, freeCells: Int): List<Piece?> {
    val basicShapes = BASE_SHAPES.toMutableList()
    if (freeCells < 32) {
        repeat(3) { basicShapes.add(listOf(listOf(1))) }
    }
    return List(3) {
        val shape = pickRandomRareShape() ?: basicShapes.random()
        Piece(shape = shape, color = colors.random())
    }
}

fun generateArcadeBoard(): Array<Array<Color?>> {
    val b = Array(8) { arrayOfNulls<Color>(8) }

    val linesCount = Random.nextInt(2, 4)
    repeat(linesCount) {
        val horizontal = Random.nextBoolean()
        val lineIdx = Random.nextInt(8)
        val length = Random.nextInt(5, 8)
        val start = Random.nextInt(0, 9 - length)
        val color = GAME_COLORS.random()
        for (i in start until start + length) {
            if (horizontal) b[lineIdx][i] = color else b[i][lineIdx] = color
        }
    }

    val clustersCount = Random.nextInt(1, 3)
    repeat(clustersCount) {
        val h = Random.nextInt(2, 4)
        val w = Random.nextInt(2, 4)
        val r0 = Random.nextInt(0, 9 - h)
        val c0 = Random.nextInt(0, 9 - w)
        val color = GAME_COLORS.random()
        for (r in r0 until r0 + h) {
            for (c in c0 until c0 + w) {
                b[r][c] = color
            }
        }
    }

    for (r in 0 until 8) {
        if (b[r].all { it != null }) b[r][Random.nextInt(8)] = null
    }
    for (c in 0 until 8) {
        if ((0 until 8).all { b[it][c] != null }) b[Random.nextInt(8)][c] = null
    }

    return b
}

private fun evaluatePlacement(
    board: Array<Array<Color?>>,
    rowCounts: IntArray,
    colCounts: IntArray,
    piece: Piece,
    pieceRowCounts: IntArray,
    pieceColCounts: IntArray,
    row: Int,
    col: Int
): Int {
    var linesCleared = 0
    var nearFullBonus = 0

    for (pr in 0 until piece.rows) {
        val added = pieceRowCounts[pr]
        if (added > 0) {
            val newCount = rowCounts[row + pr] + added
            if (newCount == 8) linesCleared++
            else if (newCount >= 6) nearFullBonus += (newCount - 5) * 8
        }
    }
    for (pc in 0 until piece.cols) {
        val added = pieceColCounts[pc]
        if (added > 0) {
            val newCount = colCounts[col + pc] + added
            if (newCount == 8) linesCleared++
            else if (newCount >= 6) nearFullBonus += (newCount - 5) * 8
        }
    }

    var touchBonus = 0
    var cellsCount = 0
    for (pr in 0 until piece.rows) {
        for (pc in 0 until piece.cols) {
            if (piece.shape[pr][pc] == 1) {
                cellsCount++
                val r = row + pr
                val c = col + pc
                if (r == 0 || board[r - 1][c] != null) touchBonus += 6
                if (r == 7 || board[r + 1][c] != null) touchBonus += 6
                if (c == 0 || board[r][c - 1] != null) touchBonus += 6
                if (c == 7 || board[r][c + 1] != null) touchBonus += 6
            }
        }
    }

    return linesCleared * 250 + touchBonus + nearFullBonus + cellsCount * 3 + Random.nextInt(12)
}

fun generateSolvableTray(currentBoard: Array<Array<Color?>>): List<Piece?> {
    var simBoard = currentBoard.map { it.clone() }.toTypedArray()
    val result = mutableListOf<Piece>()
    val rowCounts = IntArray(8)
    val colCounts = IntArray(8)

    repeat(3) {
        rowCounts.fill(0)
        colCounts.fill(0)
        for (r in 0 until 8) {
            var rc = 0
            for (c in 0 until 8) {
                if (simBoard[r][c] != null) {
                    rc++
                    colCounts[c]++
                }
            }
            rowCounts[r] = rc
        }

        var bestPiece: Piece? = null
        var bestPos: Pair<Int, Int>? = null
        var bestScore = -1

        val candidates = BASE_SHAPES.shuffled().take(18).toMutableList()
        pickRandomRareShape()?.let { candidates.add(it) }
        if (Random.nextFloat() < RARE_SHAPE_CHANCE) {
            candidates.add(RARE_SHAPES.random())
        }

        for (shape in candidates) {
            val piece = Piece(shape = shape, color = GAME_COLORS.random())
            val pieceRowCounts = IntArray(piece.rows)
            val pieceColCounts = IntArray(piece.cols)
            for (pr in 0 until piece.rows) {
                for (pc in 0 until piece.cols) {
                    if (shape[pr][pc] == 1) {
                        pieceRowCounts[pr]++
                        pieceColCounts[pc]++
                    }
                }
            }

            for (r in 0..(8 - piece.rows)) {
                for (c in 0..(8 - piece.cols)) {
                    if (canPlacePiece(simBoard, piece, r, c)) {
                        val moveScore = evaluatePlacement(
                            simBoard, rowCounts, colCounts,
                            piece, pieceRowCounts, pieceColCounts, r, c
                        )
                        if (moveScore > bestScore) {
                            bestScore = moveScore
                            bestPiece = piece
                            bestPos = r to c
                        }
                    }
                }
            }
        }

        if (bestPiece != null && bestPos != null) {
            result.add(bestPiece)
            val nextBoard = simBoard.map { it.clone() }.toTypedArray()
            placePiece(nextBoard, bestPiece, bestPos.first, bestPos.second)
            simBoard = clearLinesWithCoords(nextBoard).first
        } else {
            result.add(Piece(shape = listOf(listOf(1)), color = GAME_COLORS.random()))
        }
    }

    return result.shuffled()
}

fun canPlacePiece(board: Array<Array<Color?>>, piece: Piece, row: Int, col: Int): Boolean {
    if (row < 0 || col < 0 || row + piece.rows > 8 || col + piece.cols > 8) return false
    for (r in 0 until piece.rows) {
        for (c in 0 until piece.cols) {
            if (piece.shape[r][c] == 1 && board[row + r][col + c] != null) return false
        }
    }
    return true
}

fun placePiece(board: Array<Array<Color?>>, piece: Piece, row: Int, col: Int) {
    for (r in 0 until piece.rows) {
        for (c in 0 until piece.cols) {
            if (piece.shape[r][c] == 1) board[row + r][col + c] = piece.color
        }
    }
}

fun isCellInPreview(r: Int, c: Int, pr: Int, pc: Int, piece: Piece): Boolean {
    if (pr == -1 || pc == -1) return false
    val relR = r - pr
    val relC = c - pc
    return relR in 0 until piece.rows && relC in 0 until piece.cols && piece.shape[relR][relC] == 1
}