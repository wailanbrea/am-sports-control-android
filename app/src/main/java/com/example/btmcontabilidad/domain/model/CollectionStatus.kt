package com.example.btmcontabilidad.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class CollectionStatus(val label: String) {
    REGISTERED("Registrado"),
    VERIFIED("Verificado"),
    CANCELLED("Cancelado");

    companion object {
        fun fromApiStatus(value: String?): CollectionStatus = when (value?.lowercase()) {
            "confirmed", "verified" -> VERIFIED
            "reversed", "cancelled", "canceled" -> CANCELLED
            else -> REGISTERED
        }
    }
}
