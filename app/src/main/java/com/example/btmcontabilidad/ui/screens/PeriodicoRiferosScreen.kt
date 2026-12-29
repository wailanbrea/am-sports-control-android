package com.example.btmcontabilidad.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.btmcontabilidad.domain.calculator.FinancialCalculator
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DateRange
import com.example.btmcontabilidad.domain.model.WeeklySettlement
import com.example.btmcontabilidad.ui.theme.DeepNavy
import com.example.btmcontabilidad.ui.theme.PrimaryBlue
import com.example.btmcontabilidad.ui.theme.StatusAlertBg
import com.example.btmcontabilidad.ui.theme.StatusAlertContent
import com.example.btmcontabilidad.ui.theme.StatusNeutralBg
import com.example.btmcontabilidad.ui.theme.StatusNeutralContent
import com.example.btmcontabilidad.ui.theme.StatusReadyBg
import com.example.btmcontabilidad.ui.theme.StatusReadyContent
import com.example.btmcontabilidad.ui.viewmodel.WeeklySettlementFilter
import com.example.btmcontabilidad.ui.viewmodel.WeeklySettlementSummary
import com.example.btmcontabilidad.ui.viewmodel.WeeklySettlementsReportUiState
import com.example.btmcontabilidad.ui.viewmodel.WeeklySettlementsReportViewModel
import com.example.btmcontabilidad.ui.viewmodel.cleanPeriodDate
import com.example.btmcontabilidad.ui.viewmodel.formatHumanPeriod
import java.math.BigDecimal

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PeriodicoRiferosScreen(
    initialBranchId: String? = null,
    viewModel: WeeklySettlementsReportViewModel = viewModel(),
    onNavigateBack: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var selectedViewMode by remember { mutableIntStateOf(0) } // 0: Tarjetas, 1: Tabla Periódico

    LaunchedEffect(initialBranchId) {
        if (initialBranchId != null) {
            viewModel.initialize(initialBranchId)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "A & M SPORTS",
                            style = MaterialTheme.typography.labelSmall,
                            color = PrimaryBlue,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = "Periódico Riferos",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Regresar")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.refresh() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Recargar datos", tint = PrimaryBlue)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { innerPadding ->
        if (uiState.isLoading && uiState.allSettlements.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = PrimaryBlue)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Tarjeta Principal Resumen Consolidado del Período
                item {
                    PeriodicoRiferosSummaryCard(summary = uiState.summary)
                }

                // Selector de Período / Fecha del Cuadre
                item {
                    PeriodicoRiferosPeriodSelector(
                        uiState = uiState,
                        onSelectPeriodOption = viewModel::selectPeriodOption,
                        onOpenCustomPicker = { viewModel.setShowCustomDatePicker(true) }
                    )
                }

                // Selector de Modo de Vista (Tarjetas vs Tabla de Periódico)
                item {
                    TabRow(
                        selectedTabIndex = selectedViewMode,
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = PrimaryBlue,
                        indicator = { tabPositions ->
                            TabRowDefaults.SecondaryIndicator(
                                Modifier.tabIndicatorOffset(tabPositions[selectedViewMode]),
                                color = PrimaryBlue
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                    ) {
                        Tab(
                            selected = selectedViewMode == 0,
                            onClick = { selectedViewMode = 0 },
                            text = { Text("Tarjetas de Bancas", fontWeight = FontWeight.Bold) },
                            icon = { Icon(Icons.Default.ViewAgenda, contentDescription = null, modifier = Modifier.size(18.dp)) }
                        )
                        Tab(
                            selected = selectedViewMode == 1,
                            onClick = { selectedViewMode = 1 },
                            text = { Text("Tabla Periódico", fontWeight = FontWeight.Bold) },
                            icon = { Icon(Icons.Default.TableChart, contentDescription = null, modifier = Modifier.size(18.dp)) }
                        )
                    }
                }

                // Buscador por Banca / Código
                item {
                    OutlinedTextField(
                        value = uiState.searchQuery,
                        onValueChange = viewModel::setSearchQuery,
                        placeholder = { Text("Buscar terminal, código o nombre...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (uiState.searchQuery.isNotEmpty()) {
                                IconButton(onClick = { viewModel.setSearchQuery("") }) {
                                    Icon(Icons.Default.Clear, contentDescription = "Limpiar")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Filtros de Resultado (Todas, Ganaron, Perdieron)
                item {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        item {
                            FilterChip(
                                selected = uiState.selectedFilter == WeeklySettlementFilter.ALL,
                                onClick = { viewModel.setFilter(WeeklySettlementFilter.ALL) },
                                label = { Text("Todas (${uiState.summary.totalCount})") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = DeepNavy,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                        item {
                            FilterChip(
                                selected = uiState.selectedFilter == WeeklySettlementFilter.WON,
                                onClick = { viewModel.setFilter(WeeklySettlementFilter.WON) },
                                label = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Default.TrendingUp, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Text("Ganaron (${uiState.summary.wonCount})")
                                    }
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = StatusReadyContent,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                        item {
                            FilterChip(
                                selected = uiState.selectedFilter == WeeklySettlementFilter.LOST,
                                onClick = { viewModel.setFilter(WeeklySettlementFilter.LOST) },
                                label = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Default.TrendingDown, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Text("Perdieron (${uiState.summary.lostCount})")
                                    }
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = StatusAlertContent,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                }

                // Lista de Resultados
                if (uiState.filteredSettlements.isEmpty()) {
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Description,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                    modifier = Modifier.size(40.dp)
                                )
                                Text(
                                    text = "No hay cuadres semanales para los filtros aplicados",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else if (selectedViewMode == 0) {
                    // Vista 1: Tarjetas Detalladas por Banca
                    items(uiState.filteredSettlements, key = { it.id }) { settlement ->
                        PeriodicoRiferosCard(
                            settlement = settlement,
                            onOpenModal = { viewModel.selectSettlementForModal(settlement) }
                        )
                    }
                } else {
                    // Vista 2: Tabla Completa Periódico Riferos (Estilo Documento Físico)
                    item {
                        PeriodicoRiferosTableView(
                            settlements = uiState.filteredSettlements,
                            summary = uiState.summary,
                            onSelectSettlement = { viewModel.selectSettlementForModal(it) }
                        )
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }

    // Modal con la Hoja Oficial del Periódico Riferos (MegaLottery / A&M Sports)
    uiState.selectedSettlementForModal?.let { settlement ->
        PeriodicoRiferosOfficialSheetDialog(
            settlement = settlement,
            onDismiss = { viewModel.selectSettlementForModal(null) },
            onShare = {
                val shareText = buildString {
                    appendLine("=====================================")
                    appendLine("       A&M SPORTS - PERIODICO RIFEROS")
                    appendLine("=====================================")
                    appendLine("Terminal: ${settlement.branchCode ?: settlement.branchId} - ${settlement.branchName ?: "Banca"}")
                    appendLine("Período:  ${formatHumanPeriod(settlement.weekStart, settlement.weekEnd)}")
                    appendLine("-------------------------------------")
                    appendLine("Venta Juegos:       ${FinancialCalculator.formatCurrency(settlement.salesAmount)}")
                    appendLine("Recargas:           US$ 0.00")
                    appendLine("Productos Externo:  US$ 0.00")
                    appendLine("Premios Pagados:    ${FinancialCalculator.formatCurrency(settlement.prizesAmount)}")
                    appendLine("Comisiones (${settlement.commissionRate}%): ${FinancialCalculator.formatCurrency(settlement.commissionAmount)}")
                    appendLine("-------------------------------------")
                    appendLine("TOTAL:              ${FinancialCalculator.formatCurrency(settlement.weeklyBalance)}")
                    appendLine("=====================================")
                    if (settlement.isLoss) {
                        appendLine("DIAGNÓSTICO: 🔴 LA BANCA PERDIÓ ${FinancialCalculator.formatCurrency(settlement.weeklyBalance.abs())}")
                    } else if (settlement.isGain) {
                        appendLine("DIAGNÓSTICO: 🟢 LA BANCA GANÓ ${FinancialCalculator.formatCurrency(settlement.weeklyBalance)}")
                    } else {
                        appendLine("DIAGNÓSTICO: ⚪ RESULTADO EN CERO (TABLAS)")
                    }
                    appendLine("=====================================")
                }
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, "Periódico Riferos - ${settlement.branchCode ?: settlement.branchId}")
                    putExtra(Intent.EXTRA_TEXT, shareText)
                }
                context.startActivity(Intent.createChooser(intent, "Compartir Periódico Riferos"))
            }
        )
    }

    // Diálogo para seleccionar rango de fechas personalizado
    if (uiState.showCustomDatePicker) {
        CustomDateRangeDialog(
            initialStartDate = uiState.customStartDate.ifBlank { "2026-09-28" },
            initialEndDate = uiState.customEndDate.ifBlank { "2026-10-04" },
            onDismiss = { viewModel.setShowCustomDatePicker(false) },
            onConfirm = { start, end -> viewModel.setCustomDateRange(start, end) }
        )
    }
}

/**
 * Tarjeta superior con métricas consolidadas del consorcio
 */
@Composable
private fun PeriodicoRiferosSummaryCard(summary: WeeklySettlementSummary) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = DeepNavy),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "RESUMEN CONSOLIDADO",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.7f),
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color.White.copy(alpha = 0.15f)
                ) {
                    Text(
                        text = "${summary.totalCount} cuadres",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Diagnóstico global del consorcio: ¿Ganó o Perdió?
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (summary.isNetGain) Color(0xFF133E2B) else Color(0xFF4A1515),
                border = BorderStroke(1.dp, if (summary.isNetGain) Color(0xFF4ADE80) else Color(0xFFFF6B6B))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (summary.isNetGain) Icons.Default.TrendingUp else Icons.Default.TrendingDown,
                        contentDescription = null,
                        tint = if (summary.isNetGain) Color(0xFF4ADE80) else Color(0xFFFF6B6B),
                        modifier = Modifier.size(24.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (summary.isNetGain) "EL CONSORCIO GANÓ EN ESTE PERÍODO" else "EL CONSORCIO QUEDÓ EN DÉFICIT OPERATIVO",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (summary.isNetGain) Color(0xFF4ADE80) else Color(0xFFFF6B6B)
                        )
                        Text(
                            text = "${if (summary.isNetGain) "+" else ""}${FinancialCalculator.formatCurrency(summary.netBalance)}",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }


            // Desglose de Ventas vs Premios vs Comisiones
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SummaryMetricItem(
                    label = "VENTA JUEGOS",
                    amount = summary.totalSales,
                    color = Color.White,
                    modifier = Modifier.weight(1f)
                )
                SummaryMetricItem(
                    label = "PREMIOS",
                    amount = summary.totalPrizes,
                    color = StatusAlertContent,
                    modifier = Modifier.weight(1f)
                )
                SummaryMetricItem(
                    label = "COMISIONES",
                    amount = summary.totalCommissions,
                    color = Color(0xFFFFB74D),
                    modifier = Modifier.weight(1f)
                )
            }

            // Indicador de Bancas Ganadoras vs Perdedoras
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Bancas Ganadoras: ${summary.wonCount}",
                    style = MaterialTheme.typography.bodySmall,
                    color = StatusReadyContent,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Bancas con Pérdida: ${summary.lostCount}",
                    style = MaterialTheme.typography.bodySmall,
                    color = StatusAlertContent,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun SummaryMetricItem(
    label: String,
    amount: BigDecimal,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.White.copy(alpha = 0.08f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.65f),
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = FinancialCalculator.formatCurrency(amount),
                style = MaterialTheme.typography.bodySmall,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = color,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

/**
 * Tarjeta individual por banca para el Periódico Riferos
 */
@Composable
private fun PeriodicoRiferosCard(
    settlement: WeeklySettlement,
    onOpenModal: () -> Unit
) {
    val isLoss = settlement.isLoss
    val isGain = settlement.isGain
    val statusColor = if (isLoss) StatusAlertContent else if (isGain) StatusReadyContent else StatusNeutralContent
    val statusBg = if (isLoss) StatusAlertBg else if (isGain) StatusReadyBg else StatusNeutralBg

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenModal() },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.4f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Encabezado de la Banca
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = DeepNavy
                    ) {
                        Text(
                            text = settlement.branchCode ?: settlement.branchId,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = settlement.branchName ?: "Banca #${settlement.branchId}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Text(
                    text = formatHumanPeriod(settlement.weekStart, settlement.weekEnd),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false
                )
            }

            // BANNER CLAVE DESTACADO: ME DICE SI PERDIÓ O GANÓ
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = statusBg,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (isLoss) Icons.Default.TrendingDown else if (isGain) Icons.Default.TrendingUp else Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = statusColor,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = if (isLoss) "LA BANCA PERDIÓ" else if (isGain) "LA BANCA GANÓ" else "RESULTADO EN CERO",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = statusColor
                        )
                    }

                    Text(
                        text = "${if (isGain) "+" else ""}${FinancialCalculator.formatCurrency(settlement.weeklyBalance)}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = statusColor,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            // Desglose de Valores Estilo Periódico Riferos
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Venta Juegos:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = FinancialCalculator.formatCurrency(settlement.salesAmount),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Premios Pagados:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = FinancialCalculator.formatCurrency(settlement.prizesAmount),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = StatusAlertContent,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Comisión (${settlement.commissionRate}%):",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = FinancialCalculator.formatCurrency(settlement.commissionAmount),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "TOTAL / RESULTADO:",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = FinancialCalculator.formatCurrency(settlement.weeklyBalance),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = statusColor,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            // Botón para ver hoja oficial idéntica al documento físico
            OutlinedButton(
                onClick = onOpenModal,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = PrimaryBlue)
            ) {
                Icon(Icons.Default.Assessment, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Ver Hoja Periódico Riferos Oficial", fontWeight = FontWeight.Bold)
            }
        }
    }
}

/**
 * Vista en formato de Tabla Oficial con Scroll Horizontal (idéntica al documento impreso de rifero)
 */
@Composable
private fun PeriodicoRiferosTableView(
    settlements: List<WeeklySettlement>,
    summary: WeeklySettlementSummary,
    onSelectSettlement: (WeeklySettlement) -> Unit
) {
    val horizontalScrollState = rememberScrollState()

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "TABLA GENERAL DE RIFEROS",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = PrimaryBlue
                )
                Text(
                    text = "Desliza horizontalmente ➔",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(horizontalScrollState)
            ) {
                Column {
                    // Cabecera de la tabla
                    Row(
                        modifier = Modifier
                            .background(DeepNavy)
                            .padding(vertical = 10.dp, horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TableCell(text = "ITEM", width = 45.dp, isHeader = true)
                        TableCell(text = "TERMINAL", width = 140.dp, isHeader = true)
                        TableCell(text = "VENTA JUEGOS", width = 100.dp, isHeader = true, alignEnd = true)
                        TableCell(text = "RECARGAS", width = 80.dp, isHeader = true, alignEnd = true)
                        TableCell(text = "PROD. EXT.", width = 90.dp, isHeader = true, alignEnd = true)
                        TableCell(text = "PREMIOS", width = 100.dp, isHeader = true, alignEnd = true)
                        TableCell(text = "COMISIONES", width = 100.dp, isHeader = true, alignEnd = true)
                        TableCell(text = "TOTAL", width = 100.dp, isHeader = true, alignEnd = true)
                        TableCell(text = "ESTADO", width = 95.dp, isHeader = true)
                    }

                    // Filas de las bancas
                    settlements.forEachIndexed { index, s ->
                        val isLoss = s.isLoss
                        val isGain = s.isGain
                        val rowBg = if (index % 2 == 0) Color.White else Color(0xFFF8FAFC)
                        val totalColor = if (isLoss) StatusAlertContent else if (isGain) StatusReadyContent else Color.Black

                        Row(
                            modifier = Modifier
                                .background(rowBg)
                                .clickable { onSelectSettlement(s) }
                                .padding(vertical = 9.dp, horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TableCell(text = "${index + 1}", width = 45.dp)
                            TableCell(
                                text = "${s.branchCode ?: s.branchId} - ${s.branchName ?: "Banca"}",
                                width = 140.dp,
                                isBold = true
                            )
                            TableCell(text = FinancialCalculator.formatCurrency(s.salesAmount), width = 100.dp, alignEnd = true)
                            TableCell(text = "0.00", width = 80.dp, alignEnd = true)
                            TableCell(text = "0.00", width = 90.dp, alignEnd = true)
                            TableCell(text = FinancialCalculator.formatCurrency(s.prizesAmount), width = 100.dp, alignEnd = true, textColor = StatusAlertContent)
                            TableCell(text = FinancialCalculator.formatCurrency(s.commissionAmount), width = 100.dp, alignEnd = true)
                            TableCell(
                                text = FinancialCalculator.formatCurrency(s.weeklyBalance),
                                width = 100.dp,
                                alignEnd = true,
                                isBold = true,
                                textColor = totalColor
                            )
                            Box(modifier = Modifier.width(95.dp), contentAlignment = Alignment.Center) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (isLoss) StatusAlertBg else if (isGain) StatusReadyBg else StatusNeutralBg
                                ) {
                                    Text(
                                        text = if (isLoss) "PERDIÓ" else if (isGain) "GANÓ" else "TABLAS",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isLoss) StatusAlertContent else if (isGain) StatusReadyContent else StatusNeutralContent,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Fila Totalizadora Final
                    Row(
                        modifier = Modifier
                            .background(Color(0xFFE2E8F0))
                            .padding(vertical = 11.dp, horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TableCell(text = "", width = 45.dp)
                        TableCell(text = "TOTAL", width = 140.dp, isBold = true)
                        TableCell(text = FinancialCalculator.formatCurrency(summary.totalSales), width = 100.dp, alignEnd = true, isBold = true)
                        TableCell(text = "0.00", width = 80.dp, alignEnd = true, isBold = true)
                        TableCell(text = "0.00", width = 90.dp, alignEnd = true, isBold = true)
                        TableCell(text = FinancialCalculator.formatCurrency(summary.totalPrizes), width = 100.dp, alignEnd = true, isBold = true, textColor = StatusAlertContent)
                        TableCell(text = FinancialCalculator.formatCurrency(summary.totalCommissions), width = 100.dp, alignEnd = true, isBold = true)
                        TableCell(
                            text = FinancialCalculator.formatCurrency(summary.netBalance),
                            width = 100.dp,
                            alignEnd = true,
                            isBold = true,
                            textColor = if (summary.isNetGain) StatusReadyContent else StatusAlertContent
                        )
                        TableCell(
                            text = if (summary.isNetGain) "GANANCIA" else "PÉRDIDA",
                            width = 95.dp,
                            isBold = true,
                            textColor = if (summary.isNetGain) StatusReadyContent else StatusAlertContent
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TableCell(
    text: String,
    width: androidx.compose.ui.unit.Dp,
    isHeader: Boolean = false,
    isBold: Boolean = false,
    alignEnd: Boolean = false,
    textColor: Color = Color.Unspecified
) {
    val finalTextColor = if (isHeader) Color.White else if (textColor != Color.Unspecified) textColor else MaterialTheme.colorScheme.onSurface
    Text(
        text = text,
        modifier = Modifier
            .width(width)
            .padding(horizontal = 4.dp),
        style = if (isHeader) MaterialTheme.typography.labelSmall else MaterialTheme.typography.bodySmall,
        fontWeight = if (isHeader || isBold) FontWeight.Bold else FontWeight.Normal,
        color = finalTextColor,
        textAlign = if (alignEnd) TextAlign.End else TextAlign.Start,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis
    )
}

/**
 * Diálogo con la Hoja Oficial del Periódico Riferos (MegaLottery / A&M Sports)
 * Exactamente como la imagen física aportada por el cliente.
 */
@Composable
private fun PeriodicoRiferosOfficialSheetDialog(
    settlement: WeeklySettlement,
    onDismiss: () -> Unit,
    onShare: () -> Unit
) {
    val isLoss = settlement.isLoss
    val isGain = settlement.isGain
    val statusColor = if (isLoss) StatusAlertContent else if (isGain) StatusReadyContent else StatusNeutralContent
    val horizontalScrollState = rememberScrollState()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .verticalScroll(rememberScrollState()),
            shape = RoundedCornerShape(16.dp),
            color = Color.White,
            shadowElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Barra superior de la hoja
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column {
                        Text(
                            text = "MegaLottery",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.Gray,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "1 of 1",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.DarkGray
                        )
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "Emitido por ${settlement.creatorName ?: "Antonio"}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black
                        )
                        Text(
                            text = "Fecha: ${cleanPeriodDate(settlement.weekEnd)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.Gray
                        )
                    }
                }

                // Título central idéntico al papel
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "A&M SPORTS",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.Black
                    )
                    Text(
                        text = "PERIODICO RIFEROS",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Fecha: ${formatHumanPeriod(settlement.weekStart, settlement.weekEnd)}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.Black
                    )
                    Text(
                        text = "Consorcio: A&M SPORTS",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.Black
                    )
                    Text(
                        text = "Agencia: A&M SPORTS",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.Black
                    )
                    Text(
                        text = "Terminal: ${settlement.branchCode ?: settlement.branchId} - ${settlement.branchName?.uppercase() ?: "DIOGENES"}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.Black
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Tabla oficial clásica de rifero con bordes
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, Color.LightGray)
                        .horizontalScroll(horizontalScrollState)
                ) {
                    Column {
                        // Cabecera
                        Row(
                            modifier = Modifier
                                .background(Color(0xFFF1F5F9))
                                .padding(vertical = 8.dp, horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SheetCell("ITEM", 45.dp, isHeader = true)
                            SheetCell("TERMINAL", 100.dp, isHeader = true)
                            SheetCell("VENTA JUEGOS", 100.dp, isHeader = true, alignEnd = true)
                            SheetCell("RECARGAS", 80.dp, isHeader = true, alignEnd = true)
                            SheetCell("PRODUCTOS EXTERNO", 110.dp, isHeader = true, alignEnd = true)
                            SheetCell("PREMIOS", 100.dp, isHeader = true, alignEnd = true)
                            SheetCell("COMISIONES", 95.dp, isHeader = true, alignEnd = true)
                            SheetCell("TOTAL", 95.dp, isHeader = true, alignEnd = true)
                        }

                        HorizontalDivider(color = Color.LightGray)

                        // Fila 1 de datos
                        Row(
                            modifier = Modifier
                                .padding(vertical = 8.dp, horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SheetCell("1", 45.dp)
                            SheetCell(settlement.branchCode ?: settlement.branchId, 100.dp, isBold = true)
                            SheetCell(FinancialCalculator.formatCurrency(settlement.salesAmount), 100.dp, alignEnd = true)
                            SheetCell("0.00", 80.dp, alignEnd = true)
                            SheetCell("0.00", 110.dp, alignEnd = true)
                            SheetCell(FinancialCalculator.formatCurrency(settlement.prizesAmount), 100.dp, alignEnd = true)
                            SheetCell(FinancialCalculator.formatCurrency(settlement.commissionAmount), 95.dp, alignEnd = true)
                            SheetCell(
                                FinancialCalculator.formatCurrency(settlement.weeklyBalance),
                                95.dp,
                                alignEnd = true,
                                isBold = true,
                                textColor = statusColor
                            )
                        }

                        HorizontalDivider(color = Color.LightGray)

                        // Fila TOTAL
                        Row(
                            modifier = Modifier
                                .background(Color(0xFFF8FAFC))
                                .padding(vertical = 8.dp, horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SheetCell("", 45.dp)
                            SheetCell("TOTAL", 100.dp, isBold = true)
                            SheetCell(FinancialCalculator.formatCurrency(settlement.salesAmount), 100.dp, alignEnd = true, isBold = true)
                            SheetCell("0.00", 80.dp, alignEnd = true, isBold = true)
                            SheetCell("0.00", 110.dp, alignEnd = true, isBold = true)
                            SheetCell(FinancialCalculator.formatCurrency(settlement.prizesAmount), 100.dp, alignEnd = true, isBold = true)
                            SheetCell(FinancialCalculator.formatCurrency(settlement.commissionAmount), 95.dp, alignEnd = true, isBold = true)
                            SheetCell(
                                FinancialCalculator.formatCurrency(settlement.weeklyBalance),
                                95.dp,
                                alignEnd = true,
                                isBold = true,
                                textColor = statusColor
                            )
                        }
                    }
                }

                // Veredicto claro: ME DICE SI PERDIÓ O GANÓ
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isLoss) StatusAlertBg else if (isGain) StatusReadyBg else StatusNeutralBg,
                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (isLoss) "🔴 LA BANCA PERDIÓ" else if (isGain) "🟢 LA BANCA GANÓ" else "⚪ EN CERO",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = statusColor
                        )
                        Text(
                            text = if (isLoss) {
                                "Déficit: ${FinancialCalculator.formatCurrency(settlement.weeklyBalance.abs())}"
                            } else if (isGain) {
                                "Ganancia: ${FinancialCalculator.formatCurrency(settlement.weeklyBalance)}"
                            } else {
                                "Equilibrado"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            color = statusColor
                        )
                    }
                }

                // Botones de Acción
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Cerrar")
                    }

                    Button(
                        onClick = onShare,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Compartir")
                    }
                }
            }
        }
    }
}

@Composable
private fun SheetCell(
    text: String,
    width: androidx.compose.ui.unit.Dp,
    isHeader: Boolean = false,
    isBold: Boolean = false,
    alignEnd: Boolean = false,
    textColor: Color = Color.Black
) {
    Text(
        text = text,
        modifier = Modifier
            .width(width)
            .padding(horizontal = 4.dp),
        style = MaterialTheme.typography.labelSmall,
        fontWeight = if (isHeader || isBold) FontWeight.Bold else FontWeight.Normal,
        color = if (isHeader) Color(0xFF334155) else textColor,
        textAlign = if (alignEnd) TextAlign.End else TextAlign.Start,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis
    )
}

/**
 * Selector interactivo de períodos y fechas del cuadre semanal
 */
@Composable
private fun PeriodicoRiferosPeriodSelector(
    uiState: WeeklySettlementsReportUiState,
    onSelectPeriodOption: (String) -> Unit,
    onOpenCustomPicker: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CalendarMonth,
                        contentDescription = null,
                        tint = PrimaryBlue,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "PERÍODO / FECHA DEL CUADRE",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryBlue,
                        letterSpacing = 0.5.sp
                    )
                }

                TextButton(
                    onClick = onOpenCustomPicker,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Icon(Icons.Default.DateRange, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (uiState.selectedPeriodOptionId == "CUSTOM") "Modificar Rango" else "Elegir fecha",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryBlue
                    )
                }
            }

            // Chips horizontales con las semanas y opciones disponibles
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(uiState.availablePeriods) { opt ->
                    val isSelected = uiState.selectedPeriodOptionId == opt.id
                    FilterChip(
                        selected = isSelected,
                        onClick = { onSelectPeriodOption(opt.id) },
                        label = {
                            Column(modifier = Modifier.padding(vertical = 2.dp)) {
                                Text(
                                    text = opt.title,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                                if (opt.subtitle.isNotBlank() && opt.id != "ALL") {
                                    Text(
                                        text = opt.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 10.sp,
                                        color = if (isSelected) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PrimaryBlue,
                            selectedLabelColor = Color.White
                        )
                    )
                }

                if (uiState.selectedPeriodOptionId == "CUSTOM") {
                    item {
                        FilterChip(
                            selected = true,
                            onClick = onOpenCustomPicker,
                            label = {
                                Text(
                                    text = "Rango: ${uiState.customStartDate} a ${uiState.customEndDate}",
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = DeepNavy,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
            }

            // Subtexto informativo del período activo seleccionado
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Mostrando:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = uiState.activePeriodLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Diálogo para introducir un rango de fechas personalizado (AAAA-MM-DD)
 */
@Composable
private fun CustomDateRangeDialog(
    initialStartDate: String,
    initialEndDate: String,
    onDismiss: () -> Unit,
    onConfirm: (start: String, end: String) -> Unit
) {
    var startDateText by remember { mutableStateOf(initialStartDate) }
    var endDateText by remember { mutableStateOf(initialEndDate) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.DateRange, contentDescription = null, tint = PrimaryBlue)
                    Text(
                        text = "Filtrar por Fecha",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = "Introduce las fechas en formato AAAA-MM-DD para consultar los cuadres de cualquier semana o fecha específica.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = startDateText,
                    onValueChange = {
                        startDateText = it
                        errorMessage = null
                    },
                    label = { Text("Fecha Inicio (AAAA-MM-DD)") },
                    placeholder = { Text("Ej: 2026-09-28") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = endDateText,
                    onValueChange = {
                        endDateText = it
                        errorMessage = null
                    },
                    label = { Text("Fecha Fin (AAAA-MM-DD)") },
                    placeholder = { Text("Ej: 2026-10-04") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                if (errorMessage != null) {
                    Text(
                        text = errorMessage ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Cancelar")
                    }

                    Button(
                        onClick = {
                            val s = startDateText.trim()
                            val e = endDateText.trim()
                            if (s.isBlank() && e.isBlank()) {
                                errorMessage = "Indica al menos una fecha"
                                return@Button
                            }
                            onConfirm(s, e)
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue)
                    ) {
                        Text("Aplicar")
                    }
                }
            }
        }
    }
}
