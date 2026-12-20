package com.dnavarro.poskmp.data.sync

import com.dnavarro.poskmp.data.source.remote.dto.AguinaldoDto
import com.dnavarro.poskmp.data.source.remote.dto.AguinaldoItemDto
import com.dnavarro.poskmp.data.source.remote.dto.CashMovementDto
import com.dnavarro.poskmp.data.source.remote.dto.CustomerDto
import com.dnavarro.poskmp.data.source.remote.dto.CustomerPaymentDto
import com.dnavarro.poskmp.data.source.remote.dto.ProductDto
import com.dnavarro.poskmp.data.source.remote.dto.SaleDto
import com.dnavarro.poskmp.data.source.remote.dto.SaleItemDto
import com.dnavarro.poskmp.data.source.remote.dto.ShiftDto
import com.dnavarro.poskmp.data.source.remote.dto.StoreSettingsDto
import com.dnavarro.poskmp.util.MonetaryBounds

data class SyncNumericIssue(
    val table: String,
    val id: String,
    val field: String,
    val value: Double,
    val numericSpec: String,
    val maxAbsValue: Double,
    val folio: Long? = null,
    val parentSaleId: String? = null
) {
    fun formatMessage(): String {
        val details = buildList {
            add("id=$id")
            if (parentSaleId != null) add("sale_id=$parentSaleId")
            if (folio != null) add("folio=$folio")
            add("campo=$field")
            add("valor=$value")
            add("límite=±$maxAbsValue ($numericSpec)")
        }.joinToString(", ")
        return "Dato numérico fuera de rango en tabla '$table' ($details)."
    }
}

/**
 * Pre-push validator aligned with PostgreSQL NUMERIC column limits in `supabase_schema.sql`.
 */
object SyncNumericBoundsValidator {

    private fun checkNumeric12_2(
        issues: MutableList<SyncNumericIssue>,
        table: String,
        id: String,
        field: String,
        value: Double?,
        folio: Long? = null,
        parentSaleId: String? = null
    ) {
        if (value == null) return
        if (!MonetaryBounds.isWithinNumeric12_2(value)) {
            issues.add(
                SyncNumericIssue(
                    table = table,
                    id = id,
                    field = field,
                    value = value,
                    numericSpec = "NUMERIC(12,2)",
                    maxAbsValue = MonetaryBounds.SUPABASE_NUMERIC_12_2_MAX,
                    folio = folio,
                    parentSaleId = parentSaleId
                )
            )
        }
    }

    private fun checkNumeric10_3(
        issues: MutableList<SyncNumericIssue>,
        table: String,
        id: String,
        field: String,
        value: Double?,
        folio: Long? = null,
        parentSaleId: String? = null
    ) {
        if (value == null) return
        if (!MonetaryBounds.isWithinNumeric10_3(value)) {
            issues.add(
                SyncNumericIssue(
                    table = table,
                    id = id,
                    field = field,
                    value = value,
                    numericSpec = "NUMERIC(10,3)",
                    maxAbsValue = MonetaryBounds.SUPABASE_NUMERIC_10_3_MAX,
                    folio = folio,
                    parentSaleId = parentSaleId
                )
            )
        }
    }

    private fun checkNumeric10_2(
        issues: MutableList<SyncNumericIssue>,
        table: String,
        id: String,
        field: String,
        value: Double?
    ) {
        if (value == null) return
        if (!MonetaryBounds.isWithinNumeric10_2(value)) {
            issues.add(
                SyncNumericIssue(
                    table = table,
                    id = id,
                    field = field,
                    value = value,
                    numericSpec = "NUMERIC(10,2)",
                    maxAbsValue = MonetaryBounds.SUPABASE_NUMERIC_10_2_MAX
                )
            )
        }
    }

    private fun checkNumeric10_4(
        issues: MutableList<SyncNumericIssue>,
        table: String,
        id: String,
        field: String,
        value: Double?
    ) {
        if (value == null) return
        if (!MonetaryBounds.isWithinNumeric10_4(value)) {
            issues.add(
                SyncNumericIssue(
                    table = table,
                    id = id,
                    field = field,
                    value = value,
                    numericSpec = "NUMERIC(10,4)",
                    maxAbsValue = MonetaryBounds.SUPABASE_NUMERIC_10_4_MAX
                )
            )
        }
    }

    fun validateProduct(dto: ProductDto): List<SyncNumericIssue> {
        val issues = mutableListOf<SyncNumericIssue>()
        checkNumeric12_2(issues, "products", dto.id, "precio", dto.precio)
        checkNumeric12_2(issues, "products", dto.id, "costo", dto.costo)
        checkNumeric12_2(issues, "products", dto.id, "precio_mayoreo", dto.precioMayoreo)
        checkNumeric12_2(issues, "products", dto.id, "precio_delivery", dto.precioDelivery)
        checkNumeric10_3(issues, "products", dto.id, "piezas", dto.piezas)
        return issues
    }

    fun validateCustomer(dto: CustomerDto): List<SyncNumericIssue> {
        val issues = mutableListOf<SyncNumericIssue>()
        checkNumeric12_2(issues, "customers", dto.id, "limite_credito", dto.limiteCredito)
        checkNumeric10_2(issues, "customers", dto.id, "porcentaje_descuento", dto.porcentajeDescuento)
        return issues
    }

