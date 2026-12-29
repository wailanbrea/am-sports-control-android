package com.example.btmcontabilidad.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.btmcontabilidad.data.repository.RepositoryContainer
import com.example.btmcontabilidad.domain.model.Branch
import com.example.btmcontabilidad.domain.model.WeeklySettlement
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal

enum class WeeklySettlementFilter(val label: String) {
    ALL("Todas"),
    WON("Ganaron"),
    LOST("Perdieron")
}

data class PeriodOption(
    val id: String,
    val title: String,
    val subtitle: String,
    val startDate: String?,
    val endDate: String?
)

data class WeeklySettlementSummary(
    val totalSales: BigDecimal = BigDecimal.ZERO,
    val totalPrizes: BigDecimal = BigDecimal.ZERO,
    val totalCommissions: BigDecimal = BigDecimal.ZERO,
    val netBalance: BigDecimal = BigDecimal.ZERO,
    val totalCount: Int = 0,
    val wonCount: Int = 0,
    val lostCount: Int = 0,
    val neutralCount: Int = 0
) {
    val isNetGain: Boolean get() = netBalance > BigDecimal.ZERO
    val isNetLoss: Boolean get() = netBalance < BigDecimal.ZERO
}

data class WeeklySettlementsReportUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val allSettlements: List<WeeklySettlement> = emptyList(),
    val filteredSettlements: List<WeeklySettlement> = emptyList(),
    val branches: List<Branch> = emptyList(),
    val branchesMap: Map<String, Branch> = emptyMap(),
    val selectedBranchId: String? = null,
    val selectedFilter: WeeklySettlementFilter = WeeklySettlementFilter.ALL,
    val searchQuery: String = "",
    val selectedPeriodOptionId: String = "CURRENT_WEEK",
    val availablePeriods: List<PeriodOption> = emptyList(),
    val customStartDate: String = "",
    val customEndDate: String = "",
    val showCustomDatePicker: Boolean = false,
    val summary: WeeklySettlementSummary = WeeklySettlementSummary(),
    val selectedSettlementForModal: WeeklySettlement? = null
) {
    val activePeriodLabel: String
        get() {
            if (selectedPeriodOptionId == "CUSTOM") {
                return if (customStartDate.isNotBlank() && customEndDate.isNotBlank()) {
                    "$customStartDate al $customEndDate"
                } else "Rango personalizado"
            }
            val opt = availablePeriods.find { it.id == selectedPeriodOptionId }
            return opt?.let { "${it.title}: ${it.subtitle}" } ?: "Todas las fechas"
        }
}

fun cleanPeriodDate(raw: String?): String {
    if (raw.isNullOrBlank()) return ""
    return raw.substringBefore('T').trim()
}

fun formatHumanPeriod(startDateRaw: String?, endDateRaw: String?): String {
    val start = cleanPeriodDate(startDateRaw)
    val end = cleanPeriodDate(endDateRaw)
    if (start.isBlank() && end.isBlank()) return "Todas las fechas"
    if (start.isBlank()) return "Hasta $end"
    if (end.isBlank()) return "Desde $start"
    return try {
        val s = java.time.LocalDate.parse(start)
        val e = java.time.LocalDate.parse(end)
        val sDay = s.dayOfMonth
        val sMonth = s.format(java.time.format.DateTimeFormatter.ofPattern("MMM", java.util.Locale.forLanguageTag("es-ES")))
        val eDay = e.dayOfMonth
        val eMonth = e.format(java.time.format.DateTimeFormatter.ofPattern("MMM yyyy", java.util.Locale.forLanguageTag("es-ES")))
        if (s.month == e.month && s.year == e.year) {
            "$sDay - $eDay $eMonth"
        } else {
            "$sDay $sMonth - $eDay $eMonth"
        }
    } catch (_: Exception) {
        "$start al $end"
    }
}

