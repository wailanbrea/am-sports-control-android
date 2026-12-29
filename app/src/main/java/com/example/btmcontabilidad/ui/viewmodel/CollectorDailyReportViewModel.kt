package com.example.btmcontabilidad.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.btmcontabilidad.data.network.CollectorDto
import com.example.btmcontabilidad.data.repository.CollectorRepository
import com.example.btmcontabilidad.data.repository.RepositoryContainer
import com.example.btmcontabilidad.domain.calculator.FinancialCalculator
import com.example.btmcontabilidad.domain.model.Branch
import com.example.btmcontabilidad.domain.model.Collection
import com.example.btmcontabilidad.domain.model.CollectionStatus
import com.example.btmcontabilidad.domain.model.PaymentMethod
import com.example.btmcontabilidad.domain.repository.BranchRepository
import com.example.btmcontabilidad.domain.repository.CollectionRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

data class BranchDailyCollectionItem(
    val branch: Branch,
    val collections: List<Collection>,
    val totalCollected: BigDecimal,
    val hasCollections: Boolean,
    val isPending: Boolean
)

data class CollectorDailySummary(
    val totalCollected: BigDecimal = BigDecimal.ZERO,
    val totalCash: BigDecimal = BigDecimal.ZERO,
    val totalTransfer: BigDecimal = BigDecimal.ZERO,
    val totalOther: BigDecimal = BigDecimal.ZERO,
    val collectionsCount: Int = 0,
    val assignedBranchesCount: Int = 0,
    val branchesWithCollectionCount: Int = 0,
    val branchesPendingCount: Int = 0,
    val totalPendingBalance: BigDecimal = BigDecimal.ZERO
)

enum class CollectorReportFilter(val label: String) {
    ALL("Todas"),
    COLLECTED("Cobradas"),
    PENDING("Pendientes")
}

data class CollectorDailyReportUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val selectedCollectorId: Long = 0L,
    val collector: CollectorDto? = null,
    val allCollectors: List<CollectorDto> = emptyList(),
    val selectedDate: String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()),
    val summary: CollectorDailySummary = CollectorDailySummary(),
    val branchItems: List<BranchDailyCollectionItem> = emptyList(),
    val filteredBranchItems: List<BranchDailyCollectionItem> = emptyList(),
    val extraCollections: List<Collection> = emptyList(),
    val searchQuery: String = "",
    val selectedFilter: CollectorReportFilter = CollectorReportFilter.ALL
)

