package com.example.data.repository

import com.example.data.local.AppPreferences
import com.example.data.model.AppNotification
import com.example.data.model.SubscriptionPlan
import com.example.data.model.SubscriptionRecord
import com.example.data.model.UserProfile
import com.example.data.remote.NetworkModule
import com.example.domain.EntitlementChecker

class AccountRepository(private val prefs: AppPreferences) {

    suspend fun fetchUserProfile(): Result<UserProfile?> {
        val userId = prefs.loadSession()?.userId ?: return Result.success(null)
        return try {
            val resp = NetworkModule.restApi.getProfile(idEq = "eq.$userId")
            if (resp.isSuccessful) {
                Result.success(resp.body()?.firstOrNull())
            } else {
                Result.failure(IllegalStateException("HTTP ${resp.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchSubscriptionPlans(): Result<List<SubscriptionPlan>> {
        return try {
            val resp = NetworkModule.restApi.getSubscriptionPlans()
            if (resp.isSuccessful) {
                Result.success(resp.body().orEmpty())
            } else {
                Result.failure(IllegalStateException("HTTP ${resp.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchUserSubscriptions(): Result<List<SubscriptionRecord>> {
        val userId = prefs.loadSession()?.userId ?: return Result.success(emptyList())
        return try {
            val resp = NetworkModule.restApi.getUserSubscriptions(userIdEq = "eq.$userId")
            if (resp.isSuccessful) {
                Result.success(resp.body().orEmpty())
            } else {
                Result.failure(IllegalStateException("HTTP ${resp.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun isAdFreeEntitled(): Boolean {
        return try {
            val subs = fetchUserSubscriptions().getOrDefault(emptyList())
            if (subs.isEmpty()) return false
            val plans = fetchSubscriptionPlans().getOrDefault(emptyList())
            EntitlementChecker.isUserAdFree(subs, plans)
        } catch (_: Exception) {
            false
        }
    }

    suspend fun fetchNotifications(): Result<List<AppNotification>> {
        val userId = prefs.loadSession()?.userId
        return try {
            val resp = NetworkModule.restApi.getNotifications()
            if (resp.isSuccessful) {
                val filtered = resp.body().orEmpty().filter { notif ->
                    notif.targetUserId == null || (userId != null && notif.targetUserId == userId)
                }
                Result.success(filtered)
            } else {
                Result.failure(IllegalStateException("HTTP ${resp.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
