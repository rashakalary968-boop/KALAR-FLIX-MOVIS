package com.example.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class WatchProgressRecord(
    val id: String? = null,
    @Json(name = "user_id") val userId: String = "",
    @Json(name = "movie_id") val movieId: String = "",
    @Json(name = "episode_id") val episodeId: String? = null,
    @Json(name = "position_ms") val positionMs: Long = 0L,
    @Json(name = "duration_ms") val durationMs: Long = 0L,
    @Json(name = "updated_at") val updatedAt: String? = null
)

@JsonClass(generateAdapter = true)
data class WatchProgressUpsertPayload(
    @Json(name = "user_id") val userId: String,
    @Json(name = "movie_id") val movieId: String,
    @Json(name = "episode_id") val episodeId: String? = null,
    @Json(name = "position_ms") val positionMs: Long,
    @Json(name = "duration_ms") val durationMs: Long,
    @Json(name = "updated_at") val updatedAt: String
)

data class ContinueWatchingItem(
    val movie: MovieItem,
    val episodeId: String? = null,
    val episodeTitle: String? = null,
    val positionMs: Long,
    val durationMs: Long,
    val updatedAtMs: Long
) {
    val progressFraction: Float
        get() = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
}
