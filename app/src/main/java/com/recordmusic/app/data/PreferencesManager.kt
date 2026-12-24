package com.recordmusic.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class PreferencesManager(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadFavorites(): Set<Long> {
        val raw = prefs.getStringSet(KEY_FAVORITES, emptySet()) ?: emptySet()
        return raw.mapNotNull { it.toLongOrNull() }.toSet()
    }

    fun saveFavorites(ids: Set<Long>) {
        prefs.edit().putStringSet(KEY_FAVORITES, ids.map { it.toString() }.toSet()).apply()
    }

    fun loadPlaylists(): List<UserPlaylist> {
        val raw = prefs.getString(KEY_PLAYLISTS, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val id = obj.optString("id", UUID.randomUUID().toString())
                    val name = obj.optString("name", "プレイリスト")
                    val songsArr = obj.optJSONArray("songIds") ?: JSONArray()
                    val songIds = buildList {
                        for (j in 0 until songsArr.length()) {
                            add(songsArr.getLong(j))
                        }
                    }
                    add(UserPlaylist(id = id, name = name, songIds = songIds))
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun savePlaylists(playlists: List<UserPlaylist>) {
        val array = JSONArray()
        playlists.forEach { playlist ->
            val obj = JSONObject()
            obj.put("id", playlist.id)
            obj.put("name", playlist.name)
            val songsArr = JSONArray()
            playlist.songIds.forEach { songsArr.put(it) }
            obj.put("songIds", songsArr)
            array.put(obj)
        }
        prefs.edit().putString(KEY_PLAYLISTS, array.toString()).apply()
    }

    fun loadVinylStyle(): VinylStyle {
        val name = prefs.getString(KEY_VINYL_STYLE, VinylStyle.CLASSIC.name)
        return VinylStyle.entries.firstOrNull { it.name == name } ?: VinylStyle.CLASSIC
    }

    fun saveVinylStyle(style: VinylStyle) {
        prefs.edit().putString(KEY_VINYL_STYLE, style.name).apply()
    }

    fun loadEqPreset(): EqPreset {
        val id = prefs.getString(KEY_EQ_PRESET, EqPreset.WARM_VINYL.id)
        return EqPreset.entries.firstOrNull { it.id == id } ?: EqPreset.WARM_VINYL
    }

    fun saveEqPreset(preset: EqPreset) {
        prefs.edit().putString(KEY_EQ_PRESET, preset.id).apply()
    }

    companion object {
        private const val PREFS_NAME = "record_music_prefs"
        private const val KEY_FAVORITES = "favorites"
        private const val KEY_PLAYLISTS = "playlists"
        private const val KEY_VINYL_STYLE = "vinyl_style"
        private const val KEY_EQ_PRESET = "eq_preset"
    }
}
