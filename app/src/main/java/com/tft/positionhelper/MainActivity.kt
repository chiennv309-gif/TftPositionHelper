package com.tft.positionhelper

import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var presets: MutableList<BoardPreset>
    private var selectedPresetIndex = 0
    private lateinit var boardContainer: LinearLayout
    private lateinit var presetTabsContainer: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        presets = PresetStorage.loadPresets(this)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 48, 32, 32)
            setBackgroundColor(Color.parseColor("#121212"))
        }

        val title = TextView(this).apply {
            text = "TFT Position Helper (Xiaomi 13 Pro)"
            textSize = 20f
            setTextColor(Color.WHITE)
        }
        root.addView(title)

        val actionRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 24, 0, 24)
        }

        val btnOverlayPerm = Button(this).apply {
            text = "1. Quyền Nổi"
            setOnClickListener {
                val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
                startActivity(intent)
            }
        }

        val btnAccessPerm = Button(this).apply {
            text = "2. Quyền Vuốt"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        }

        val btnStart = Button(this).apply {
            text = "3. Bật Nút Nổi"
            setBackgroundColor(Color.parseColor("#E94560"))
            setTextColor(Color.WHITE)
            setOnClickListener {
                if (!Settings.canDrawOverlays(this@MainActivity)) {
                    Toast.makeText(this@MainActivity, "Hãy cấp quyền Hiển thị trên ứng dụng khác trước!", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                startForegroundService(Intent(this@MainActivity, FloatingOverlayService::class.java))
                Toast.makeText(this@MainActivity, "Đã bật thanh nổi! Hãy mở TFT.", Toast.LENGTH_SHORT).show()
            }
        }

        actionRow.addView(btnOverlayPerm)
        actionRow.addView(btnAccessPerm)
        actionRow.addView(btnStart)
        root.addView(actionRow)

        presetTabsContainer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 12, 0, 24)
        }
        root.addView(presetTabsContainer)

        boardContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        root.addView(boardContainer)

        setContentView(root)
        renderPresetTabs()
        renderHexBoard()
    }

    private fun renderPresetTabs() {
        presetTabsContainer.removeAllViews()
        presets.forEachIndexed { index, preset ->
            val btn = Button(this).apply {
                text = preset.name
                setBackgroundColor(if (index == selectedPresetIndex) Color.parseColor("#0F3460") else Color.DKGRAY)
                setTextColor(Color.WHITE)
                setOnClickListener {
                    selectedPresetIndex = index
                    renderPresetTabs()
                    renderHexBoard()
                }
            }
            presetTabsContainer.addView(btn)
        }

        val btnAdd = Button(this).apply {
            text = "+ Thêm"
            setOnClickListener { showAddPresetDialog() }
        }
        presetTabsContainer.addView(btnAdd)
    }

    private fun renderHexBoard() {
        boardContainer.removeAllViews()
        val currentPreset = presets[selectedPresetIndex]

        for (row in 0 until 4) {
            val rowLayout = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(if (row % 2 == 1) 55 else 0, 8, 0, 8)
            }

            for (col in 0 until 7) {
                val cell = HexCell(row, col)
                val orderIndex = currentPreset.occupiedCells.indexOf(cell)
                val isSelected = orderIndex != -1

                val cellBtn = Button(this).apply {
                    text = if (isSelected) "#${orderIndex + 1}" else ""
                    textSize = 12f
                    setTextColor(Color.WHITE)
                    setBackgroundColor(if (isSelected) Color.parseColor("#E94560") else Color.parseColor("#2A2A3E"))
                    val lp = LinearLayout.LayoutParams(105, 105).apply {
                        setMargins(6, 0, 6, 0)
                    }
                    layoutParams = lp
                    setOnClickListener {
                        if (isSelected) {
                            currentPreset.occupiedCells.remove(cell)
                        } else {
                            if (currentPreset.occupiedCells.size >= 11) {
                                Toast.makeText(this@MainActivity, "Tối đa 11 vị trí trên bàn cờ!", Toast.LENGTH_SHORT).show()
                                return@setOnClickListener
                            }
                            currentPreset.occupiedCells.add(cell)
                        }
                        PresetStorage.savePresets(this@MainActivity, presets)
                        renderHexBoard()
                    }
                }
                rowLayout.addView(cellBtn)
            }
            boardContainer.addView(rowLayout)
        }
    }

    private fun showAddPresetDialog() {
        val input = EditText(this).apply { hint = "Tên preset (vd: P3 Chống Sát Thủ)" }
        AlertDialog.Builder(this)
            .setTitle("Tạo Preset mới")
            .setView(input)
            .setPositiveButton("Lưu") { _, _ ->
                val name = input.text.toString().ifBlank { "P${presets.size + 1}" }
                presets.add(BoardPreset(System.currentTimeMillis().toString(), name))
                selectedPresetIndex = presets.size - 1
                PresetStorage.savePresets(this, presets)
                renderPresetTabs()
                renderHexBoard()
            }
            .setNegativeButton("Hủy", null)
            .show()
    }
}
