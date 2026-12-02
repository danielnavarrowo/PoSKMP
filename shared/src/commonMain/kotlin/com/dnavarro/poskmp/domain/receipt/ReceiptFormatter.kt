package com.dnavarro.poskmp.domain.receipt

import com.dnavarro.poskmp.domain.model.AguinaldoQuote
import com.dnavarro.poskmp.domain.model.ReceiptAlignment
import com.dnavarro.poskmp.domain.model.ReceiptDocument
import com.dnavarro.poskmp.domain.model.ReceiptItem
import com.dnavarro.poskmp.domain.model.ReceiptLine
import com.dnavarro.poskmp.domain.model.ReceiptSettings
import com.dnavarro.poskmp.domain.model.Sale
import com.dnavarro.poskmp.domain.model.SaleItem
import com.dnavarro.poskmp.util.currentTimeMillis
import com.dnavarro.poskmp.util.formatEpochMillisToDateTime
import com.dnavarro.poskmp.util.formatPrice
import kotlin.math.roundToInt
import kotlin.math.roundToLong

object ReceiptFormatter {
    fun createFromSale(
        sale: Sale,
        items: List<SaleItem>,
        customerName: String? = null,
        settings: ReceiptSettings
    ): ReceiptDocument {
        val receiptItems = items.map { item ->
            ReceiptItem(
                name = item.productNombre,
                quantity = item.cantidad,
                unitPrice = item.precioUnitario,
                subtotal = item.subtotal,
                isWeightBased = item.cantidad % 1.0 != 0.0,
                originalUnitPrice = item.precioUnitario,
                isWholesale = item.esMayoreo,
                isDelivery = item.esDelivery
            )
        }
        return create(
            folio = sale.folio,
            createdAt = sale.createdAt,
            items = receiptItems,
            total = sale.total,
            paid = sale.pagoCon,
            change = sale.cambio,
            paymentMethod = sale.metodoPago,
            customerName = customerName,
            settings = settings,
            overrideTotalPieces = sale.totalItems,
            overrideTotalOriginal = sale.totalOriginal,
            montoEfectivo = sale.montoEfectivo,
            montoTarjeta = sale.montoTarjeta,
            montoTransferencia = sale.montoTransferencia,
            montoCredito = sale.montoCredito
        )
    }

