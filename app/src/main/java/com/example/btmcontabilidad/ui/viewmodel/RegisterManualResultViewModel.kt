package com.example.btmcontabilidad.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.btmcontabilidad.data.repository.ManualResultEntry
import com.example.btmcontabilidad.data.repository.RepositoryContainer
import com.example.btmcontabilidad.domain.calculator.FinancialCalculator
import com.example.btmcontabilidad.domain.model.Branch
import com.example.btmcontabilidad.domain.model.CashBoxEntity
import com.example.btmcontabilidad.domain.model.CashMovement
import com.example.btmcontabilidad.domain.model.CashMovementType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.SimpleDateFormat
import java.time.DayOfWeek
import java.time.LocalDate
import java.util.Date
import java.util.Locale

enum class ManualResultType {
    PROFIT,
    LOSS,
    SETTLE_ZERO
}

data class ManualResultUiState(
    val branchId: String = "",
    val branchName: String = "",
    val previousBalance: BigDecimal = BigDecimal.ZERO,
    val resultType: ManualResultType = ManualResultType.PROFIT,
    val amountInput: String = "",
    val commissionRateInput: String = "",
    val payCommissionFromCashBox: Boolean = false,
    val cashBoxes: List<CashBoxEntity> = emptyList(),
    val selectedCashBoxId: Long? = null,
    val businessDate: String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()),
    val notesInput: String = "",
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
    val resultSaved: Boolean = false,
    val savedResult: ManualResultEntry? = null,
    val showLossPrompt: Boolean = false,
    val branches: List<Branch> = emptyList(),
    val isLoadingBranches: Boolean = false,
    val selectedBranch: Branch? = null,
    val loanAbonoInput: String = ""
) {
    val selectedCashBox: CashBoxEntity?
        get() = cashBoxes.find { it.id == selectedCashBoxId }
    val rawAmountValue: BigDecimal?
        get() = amountInput.trim()
            .replace(",", ".")
            .replace("+", "")
            .replace("-", "")
            .toBigDecimalOrNull()

    val loanAbonoValue: BigDecimal?
        get() = loanAbonoInput.trim().replace(",", ".").toBigDecimalOrNull()

    val weeklyAdvanceDelivered: BigDecimal
        get() = selectedBranch?.operatingDeficit
            ?: if (previousBalance < BigDecimal.ZERO) previousBalance.abs() else BigDecimal.ZERO

    val isLossCoveredByWeeklyAdvance: Boolean
        get() {
            if (resultType != ManualResultType.LOSS) return false
            val raw = rawAmountValue ?: return false
            val advance = weeklyAdvanceDelivered
            return advance > BigDecimal.ZERO && advance >= raw
        }

    val surplusToCollectFromLoss: BigDecimal
        get() {
            if (resultType != ManualResultType.LOSS) return BigDecimal.ZERO
            val raw = rawAmountValue ?: return BigDecimal.ZERO
            val advance = weeklyAdvanceDelivered
            return if (advance > BigDecimal.ZERO && advance > raw) {
                advance - raw
            } else {
                BigDecimal.ZERO
            }
        }

    val netLossCashToDeliver: BigDecimal
        get() {
            if (resultType != ManualResultType.LOSS) return BigDecimal.ZERO
            val raw = rawAmountValue ?: return BigDecimal.ZERO
            val advance = weeklyAdvanceDelivered
            val uncoveredLoss = (raw - advance).coerceAtLeast(BigDecimal.ZERO)
            val abono = (loanAbonoValue ?: BigDecimal.ZERO).coerceAtLeast(BigDecimal.ZERO)
            return (uncoveredLoss - abono).coerceAtLeast(BigDecimal.ZERO)
        }

    val projectedLoanBalanceAfterLoss: BigDecimal
        get() {
            val prev = previousBalance.coerceAtLeast(BigDecimal.ZERO)
            val abono = (loanAbonoValue ?: BigDecimal.ZERO).coerceAtLeast(BigDecimal.ZERO)
            return (prev - abono).coerceAtLeast(BigDecimal.ZERO)
        }

    val commissionRateValue: BigDecimal?
        get() = commissionRateInput.trim()
            .replace(",", ".")
            .replace("%", "")
            .toBigDecimalOrNull()

    val commissionAmount: BigDecimal
        get() {
            if (resultType != ManualResultType.PROFIT) return BigDecimal.ZERO
            val raw = rawAmountValue ?: return BigDecimal.ZERO
            val rate = commissionRateValue ?: return BigDecimal.ZERO
            return FinancialCalculator.calculateCommission(raw, rate)
        }

    val netProfitAmount: BigDecimal
        get() {
            val raw = rawAmountValue ?: return BigDecimal.ZERO
            return (raw - commissionAmount).coerceAtLeast(BigDecimal.ZERO)
        }

    val effectiveAmountValue: BigDecimal?
        get() {
            val raw = rawAmountValue ?: return null
            return if (resultType == ManualResultType.LOSS) {
                -raw.abs()
            } else {
                if (payCommissionFromCashBox) raw.abs() else netProfitAmount
            }
        }

    val amountValue: BigDecimal?
        get() = effectiveAmountValue

    val isNegative: Boolean
        get() = (amountValue ?: BigDecimal.ZERO) < BigDecimal.ZERO

    val isPositive: Boolean
        get() = (amountValue ?: BigDecimal.ZERO) > BigDecimal.ZERO

    val projectedBalance: BigDecimal
        get() = when (resultType) {
            ManualResultType.SETTLE_ZERO -> BigDecimal.ZERO
            ManualResultType.PROFIT -> previousBalance + (effectiveAmountValue ?: BigDecimal.ZERO)
            ManualResultType.LOSS -> previousBalance - (rawAmountValue ?: BigDecimal.ZERO).abs()
        }
}

