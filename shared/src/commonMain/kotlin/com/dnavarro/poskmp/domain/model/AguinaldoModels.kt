package com.dnavarro.poskmp.domain.model

import com.dnavarro.poskmp.db.Products

const val MAX_AGUINALDO_PICTURES = 5
const val MAX_AGUINALDO_PICTURE_BYTES = 5L * 1024L * 1024L
const val AGUINALDO_PICTURES_BUCKET = "aguinaldo-pictures"
const val AGUINALDO_PICTURES_TABLE = "aguinaldo_pictures"

val ALLOWED_AGUINALDO_PICTURE_MIME_TYPES = setOf(
    "image/jpeg",
    "image/png",
    "image/webp"
)

fun aguinaldoPictureExtensionForMimeType(mimeType: String): String? {
    return when (mimeType.trim().lowercase()) {
        "image/jpeg" -> "jpg"
        "image/png" -> "png"
        "image/webp" -> "webp"
        else -> null
    }
}

fun aguinaldoPictureMimeTypeForExtension(extension: String): String? {
    return when (extension.trim().lowercase().removePrefix(".")) {
        "jpg", "jpeg" -> "image/jpeg"
        "png" -> "image/png"
        "webp" -> "image/webp"
        else -> null
    }
}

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

data class AguinaldoPicture(
    val id: String,
    val aguinaldoId: String,
    val storagePath: String,
    val mimeType: String = "image/jpeg",
    val fileSizeBytes: Long = 0L,
    val sortOrder: Int = 0,
    val isActive: Boolean = true,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
    val localFilePath: String? = null
)

data class Aguinaldo(
    val id: String,
    val name: String,
    val laborCost: Double = 0.0,
    val isActive: Boolean = true,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
    val items: List<AguinaldoItem> = emptyList(),
    val pictures: List<AguinaldoPicture> = emptyList()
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
