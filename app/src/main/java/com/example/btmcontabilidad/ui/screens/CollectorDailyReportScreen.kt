package com.example.btmcontabilidad.ui.screens

import android.app.DatePickerDialog
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import com.example.btmcontabilidad.util.PdfReportGenerator
import com.example.btmcontabilidad.util.ReceiptManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.btmcontabilidad.domain.calculator.FinancialCalculator
import com.example.btmcontabilidad.ui.components.ReceiptData
import com.example.btmcontabilidad.ui.components.ReceiptDialog
import com.example.btmcontabilidad.ui.components.WhatsAppDarkGreen
import com.example.btmcontabilidad.ui.theme.DeepNavy
import com.example.btmcontabilidad.ui.theme.PrimaryBlue
import com.example.btmcontabilidad.ui.theme.StatusAlertBg
import com.example.btmcontabilidad.ui.theme.StatusAlertContent
import com.example.btmcontabilidad.ui.theme.StatusNeutralBg
import com.example.btmcontabilidad.ui.theme.StatusNeutralContent
import com.example.btmcontabilidad.ui.theme.StatusReadyBg
import com.example.btmcontabilidad.ui.theme.StatusReadyContent
import com.example.btmcontabilidad.ui.viewmodel.BranchDailyCollectionItem
import com.example.btmcontabilidad.ui.viewmodel.CollectorDailyReportViewModel
import com.example.btmcontabilidad.ui.viewmodel.CollectorReportFilter
import java.math.BigDecimal
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CollectorDailyReportScreen(
    collectorId: Long,
    initialDate: String? = null,
    viewModel: CollectorDailyReportViewModel = viewModel(),
    onNavigateBack: () -> Unit = {},
    onRegisterCollection: (String) -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showCollectorMenu by remember { mutableStateOf(false) }
    var showShareOrPrintDialog by remember { mutableStateOf(false) }
    var selectedReceiptData by remember { mutableStateOf<ReceiptData?>(null) }

    LaunchedEffect(collectorId, initialDate) {
        viewModel.initialize(collectorId, initialDate)
    }

    if (selectedReceiptData != null) {
        ReceiptDialog(
            receipt = selectedReceiptData!!,
            onDismiss = { selectedReceiptData = null }
        )
    }

    if (showShareOrPrintDialog) {
        val collectorName = uiState.collector?.name ?: "Cobrador #$collectorId"
        AlertDialog(
            onDismissRequest = { showShareOrPrintDialog = false },
            title = {
                Text(
                    text = "Imprimir o Enviar Informe",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Selecciona cómo deseas exportar el informe diario de $collectorName (${uiState.selectedDate}):",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Button(
                        onClick = {
                            showShareOrPrintDialog = false
                            val pdfFile = PdfReportGenerator.generateCollectorDailyReportPdf(context, uiState)
                            PdfReportGenerator.printPdfFile(
                                context = context,
                                pdfFile = pdfFile,
                                jobName = "Informe_Cobrador_${collectorName}_${uiState.selectedDate}"
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = DeepNavy)
                    ) {
                        Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Imprimir / Guardar en PDF", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                    }

                    Button(
                        onClick = {
                            showShareOrPrintDialog = false
                            val pdfFile = PdfReportGenerator.generateCollectorDailyReportPdf(context, uiState)
                            PdfReportGenerator.sharePdfViaWhatsApp(
                                context = context,
                                pdfFile = pdfFile,
                                caption = "📊 Informe Diario de Cobrador - $collectorName (${uiState.selectedDate})"
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = WhatsAppDarkGreen)
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Enviar PDF por WhatsApp", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                    }

                    OutlinedButton(
                        onClick = {
                            showShareOrPrintDialog = false
                            val text = viewModel.buildShareReportText()
                            val sendIntent = Intent().apply {
                                action = Intent.ACTION_SEND
                                putExtra(Intent.EXTRA_TEXT, text)
                                type = "text/plain"
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Compartir Informe en Texto"))
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Compartir Resumen en Texto", fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showShareOrPrintDialog = false }) {
                    Text("Cerrar")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Informe Diario de Cobrador",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = uiState.collector?.name ?: "Cobrador #$collectorId",
                            style = MaterialTheme.typography.bodySmall,
                            color = PrimaryBlue,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Atrás")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.loadData() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Actualizar")
                    }
                    IconButton(onClick = {
                        val collectorName = uiState.collector?.name ?: "Cobrador_$collectorId"
                        val pdfFile = PdfReportGenerator.generateCollectorDailyReportPdf(context, uiState)
                        PdfReportGenerator.printPdfFile(
                            context = context,
                            pdfFile = pdfFile,
                            jobName = "Informe_Cobrador_${collectorName}_${uiState.selectedDate}"
                        )
                    }) {
                        Icon(Icons.Default.Print, contentDescription = "Imprimir informe PDF", tint = DeepNavy)
                    }
                    IconButton(onClick = { showShareOrPrintDialog = true }) {
                        Icon(Icons.Default.Share, contentDescription = "Compartir o enviar PDF", tint = WhatsAppDarkGreen)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { innerPadding ->
        if (uiState.isLoading && uiState.branchItems.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Selector de Cobrador (si hay varios)
            item {
                CollectorSelectorCard(
                    collectorName = uiState.collector?.name ?: "Cobrador #$collectorId",
                    collectorEmail = uiState.collector?.email.orEmpty(),
                    hasMultipleCollectors = uiState.allCollectors.size > 1,
                    onSwitchClick = { showCollectorMenu = true }
                )

                DropdownMenu(
                    expanded = showCollectorMenu,
                    onDismissRequest = { showCollectorMenu = false }
                ) {
                    uiState.allCollectors.forEach { col ->
                        DropdownMenuItem(
                            text = { Text("${col.name} (${col.role.uppercase()})") },
                            onClick = {
                                showCollectorMenu = false
                                viewModel.setCollector(col.id)
                            }
                        )
                    }
                }
            }

            // Selector de Fecha
            item {
                DateNavigatorCard(
                    dateString = uiState.selectedDate,
                    onPreviousDay = { viewModel.previousDay() },
                    onNextDay = { viewModel.nextDay() },
                    onToday = { viewModel.setToday() },
                    onPickDate = {
                        try {
                            val parsed = LocalDate.parse(uiState.selectedDate)
                            DatePickerDialog(
                                context,
                                { _, year, month, dayOfMonth ->
                                    val formatted = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, dayOfMonth)
                                    viewModel.setDate(formatted)
                                },
                                parsed.year,
                                parsed.monthValue - 1,
                                parsed.dayOfMonth
                            ).show()
                        } catch (_: Exception) {}
                    }
                )
            }

            // Tarjeta Resumen Consolidado (Regla 8: cero distorsión)
            item {
                ConsolidatedKpiCard(
                    summary = uiState.summary,
                    date = uiState.selectedDate
                )
            }

            // Botones de Impresión y Envío en PDF por WhatsApp
            item {
                val collectorName = uiState.collector?.name ?: "Cobrador #$collectorId"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            val pdfFile = PdfReportGenerator.generateCollectorDailyReportPdf(context, uiState)
                            PdfReportGenerator.printPdfFile(
                                context = context,
                                pdfFile = pdfFile,
                                jobName = "Informe_Cobrador_${collectorName}_${uiState.selectedDate}"
                            )
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = DeepNavy),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Print,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Imprimir PDF",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    Button(
                        onClick = {
                            val pdfFile = PdfReportGenerator.generateCollectorDailyReportPdf(context, uiState)
                            PdfReportGenerator.sharePdfViaWhatsApp(
                                context = context,
                                pdfFile = pdfFile,
                                caption = "📊 Informe Diario de Cobrador - $collectorName (${uiState.selectedDate})"
                            )
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = WhatsAppDarkGreen),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PictureAsPdf,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "PDF por WhatsApp",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            // Alerta de Saldo Pendiente en ruta
            if (uiState.summary.branchesPendingCount > 0 && uiState.summary.totalPendingBalance > BigDecimal.ZERO) {
                item {
                    PendingBalanceAlertCard(
                        pendingCount = uiState.summary.branchesPendingCount,
                        totalPending = uiState.summary.totalPendingBalance
                    )
                }
            }

            // Buscador y Filtros
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = uiState.searchQuery,
                        onValueChange = viewModel::setSearchQuery,
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Buscar banca por código o nombre...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (uiState.searchQuery.isNotEmpty()) {
                                IconButton(onClick = { viewModel.setSearchQuery("") }) {
                                    Icon(Icons.Default.Clear, contentDescription = "Limpiar")
                                }
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        singleLine = true
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = uiState.selectedFilter == CollectorReportFilter.ALL,
                                onClick = { viewModel.setFilter(CollectorReportFilter.ALL) },
                                label = { Text("Todas (${uiState.branchItems.size})") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PrimaryBlue.copy(alpha = 0.2f),
                                    selectedLabelColor = PrimaryBlue
                                )
                            )
                        }
                        item {
                            FilterChip(
                                selected = uiState.selectedFilter == CollectorReportFilter.COLLECTED,
                                onClick = { viewModel.setFilter(CollectorReportFilter.COLLECTED) },
                                label = { Text("Cobradas (${uiState.summary.branchesWithCollectionCount})") },
                                leadingIcon = {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = StatusReadyContent, modifier = Modifier.size(16.dp))
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = StatusReadyBg,
                                    selectedLabelColor = StatusReadyContent
                                )
                            )
                        }
                        item {
                            FilterChip(
                                selected = uiState.selectedFilter == CollectorReportFilter.PENDING,
                                onClick = { viewModel.setFilter(CollectorReportFilter.PENDING) },
                                label = { Text("Pendientes (${uiState.summary.branchesPendingCount})") },
                                leadingIcon = {
                                    Icon(Icons.Default.HourglassBottom, contentDescription = null, tint = StatusAlertContent, modifier = Modifier.size(16.dp))
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = StatusAlertBg,
                                    selectedLabelColor = StatusAlertContent
                                )
                            )
                        }
                    }
                }
            }

            // Título de la sección
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Detalle de Bancas Asignadas",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryBlue
                    )
                    Text(
                        text = "${uiState.filteredBranchItems.size} bancas",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.Gray
                    )
                }
            }

            // Lista de Bancas
            if (uiState.filteredBranchItems.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Store, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(40.dp))
                            Text(
                                text = "No hay bancas que coincidan",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            } else {
                items(uiState.filteredBranchItems, key = { it.branch.id }) { item ->
                    BranchReportCard(
                        item = item,
                        onRegisterCollection = { onRegisterCollection(item.branch.id) },
                        onViewReceipt = { collection ->
                            selectedReceiptData = ReceiptData(
                                title = "Comprobante de Cobro",
                                receiptId = collection.id,
                                amount = collection.amount,
                                branch = item.branch,
                                paymentMethod = collection.paymentMethod.label,
                                concept = "Cobro del día ${collection.businessDate}",
                                reference = collection.reference,
                                fullReceiptText = ReceiptManager.buildCollectionReceiptText(
                                    collectionId = collection.id,
                                    branch = item.branch,
                                    amount = collection.amount,
                                    paymentMethod = collection.paymentMethod,
                                    reference = collection.reference,
                                    notes = collection.notes,
                                    previousBalance = item.branch.ownerBalance,
                                    newBalance = (item.branch.ownerBalance - collection.amount).max(BigDecimal.ZERO)
                                )
                            )
                        }
                    )
                }
            }

            // Cobros fuera de ruta (si existen)
            if (uiState.extraCollections.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Cobros Fuera de Ruta Asignada",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFD97706)
                    )
                }
                items(uiState.extraCollections, key = { it.id }) { col ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFBEB))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Cobro #${col.id} (Banca #${col.branchId})", fontWeight = FontWeight.Bold)
                                Text("Método: ${col.paymentMethod.label}", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                            }
                            Text(
                                text = FinancialCalculator.formatCurrency(col.amount),
                                fontWeight = FontWeight.Bold,
                                color = StatusReadyContent,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(30.dp))
            }
        }
    }
}

