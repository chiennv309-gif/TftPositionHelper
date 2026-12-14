package com.tft.positionhelper

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.graphics.PointF
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import kotlin.random.Random

class TftSwipeAccessibilityService : AccessibilityService() {

    companion object {
        var instance: TftSwipeAccessibilityService? = null
    }

    private val handler = Handler(Looper.getMainLooper())

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}

    override fun onInterrupt() {}

    override fun onDestroy() {
        super.onDestroy()
        instance = null
    }

    fun executeMoves(moves: List<Pair<PointF, PointF>>, index: Int = 0) {
        if (index >= moves.size) return

        val (start, end) = moves[index]
        val path = Path().apply {
            moveTo(start.x, start.y)
            val midX = (start.x + end.x) / 2f + Random.nextInt(-18, 19)
            val midY = (start.y + end.y) / 2f + Random.nextInt(-18, 19)
            quadTo(midX, midY, end.x, end.y)
        }

        val duration = Random.nextLong(110, 146)
        val stroke = GestureDescription.StrokeDescription(path, 0L, duration)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()

        dispatchGesture(gesture, object : GestureResultCallback() {
            override fun onCompleted(gestureDescription: GestureDescription?) {
                val pause = Random.nextLong(35, 61)
                handler.postDelayed({
                    executeMoves(moves, index + 1)
                }, pause)
            }
        }, null)
    }
}
