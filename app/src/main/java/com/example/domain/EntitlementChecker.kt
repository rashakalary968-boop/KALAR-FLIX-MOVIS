package com.example.domain

import com.example.data.model.SubscriptionPlan
import com.example.data.model.SubscriptionRecord
import com.example.utils.DateUtils

object EntitlementChecker {

    fun findActiveSubscription(subscriptions: List<SubscriptionRecord>): SubscriptionRecord? {
        return subscriptions.firstOrNull { sub ->
            sub.status.equals("active", ignoreCase = true) && !DateUtils.isExpired(sub.expiresAt)
        }
    }

    fun isUserAdFree(
        subscriptions: List<SubscriptionRecord>,
        plans: List<SubscriptionPlan>
    ): Boolean {
        val active = findActiveSubscription(subscriptions) ?: return false
        val matchedPlan = plans.firstOrNull { plan ->
            (active.planId != null && plan.id == active.planId) ||
                plan.name.equals(active.planName, ignoreCase = true)
        }
        return matchedPlan?.adFree == true
    }
}
