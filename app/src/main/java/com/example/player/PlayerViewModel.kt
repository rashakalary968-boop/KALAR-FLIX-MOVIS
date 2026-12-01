package com.example.player

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppPreferences
import com.example.data.local.PlayerPreferences
import com.example.data.model.AdItem
import com.example.data.model.AdPlacement
import com.example.data.model.EpisodeItem
import com.example.data.model.MovieItem
import com.example.data.model.SeasonWithEpisodes
import com.example.data.repository.AccountRepository
import com.example.data.repository.AdRepository
import com.example.data.repository.CatalogRepository
import com.example.data.repository.WatchProgressRepository
import com.example.domain.UiState
import com.example.utils.ErrorMapper
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PlayerPlaybackBundle(
    val movie: MovieItem,
    val title: String,
    val videoUrl: String?,
    val initialPositionMs: Long,
    val preRollAd: AdItem?,
    val currentEpisode: EpisodeItem? = null,
    val nextEpisode: EpisodeItem? = null,
    val isTrailer: Boolean = false
)

class PlayerViewModel(
    private val movieId: String,
    private val episodeId: String?,
    private val isTrailer: Boolean,
    private val catalogRepository: CatalogRepository,
    private val adRepository: AdRepository,
    private val watchProgressRepository: WatchProgressRepository,
    private val accountRepository: AccountRepository,
    private val prefs: AppPreferences
) : ViewModel() {

    private val _state = MutableStateFlow<UiState<PlayerPlaybackBundle>>(UiState.Loading)
    val state: StateFlow<UiState<PlayerPlaybackBundle>> = _state.asStateFlow()

    val playerPrefs: StateFlow<PlayerPreferences> = prefs.playerPreferencesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = PlayerPreferences()
    )

    private var activeEpisodeId: String? = episodeId

    init {
        loadPlaybackTarget(activeEpisodeId)
    }

    fun loadPlaybackTarget(targetEpisodeId: String? = activeEpisodeId) {
        activeEpisodeId = targetEpisodeId
        viewModelScope.launch {
            _state.value = UiState.Loading
            val lang = prefs.languageFlow.first()

            val movieDeferred = async { catalogRepository.fetchMovieById(movieId, lang) }
            val seasonsDeferred = async {
                if (!isTrailer) catalogRepository.fetchSeasonsAndEpisodes(movieId) else Result.success(emptyList())
            }
            val adFreeDeferred = async { accountRepository.isAdFreeEntitled() }

            val movieRes = movieDeferred.await()
            val seasons: List<SeasonWithEpisodes> = seasonsDeferred.await().getOrDefault(emptyList())
            val isAdFree = adFreeDeferred.await()

            movieRes.onSuccess { movie ->
                val flatEpisodes = seasons.flatMap { it.episodes }
                val currentEp = when {
                    isTrailer -> null
                    !targetEpisodeId.isNullOrBlank() -> flatEpisodes.firstOrNull { it.id == targetEpisodeId }
                    movie.isSeries -> flatEpisodes.firstOrNull()
                    else -> null
                }
                val nextEp = if (currentEp != null) {
                    val idx = flatEpisodes.indexOfFirst { it.id == currentEp.id }
                    if (idx >= 0 && idx + 1 < flatEpisodes.size) flatEpisodes[idx + 1] else null
                } else {
                    null
                }

                val targetUrl = when {
                    isTrailer -> movie.trailerUrl
                    currentEp != null -> currentEp.videoUrl
                    else -> movie.videoUrl
                }?.trim()?.takeIf { it.isNotBlank() }

                val displayTitle = when {
                    isTrailer -> "${movie.title} (Trailer)"
                    currentEp != null -> "${movie.title} • E${currentEp.episodeNumber}: ${currentEp.title}"
                    else -> movie.title
                }

                val savedPos = if (!isTrailer) {
                    watchProgressRepository.getSavedPosition(movie.id, currentEp?.id)
                } else {
                    0L
                }

                val preRollAd = if (!isTrailer && !isAdFree) {
                    adRepository.fetchActiveAds(AdPlacement.PRE_ROLL_VIDEO.apiValue).firstOrNull()
                } else {
                    null
                }

                if (!isTrailer) {
                    catalogRepository.incrementViews(movie.id)
                }

                _state.value = UiState.Success(
                    PlayerPlaybackBundle(
                        movie = movie,
                        title = displayTitle,
                        videoUrl = targetUrl,
                        initialPositionMs = savedPos,
                        preRollAd = preRollAd,
                        currentEpisode = currentEp,
                        nextEpisode = nextEp,
                        isTrailer = isTrailer
                    )
                )
            }.onFailure { err ->
                _state.value = UiState.Error(
                    message = err.message ?: "Error",
                    isNoInternet = ErrorMapper.isNoInternet(err.cause ?: err)
                )
            }
        }
    }

    fun saveProgress(episodeIdOverride: String?, positionMs: Long, durationMs: Long) {
        if (isTrailer || durationMs <= 0L) return
        viewModelScope.launch {
            watchProgressRepository.saveProgress(
                movieId = movieId,
                episodeId = episodeIdOverride ?: activeEpisodeId,
                positionMs = positionMs,
                durationMs = durationMs
            )
        }
    }

    fun trackAdImpression(ad: AdItem) {
        viewModelScope.launch { adRepository.trackImpressionOnce(ad) }
    }

    fun trackAdClick(ad: AdItem) {
        viewModelScope.launch { adRepository.trackClick(ad) }
    }

    class Factory(
        private val movieId: String,
        private val episodeId: String?,
        private val isTrailer: Boolean,
        private val catalogRepository: CatalogRepository,
        private val adRepository: AdRepository,
        private val watchProgressRepository: WatchProgressRepository,
        private val accountRepository: AccountRepository,
        private val prefs: AppPreferences
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return PlayerViewModel(
                movieId,
                episodeId,
                isTrailer,
                catalogRepository,
                adRepository,
                watchProgressRepository,
                accountRepository,
                prefs
            ) as T
        }
    }
}
