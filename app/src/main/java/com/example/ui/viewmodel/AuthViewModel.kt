package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppPreferences
import com.example.data.model.AuthState
import com.example.data.repository.AccountRepository
import com.example.data.repository.AuthActionResult
import com.example.data.repository.AuthRepository
import com.example.ui.theme.AppLanguage
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null
)

class AuthViewModel(
    private val authRepository: AuthRepository,
    @Suppress("UNUSED_PARAMETER") private val accountRepository: AccountRepository,
    private val prefs: AppPreferences
) : ViewModel() {

    val language: StateFlow<AppLanguage> = prefs.languageFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = AppLanguage.KURDISH_SORANI
    )

    private val _authState = MutableStateFlow<AuthState>(AuthState.CheckingSession)
    val authState: StateFlow<AuthState> = _authState.asStateFlow()

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    init {
        restoreSessionWithSplash()
    }

    private fun restoreSessionWithSplash() {
        viewModelScope.launch {
            _authState.value = AuthState.CheckingSession
            val startMs = System.currentTimeMillis()
            val currentLang = prefs.languageFlow.first()
            val restored = authRepository.restoreSession(currentLang)
            val elapsed = System.currentTimeMillis() - startMs
            if (elapsed < 1200L) {
                delay(1200L - elapsed)
            }
            _authState.value = restored
        }
    }

    fun setLanguage(lang: AppLanguage) {
        viewModelScope.launch {
            prefs.setLanguage(lang)
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun signIn(email: String, password: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }
            val currentLang = language.value
            when (val res = authRepository.signIn(email, password, currentLang)) {
                is AuthActionResult.Authenticated -> {
                    _uiState.update { it.copy(isSubmitting = false) }
                    _authState.value = AuthState.Authenticated(res.session)
                }
                is AuthActionResult.Blocked -> {
                    _uiState.update { it.copy(isSubmitting = false) }
                    _authState.value = AuthState.Blocked(res.reason, res.message, res.session)
                }
                is AuthActionResult.Error -> {
                    _uiState.update { it.copy(isSubmitting = false, errorMessage = res.message) }
                }
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            authRepository.signOut()
            _uiState.value = AuthUiState()
            _authState.value = AuthState.Unauthenticated
        }
    }

    class Factory(
        private val authRepository: AuthRepository,
        private val accountRepository: AccountRepository,
        private val prefs: AppPreferences
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AuthViewModel(authRepository, accountRepository, prefs) as T
        }
    }
}
