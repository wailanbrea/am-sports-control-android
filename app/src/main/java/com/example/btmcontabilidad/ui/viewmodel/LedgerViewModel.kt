package com.example.btmcontabilidad.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.btmcontabilidad.data.repository.RepositoryContainer
import com.example.btmcontabilidad.domain.calculator.FinancialCalculator
import com.example.btmcontabilidad.domain.model.Branch
import com.example.btmcontabilidad.domain.model.DeliveryFundingSource
import com.example.btmcontabilidad.domain.model.LedgerEntry
import com.example.btmcontabilidad.domain.model.LedgerEntryType
import com.example.btmcontabilidad.domain.model.LedgerSourceType
import com.example.btmcontabilidad.domain.model.isCollectorMovement
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal

enum class LedgerTypeFilter(val label: String) {
    ALL("Todas"),
    COLLECTION("Cobros"),
    MONEY_DELIVERY("Entregas"),
    ADVANCE("Adelantos")
}

data class LedgerUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val actionSuccessMessage: String? = null,
    val entries: List<LedgerEntry> = emptyList(),
    val filteredEntries: List<LedgerEntry> = emptyList(),
    val collectorEntries: List<LedgerEntry> = emptyList(),
    val selectedTypeFilter: LedgerTypeFilter = LedgerTypeFilter.ALL,
    val selectedBranchId: String? = null,
    val searchQuery: String = "",
    val totalDebits: BigDecimal = BigDecimal.ZERO,
    val totalCredits: BigDecimal = BigDecimal.ZERO,
    val branchesMap: Map<String, Branch> = emptyMap()
) {
    fun filteredDeliveryTotals(): Map<DeliveryFundingSource, BigDecimal> {
        // Al buscar un asiento, tomar la entrega completa sin incluir cobros con el mismo ID.
        val matching = filteredEntries.filter { it.sourceType == LedgerSourceType.MONEY_DELIVERY }
            .map { it.branchId to it.sourceId }.toSet()
        val totals = DeliveryFundingSource.entries.associateWith { BigDecimal.ZERO }.toMutableMap()
        for (entry in entries) {
            if (entry.sourceType != LedgerSourceType.MONEY_DELIVERY || entry.reversed ||
                entry.reversalOfEntryId != null || (entry.branchId to entry.sourceId) !in matching
            ) continue
            val source = entry.fundingSource ?: DeliveryFundingSource.CASH_BOX
            totals[source] = totals.getValue(source) + entry.signedAmount.abs()
        }
        return totals
    }
}

class LedgerViewModel(
    private val repositoryContainer: RepositoryContainer = RepositoryContainer.Instance
) : ViewModel() {

    private val _uiState = MutableStateFlow(LedgerUiState())
    val uiState: StateFlow<LedgerUiState> = _uiState.asStateFlow()

    init {
        loadLedgerEntries()
    }

    fun refresh() {
        loadLedgerEntries()
    }

    private var loadJob: kotlinx.coroutines.Job? = null

    fun loadLedgerEntries() {
        if (loadJob?.isActive == true && _uiState.value.entries.isNotEmpty()) {
            return
        }
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            val hasExisting = _uiState.value.entries.isNotEmpty()
            if (!hasExisting) {
                _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            }
            try {
                val branches = try {
                    repositoryContainer.branchRepository.fetchBranches()
                } catch (_: Exception) {
                    repositoryContainer.branchRepository.getBranches().firstOrNull() ?: emptyList()
                }
                val branchesMap = branches.associateBy { it.id }

                repositoryContainer.ledgerRepository.getLedgerEntries().collect { entryList ->
                    var debits = BigDecimal.ZERO
                    var credits = BigDecimal.ZERO

                    for (entry in entryList) {
                        if (entry.entryType == LedgerEntryType.DEBIT) {
                            debits = debits.add(entry.signedAmount.abs())
                        } else {
                            credits = credits.add(entry.signedAmount.abs())
                        }
                    }

                    val collectorList = entryList.filter { it.isCollectorMovement() }

                    val updatedState = _uiState.value.copy(
                        isLoading = false,
                        entries = entryList,
                        collectorEntries = collectorList,
                        branchesMap = branchesMap,
                        totalDebits = FinancialCalculator.roundMoney(debits),
                        totalCredits = FinancialCalculator.roundMoney(credits)
                    )

                    _uiState.value = applyFilterAndSearch(updatedState)
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.message ?: "Error al cargar las entradas del libro mayor"
                    )
                }
            }
        }
    }

    fun setSearchQuery(query: String) {
        val updatedState = _uiState.value.copy(searchQuery = query)
        _uiState.value = applyFilterAndSearch(updatedState)
    }

    fun setTypeFilter(typeFilter: LedgerTypeFilter) {
        val updatedState = _uiState.value.copy(selectedTypeFilter = typeFilter)
        _uiState.value = applyFilterAndSearch(updatedState)
    }

    fun setBranchFilter(branchId: String?) {
        val updatedState = _uiState.value.copy(selectedBranchId = branchId)
        _uiState.value = applyFilterAndSearch(updatedState)
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, actionSuccessMessage = null) }
    }

    fun reverseTransaction(entryId: String, reason: String, reversedBy: String = "SISTEMA") {
        viewModelScope.launch {
            _uiState.update { it.copy(errorMessage = null, actionSuccessMessage = null) }
            try {
                if (reason.isBlank()) {
                    _uiState.update { it.copy(errorMessage = "Debe especificar un motivo de anulación") }
                    return@launch
                }

                val delivery = _uiState.value.entries.firstOrNull { it.id == entryId && it.fundingSource != null }
                repositoryContainer.reverseLedgerEntry(entryId, reason, reversedBy)
                repositoryContainer.clearCaches()
                loadJob?.cancel()
                loadLedgerEntries()
                _uiState.update {
                    it.copy(
                        actionSuccessMessage = if (delivery != null) "Entrega #${delivery.sourceId} anulada."
                            else "Transacción #$entryId anulada."
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        errorMessage = e.message ?: "Error al anular la transacción $entryId"
                    )
                }
            }
        }
    }

    private fun applyFilterAndSearch(state: LedgerUiState): LedgerUiState {
        val query = state.searchQuery.trim().lowercase()

        val filtered = state.entries.filter { entry ->
            val matchesBranch = state.selectedBranchId == null || entry.branchId == state.selectedBranchId

            val matchesType = when (state.selectedTypeFilter) {
                LedgerTypeFilter.ALL -> true
                LedgerTypeFilter.COLLECTION -> entry.sourceType == LedgerSourceType.COLLECTION
                LedgerTypeFilter.MONEY_DELIVERY -> entry.sourceType == LedgerSourceType.MONEY_DELIVERY
                LedgerTypeFilter.ADVANCE -> entry.sourceType == LedgerSourceType.ADVANCE
            }

            val matchesQuery = query.isBlank() ||
                    entry.id.lowercase().contains(query) ||
                    entry.description.lowercase().contains(query) ||
                    entry.fundingSource?.label?.contains(query, ignoreCase = true) == true ||
                    entry.branchId.lowercase().contains(query) ||
                    entry.createdBy.lowercase().contains(query)

            matchesBranch && matchesType && matchesQuery
        }

        return state.copy(filteredEntries = filtered)
    }
}
