package com.slowmotion.editor

import android.content.Context
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject

/**
 * First local persistence layer for editor drafts.
 * The storage format is versioned so it can later be migrated to Room.
 */
internal object ProjectStore {
    private const val PREFS = "kadrio_projects"
    private const val KEY_CLIPS = "draft_clips"
    private const val FORMAT_VERSION = 1

    fun load(context: Context): List<TimelineClip> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_CLIPS, null) ?: return emptyList()
        return runCatching {
            val root = JSONObject(raw)
            require(root.optInt("version") == FORMAT_VERSION)
            val array = root.getJSONArray("clips")
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.getJSONObject(index)
                    val uri = Uri.parse(item.getString("uri"))
                    add(
                        TimelineClip(
                            id = item.getLong("id"),
                            uri = uri,
                            name = item.getString("name"),
                            sourceStartMs = item.optLong("sourceStartMs", 0L),
                            sourceEndMs = item.optLong("sourceEndMs", 0L)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun save(context: Context, clips: List<TimelineClip>) {
        val array = JSONArray()
        clips.forEach { clip ->
            array.put(
                JSONObject()
                    .put("id", clip.id)
                    .put("uri", clip.uri.toString())
                    .put("name", clip.name)
                    .put("sourceStartMs", clip.sourceStartMs)
                    .put("sourceEndMs", clip.sourceEndMs)
            )
        }
        val root = JSONObject()
            .put("version", FORMAT_VERSION)
            .put("clips", array)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_CLIPS, root.toString())
            .apply()
    }
}