    fun create(
        folio: Long,
        createdAt: Long,
        items: List<ReceiptItem>,
        total: Double,
        paid: Double,
        change: Double,
        paymentMethod: String,
        customerName: String?,
        settings: ReceiptSettings,
        overrideTotalPieces: Double? = null,
        overrideTotalOriginal: Double? = null,
        montoEfectivo: Double = 0.0,
        montoTarjeta: Double = 0.0,
        montoTransferencia: Double = 0.0,
        montoCredito: Double = 0.0
    ): ReceiptDocument {
        val width = computeCharWidth(settings)
        val builder = ReceiptLineBuilder(width = width, truncateTwoColumnText = false)
        val lines = builder.lines

        // 1. Store Header
        settings.storeName.trim().takeIf { it.isNotEmpty() }?.let { builder.centered(it, emphasized = true) }
        settings.storeAddress.trim().takeIf { it.isNotEmpty() }?.let { builder.centered(it) }
        settings.storePhone.trim().takeIf { it.isNotEmpty() }?.let { builder.centered("Tel. $it") }
        if (lines.isNotEmpty()) lines += ReceiptLine("")

        // 2. Receipt metadata
        builder.centered("TICKET DE COMPRA", emphasized = true)
        val folioDisplay = if (settings.terminalPrefix.isNotBlank()) "${settings.terminalPrefix}-$folio" else folio.toString()
        builder.keyValue("Folio", folioDisplay, emphasized = true)
        builder.keyValue("Fecha", formatEpochMillisToDateTime(createdAt))
        customerName?.trim()?.takeIf { it.isNotEmpty() }?.let { builder.keyValue("Cliente", it) }
        builder.separator()

        // 3. Items List
        items.forEach { item ->
            val displayName = item.name.trim().ifEmpty { "Producto" }
            val quantity = formatQuantity(item.quantity, item.isWeightBased)
            val fullLeftText = "$quantity $displayName"
            val priceText = "$${item.subtotal.toString().formatPrice()}"

            val maxLeftWidth = (width - priceText.length - 1).coerceAtLeast(1)
            val leftText = fullLeftText.take(maxLeftWidth)
            val space = (width - leftText.length - priceText.length).coerceAtLeast(1)

            lines += ReceiptLine(
                text = leftText + " ".repeat(space) + priceText,
                alignment = ReceiptAlignment.LEFT,
                leftText = fullLeftText,
                rightText = priceText
            )
        }

        builder.separator()

        // 4. Products and Pieces count
        val totalProducts = items.size
        val totalPieces = overrideTotalPieces ?: items.sumOf { if (it.isWeightBased) 1.0 else it.quantity }
        val formattedPieces = if (totalPieces % 1.0 == 0.0) {
            totalPieces.toInt().toString()
        } else {
            ((totalPieces * 1000.0).roundToInt() / 1000.0).toString()
        }
        builder.twoColumn("Artículos: $totalProducts", "Piezas: $formattedPieces")

        // 5. Wholesale / Discount Summary (if any)
        val totalWithoutDiscount = overrideTotalOriginal ?: items.sumOf { it.originalUnitPrice * it.quantity }
        val hasDiscount = items.any { item -> item.isWholesale || item.originalUnitPrice > item.unitPrice + 0.001 } ||
                (totalWithoutDiscount > total + 0.001)

        if (hasDiscount) {
            builder.separator()
            builder.twoColumn("Total sin desc:", money(totalWithoutDiscount))
            val savings = (totalWithoutDiscount - total).coerceAtLeast(0.0)
            if (savings > 0.001) {
                builder.twoColumn("Ahorro:", money(savings))
            }
        }

        // 6. Total
        builder.separator()
        builder.twoColumn("TOTAL", totalText(total), emphasized = true)

        // 7. Payment breakdown
        builder.twoColumn("Pago", paymentMethod)
        if (paymentMethod == "MIXTO") {
            if (montoEfectivo > 0.0) builder.twoColumn("  Efectivo", money(montoEfectivo))
            if (montoTarjeta > 0.0) builder.twoColumn("  Tarjeta", money(montoTarjeta))
            if (montoTransferencia > 0.0) builder.twoColumn("  Transferencia", money(montoTransferencia))
            if (montoCredito > 0.0) builder.twoColumn("  Crédito", money(montoCredito))
        }
        if (paid > 0.0) builder.twoColumn("Recibido", money(paid))
        if (change > 0.0) builder.twoColumn("Cambio", money(change), emphasized = true)

        // 8. Footer
        settings.footerMessage.trim().takeIf { it.isNotEmpty() }?.let {
            lines += ReceiptLine("")
            builder.centered(it)
        }
        repeat(settings.feedLines.coerceIn(0, 10)) { lines += ReceiptLine("") }

        return ReceiptDocument(
            folio = folio,
            createdAt = createdAt,
            lines = lines,
            paperWidthMm = settings.paperWidthMm.coerceIn(55, 105),
            printerType = settings.printerType,
            printerId = settings.printerId,
            fontFamily = settings.fontFamily,
            fontSize = settings.fontSize.coerceIn(8, 32),
            feedLines = settings.feedLines.coerceIn(0, 10),
            openCashDrawer = settings.openCashDrawerOnCashSale
        )
    }

    fun createAguinaldoQuote(
        quote: AguinaldoQuote,
        settings: ReceiptSettings,
        createdAt: Long = currentTimeMillis(),
        missingProductLabel: String = "Producto no disponible"
    ): ReceiptDocument {
        val width = computeCharWidth(settings)
        val builder = ReceiptLineBuilder(width = width, truncateTwoColumnText = true)
        val lines = builder.lines

        // 1. Store Header
        settings.storeName.trim().takeIf { it.isNotEmpty() }?.let { builder.centered(it, emphasized = true) }
        settings.storeAddress.trim().takeIf { it.isNotEmpty() }?.let { builder.centered(it) }
        settings.storePhone.trim().takeIf { it.isNotEmpty() }?.let { builder.centered("Tel. $it") }
        if (lines.isNotEmpty()) lines += ReceiptLine("")

        // 2. Title & Metadata
        builder.centered("COTIZACIÓN DE AGUINALDOS", emphasized = true)
        builder.wrapped("Fecha: ${formatEpochMillisToDateTime(createdAt)}")
        val aguinaldoName = quote.aguinaldo.aguinaldo.name.trim().ifEmpty { "Aguinaldo" }
        wrap("Aguinaldo: $aguinaldoName", width).forEachIndexed { index, part ->
            lines += ReceiptLine(part, ReceiptAlignment.LEFT, emphasized = index == 0)
        }
        builder.twoColumn("Cantidad:", "${quote.quantity}")
        builder.twoColumn("Precio unitario:", money(quote.unitPrice))
        builder.separator()

        // 3. Itemized Breakdown
        builder.centered("PRODUCTOS Y PIEZAS", emphasized = true)
        quote.lines.forEachIndexed { index, line ->
            val isMissing = quote.aguinaldo.items.getOrNull(index)?.isProductMissing == true
            val displayName = if (isMissing) {
                missingProductLabel
            } else {
                line.productName.trim().ifEmpty { missingProductLabel }
            }
            builder.wrapped("${index + 1}. $displayName")

            val pzaAg = formatCount(line.piecesPerAguinaldo)
            val totalPzas = formatCount(line.totalPiecesRequired)
            builder.twoColumn("  $pzaAg pza/ag", "Total: $totalPzas pzas")
        }

        // 4. Totals & Summary
        builder.separator()
        val totalPiecesPerAguinaldo = quote.lines.sumOf { it.piecesPerAguinaldo }
        builder.twoColumn(
            "Productos: ${quote.lines.size}",
            "Pzas/ag: ${formatCount(totalPiecesPerAguinaldo)}"
        )
        builder.twoColumn("Aguinaldos:", "${quote.quantity}")
        builder.twoColumn("Precio c/u:", money(quote.unitPrice))
        builder.separator()
        builder.twoColumn("TOTAL A COBRAR", money(quote.totalAmount), emphasized = true)

        // 5. Footer & Feed
        settings.footerMessage.trim().takeIf { it.isNotEmpty() }?.let {
            lines += ReceiptLine("")
            builder.centered(it)
        }
        repeat(settings.feedLines.coerceIn(0, 10)) { lines += ReceiptLine("") }

        return ReceiptDocument(
            folio = 0L,
            createdAt = createdAt,
            lines = lines,
            paperWidthMm = settings.paperWidthMm.coerceIn(55, 105),
            printerType = settings.printerType,
            printerId = settings.printerId,
            fontFamily = settings.fontFamily,
            fontSize = settings.fontSize.coerceIn(8, 32),
            feedLines = settings.feedLines.coerceIn(0, 10),
            openCashDrawer = false
        )
    }

