package com.example.btmcontabilidad.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.btmcontabilidad.data.repository.RepositoryContainer
import com.example.btmcontabilidad.domain.calculator.FinancialCalculator
import com.example.btmcontabilidad.domain.model.WeeklySettlement
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

data class WeeklySettlementUiState(
    val branchId: String = "",
    val weekStart: String = "",
    val weekEnd: String = "",
    val salesInput: String = "",
    val prizesInput: String = "",
    val commissionRateInput: String = "20",
    val commissionAmountInput: String = "",
    val notesInput: String = "",
    val previousBalance: BigDecimal = BigDecimal.ZERO,
    val ownerBalanceBefore: BigDecimal = BigDecimal.ZERO,
    val operatingDeficitBefore: BigDecimal = BigDecimal.ZERO,
    val projectedOwnerBalance: BigDecimal = BigDecimal.ZERO,
    val projectedOperatingDeficit: BigDecimal = BigDecimal.ZERO,
    val commissionAmount: BigDecimal = BigDecimal.ZERO,
    val gameResult: BigDecimal = BigDecimal.ZERO,
    val operatingResult: BigDecimal = BigDecimal.ZERO,
    val weeklyBalance: BigDecimal = BigDecimal.ZERO,
    val projectedBalance: BigDecimal = BigDecimal.ZERO,
    val newDeficitAmount: BigDecimal = BigDecimal.ZERO,
    val isLoss: Boolean = false,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
    val settlementSaved: Boolean = false,
    val savedSettlement: WeeklySettlement? = null
)

