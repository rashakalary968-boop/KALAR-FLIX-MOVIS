package com.example.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class RegisterDeviceRpcRequest(
    @Json(name = "p_device_id") val deviceId: String,
    @Json(name = "p_device_name") val deviceName: String,
    @Json(name = "p_os_type") val osType: String = "Android",
    @Json(name = "p_app_version") val appVersion: String? = null
)

@JsonClass(generateAdapter = true)
data class RegisterDeviceRpcResponse(
    val allowed: Boolean = false,
    @Json(name = "device_id") val deviceId: String? = null,
    @Json(name = "last_active_at") val lastActiveAt: String? = null
)

@JsonClass(generateAdapter = true)
data class AppNotification(
    val id: String = "",
    val title: String = "",
    val body: String = "",
    val category: String = "announcement",
    @Json(name = "target_user_id") val targetUserId: String? = null,
    @Json(name = "delivery_channel") val deliveryChannel: String = "in_app_db",
    @Json(name = "delivery_status") val deliveryStatus: String = "queued",
    @Json(name = "created_at") val createdAt: String? = null
)

@JsonClass(generateAdapter = true)
data class LoginHistoryItem(
    val id: String? = null,
    @Json(name = "user_id") val userId: String,
    val email: String? = null,
    @Json(name = "device_name") val deviceName: String? = null,
    val status: String = "success",
    val reason: String? = null,
    @Json(name = "created_at") val createdAt: String? = null
)

@JsonClass(generateAdapter = true)
data class FavoriteRow(
    val id: String = "",
    @Json(name = "user_id") val userId: String = "",
    @Json(name = "movie_id") val movieId: String = "",
    @Json(name = "created_at") val createdAt: String? = null
)

@JsonClass(generateAdapter = true)
data class FavoriteInsertPayload(
    @Json(name = "user_id") val userId: String,
    @Json(name = "movie_id") val movieId: String
)