    fun validateCustomerPayment(dto: CustomerPaymentDto): List<SyncNumericIssue> {
        val issues = mutableListOf<SyncNumericIssue>()
        checkNumeric12_2(issues, "customer_payments", dto.id, "monto", dto.monto)
        return issues
    }

    fun validateShift(dto: ShiftDto): List<SyncNumericIssue> {
        val issues = mutableListOf<SyncNumericIssue>()
        checkNumeric12_2(issues, "shifts", dto.id, "initial_cash", dto.initialCash)
        checkNumeric12_2(issues, "shifts", dto.id, "final_cash_expected", dto.finalCashExpected)
        checkNumeric12_2(issues, "shifts", dto.id, "final_cash_counted", dto.finalCashCounted)
        checkNumeric12_2(issues, "shifts", dto.id, "difference", dto.difference)
        return issues
    }

    fun validateCashMovement(dto: CashMovementDto): List<SyncNumericIssue> {
        val issues = mutableListOf<SyncNumericIssue>()
        checkNumeric12_2(issues, "cash_movements", dto.id, "monto", dto.monto)
        return issues
    }

    fun validateSale(dto: SaleDto): List<SyncNumericIssue> {
        val issues = mutableListOf<SyncNumericIssue>()
        checkNumeric12_2(issues, "sales", dto.id, "total", dto.total, folio = dto.folio)
        checkNumeric12_2(issues, "sales", dto.id, "total_original", dto.totalOriginal, folio = dto.folio)
        checkNumeric12_2(issues, "sales", dto.id, "total_costo", dto.totalCosto, folio = dto.folio)
        checkNumeric12_2(issues, "sales", dto.id, "ganancia", dto.ganancia, folio = dto.folio)
        checkNumeric12_2(issues, "sales", dto.id, "pago_con", dto.pagoCon, folio = dto.folio)
        checkNumeric12_2(issues, "sales", dto.id, "cambio", dto.cambio, folio = dto.folio)
        checkNumeric10_3(issues, "sales", dto.id, "total_items", dto.totalItems, folio = dto.folio)
        checkNumeric12_2(issues, "sales", dto.id, "monto_efectivo", dto.montoEfectivo, folio = dto.folio)
        checkNumeric12_2(issues, "sales", dto.id, "monto_tarjeta", dto.montoTarjeta, folio = dto.folio)
        checkNumeric12_2(issues, "sales", dto.id, "monto_transferencia", dto.montoTransferencia, folio = dto.folio)
        checkNumeric12_2(issues, "sales", dto.id, "monto_credito", dto.montoCredito, folio = dto.folio)
        return issues
    }

    fun validateSaleItem(dto: SaleItemDto, parentFolio: Long? = null): List<SyncNumericIssue> {
        val issues = mutableListOf<SyncNumericIssue>()
        checkNumeric10_3(issues, "sale_items", dto.id, "cantidad", dto.cantidad, folio = parentFolio, parentSaleId = dto.saleId)
        checkNumeric12_2(issues, "sale_items", dto.id, "precio_unitario", dto.precioUnitario, folio = parentFolio, parentSaleId = dto.saleId)
        checkNumeric12_2(issues, "sale_items", dto.id, "costo_unitario", dto.costoUnitario, folio = parentFolio, parentSaleId = dto.saleId)
        checkNumeric12_2(issues, "sale_items", dto.id, "subtotal", dto.subtotal, folio = parentFolio, parentSaleId = dto.saleId)
        checkNumeric12_2(issues, "sale_items", dto.id, "ganancia", dto.ganancia, folio = parentFolio, parentSaleId = dto.saleId)
        return issues
    }

    fun validateAguinaldo(dto: AguinaldoDto): List<SyncNumericIssue> {
        val issues = mutableListOf<SyncNumericIssue>()
        checkNumeric12_2(issues, "aguinaldos", dto.id, "mano_obra", dto.laborCost)
        return issues
    }

    fun validateAguinaldoItem(dto: AguinaldoItemDto): List<SyncNumericIssue> {
        val issues = mutableListOf<SyncNumericIssue>()
        checkNumeric10_3(issues, "aguinaldo_items", dto.id, "piezas", dto.pieces)
        return issues
    }

    fun validateStoreSettings(dto: StoreSettingsDto): List<SyncNumericIssue> {
        val issues = mutableListOf<SyncNumericIssue>()
        checkNumeric10_4(issues, "store_settings", dto.id, "default_retail_margin", dto.defaultRetailMargin)
        checkNumeric10_4(issues, "store_settings", dto.id, "default_wholesale_margin", dto.defaultWholesaleMargin)
        checkNumeric10_4(issues, "store_settings", dto.id, "default_delivery_margin", dto.defaultDeliveryMargin)
        checkNumeric12_2(issues, "store_settings", dto.id, "auto_wholesale_ticket_total_threshold", dto.autoWholesaleTicketTotalThreshold)
        return issues
    }

    fun formatIssuesSummary(issues: List<SyncNumericIssue>): String {
        return issues.joinToString("\n") { it.formatMessage() }
    }
}
