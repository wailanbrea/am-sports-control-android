package com.example.btmcontabilidad.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.btmcontabilidad.data.repository.MoneyDeliveryEntry
import com.example.btmcontabilidad.data.repository.RepositoryContainer
import com.example.btmcontabilidad.domain.model.Branch
import com.example.btmcontabilidad.domain.model.BranchStatus
import com.example.btmcontabilidad.domain.model.CashBoxEntity
import com.example.btmcontabilidad.domain.model.DeliveryFundingSource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.util.Date
import java.util.Locale
import java.util.UUID

private val deliveryAmountPattern = Regex("""\d{1,16}(?:[.,]\d{1,2})?""")

private fun defaultDeliveryReason(branch: Branch?, isAdmin: Boolean): String = when {
    (branch?.operatingDeficit ?: BigDecimal.ZERO).signum() > 0 -> "Entrega de efectivo por pérdida pendiente"
    !isAdmin -> "Dinero llevado en la semana (Pago de premios)"
    else -> "Dinero llevado a la banca"
}

enum class MoneyDeliveryMode {
    WEEKLY_DELIVERY,
    LIQUIDATE_DEFICIT
}

data class MoneyDeliveryUiState(
    val isAdmin: Boolean = false,
    val branchId: String = "",
    val selectedBranch: Branch? = null,
    val availableBranches: List<Branch> = emptyList(),
    val isLoadingBranches: Boolean = false,
    val cashBoxes: List<CashBoxEntity> = emptyList(),
    val selectedCashBoxId: Long? = null,
    val fundingSource: DeliveryFundingSource = DeliveryFundingSource.CASH_BOX,
    val manualResultId: Long? = null,
    val weeklySettlementId: Long? = null,
    val deliveryMode: MoneyDeliveryMode = MoneyDeliveryMode.WEEKLY_DELIVERY,
    val suggestedAmount: BigDecimal = BigDecimal.ZERO,
    val amountInput: String = "",
    val reasonInput: String = "Dinero llevado a la banca",
    val businessDate: String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()),
    val notesInput: String = "",
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
    val deliverySaved: Boolean = false,
    val savedDelivery: MoneyDeliveryEntry? = null,
    val idempotencyKey: String = UUID.randomUUID().toString()
) {
    val amountValue: BigDecimal?
        get() = amountInput.trim().takeIf { it.matches(deliveryAmountPattern) }?.replace(',', '.')?.toBigDecimalOrNull()

    val usesOtherFunds: Boolean
        get() = fundingSource == DeliveryFundingSource.OTHER_FUNDS

    val canChangeBranch: Boolean
        get() = !isSubmitting && !deliverySaved && manualResultId == null && weeklySettlementId == null

    val validBusinessDate: Boolean
        get() = businessDate.length == 10 && runCatching { LocalDate.parse(businessDate) }.isSuccess

    val selectedCashBox: CashBoxEntity?
        get() = if (usesOtherFunds) null else cashBoxes.find { it.id == selectedCashBoxId }

    val projectedBalance: BigDecimal
        get() = (selectedBranch?.currentBalance ?: BigDecimal.ZERO) + (amountValue ?: BigDecimal.ZERO)

    val insufficientCash: Boolean
        get() = selectedCashBox?.let { (amountValue ?: BigDecimal.ZERO) > it.balance } == true

    val canSubmit: Boolean
        get() = selectedBranch != null && !isSubmitting && !deliverySaved && !insufficientCash && validBusinessDate &&
            (amountValue ?: BigDecimal.ZERO) > BigDecimal.ZERO &&
            (if (usesOtherFunds) isAdmin else !isAdmin || selectedCashBox != null)
}

