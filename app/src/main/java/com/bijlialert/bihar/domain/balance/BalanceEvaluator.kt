package com.bijlialert.bihar.domain.balance

import com.bijlialert.bihar.data.models.BalanceStatus

/**
 * Pure domain classifier for electricity meter balance status.
 * Never treats null or unverified balances as positive or zero.
 */
object BalanceEvaluator {
    fun evaluate(balanceAmount: Double?, isVerifiedLive: Boolean): BalanceStatus {
        if (!isVerifiedLive || balanceAmount == null || balanceAmount.isNaN()) {
            return BalanceStatus.UNKNOWN
        }
        return when {
            balanceAmount < 0.0 -> BalanceStatus.NEGATIVE
            balanceAmount == 0.0 -> BalanceStatus.ZERO
            else -> BalanceStatus.POSITIVE
        }
    }

    fun isNegativeCleared(status: BalanceStatus, isVerifiedLive: Boolean): Boolean {
        return isVerifiedLive && (status == BalanceStatus.POSITIVE || status == BalanceStatus.ZERO)
    }
}
