package com.tft.positionhelper

import android.graphics.PointF
import kotlin.random.Random

data class HexCell(val row: Int, val col: Int)

data class BoardPreset(
    val id: String,
    val name: String,
    val occupiedCells: MutableList<HexCell> = mutableListOf()
)

object BoardCalculator {
    var topLeft = PointF(0.285f, 0.435f)
    var topRight = PointF(0.685f, 0.435f)
    var bottomLeft = PointF(0.265f, 0.725f)
    var bottomRight = PointF(0.715f, 0.725f)

    fun getCellPixel(row: Int, col: Int, screenWidth: Int, screenHeight: Int): PointF {
        val rowRatio = row / 3.0f
        val hexShift = if (row % 2 == 1) 0.5f else 0.0f
        val colRatio = (col + hexShift) / 6.5f

        val leftX = topLeft.x + (bottomLeft.x - topLeft.x) * rowRatio
        val rightX = topRight.x + (bottomRight.x - topRight.x) * rowRatio
        val normX = leftX + (rightX - leftX) * colRatio

        val topY = topLeft.y + (topRight.y - topLeft.y) * colRatio
        val bottomY = bottomLeft.y + (bottomRight.y - bottomLeft.y) * colRatio
        val normY = topY + (bottomY - topY) * rowRatio

        val jitterX = Random.nextInt(-6, 7)
        val jitterY = Random.nextInt(-6, 7)

        return PointF(normX * screenWidth + jitterX, normY * screenHeight + jitterY)
    }

    fun generateSwapMoves(current: List<HexCell>, target: List<HexCell>): List<Pair<HexCell, HexCell>> {
        val moves = mutableListOf<Pair<HexCell, HexCell>>()
        val simBoard = current.toMutableList()
        val count = minOf(simBoard.size, target.size)

        for (i in 0 until count) {
            val fromCell = simBoard[i]
            val toCell = target[i]
            if (fromCell != toCell) {
                moves.add(Pair(fromCell, toCell))
                val occupantAtTargetIndex = simBoard.indexOf(toCell)
                simBoard[i] = toCell
                if (occupantAtTargetIndex != -1) {
                    simBoard[occupantAtTargetIndex] = fromCell
                }
            }
        }
        return moves
    }

    fun mirrorCells(cells: List<HexCell>): List<HexCell> {
        return cells.map { HexCell(it.row, 6 - it.col) }
    }
}