class RegisterMoneyDeliveryViewModel(
    private val repositoryContainer: RepositoryContainer = RepositoryContainer.Instance
) : ViewModel() {
    private val _uiState = MutableStateFlow(MoneyDeliveryUiState())
    val uiState: StateFlow<MoneyDeliveryUiState> = _uiState.asStateFlow()

    private fun formatAmountForInput(amount: BigDecimal): String {
        if (amount <= BigDecimal.ZERO) return ""
        val rounded = amount.setScale(2, RoundingMode.HALF_UP)
        return if (rounded.remainder(BigDecimal.ONE).compareTo(BigDecimal.ZERO) == 0) {
            rounded.setScale(0).toPlainString()
        } else {
            rounded.stripTrailingZeros().toPlainString()
        }
    }

    fun initialize(
        branchId: String,
        suggestedAmount: BigDecimal,
        manualResultId: Long? = null,
        weeklySettlementId: Long? = null
    ) {
        if (_uiState.value.isSubmitting || _uiState.value.deliverySaved) return
        _uiState.value = MoneyDeliveryUiState(isLoadingBranches = true)
        viewModelScope.launch {
            try {
                val branches = try {
                    repositoryContainer.branchRepository.fetchBranches()
                } catch (_: Exception) {
                    repositoryContainer.branchRepository.getBranches().firstOrNull() ?: emptyList()
                }
                val activeBranches = branches.filter { it.status == BranchStatus.ACTIVE }

                val isAdmin = repositoryContainer.isAdmin
                val boxes = if (isAdmin) repositoryContainer.cashBoxRepository.getCashBoxes() else emptyList()
                val defaultBox = boxes.firstOrNull { it.isDefault } ?: boxes.firstOrNull()

                val defaultBranch = if (branchId.isNotBlank()) {
                    activeBranches.find { it.id == branchId } ?: activeBranches.find { it.code.equals(branchId, ignoreCase = true) }
                } else {
                    activeBranches.firstOrNull()
                }

                val effectiveSuggested = when {
                    suggestedAmount > BigDecimal.ZERO -> suggestedAmount
                    defaultBranch != null && defaultBranch.operatingDeficit > BigDecimal.ZERO -> defaultBranch.operatingDeficit
                    else -> BigDecimal.ZERO
                }

                _uiState.update { state ->
                    state.copy(
                        isAdmin = isAdmin,
                        branchId = defaultBranch?.id.orEmpty(),
                        selectedBranch = defaultBranch,
                        availableBranches = activeBranches,
                        isLoadingBranches = false,
                        errorMessage = if (defaultBranch == null) "Seleccione una banca activa." else null,
                        cashBoxes = boxes,
                        selectedCashBoxId = defaultBox?.id,
                        manualResultId = manualResultId,
                        weeklySettlementId = weeklySettlementId,
                        deliveryMode = MoneyDeliveryMode.WEEKLY_DELIVERY,
                        suggestedAmount = effectiveSuggested,
                        amountInput = if (effectiveSuggested > BigDecimal.ZERO) formatAmountForInput(effectiveSuggested) else "",
                        reasonInput = defaultDeliveryReason(defaultBranch, isAdmin)
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoadingBranches = false,
                        errorMessage = e.message ?: "Error al cargar datos"
                    )
                }
            }
        }
    }

    fun selectBranch(branchId: String) {
        val state = _uiState.value
        if (!state.canChangeBranch) return
        val branch = state.availableBranches.find { it.id == branchId } ?: return
        if (branch.id == state.branchId) return
        _uiState.update {
            it.copy(
                branchId = branch.id,
                selectedBranch = branch,
                suggestedAmount = branch.operatingDeficit,
                amountInput = if (it.amountInput == formatAmountForInput(it.suggestedAmount)) {
                    formatAmountForInput(branch.operatingDeficit)
                } else it.amountInput,
                reasonInput = if (it.reasonInput == defaultDeliveryReason(it.selectedBranch, it.isAdmin)) {
                    defaultDeliveryReason(branch, it.isAdmin)
                } else it.reasonInput,
                errorMessage = null
            )
        }
    }

    fun setDeliveryMode(mode: MoneyDeliveryMode) {
        _uiState.update { it.copy(deliveryMode = mode) }
    }

    fun selectCashBox(boxId: Long) {
        _uiState.update { state ->
            if (state.isSubmitting || state.deliverySaved || !state.isAdmin || state.usesOtherFunds || state.cashBoxes.none { it.id == boxId }) state
            else state.copy(selectedCashBoxId = boxId, errorMessage = null)
        }
    }

    fun selectFundingSource(source: DeliveryFundingSource) {
        _uiState.update { state ->
            if (!state.isAdmin || state.isSubmitting || state.deliverySaved) state
            else state.copy(fundingSource = source, errorMessage = null)
        }
    }

    fun updateAmount(input: String) {
        _uiState.update { it.copy(amountInput = input, errorMessage = null) }
    }

    fun updateReason(reason: String) {
        _uiState.update { it.copy(reasonInput = reason) }
    }

    fun updateDate(date: String) {
        _uiState.update { it.copy(businessDate = date) }
    }

    fun updateNotes(notes: String) {
        _uiState.update { it.copy(notesInput = notes) }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun submit() {
        val state = _uiState.value
        if (!state.canSubmit) return
        val amount = state.amountValue ?: return
        val finalReason = state.reasonInput.trim().ifBlank { "Dinero llevado a la banca" }
        if (!_uiState.compareAndSet(state, state.copy(isSubmitting = true, errorMessage = null))) return

        viewModelScope.launch {
            runCatching {
                repositoryContainer.moneyDeliveryRepository.addDelivery(
                    branchId = state.branchId,
                    amount = amount,
                    suggestedAmount = state.suggestedAmount,
                    manualResultId = state.manualResultId,
                    weeklySettlementId = state.weeklySettlementId,
                    businessDate = state.businessDate,
                    reason = finalReason,
                    notes = state.notesInput.trim().ifBlank { null },
                    cashBoxId = state.selectedCashBox?.id,
                    fundingSource = state.fundingSource,
                    idempotencyKey = state.idempotencyKey
                )
            }.onSuccess { entry ->
                repositoryContainer.clearCaches()
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        savedDelivery = entry,
                        deliverySaved = true
                    )
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        errorMessage = error.localizedMessage ?: "Error al registrar dinero llevado"
                    )
                }
            }
        }
    }

    fun clearSavedDelivery() {
        _uiState.update { it.copy(deliverySaved = false, savedDelivery = null) }
    }
}