class WeeklySettlementsReportViewModel(
    private val repositoryContainer: RepositoryContainer = RepositoryContainer.Instance
) : ViewModel() {
    private val _uiState = MutableStateFlow(WeeklySettlementsReportUiState())
    val uiState: StateFlow<WeeklySettlementsReportUiState> = _uiState.asStateFlow()

    init {
        loadData()
    }

    fun initialize(initialBranchId: String? = null) {
        if (initialBranchId != null && initialBranchId != _uiState.value.selectedBranchId) {
            _uiState.update { it.copy(selectedBranchId = initialBranchId) }
            applyFilters()
        }
    }

    fun refresh() {
        loadData()
    }

    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        applyFilters()
    }

    fun setFilter(filter: WeeklySettlementFilter) {
        _uiState.update { it.copy(selectedFilter = filter) }
        applyFilters()
    }

    fun setBranchFilter(branchId: String?) {
        _uiState.update { it.copy(selectedBranchId = branchId) }
        applyFilters()
    }

    fun selectPeriodOption(optionId: String) {
        _uiState.update { it.copy(selectedPeriodOptionId = optionId) }
        applyFilters()
    }

    fun setCustomDateRange(start: String, end: String) {
        _uiState.update {
            it.copy(
                customStartDate = start.trim(),
                customEndDate = end.trim(),
                selectedPeriodOptionId = "CUSTOM",
                showCustomDatePicker = false
            )
        }
        applyFilters()
    }

    fun setShowCustomDatePicker(show: Boolean) {
        _uiState.update { it.copy(showCustomDatePicker = show) }
    }

    fun selectSettlementForModal(settlement: WeeklySettlement?) {
        _uiState.update { it.copy(selectedSettlementForModal = settlement) }
    }

    private fun loadData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val branches = repositoryContainer.branchRepository.getBranches().firstOrNull() ?: emptyList()
                val branchesMap = branches.associateBy { it.id }

                val settlementsRaw = repositoryContainer.weeklySettlementRepository.getAll().firstOrNull() ?: emptyList()

                // Enriquecer cada settlement con el código y nombre de banca
                val enrichedSettlements = settlementsRaw.map { s ->
                    val b = branchesMap[s.branchId]
                    if ((s.branchCode.isNullOrBlank() || s.branchName.isNullOrBlank()) && b != null) {
                        s.copy(
                            branchCode = if (s.branchCode.isNullOrBlank()) b.code else s.branchCode,
                            branchName = if (s.branchName.isNullOrBlank()) b.name else s.branchName
                        )
                    } else s
                }

                // Extraer períodos disponibles ordenados descendente
                val distinctPeriods = enrichedSettlements.map {
                    cleanPeriodDate(it.weekStart) to cleanPeriodDate(it.weekEnd)
                }.distinct().sortedByDescending { it.second }

                val options = mutableListOf<PeriodOption>()
                var initialOptionId = "ALL"

                if (distinctPeriods.isNotEmpty()) {
                    val first = distinctPeriods[0]
                    options.add(
                        PeriodOption(
                            id = "CURRENT_WEEK",
                            title = "Esta Semana",
                            subtitle = formatHumanPeriod(first.first, first.second),
                            startDate = first.first,
                            endDate = first.second
                        )
                    )
                    initialOptionId = "CURRENT_WEEK"

                    if (distinctPeriods.size > 1) {
                        val second = distinctPeriods[1]
                        options.add(
                            PeriodOption(
                                id = "PREVIOUS_WEEK",
                                title = "Semana Anterior",
                                subtitle = formatHumanPeriod(second.first, second.second),
                                startDate = second.first,
                                endDate = second.second
                            )
                        )
                    }

                    for (i in 2 until distinctPeriods.size) {
                        val p = distinctPeriods[i]
                        options.add(
                            PeriodOption(
                                id = "WEEK_$i",
                                title = "Semana ${p.first}",
                                subtitle = formatHumanPeriod(p.first, p.second),
                                startDate = p.first,
                                endDate = p.second
                            )
                        )
                    }
                }

                options.add(
                    PeriodOption(
                        id = "ALL",
                        title = "Todas",
                        subtitle = "Historial completo",
                        startDate = null,
                        endDate = null
                    )
                )

                val activeId = if (_uiState.value.selectedPeriodOptionId in options.map { it.id } || _uiState.value.selectedPeriodOptionId == "CUSTOM") {
                    _uiState.value.selectedPeriodOptionId
                } else {
                    initialOptionId
                }

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        allSettlements = enrichedSettlements,
                        branches = branches,
                        branchesMap = branchesMap,
                        availablePeriods = options,
                        selectedPeriodOptionId = activeId
                    )
                }
                applyFilters()
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isLoading = false, errorMessage = e.message ?: "Error al cargar cuadres semanales")
                }
            }
        }
    }

    private fun applyFilters() {
        val state = _uiState.value
        var list = state.allSettlements

        // Filtro por banca
        if (!state.selectedBranchId.isNullOrBlank()) {
            list = list.filter { it.branchId == state.selectedBranchId }
        }

        // Filtro por período
        if (state.selectedPeriodOptionId == "CUSTOM") {
            if (state.customStartDate.isNotBlank()) {
                list = list.filter { cleanPeriodDate(it.weekStart) >= state.customStartDate }
            }
            if (state.customEndDate.isNotBlank()) {
                list = list.filter { cleanPeriodDate(it.weekEnd) <= state.customEndDate }
            }
        } else {
            val opt = state.availablePeriods.find { it.id == state.selectedPeriodOptionId }
            if (opt != null && opt.startDate != null && opt.endDate != null) {
                list = list.filter {
                    cleanPeriodDate(it.weekStart) == opt.startDate &&
                    cleanPeriodDate(it.weekEnd) == opt.endDate
                }
            }
        }

        // Filtro Ganaron / Perdieron
        list = when (state.selectedFilter) {
            WeeklySettlementFilter.ALL -> list
            WeeklySettlementFilter.WON -> list.filter { it.isGain }
            WeeklySettlementFilter.LOST -> list.filter { it.isLoss }
        }

        // Búsqueda de texto (insensible a mayúsculas/minúsculas y acentos)
        if (state.searchQuery.isNotBlank()) {
            val q = state.searchQuery.trim().lowercase()
            list = list.filter {
                (it.branchCode?.lowercase()?.contains(q) == true) ||
                (it.branchName?.lowercase()?.contains(q) == true) ||
                it.branchId.contains(q) ||
                it.notes?.lowercase()?.contains(q) == true
            }
        }

        // Calcular acumulados
        var totalSales = BigDecimal.ZERO
        var totalPrizes = BigDecimal.ZERO
        var totalComm = BigDecimal.ZERO
        var won = 0
        var lost = 0
        var neutral = 0

        for (item in list) {
            totalSales = totalSales.add(item.salesAmount)
            totalPrizes = totalPrizes.add(item.prizesAmount)
            totalComm = totalComm.add(item.commissionAmount)
            when {
                item.isGain -> won++
                item.isLoss -> lost++
                else -> neutral++
            }
        }

        val net = totalSales.subtract(totalPrizes).subtract(totalComm)
        val summary = WeeklySettlementSummary(
            totalSales = totalSales,
            totalPrizes = totalPrizes,
            totalCommissions = totalComm,
            netBalance = net,
            totalCount = list.size,
            wonCount = won,
            lostCount = lost,
            neutralCount = neutral
        )

        _uiState.update {
            it.copy(
                filteredSettlements = list,
                summary = summary
            )
        }
    }
}
