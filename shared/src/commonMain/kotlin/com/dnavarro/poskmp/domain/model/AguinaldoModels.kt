package com.dnavarro.poskmp.domain.model

import com.dnavarro.poskmp.db.Products

enum class AguinaldoPriceTier {
    REGULAR,
    WHOLESALE,
    DELIVERY;

    companion object {
        fun fromString(value: String?): AguinaldoPriceTier {
            return entries.firstOrNull {
                it.name.equals(value?.trim(), ignoreCase = true)
            } ?: REGULAR
        }
    }
}

data class AguinaldoItem(
    val id: String,
    val aguinaldoId: String,
    val productId: String,
    val pieces: Double = 1.0,
    val priceTier: AguinaldoPriceTier = AguinaldoPriceTier.REGULAR,
    val sortOrder: Int = 0,
    val isActive: Boolean = true,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

data class Aguinaldo(
    val id: String,
    val name: String,
    val laborCost: Double = 0.0,
    val isActive: Boolean = true,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
    val items: List<AguinaldoItem> = emptyList()
)

data class ComputedAguinaldoItem(
    val item: AguinaldoItem,
    val product: Products?,
    val productName: String,
    val productPiecesPerPackage: Double,
    val effectiveUnitPackagePrice: Double,
    val effectiveUnitPackageCost: Double,
    val proportionalSalePrice: Double,
    val proportionalCost: Double,
    val isProductMissing: Boolean,
    val isTierFallbackToRegular: Boolean
)

data class ComputedAguinaldo(
    val aguinaldo: Aguinaldo,
    val items: List<ComputedAguinaldoItem>,
    val productsSubtotal: Double,
    val productsCost: Double,
    val laborCost: Double,
    val totalCost: Double,
    val finalSalePrice: Double,
    val profit: Double
)

data class AguinaldoQuoteLine(
    val productName: String,
    val piecesPerAguinaldo: Double,
    val totalPiecesRequired: Double,
    val productPiecesPerPackage: Double,
    val requiredPackages: Int,
    val leftoverPieces: Double,
    val proportionalUnitSubtotal: Double
)

data class AguinaldoQuote(
    val aguinaldo: ComputedAguinaldo,
    val quantity: Int,
    val lines: List<AguinaldoQuoteLine>,
    val unitPrice: Double,
    val totalAmount: Double,
    val totalCost: Double,
    val totalProfit: Double
)
