package com.example.data.repository

import com.example.data.local.AppPreferences
import com.example.data.model.WatchProgressRecord
import com.example.data.model.WatchProgressUpsertPayload
import com.example.data.remote.NetworkModule
import com.example.utils.DateUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class WatchProgressRepository(private val prefs: AppPreferences) {

    val progressFlow: Flow<List<WatchProgressRecord>> = prefs.watchProgressFlow

    suspend fun syncFromRemote(): List<WatchProgressRecord> {
        val userId = prefs.loadSession()?.userId ?: return prefs.watchProgressFlow.first()
        return try {
            val resp = NetworkModule.restApi.getWatchProgress(userIdEq = "eq.$userId")
            if (resp.isSuccessful && resp.body() != null) {
                val remote = resp.body()!!
                if (remote.isNotEmpty()) {
                    prefs.saveWatchProgressList(remote)
                }
                prefs.watchProgressFlow.first()
            } else {
                prefs.watchProgressFlow.first()
            }
        } catch (_: Exception) {
            prefs.watchProgressFlow.first()
        }
    }

    suspend fun saveProgress(
        movieId: String,
        episodeId: String?,
        positionMs: Long,
        durationMs: Long
    ) {
        if (movieId.isBlank() || durationMs <= 0L) return
        val userId = prefs.loadSession()?.userId.orEmpty()
        val nowIso = DateUtils.nowIsoUtc()

        val current = prefs.watchProgressFlow.first().toMutableList()
        current.removeAll { it.movieId == movieId }
        current.add(
            0,
            WatchProgressRecord(
                userId = userId,
                movieId = movieId,
                episodeId = episodeId,
                positionMs = positionMs,
                durationMs = durationMs,
                updatedAt = nowIso
            )
        )
        prefs.saveWatchProgressList(current)

        if (userId.isNotBlank()) {
            try {
                NetworkModule.restApi.upsertWatchProgress(
                    payload = WatchProgressUpsertPayload(
                        userId = userId,
                        movieId = movieId,
                        episodeId = episodeId,
                        positionMs = positionMs,
                        durationMs = durationMs,
                        updatedAt = nowIso
                    )
                )
            } catch (_: Exception) {
            }
        }
    }

    suspend fun getSavedPosition(movieId: String, episodeId: String?): Long {
        val list = prefs.watchProgressFlow.first()
        val match = list.firstOrNull { it.movieId == movieId && (episodeId == null || it.episodeId == episodeId) }
            ?: return 0L
        if (match.durationMs > 0L && match.positionMs >= match.durationMs - 15_000L) {
            return 0L
        }
        return match.positionMs.coerceAtLeast(0L)
    }
}
