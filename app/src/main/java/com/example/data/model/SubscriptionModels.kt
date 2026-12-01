package com.example.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class SubscriptionPlan(
    val id: String = "",
    val name: String = "",
    @Json(name = "duration_days") val durationDays: Int = 30,
    val price: Double? = null,
    val currency: String? = "IQD",
    @Json(name = "max_devices") val maxDevices: Int = 2,
    @Json(name = "max_quality") val maxQuality: String = "1080p",
    @Json(name = "ad_free") val adFree: Boolean = true,
    @Json(name = "is_active") val isActive: Boolean = true,
    @Json(name = "created_at") val createdAt: String? = null
)

@JsonClass(generateAdapter = true)
data class SubscriptionRecord(
    val id: String = "",
    @Json(name = "user_id") val userId: String = "",
    @Json(name = "plan_id") val planId: String? = null,
    @Json(name = "plan_name") val planName: String = "",
    @Json(name = "amount_paid") val amountPaid: Double? = null,
    val currency: String? = "IQD",
    @Json(name = "starts_at") val startsAt: String? = null,
    @Json(name = "expires_at") val expiresAt: String = "",
    val status: String = "active",
    @Json(name = "created_at") val createdAt: String? = null
)