class CollectorDailyReportViewModel(
    private val collectorRepository: CollectorRepository = RepositoryContainer.Instance.collectorRepository,
    private val branchRepository: BranchRepository = RepositoryContainer.Instance.branchRepository,
    private val collectionRepository: CollectionRepository = RepositoryContainer.Instance.collectionRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CollectorDailyReportUiState())
    val uiState: StateFlow<CollectorDailyReportUiState> = _uiState.asStateFlow()

    private var rawBranches: List<Branch> = emptyList()
    private var rawCollections: List<Collection> = emptyList()

    fun initialize(collectorId: Long, initialDate: String? = null) {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val date = if (!initialDate.isNullOrBlank()) initialDate else today
        _uiState.update {
            it.copy(
                selectedCollectorId = collectorId,
                selectedDate = date,
                isLoading = true,
                errorMessage = null
            )
        }
        loadData()
    }

    fun loadData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                // Cargar lista de cobradores
                val collectors = try {
                    collectorRepository.getCollectors().first()
                } catch (_: Exception) {
                    emptyList()
                }

                // Cargar bancas frescas
                rawBranches = try {
                    branchRepository.fetchBranches()
                } catch (_: Exception) {
                    try {
                        branchRepository.getBranches().first()
                    } catch (_: Exception) {
                        emptyList()
                    }
                }

                // Cargar cobros
                rawCollections = try {
                    collectionRepository.getCollections().first()
                } catch (_: Exception) {
                    emptyList()
                }

                val currentCollectorId = _uiState.value.selectedCollectorId
                val currentCollector = collectors.firstOrNull { it.id == currentCollectorId }
                    ?: collectors.firstOrNull()

                val resolvedCollectorId = currentCollector?.id ?: currentCollectorId

                _uiState.update {
                    it.copy(
                        allCollectors = collectors,
                        selectedCollectorId = resolvedCollectorId,
                        collector = currentCollector,
                        isLoading = false
                    )
                }

                recalculate()
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.message ?: "Error al cargar la información del reporte"
                    )
                }
            }
        }
    }

    fun setDate(date: String) {
        if (date.isBlank() || date == _uiState.value.selectedDate) return
        _uiState.update { it.copy(selectedDate = date) }
        recalculate()
    }

    fun previousDay() {
        try {
            val current = LocalDate.parse(_uiState.value.selectedDate)
            val prev = current.minusDays(1).toString()
            setDate(prev)
        } catch (_: Exception) {}
    }

    fun nextDay() {
        try {
            val current = LocalDate.parse(_uiState.value.selectedDate)
            val next = current.plusDays(1).toString()
            setDate(next)
        } catch (_: Exception) {}
    }

    fun setToday() {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        setDate(today)
    }

    fun setCollector(collectorId: Long) {
        if (collectorId == _uiState.value.selectedCollectorId) return
        val found = _uiState.value.allCollectors.firstOrNull { it.id == collectorId }
        _uiState.update {
            it.copy(
                selectedCollectorId = collectorId,
                collector = found
            )
        }
        recalculate()
    }

    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        applyFilters()
    }

    fun setFilter(filter: CollectorReportFilter) {
        _uiState.update { it.copy(selectedFilter = filter) }
        applyFilters()
    }

    private fun recalculate() {
        val currentState = _uiState.value
        val collectorId = currentState.selectedCollectorId
        val date = currentState.selectedDate

        // Bancas asignadas a este cobrador
        val assignedBranches = rawBranches.filter { it.collectorUserId == collectorId }
        val assignedBranchIds = assignedBranches.map { it.id }.toSet()

        // Cobros de esta fecha
        val dateCollections = collectorCollectionsForDate(rawCollections, collectorId, date)

        // Cobros por banca
        val collectionsByBranch = dateCollections.groupBy { it.branchId }

        var totalCollected = BigDecimal.ZERO
        var totalCash = BigDecimal.ZERO
        var totalTransfer = BigDecimal.ZERO
        var totalOther = BigDecimal.ZERO
        var totalPendingBalance = BigDecimal.ZERO
        var branchesWithCollection = 0
        var branchesPending = 0

        val items = assignedBranches.map { branch ->
            val branchCols = collectionsByBranch[branch.id].orEmpty()
            val branchTotal = branchCols.fold(BigDecimal.ZERO) { acc, c -> acc.add(c.amount) }
            val hasCol = branchTotal > BigDecimal.ZERO
            val isPending = branch.ownerBalance > BigDecimal.ZERO
            if (isPending) {
                branchesPending++
                totalPendingBalance = totalPendingBalance.add(branch.ownerBalance)
            }

            if (hasCol) {
                branchesWithCollection++
                totalCollected = totalCollected.add(branchTotal)
                branchCols.forEach { col ->
                    when (col.paymentMethod) {
                        PaymentMethod.EFECTIVO -> totalCash = totalCash.add(col.amount)
                        PaymentMethod.TRANSFERENCIA -> totalTransfer = totalTransfer.add(col.amount)
                        PaymentMethod.OTRO -> totalOther = totalOther.add(col.amount)
                    }
                }
            }

            BranchDailyCollectionItem(
                branch = branch,
                collections = branchCols,
                totalCollected = branchTotal,
                hasCollections = hasCol,
                isPending = isPending
            )
        }.sortedWith(
            compareByDescending<BranchDailyCollectionItem> { it.hasCollections }
                .thenBy { it.branch.code }
        )

        // Cobros registrados por este cobrador fuera de sus bancas asignadas (si los hubiera)
        val extra = dateCollections.filter { col ->
            !assignedBranchIds.contains(col.branchId) &&
                (col.creatorId == collectorId.toString())
        }

        extra.forEach { col ->
            totalCollected = totalCollected.add(col.amount)
            when (col.paymentMethod) {
                PaymentMethod.EFECTIVO -> totalCash = totalCash.add(col.amount)
                PaymentMethod.TRANSFERENCIA -> totalTransfer = totalTransfer.add(col.amount)
                PaymentMethod.OTRO -> totalOther = totalOther.add(col.amount)
            }
        }

        val totalColsCount = items.sumOf { it.collections.size } + extra.size

        val summary = CollectorDailySummary(
            totalCollected = totalCollected,
            totalCash = totalCash,
            totalTransfer = totalTransfer,
            totalOther = totalOther,
            collectionsCount = totalColsCount,
            assignedBranchesCount = assignedBranches.size,
            branchesWithCollectionCount = branchesWithCollection,
            branchesPendingCount = branchesPending,
            totalPendingBalance = totalPendingBalance
        )

        _uiState.update {
            it.copy(
                summary = summary,
                branchItems = items,
                extraCollections = extra
            )
        }

        applyFilters()
    }

    private fun applyFilters() {
        val state = _uiState.value
        val query = state.searchQuery.trim().lowercase()

        val filtered = state.branchItems.filter { item ->
            val matchesFilter = when (state.selectedFilter) {
                CollectorReportFilter.ALL -> true
                CollectorReportFilter.COLLECTED -> item.hasCollections
                CollectorReportFilter.PENDING -> item.isPending
            }

            val branchText = "${item.branch.code} ${item.branch.name} ${item.branch.route}".lowercase()
            val matchesQuery = query.isBlank() || branchText.contains(query)

            matchesFilter && matchesQuery
        }

        _uiState.update { it.copy(filteredBranchItems = filtered) }
    }

    fun buildShareReportText(): String {
        val state = _uiState.value
        val collectorName = state.collector?.name ?: "Cobrador #${state.selectedCollectorId}"
        val sb = StringBuilder()
        sb.appendLine("📊 *INFORME DIARIO DE COBRADOR*")
        sb.appendLine("━━━━━━━━━━━━━━━━━━━━━━━━")
        sb.appendLine("👤 *Cobrador:* $collectorName")
        sb.appendLine("📅 *Fecha:* ${state.selectedDate}")
        sb.appendLine("💰 *TOTAL RECAUDADO:* ${FinancialCalculator.formatCurrency(state.summary.totalCollected)}")
        if (state.summary.totalCash > BigDecimal.ZERO) {
            sb.appendLine("  💵 Efectivo: ${FinancialCalculator.formatCurrency(state.summary.totalCash)}")
        }
        if (state.summary.totalTransfer > BigDecimal.ZERO) {
            sb.appendLine("  🏦 Transferencia: ${FinancialCalculator.formatCurrency(state.summary.totalTransfer)}")
        }
        if (state.summary.totalOther > BigDecimal.ZERO) {
            sb.appendLine("  💳 Otro método: ${FinancialCalculator.formatCurrency(state.summary.totalOther)}")
        }
        sb.appendLine("📝 *Cobros Realizados:* ${state.summary.collectionsCount}")
        sb.appendLine("🏢 *Cobertura:* ${state.summary.branchesWithCollectionCount} de ${state.summary.assignedBranchesCount} bancas")
        if (state.summary.totalPendingBalance > BigDecimal.ZERO) {
            sb.appendLine("⏳ *Saldo Pendiente en Ruta:* ${FinancialCalculator.formatCurrency(state.summary.totalPendingBalance)}")
        }
        sb.appendLine("━━━━━━━━━━━━━━━━━━━━━━━━")
        sb.appendLine("*DESGLOSE POR BANCA:*")
        state.branchItems.forEach { item ->
            if (item.hasCollections) {
                val methods = item.collections.joinToString { it.paymentMethod.label }
                sb.appendLine("✅ ${item.branch.code} - ${item.branch.name}: ${FinancialCalculator.formatCurrency(item.totalCollected)} ($methods)")
            } else {
                val bal = FinancialCalculator.formatCurrency(item.branch.ownerBalance)
                sb.appendLine("⏳ ${item.branch.code} - ${item.branch.name}: Sin cobro (Saldo pendiente: $bal)")
            }
        }
        if (state.extraCollections.isNotEmpty()) {
            sb.appendLine("━━━━━━━━━━━━━━━━━━━━━━━━")
            sb.appendLine("*COBROS FUERA DE RUTA:*")
            state.extraCollections.forEach { c ->
                sb.appendLine("⭐ Cobro #${c.id} en Banca #${c.branchId}: ${FinancialCalculator.formatCurrency(c.amount)} (${c.paymentMethod.label})")
            }
        }
        sb.appendLine("━━━━━━━━━━━━━━━━━━━━━━━━")
        sb.appendLine("BTM Contabilidad")
        return sb.toString()
    }
}

internal fun collectorCollectionsForDate(
    collections: List<Collection>,
    collectorId: Long,
    date: String
): List<Collection> = collections.filter {
    it.creatorId == collectorId.toString() &&
        it.status != CollectionStatus.CANCELLED &&
        it.businessDate.substringBefore("T").substringBefore(" ") == date
}
