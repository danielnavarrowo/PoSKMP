package com.dnavarro.poskmp.ui.ajustes.aguinaldos

import com.dnavarro.poskmp.db.Products
import com.dnavarro.poskmp.domain.model.AguinaldoPriceTier
import com.dnavarro.poskmp.domain.model.AguinaldoQuote
import com.dnavarro.poskmp.domain.model.ComputedAguinaldo
import com.dnavarro.poskmp.domain.model.MAX_AGUINALDO_PICTURES
import com.dnavarro.poskmp.domain.model.ReceiptDocument
import com.dnavarro.poskmp.domain.model.ReceiptSettings

data class AguinaldoDraftItem(
    val itemId: String? = null,
    val productId: String,
    val piecesText: String = "1",
    val priceTier: AguinaldoPriceTier = AguinaldoPriceTier.REGULAR
)

data class AguinaldoDraftPicture(
    val draftKey: String,
    val existingId: String? = null,
    val storagePath: String? = null,
    val mimeType: String = "image/jpeg",
    val fileSizeBytes: Long = 0L,
    val localBytes: ByteArray? = null,
    val localFilePath: String? = null,
    val sortOrder: Int = 0
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || this::class != other::class) return false

        other as AguinaldoDraftPicture

        if (draftKey != other.draftKey) return false
        if (existingId != other.existingId) return false
        if (storagePath != other.storagePath) return false
        if (mimeType != other.mimeType) return false
        if (fileSizeBytes != other.fileSizeBytes) return false
        if (!localBytes.contentEquals(other.localBytes)) return false
        if (localFilePath != other.localFilePath) return false
        if (sortOrder != other.sortOrder) return false

        return true
    }

    override fun hashCode(): Int {
        var result = draftKey.hashCode()
        result = 31 * result + existingId.hashCode()
        result = 31 * result + storagePath.hashCode()
        result = 31 * result + mimeType.hashCode()
        result = 31 * result + fileSizeBytes.hashCode()
        result = 31 * result + (localBytes?.contentHashCode() ?: 0)
        result = 31 * result + localFilePath.hashCode()
        result = 31 * result + sortOrder
        return result
    }
}

enum class AguinaldoFormStep {
    SELECT_PRODUCTS,
    CONFIGURE_PRICING
}

enum class AguinaldoQuoteTab {
    SUMMARY,
    RECEIPT
}

sealed interface AguinaldoBannerMessage {
    data object Saved : AguinaldoBannerMessage
    data object Duplicated : AguinaldoBannerMessage
    data object Deleted : AguinaldoBannerMessage
    data class DuplicateError(val rawMessage: String?) : AguinaldoBannerMessage
    data class DeleteError(val rawMessage: String?) : AguinaldoBannerMessage
}

sealed interface AguinaldoFormError {
    data object NameRequired : AguinaldoFormError
    data object NoItems : AguinaldoFormError
    data object InvalidPieces : AguinaldoFormError
    data object InvalidLabor : AguinaldoFormError
    data object InvalidTargetPrice : AguinaldoFormError
    data object TargetBelowSubtotal : AguinaldoFormError
    data class PictureLimitExceeded(val maxPictures: Int = MAX_AGUINALDO_PICTURES) : AguinaldoFormError
    data class Custom(val rawMessage: String?) : AguinaldoFormError
}

sealed interface AguinaldoQuoteError {
    data object InvalidQuantity : AguinaldoQuoteError
}

sealed interface AguinaldoQuoteActionMessage {
    data object Copied : AguinaldoQuoteActionMessage
    data class Shared(val text: String) : AguinaldoQuoteActionMessage
    data class SavedImage(val pathOrFileName: String) : AguinaldoQuoteActionMessage
    data object PrintSuccess : AguinaldoQuoteActionMessage
    data class PrintError(val rawMessage: String?) : AguinaldoQuoteActionMessage
    data class ShareError(val rawMessage: String?) : AguinaldoQuoteActionMessage
}

data class AguinaldosUiState(
    val aguinaldos: List<ComputedAguinaldo> = emptyList(),
    val filteredAguinaldos: List<ComputedAguinaldo> = emptyList(),
    val searchQuery: String = "",
    val isLoading: Boolean = true,
    val isSyncing: Boolean = false,
    val bannerMessage: AguinaldoBannerMessage? = null,

    // Create / Edit Form State
    val isFormOpen: Boolean = false,
    val formStep: AguinaldoFormStep = AguinaldoFormStep.SELECT_PRODUCTS,
    val editingAguinaldoId: String? = null,
    val draftName: String = "",
    val draftTargetPriceText: String = "",
    val isTargetPriceBelowSubtotal: Boolean = false,
    val draftItems: List<AguinaldoDraftItem> = emptyList(),
    val draftPictures: List<AguinaldoDraftPicture> = emptyList(),
    val removedPictureIds: Set<String> = emptySet(),
    val pictureError: String? = null,
    val draftComputed: ComputedAguinaldo? = null,
    val formError: AguinaldoFormError? = null,
    val isSaving: Boolean = false,

    // Product Selection State (Step 1)
    val pickerSearchQuery: String = "",
    val pickerProducts: List<Products> = emptyList(),
    val addedProductIds: Set<String> = emptySet(),

    // Delete Confirmation & Duplication State
    val aguinaldoToDelete: ComputedAguinaldo? = null,
    val isDeleting: Boolean = false,
    val duplicatingAguinaldoId: String? = null,

    // Quote & Receipt Preview State
    val quoteTarget: ComputedAguinaldo? = null,
    val isQuoteTargetDeleted: Boolean = false,
    val quoteQuantityText: String = "1",
    val currentQuote: AguinaldoQuote? = null,
    val quoteError: AguinaldoQuoteError? = null,
    val quoteTab: AguinaldoQuoteTab = AguinaldoQuoteTab.SUMMARY,
    val receiptSettings: ReceiptSettings = ReceiptSettings(),
    val receiptPreviewDocument: ReceiptDocument? = null,
    val receiptPlainText: String? = null,
    val isPrintingReceipt: Boolean = false,
    val quoteActionMessage: AguinaldoQuoteActionMessage? = null
)
