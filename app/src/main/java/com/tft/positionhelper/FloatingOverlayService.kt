package com.tft.positionhelper

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.PointF
import android.os.Build
import android.os.IBinder
import android.util.DisplayMetrics
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Toast
import androidx.core.app.NotificationCompat

class FloatingOverlayService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var overlayView: LinearLayout
    private var currentActivePresetIndex = 0
    private var presets: List<BoardPreset> = emptyList()

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        startForegroundNotification()
        presets = PresetStorage.loadPresets(this)
        setupOverlay()
    }

    private fun startForegroundNotification() {
        val channelId = "tft_overlay_channel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(channelId, "TFT Helper Overlay", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
        val notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle("TFT Position Helper đang chạy")
            .setContentText("Chạm vào thanh nổi để đảo vị trí")
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .build()
        startForeground(101, notification)
    }

    private fun setupOverlay() {
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        overlayView = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.parseColor("#CC1A1A2E"))
            setPadding(12, 8, 12, 8)
        }

        val btnDrag = createMiniButton("⠿", "#4E4E6A")
        overlayView.addView(btnDrag)

        val btnMirror = createMiniButton("⇄ Đảo Cánh", "#E94560")
        btnMirror.setOnClickListener { triggerMirror() }
        overlayView.addView(btnMirror)

        presets.forEachIndexed { index, preset ->
            val btnPreset = createMiniButton(preset.name, "#0F3460")
            btnPreset.setOnClickListener { triggerPresetSwitch(index) }
            overlayView.addView(btnPreset)
        }

        val btnClose = createMiniButton("✕", "#333333")
        btnClose.setOnClickListener { stopSelf() }
        overlayView.addView(btnClose)

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 120
            y = 40
        }

        btnDrag.setOnTouchListener(object : View.OnTouchListener {
            private var initialX = 0
            private var initialY = 0
            private var initialTouchX = 0f
            private var initialTouchY = 0f

            override fun onTouch(v: View?, event: MotionEvent): Boolean {
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        initialX = params.x
                        initialY = params.y
                        initialTouchX = event.rawX
                        initialTouchY = event.rawY
                        return true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        params.x = initialX + (event.rawX - initialTouchX).toInt()
                        params.y = initialY + (event.rawY - initialTouchY).toInt()
                        windowManager.updateViewLayout(overlayView, params)
                        return true
                    }
                }
                return false
            }
        })

        windowManager.addView(overlayView, params)
    }

    private fun createMiniButton(label: String, hexColor: String): Button {
        return Button(this).apply {
            text = label
            textSize = 11f
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor(hexColor))
            setPadding(16, 4, 16, 4)
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                84
            ).apply { setMargins(6, 0, 6, 0) }
            layoutParams = lp
        }
    }

    private fun triggerPresetSwitch(targetIndex: Int) {
        val service = TftSwipeAccessibilityService.instance
        if (service == null) {
            Toast.makeText(this, "Chưa bật quyền Trợ năng (Accessibility)!", Toast.LENGTH_SHORT).show()
            return
        }
        if (presets.isEmpty() || targetIndex >= presets.size) return

        val currentCells = presets[currentActivePresetIndex].occupiedCells
        val targetCells = presets[targetIndex].occupiedCells
        val swapPairs = BoardCalculator.generateSwapMoves(currentCells, targetCells)

        executeCellSwaps(service, swapPairs)
        currentActivePresetIndex = targetIndex
    }

    private fun triggerMirror() {
        val service = TftSwipeAccessibilityService.instance ?: return
        if (presets.isEmpty()) return

        val currentCells = presets[currentActivePresetIndex].occupiedCells
        val mirroredCells = BoardCalculator.mirrorCells(currentCells)
        val swapPairs = BoardCalculator.generateSwapMoves(currentCells, mirroredCells)

        presets[currentActivePresetIndex].occupiedCells.clear()
        presets[currentActivePresetIndex].occupiedCells.addAll(mirroredCells)

        executeCellSwaps(service, swapPairs)
    }

    private fun executeCellSwaps(service: TftSwipeAccessibilityService, swaps: List<Pair<HexCell, HexCell>>) {
        val metrics = DisplayMetrics()
        @Suppress("DEPRECATION")
        windowManager.defaultDisplay.getRealMetrics(metrics)
        val screenW = maxOf(metrics.widthPixels, metrics.heightPixels)
        val screenH = minOf(metrics.widthPixels, metrics.heightPixels)

        val pixelMoves: List<Pair<PointF, PointF>> = swaps.map { (from, to) ->
            Pair(
                BoardCalculator.getCellPixel(from.row, from.col, screenW, screenH),
                BoardCalculator.getCellPixel(to.row, to.col, screenW, screenH)
            )
        }
        service.executeMoves(pixelMoves)
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::overlayView.isInitialized) {
            windowManager.removeView(overlayView)
        }
    }
}
