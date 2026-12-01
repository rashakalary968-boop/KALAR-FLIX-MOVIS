package com.example.data.repository

import com.example.BuildConfig
import com.example.data.local.AppPreferences
import com.example.data.model.AuthState
import com.example.data.model.AuthUser
import com.example.data.model.BlockedReason
import com.example.data.model.LoginHistoryItem
import com.example.data.model.LoginRequest
import com.example.data.model.RefreshRequest
import com.example.data.model.RegisterDeviceRpcRequest
import com.example.data.model.UserProfile
import com.example.data.model.UserSession
import com.example.data.remote.NetworkModule
import com.example.ui.theme.AppLanguage
import com.example.utils.DateUtils
import com.example.utils.DeviceUtils
import com.example.utils.ErrorMapper

sealed interface AuthActionResult {
    data class Authenticated(val session: UserSession) : AuthActionResult
    data class Blocked(
        val reason: BlockedReason,
        val message: String,
        val session: UserSession?
    ) : AuthActionResult
    data class Error(val message: String) : AuthActionResult
}

class AuthRepository(private val prefs: AppPreferences) {

    suspend fun restoreSession(language: AppLanguage): AuthState {
        val saved = prefs.loadSession() ?: return AuthState.Unauthenticated
        NetworkModule.tokenHolder.setToken(saved.accessToken)

        return try {
            var activeAccessToken = saved.accessToken
            var activeRefreshToken = saved.refreshToken

            val userResp = NetworkModule.authApi.getCurrentUser()
            val authUser: AuthUser? = if (userResp.isSuccessful && userResp.body() != null) {
                userResp.body()
            } else {
                val refreshResp = NetworkModule.authApi.refreshToken(RefreshRequest(saved.refreshToken))
                if (refreshResp.isSuccessful && refreshResp.body()?.accessToken != null) {
                    val refreshed = refreshResp.body()!!
                    activeAccessToken = refreshed.accessToken!!
                    activeRefreshToken = refreshed.refreshToken ?: saved.refreshToken
                    NetworkModule.tokenHolder.setToken(activeAccessToken)
                    refreshed.user
                } else {
                    prefs.clearSession()
                    NetworkModule.tokenHolder.setToken(null)
                    return AuthState.Unauthenticated
                }
            }

            if (authUser == null) {
                prefs.clearSession()
                NetworkModule.tokenHolder.setToken(null)
                return AuthState.Unauthenticated
            }

            when (val verified = verifyProfileAndDevice(authUser, activeAccessToken, activeRefreshToken, language, logHistory = false)) {
                is AuthActionResult.Authenticated -> {
                    prefs.saveSession(verified.session)
                    AuthState.Authenticated(verified.session)
                }
                is AuthActionResult.Blocked -> {
                    AuthState.Blocked(verified.reason, verified.message, verified.session)
                }
                is AuthActionResult.Error -> {
                    AuthState.Authenticated(saved)
                }
            }
        } catch (e: Exception) {
            if (ErrorMapper.isNoInternet(e)) {
                AuthState.Authenticated(saved)
            } else {
                AuthState.Unauthenticated
            }
        }
    }

    suspend fun signIn(email: String, password: String, language: AppLanguage): AuthActionResult {
        val cleanEmail = email.trim()
        if (cleanEmail.isBlank() || !cleanEmail.contains("@")) {
            val msg = when (language) {
                AppLanguage.KURDISH_SORANI -> "تکایە ئیمەیڵێکی دروست بنووسە."
                AppLanguage.ARABIC -> "يرجى إدخال بريد إلكتروني صحيح."
                AppLanguage.ENGLISH -> "Please enter a valid email address."
            }
            return AuthActionResult.Error(msg)
        }
        if (password.isBlank()) {
            val msg = when (language) {
                AppLanguage.KURDISH_SORANI -> "تکایە وشەی نهێنی بنووسە."
                AppLanguage.ARABIC -> "يرجى إدخال كلمة المرور."
                AppLanguage.ENGLISH -> "Please enter your password."
            }
            return AuthActionResult.Error(msg)
        }

        return try {
            val resp = NetworkModule.authApi.signInWithPassword(LoginRequest(cleanEmail, password))
            if (!resp.isSuccessful || resp.body()?.accessToken.isNullOrBlank() || resp.body()?.user == null) {
                val rawErr = resp.errorBody()?.string()
                return AuthActionResult.Error(ErrorMapper.mapAuthError(rawErr, language))
            }

            val body = resp.body()!!
            val accessToken = body.accessToken!!
            val refreshToken = body.refreshToken.orEmpty()
            val user = body.user!!
            NetworkModule.tokenHolder.setToken(accessToken)

            val outcome = verifyProfileAndDevice(user, accessToken, refreshToken, language, logHistory = true)
            if (outcome is AuthActionResult.Authenticated) {
                prefs.saveSession(outcome.session)
            } else if (outcome is AuthActionResult.Blocked && outcome.session != null) {
                prefs.saveSession(outcome.session)
            } else if (outcome is AuthActionResult.Error) {
                NetworkModule.tokenHolder.setToken(null)
            }
            outcome
        } catch (e: Exception) {
            AuthActionResult.Error(ErrorMapper.mapNetworkError(e, language))
        }
    }

