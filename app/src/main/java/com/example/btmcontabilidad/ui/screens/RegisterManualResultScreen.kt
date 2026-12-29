package com.example.btmcontabilidad.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Percent
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.btmcontabilidad.domain.calculator.FinancialCalculator
import com.example.btmcontabilidad.ui.theme.DeepNavy
import com.example.btmcontabilidad.ui.theme.PrimaryBlue
import com.example.btmcontabilidad.ui.theme.StatusAlertBg
import com.example.btmcontabilidad.ui.theme.StatusAlertContent
import com.example.btmcontabilidad.ui.theme.StatusReadyBg
import com.example.btmcontabilidad.ui.theme.StatusReadyContent
import com.example.btmcontabilidad.ui.viewmodel.ManualResultType
import com.example.btmcontabilidad.ui.viewmodel.RegisterManualResultViewModel
import java.math.BigDecimal

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegisterManualResultScreen(
    branchId: String = "",
    initialBalance: BigDecimal = BigDecimal.ZERO,
    initialType: ManualResultType = ManualResultType.PROFIT,
    viewModel: RegisterManualResultViewModel = viewModel(),
    onNavigateBack: () -> Unit = {},
    onNavigateToMoneyDelivery: (branchId: String, suggestedAmount: String, resultId: Long?) -> Unit = { _, _, _ -> },
    onSaved: () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var branchDropdownExpanded by remember { mutableStateOf(false) }
    var cashBoxDropdownExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(branchId, initialBalance, initialType) {
        viewModel.initialize(branchId, initialBalance, initialType)
    }

    LaunchedEffect(state.errorMessage) {
        state.errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessages()
        }
    }

    LaunchedEffect(state.resultSaved) {
        if (state.resultSaved && !state.showLossPrompt) {
            onSaved()
        }
    }

    val pageTitle = "Cuadre (Lunes)"

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(pageTitle, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Atrás")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = 48.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Selector de Banca (si no fue fijada desde la pantalla anterior o si se desea cambiar)
            item {
                if (branchId.isBlank()) {
                    ExposedDropdownMenuBox(
                        expanded = branchDropdownExpanded,
                        onExpandedChange = { branchDropdownExpanded = !branchDropdownExpanded }
                    ) {
                        OutlinedTextField(
                            value = state.selectedBranch?.let { "${it.code} - ${it.name}" } ?: "",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Seleccionar Banca") },
                            placeholder = { Text("Elija una banca...") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = branchDropdownExpanded) },
                            leadingIcon = { Icon(Icons.Default.Store, contentDescription = null, tint = PrimaryBlue) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                            shape = RoundedCornerShape(12.dp)
                        )
                        ExposedDropdownMenu(
                            expanded = branchDropdownExpanded,
                            onDismissRequest = { branchDropdownExpanded = false }
                        ) {
                            state.branches.forEach { branch ->
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text("${branch.code} - ${branch.name}", fontWeight = FontWeight.Bold)
                                            Text(
                                                "Ruta: ${branch.route} · Balance: ${FinancialCalculator.formatCurrency(branch.currentBalance)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    },
                                    onClick = {
                                        viewModel.selectBranch(branch)
                                        branchDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                } else {
                    // Tarjeta de la Banca seleccionada
                    val currentDeficit = state.selectedBranch?.operatingDeficit ?: BigDecimal.ZERO
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = DeepNavy)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Default.Store, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
                            Column {
                                Text(
                                    text = state.selectedBranch?.let { "${it.code} — ${it.name}" } ?: state.branchName.ifBlank { "Banca #$branchId" },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                if (currentDeficit > BigDecimal.ZERO) {
                                    Text(
                                        text = "Por llevar a banca: -${FinancialCalculator.formatCurrency(currentDeficit)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFFCD34D),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                } else {
                                    Text(
                                        text = "Balance actual (A buscar): ${FinancialCalculator.formatCurrency(state.previousBalance)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.85f),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Selector Tipo de Cuadre (+ Ganancia | - Pérdida | Dejar en $0)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val isProfit = state.resultType == ManualResultType.PROFIT
                    val isLoss = state.resultType == ManualResultType.LOSS
                    val isSettleZero = state.resultType == ManualResultType.SETTLE_ZERO

                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { viewModel.setResultType(ManualResultType.PROFIT) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isProfit) Color(0xFF1B5E20) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "+ Ganancia",
                                fontWeight = FontWeight.Bold,
                                color = if (isProfit) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { viewModel.setResultType(ManualResultType.LOSS) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isLoss) Color(0xFFC62828) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "- Pérdida",
                                fontWeight = FontWeight.Bold,
                                color = if (isLoss) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { viewModel.setResultType(ManualResultType.SETTLE_ZERO) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSettleZero) Color(0xFF2E7D32) else Color(0xFFDCFCE7)
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "Dejar en $0",
                                fontWeight = FontWeight.Bold,
                                color = if (isSettleZero) Color.White else Color(0xFF166534),
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            // Selector de Caja Chica de origen (SOLO para DEJAR EN $0 donde sale efectivo inmediato)
            if (state.resultType == ManualResultType.SETTLE_ZERO && state.cashBoxes.isNotEmpty()) {
                item {
                    ExposedDropdownMenuBox(
                        expanded = cashBoxDropdownExpanded,
                        onExpandedChange = { cashBoxDropdownExpanded = !cashBoxDropdownExpanded }
                    ) {
                        OutlinedTextField(
                            value = state.selectedCashBox?.let { "${it.name} (${FinancialCalculator.formatCurrency(it.balance)})" }
                                ?: "Seleccionar Caja Chica",
                            onValueChange = {},
                            readOnly = true,
                            label = {
                                Text(
                                    if (state.resultType == ManualResultType.LOSS) "Caja Chica para pago de premios"
                                    else "Caja Chica de donde sale el dinero"
                                )
                            },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = cashBoxDropdownExpanded) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                            shape = RoundedCornerShape(12.dp)
                        )
                        ExposedDropdownMenu(
                            expanded = cashBoxDropdownExpanded,
                            onDismissRequest = { cashBoxDropdownExpanded = false }
                        ) {
                            state.cashBoxes.forEach { box ->
                                DropdownMenuItem(
                                    text = {
                                        Text("${box.name} (${FinancialCalculator.formatCurrency(box.balance)})")
                                    },
                                    onClick = {
                                        viewModel.selectCashBox(box.id)
                                        cashBoxDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Campo de Monto
            item {
                OutlinedTextField(
                    value = state.amountInput,
                    onValueChange = viewModel::updateAmount,
                    label = {
                        Text(
                            when (state.resultType) {
                                ManualResultType.LOSS -> "Monto de pérdida del cuadre ($)"
                                ManualResultType.SETTLE_ZERO -> "Monto de pérdida a saldar ($)"
                                ManualResultType.PROFIT -> "Ganancia del lunes ($)"
                            }
                        )
                    },
                    placeholder = {
                        Text(
                            when (state.resultType) {
                                ManualResultType.LOSS -> "Ej: 738.00"
                                ManualResultType.SETTLE_ZERO -> "Ej: 738.00"
                                ManualResultType.PROFIT -> "Ej: 1000.00"
                            }
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    leadingIcon = {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (state.resultType == ManualResultType.LOSS) StatusAlertBg else StatusReadyBg,
                            modifier = Modifier.padding(start = 8.dp)
                        ) {
                            Text(
                                text = if (state.resultType == ManualResultType.LOSS) " - $ " else " + $ ",
                                fontWeight = FontWeight.ExtraBold,
                                color = if (state.resultType == ManualResultType.LOSS) StatusAlertContent else StatusReadyContent,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                )
            }

            // Sección de Comisión (exclusiva cuando es GANANCIA)
            if (state.resultType == ManualResultType.PROFIT) {
                item {
                    OutlinedTextField(
                        value = state.commissionRateInput,
                        onValueChange = viewModel::updateCommissionRate,
                        label = { Text("Comisión de banca (%)") },
                        placeholder = { Text("Ej: 10.00") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        leadingIcon = {
                            Icon(Icons.Default.Percent, contentDescription = null, tint = PrimaryBlue, modifier = Modifier.size(18.dp))
                        }
                    )
                }

                // Resumen de Ganancia y Comisión (Rule 8: single-line, zero distortion)
                if (state.rawAmountValue != null) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFF1F8E9)),
                            border = BorderStroke(1.dp, Color(0xFFC5E1A5))
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Ganancia bruta:", style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        text = FinancialCalculator.formatCurrency(state.rawAmountValue ?: BigDecimal.ZERO),
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }

                                if (state.commissionAmount > BigDecimal.ZERO) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "Comisión debitada (${state.commissionRateInput.trim()}%):",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = Color(0xFFE65100)
                                        )
                                        Text(
                                            text = "- ${FinancialCalculator.formatCurrency(state.commissionAmount)}",
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFFE65100),
                                            style = MaterialTheme.typography.bodyMedium,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (state.payCommissionFromCashBox) Color(0xFFE3F2FD) else Color(0xFFFFF3E0),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = if (state.payCommissionFromCashBox)
                                                "✓ Comisión del ${state.commissionRateInput.trim()}% se debitará de Caja Chica"
                                            else
                                                "⚠️ Se debitará el ${state.commissionRateInput.trim()}% (${FinancialCalculator.formatCurrency(state.commissionAmount)}) de la ganancia",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (state.payCommissionFromCashBox) PrimaryBlue else Color(0xFFE65100),
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }

                                HorizontalDivider(color = Color(0xFFDCEDC8))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "Ganancia neta banca:",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF1B5E20)
                                    )
                                    Text(
                                        text = FinancialCalculator.formatCurrency(state.netProfitAmount),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFF1B5E20),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "Balance actual:",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = PrimaryBlue
                                    )
                                    Text(
                                        text = FinancialCalculator.formatCurrency(state.previousBalance),
                                        fontWeight = FontWeight.Bold,
                                        color = PrimaryBlue,
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "NUEVO BALANCE (A BUSCAR):",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF1B5E20)
                                    )
                                    Text(
                                        text = FinancialCalculator.formatCurrency(state.projectedBalance),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = StatusReadyContent,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }

                    // Opción: Pagar comisión desde Caja Chica
                    if (state.commissionAmount > BigDecimal.ZERO) {
                        item {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Pagar comisión desde Caja Chica",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = if (state.payCommissionFromCashBox)
                                                "Se debitará ${FinancialCalculator.formatCurrency(state.commissionAmount)} de Caja Chica."
                                            else
                                                "La banca retiene su comisión (se descuenta de su ganancia).",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Switch(
                                        checked = state.payCommissionFromCashBox,
                                        onCheckedChange = viewModel::updatePayCommissionFromCashBox,
                                        colors = SwitchDefaults.colors(checkedThumbColor = PrimaryBlue)
                                    )
                                }
                            }
                        }
                    }
                }
            } else if (state.resultType == ManualResultType.SETTLE_ZERO) {
                // Resumen en caso de DEJAR EN $0.00
                if (state.rawAmountValue != null) {
                    item {
                        val settleAmount = state.rawAmountValue ?: BigDecimal.ZERO
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFDCFCE7)),
                            border = BorderStroke(1.5.dp, Color(0xFF22C55E))
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "RESULTADO DESPUÉS DEL CUADRE",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF166534)
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Pérdida histórica cubierta:", style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        text = "+ ${FinancialCalculator.formatCurrency(settleAmount)}",
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF15803D),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Nuevo déficit operativo:", style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        text = "US$ 0.00",
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                                HorizontalDivider(color = Color(0xFF86EFAC))
                                Text(
                                    text = "✓ NUEVO SALDO NETO: US$ 0.00 (Cuenta en Cero)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF166534),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            } else {
                // Resumen de PÉRDIDA (Regla unificada: Nuevo balance = Balance actual - Pérdida)
                if (state.rawAmountValue != null) {
                    item {
                        val rawLoss = state.rawAmountValue ?: BigDecimal.ZERO
                        val projected = state.projectedBalance
                        val isPositiveResult = projected > BigDecimal.ZERO
                        val isNegativeResult = projected < BigDecimal.ZERO

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = when {
                                    isPositiveResult -> Color(0xFFF0FDF4)
                                    isNegativeResult -> StatusAlertBg
                                    else -> Color(0xFFDCFCE7)
                                }
                            ),
                            border = BorderStroke(
                                1.dp,
                                when {
                                    isPositiveResult -> Color(0xFF86EFAC)
                                    isNegativeResult -> Color(0xFFFFCDD2)
                                    else -> Color(0xFF22C55E)
                                }
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "RESUMEN DE PÉRDIDA",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isNegativeResult) StatusAlertContent else Color(0xFF166534)
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Balance actual:", style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        text = FinancialCalculator.formatCurrency(state.previousBalance),
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = PrimaryBlue,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Menos pérdida:", style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        text = "- ${FinancialCalculator.formatCurrency(rawLoss)}",
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color(0xFFC62828),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                                HorizontalDivider(color = if (isNegativeResult) Color(0xFFFFCDD2) else Color(0xFF86EFAC))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = when {
                                            isPositiveResult -> "A BUSCAR / COBRAR:"
                                            isNegativeResult -> "POR LLEVAR A BANCA:"
                                            else -> "NUEVO BALANCE:"
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isNegativeResult) StatusAlertContent else Color(0xFF166534)
                                    )
                                    Text(
                                        text = FinancialCalculator.formatCurrency(projected),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (isNegativeResult) StatusAlertContent else Color(0xFF166534),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                                Text(
                                    text = when {
                                        isNegativeResult -> "Quedarán ${FinancialCalculator.formatCurrency(projected.abs())} por llevar a la banca. Al registrar la entrega podrá elegir Caja Chica u Otros Fondos."
                                        isPositiveResult -> "ℹ️ Se rebaja la pérdida del balance. El cobrador verá que debe buscar ${FinancialCalculator.formatCurrency(projected)}."
                                        else -> "✓ La cuenta quedará saldada en US$ 0.00."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Fecha contable
            item {
                OutlinedTextField(
                    value = state.businessDate,
                    onValueChange = viewModel::updateDate,
                    label = { Text("Fecha contable (AAAA-MM-DD)") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            }

            // Nota u observación
            item {
                OutlinedTextField(
                    value = state.notesInput,
                    onValueChange = viewModel::updateNotes,
                    label = { Text("Nota u observación (opcional)") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 2,
                    shape = RoundedCornerShape(12.dp)
                )
            }

            // Botón de Guardar
            item {
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = viewModel::submit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(12.dp),
                    enabled = !state.isSubmitting && state.rawAmountValue != null && (state.rawAmountValue ?: BigDecimal.ZERO) > BigDecimal.ZERO && state.branchId.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = when (state.resultType) {
                            ManualResultType.PROFIT -> Color(0xFF1B5E20)
                            ManualResultType.SETTLE_ZERO -> Color(0xFF2E7D32)
                            ManualResultType.LOSS -> Color(0xFFC62828)
                        }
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
                            text = when (state.resultType) {
                                ManualResultType.LOSS -> "Guardar Pérdida"
                                ManualResultType.SETTLE_ZERO -> "✓ Saldar y Dejar en $0.00"
                                ManualResultType.PROFIT -> "Guardar Ganancia"
                            },
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }

    // Modal de confirmación para pérdidas que crean déficit
    if (state.showLossPrompt) {
        val lossAmount = (state.amountValue ?: BigDecimal.ZERO).abs()
        val pendingDelivery = state.savedResult?.newDeficitAmount
            ?: (lossAmount - state.previousBalance.coerceAtLeast(BigDecimal.ZERO)).coerceAtLeast(BigDecimal.ZERO)
        val coveredByDebt = lossAmount.subtract(pendingDelivery).coerceAtLeast(BigDecimal.ZERO)

        val lossFormatted = FinancialCalculator.formatCurrency(lossAmount)
        val pendingFormatted = FinancialCalculator.formatCurrency(pendingDelivery)
        val prevDebtFormatted = FinancialCalculator.formatCurrency(state.previousBalance)
        val newBalanceFormatted = FinancialCalculator.formatCurrency(state.projectedBalance)

        AlertDialog(
            onDismissRequest = onSaved,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.TrendingDown,
                        contentDescription = null,
                        tint = Color(0xFFC62828),
                        modifier = Modifier.size(26.dp)
                    )
                    Text(
                        text = if (pendingDelivery.signum() == 0) "Pérdida Compensada con Saldo"
                        else if (coveredByDebt > BigDecimal.ZERO) "Compensación y Aporte"
                        else "Entrega pendiente",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Pérdida registrada: $lossFormatted\nSaldo previo con el propietario: $prevDebtFormatted",
                        style = MaterialTheme.typography.bodyMedium
                    )

                    if (pendingDelivery.signum() == 0) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSaved() },
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9)),
                            border = BorderStroke(1.5.dp, Color(0xFF2E7D32))
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.TrendingUp,
                                        contentDescription = null,
                                        tint = Color(0xFF1B5E20),
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "Compensada con Saldo Existente",
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF1B5E20),
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                }
                                Text(
                                    text = "• La pérdida consume $lossFormatted del saldo a favor del propietario.\n• Nuevo saldo: $newBalanceFormatted.\n• Caja Chica: $0.00 (no requiere aporte).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF2E7D32)
                                )
                            }
                        }
                    } else {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onNavigateToMoneyDelivery(
                                        state.branchId,
                                        pendingDelivery.toPlainString(),
                                        state.savedResult?.id
                                    )
                                },
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3E0)),
                            border = BorderStroke(1.5.dp, Color(0xFFE65100))
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AttachMoney,
                                        contentDescription = null,
                                        tint = Color(0xFFE65100),
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "Llevar $pendingFormatted a la banca",
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFBF360C),
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                }
                                Text(
                                    text = "En Llevar Dinero puede elegir Caja Chica u Otros Fondos.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFBF360C)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = onSaved,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue)
                ) {
                    Text("Aceptar")
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = onSaved,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Cerrar")
                }
            }
        )
    }
}
