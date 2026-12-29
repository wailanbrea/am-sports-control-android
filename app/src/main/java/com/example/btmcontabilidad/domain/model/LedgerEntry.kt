package com.example.btmcontabilidad.domain.model

import com.example.btmcontabilidad.domain.model.serializers.BigDecimalSerializer
import kotlinx.serialization.Serializable
import java.math.BigDecimal

@Serializable
data class LedgerEntry(
    val id: String,
    val branchId: String,
    val sourceType: LedgerSourceType,
    val sourceId: String,
    val entryType: LedgerEntryType,
    @Serializable(with = BigDecimalSerializer::class)
    val signedAmount: BigDecimal,
    @Serializable(with = BigDecimalSerializer::class)
    val balanceBefore: BigDecimal,
    @Serializable(with = BigDecimalSerializer::class)
    val balanceAfter: BigDecimal,
    val businessDate: String,
    val description: String,
    val createdBy: String = "SISTEMA",
    val reversalOfEntryId: String? = null,
    val branchCode: String? = null,
    val branchName: String? = null,
    val creatorId: Long? = null,
    val fundingSource: DeliveryFundingSource? = null,
    val reversed: Boolean = false
)

typealias LedgerTransaction = LedgerEntry

fun LedgerEntry.isMoneyDelivery(): Boolean = sourceType == LedgerSourceType.MONEY_DELIVERY

fun LedgerEntry.isCollection(): Boolean = sourceType == LedgerSourceType.COLLECTION

// Las dos partes de una entrega se registran en orden: déficit cubierto y aporte recuperable.
internal fun LedgerEntry.deliveryParts(entries: List<LedgerEntry>): List<LedgerEntry> {
    if (!isMoneyDelivery() || reversalOfEntryId != null) return listOf(this)
    return entries.filter {
        it.branchId == branchId && it.sourceType == sourceType && it.sourceId == sourceId &&
            it.reversalOfEntryId == null
    }.ifEmpty { listOf(this) }.sortedBy { it.id.toLongOrNull() }
}

fun LedgerEntry.deliveryTotal(entries: List<LedgerEntry>): BigDecimal =
    deliveryParts(entries).sumOf { it.signedAmount }.abs()

fun LedgerEntry.isCollectorMovement(): Boolean {
    if (fundingSource == DeliveryFundingSource.OTHER_FUNDS || reversed || reversalOfEntryId != null) return false
    return isCollection() || isMoneyDelivery()
}

fun LedgerEntry.isNegativeMovement(): Boolean {
    if (isMoneyDelivery() || reversalOfEntryId != null || sourceType == LedgerSourceType.CASH_MOVEMENT ||
        sourceType == LedgerSourceType.WEEKLY_LOSS_ABSORPTION
    ) return signedAmount < BigDecimal.ZERO
    val desc = description.lowercase()
    val src = sourceType.name.lowercase()
    return src.contains("advance") ||
            desc.contains("pérdida") ||
            desc.contains("perdida") ||
            desc.contains("adelanto") ||
            entryType.name.equals("result_negative", ignoreCase = true) ||
            (signedAmount < BigDecimal.ZERO && !isCollection())
}
