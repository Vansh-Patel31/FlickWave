package com.flick.flickwave.core.media

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

data class QueueSnapshot(
    val songIds: List<Long>,
    val currentIndex: Int,
    val positionMs: Long,
)

/**
 * Lightweight atomic persistence for restoring the last queue/index on cold launch.
 */
@Singleton
class QueueSnapshotStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val file: File
        get() = File(context.filesDir, "last_queue.json")

    suspend fun save(snapshot: QueueSnapshot) = withContext(Dispatchers.IO) {
        runCatching {
            val json = JSONObject().apply {
                put("currentIndex", snapshot.currentIndex)
                put("positionMs", snapshot.positionMs.coerceAtLeast(0L))
                put("songIds", JSONArray().apply { snapshot.songIds.forEach { put(it) } })
            }
            val temp = File(context.filesDir, "last_queue.json.tmp")
            temp.writeText(json.toString())
            if (temp.exists()) {
                temp.renameTo(file)
            }
        }
    }

    suspend fun load(): QueueSnapshot? = withContext(Dispatchers.IO) {
        runCatching {
            if (!file.exists()) return@withContext null
            val json = JSONObject(file.readText())
            val idsArray = json.optJSONArray("songIds") ?: return@withContext null
            val ids = buildList(idsArray.length()) {
                for (i in 0 until idsArray.length()) {
                    val id = idsArray.optLong(i, -1L)
                    if (id > 0L) add(id)
                }
            }
            if (ids.isEmpty()) return@withContext null
            val index = json.optInt("currentIndex", 0).coerceIn(0, ids.lastIndex)
            val position = json.optLong("positionMs", 0L).coerceAtLeast(0L)
            QueueSnapshot(songIds = ids, currentIndex = index, positionMs = position)
        }.getOrNull()
    }
}
