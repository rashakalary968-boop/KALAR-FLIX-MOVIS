package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import coil.Coil
import com.example.data.local.AppPreferences
import com.example.data.local.PlayerPreferences
import com.example.data.model.AppNotification
import com.example.data.model.UserProfile
import com.example.data.repository.AccountRepository
import com.example.domain.UiState
import com.example.ui.theme.AppLanguage
import com.example.utils.ErrorMapper
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AccountDashboardData(
    val profile: UserProfile? = null,
    val notifications: List<AppNotification> = emptyList()
)

class AccountViewModel(
    private val accountRepository: AccountRepository,
    private val prefs: AppPreferences,
    initialState: UiState<AccountDashboardData>? = null
) : ViewModel() {

    private val _state = MutableStateFlow(initialState ?: UiState.Loading)
    val state: StateFlow<UiState<AccountDashboardData>> = _state.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    val playerPreferences: StateFlow<PlayerPreferences> = prefs.playerPreferencesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = PlayerPreferences()
    )

    val language: StateFlow<AppLanguage> = prefs.languageFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = AppLanguage.KURDISH_SORANI
    )

    init {
        if (initialState == null) {
            refresh()
        }
    }

    fun clearMessage() {
        _actionMessage.value = null
    }

    fun refresh() {
        viewModelScope.launch {
            _state.value = UiState.Loading
            try {
                val profileDeferred = async { accountRepository.fetchUserProfile() }
                val notifsDeferred = async { accountRepository.fetchNotifications() }

                val profile = profileDeferred.await().getOrNull()
                val notifs = notifsDeferred.await().getOrDefault(emptyList())

                _state.value = UiState.Success(
                    AccountDashboardData(
                        profile = profile,
                        notifications = notifs
                    )
                )
            } catch (e: Exception) {
                val lang = prefs.languageFlow.first()
                _state.value = UiState.Error(
                    message = ErrorMapper.mapNetworkError(e, lang),
                    isNoInternet = ErrorMapper.isNoInternet(e)
                )
            }
        }
    }

    fun setLanguage(lang: AppLanguage) {
        viewModelScope.launch { prefs.setLanguage(lang) }
    }

    fun setDefaultQuality(quality: String) {
        viewModelScope.launch { prefs.setDefaultQuality(quality) }
    }

    fun setAutoPlay(enabled: Boolean) {
        viewModelScope.launch { prefs.setAutoPlayNext(enabled) }
    }

    fun setPlaybackSpeed(speed: Float) {
        viewModelScope.launch { prefs.setPlaybackSpeed(speed) }
    }

    fun setDefaultSubtitle(subtitle: String) {
        viewModelScope.launch { prefs.setDefaultSubtitle(subtitle) }
    }

    fun setDefaultAudio(audio: String) {
        viewModelScope.launch { prefs.setDefaultAudioLanguage(audio) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { prefs.setNotificationsEnabled(enabled) }
    }

    fun clearImageCache(context: android.content.Context) {
        viewModelScope.launch {
            try {
                Coil.imageLoader(context).memoryCache?.clear()
                Coil.imageLoader(context).diskCache?.clear()
            } catch (_: Exception) {
            }
            val lang = language.value
            _actionMessage.value = when (lang) {
                AppLanguage.KURDISH_SORANI -> "کاش بە سەرکەوتوویی پاک کرایەوە."
                AppLanguage.ARABIC -> "تم مسح الذاكرة المؤقتة بنجاح."
                AppLanguage.ENGLISH -> "Cache cleared successfully."
            }
        }
    }

    class Factory(
        private val accountRepository: AccountRepository,
        private val prefs: AppPreferences
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AccountViewModel(accountRepository, prefs) as T
        }
    }
}
