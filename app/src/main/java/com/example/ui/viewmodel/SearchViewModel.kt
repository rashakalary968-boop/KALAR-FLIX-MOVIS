package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppPreferences
import com.example.data.model.EpisodeItem
import com.example.data.model.MovieItem
import com.example.data.repository.CatalogRepository
import com.example.domain.UiState
import com.example.utils.ErrorMapper
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class SearchResultsBundle(
    val movies: List<MovieItem> = emptyList(),
    val episodes: List<EpisodeItem> = emptyList()
)

class SearchViewModel(
    private val catalogRepository: CatalogRepository,
    private val prefs: AppPreferences
) : ViewModel() {

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _state = MutableStateFlow<UiState<SearchResultsBundle>>(UiState.Success(SearchResultsBundle()))
    val state: StateFlow<UiState<SearchResultsBundle>> = _state.asStateFlow()

    private var searchJob: Job? = null

    fun onQueryChanged(newQuery: String) {
        _query.value = newQuery
        searchJob?.cancel()
        if (newQuery.isBlank()) {
            _state.value = UiState.Success(SearchResultsBundle())
            return
        }
        searchJob = viewModelScope.launch {
            delay(300)
            executeSearch(newQuery)
        }
    }

    fun clearQuery() {
        searchJob?.cancel()
        _query.value = ""
        _state.value = UiState.Success(SearchResultsBundle())
    }

    fun retry() {
        val current = _query.value
        if (current.isNotBlank()) {
            searchJob?.cancel()
            searchJob = viewModelScope.launch { executeSearch(current) }
        }
    }

    private suspend fun executeSearch(q: String) {
        _state.value = UiState.Loading
        val lang = prefs.languageFlow.first()
        catalogRepository.search(q, lang).onSuccess { (movies, episodes) ->
            _state.value = UiState.Success(SearchResultsBundle(movies = movies, episodes = episodes))
        }.onFailure { err ->
            _state.value = UiState.Error(
                message = err.message ?: "Error",
                isNoInternet = ErrorMapper.isNoInternet(err.cause ?: err)
            )
        }
    }

    class Factory(
        private val catalogRepository: CatalogRepository,
        private val prefs: AppPreferences
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SearchViewModel(catalogRepository, prefs) as T
        }
    }
}
