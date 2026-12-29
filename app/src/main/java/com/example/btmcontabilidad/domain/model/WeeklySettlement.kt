package com.example.btmcontabilidad.domain.model

import com.example.btmcontabilidad.domain.model.serializers.BigDecimalSerializer
import kotlinx.serialization.Serializable
import java.math.BigDecimal

@Serializable
data class WeeklySettlement(
    val id: String,
    val branchId: String,
    val weekStart: String,
    val weekEnd: String,
    @Serializable(with = BigDecimalSerializer::class)
    val salesAmount: BigDecimal,
    @Serializable(with = BigDecimalSerializer::class)
    val prizesAmount: BigDecimal,
    @Serializable(with = BigDecimalSerializer::class)
    val commissionRate: BigDecimal,
    @Serializable(with = BigDecimalSerializer::class)
    val commissionAmount: BigDecimal,
    @Serializable(with = BigDecimalSerializer::class)
    val cashDeliveredAmount: BigDecimal,
    @Serializable(with = BigDecimalSerializer::class)
    val lossAbsorbedAmount: BigDecimal = BigDecimal.ZERO,
    @Serializable(with = BigDecimalSerializer::class)
    val weeklyBalance: BigDecimal,
    @Serializable(with = BigDecimalSerializer::class)
    val balanceBefore: BigDecimal,
    @Serializable(with = BigDecimalSerializer::class)
    val balanceAfter: BigDecimal,
    @Serializable(with = BigDecimalSerializer::class)
    val newDeficitAmount: BigDecimal = BigDecimal.ZERO,
    @Serializable(with = BigDecimalSerializer::class)
    val ownerBalanceBefore: BigDecimal = BigDecimal.ZERO,
    @Serializable(with = BigDecimalSerializer::class)
    val ownerBalanceAfter: BigDecimal = BigDecimal.ZERO,
    @Serializable(with = BigDecimalSerializer::class)
    val operatingDeficitBefore: BigDecimal = BigDecimal.ZERO,
    @Serializable(with = BigDecimalSerializer::class)
    val operatingDeficitAfter: BigDecimal = BigDecimal.ZERO,
    val notes: String? = null,
    val status: String = "confirmed",
    val settlementType: String = "standard",
    val branchCode: String? = null,
    val branchName: String? = null,
    val creatorName: String? = null,
    val createdAt: String? = null
) {
    val isLoss: Boolean get() = weeklyBalance < BigDecimal.ZERO
    val isGain: Boolean get() = weeklyBalance > BigDecimal.ZERO
    val isNeutral: Boolean get() = weeklyBalance.compareTo(BigDecimal.ZERO) == 0
    val resultLabel: String get() = when {
        isLoss -> "PERDIÓ"
        isGain -> "GANÓ"
        else -> "TABLAS"
    }
}