    suspend fun signOut() {
        try {
            NetworkModule.authApi.signOut()
        } catch (_: Exception) {
        } finally {
            prefs.clearSession()
            NetworkModule.tokenHolder.setToken(null)
        }
    }

    private suspend fun verifyProfileAndDevice(
        user: AuthUser,
        accessToken: String,
        refreshToken: String,
        language: AppLanguage,
        logHistory: Boolean
    ): AuthActionResult {
        val profileResp = try {
            NetworkModule.restApi.getProfile(idEq = "eq.${user.id}")
        } catch (e: Exception) {
            return AuthActionResult.Error(ErrorMapper.mapNetworkError(e, language))
        }

        val profile: UserProfile? = if (profileResp.isSuccessful) {
            profileResp.body()?.firstOrNull()
        } else {
            null
        }

        val resolvedUsername = profile?.username?.takeIf { it.isNotBlank() }
            ?: (user.userMetadata?.get("username") as? String)?.takeIf { it.isNotBlank() }
            ?: user.email?.substringBefore("@")
            ?: "Viewer"

        val session = UserSession(
            accessToken = accessToken,
            refreshToken = refreshToken,
            userId = user.id,
            email = profile?.email ?: user.email.orEmpty(),
            username = resolvedUsername,
            role = profile?.role ?: "user",
            isActive = profile?.isActive ?: true,
            maxDevices = profile?.maxDevices ?: 2,
            blockExtraDevices = profile?.blockExtraDevices ?: true,
            expiresAt = profile?.expiresAt
        )

        if (profile != null && !profile.isActive) {
            if (logHistory) recordLoginHistory(user.id, session.email, "blocked", "ACCOUNT_SUSPENDED")
            return AuthActionResult.Blocked(
                reason = BlockedReason.SUSPENDED,
                message = ErrorMapper.mapAuthError("ACCOUNT_SUSPENDED", language),
                session = session
            )
        }

        if (profile != null && DateUtils.isExpired(profile.expiresAt)) {
            if (logHistory) recordLoginHistory(user.id, session.email, "blocked", "ACCOUNT_EXPIRED")
            return AuthActionResult.Blocked(
                reason = BlockedReason.EXPIRED,
                message = ErrorMapper.mapAuthError("ACCOUNT_EXPIRED", language),
                session = session
            )
        }

        val deviceId = prefs.getOrCreateDeviceId()
        val deviceName = DeviceUtils.getDeviceName()
        try {
            val deviceResp = NetworkModule.restApi.registerDeviceSession(
                RegisterDeviceRpcRequest(
                    deviceId = deviceId,
                    deviceName = deviceName,
                    osType = "Android",
                    appVersion = BuildConfig.VERSION_NAME
                )
            )
            if (!deviceResp.isSuccessful) {
                val rawErr = deviceResp.errorBody()?.string().orEmpty()
                val lower = rawErr.lowercase()
                when {
                    lower.contains("account_suspended") -> {
                        if (logHistory) recordLoginHistory(user.id, session.email, "blocked", "ACCOUNT_SUSPENDED")
                        return AuthActionResult.Blocked(
                            reason = BlockedReason.SUSPENDED,
                            message = ErrorMapper.mapAuthError(rawErr, language),
                            session = session
                        )
                    }
                    lower.contains("account_expired") -> {
                        if (logHistory) recordLoginHistory(user.id, session.email, "blocked", "ACCOUNT_EXPIRED")
                        return AuthActionResult.Blocked(
                            reason = BlockedReason.EXPIRED,
                            message = ErrorMapper.mapAuthError(rawErr, language),
                            session = session
                        )
                    }
                    lower.contains("device_limit_exceeded") -> {
                        if (logHistory) recordLoginHistory(user.id, session.email, "blocked", "DEVICE_LIMIT_EXCEEDED")
                        return AuthActionResult.Blocked(
                            reason = BlockedReason.DEVICE_LIMIT_EXCEEDED,
                            message = ErrorMapper.mapAuthError(rawErr, language),
                            session = session
                        )
                    }
                }
            }
        } catch (_: Exception) {
        }

        if (logHistory) {
            recordLoginHistory(user.id, session.email, "success", "viewer_login")
        }
        return AuthActionResult.Authenticated(session)
    }

    private suspend fun recordLoginHistory(
        userId: String,
        email: String,
        status: String,
        reason: String
    ) {
        try {
            NetworkModule.restApi.insertLoginHistory(
                LoginHistoryItem(
                    userId = userId,
                    email = email,
                    deviceName = DeviceUtils.getDeviceName(),
                    status = status,
                    reason = reason
                )
            )
        } catch (_: Exception) {
        }
    }
}
