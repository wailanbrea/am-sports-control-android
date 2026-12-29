package com.example.btmcontabilidad.ui.screens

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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.btmcontabilidad.domain.calculator.FinancialCalculator
import com.example.btmcontabilidad.ui.theme.PrimaryBlue
import com.example.btmcontabilidad.ui.theme.StatusAlertBg
import com.example.btmcontabilidad.ui.theme.StatusAlertContent
import com.example.btmcontabilidad.ui.viewmodel.WeeklySettlementViewModel
import java.math.BigDecimal

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegisterWeeklySettlementScreen(
    branchId: String,
    previousBalance: BigDecimal = BigDecimal.ZERO,
    onNavigateBack: () -> Unit,
    onNavigateToMoneyDelivery: (branchId: String, suggestedAmount: String, settlementId: Long?) -> Unit = { _, _, _ -> },
    onSaved: () -> Unit = onNavigateBack,
    viewModel: WeeklySettlementViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showSuccessDialog by remember { mutableStateOf(false) }

    LaunchedEffect(branchId, previousBalance) {
        viewModel.initialize(branchId, previousBalance)
    }

    LaunchedEffect(state.settlementSaved) {
        if (state.settlementSaved) {
            showSuccessDialog = true
        }
    }

    LaunchedEffect(state.errorMessage) {
        state.errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessages()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Liquidar Cuenta", fontWeight = FontWeight.Bold) },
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
            // Datos del Reporte de MegaLottery
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            "Datos del Periódico Riferos",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleSmall
                        )

                        MoneyField("Venta Juegos (US$)", state.salesInput, viewModel::updateSales)
                        MoneyField("Premios Pagados (US$)", state.prizesInput, viewModel::updatePrizes)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = state.commissionRateInput,
                                onValueChange = viewModel::updateCommissionRate,
                                modifier = Modifier.weight(1f),
                                label = { Text("Comisión (%)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp)
                            )
                            OutlinedTextField(
                                value = state.commissionAmountInput,
                                onValueChange = viewModel::updateCommissionAmount,
                                modifier = Modifier.weight(1.3f),
                                label = { Text("Monto Comisión ($)") },
                                placeholder = { Text(FinancialCalculator.formatCurrency(state.commissionAmount)) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp)
                            )
                        }
                    }
                }
            }

            // Fechas y Observaciones
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = state.weekStart,
                            onValueChange = viewModel::updateWeekStart,
                            modifier = Modifier.weight(1f),
                            label = { Text("Inicio (AAAA-MM-DD)") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )
                        OutlinedTextField(
                            value = state.weekEnd,
                            onValueChange = viewModel::updateWeekEnd,
                            modifier = Modifier.weight(1f),
                            label = { Text("Fin (AAAA-MM-DD)") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                    OutlinedTextField(
                        value = state.notesInput,
                        onValueChange = viewModel::updateNotes,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Observaciones") },
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }

            // Resumen Contable Protegido sin distorsión (Regla 8)
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Resumen de Liquidación", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)

                        if (state.operatingDeficitBefore > BigDecimal.ZERO) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Dinero llevado en la semana:")
                                Text(
                                    FinancialCalculator.formatCurrency(state.operatingDeficitBefore),
                                    fontWeight = FontWeight.Bold,
                                    color = PrimaryBlue,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        } else {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Saldo previo:")
                                Text(
                                    FinancialCalculator.formatCurrency(state.previousBalance),
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        val sales = state.salesInput.toBigDecimalOrNull() ?: BigDecimal.ZERO
                        val prizes = state.prizesInput.toBigDecimalOrNull() ?: BigDecimal.ZERO

                        if (sales > BigDecimal.ZERO) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Venta juegos:")
                                Text(FinancialCalculator.formatCurrency(sales), maxLines = 1, softWrap = false)
                            }
                        }
                        if (prizes > BigDecimal.ZERO) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Premios:")
                                Text("-${FinancialCalculator.formatCurrency(prizes)}", color = MaterialTheme.colorScheme.error, maxLines = 1, softWrap = false)
                            }
                        }
                        if (state.commissionAmount > BigDecimal.ZERO) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Comisión:")
                                Text("-${FinancialCalculator.formatCurrency(state.commissionAmount)}", color = MaterialTheme.colorScheme.error, maxLines = 1, softWrap = false)
                            }
                        }

                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                        // Resultado del juego (columna TOTAL del papel de MegaLottery)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Resultado semanal:", fontWeight = FontWeight.Bold)
                            Text(
                                FinancialCalculator.formatCurrency(state.gameResult),
                                fontWeight = FontWeight.ExtraBold,
                                color = if (state.gameResult < BigDecimal.ZERO) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }

                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                        // Conclusión de la cuenta
                        if (state.isLoss) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = StatusAlertBg.copy(alpha = 0.5f),
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp).fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "Pérdida de la cuenta:",
                                        fontWeight = FontWeight.Bold,
                                        color = StatusAlertContent
                                    )
                                    Text(
                                        "-${FinancialCalculator.formatCurrency(state.gameResult.abs())}",
                                        fontWeight = FontWeight.ExtraBold,
                                        color = StatusAlertContent,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        } else if (state.gameResult > BigDecimal.ZERO) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp).fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "Ganancia a cobrar:",
                                        fontWeight = FontWeight.Bold,
                                        color = PrimaryBlue
                                    )
                                    Text(
                                        "+${FinancialCalculator.formatCurrency(state.gameResult)}",
                                        fontWeight = FontWeight.ExtraBold,
                                        color = PrimaryBlue,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                if (state.projectedBalance > BigDecimal.ZERO) "Debe recoger (Cobrar):" else "Nuevo saldo:",
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                FinancialCalculator.formatCurrency(state.projectedBalance),
                                fontWeight = FontWeight.ExtraBold,
                                color = if (state.projectedBalance >= BigDecimal.ZERO) MaterialTheme.colorScheme.primary else StatusAlertContent,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            item {
                Button(
                    onClick = viewModel::submit,
                    enabled = !state.isSubmitting,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (state.isLoss) StatusAlertContent else PrimaryBlue
                    )
                ) {
                    if (state.isSubmitting) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.dp
                        )
                    } else if (state.isLoss) {
                        Icon(Icons.Default.Shield, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Liquidar Cuenta (Pérdida)", fontWeight = FontWeight.Bold)
                    } else {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Liquidar y Guardar Cuenta", fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (showSuccessDialog) {
        val settlement = state.savedSettlement
        val gameResult = settlement?.weeklyBalance ?: state.gameResult
        val isLoss = gameResult < BigDecimal.ZERO

        AlertDialog(
            onDismissRequest = { /* No dismiss touching outside */ },
            icon = {
                Icon(
                    imageVector = if (isLoss) Icons.Default.Shield else Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = if (isLoss) StatusAlertContent else PrimaryBlue,
                    modifier = Modifier.size(48.dp)
                )
            },
            title = {
                Text(
                    text = "Cuenta Liquidada",
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Semana: ${(settlement?.weekStart ?: state.weekStart).substringBefore('T')} al ${(settlement?.weekEnd ?: state.weekEnd).substringBefore('T')}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (isLoss) "Pérdida: -${FinancialCalculator.formatCurrency(gameResult.abs())}"
                               else "Ganancia: +${FinancialCalculator.formatCurrency(gameResult)}",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (isLoss) StatusAlertContent else PrimaryBlue,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSuccessDialog = false
                        onSaved()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Listo", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = null
        )
    }
}

@Composable
private fun MoneyField(label: String, value: String, onValueChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(label) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        shape = RoundedCornerShape(12.dp)
    )
}