    fun formatAguinaldoQuotePlainText(
        quote: AguinaldoQuote,
        settings: ReceiptSettings,
        createdAt: Long = currentTimeMillis(),
        missingProductLabel: String = "Producto no disponible"
    ): String = buildString {
        val hasHeader = listOf(settings.storeName, settings.storeAddress, settings.storePhone)
            .any { it.isNotBlank() }
        settings.storeName.trim().takeIf { it.isNotEmpty() }?.let { appendLine(it) }
        settings.storeAddress.trim().takeIf { it.isNotEmpty() }?.let { appendLine(it) }
        settings.storePhone.trim().takeIf { it.isNotEmpty() }?.let { appendLine("Tel. $it") }
        if (hasHeader) appendLine()

        val aguinaldoName = quote.aguinaldo.aguinaldo.name.trim().ifEmpty { "Aguinaldo" }
        appendLine("COTIZACIÓN DE AGUINALDOS")
        appendLine("Fecha: ${formatEpochMillisToDateTime(createdAt)}")
        appendLine("Aguinaldo: $aguinaldoName")
        appendLine("Cantidad: ${quote.quantity}")
        appendLine("Precio unitario: ${money(quote.unitPrice)}")
        appendLine("--------------------------------")
        appendLine("Productos y piezas:")
        quote.lines.forEachIndexed { index, line ->
            val isMissing = quote.aguinaldo.items.getOrNull(index)?.isProductMissing == true
            val displayName = if (isMissing) {
                missingProductLabel
            } else {
                line.productName.trim().ifEmpty { missingProductLabel }
            }
            val pzaAg = formatCount(line.piecesPerAguinaldo)
            val totalPzas = formatCount(line.totalPiecesRequired)
            appendLine("- $displayName: $pzaAg pza/aguinaldo (Total: $totalPzas pzas)")
        }
        appendLine("--------------------------------")
        val totalPiecesPerAguinaldo = quote.lines.sumOf { it.piecesPerAguinaldo }
        appendLine("Productos: ${quote.lines.size} • Pzas/aguinaldo: ${formatCount(totalPiecesPerAguinaldo)}")
        appendLine("TOTAL A COBRAR: ${money(quote.totalAmount)}")
        settings.footerMessage.trim().takeIf { it.isNotEmpty() }?.let {
            appendLine()
            append(it)
        }
    }.trimEnd()

    private fun computeCharWidth(settings: ReceiptSettings): Int {
        val baseCharsPer80mm = when {
            settings.fontSize >= 25 -> 16
            settings.fontSize >= 19 -> 24
            settings.fontSize in 14..18 -> 32
            settings.fontSize <= 9 -> 64
            else -> 48
        }
        return ((settings.paperWidthMm * baseCharsPer80mm) / 80).coerceIn(12, 80)
    }