class RegisterManualResultViewModel(
    private val repositoryContainer: RepositoryContainer = RepositoryContainer.Instance
) : ViewModel() {
    private val _uiState = MutableStateFlow(ManualResultUiState())
    val uiState: StateFlow<ManualResultUiState> = _uiState.asStateFlow()

    private fun isMonday(): Boolean {
        val date = runCatching { LocalDate.parse(_uiState.value.businessDate) }.getOrNull() ?: LocalDate.now()
        return date.dayOfWeek == DayOfWeek.MONDAY
    }

    private fun formatAmountForInput(amount: BigDecimal): String {
        val rounded = amount.setScale(2, RoundingMode.HALF_UP)
        return if (rounded.remainder(BigDecimal.ONE).compareTo(BigDecimal.ZERO) == 0) {
            rounded.setScale(0).toPlainString()
        } else {
            rounded.stripTrailingZeros().toPlainString()
        }
    }

    private fun getMondaySuggestedAmount(branch: Branch, type: ManualResultType): String {
        return when (type) {
            ManualResultType.SETTLE_ZERO -> {
                val loss = when {
                    branch.operatingDeficit > BigDecimal.ZERO -> branch.operatingDeficit
                    branch.currentBalance < BigDecimal.ZERO -> branch.currentBalance.abs()
                    else -> BigDecimal.ZERO
                }
                if (loss > BigDecimal.ZERO) formatAmountForInput(loss) else ""
            }
            ManualResultType.PROFIT, ManualResultType.LOSS -> ""
        }
    }

    fun selectCashBox(boxId: Long) {
        _uiState.update { it.copy(selectedCashBoxId = boxId) }
    }

    fun initialize(
        branchId: String,
        previousBalance: BigDecimal,
        initialType: ManualResultType = ManualResultType.PROFIT
    ) {
        val autoAmount = if (initialType == ManualResultType.SETTLE_ZERO && previousBalance < BigDecimal.ZERO) {
            formatAmountForInput(previousBalance.abs())
        } else ""

        if (_uiState.value.branchId == branchId && _uiState.value.branchId.isNotBlank()) {
            _uiState.update { current ->
                current.copy(
                    resultType = initialType,
                    amountInput = if (initialType == ManualResultType.SETTLE_ZERO && autoAmount.isNotBlank()) autoAmount else current.amountInput,
                    errorMessage = null
                )
            }
            return
        }

        _uiState.value = ManualResultUiState(
            branchId = branchId,
            previousBalance = previousBalance,
            resultType = initialType,
            amountInput = autoAmount
        )

        loadBranches(branchId, initialType)
    }

    fun loadBranches(selectedBranchId: String? = null, requestedType: ManualResultType = _uiState.value.resultType) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingBranches = true) }
            runCatching {
                val list = try {
                    repositoryContainer.branchRepository.fetchBranches()
                } catch (_: Exception) {
                    repositoryContainer.branchRepository.getBranches().first()
                }
                val boxes = runCatching { repositoryContainer.cashBoxRepository.getCashBoxes() }.getOrDefault(emptyList())
                Pair(list, boxes)
            }.onSuccess { (branchList, boxes) ->
                val branch = branchList.firstOrNull { it.id == selectedBranchId } ?: branchList.firstOrNull()
                val defaultBox = boxes.firstOrNull { it.isDefault } ?: boxes.firstOrNull()
                val currentType = requestedType
                val autoAmount = if (currentType == ManualResultType.SETTLE_ZERO && branch != null) {
                    getMondaySuggestedAmount(branch, ManualResultType.SETTLE_ZERO)
                } else if (isMonday() && branch != null) {
                    getMondaySuggestedAmount(branch, currentType)
                } else {
                    _uiState.value.amountInput
                }

                _uiState.update { current ->
                    current.copy(
                        branches = branchList,
                        cashBoxes = boxes,
                        selectedCashBoxId = current.selectedCashBoxId ?: defaultBox?.id,
                        isLoadingBranches = false,
                        selectedBranch = branch,
                        branchId = branch?.id ?: current.branchId,
                        branchName = branch?.name ?: current.branchName,
                        previousBalance = branch?.currentBalance ?: current.previousBalance,
                        resultType = currentType,
                        amountInput = if (current.amountInput.isBlank() || currentType == ManualResultType.SETTLE_ZERO) autoAmount else current.amountInput,
                        commissionRateInput = if (current.commissionRateInput.isBlank() && branch != null && branch.commissionRate > BigDecimal.ZERO) {
                            branch.commissionRate.stripTrailingZeros().toPlainString()
                        } else current.commissionRateInput
                    )
                }
            }.onFailure {
                _uiState.update { it.copy(isLoadingBranches = false) }
            }
        }
    }

    fun selectBranch(branch: Branch) {
        val currentType = _uiState.value.resultType
        val autoAmount = if (currentType == ManualResultType.SETTLE_ZERO || isMonday()) getMondaySuggestedAmount(branch, currentType) else ""

        _uiState.update { current ->
            current.copy(
                selectedBranch = branch,
                branchId = branch.id,
                branchName = branch.name,
                previousBalance = branch.currentBalance,
                resultType = currentType,
                amountInput = if (autoAmount.isNotBlank() || currentType == ManualResultType.SETTLE_ZERO) autoAmount else current.amountInput,
                commissionRateInput = if (branch.commissionRate > BigDecimal.ZERO) {
                    branch.commissionRate.stripTrailingZeros().toPlainString()
                } else current.commissionRateInput,
                errorMessage = null
            )
        }
    }

    fun setResultType(type: ManualResultType) {
        val branch = _uiState.value.selectedBranch
        val suggestedAmount = if (type == ManualResultType.SETTLE_ZERO && branch != null) {
            getMondaySuggestedAmount(branch, ManualResultType.SETTLE_ZERO)
        } else if (isMonday() && branch != null) {
            getMondaySuggestedAmount(branch, type)
        } else ""
        _uiState.update { current ->
            current.copy(
                resultType = type,
                amountInput = if (type == ManualResultType.SETTLE_ZERO || suggestedAmount.isNotBlank()) suggestedAmount else "",
                errorMessage = null
            )
        }
    }

    fun updateAmount(input: String) {
        var sanitized = input
        var detectedType = _uiState.value.resultType
        if (sanitized.contains("-")) {
            detectedType = ManualResultType.LOSS
            sanitized = sanitized.replace("-", "")
        } else if (sanitized.contains("+")) {
            detectedType = ManualResultType.PROFIT
            sanitized = sanitized.replace("+", "")
        }
        _uiState.update {
            it.copy(
                amountInput = sanitized,
                resultType = detectedType,
                errorMessage = null
            )
        }
    }

    fun updateCommissionRate(rate: String) {
        val sanitized = rate.trim().replace("%", "")
        _uiState.update { it.copy(commissionRateInput = sanitized) }
    }

    fun updateLoanAbono(input: String) {
        _uiState.update { it.copy(loanAbonoInput = input) }
    }

    fun updatePayCommissionFromCashBox(pay: Boolean) {
        _uiState.update { it.copy(payCommissionFromCashBox = pay) }
    }

    fun updateDate(date: String) {
        _uiState.update { current ->
            val updated = current.copy(businessDate = date)
            val parsedDate = runCatching { LocalDate.parse(date) }.getOrNull()
            if (parsedDate != null && parsedDate.dayOfWeek == DayOfWeek.MONDAY && current.selectedBranch != null && current.amountInput.isBlank()) {
                val suggested = getMondaySuggestedAmount(current.selectedBranch, current.resultType)
                if (suggested.isNotBlank()) {
                    updated.copy(amountInput = suggested)
                } else {
                    updated
                }
            } else {
                updated
            }
        }
    }

    fun updateNotes(notes: String) {
        _uiState.update { it.copy(notesInput = notes) }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun submit() {
        val state = _uiState.value
        if (state.branchId.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Seleccione una banca") }
            return
        }

        val rawAmount = state.rawAmountValue ?: run {
            _uiState.update { it.copy(errorMessage = "Ingrese un monto válido") }
            return
        }

        if (state.resultType == ManualResultType.SETTLE_ZERO) {
            viewModelScope.launch {
                _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }
                runCatching {
                    repositoryContainer.moneyDeliveryRepository.addDelivery(
                        branchId = state.branchId,
                        amount = rawAmount.abs(),
                        suggestedAmount = state.selectedBranch?.operatingDeficit ?: rawAmount.abs(),
                        manualResultId = null,
                        weeklySettlementId = null,
                        businessDate = state.businessDate,
                        reason = "Liquidar pérdida operativa (Cuadre en cero)",
                        notes = state.notesInput.trim().ifBlank { "Liquidación del cuadre en $0.00" },
                        cashBoxId = state.selectedCashBoxId
                    )
                }.onSuccess {
                    repositoryContainer.clearCaches()
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            resultSaved = true,
                            showLossPrompt = false
                        )
                    }
                }.onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            errorMessage = error.localizedMessage ?: "Error al saldar pérdida en cero"
                        )
                    }
                }
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }
            runCatching {
                if (state.resultType == ManualResultType.PROFIT) {
                    val commissionRate = state.commissionRateValue ?: BigDecimal.ZERO
                    val commissionAmount = state.commissionAmount
                    val netAmount = state.netProfitAmount
                    val branchName = state.selectedBranch?.name ?: state.branchName.ifBlank { "Banca #${state.branchId}" }

                    // Si se seleccionó pagar comisión desde caja chica:
                    if (state.payCommissionFromCashBox && commissionAmount > BigDecimal.ZERO) {
                        val movement = CashMovement(
                            id = "",
                            type = CashMovementType.EXPENSE,
                            amount = commissionAmount,
                            businessDate = state.businessDate,
                            reason = "Comisión por ganancia - $branchName",
                            branchId = state.branchId,
                            reference = "Comisión ${commissionRate.stripTrailingZeros().toPlainString()}%",
                            notes = "Pago de comisión por ganancia de ${FinancialCalculator.formatCurrency(rawAmount)}"
                        )
                        repositoryContainer.cashBoxRepository.addExpense(movement)
                    }

                    // Monto a registrar a favor de la banca:
                    val amountToRegister = if (state.payCommissionFromCashBox) rawAmount else netAmount
                    val noteDetail = buildString {
                        append("Ganancia: ${FinancialCalculator.formatCurrency(rawAmount)}")
                        if (commissionAmount > BigDecimal.ZERO) {
                            append(" | Com. (${commissionRate.stripTrailingZeros().toPlainString()}%): ${FinancialCalculator.formatCurrency(commissionAmount)}")
                            if (state.payCommissionFromCashBox) {
                                append(" [Pagada de Caja Chica]")
                            } else {
                                append(" [Retenida por banca] | Neto: ${FinancialCalculator.formatCurrency(netAmount)}")
                            }
                        }
                        if (state.notesInput.isNotBlank()) {
                            append(" | ${state.notesInput.trim()}")
                        }
                    }

                    repositoryContainer.manualResultRepository.addResult(
                        branchId = state.branchId,
                        amount = amountToRegister,
                        businessDate = state.businessDate,
                        notes = noteDetail
                    )
                } else {
                    // LOSS (Pérdida): asiento contable puro (balance = balance - pérdida).
                    // Nunca descuenta de Caja Chica automáticamente.
                    val lossAmount = -rawAmount.abs()
                    val noteDetail = buildString {
                        append("Pérdida: ${FinancialCalculator.formatCurrency(rawAmount)}")
                        if (state.notesInput.isNotBlank()) {
                            append(" | ${state.notesInput.trim()}")
                        }
                    }

                    repositoryContainer.manualResultRepository.addResult(
                        branchId = state.branchId,
                        amount = lossAmount,
                        businessDate = state.businessDate,
                        notes = noteDetail,
                        loanAbono = null,
                        cashBoxId = null
                    )
                }
            }.onSuccess { entry ->
                repositoryContainer.clearCaches()
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        savedResult = entry,
                        resultSaved = true,
                        showLossPrompt = false
                    )
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        errorMessage = error.localizedMessage ?: "Error al registrar resultado"
                    )
                }
            }
        }
    }
}
