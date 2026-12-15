package com.dnavarro.poskmp.data.source.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ProductDto(
    val id: String,
    val codigos: String = "[]",
    val nombre: String,
    val precio: Double = 0.0,
    val costo: Double = 0.0,
    val categoria: String? = "Sin categoría",
    val activo: Boolean = true,
    @SerialName("por_peso")
    val porPeso: Boolean = false,
    @SerialName("precio_mayoreo")
    val precioMayoreo: Double = 0.0,
    @SerialName("precio_delivery")
    val precioDelivery: Double = 0.0,
    @SerialName("es_favorito")
    val esFavorito: Boolean = false,
    val piezas: Double = 1.0,
    @SerialName("created_at")
    val createdAt: Long = 0L,
    @SerialName("updated_at")
    val updatedAt: Long
)

@Serializable
data class CustomerDto(
    val id: String,
    val nombre: String,
    val telefono: String = "",
    val direccion: String = "",
    val notas: String = "",
    @SerialName("limite_credito")
    val limiteCredito: Double = 0.0,
    @SerialName("siempre_mayoreo")
    val siempreMayoreo: Boolean = false,
    val activo: Boolean = true,
    @SerialName("created_at")
    val createdAt: Long,
    @SerialName("updated_at")
    val updatedAt: Long,
    @SerialName("tipo_descuento")
    val tipoDescuento: String = "NONE",
    @SerialName("porcentaje_descuento")
    val porcentajeDescuento: Double = 0.0
)

@Serializable
data class CustomerPaymentDto(
    val id: String,
    @SerialName("customer_id")
    val customerId: String,
    val monto: Double,
    @SerialName("metodo_pago")
    val metodoPago: String = "EFECTIVO",
    val notas: String = "",
    @SerialName("created_at")
    val createdAt: Long
)

@Serializable
data class CashierDto(
    val id: String,
    val nombre: String,
    val pin: String = "0000",
    val activo: Boolean = true,
    @SerialName("created_at")
    val createdAt: Long,
    @SerialName("updated_at")
    val updatedAt: Long,
    @SerialName("device_id")
    val deviceId: String? = null
)

@Serializable
data class SaleDto(
    val id: String,
    val folio: Long,
    val total: Double,
    @SerialName("total_original")
    val totalOriginal: Double,
    @SerialName("total_costo")
    val totalCosto: Double,
    val ganancia: Double,
    @SerialName("pago_con")
    val pagoCon: Double,
    val cambio: Double,
    @SerialName("metodo_pago")
    val metodoPago: String = "EFECTIVO",
    @SerialName("total_items")
    val totalItems: Double = 0.0,
    @SerialName("customer_id")
    val customerId: String? = null,
    @SerialName("created_at")
    val createdAt: Long,
    @SerialName("cashier_id")
    val cashierId: String? = null,
    @SerialName("cashier_name")
    val cashierName: String? = null,
    val estado: String = "COMPLETADA",
    @SerialName("es_foranea")
    val esForanea: Boolean = false,
    @SerialName("shift_id")
    val shiftId: String? = null,
    @SerialName("monto_efectivo")
    val montoEfectivo: Double = 0.0,
    @SerialName("monto_tarjeta")
    val montoTarjeta: Double = 0.0,
    @SerialName("monto_transferencia")
    val montoTransferencia: Double = 0.0,
    @SerialName("monto_credito")
    val montoCredito: Double = 0.0,
    @SerialName("updated_at")
    val updatedAt: Long = 0L
)

@Serializable
data class ShiftDto(
    val id: String,
    @SerialName("cashier_id")
    val cashierId: String,
    @SerialName("cashier_name")
    val cashierName: String,
    @SerialName("start_time")
    val startTime: Long,
    @SerialName("end_time")
    val endTime: Long? = null,
    @SerialName("initial_cash")
    val initialCash: Double = 0.0,
    @SerialName("final_cash_expected")
    val finalCashExpected: Double? = null,
    @SerialName("final_cash_counted")
    val finalCashCounted: Double? = null,
    val difference: Double? = null,
    val notes: String? = null,
    @SerialName("is_closed")
    val isClosed: Boolean = false,
    @SerialName("updated_at")
    val updatedAt: Long = 0L
)

@Serializable
data class CashMovementDto(
    val id: String,
    @SerialName("shift_id")
    val shiftId: String,
    @SerialName("cashier_id")
    val cashierId: String,
    val tipo: String,
    val monto: Double,
    val motivo: String,
    @SerialName("created_at")
    val createdAt: Long
)