@Composable
private fun CollectorSelectorCard(
    collectorName: String,
    collectorEmail: String,
    hasMultipleCollectors: Boolean,
    onSwitchClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(DeepNavy, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Person, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = collectorName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (collectorEmail.isNotBlank()) {
                    Text(
                        text = collectorEmail,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.Gray,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (hasMultipleCollectors) {
                OutlinedButton(
                    onClick = onSwitchClick,
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text("Cambiar", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun DateNavigatorCard(
    dateString: String,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onToday: () -> Unit,
    onPickDate: () -> Unit
) {
    val formattedDisplay = remember(dateString) {
        try {
            val parsed = LocalDate.parse(dateString)
            parsed.format(DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM yyyy", Locale("es", "ES")))
                .replaceFirstChar { it.uppercase() }
        } catch (_: Exception) {
            dateString
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onPreviousDay) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Día anterior", tint = PrimaryBlue)
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .clickable { onPickDate() }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = PrimaryBlue, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = dateString,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.Gray,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = formattedDisplay,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onNextDay) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Día siguiente", tint = PrimaryBlue)
                }
                TextButton(
                    onClick = onToday,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text("Hoy", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun ConsolidatedKpiCard(
    summary: com.example.btmcontabilidad.ui.viewmodel.CollectorDailySummary,
    date: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = DeepNavy),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header del total
            Text(
                text = "TOTAL RECAUDADO EN EL DÍA",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White.copy(alpha = 0.7f),
                letterSpacing = 1.sp
            )

            // Cifra principal (Regla 8: propia fila, maxLines = 1, softWrap = false)
            Text(
                text = FinancialCalculator.formatCurrency(summary.totalCollected),
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                maxLines = 1,
                softWrap = false
            )

            HorizontalDivider(color = Color.White.copy(alpha = 0.15f))

            // Fila de Métricas Secundarias
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "COBROS",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.6f),
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${summary.collectionsCount} registros",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                Column {
                    Text(
                        text = "BANCAS ATENDIDAS",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.6f),
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${summary.branchesWithCollectionCount} de ${summary.assignedBranchesCount}",
                        style = MaterialTheme.typography.titleSmall,
                        color = StatusReadyBg,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                if (summary.totalTransfer > BigDecimal.ZERO) {
                    Column {
                        Text(
                            text = "TRANSFERENCIA",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.6f),
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = FinancialCalculator.formatCurrency(summary.totalTransfer),
                            style = MaterialTheme.typography.titleSmall,
                            color = Color(0xFF93C5FD),
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PendingBalanceAlertCard(
    pendingCount: Int,
    totalPending: BigDecimal
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = StatusAlertBg)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(Icons.Default.HourglassBottom, contentDescription = null, tint = StatusAlertContent, modifier = Modifier.size(22.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Saldo pendiente en ruta por cobrar",
                    style = MaterialTheme.typography.labelSmall,
                    color = StatusAlertContent,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${FinancialCalculator.formatCurrency(totalPending)} ($pendingCount ${if (pendingCount == 1) "banca" else "bancas"} sin cobrar hoy)",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = StatusAlertContent,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun BranchReportCard(
    item: BranchDailyCollectionItem,
    onRegisterCollection: () -> Unit,
    onViewReceipt: (com.example.btmcontabilidad.domain.model.Collection) -> Unit
) {
    val branch = item.branch
    val hasCollected = item.hasCollections

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Encabezado de la banca y Badge de estado
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = DeepNavy
                    ) {
                        Text(
                            text = branch.code,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = branch.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (hasCollected) StatusReadyBg else StatusNeutralBg
                ) {
                    Text(
                        text = if (hasCollected) "COBRADO" else "SIN COBRO",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (hasCollected) StatusReadyContent else StatusNeutralContent,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Datos contables según estado
            if (hasCollected) {
                // Monto cobrado en el día (Regla 8: línea destacada propia)
                Column {
                    Text(
                        text = "Recaudado hoy:",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.Gray
                    )
                    Text(
                        text = FinancialCalculator.formatCurrency(item.totalCollected),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = StatusReadyContent,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                // Desglose de cobros del día
                item.collections.forEach { col ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFFF8FAFC), RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "Cobro #${col.id} • ${col.paymentMethod.label}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (!col.reference.isNullOrBlank()) {
                                Text(
                                    text = "Ref: ${col.reference}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.Gray
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = FinancialCalculator.formatCurrency(col.amount),
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                softWrap = false
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            IconButton(
                                onClick = { onViewReceipt(col) },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.Default.Payments, contentDescription = "Ver recibo", tint = PrimaryBlue, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            } else {
                // Sin cobro hoy: mostrar deuda pendiente
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Saldo pendiente a favor del consorcio:",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.Gray
                    )
                    Text(
                        text = FinancialCalculator.formatCurrency(branch.ownerBalance),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (branch.ownerBalance > BigDecimal.ZERO) Color(0xFFDC2626) else Color.Gray,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                OutlinedButton(
                    onClick = onRegisterCollection,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Registrar Cobro para esta banca", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
