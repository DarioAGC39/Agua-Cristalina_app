package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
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
import androidx.core.content.FileProvider
import com.example.data.BossReportSnapshot
import com.example.data.WaterProduct
import com.example.data.formatCop
import com.example.data.formatDayLabel
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val PAGE_WIDTH = 595
private const val PAGE_HEIGHT = 842
private const val MARGIN_X = 32f
private const val CONTENT_WIDTH = PAGE_WIDTH - (MARGIN_X * 2)

object ReportExporter {

    fun generateAccountingPdf(context: Context, snapshot: BossReportSnapshot): File {
        val reportsDir = ensureReportsDir(context)
        val stamp = fileStamp()
        val periodSlug = snapshot.period.name.lowercase(Locale.ROOT)
        val file = File(reportsDir, "agua_cristalina_contabilidad_${periodSlug}_$stamp.pdf")

        val pdf = PdfDocument()
        var pageNumber = 1
        var pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
        var page = pdf.startPage(pageInfo)
        var canvas = page.canvas
        var y = 40f

        val inkDark = Color.rgb(15, 23, 42)       // High-contrast photocopy-friendly ink
        val inkNavy = Color.rgb(14, 58, 102)      // Crisp ledger accent
        val inkMuted = Color.rgb(71, 85, 105)
        val lineGray = Color.rgb(148, 163, 184)
        val fillHeader = Color.rgb(226, 232, 240)
        val fillZebra = Color.rgb(248, 250, 252)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkNavy
            textSize = 17f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkMuted
            textSize = 9.5f
        }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkNavy
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val cellBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkDark
            textSize = 7.8f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val cellText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkDark
            textSize = 7.6f
        }
        val cellMuted = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkMuted
            textSize = 7.4f
        }
        val borderPaint = Paint().apply {
            color = lineGray
            strokeWidth = 0.7f
            style = Paint.Style.STROKE
        }
        val heavyBorder = Paint().apply {
            color = inkDark
            strokeWidth = 1.2f
            style = Paint.Style.STROKE
        }
        val fillPaint = Paint().apply {
            style = Paint.Style.FILL
        }

        val generatedAt = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.forLanguageTag("es-CO"))
            .format(Date())

        fun drawFooter() {
            val footerY = PAGE_HEIGHT - 22f
            canvas.drawLine(MARGIN_X, footerY - 10f, PAGE_WIDTH - MARGIN_X, footerY - 10f, borderPaint)
            canvas.drawText(
                "Agua Cristalina · Libro de Contabilidad (${snapshot.period.label}) · Generado: $generatedAt",
                MARGIN_X,
                footerY,
                cellMuted,
            )
            val pageText = "Página $pageNumber"
            canvas.drawText(
                pageText,
                PAGE_WIDTH - MARGIN_X - cellMuted.measureText(pageText),
                footerY,
                cellMuted,
            )
        }

        fun newPage() {
            drawFooter()
            pdf.finishPage(page)
            pageNumber++
            pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
            page = pdf.startPage(pageInfo)
            canvas = page.canvas
            y = 40f
            canvas.drawText(
                "AGUA CRISTALINA — LIBRO DE CONTABILIDAD (CONT.)",
                MARGIN_X,
                y,
                sectionPaint,
            )
            y += 14f
            canvas.drawLine(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y, heavyBorder)
            y += 14f
        }

        fun ensureSpace(needed: Float) {
            if (y + needed > PAGE_HEIGHT - 44f) newPage()
        }

        fun drawTableRow(
            cols: List<String>,
            widths: FloatArray,
            rowHeight: Float,
            isHeader: Boolean = false,
            isZebra: Boolean = false,
            rightAlignFrom: Int = 1,
        ) {
            ensureSpace(rowHeight + 2f)
            if (isHeader) {
                fillPaint.color = fillHeader
                canvas.drawRect(MARGIN_X, y, MARGIN_X + CONTENT_WIDTH, y + rowHeight, fillPaint)
            } else if (isZebra) {
                fillPaint.color = fillZebra
                canvas.drawRect(MARGIN_X, y, MARGIN_X + CONTENT_WIDTH, y + rowHeight, fillPaint)
            }
            canvas.drawRect(MARGIN_X, y, MARGIN_X + CONTENT_WIDTH, y + rowHeight, borderPaint)

            var cx = MARGIN_X
            val paint = if (isHeader) cellBold else cellText
            val textY = y + (rowHeight / 2f) + 2.8f
            cols.forEachIndexed { idx, rawText ->
                val colW = widths[idx]
                val maxCharsWidth = colW - 6f
                val text = ellipsize(rawText, paint, maxCharsWidth)
                val tx = if (!isHeader && idx >= rightAlignFrom) {
                    cx + colW - 4f - paint.measureText(text)
                } else {
                    cx + 4f
                }
                canvas.drawText(text, tx, textY, paint)
                cx += colW
                if (idx < cols.lastIndex) {
                    canvas.drawLine(cx, y, cx, y + rowHeight, borderPaint)
                }
            }
            y += rowHeight
        }

        // Cover header (photocopy crisp, double line ledger style)
        canvas.drawText("AGUA CRISTALINA", MARGIN_X, y, titlePaint)
        val badgeText = "LIBRO DE CONTABILIDAD"
        canvas.drawText(
            badgeText,
            PAGE_WIDTH - MARGIN_X - sectionPaint.measureText(badgeText),
            y,
            sectionPaint,
        )
        y += 14f
        canvas.drawText(
            "Reporte ejecutivo y contable · Periodo: ${snapshot.period.label} · Emitido: $generatedAt",
            MARGIN_X,
            y,
            subtitlePaint,
        )
        y += 8f
        canvas.drawLine(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y, heavyBorder)
        canvas.drawLine(MARGIN_X, y + 2.5f, PAGE_WIDTH - MARGIN_X, y + 2.5f, borderPaint)
        y += 18f

        // Section 1: Summary KPIs
        canvas.drawText("1. RESUMEN GENERAL DEL PERIODO", MARGIN_X, y, sectionPaint)
        y += 8f
        val kpiWidths = floatArrayOf(CONTENT_WIDTH * 0.62f, CONTENT_WIDTH * 0.38f)
        drawTableRow(listOf("Concepto contable", "Valor / Cantidad"), kpiWidths, 19f, isHeader = true)
        val summaryRows = listOf(
            "Ventas oficina (administrador)" to "${formatCop(snapshot.totalOfficeAmount)} (${snapshot.totalOfficeUnits} und.)",
            "Ventas domiciliarios (efectivo)" to "${formatCop(snapshot.totalDriverCashAmount)} (${snapshot.totalDriverCashUnits} und.)",
            "Entregas empresas con contrato (ref.)" to "${formatCop(snapshot.totalContractAmount)} (${snapshot.totalContractUnits} und.)",
            "MOVIMIENTO TOTAL CONSOLIDADO" to "${formatCop(snapshot.grandTotalRevenue)} (${snapshot.grandTotalUnits} und.)",
            "Costo productos a entregar a empresa" to formatCop(snapshot.totalProductCostToCompany),
            "Alquiler fijo de motos (total periodo)" to formatCop(snapshot.totalMotoRentals),
            "Domicilios de contrato a favor de domiciliarios" to formatCop(snapshot.totalContractFeesToDrivers),
            "Ganancia neta acumulada domiciliarios" to formatCop(snapshot.totalDriverEarnings),
            "Ticket promedio por movimiento" to formatCop(snapshot.averageTicket),
            "Hora pico / Producto líder" to "${snapshot.peakHourLabel} · ${snapshot.topProductName}",
            "Domiciliario con mayor movimiento" to snapshot.topDriverName,
        )
        summaryRows.forEachIndexed { i, (label, value) ->
            drawTableRow(
                cols = listOf(label, value),
                widths = kpiWidths,
                rowHeight = 16.5f,
                isZebra = i % 2 == 1,
                rightAlignFrom = 1,
            )
        }
        y += 16f

        // Section 2: Consolidated product matrix (Admin + Drivers + Contracts)
        ensureSpace(70f)
        canvas.drawText("2. CONSOLIDADO DE PRODUCTOS (OFICINA VS. DOMICILIARIOS)", MARGIN_X, y, sectionPaint)
        y += 8f
        val prodWidths = floatArrayOf(
            CONTENT_WIDTH * 0.28f,
            CONTENT_WIDTH * 0.11f,
            CONTENT_WIDTH * 0.13f,
            CONTENT_WIDTH * 0.12f,
            CONTENT_WIDTH * 0.12f,
            CONTENT_WIDTH * 0.24f,
        )
        drawTableRow(
            listOf("Producto", "Oficina", "Dom. ef.", "Contrato", "Total und.", "Valor total (COP)"),
            prodWidths,
            19f,
            isHeader = true,
        )
        snapshot.productRows.forEachIndexed { i, row ->
            drawTableRow(
                cols = listOf(
                    row.product.title,
                    row.officeQty.toString(),
                    row.driverCashQty.toString(),
                    row.contractQty.toString(),
                    row.totalQty.toString(),
                    formatCop(row.totalAmount),
                ),
                widths = prodWidths,
                rowHeight = 16f,
                isZebra = i % 2 == 1,
                rightAlignFrom = 1,
            )
        }
        drawTableRow(
            cols = listOf(
                "TOTAL GENERAL",
                snapshot.totalOfficeUnits.toString(),
                snapshot.totalDriverCashUnits.toString(),
                snapshot.totalContractUnits.toString(),
                snapshot.grandTotalUnits.toString(),
                formatCop(snapshot.grandTotalRevenue),
            ),
            widths = prodWidths,
            rowHeight = 18f,
            isHeader = true,
            rightAlignFrom = 1,
        )
        y += 16f

        // Section 3: Driver Performance & Settlement
        ensureSpace(70f)
        canvas.drawText("3. RENDIMIENTO Y LIQUIDACIÓN POR DOMICILIARIO", MARGIN_X, y, sectionPaint)
        y += 8f
        val drvWidths = floatArrayOf(
            CONTENT_WIDTH * 0.19f,
            CONTENT_WIDTH * 0.08f,
            CONTENT_WIDTH * 0.08f,
            CONTENT_WIDTH * 0.13f,
            CONTENT_WIDTH * 0.13f,
            CONTENT_WIDTH * 0.10f,
            CONTENT_WIDTH * 0.09f,
            CONTENT_WIDTH * 0.10f,
            CONTENT_WIDTH * 0.10f,
        )
        drawTableRow(
            listOf("Domiciliario", "Ef.", "Cont.", "Venta ef.", "Costo prod.", "Moto", "Dom. c.", "Entregar", "Ganancia"),
            drvWidths,
            19f,
            isHeader = true,
        )
        if (snapshot.driverRows.isEmpty()) {
            drawTableRow(
                listOf("Sin entregas registradas en este periodo", "-", "-", "$0", "$0", "$0", "$0", "$0", "$0"),
                drvWidths,
                16f,
                rightAlignFrom = 1,
            )
        } else {
            snapshot.driverRows.forEachIndexed { i, d ->
                drawTableRow(
                    cols = listOf(
                        d.driverName,
                        d.cashOrdersCount.toString(),
                        d.contractOrdersCount.toString(),
                        compactCop(d.grossCashSales),
                        compactCop(d.productCostOwed),
                        compactCop(d.motoRentalTotal),
                        compactCop(d.contractDeliveryEarnings),
                        compactCop(d.totalToCompany),
                        compactCop(d.driverNetWithContractsAndMoto),
                    ),
                    widths = drvWidths,
                    rowHeight = 16.5f,
                    isZebra = i % 2 == 1,
                    rightAlignFrom = 1,
                )
            }
            y += 6f
            canvas.drawText(
                "Nota: Valores monetarios en tabla expresados en COP (Entregar = Costo prod. + Moto - Dom. contrato).",
                MARGIN_X,
                y,
                cellMuted,
            )
            y += 10f
        }
        y += 8f

        // Section 4: Admin Office Sales Log
        ensureSpace(64f)
        canvas.drawText("4. DETALLE DE VENTAS EN OFICINA (${snapshot.officeSales.size})", MARGIN_X, y, sectionPaint)
        y += 8f
        val offWidths = floatArrayOf(
            CONTENT_WIDTH * 0.16f,
            CONTENT_WIDTH * 0.24f,
            CONTENT_WIDTH * 0.42f,
            CONTENT_WIDTH * 0.18f,
        )
        drawTableRow(listOf("Fecha", "Cliente", "Productos", "Total (COP)"), offWidths, 18f, isHeader = true)
        if (snapshot.officeSales.isEmpty()) {
            drawTableRow(listOf("-", "Sin ventas en oficina", "-", "$0"), offWidths, 16f, rightAlignFrom = 3)
        } else {
            snapshot.officeSales.take(120).forEachIndexed { i, sale ->
                drawTableRow(
                    cols = listOf(
                        formatDayLabel(sale.dayKey),
                        sale.customerName,
                        sale.itemsSummary(),
                        formatCop(sale.totalAmount),
                    ),
                    widths = offWidths,
                    rowHeight = 15.5f,
                    isZebra = i % 2 == 1,
                    rightAlignFrom = 3,
                )
            }
        }
        y += 16f

        // Section 5: Corporate Contract Deliveries Log
        ensureSpace(64f)
        canvas.drawText("5. ENTREGAS A EMPRESAS CON CONTRATO (${snapshot.deliveredContractOrders.size})", MARGIN_X, y, sectionPaint)
        y += 8f
        val conWidths = floatArrayOf(
            CONTENT_WIDTH * 0.15f,
            CONTENT_WIDTH * 0.24f,
            CONTENT_WIDTH * 0.17f,
            CONTENT_WIDTH * 0.28f,
            CONTENT_WIDTH * 0.16f,
        )
        drawTableRow(listOf("Fecha", "Empresa", "Domiciliario", "Productos", "Dom. a favor"), conWidths, 18f, isHeader = true)
        if (snapshot.deliveredContractOrders.isEmpty()) {
            drawTableRow(listOf("-", "Sin entregas de contrato", "-", "-", "$0"), conWidths, 16f, rightAlignFrom = 4)
        } else {
            snapshot.deliveredContractOrders.take(120).forEachIndexed { i, order ->
                drawTableRow(
                    cols = listOf(
                        formatDayLabel(order.dayKey),
                        order.contractCompanyName.ifBlank { order.customerName },
                        order.driverName,
                        order.itemsSummary(),
                        formatCop(order.contractDeliveryFee),
                    ),
                    widths = conWidths,
                    rowHeight = 15.5f,
                    isZebra = i % 2 == 1,
                    rightAlignFrom = 4,
                )
            }
        }
        y += 26f

        // Signature section for physical accounting binder
        ensureSpace(66f)
        val sigWidth = (CONTENT_WIDTH - 40f) / 3f
        val labels = listOf("Firma Administrador", "Revisado por Jefe", "Fecha de archivo")
        labels.forEachIndexed { i, label ->
            val sx = MARGIN_X + i * (sigWidth + 20f)
            canvas.drawLine(sx, y + 24f, sx + sigWidth, y + 24f, heavyBorder)
            canvas.drawText(label, sx, y + 36f, cellBold)
        }

        drawFooter()
        pdf.finishPage(page)

        FileOutputStream(file).use { out ->
            pdf.writeTo(out)
        }
        pdf.close()
        return file
    }

    fun generateExcelCsv(context: Context, snapshot: BossReportSnapshot): File {
        val reportsDir = ensureReportsDir(context)
        val stamp = fileStamp()
        val periodSlug = snapshot.period.name.lowercase(Locale.ROOT)
        val file = File(reportsDir, "agua_cristalina_excel_${periodSlug}_$stamp.csv")

        val sep = ";"
        val sb = StringBuilder()
        // UTF-8 BOM so Microsoft Excel on Windows opens Spanish accents properly
        sb.append('\uFEFF')
        sb.appendLine("AGUA CRISTALINA - REPORTE CONTABLE${sep}Periodo: ${csvEscape(snapshot.period.label)}")
        sb.appendLine()
        sb.appendLine("RESUMEN GENERAL")
        sb.appendLine("Concepto${sep}Valor")
        sb.appendLine("Ventas oficina (Admin)${sep}${snapshot.totalOfficeAmount}")
        sb.appendLine("Unidades oficina${sep}${snapshot.totalOfficeUnits}")
        sb.appendLine("Ventas domiciliarios efectivo${sep}${snapshot.totalDriverCashAmount}")
        sb.appendLine("Unidades domiciliarios efectivo${sep}${snapshot.totalDriverCashUnits}")
        sb.appendLine("Valor ref. contratos${sep}${snapshot.totalContractAmount}")
        sb.appendLine("Unidades contratos${sep}${snapshot.totalContractUnits}")
        sb.appendLine("Total consolidado${sep}${snapshot.grandTotalRevenue}")
        sb.appendLine("Total unidades${sep}${snapshot.grandTotalUnits}")
        sb.appendLine("Costo productos a empresa${sep}${snapshot.totalProductCostToCompany}")
        sb.appendLine("Alquiler fijo motos${sep}${snapshot.totalMotoRentals}")
        sb.appendLine("Domicilios contrato a favor${sep}${snapshot.totalContractFeesToDrivers}")
        sb.appendLine("Ganancia neta domiciliarios${sep}${snapshot.totalDriverEarnings}")
        sb.appendLine("Ticket promedio${sep}${snapshot.averageTicket}")
        sb.appendLine()

        sb.appendLine("CONSOLIDADO POR PRODUCTO")
        sb.appendLine("Producto${sep}Oficina und${sep}Oficina COP${sep}Dom. efectivo und${sep}Dom. efectivo COP${sep}Contrato und${sep}Contrato COP${sep}Total und${sep}Total COP")
        snapshot.productRows.forEach { r ->
            sb.appendLine(
                listOf(
                    csvEscape(r.product.title),
                    r.officeQty,
                    r.officeAmount,
                    r.driverCashQty,
                    r.driverCashAmount,
                    r.contractQty,
                    r.contractAmount,
                    r.totalQty,
                    r.totalAmount,
                ).joinToString(sep)
            )
        }
        sb.appendLine()

        sb.appendLine("RENDIMIENTO Y LIQUIDACION POR DOMICILIARIO")
        val productHeaders = WaterProduct.entries.joinToString(sep) { csvEscape(it.title) }
        sb.appendLine("Domiciliario${sep}Ped. efectivo${sep}Ped. contrato${sep}Dias activos${sep}Total und${sep}Venta efectivo${sep}Costo productos${sep}Alquiler moto${sep}Dom. contratos${sep}Entregar empresa${sep}Ganancia producto${sep}Ganancia neta${sep}$productHeaders")
        snapshot.driverRows.forEach { d ->
            val pQty = WaterProduct.entries.joinToString(sep) { (d.productQuantities[it] ?: 0).toString() }
            sb.appendLine(
                listOf(
                    csvEscape(d.driverName),
                    d.cashOrdersCount,
                    d.contractOrdersCount,
                    d.activeDaysCount,
                    d.totalUnits,
                    d.grossCashSales,
                    d.productCostOwed,
                    d.motoRentalTotal,
                    d.contractDeliveryEarnings,
                    d.totalToCompany,
                    d.driverProductProfit,
                    d.driverNetWithContractsAndMoto,
                    pQty,
                ).joinToString(sep)
            )
        }
        sb.appendLine()

        sb.appendLine("VENTAS EN OFICINA (ADMINISTRADOR)")
        sb.appendLine("Fecha${sep}Cliente${sep}Detalle${sep}Unidades${sep}Total COP${sep}Notas")
        snapshot.officeSales.forEach { s ->
            sb.appendLine(
                listOf(
                    s.dayKey,
                    csvEscape(s.customerName),
                    csvEscape(s.itemsSummary()),
                    s.totalItems,
                    s.totalAmount,
                    csvEscape(s.notes),
                ).joinToString(sep)
            )
        }
        sb.appendLine()

        sb.appendLine("ENTREGAS A EMPRESAS CON CONTRATO")
        sb.appendLine("Fecha${sep}Empresa${sep}Domiciliario${sep}Detalle${sep}Unidades${sep}Valor ref. COP${sep}Domicilio a favor COP${sep}Notas")
        snapshot.deliveredContractOrders.forEach { o ->
            sb.appendLine(
                listOf(
                    o.dayKey,
                    csvEscape(o.contractCompanyName.ifBlank { o.customerName }),
                    csvEscape(o.driverName),
                    csvEscape(o.itemsSummary()),
                    o.totalItems,
                    o.totalAmount,
                    o.contractDeliveryFee,
                    csvEscape(o.notes),
                ).joinToString(sep)
            )
        }

        file.writeText(sb.toString(), Charsets.UTF_8)
        return file
    }

    fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, file.nameWithoutExtension)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }

    fun printPdf(context: Context, pdfFile: File, jobName: String = "Agua Cristalina - Contabilidad") {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback?,
                extras: Bundle?,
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
                callback: WriteResultCallback?,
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
        printManager.print(jobName, adapter, PrintAttributes.Builder().build())
    }

    private fun ensureReportsDir(context: Context): File {
        val dir = File(context.cacheDir, "reports")
        if (!dir.exists()) dir.mkdirs()
        // Keep cache tidy: remove older generated reports beyond 8 files
        dir.listFiles()?.sortedByDescending { it.lastModified() }?.drop(8)?.forEach {
            runCatching { it.delete() }
        }
        return dir
    }

    private fun fileStamp(): String = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())

    private fun compactCop(value: Long): String {
        val sign = if (value < 0) "-" else ""
        val absVal = kotlin.math.abs(value)
        return when {
            absVal >= 1_000_000L -> String.format(Locale.US, "%s$%.1fM", sign, absVal / 1_000_000.0)
            else -> formatCop(value)
        }
    }

    private fun ellipsize(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        var end = text.length
        while (end > 3 && paint.measureText(text.substring(0, end) + "…") > maxWidth) {
            end--
        }
        return if (end <= 3) text.take(3) else text.substring(0, end) + "…"
    }

    private fun csvEscape(value: String): String {
        // Prevent CSV formula injection when opened in Excel
        val safe = if (value.isNotEmpty() && value[0] in charArrayOf('=', '+', '-', '@')) "'$value" else value
        return "\"${safe.replace("\"", "\"\"")}\""
    }
}
