package com.dnavarro.poskmp.ui.ajustes.aguinaldos

import com.dnavarro.poskmp.db.Products
import com.dnavarro.poskmp.domain.model.AguinaldoPriceTier
import com.dnavarro.poskmp.domain.model.AguinaldoQuote
import com.dnavarro.poskmp.domain.model.ComputedAguinaldo
import com.dnavarro.poskmp.domain.model.ReceiptDocument
import com.dnavarro.poskmp.domain.model.ReceiptSettings

data class AguinaldoDraftItem(
    val itemId: String? = null,
    val productId: String,
    val piecesText: String = "1",
    val priceTier: AguinaldoPriceTier = AguinaldoPriceTier.REGULAR
)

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
    data object Deleted : AguinaldoBannerMessage
    data class DeleteError(val rawMessage: String?) : AguinaldoBannerMessage
}

sealed interface AguinaldoFormError {
    data object NameRequired : AguinaldoFormError
    data object NoItems : AguinaldoFormError
    data object InvalidPieces : AguinaldoFormError
    data object InvalidLabor : AguinaldoFormError
    data object InvalidTargetPrice : AguinaldoFormError
    data object TargetBelowSubtotal : AguinaldoFormError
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
    val draftComputed: ComputedAguinaldo? = null,
    val formError: AguinaldoFormError? = null,
    val isSaving: Boolean = false,

    // Product Selection State (Step 1)
    val pickerSearchQuery: String = "",
    val pickerProducts: List<Products> = emptyList(),
    val addedProductIds: Set<String> = emptySet(),

    // Delete Confirmation State
    val aguinaldoToDelete: ComputedAguinaldo? = null,
    val isDeleting: Boolean = false,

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
