package com.example.btmcontabilidad.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.btmcontabilidad.domain.calculator.FinancialCalculator
import com.example.btmcontabilidad.domain.model.DeliveryFundingSource
import com.example.btmcontabilidad.ui.components.ReceiptDialog
import com.example.btmcontabilidad.ui.components.receiptFor
import com.example.btmcontabilidad.ui.theme.PrimaryBlue
import com.example.btmcontabilidad.ui.theme.StatusAlertContent
import com.example.btmcontabilidad.ui.viewmodel.MoneyDeliveryUiState
import com.example.btmcontabilidad.ui.viewmodel.RegisterMoneyDeliveryViewModel
import java.math.BigDecimal

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegisterMoneyDeliveryScreen(
    branchId: String,
    suggestedAmount: BigDecimal = BigDecimal.ZERO,
    manualResultId: Long? = null,
    weeklySettlementId: Long? = null,
    viewModel: RegisterMoneyDeliveryViewModel = viewModel(),
    onNavigateBack: () -> Unit = {},
    onSwitchToCollection: (String) -> Unit = {},
    onSaved: (String) -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val focusManager = LocalFocusManager.current

    BackHandler(enabled = state.isSubmitting) { focusManager.clearFocus() }

    LaunchedEffect(branchId, suggestedAmount, manualResultId, weeklySettlementId) {
        viewModel.initialize(branchId, suggestedAmount, manualResultId, weeklySettlementId)
    }

    LaunchedEffect(state.errorMessage) {
        state.errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessages()
        }
    }

    if (state.deliverySaved && state.savedDelivery != null && state.selectedBranch != null) {
        val branch = state.selectedBranch!!
        val saved = state.savedDelivery!!
        val cashBoxName = if (state.isAdmin) state.selectedCashBox?.name else "Efectivo en ruta"

        ReceiptDialog(
            receipt = saved.receiptFor(branch, cashBoxName),
            onDismiss = {
                val targetBranchId = state.branchId
                viewModel.clearSavedDelivery()
                onSaved(targetBranchId)
            }
        )
    }

    var expandedDropdown by remember { mutableStateOf(false) }
    val canChangeBranch = state.canChangeBranch

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Cobrar / Llevar Dinero", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack, enabled = !state.isSubmitting) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Atrás")
                    }
                }
            )
        }
    ) { padding ->
        if (state.isLoadingBranches) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .imePadding()
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(top = 8.dp, bottom = 80.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Selector superior: [ Cobrar Dinero ] | [ Llevar Dinero ]
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { onSwitchToCollection(state.branchId) },
                            enabled = !state.isSubmitting,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        ) {
                            Text(
                                text = "Cobrar Dinero",
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Button(
                            onClick = {},
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PrimaryBlue,
                                contentColor = Color.White
                            )
                        ) {
                            Text(
                                text = "Llevar Dinero",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Branch Selector Dropdown
                item {
                    ExposedDropdownMenuBox(
                        expanded = expandedDropdown,
                        onExpandedChange = { expandedDropdown = canChangeBranch && it }
                    ) {
                        OutlinedTextField(
                            value = state.selectedBranch?.let { "${it.code} — ${it.name}${if (!it.operatorName.isNullOrBlank()) " (${it.operatorName})" else ""}" } ?: "Seleccionar Banca",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Banca receptora") },
                            trailingIcon = { if (canChangeBranch) ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedDropdown) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = canChangeBranch),
                            shape = RoundedCornerShape(12.dp)
                        )

                        ExposedDropdownMenu(
                            expanded = expandedDropdown,
                            onDismissRequest = { expandedDropdown = false }
                        ) {
                            state.availableBranches.forEach { branch ->
                                DropdownMenuItem(
                                    text = { Text("${branch.code} — ${branch.name}${if (!branch.operatorName.isNullOrBlank()) " (${branch.operatorName})" else ""}") },
                                    onClick = {
                                        viewModel.selectBranch(branch.id)
                                        expandedDropdown = false
                                    }
                                )
                            }
                        }
                    }
                }

                if (state.isAdmin) {
                    item {
                        DeliveryFundingSelector(
                            state = state,
                            onSelect = viewModel::selectFundingSource,
                            onSelectCashBox = viewModel::selectCashBox
                        )
                    }
                }

                item {
                    val amountError = when {
                        state.insufficientCash -> "Saldo insuficiente en la caja seleccionada."
                        state.amountInput.isNotBlank() && state.amountValue == null -> "Escriba el monto sin separador de miles y con hasta dos decimales."
                        state.amountValue?.signum() == 0 -> "El monto debe ser mayor que cero."
                        else -> null
                    }
                    OutlinedTextField(
                        value = state.amountInput,
                        onValueChange = viewModel::updateAmount,
                        label = { Text("Monto a entregar (${FinancialCalculator.currencySymbol()})") },
                        enabled = !state.isSubmitting,
                        isError = amountError != null,
                        supportingText = amountError?.let { message -> { Text(message) } },
                        placeholder = { Text("0.00") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Next
                        ),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        leadingIcon = { Icon(Icons.Default.AttachMoney, contentDescription = null) }
                    )
                }

                if (state.selectedBranch != null) {
                    item { DeliveryBalanceSummary(state) }
                }

                item {
                    OutlinedTextField(
                        value = state.reasonInput,
                        enabled = !state.isSubmitting,
                        onValueChange = viewModel::updateReason,
                        label = { Text("Motivo de entrega") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        shape = RoundedCornerShape(12.dp)
                    )
                }

                item {
                    OutlinedTextField(
                        value = state.businessDate,
                        enabled = !state.isSubmitting,
                        onValueChange = viewModel::updateDate,
                        label = { Text("Fecha (AAAA-MM-DD)") },
                        singleLine = true,
                        isError = !state.validBusinessDate,
                        supportingText = if (!state.validBusinessDate) {
                            { Text("Escriba una fecha válida en formato AAAA-MM-DD.") }
                        } else null,
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Text,
                            imeAction = ImeAction.Next
                        ),
                        shape = RoundedCornerShape(12.dp)
                    )
                }

                item {
                    OutlinedTextField(
                        value = state.notesInput,
                        enabled = !state.isSubmitting,
                        onValueChange = viewModel::updateNotes,
                        label = { Text("Observaciones (opcional)") },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 3,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                        shape = RoundedCornerShape(12.dp)
                    )
                }

                item {
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = {
                            focusManager.clearFocus()
                            viewModel.submit()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp),
                        shape = RoundedCornerShape(12.dp),
                        enabled = state.canSubmit,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PrimaryBlue
                        )
                    ) {
                        if (state.isSubmitting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(
                                text = when {
                                    !state.isAdmin -> "Confirmar entrega en ruta"
                                    state.usesOtherFunds -> "Confirmar con Otros Fondos"
                                    else -> "Confirmar desde Caja Chica"
                                },
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DeliveryFundingSelector(
    state: MoneyDeliveryUiState,
    onSelect: (DeliveryFundingSource) -> Unit,
    onSelectCashBox: (Long) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Origen del dinero", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            DeliveryFundingSource.entries.forEachIndexed { index, source ->
                SegmentedButton(
                    selected = source == state.fundingSource,
                    onClick = { onSelect(source) },
                    enabled = !state.isSubmitting,
                    shape = SegmentedButtonDefaults.itemShape(index, DeliveryFundingSource.entries.size),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = PrimaryBlue,
                        activeContentColor = Color.White
                    ),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(source.label)
                }
            }
        }
        val selected = state.selectedCashBox
        when {
            state.usesOtherFunds -> Text(
                "El saldo de la banca aumenta sin descontar de Caja Chica.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            selected == null -> Text(
                "No hay una caja disponible. Vuelva a abrir la pantalla para cargar las cajas.",
                style = MaterialTheme.typography.bodyMedium,
                color = StatusAlertContent
            )
            state.cashBoxes.size == 1 -> Text(
                "${selected.name} · Disponible: ${FinancialCalculator.formatCurrency(selected.balance)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            else -> {
                var expanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = it && !state.isSubmitting }
                ) {
                    OutlinedTextField(
                        value = "${selected.name} · ${FinancialCalculator.formatCurrency(selected.balance)}",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Caja de origen") },
                        leadingIcon = { Icon(Icons.Default.AccountBalanceWallet, contentDescription = null) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = !state.isSubmitting),
                        shape = RoundedCornerShape(12.dp)
                    )
                    ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        state.cashBoxes.forEach { box ->
                            DropdownMenuItem(
                                text = { Text("${box.name} · ${FinancialCalculator.formatCurrency(box.balance)}") },
                                onClick = {
                                    onSelectCashBox(box.id)
                                    expanded = false
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun DeliveryBalanceSummary(state: MoneyDeliveryUiState) {
    val branch = state.selectedBranch ?: return
    val amount = state.amountValue ?: BigDecimal.ZERO
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Saldo actual de la banca: ${FinancialCalculator.formatCurrency(branch.currentBalance)}")
            if (branch.operatingDeficit > BigDecimal.ZERO) {
                Text("Déficit pendiente: ${FinancialCalculator.formatCurrency(branch.operatingDeficit)}", color = StatusAlertContent)
            }
            if (amount > BigDecimal.ZERO) {
                Text(
                    "Entrega: + ${FinancialCalculator.formatCurrency(amount)}",
                    style = MaterialTheme.typography.bodyMedium
                )
                HorizontalDivider(Modifier.padding(vertical = 4.dp))
                Text("Saldo después de la entrega", style = MaterialTheme.typography.bodyMedium)
                Text(
                    FinancialCalculator.formatCurrency(state.projectedBalance),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (state.projectedBalance.signum() < 0) StatusAlertContent else PrimaryBlue
                )
            }
        }
    }
}