@Serializable
data class SaleItemDto(
    val id: String,
    @SerialName("sale_id")
    val saleId: String,
    @SerialName("product_id")
    val productId: String? = null,
    @SerialName("product_nombre")
    val productNombre: String,
    val cantidad: Double,
    @SerialName("precio_unitario")
    val precioUnitario: Double,
    @SerialName("costo_unitario")
    val costoUnitario: Double,
    val subtotal: Double,
    val ganancia: Double,
    @SerialName("es_mayoreo")
    val esMayoreo: Boolean = false,
    @SerialName("es_delivery")
    val esDelivery: Boolean = false,
    @SerialName("es_descuento")
    val esDescuento: Boolean = false,
    @SerialName("created_at")
    val createdAt: Long
)

@Serializable
data class StoreSettingsDto(
    val id: String = "default",
    @SerialName("store_name")
    val storeName: String = "",
    @SerialName("store_address")
    val storeAddress: String = "",
    @SerialName("store_phone")
    val storePhone: String = "",
    @SerialName("transfer_clabe")
    val transferClabe: String = "",
    @SerialName("transfer_beneficiary")
    val transferBeneficiary: String = "",
    @SerialName("receipt_footer")
    val receiptFooter: String = "",
    @SerialName("default_retail_margin")
    val defaultRetailMargin: Double = 0.0,
    @SerialName("default_wholesale_margin")
    val defaultWholesaleMargin: Double = 0.0,
    @SerialName("default_delivery_margin")
    val defaultDeliveryMargin: Double = 0.0,
    @SerialName("round_retail_price")
    val roundRetailPrice: Boolean = false,
    @SerialName("round_wholesale_price")
    val roundWholesalePrice: Boolean = false,
    @SerialName("round_delivery_price")
    val roundDeliveryPrice: Boolean = false,
    @SerialName("round_ticket_total")
    val roundTicketTotal: Boolean = false,
    @SerialName("disallow_card_payment_on_wholesale")
    val disallowCardPaymentOnWholesale: Boolean = false,
    @SerialName("prioritize_delivery_price")
    val prioritizeDeliveryPrice: Boolean = false,
    @SerialName("auto_wholesale_by_quantity")
    val autoWholesaleByQuantity: Boolean = false,
    @SerialName("auto_wholesale_quantity_threshold")
    val autoWholesaleQuantityThreshold: Int = 3,
    @SerialName("auto_wholesale_by_ticket_total")
    val autoWholesaleByTicketTotal: Boolean = false,
    @SerialName("auto_wholesale_ticket_total_threshold")
    val autoWholesaleTicketTotalThreshold: Double = 500.0,
    @SerialName("updated_at")
    val updatedAt: Long
)

@Serializable
data class DeletedRecordDto(
    val id: String,
    @SerialName("entity_type")
    val entityType: String,
    @SerialName("deleted_at")
    val deletedAt: Long
)

@Serializable
data class RemoteAuditLogDto(
    val id: Long = 0,
    @SerialName("table_name")
    val tableName: String = "",
    val operation: String = "",
    @SerialName("record_id")
    val recordId: String = "",
    val summary: String? = null,
    @SerialName("device_id")
    val deviceId: String? = null,
    @SerialName("created_at")
    val createdAt: String = ""
)

@Serializable
data class AguinaldoDto(
    val id: String,
    @SerialName("nombre")
    val name: String,
    @SerialName("mano_obra")
    val laborCost: Double = 0.0,
    @SerialName("activo")
    val isActive: Boolean = true,
    @SerialName("created_at")
    val createdAt: Long = 0L,
    @SerialName("updated_at")
    val updatedAt: Long
)

@Serializable
data class AguinaldoItemDto(
    val id: String,
    @SerialName("aguinaldo_id")
    val aguinaldoId: String,
    @SerialName("product_id")
    val productId: String,
    @SerialName("piezas")
    val pieces: Double = 1.0,
    @SerialName("tipo_precio")
    val priceTier: String = "REGULAR",
    @SerialName("orden")
    val sortOrder: Int = 0,
    @SerialName("activo")
    val isActive: Boolean = true,
    @SerialName("created_at")
    val createdAt: Long = 0L,
    @SerialName("updated_at")
    val updatedAt: Long
)

@Serializable
data class AguinaldoPictureDto(
    val id: String,
    @SerialName("aguinaldo_id")
    val aguinaldoId: String,
    @SerialName("storage_path")
    val storagePath: String,
    @SerialName("mime_type")
    val mimeType: String = "image/jpeg",
    @SerialName("file_size_bytes")
    val fileSizeBytes: Long = 0L,
    @SerialName("orden")
    val sortOrder: Int = 0,
    @SerialName("activo")
    val isActive: Boolean = true,
    @SerialName("created_at")
    val createdAt: Long = 0L,
    @SerialName("updated_at")
    val updatedAt: Long
)

