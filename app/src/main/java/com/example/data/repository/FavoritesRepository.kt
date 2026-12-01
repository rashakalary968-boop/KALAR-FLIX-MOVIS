package com.example.data.repository

import com.example.data.local.AppPreferences
import com.example.data.model.FavoriteInsertPayload
import com.example.data.model.MovieItem
import com.example.data.remote.NetworkModule
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class FavoritesRepository(private val prefs: AppPreferences) {

    val favoriteIdsFlow: Flow<Set<String>> = prefs.favoriteIdsFlow

    suspend fun syncFavorites(): Set<String> {
        val userId = prefs.loadSession()?.userId ?: return emptySet()
        return try {
            val resp = NetworkModule.restApi.getUserFavorites(userIdEq = "eq.$userId")
            if (resp.isSuccessful && resp.body() != null) {
                val remoteIds = resp.body()!!.map { it.movieId }.toSet()
                val merged = if (remoteIds.isNotEmpty()) remoteIds else prefs.favoriteIdsFlow.first()
                prefs.saveFavoriteIds(merged)
                merged
            } else {
                prefs.favoriteIdsFlow.first()
            }
        } catch (_: Exception) {
            prefs.favoriteIdsFlow.first()
        }
    }

    suspend fun toggleFavorite(movie: MovieItem): Boolean {
        val movieId = movie.id
        if (movieId.isBlank()) return false
        val current = prefs.favoriteIdsFlow.first().toMutableSet()
        val nowFavorite = if (current.contains(movieId)) {
            current.remove(movieId)
            false
        } else {
            current.add(movieId)
            true
        }
        prefs.saveFavoriteIds(current)

        val userId = prefs.loadSession()?.userId ?: return nowFavorite
        try {
            if (nowFavorite) {
                NetworkModule.restApi.addFavorite(FavoriteInsertPayload(userId = userId, movieId = movieId))
            } else {
                NetworkModule.restApi.removeFavorite(userIdEq = "eq.$userId", movieIdEq = "eq.$movieId")
            }
        } catch (_: Exception) {
        }
        return nowFavorite
    }
}
