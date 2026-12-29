package com.example.btmcontabilidad.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class DeliveryFundingSource(val apiValue: String, val label: String) {
    CASH_BOX("cash_box", "Caja Chica"),
    OTHER_FUNDS("other_funds", "Otros Fondos");

    companion object {
        fun fromApi(value: String?) = entries.firstOrNull { it.apiValue == value }
    }
}
