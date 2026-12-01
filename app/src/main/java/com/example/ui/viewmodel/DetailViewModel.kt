package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppPreferences
import com.example.data.model.AdItem
import com.example.data.model.AdPlacement
import com.example.data.model.MovieItem
import com.example.data.model.SeasonWithEpisodes
import com.example.data.repository.AccountRepository
import com.example.data.repository.AdRepository
import com.example.data.repository.CatalogRepository
import com.example.data.repository.FavoritesRepository
import com.example.domain.UiState
import com.example.utils.ErrorMapper
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DetailBundle(
    val movie: MovieItem,
    val seasons: List<SeasonWithEpisodes>,
    val related: List<MovieItem>,
    val detailBannerAd: AdItem?
)

class DetailViewModel(
    private val movieId: String,
    private val catalogRepository: CatalogRepository,
    private val adRepository: AdRepository,
    private val favoritesRepository: FavoritesRepository,
    private val accountRepository: AccountRepository,
    private val prefs: AppPreferences
) : ViewModel() {

    private val _state = MutableStateFlow<UiState<DetailBundle>>(UiState.Loading)
    val state: StateFlow<UiState<DetailBundle>> = _state

    val favoriteIds: StateFlow<Set<String>> = favoritesRepository.favoriteIdsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = emptySet()
    )

    init {
        loadDetails()
    }

    fun loadDetails() {
        viewModelScope.launch {
            _state.value = UiState.Loading
            val lang = prefs.languageFlow.first()

            val movieDeferred = async { catalogRepository.fetchMovieById(movieId, lang) }
            val seasonsDeferred = async { catalogRepository.fetchSeasonsAndEpisodes(movieId) }
            val catalogDeferred = async { catalogRepository.fetchCatalog(limit = 40, language = lang) }
            val adFreeDeferred = async { accountRepository.isAdFreeEntitled() }

            val movieRes = movieDeferred.await()
            val seasons = seasonsDeferred.await().getOrDefault(emptyList())
            val allCatalog = catalogDeferred.await().getOrDefault(emptyList())
            val isAdFree = adFreeDeferred.await()

            movieRes.onSuccess { movie ->
                val related = allCatalog.filter {
                    it.id != movie.id &&
                        (it.contentType == movie.contentType || (!movie.genre.isNullOrBlank() && it.genre == movie.genre))
                }.take(10)

                val detailAd = if (!isAdFree) {
                    adRepository.fetchActiveAds(AdPlacement.MOVIE_DETAIL_BANNER.apiValue).firstOrNull()
                } else {
                    null
                }

                _state.value = UiState.Success(
                    DetailBundle(
                        movie = movie,
                        seasons = seasons,
                        related = related,
                        detailBannerAd = detailAd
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

    fun toggleFavorite(movie: MovieItem) {
        viewModelScope.launch {
            favoritesRepository.toggleFavorite(movie)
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
        private val catalogRepository: CatalogRepository,
        private val adRepository: AdRepository,
        private val favoritesRepository: FavoritesRepository,
        private val accountRepository: AccountRepository,
        private val prefs: AppPreferences
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return DetailViewModel(
                movieId,
                catalogRepository,
                adRepository,
                favoritesRepository,
                accountRepository,
                prefs
            ) as T
        }
    }
}
