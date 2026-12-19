package com.videoplayer.pro.data

import android.content.Context
import com.videoplayer.pro.model.CustomPlaylist
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

object PlaylistStorage {
    private const val PREF_NAME = "video_player_playlists"
    private const val KEY_PLAYLISTS_JSON = "custom_playlists_json"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    fun loadPlaylists(context: Context): List<CustomPlaylist> {
        val raw = prefs(context).getString(KEY_PLAYLISTS_JSON, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            val result = mutableListOf<CustomPlaylist>()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val id = obj.optString("id")
                val name = obj.optString("name")
                val urisArray = obj.optJSONArray("uris") ?: JSONArray()
                val uris = mutableListOf<String>()
                for (j in 0 until urisArray.length()) {
                    val uri = urisArray.optString(j)
                    if (uri.isNotBlank()) uris.add(uri)
                }
                if (id.isNotBlank() && name.isNotBlank()) {
                    result.add(CustomPlaylist(id = id, name = name, itemUris = uris))
                }
            }
            result
        }.getOrDefault(emptyList())
    }

    private fun savePlaylists(context: Context, list: List<CustomPlaylist>) {
        val array = JSONArray()
        list.forEach { playlist ->
            val urisArray = JSONArray()
            playlist.itemUris.forEach { urisArray.put(it) }
            val obj = JSONObject().apply {
                put("id", playlist.id)
                put("name", playlist.name)
                put("uris", urisArray)
            }
            array.put(obj)
        }
        prefs(context).edit().putString(KEY_PLAYLISTS_JSON, array.toString()).apply()
    }

    fun createPlaylist(context: Context, name: String): List<CustomPlaylist> {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return loadPlaylists(context)
        val current = loadPlaylists(context).toMutableList()
        current.add(
            CustomPlaylist(
                id = UUID.randomUUID().toString(),
                name = trimmed,
                itemUris = emptyList()
            )
        )
        savePlaylists(context, current)
        return current
    }

    fun deletePlaylist(context: Context, playlistId: String): List<CustomPlaylist> {
        val updated = loadPlaylists(context).filterNot { it.id == playlistId }
        savePlaylists(context, updated)
        return updated
    }

    fun addItemToPlaylist(
        context: Context,
        playlistId: String,
        itemUri: String
    ): List<CustomPlaylist> {
        val updated = loadPlaylists(context).map { playlist ->
            if (playlist.id == playlistId && !playlist.itemUris.contains(itemUri)) {
                playlist.copy(itemUris = playlist.itemUris + itemUri)
            } else {
                playlist
            }
        }
        savePlaylists(context, updated)
        return updated
    }

    fun removeItemFromPlaylist(
        context: Context,
        playlistId: String,
        itemUri: String
    ): List<CustomPlaylist> {
        val updated = loadPlaylists(context).map { playlist ->
            if (playlist.id == playlistId) {
                playlist.copy(itemUris = playlist.itemUris.filterNot { it == itemUri })
            } else {
                playlist
            }
        }
        savePlaylists(context, updated)
        return updated
    }
}
