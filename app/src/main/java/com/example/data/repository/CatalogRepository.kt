package com.example.data.repository

import com.example.data.model.EpisodeItem
import com.example.data.model.MovieItem
import com.example.data.model.SeasonItem
import com.example.data.model.SeasonWithEpisodes
import com.example.data.remote.NetworkModule
import com.example.ui.theme.AppLanguage
import com.example.utils.ErrorMapper

class CatalogRepository {

    suspend fun fetchCatalog(
        contentType: String? = null,
        limit: Int = 100,
        offset: Int = 0,
        language: AppLanguage = AppLanguage.KURDISH_SORANI
    ): Result<List<MovieItem>> {
        return try {
            val typeFilter = contentType?.let { "eq.$it" }
            val resp = NetworkModule.restApi.getMovies(
                contentTypeEq = typeFilter,
                limit = limit,
                offset = offset
            )
            if (resp.isSuccessful) {
                Result.success(resp.body().orEmpty())
            } else {
                val raw = resp.errorBody()?.string()
                Result.failure(IllegalStateException(ErrorMapper.parseSupabaseErrorMessage(raw) ?: "HTTP ${resp.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException(ErrorMapper.mapNetworkError(e, language), e))
        }
    }

    suspend fun fetchMovieById(movieId: String, language: AppLanguage): Result<MovieItem> {
        return try {
            val resp = NetworkModule.restApi.getMovieById(idEq = "eq.$movieId")
            val item = resp.body()?.firstOrNull()
            if (resp.isSuccessful && item != null) {
                Result.success(item)
            } else {
                val raw = resp.errorBody()?.string()
                Result.failure(IllegalStateException(ErrorMapper.parseSupabaseErrorMessage(raw) ?: "HTTP ${resp.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException(ErrorMapper.mapNetworkError(e, language), e))
        }
    }

    suspend fun fetchSeasonsAndEpisodes(movieId: String): Result<List<SeasonWithEpisodes>> {
        return try {
            val seasonsResp = NetworkModule.restApi.getSeasons(movieIdEq = "eq.$movieId")
            if (!seasonsResp.isSuccessful) {
                return Result.failure(IllegalStateException("HTTP ${seasonsResp.code()}"))
            }
            val seasons: List<SeasonItem> = seasonsResp.body().orEmpty()
            val combined = seasons.map { season ->
                val epResp = NetworkModule.restApi.getEpisodes(seasonIdEq = "eq.${season.id}")
                val episodes = if (epResp.isSuccessful) epResp.body().orEmpty() else emptyList()
                SeasonWithEpisodes(season = season, episodes = episodes)
            }
            Result.success(combined)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun search(query: String, language: AppLanguage): Result<Pair<List<MovieItem>, List<EpisodeItem>>> {
        val clean = query.trim().replace("*", "").replace("(", "").replace(")", "").replace(",", "")
        if (clean.isBlank()) return Result.success(emptyList<MovieItem>() to emptyList())
        return try {
            val orExpr = "(title.ilike.*$clean*,description.ilike.*$clean*,genre.ilike.*$clean*)"
            val moviesResp = NetworkModule.restApi.searchMovies(orFilter = orExpr)
            val epOrExpr = "(title.ilike.*$clean*,description.ilike.*$clean*)"
            val episodesResp = try {
                NetworkModule.restApi.searchEpisodes(orFilter = epOrExpr)
            } catch (_: Exception) {
                null
            }
            if (moviesResp.isSuccessful) {
                val movies = moviesResp.body().orEmpty()
                val episodes = if (episodesResp?.isSuccessful == true) episodesResp.body().orEmpty() else emptyList()
                Result.success(movies to episodes)
            } else {
                val raw = moviesResp.errorBody()?.string()
                Result.failure(IllegalStateException(ErrorMapper.parseSupabaseErrorMessage(raw) ?: "HTTP ${moviesResp.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException(ErrorMapper.mapNetworkError(e, language), e))
        }
    }

    suspend fun incrementViews(movieId: String) {
        try {
            NetworkModule.restApi.incrementMovieViews(mapOf("p_movie_id" to movieId))
        } catch (_: Exception) {
        }
    }
}
