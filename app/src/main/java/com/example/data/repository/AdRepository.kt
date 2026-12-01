package com.example.data.repository

import com.example.data.local.AppPreferences
import com.example.data.model.AdEventInsertPayload
import com.example.data.model.AdItem
import com.example.data.model.GetActiveAdsRpcRequest
import com.example.data.model.TrackAdEventRpcRequest
import com.example.data.remote.NetworkModule
import com.example.utils.DateUtils
import java.util.Collections

class AdRepository(private val prefs: AppPreferences) {

    private val recordedImpressions = Collections.synchronizedSet(mutableSetOf<String>())

    suspend fun fetchActiveAds(placement: String? = null): List<AdItem> {
        // 1. Prefer get_active_ads(p_placement) RPC from backend schema
        try {
            val rpcResp = NetworkModule.restApi.getActiveAdsRpc(GetActiveAdsRpcRequest(placement))
            if (rpcResp.isSuccessful && rpcResp.body() != null) {
                return rpcResp.body()!!.filter { isCurrentlyValid(it, placement) }
                    .sortedByDescending { it.priority }
            }
        } catch (_: Exception) {
        }

        // 2. Fallback to direct ads table query filtered strictly by active window
        return try {
            val fallbackResp = NetworkModule.restApi.getActiveAdsFallback()
            if (fallbackResp.isSuccessful) {
                fallbackResp.body().orEmpty()
                    .filter { isCurrentlyValid(it, placement) }
                    .sortedByDescending { it.priority }
            } else {
                emptyList()
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun trackImpressionOnce(ad: AdItem) {
        if (ad.id.isBlank()) return
        val dedupeKey = "${ad.id}:${ad.placement}"
        if (!recordedImpressions.add(dedupeKey)) return
        trackEvent(adId = ad.id, eventType = "impression", placement = ad.placement)
    }

    suspend fun trackClick(ad: AdItem) {
        if (ad.id.isBlank()) return
        trackEvent(adId = ad.id, eventType = "click", placement = ad.placement)
    }

    private suspend fun trackEvent(adId: String, eventType: String, placement: String?) {
        val deviceId = prefs.getOrCreateDeviceId()
        try {
            val rpcResp = NetworkModule.restApi.trackAdEventRpc(
                TrackAdEventRpcRequest(
                    adId = adId,
                    eventType = eventType,
                    placement = placement,
                    deviceId = deviceId
                )
            )
            if (rpcResp.isSuccessful) return
        } catch (_: Exception) {
        }

        // Fallback direct insert if RPC isn't available yet
        try {
            val userId = prefs.loadSession()?.userId
            NetworkModule.restApi.insertAdEventFallback(
                AdEventInsertPayload(
                    adId = adId,
                    userId = userId,
                    eventType = eventType,
                    placement = placement,
                    deviceId = deviceId
                )
            )
        } catch (_: Exception) {
        }
    }

    private fun isCurrentlyValid(ad: AdItem, targetPlacement: String?): Boolean {
        if (!ad.isActive) return false
        if (targetPlacement != null && ad.placement != targetPlacement) return false
        val now = System.currentTimeMillis()
        if (DateUtils.isFuture(ad.startsAt, now)) return false
        if (DateUtils.isExpired(ad.endsAt, now)) return false
        return true
    }
}
