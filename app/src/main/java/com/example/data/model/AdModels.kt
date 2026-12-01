package com.example.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

enum class AdPlacement(val apiValue: String) {
    HOME_BANNER("home_banner"),
    IN_FEED_CARD("in_feed_card"),
    SPONSOR_SECTION("sponsor_section"),
    PRE_ROLL_VIDEO("pre_roll_video"),
    MOVIE_DETAIL_BANNER("movie_detail_banner");

    companion object {
        fun fromApi(value: String?): AdPlacement =
            entries.firstOrNull { it.apiValue == value } ?: HOME_BANNER
    }
}

@JsonClass(generateAdapter = true)
data class AdItem(
    val id: String = "",
    val title: String = "",
    val description: String? = null,
    @Json(name = "advertiser_name") val advertiserName: String? = null,
    @Json(name = "image_url") val imageUrl: String? = null,
    @Json(name = "video_url") val videoUrl: String? = null,
    @Json(name = "target_url") val targetUrl: String? = null,
    val placement: String = AdPlacement.HOME_BANNER.apiValue,
    @Json(name = "skip_after_seconds") val skipAfterSeconds: Int? = 5,
    @Json(name = "starts_at") val startsAt: String? = null,
    @Json(name = "ends_at") val endsAt: String? = null,
    @Json(name = "is_active") val isActive: Boolean = true,
    val priority: Int = 0,
    @Json(name = "impressions_count") val impressionsCount: Long = 0L,
    @Json(name = "clicks_count") val clicksCount: Long = 0L,
    @Json(name = "created_at") val createdAt: String? = null
)

@JsonClass(generateAdapter = true)
data class GetActiveAdsRpcRequest(
    @Json(name = "p_placement") val placement: String? = null
)

@JsonClass(generateAdapter = true)
data class TrackAdEventRpcRequest(
    @Json(name = "p_ad_id") val adId: String,
    @Json(name = "p_event_type") val eventType: String,
    @Json(name = "p_placement") val placement: String? = null,
    @Json(name = "p_device_id") val deviceId: String? = null
)

@JsonClass(generateAdapter = true)
data class AdEventInsertPayload(
    @Json(name = "ad_id") val adId: String,
    @Json(name = "user_id") val userId: String? = null,
    @Json(name = "event_type") val eventType: String,
    val placement: String? = null,
    @Json(name = "device_id") val deviceId: String? = null
)
