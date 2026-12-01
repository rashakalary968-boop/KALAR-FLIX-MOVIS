package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppPreferences
import com.example.data.model.AdItem
import com.example.data.model.AdPlacement
import com.example.data.model.ContentType
import com.example.data.model.ContinueWatchingItem
import com.example.data.model.MovieItem
import com.example.data.model.WatchProgressRecord
import com.example.data.repository.AccountRepository
import com.example.data.repository.AdRepository
import com.example.data.repository.CatalogRepository
import com.example.data.repository.FavoritesRepository
import com.example.data.repository.WatchProgressRepository
import com.example.domain.UiState
import com.example.ui.theme.AppLanguage
import com.example.utils.DateUtils
import com.example.utils.ErrorMapper
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class HomeCategoryFilter {
    ALL,
    MOVIE,
    SERIES,
    ANIMATION,
    DOCUMENTARY
}

enum class CatalogSortOrder {
    NEWEST,
    POPULAR,
    TITLE
}

data class HomeDataBundle(
    val allItems: List<MovieItem> = emptyList(),
    val heroItems: List<MovieItem> = emptyList(),
    val latestMovies: List<MovieItem> = emptyList(),
    val mostViewed: List<MovieItem> = emptyList(),
    val topSeries: List<MovieItem> = emptyList(),
    val recommended: List<MovieItem> = emptyList(),
    val animations: List<MovieItem> = emptyList(),
    val documentaries: List<MovieItem> = emptyList(),
    val homeBannerAds: List<AdItem> = emptyList(),
    val inFeedAds: List<AdItem> = emptyList(),
    val sponsorAds: List<AdItem> = emptyList(),
    val isAdFree: Boolean = false
)

class HomeViewModel(
    private val catalogRepository: CatalogRepository,
    private val adRepository: AdRepository,
    private val favoritesRepository: FavoritesRepository,
    private val watchProgressRepository: WatchProgressRepository,
    private val accountRepository: AccountRepository,
    private val prefs: AppPreferences
) : ViewModel() {

    private val _catalogState = MutableStateFlow<UiState<HomeDataBundle>>(UiState.Loading)
    val catalogState: StateFlow<UiState<HomeDataBundle>> = _catalogState

    private val _selectedCategory = MutableStateFlow(HomeCategoryFilter.ALL)
    val selectedCategory: StateFlow<HomeCategoryFilter> = _selectedCategory

    val favoriteIds: StateFlow<Set<String>> = favoritesRepository.favoriteIdsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = emptySet()
    )

    val continueWatching: StateFlow<List<ContinueWatchingItem>> = combine(
        _catalogState,
        watchProgressRepository.progressFlow
    ) { state, records ->
        val movies = (state as? UiState.Success)?.data?.allItems.orEmpty()
        buildContinueWatching(movies, records)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    init {
        loadHomeData()
    }

    fun selectCategory(filter: HomeCategoryFilter) {
        _selectedCategory.value = filter
    }

    fun loadHomeData(forceRefresh: Boolean = false) {
        if (!forceRefresh && _catalogState.value is UiState.Success) return
        viewModelScope.launch {
            _catalogState.value = UiState.Loading
            val lang = prefs.languageFlow.first()

            val catalogDeferred = async { catalogRepository.fetchCatalog(limit = 200, language = lang) }
            val adFreeDeferred = async { accountRepository.isAdFreeEntitled() }
            val favDeferred = async { favoritesRepository.syncFavorites() }
            val progressDeferred = async { watchProgressRepository.syncFromRemote() }

            val catalogRes = catalogDeferred.await()
            val isAdFree = adFreeDeferred.await()
            favDeferred.await()
            progressDeferred.await()

            catalogRes.onSuccess { items ->
                val activeAds = if (!isAdFree) {
                    adRepository.fetchActiveAds(null)
                } else {
                    emptyList()
                }
                val featured = items.filter { it.isFeatured == true }.ifEmpty { items.take(5) }
                val movies = items.filter { it.parsedType == ContentType.MOVIE }
                val mostViewed = items.sortedByDescending { it.viewsCount ?: 0L }.take(15)
                val series = items.filter { it.parsedType == ContentType.SERIES }
                    .sortedByDescending { it.viewsCount ?: 0L }
                val recommended = items.filter { it.isRecommended == true }
                    .ifEmpty { items.sortedByDescending { it.viewsCount ?: 0L }.take(12) }
                val animations = items.filter { it.parsedType == ContentType.ANIMATION }
                val docs = items.filter { it.parsedType == ContentType.DOCUMENTARY }

                _catalogState.value = UiState.Success(
                    HomeDataBundle(
                        allItems = items,
                        heroItems = featured,
                        latestMovies = movies,
                        mostViewed = mostViewed,
                        topSeries = series,
                        recommended = recommended,
                        animations = animations,
                        documentaries = docs,
                        homeBannerAds = activeAds.filter { it.placement == AdPlacement.HOME_BANNER.apiValue },
                        inFeedAds = activeAds.filter { it.placement == AdPlacement.IN_FEED_CARD.apiValue },
                        sponsorAds = activeAds.filter { it.placement == AdPlacement.SPONSOR_SECTION.apiValue },
                        isAdFree = isAdFree
                    )
                )
            }.onFailure { err ->
                val isNet = ErrorMapper.isNoInternet(err.cause ?: err)
                _catalogState.value = UiState.Error(
                    message = err.message ?: when (lang) {
                        AppLanguage.KURDISH_SORANI -> "نەتوانرا ناوەڕۆکەکان باربکرێن."
                        AppLanguage.ARABIC -> "تعذر تحميل المحتوى."
                        AppLanguage.ENGLISH -> "Failed to load catalog."
                    },
                    isNoInternet = isNet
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
        viewModelScope.launch {
            adRepository.trackImpressionOnce(ad)
        }
    }

    fun trackAdClick(ad: AdItem) {
        viewModelScope.launch {
            adRepository.trackClick(ad)
        }
    }

    private fun buildContinueWatching(
        movies: List<MovieItem>,
        records: List<WatchProgressRecord>
    ): List<ContinueWatchingItem> {
        if (movies.isEmpty() || records.isEmpty()) return emptyList()
        val movieMap = movies.associateBy { it.id }
        return records.mapNotNull { rec ->
            val movie = movieMap[rec.movieId] ?: return@mapNotNull null
            if (rec.positionMs < 5_000L) return@mapNotNull null
            ContinueWatchingItem(
                movie = movie,
                episodeId = rec.episodeId,
                positionMs = rec.positionMs,
                durationMs = rec.durationMs,
                updatedAtMs = DateUtils.parseIsoToMillis(rec.updatedAt) ?: 0L
            )
        }
    }

    class Factory(
        private val catalogRepository: CatalogRepository,
        private val adRepository: AdRepository,
        private val favoritesRepository: FavoritesRepository,
        private val watchProgressRepository: WatchProgressRepository,
        private val accountRepository: AccountRepository,
        private val prefs: AppPreferences
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HomeViewModel(
                catalogRepository,
                adRepository,
                favoritesRepository,
                watchProgressRepository,
                accountRepository,
                prefs
            ) as T
        }
    }
}
