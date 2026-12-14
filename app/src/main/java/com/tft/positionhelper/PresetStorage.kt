package com.tft.positionhelper

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

object PresetStorage {
    private const val PREF_NAME = "tft_presets_pref"
    private const val KEY_PRESETS = "saved_presets"

    fun savePresets(context: Context, presets: List<BoardPreset>) {
        val jsonArray = JSONArray()
        presets.forEach { preset ->
            val obj = JSONObject()
            obj.put("id", preset.id)
            obj.put("name", preset.name)
            val cellsArr = JSONArray()
            preset.occupiedCells.forEach { cell ->
                val cObj = JSONObject()
                cObj.put("r", cell.row)
                cObj.put("c", cell.col)
                cellsArr.put(cObj)
            }
            obj.put("cells", cellsArr)
            jsonArray.put(obj)
        }
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PRESETS, jsonArray.toString())
            .apply()
    }

    fun loadPresets(context: Context): MutableList<BoardPreset> {
        val raw = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_PRESETS, null) ?: return createDefaultPresets()

        val result = mutableListOf<BoardPreset>()
        val arr = JSONArray(raw)
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val cells = mutableListOf<HexCell>()
            val cArr = obj.getJSONArray("cells")
            for (j in 0 until cArr.length()) {
                val cObj = cArr.getJSONObject(j)
                cells.add(HexCell(cObj.getInt("r"), cObj.getInt("c")))
            }
            result.add(BoardPreset(obj.getString("id"), obj.getString("name"), cells))
        }
        return result
    }

    private fun createDefaultPresets(): MutableList<BoardPreset> {
        val p1 = BoardPreset(
            "1", "P1 Trái",
            mutableListOf(
                HexCell(0, 1), HexCell(0, 2), HexCell(0, 3),
                HexCell(3, 0), HexCell(3, 1), HexCell(2, 0)
            )
        )
        val p2 = BoardPreset(
            "2", "P2 Phải",
            mutableListOf(
                HexCell(0, 3), HexCell(0, 4), HexCell(0, 5),
                HexCell(3, 6), HexCell(3, 5), HexCell(2, 6)
            )
        )
        return mutableListOf(p1, p2)
    }
}