    private class ReceiptLineBuilder(
        private val width: Int,
        private val truncateTwoColumnText: Boolean
    ) {
        val lines = mutableListOf<ReceiptLine>()

        fun centered(text: String, emphasized: Boolean = false) {
            wrap(text, width).forEach { lines += ReceiptLine(it, ReceiptAlignment.CENTER, emphasized) }
        }

        fun wrapped(text: String, emphasized: Boolean = false) {
            wrap(text, width).forEach { lines += ReceiptLine(it, ReceiptAlignment.LEFT, emphasized) }
        }

        fun keyValue(label: String, value: String, emphasized: Boolean = false) {
            val separator = " $label: "
            val available = (width - separator.length).coerceAtLeast(1)
            val valueText = value.take(available)
            lines += ReceiptLine(
                separator.trimStart() + valueText,
                ReceiptAlignment.LEFT,
                emphasized
            )
        }

        fun twoColumn(left: String, right: String, emphasized: Boolean = false) {
            if (!truncateTwoColumnText) {
                val space = (width - left.length - right.length).coerceAtLeast(1)
                lines += ReceiptLine(
                    text = left + " ".repeat(space) + right,
                    alignment = ReceiptAlignment.LEFT,
                    emphasized = emphasized,
                    leftText = left,
                    rightText = right
                )
                return
            }

            val cleanLeft = left.replace("\r\n", " ").replace('\r', ' ').replace('\n', ' ').trim()
            val cleanRight = right.replace("\r\n", " ").replace('\r', ' ').replace('\n', ' ').trim()

            if (cleanLeft.length + 1 + cleanRight.length <= width) {
                lines += ReceiptLine(
                    text = "$cleanLeft${" ".repeat(width - cleanLeft.length - cleanRight.length)}$cleanRight",
                    alignment = ReceiptAlignment.LEFT,
                    emphasized = emphasized,
                    leftText = cleanLeft,
                    rightText = cleanRight
                )
            } else {
                if (cleanLeft.isNotEmpty()) {
                    wrap(cleanLeft, width).forEach {
                        lines += ReceiptLine(it, ReceiptAlignment.LEFT, emphasized = emphasized)
                    }
                }
                if (cleanRight.isNotEmpty()) {
                    wrap(cleanRight, width).forEach {
                        lines += ReceiptLine(it, ReceiptAlignment.RIGHT, emphasized = emphasized)
                    }
                }
            }
        }

        fun separator() {
            lines += ReceiptLine(
                text = "-".repeat(width),
                alignment = ReceiptAlignment.LEFT,
                isSeparator = true
            )
        }
    }

    private fun formatCount(value: Double): String {
        if (!value.isFinite()) return "0"
        val rounded = (value * 1000.0).roundToLong() / 1000.0
        return if (rounded % 1.0 == 0.0) rounded.toLong().toString() else rounded.toString()
    }

    private fun money(value: Double): String = "$${value.toString().formatPrice()}"

    private fun totalText(value: Double): String = money(value)

    private fun formatQuantity(quantity: Double, isWeightBased: Boolean): String {
        return if (isWeightBased) {
            val isNegative = quantity < 0.0
            val absVal = kotlin.math.abs(quantity)
            val totalMillis = kotlin.math.round(absVal * 1000.0).toLong()
            val intPart = totalMillis / 1000L
            val decPart = totalMillis % 1000L
            val sign = if (isNegative && totalMillis > 0L) "-" else ""
            "$sign$intPart.${decPart.toString().padStart(3, '0')} kg"
        } else {
            if (quantity % 1.0 == 0.0) quantity.toInt().toString() else quantity.toString()
        }
    }

    private fun wrap(value: String, width: Int): List<String> {
        val normalized = value.trim().replace("\r\n", "\n").replace('\r', '\n')
        if (normalized.isEmpty()) return listOf("")

        val lines = mutableListOf<String>()
        for (rawLine in normalized.split('\n')) {
            val text = rawLine.trim()
            if (text.isEmpty()) {
                lines.add("")
                continue
            }
            if (text.length <= width) {
                lines.add(text)
                continue
            }

            val words = text.split(" ")
            var currentLine = StringBuilder()

            for (word in words) {
                if (word.isEmpty()) continue
                if (currentLine.isEmpty()) {
                    if (word.length <= width) {
                        currentLine.append(word)
                    } else {
                        word.chunked(width).forEach { chunk ->
                            if (currentLine.isEmpty()) {
                                currentLine.append(chunk)
                            } else {
                                lines.add(currentLine.toString())
                                currentLine = StringBuilder(chunk)
                            }
                        }
                    }
                } else if (currentLine.length + 1 + word.length <= width) {
                    currentLine.append(" ").append(word)
                } else {
                    lines.add(currentLine.toString())
                    if (word.length <= width) {
                        currentLine = StringBuilder(word)
                    } else {
                        currentLine = StringBuilder()
                        word.chunked(width).forEach { chunk ->
                            if (currentLine.isEmpty()) {
                                currentLine.append(chunk)
                            } else {
                                lines.add(currentLine.toString())
                                currentLine = StringBuilder(chunk)
                            }
                        }
                    }
                }
            }
            if (currentLine.isNotEmpty()) {
                lines.add(currentLine.toString())
            }
        }
        return lines
    }
}
