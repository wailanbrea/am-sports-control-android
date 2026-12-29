package com.example.btmcontabilidad.util

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.btmcontabilidad.domain.calculator.FinancialCalculator
import com.example.btmcontabilidad.domain.model.Branch
import com.example.btmcontabilidad.domain.model.BranchStatus
import com.example.btmcontabilidad.ui.viewmodel.CollectorDailyReportUiState
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PdfReportGenerator {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 28f

    private val COLOR_NAVY = Color.rgb(15, 23, 42)
    private val COLOR_PRIMARY_BLUE = Color.rgb(29, 78, 216)
    private val COLOR_GREEN = Color.rgb(0, 135, 90)
    private val COLOR_RED = Color.rgb(198, 40, 40)
    private val COLOR_AMBER = Color.rgb(180, 83, 9)
    private val COLOR_TEXT_DARK = Color.rgb(30, 41, 59)
    private val COLOR_TEXT_MUTED = Color.rgb(100, 116, 139)
    private val COLOR_ROW_ALT = Color.rgb(248, 250, 252)
    private val COLOR_TABLE_HEADER = Color.rgb(241, 245, 249)
    private val COLOR_BORDER = Color.rgb(226, 232, 240)

    private fun currentDateTime(): String {
        return SimpleDateFormat("dd/MM/yyyy hh:mm a", Locale.forLanguageTag("es-DO")).format(Date())
    }

    private fun fileTimestamp(): String {
        return SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
    }

    private fun ensureReportsDir(context: Context): File {
        val dir = File(context.cacheDir, "reports")
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir
    }

    private fun findActivity(context: Context): Activity? {
        var ctx = context
        while (ctx is ContextWrapper) {
            if (ctx is Activity) return ctx
            ctx = ctx.baseContext
        }
        return null
    }

    /**
     * Abre el diálogo nativo de impresión de Android (PrintManager) con el PDF generado.
     * Permite imprimir en impresoras Wi-Fi/Bluetooth o Guardar como PDF directamente.
     */
    fun printPdfFile(context: Context, pdfFile: File, jobName: String) {
        val activity = findActivity(context)
        val printManager = (activity ?: context).getSystemService(Context.PRINT_SERVICE) as? PrintManager

        if (printManager == null) {
            Toast.makeText(context, "Servicio de impresión no disponible, abriendo opciones para compartir...", Toast.LENGTH_SHORT).show()
            sharePdfGeneral(context, pdfFile, jobName)
            return
        }

        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback?,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback?.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder(pdfFile.name)
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                    .build()
                callback?.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor?,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback?
            ) {
                if (destination == null) {
                    callback?.onWriteFailed("Destino de impresión inválido")
                    return
                }
                try {
                    FileInputStream(pdfFile).use { input ->
                        FileOutputStream(destination.fileDescriptor).use { output ->
                            input.copyTo(output)
                        }
                    }
                    callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback?.onWriteFailed(e.message)
                }
            }
        }

        try {
            printManager.print(jobName, adapter, PrintAttributes.Builder().build())
        } catch (e: Exception) {
            Toast.makeText(context, "No se pudo abrir la impresora, abriendo selector...", Toast.LENGTH_SHORT).show()
            sharePdfGeneral(context, pdfFile, jobName)
        }
    }

    /**
     * Comparte el archivo PDF directamente hacia WhatsApp (o abre el selector de apps si se prefiere elegir).
     */
    fun sharePdfViaWhatsApp(context: Context, pdfFile: File, caption: String) {
        try {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                pdfFile
            )

            val pm = context.packageManager
            val whatsappPackage = listOf("com.whatsapp", "com.whatsapp.w4b").firstOrNull { pkg ->
                try {
                    pm.getPackageInfo(pkg, 0)
                    true
                } catch (_: Exception) {
                    false
                }
            }

            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, caption)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                if (whatsappPackage != null) {
                    setPackage(whatsappPackage)
                }
            }

            val chooser = Intent.createChooser(sendIntent, "Enviar PDF por WhatsApp").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        } catch (e: Exception) {
            sharePdfGeneral(context, pdfFile, caption)
        }
    }

    /**
     * Abre el menú general de Android para compartir o abrir el PDF con cualquier aplicación.
     */
    fun sharePdfGeneral(context: Context, pdfFile: File, title: String) {
        try {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                pdfFile
            )
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, title)
                putExtra(Intent.EXTRA_TEXT, title)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(sendIntent, "Compartir o Imprimir PDF").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        } catch (e: Exception) {
            Toast.makeText(context, "Error al compartir PDF: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    /**
     * 1. Genera el PDF del Informe Diario de Cobrador.
     */
    fun generateCollectorDailyReportPdf(
        context: Context,
        state: CollectorDailyReportUiState
    ): File {
        val collectorName = state.collector?.name ?: "Cobrador #${state.selectedCollectorId}"
        val cleanCollector = collectorName.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val fileName = "informe_cobrador_${cleanCollector}_${state.selectedDate}.pdf"
        val outFile = File(ensureReportsDir(context), fileName)

        val document = PdfDocument()
        try {
            var pageNumber = 1
            var page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
            var canvas = page.canvas
            var y = drawHeader(
                canvas = canvas,
                title = "INFORME DIARIO DE COBRADOR",
                subtitle = "Cobrador: $collectorName  |  Fecha de operación: ${state.selectedDate}",
                rightMeta = "Emitido: ${currentDateTime()}"
            )

            // Tarjetas KPI superiores
            y += 12f
            val boxWidth = (PAGE_WIDTH - MARGIN * 2 - 16f) / 3f
            val boxHeight = 62f

            drawKpiBox(
                canvas = canvas,
                left = MARGIN,
                top = y,
                width = boxWidth,
                height = boxHeight,
                label = "TOTAL RECAUDADO EN EL DÍA",
                value = FinancialCalculator.formatCurrency(state.summary.totalCollected),
                sublabel = "Efec: ${FinancialCalculator.formatCurrency(state.summary.totalCash)} | Transf: ${FinancialCalculator.formatCurrency(state.summary.totalTransfer)}",
                valueColor = COLOR_GREEN
            )

            drawKpiBox(
                canvas = canvas,
                left = MARGIN + boxWidth + 8f,
                top = y,
                width = boxWidth,
                height = boxHeight,
                label = "COBERTURA Y COBROS",
                value = "${state.summary.branchesWithCollectionCount} de ${state.summary.assignedBranchesCount} bancas",
                sublabel = "${state.summary.collectionsCount} cobros registrados hoy",
                valueColor = COLOR_PRIMARY_BLUE
            )

            drawKpiBox(
                canvas = canvas,
                left = MARGIN + (boxWidth + 8f) * 2,
                top = y,
                width = boxWidth,
                height = boxHeight,
                label = "PENDIENTE EN RUTA",
                value = FinancialCalculator.formatCurrency(state.summary.totalPendingBalance),
                sublabel = "${state.summary.branchesPendingCount} bancas pendientes hoy",
                valueColor = if (state.summary.totalPendingBalance > BigDecimal.ZERO) COLOR_RED else COLOR_TEXT_DARK
            )

            y += boxHeight + 18f

            // Título de tabla
            val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textSize = 10.5f
                color = COLOR_NAVY
            }
            canvas.drawText("DESGLOSE DE BANCAS ASIGNADAS (${state.branchItems.size})", MARGIN, y, sectionPaint)
            y += 8f

            val colX = floatArrayOf(
                MARGIN + 6f,        // Código
                MARGIN + 58f,       // Banca / Cliente
                MARGIN + 195f,      // Ruta
                MARGIN + 270f,      // Estado
                MARGIN + 335f,      // Método / Ref
                PAGE_WIDTH - MARGIN - 92f, // Cobrado Hoy (right align)
                PAGE_WIDTH - MARGIN - 6f   // Saldo Pendiente (right align)
            )

            fun drawCollectorTableHeader(c: Canvas, topY: Float): Float {
                val rect = RectF(MARGIN, topY, PAGE_WIDTH - MARGIN, topY + 22f)
                val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_TABLE_HEADER }
                c.drawRoundRect(rect, 4f, 4f, bgPaint)

                val thPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    textSize = 8.2f
                    color = COLOR_NAVY
                }
                val thRightPaint = Paint(thPaint).apply { textAlign = Paint.Align.RIGHT }

                val textY = topY + 14.5f
                c.drawText("CÓDIGO", colX[0], textY, thPaint)
                c.drawText("CLIENTE / BANCA", colX[1], textY, thPaint)
                c.drawText("RUTA", colX[2], textY, thPaint)
                c.drawText("ESTADO", colX[3], textY, thPaint)
                c.drawText("MÉTODO", colX[4], textY, thPaint)
                c.drawText("COBRADO HOY", colX[5], textY, thRightPaint)
                c.drawText("SALDO PEND.", colX[6], textY, thRightPaint)
                return topY + 22f
            }

            y = drawCollectorTableHeader(canvas, y)

            val rowTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = 8.5f
                color = COLOR_TEXT_DARK
            }
            val rowBoldPaint = Paint(rowTextPaint).apply {
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val rowMutedPaint = Paint(rowTextPaint).apply {
                color = COLOR_TEXT_MUTED
                textSize = 8f
            }

            if (state.branchItems.isEmpty()) {
                y += 22f
                canvas.drawText("No hay bancas asignadas a este cobrador.", MARGIN + 8f, y, rowMutedPaint)
                y += 14f
            } else {
                state.branchItems.forEachIndexed { idx, item ->
                    if (y > PAGE_HEIGHT - 75f) {
                        drawFooter(canvas, pageNumber)
                        document.finishPage(page)
                        pageNumber++
                        page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                        canvas = page.canvas
                        y = drawHeader(
                            canvas = canvas,
                            title = "INFORME DIARIO DE COBRADOR (CONT.)",
                            subtitle = "Cobrador: $collectorName  |  Fecha: ${state.selectedDate}",
                            rightMeta = "Pág. $pageNumber"
                        ) + 12f
                        y = drawCollectorTableHeader(canvas, y)
                    }

                    val rowHeight = 22f
                    if (idx % 2 == 1) {
                        val altPaint = Paint().apply { color = COLOR_ROW_ALT }
                        canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + rowHeight, altPaint)
                    }

                    val textY = y + 14.5f
                    canvas.drawText(fitText(item.branch.code, 48f, rowBoldPaint), colX[0], textY, rowBoldPaint)
                    canvas.drawText(fitText(item.branch.name, 130f, rowTextPaint), colX[1], textY, rowTextPaint)
                    canvas.drawText(fitText(item.branch.route.ifBlank { "General" }, 70f, rowMutedPaint), colX[2], textY, rowMutedPaint)

                    val statusPaint = Paint(rowBoldPaint).apply {
                        textSize = 7.8f
                        color = if (item.hasCollections) COLOR_GREEN else COLOR_AMBER
                    }
                    canvas.drawText(if (item.hasCollections) "COBRADO" else "PENDIENTE", colX[3], textY, statusPaint)

                    val methodsLabel = if (item.hasCollections) {
                        item.collections.joinToString(", ") { it.paymentMethod.label }
                    } else {
                        "Sin cobro"
                    }
                    canvas.drawText(fitText(methodsLabel, 75f, rowMutedPaint), colX[4], textY, rowMutedPaint)

                    val collectedPaint = Paint(rowBoldPaint).apply {
                        textAlign = Paint.Align.RIGHT
                        color = if (item.totalCollected > BigDecimal.ZERO) COLOR_GREEN else COLOR_TEXT_MUTED
                    }
                    canvas.drawText(
                        FinancialCalculator.formatCurrency(item.totalCollected),
                        colX[5],
                        textY,
                        collectedPaint
                    )

                    val pendingVal = item.branch.ownerBalance.max(BigDecimal.ZERO)
                    val pendingPaint = Paint(rowBoldPaint).apply {
                        textAlign = Paint.Align.RIGHT
                        color = if (pendingVal > BigDecimal.ZERO) COLOR_RED else COLOR_TEXT_MUTED
                    }
                    canvas.drawText(
                        FinancialCalculator.formatCurrency(pendingVal),
                        colX[6],
                        textY,
                        pendingPaint
                    )

                    val linePaint = Paint().apply {
                        color = COLOR_BORDER
                        strokeWidth = 0.6f
                    }
                    canvas.drawLine(MARGIN, y + rowHeight, PAGE_WIDTH - MARGIN, y + rowHeight, linePaint)
                    y += rowHeight
                }
            }

            // Fila de Totales
            if (y > PAGE_HEIGHT - 80f) {
                drawFooter(canvas, pageNumber)
                document.finishPage(page)
                pageNumber++
                page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                canvas = page.canvas
                y = 40f
            }

            val totalRect = RectF(MARGIN, y + 4f, PAGE_WIDTH - MARGIN, y + 28f)
            val totalBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_NAVY }
            canvas.drawRoundRect(totalRect, 4f, 4f, totalBgPaint)

            val totalLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textSize = 9f
                color = Color.WHITE
            }
            val totalRightPaint = Paint(totalLabelPaint).apply {
                textAlign = Paint.Align.RIGHT
            }

            canvas.drawText("TOTAL CONSOLIDADO DEL DÍA", colX[0], y + 19f, totalLabelPaint)
            canvas.drawText(
                FinancialCalculator.formatCurrency(state.summary.totalCollected),
                colX[5],
                y + 19f,
                totalRightPaint
            )
            canvas.drawText(
                FinancialCalculator.formatCurrency(state.summary.totalPendingBalance),
                colX[6],
                y + 19f,
                totalRightPaint
            )
            y += 40f

            // Cobros fuera de ruta si existen
            if (state.extraCollections.isNotEmpty()) {
                if (y > PAGE_HEIGHT - 100f) {
                    drawFooter(canvas, pageNumber)
                    document.finishPage(page)
                    pageNumber++
                    page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                    canvas = page.canvas
                    y = 40f
                }
                canvas.drawText("COBROS REGISTRADOS FUERA DE RUTA ASIGNADA", MARGIN, y, sectionPaint)
                y += 14f
                state.extraCollections.forEach { extra ->
                    canvas.drawText(
                        "• Cobro #${extra.id} (Banca #${extra.branchId}) - Método: ${extra.paymentMethod.label} - Monto: ${FinancialCalculator.formatCurrency(extra.amount)}",
                        MARGIN + 6f,
                        y,
                        rowTextPaint
                    )
                    y += 15f
                }
            }

            drawFooter(canvas, pageNumber)
            document.finishPage(page)

            FileOutputStream(outFile).use { out ->
                document.writeTo(out)
            }
        } finally {
            document.close()
        }

        return outFile
    }

    /**
     * 2. Genera el PDF de la Lista General de Clientes / Bancas (Directorio sin balances).
     */
    fun generateClientsDirectoryPdf(
        context: Context,
        branches: List<Branch>,
        filterLabel: String = "Todas"
    ): File {
        val fileName = "lista_clientes_bancas_${fileTimestamp()}.pdf"
        val outFile = File(ensureReportsDir(context), fileName)

        val document = PdfDocument()
        try {
            var pageNumber = 1
            var page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
            var canvas = page.canvas

            val activeCount = branches.count { it.status == BranchStatus.ACTIVE }
            val withCollectorCount = branches.count { !it.collectorName.isNullOrBlank() }

            var y = drawHeader(
                canvas = canvas,
                title = "LISTADO GENERAL DE CLIENTES / BANCAS",
                subtitle = "Filtro: $filterLabel  |  Total Clientes: ${branches.size} (Activas: $activeCount)",
                rightMeta = "Emitido: ${currentDateTime()}"
            )

            y += 14f

            val colX = floatArrayOf(
                MARGIN + 6f,        // Código
                MARGIN + 56f,       // Cliente / Banca
                MARGIN + 185f,      // Titular / Operador
                MARGIN + 295f,      // Teléfono
                MARGIN + 375f,      // Ruta
                MARGIN + 440f,      // Cobrador
                PAGE_WIDTH - MARGIN - 6f // Com.% / Estado (right)
            )

            fun drawDirectoryHeader(c: Canvas, topY: Float): Float {
                val rect = RectF(MARGIN, topY, PAGE_WIDTH - MARGIN, topY + 22f)
                val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_TABLE_HEADER }
                c.drawRoundRect(rect, 4f, 4f, bgPaint)

                val thPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    textSize = 8.2f
                    color = COLOR_NAVY
                }
                val thRightPaint = Paint(thPaint).apply { textAlign = Paint.Align.RIGHT }

                val textY = topY + 14.5f
                c.drawText("CÓDIGO", colX[0], textY, thPaint)
                c.drawText("CLIENTE / BANCA", colX[1], textY, thPaint)
                c.drawText("TITULAR / ENCARGADO", colX[2], textY, thPaint)
                c.drawText("TELÉFONO", colX[3], textY, thPaint)
                c.drawText("RUTA", colX[4], textY, thPaint)
                c.drawText("COBRADOR", colX[5], textY, thPaint)
                c.drawText("COM. / EST.", colX[6], textY, thRightPaint)
                return topY + 22f
            }

            y = drawDirectoryHeader(canvas, y)

            val rowTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = 8.4f
                color = COLOR_TEXT_DARK
            }
            val rowBoldPaint = Paint(rowTextPaint).apply {
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val rowMutedPaint = Paint(rowTextPaint).apply {
                color = COLOR_TEXT_MUTED
                textSize = 8f
            }

            branches.forEachIndexed { idx, branch ->
                if (y > PAGE_HEIGHT - 65f) {
                    drawFooter(canvas, pageNumber)
                    document.finishPage(page)
                    pageNumber++
                    page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                    canvas = page.canvas
                    y = drawHeader(
                        canvas = canvas,
                        title = "LISTADO GENERAL DE CLIENTES / BANCAS (CONT.)",
                        subtitle = "Filtro: $filterLabel  |  Total: ${branches.size}",
                        rightMeta = "Pág. $pageNumber"
                    ) + 12f
                    y = drawDirectoryHeader(canvas, y)
                }

                val rowHeight = 22f
                if (idx % 2 == 1) {
                    val altPaint = Paint().apply { color = COLOR_ROW_ALT }
                    canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + rowHeight, altPaint)
                }

                val textY = y + 14.5f
                canvas.drawText(fitText(branch.code, 46f, rowBoldPaint), colX[0], textY, rowBoldPaint)
                canvas.drawText(fitText(branch.name, 122f, rowTextPaint), colX[1], textY, rowTextPaint)

                val contactName = branch.ownerName?.takeIf { it.isNotBlank() }
                    ?: branch.operatorName.ifBlank { "—" }
                canvas.drawText(fitText(contactName, 104f, rowTextPaint), colX[2], textY, rowTextPaint)

                val phoneStr = branch.ownerPhone?.takeIf { it.isNotBlank() }
                    ?: branch.phone?.takeIf { it.isNotBlank() }
                    ?: "—"
                canvas.drawText(fitText(phoneStr, 74f, rowMutedPaint), colX[3], textY, rowMutedPaint)

                canvas.drawText(fitText(branch.route.ifBlank { "General" }, 60f, rowMutedPaint), colX[4], textY, rowMutedPaint)

                val collectorStr = branch.collectorName?.takeIf { it.isNotBlank() } ?: "Sin asignar"
                canvas.drawText(fitText(collectorStr, 72f, rowMutedPaint), colX[5], textY, rowMutedPaint)

                val commStr = "${branch.commissionRate.stripTrailingZeros().toPlainString()}%"
                val statusStr = if (branch.status == BranchStatus.ACTIVE) "Activa" else "Inact."
                val rightPaint = Paint(rowBoldPaint).apply {
                    textAlign = Paint.Align.RIGHT
                    textSize = 7.8f
                    color = if (branch.status == BranchStatus.ACTIVE) COLOR_PRIMARY_BLUE else COLOR_TEXT_MUTED
                }
                canvas.drawText("$commStr · $statusStr", colX[6], textY, rightPaint)

                val linePaint = Paint().apply {
                    color = COLOR_BORDER
                    strokeWidth = 0.6f
                }
                canvas.drawLine(MARGIN, y + rowHeight, PAGE_WIDTH - MARGIN, y + rowHeight, linePaint)
                y += rowHeight
            }

            // Resumen al pie
            y += 14f
            if (y < PAGE_HEIGHT - 45f) {
                canvas.drawText(
                    "Resumen: ${branches.size} clientes listados  |  $activeCount activas  |  $withCollectorCount con cobrador asignado.",
                    MARGIN,
                    y,
                    rowBoldPaint
                )
            }

            drawFooter(canvas, pageNumber)
            document.finishPage(page)

            FileOutputStream(outFile).use { out ->
                document.writeTo(out)
            }
        } finally {
            document.close()
        }

        return outFile
    }

    /**
     * 3. Genera el PDF de la Lista de Clientes / Bancas CON SUS BALANCES.
     */
    fun generateClientsBalancesPdf(
        context: Context,
        branches: List<Branch>,
        filterLabel: String = "Todas"
    ): File {
        val fileName = "clientes_con_balances_${fileTimestamp()}.pdf"
        val outFile = File(ensureReportsDir(context), fileName)

        val totalOwnerBalance = branches.fold(BigDecimal.ZERO) { acc, b -> acc.add(b.ownerBalance) }
        val totalOperatingDeficit = branches.fold(BigDecimal.ZERO) { acc, b -> acc.add(b.operatingDeficit) }
        val totalNetBalance = branches.fold(BigDecimal.ZERO) { acc, b -> acc.add(b.currentBalance) }

        val document = PdfDocument()
        try {
            var pageNumber = 1
            var page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
            var canvas = page.canvas

            var y = drawHeader(
                canvas = canvas,
                title = "REPORTE DE CLIENTES / BANCAS CON BALANCES",
                subtitle = "Filtro: $filterLabel  |  Clientes incluidos: ${branches.size}",
                rightMeta = "Emitido: ${currentDateTime()}"
            )

            // Tarjetas KPI de Balances Generales
            y += 12f
            val boxWidth = (PAGE_WIDTH - MARGIN * 2 - 16f) / 3f
            val boxHeight = 58f

            drawKpiBox(
                canvas = canvas,
                left = MARGIN,
                top = y,
                width = boxWidth,
                height = boxHeight,
                label = "A FAVOR DEL PROPIETARIO",
                value = FinancialCalculator.formatCurrency(totalOwnerBalance),
                sublabel = "${branches.count { it.ownerBalance > BigDecimal.ZERO }} clientes por cobrar",
                valueColor = COLOR_PRIMARY_BLUE
            )

            drawKpiBox(
                canvas = canvas,
                left = MARGIN + boxWidth + 8f,
                top = y,
                width = boxWidth,
                height = boxHeight,
                label = "DÉFICIT OPERATIVO",
                value = FinancialCalculator.formatCurrency(totalOperatingDeficit),
                sublabel = "${branches.count { it.operatingDeficit > BigDecimal.ZERO }} clientes con déficit",
                valueColor = COLOR_RED
            )

            drawKpiBox(
                canvas = canvas,
                left = MARGIN + (boxWidth + 8f) * 2,
                top = y,
                width = boxWidth,
                height = boxHeight,
                label = "BALANCE NETO TOTAL",
                value = FinancialCalculator.formatCurrency(totalNetBalance),
                sublabel = "Saldo consolidado de cartera",
                valueColor = if (totalNetBalance >= BigDecimal.ZERO) COLOR_GREEN else COLOR_RED
            )

            y += boxHeight + 16f

            val colX = floatArrayOf(
                MARGIN + 6f,        // Código
                MARGIN + 54f,       // Cliente / Banca
                MARGIN + 185f,      // Ruta / Cobrador
                MARGIN + 290f,      // Estado
                PAGE_WIDTH - MARGIN - 150f, // A Favor Prop. (right align)
                PAGE_WIDTH - MARGIN - 76f,  // Déficit Op. (right align)
                PAGE_WIDTH - MARGIN - 6f    // Balance Neto (right align)
            )

            fun drawBalancesTableHeader(c: Canvas, topY: Float): Float {
                val rect = RectF(MARGIN, topY, PAGE_WIDTH - MARGIN, topY + 22f)
                val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_TABLE_HEADER }
                c.drawRoundRect(rect, 4f, 4f, bgPaint)

                val thPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    textSize = 8f
                    color = COLOR_NAVY
                }
                val thRightPaint = Paint(thPaint).apply { textAlign = Paint.Align.RIGHT }

                val textY = topY + 14.5f
                c.drawText("CÓDIGO", colX[0], textY, thPaint)
                c.drawText("CLIENTE / BANCA", colX[1], textY, thPaint)
                c.drawText("RUTA / COBRADOR", colX[2], textY, thPaint)
                c.drawText("ESTADO", colX[3], textY, thPaint)
                c.drawText("A FAVOR PROP.", colX[4], textY, thRightPaint)
                c.drawText("DÉFICIT OP.", colX[5], textY, thRightPaint)
                c.drawText("SALDO NETO", colX[6], textY, thRightPaint)
                return topY + 22f
            }

            y = drawBalancesTableHeader(canvas, y)

            val rowTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = 8.3f
                color = COLOR_TEXT_DARK
            }
            val rowBoldPaint = Paint(rowTextPaint).apply {
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val rowMutedPaint = Paint(rowTextPaint).apply {
                color = COLOR_TEXT_MUTED
                textSize = 7.8f
            }

            branches.forEachIndexed { idx, branch ->
                if (y > PAGE_HEIGHT - 75f) {
                    drawFooter(canvas, pageNumber)
                    document.finishPage(page)
                    pageNumber++
                    page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                    canvas = page.canvas
                    y = drawHeader(
                        canvas = canvas,
                        title = "REPORTE DE CLIENTES CON BALANCES (CONT.)",
                        subtitle = "Filtro: $filterLabel  |  Clientes: ${branches.size}",
                        rightMeta = "Pág. $pageNumber"
                    ) + 12f
                    y = drawBalancesTableHeader(canvas, y)
                }

                val rowHeight = 22f
                if (idx % 2 == 1) {
                    val altPaint = Paint().apply { color = COLOR_ROW_ALT }
                    canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + rowHeight, altPaint)
                }

                val textY = y + 14.5f
                canvas.drawText(fitText(branch.code, 44f, rowBoldPaint), colX[0], textY, rowBoldPaint)
                canvas.drawText(fitText(branch.name, 125f, rowTextPaint), colX[1], textY, rowTextPaint)

                val routeAndCollector = buildString {
                    append(branch.route.ifBlank { "General" })
                    if (!branch.collectorName.isNullOrBlank()) {
                        append(" · ${branch.collectorName}")
                    }
                }
                canvas.drawText(fitText(routeAndCollector, 100f, rowMutedPaint), colX[2], textY, rowMutedPaint)

                val (statusLabel, statusColor) = when {
                    branch.status == BranchStatus.INACTIVE -> "Inactiva" to COLOR_TEXT_MUTED
                    branch.operatingDeficit > BigDecimal.ZERO && branch.ownerBalance > BigDecimal.ZERO -> "Mixta" to COLOR_AMBER
                    branch.operatingDeficit > BigDecimal.ZERO -> "Déficit" to COLOR_RED
                    branch.ownerBalance > BigDecimal.ZERO -> "Por cobrar" to COLOR_PRIMARY_BLUE
                    else -> "Saldada" to COLOR_GREEN
                }
                val statusPaint = Paint(rowBoldPaint).apply {
                    textSize = 7.8f
                    color = statusColor
                }
                canvas.drawText(statusLabel, colX[3], textY, statusPaint)

                val ownerPaint = Paint(rowBoldPaint).apply {
                    textAlign = Paint.Align.RIGHT
                    textSize = 8.1f
                    color = if (branch.ownerBalance > BigDecimal.ZERO) COLOR_PRIMARY_BLUE else COLOR_TEXT_MUTED
                }
                canvas.drawText(
                    FinancialCalculator.formatCurrency(branch.ownerBalance),
                    colX[4],
                    textY,
                    ownerPaint
                )

                val deficitPaint = Paint(rowBoldPaint).apply {
                    textAlign = Paint.Align.RIGHT
                    textSize = 8.1f
                    color = if (branch.operatingDeficit > BigDecimal.ZERO) COLOR_RED else COLOR_TEXT_MUTED
                }
                canvas.drawText(
                    FinancialCalculator.formatCurrency(branch.operatingDeficit),
                    colX[5],
                    textY,
                    deficitPaint
                )

                val netVal = FinancialCalculator.roundMoney(branch.currentBalance)
                val netPaint = Paint(rowBoldPaint).apply {
                    textAlign = Paint.Align.RIGHT
                    textSize = 8.2f
                    color = when {
                        netVal > BigDecimal.ZERO -> COLOR_GREEN
                        netVal < BigDecimal.ZERO -> COLOR_RED
                        else -> COLOR_TEXT_DARK
                    }
                }
                canvas.drawText(
                    FinancialCalculator.formatCurrency(netVal),
                    colX[6],
                    textY,
                    netPaint
                )

                val linePaint = Paint().apply {
                    color = COLOR_BORDER
                    strokeWidth = 0.6f
                }
                canvas.drawLine(MARGIN, y + rowHeight, PAGE_WIDTH - MARGIN, y + rowHeight, linePaint)
                y += rowHeight
            }

            // Fila de Totales Generales
            if (y > PAGE_HEIGHT - 80f) {
                drawFooter(canvas, pageNumber)
                document.finishPage(page)
                pageNumber++
                page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                canvas = page.canvas
                y = 40f
            }

            val totalRect = RectF(MARGIN, y + 4f, PAGE_WIDTH - MARGIN, y + 28f)
            val totalBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_NAVY }
            canvas.drawRoundRect(totalRect, 4f, 4f, totalBgPaint)

            val totalLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textSize = 8.5f
                color = Color.WHITE
            }
            val totalRightPaint = Paint(totalLabelPaint).apply {
                textAlign = Paint.Align.RIGHT
            }

            canvas.drawText("TOTALES GENERALES (${branches.size} CLIENTES)", colX[0], y + 19f, totalLabelPaint)
            canvas.drawText(
                FinancialCalculator.formatCurrency(totalOwnerBalance),
                colX[4],
                y + 19f,
                totalRightPaint
            )
            canvas.drawText(
                FinancialCalculator.formatCurrency(totalOperatingDeficit),
                colX[5],
                y + 19f,
                totalRightPaint
            )
            canvas.drawText(
                FinancialCalculator.formatCurrency(totalNetBalance),
                colX[6],
                y + 19f,
                totalRightPaint
            )

            drawFooter(canvas, pageNumber)
            document.finishPage(page)

            FileOutputStream(outFile).use { out ->
                document.writeTo(out)
            }
        } finally {
            document.close()
        }

        return outFile
    }

    private fun drawHeader(
        canvas: Canvas,
        title: String,
        subtitle: String,
        rightMeta: String
    ): Float {
        val headerRect = RectF(MARGIN, 24f, PAGE_WIDTH - MARGIN, 86f)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_NAVY }
        canvas.drawRoundRect(headerRect, 8f, 8f, bgPaint)

        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = 8f
            color = Color.rgb(147, 197, 253)
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = 14f
            color = Color.WHITE
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 9f
            color = Color.rgb(226, 232, 240)
        }
        val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 8f
            color = Color.rgb(203, 213, 225)
            textAlign = Paint.Align.RIGHT
        }

        canvas.drawText("BTM CONTABILIDAD DE BANCAS", MARGIN + 14f, 40f, brandPaint)
        canvas.drawText(rightMeta, PAGE_WIDTH - MARGIN - 14f, 40f, metaPaint)
        canvas.drawText(title, MARGIN + 14f, 58f, titlePaint)
        canvas.drawText(subtitle, MARGIN + 14f, 74f, subPaint)

        return 86f
    }

    private fun drawKpiBox(
        canvas: Canvas,
        left: Float,
        top: Float,
        width: Float,
        height: Float,
        label: String,
        value: String,
        sublabel: String,
        valueColor: Int
    ) {
        val rect = RectF(left, top, left + width, top + height)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_ROW_ALT }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_BORDER
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        canvas.drawRoundRect(rect, 6f, 6f, bgPaint)
        canvas.drawRoundRect(rect, 6f, 6f, borderPaint)

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = 7.2f
            color = COLOR_TEXT_MUTED
        }
        val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = 12f
            color = valueColor
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 7.2f
            color = COLOR_TEXT_MUTED
        }

        canvas.drawText(fitText(label, width - 16f, labelPaint), left + 8f, top + 15f, labelPaint)
        canvas.drawText(fitText(value, width - 16f, valPaint), left + 8f, top + 34f, valPaint)
        canvas.drawText(fitText(sublabel, width - 16f, subPaint), left + 8f, top + 49f, subPaint)
    }

    private fun drawFooter(canvas: Canvas, pageNumber: Int) {
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 8f
            color = COLOR_TEXT_MUTED
        }
        val rightPaint = Paint(footerPaint).apply {
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawLine(MARGIN, PAGE_HEIGHT - 34f, PAGE_WIDTH - MARGIN, PAGE_HEIGHT - 34f, Paint().apply {
            color = COLOR_BORDER
            strokeWidth = 0.8f
        })
        canvas.drawText("BTM Contabilidad de Bancas · Reporte Oficial", MARGIN, PAGE_HEIGHT - 20f, footerPaint)
        canvas.drawText("Página $pageNumber", PAGE_WIDTH - MARGIN, PAGE_HEIGHT - 20f, rightPaint)
    }

    private fun fitText(text: String, maxWidth: Float, paint: Paint): String {
        if (paint.measureText(text) <= maxWidth) return text
        var truncated = text
        while (truncated.length > 3 && paint.measureText("$truncated…") > maxWidth) {
            truncated = truncated.dropLast(1)
        }
        return "$truncated…"
    }
}
