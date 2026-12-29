package com.example.btmcontabilidad.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.btmcontabilidad.data.repository.MoneyDeliveryEntry
import com.example.btmcontabilidad.domain.calculator.FinancialCalculator
import com.example.btmcontabilidad.domain.model.Branch
import com.example.btmcontabilidad.domain.model.DeliveryFundingSource
import com.example.btmcontabilidad.domain.model.LedgerEntry
import com.example.btmcontabilidad.domain.model.LedgerSourceType
import com.example.btmcontabilidad.domain.model.deliveryParts
import com.example.btmcontabilidad.domain.model.isMoneyDelivery
import com.example.btmcontabilidad.ui.theme.DeepNavy
import com.example.btmcontabilidad.ui.theme.PrimaryBlue
import com.example.btmcontabilidad.ui.theme.StatusReadyContent
import com.example.btmcontabilidad.util.ReceiptManager
import java.math.BigDecimal

val WhatsAppGreen = Color(0xFF25D366)
val WhatsAppDarkGreen = Color(0xFF128C7E)

data class ReceiptData(
    val title: String,
    val receiptId: String,
    val amount: BigDecimal,
    val branch: Branch,
    val recipientPhone: String? = branch.ownerPhone ?: branch.phone,
    val previousBalance: BigDecimal? = null,
    val newBalance: BigDecimal? = null,
    val paymentMethod: String? = null,
    val concept: String? = null,
    val reference: String? = null,
    val fundingSource: String? = null,
    val businessDate: String? = null,
    val cancelled: Boolean = false,
    val fullReceiptText: String
)

fun MoneyDeliveryEntry.receiptFor(branch: Branch, cashBoxName: String? = null): ReceiptData {
    val origin = when (fundingSource) {
        DeliveryFundingSource.OTHER_FUNDS -> fundingSource.label
        DeliveryFundingSource.CASH_BOX -> cashBoxName ?: fundingSource.label
    }
    return ReceiptData(
        title = "COMPROBANTE DE ENTREGA",
        receiptId = id.toString(),
        amount = deliveredAmount,
        branch = branch,
        previousBalance = branchBalanceBefore,
        newBalance = branchBalanceAfter,
        concept = reason,
        fundingSource = origin,
        businessDate = businessDate,
        cancelled = cancelled,
        fullReceiptText = ReceiptManager.buildMoneyDeliveryReceiptText(
            deliveryId = id.toString(),
            branch = branch,
            amount = deliveredAmount,
            reason = reason,
            fundingSource = origin,
            businessDate = businessDate,
            cancelled = cancelled,
            notes = notes,
            previousBalance = branchBalanceBefore,
            newBalance = branchBalanceAfter,
            grossAmount = grossAmount.takeIf { it > BigDecimal.ZERO },
            commissionRate = commissionRate.takeIf { it > BigDecimal.ZERO },
            commissionAmount = commissionAmount.takeIf { it > BigDecimal.ZERO }
        )
    )
}

fun LedgerEntry.receiptFor(
    branch: Branch?,
    entries: List<LedgerEntry>,
    deliveries: List<MoneyDeliveryEntry> = emptyList()
): ReceiptData {
    val recipient = branch ?: Branch(
        id = branchId, code = branchCode ?: branchId, name = branchName ?: "Banca $branchId",
        route = "", operatorName = ""
    )
    if (isMoneyDelivery() && reversalOfEntryId == null) {
        val saved = deliveries.firstOrNull { it.id.toString() == sourceId && it.branchId.toString() == branchId }
        if (saved != null) return saved.copy(cancelled = saved.cancelled || reversed).receiptFor(recipient)

        // El libro mayor recibe asientos separados y los presenta del más reciente al más antiguo.
        val deliveryId = sourceId.toLongOrNull()
        val deliveryBranchId = branchId.toLongOrNull()
        if (fundingSource != null && deliveryId != null && deliveryBranchId != null) {
            val parts = deliveryParts(entries)
            return MoneyDeliveryEntry(
                id = deliveryId,
                branchId = deliveryBranchId,
                fundingSource = fundingSource,
                cancelled = parts.any { it.reversed },
                deliveredAmount = parts.sumOf { it.signedAmount }.abs(),
                businessDate = businessDate.substringBefore('T'),
                reason = parts.last().description,
                branchBalanceBefore = parts.first().balanceBefore,
                branchBalanceAfter = parts.last().balanceAfter
            ).receiptFor(recipient)
        }
    }

    return ReceiptData(
        title = when (sourceType) {
            LedgerSourceType.COLLECTION -> "COMPROBANTE DE COBRO"
            LedgerSourceType.MONEY_DELIVERY -> "COMPROBANTE DE ENTREGA"
            LedgerSourceType.ADVANCE -> "COMPROBANTE DE ADELANTO"
            LedgerSourceType.WEEKLY_SETTLEMENT -> "LIQUIDACIÓN SEMANAL"
            LedgerSourceType.MANUAL_RESULT -> "RESULTADO DE OPERACIONES"
            else -> "COMPROBANTE DE MOVIMIENTO"
        },
        receiptId = id,
        amount = signedAmount.abs(),
        branch = recipient,
        previousBalance = balanceBefore,
        newBalance = balanceAfter,
        concept = description,
        businessDate = businessDate.substringBefore('T').takeIf { isMoneyDelivery() },
        cancelled = reversed,
        reference = sourceId,
        fullReceiptText = ReceiptManager.buildLedgerReceiptText(this, branch)
    )
}

