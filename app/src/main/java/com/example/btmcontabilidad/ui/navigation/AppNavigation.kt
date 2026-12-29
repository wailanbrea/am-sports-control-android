package com.example.btmcontabilidad.ui.navigation

import kotlinx.serialization.Serializable

sealed interface AppRoute

@Serializable
data object DashboardRoute : AppRoute

@Serializable
data object BancasRoute : AppRoute

@Serializable
data class BranchDetailRoute(val branchId: String, val refreshKey: Long = 0L) : AppRoute

@Serializable
data class BranchFormRoute(val branchId: String? = null) : AppRoute

@Serializable
data class RegisterCollectionRoute(val initialBranchId: String? = null) : AppRoute

@Serializable
data class RegisterAdvanceRoute(val initialBranchId: String? = null) : AppRoute

@Serializable
data class RegisterWeeklySettlementRoute(val branchId: String, val previousBalance: String) : AppRoute

@Serializable
data class RegisterManualResultRoute(
    val branchId: String = "",
    val previousBalance: String = "0.00",
    val initialType: String = "PROFIT"
) : AppRoute

@Serializable
data class RegisterMoneyDeliveryRoute(
    val branchId: String = "",
    val suggestedAmount: String = "0.00",
    val manualResultId: Long? = null,
    val weeklySettlementId: Long? = null,
    val initialMode: String = "WEEKLY_DELIVERY"
) : AppRoute

@Serializable
data object LedgerRoute : AppRoute

@Serializable
data object ReportsRoute : AppRoute

@Serializable
data class CashBoxRoute(val initialBranchId: String? = null) : AppRoute

@Serializable
data object ExportRoute : AppRoute

@Serializable
data object CollectionListRoute : AppRoute

@Serializable
data object AdvanceListRoute : AppRoute

@Serializable
data object CollectorsRoute : AppRoute

@Serializable
data class RegisterExpenseRoute(
    val initialBranchId: String? = null,
    val initialCategoryId: String? = null
) : AppRoute

@Serializable
data class PeriodicoRiferosRoute(val initialBranchId: String? = null) : AppRoute

@Serializable
data class CollectorDailyReportRoute(
    val collectorId: Long,
    val initialDate: String? = null
) : AppRoute