class WeeklySettlementViewModel(
    private val repositoryContainer: RepositoryContainer = RepositoryContainer.Instance
) : ViewModel() {
    private val _uiState = MutableStateFlow(WeeklySettlementUiState())
    val uiState: StateFlow<WeeklySettlementUiState> = _uiState.asStateFlow()

    fun initialize(branchId: String, previousBalance: BigDecimal) {
        if (_uiState.value.branchId == branchId) return
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
        val start = format(calendar.time)
        calendar.add(Calendar.DAY_OF_MONTH, 6)
        val end = format(calendar.time)
        _uiState.value = WeeklySettlementUiState(
            branchId = branchId,
            weekStart = start,
            weekEnd = end,
            previousBalance = previousBalance,
            ownerBalanceBefore = previousBalance.max(BigDecimal.ZERO),
            operatingDeficitBefore = previousBalance.negate().max(BigDecimal.ZERO),
            projectedOwnerBalance = previousBalance.max(BigDecimal.ZERO),
            projectedOperatingDeficit = previousBalance.negate().max(BigDecimal.ZERO),
            projectedBalance = previousBalance
        )
        viewModelScope.launch {
            val branch = repositoryContainer.branchRepository.getBranchById(branchId).firstOrNull()
            if (branch != null) {
                val rateStr = branch.commissionRate.takeIf { it > BigDecimal.ZERO }
                    ?.stripTrailingZeros()?.toPlainString()
                updateAmounts {
                    it.copy(
                        commissionRateInput = rateStr ?: it.commissionRateInput,
                        previousBalance = branch.currentBalance,
                        ownerBalanceBefore = branch.ownerBalance,
                        operatingDeficitBefore = branch.operatingDeficit
                    )
                }
            }
        }
    }

    fun updateWeekStart(value: String) = _uiState.update { it.copy(weekStart = value) }
    fun updateWeekEnd(value: String) = _uiState.update { it.copy(weekEnd = value) }
    fun updateSales(value: String) = updateAmounts { it.copy(salesInput = value) }
    fun updatePrizes(value: String) = updateAmounts { it.copy(prizesInput = value) }
    fun updateCommissionRate(value: String) = updateAmounts { it.copy(commissionRateInput = value) }
    fun updateCommissionAmount(value: String) = updateAmounts { it.copy(commissionAmountInput = value) }
    fun updateNotes(value: String) = _uiState.update { it.copy(notesInput = value) }
    fun clearMessages() = _uiState.update { it.copy(errorMessage = null) }

    fun submit() {
        viewModelScope.launch {
            val state = _uiState.value
            val sales = state.salesInput.toAmountOrZero()
            val prizes = state.prizesInput.toAmountOrZero()
            val commissionRate = state.commissionRateInput.toAmountOrZero()
            if (state.branchId.isBlank()) return@launch setError("No se identificó la banca")
            if (state.weekStart.isBlank() || state.weekEnd.isBlank()) return@launch setError("Debe indicar el período semanal")
            if (sales == BigDecimal.ZERO && prizes == BigDecimal.ZERO) {
                return@launch setError("Debe ingresar al menos un monto mayor que cero")
            }
            if (commissionRate > BigDecimal("100")) return@launch setError("La comisión no puede superar el 100%")

            val calculatedCommission = sales.multiply(commissionRate)
                .divide(BigDecimal("100"), 2, RoundingMode.HALF_UP)
            val commissionAmount = if (state.commissionAmountInput.isNotBlank()) {
                state.commissionAmountInput.toAmountOrZero()
            } else {
                calculatedCommission
            }

            val gameResult = sales.subtract(prizes).subtract(commissionAmount)
            val projection = projectAccount(state.ownerBalanceBefore, state.operatingDeficitBefore, gameResult)

            _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }
            try {
                val saved = repositoryContainer.registerWeeklySettlement(
                    WeeklySettlement(
                        id = "weekly_${UUID.randomUUID()}",
                        branchId = state.branchId,
                        weekStart = state.weekStart,
                        weekEnd = state.weekEnd,
                        salesAmount = sales,
                        prizesAmount = prizes,
                        commissionRate = commissionRate,
                        commissionAmount = commissionAmount,
                        cashDeliveredAmount = BigDecimal.ZERO,
                        lossAbsorbedAmount = if (gameResult < BigDecimal.ZERO) gameResult.abs() else BigDecimal.ZERO,
                        weeklyBalance = gameResult,
                        balanceBefore = state.previousBalance,
                        balanceAfter = projection.currentBalance,
                        newDeficitAmount = BigDecimal.ZERO,
                        ownerBalanceBefore = state.ownerBalanceBefore,
                        ownerBalanceAfter = projection.ownerBalance,
                        operatingDeficitBefore = state.operatingDeficitBefore,
                        operatingDeficitAfter = projection.operatingDeficit,
                        notes = state.notesInput.trim().ifBlank { null },
                        status = "closed",
                        settlementType = if (gameResult < BigDecimal.ZERO) "realized_loss" else "operating_result"
                    )
                )
                _uiState.update { it.copy(isSubmitting = false, settlementSaved = true, savedSettlement = saved) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isSubmitting = false, errorMessage = e.message ?: "No se pudo liquidar la cuenta semanal")
                }
            }
        }
    }

    private fun updateAmounts(update: (WeeklySettlementUiState) -> WeeklySettlementUiState) {
        _uiState.update { current ->
            val updated = update(current)
            val sales = updated.salesInput.toAmountOrZero()
            val prizes = updated.prizesInput.toAmountOrZero()
            val commissionRate = updated.commissionRateInput.toAmountOrZero()

            val calculatedCommission = sales.multiply(commissionRate)
                .divide(BigDecimal("100"), 2, RoundingMode.HALF_UP)
            val commission = if (updated.commissionAmountInput.isNotBlank()) {
                updated.commissionAmountInput.toAmountOrZero()
            } else {
                calculatedCommission
            }

            val gameResult = sales.subtract(prizes).subtract(commission)
            val projection = projectAccount(updated.ownerBalanceBefore, updated.operatingDeficitBefore, gameResult)

            updated.copy(
                commissionAmount = FinancialCalculator.roundMoney(commission),
                gameResult = FinancialCalculator.roundMoney(gameResult),
                operatingResult = FinancialCalculator.roundMoney(gameResult),
                isLoss = gameResult < BigDecimal.ZERO,
                weeklyBalance = FinancialCalculator.roundMoney(gameResult),
                projectedBalance = FinancialCalculator.roundMoney(projection.currentBalance),
                projectedOwnerBalance = FinancialCalculator.roundMoney(projection.ownerBalance),
                projectedOperatingDeficit = FinancialCalculator.roundMoney(projection.operatingDeficit),
                newDeficitAmount = FinancialCalculator.roundMoney(projection.newDeficitAmount)
            )
        }
    }

    private fun setError(message: String) = _uiState.update { it.copy(errorMessage = message) }

    private fun projectAccount(
        ownerBalanceBefore: BigDecimal,
        operatingDeficitBefore: BigDecimal,
        result: BigDecimal
    ): AccountProjection {
        val currentBefore = ownerBalanceBefore.subtract(operatingDeficitBefore)
        val newBalance = currentBefore.add(result)
        val ownerBalance = if (newBalance >= BigDecimal.ZERO) newBalance else BigDecimal.ZERO
        val operatingDeficit = if (newBalance < BigDecimal.ZERO) newBalance.abs() else BigDecimal.ZERO
        return AccountProjection(
            ownerBalance = ownerBalance,
            operatingDeficit = operatingDeficit,
            currentBalance = newBalance,
            newDeficitAmount = operatingDeficit
        )
    }

    private fun String.toAmountOrZero(): BigDecimal = toBigDecimalOrNull()?.takeIf { it >= BigDecimal.ZERO } ?: BigDecimal.ZERO

    private fun format(date: Date): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(date)
}

private data class AccountProjection(
    val ownerBalance: BigDecimal,
    val operatingDeficit: BigDecimal,
    val currentBalance: BigDecimal,
    val newDeficitAmount: BigDecimal
)