@Composable
fun ReceiptDialog(
    receipt: ReceiptData,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .clip(RoundedCornerShape(24.dp)),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header con botón de cerrar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = PrimaryBlue.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = "A & M SPORTS LLC",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryBlue,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            letterSpacing = 1.sp
                        )
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Cerrar",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Ícono de éxito / verificación
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(if (receipt.cancelled) MaterialTheme.colorScheme.errorContainer else Color(0xFFE7F7EE)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (receipt.cancelled) Icons.Default.Close else Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = if (receipt.cancelled) MaterialTheme.colorScheme.error else StatusReadyContent,
                        modifier = Modifier.size(32.dp)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = if (receipt.cancelled) "COMPROBANTE ANULADO" else receipt.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = DeepNavy
                )

                Text(
                    text = "Comprobante #${receipt.receiptId.takeLast(8).uppercase()}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Monto Destacado
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "MONTO",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = FinancialCalculator.formatCurrency(receipt.amount),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = DeepNavy
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Detalle Contable
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ReceiptDetailRow(
                            label = "Banca",
                            value = "${receipt.branch.code} — ${receipt.branch.name}"
                        )

                        val recipientName = receipt.branch.ownerName ?: receipt.branch.operatorName
                        if (!recipientName.isNullOrBlank()) {
                            ReceiptDetailRow(
                                label = "Titular",
                                value = recipientName
                            )
                        }

                        if (!receipt.recipientPhone.isNullOrBlank()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "WhatsApp",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Phone,
                                        contentDescription = null,
                                        tint = WhatsAppDarkGreen,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = receipt.recipientPhone,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = WhatsAppDarkGreen
                                    )
                                }
                            }
                        }

                        if (!receipt.paymentMethod.isNullOrBlank()) {
                            ReceiptDetailRow(
                                label = "Método de Pago",
                                value = receipt.paymentMethod
                            )
                        }

                        if (!receipt.businessDate.isNullOrBlank()) {
                            ReceiptDetailRow(label = "Fecha de entrega", value = receipt.businessDate)
                        }
                        if (!receipt.fundingSource.isNullOrBlank()) {
                            ReceiptDetailRow(label = "Origen del dinero", value = receipt.fundingSource, isHighlight = true)
                        }
                        if (!receipt.concept.isNullOrBlank()) {
                            ReceiptDetailRow(
                                label = "Concepto",
                                value = receipt.concept
                            )
                        }

                        if (!receipt.reference.isNullOrBlank()) {
                            ReceiptDetailRow(
                                label = "Referencia",
                                value = receipt.reference
                            )
                        }

                        if (receipt.previousBalance != null && receipt.newBalance != null) {
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 4.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                            )
                            ReceiptDetailRow(
                                label = "Balance Previo",
                                value = FinancialCalculator.formatCurrency(receipt.previousBalance)
                            )
                            ReceiptDetailRow(
                                label = "Nuevo Balance",
                                value = FinancialCalculator.formatCurrency(receipt.newBalance),
                                isHighlight = true
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Botón Principal: ENVIAR POR WHATSAPP
                Button(
                    onClick = {
                        ReceiptManager.shareViaWhatsApp(
                            context = context,
                            phone = receipt.recipientPhone,
                            messageText = receipt.fullReceiptText
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = WhatsAppGreen,
                        contentColor = Color.White
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = "Enviar por WhatsApp",
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = if (!receipt.recipientPhone.isNullOrBlank()) "Enviar a WhatsApp (${receipt.recipientPhone})" else "Enviar por WhatsApp",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Botón Secundario: Cerrar
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Text(
                        text = "Listo",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun ReceiptDetailRow(
    label: String,
    value: String,
    isHighlight: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            modifier = Modifier.weight(1f).padding(start = 12.dp),
            style = MaterialTheme.typography.bodySmall,
            fontWeight = if (isHighlight) FontWeight.Bold else FontWeight.Medium,
            color = if (isHighlight) DeepNavy else MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End
        )
    }
}
