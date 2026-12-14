package com.gametoolbox.price.ui.game

import android.content.Context

/** 顶部游戏选择：自定义（原有可编辑物价）或某个游戏的只读目录。 */
enum class GameMode { CUSTOM, SIMCITY }

object GamePrefs {
    private const val FILE = "game_prefs"
    private const val KEY_MODE = "selected_game"

    fun get(context: Context): GameMode {
        val name = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .getString(KEY_MODE, GameMode.CUSTOM.name)
        return runCatching { GameMode.valueOf(name ?: GameMode.CUSTOM.name) }
            .getOrDefault(GameMode.CUSTOM)
    }

    fun set(context: Context, mode: GameMode) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_MODE, mode.name)
            .apply()
    }
}
