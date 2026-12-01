package com.example.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class LoginRequest(
    val email: String,
    val password: String
)

@JsonClass(generateAdapter = true)
data class RefreshRequest(
    @Json(name = "refresh_token") val refreshToken: String
)

@JsonClass(generateAdapter = true)
data class AuthResponse(
    @Json(name = "access_token") val accessToken: String? = null,
    @Json(name = "refresh_token") val refreshToken: String? = null,
    @Json(name = "expires_in") val expiresIn: Long? = null,
    @Json(name = "token_type") val tokenType: String? = null,
    val user: AuthUser? = null
)

@JsonClass(generateAdapter = true)
data class AuthUser(
    val id: String,
    val email: String? = null,
    val role: String? = null,
    @Json(name = "user_metadata") val userMetadata: Map<String, Any?>? = null
)

@JsonClass(generateAdapter = true)
data class UserProfile(
    val id: String,
    val username: String? = null,
    val email: String? = null,
    val role: String = "user",
    @Json(name = "is_active") val isActive: Boolean = true,
    @Json(name = "max_devices") val maxDevices: Int = 2,
    @Json(name = "block_extra_devices") val blockExtraDevices: Boolean = true,
    @Json(name = "subscription_plan_id") val subscriptionPlanId: String? = null,
    @Json(name = "expires_at") val expiresAt: String? = null,
    @Json(name = "created_at") val createdAt: String? = null,
    @Json(name = "updated_at") val updatedAt: String? = null
)

data class UserSession(
    val accessToken: String,
    val refreshToken: String,
    val userId: String,
    val email: String,
    val username: String,
    val role: String,
    val isActive: Boolean,
    val maxDevices: Int = 2,
    val blockExtraDevices: Boolean = true,
    val expiresAt: String? = null
)

sealed interface AuthState {
    data object CheckingSession : AuthState
    data object Unauthenticated : AuthState
    data class Authenticated(val session: UserSession) : AuthState
    data class Blocked(
        val reason: BlockedReason,
        val message: String,
        val session: UserSession? = null
    ) : AuthState
}

enum class BlockedReason {
    SUSPENDED,
    EXPIRED,
    DEVICE_LIMIT_EXCEEDED
}
