package com.dnavarro.poskmp.ui.ajustes.aguinaldos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dnavarro.poskmp.data.ProductRepository
import com.dnavarro.poskmp.data.SettingsRepository
import com.dnavarro.poskmp.data.sync.SyncRepository
import com.dnavarro.poskmp.data.sync.SyncStateEnum
import com.dnavarro.poskmp.db.Products
import com.dnavarro.poskmp.domain.model.Aguinaldo
import com.dnavarro.poskmp.domain.model.AguinaldoItem
import com.dnavarro.poskmp.domain.model.AguinaldoPriceTier
import com.dnavarro.poskmp.domain.model.ComputedAguinaldo
import com.dnavarro.poskmp.domain.pricing.AguinaldoCalculator
import com.dnavarro.poskmp.domain.receipt.ReceiptFormatter
import com.dnavarro.poskmp.domain.usecase.AguinaldoItemInput
import com.dnavarro.poskmp.domain.usecase.DeleteAguinaldoUseCase
import com.dnavarro.poskmp.domain.usecase.ObserveComputedAguinaldosUseCase
import com.dnavarro.poskmp.domain.usecase.PrintReceiptUseCase
import com.dnavarro.poskmp.domain.usecase.QuoteAguinaldoUseCase
import com.dnavarro.poskmp.domain.usecase.SaveAguinaldoUseCase
import com.dnavarro.poskmp.ui.venta.CatalogSearchRanker
import com.dnavarro.poskmp.util.QuoteShareHelper
import com.dnavarro.poskmp.util.currentTimeMillis
import com.dnavarro.poskmp.util.matchesSearch
import com.dnavarro.poskmp.util.matchesSearchQuery
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToLong

@OptIn(FlowPreview::class)
class AguinaldosViewModel(
    private val observeComputedAguinaldosUseCase: ObserveComputedAguinaldosUseCase,
    private val saveAguinaldoUseCase: SaveAguinaldoUseCase,
    private val deleteAguinaldoUseCase: DeleteAguinaldoUseCase,
    private val quoteAguinaldoUseCase: QuoteAguinaldoUseCase,
    private val productRepository: ProductRepository,
    private val settingsRepository: SettingsRepository,
    private val printReceiptUseCase: PrintReceiptUseCase,
    private val syncRepository: SyncRepository
) : ViewModel() {

    private data class DraftInternalState(
        val isOpen: Boolean = false,
        val step: AguinaldoFormStep = AguinaldoFormStep.SELECT_PRODUCTS,
        val editingId: String? = null,
        val name: String = "",
        val laborCostText: String = "0",
        val items: List<AguinaldoDraftItem> = emptyList(),
        val formError: AguinaldoFormError? = null,
        val isSaving: Boolean = false
    )

    private data class QuoteInternalState(
        val targetId: String? = null,
        val targetSnapshot: ComputedAguinaldo? = null,
        val quantityText: String = "1",
        val tab: AguinaldoQuoteTab = AguinaldoQuoteTab.SUMMARY,
        val receiptTimestamp: Long = 0L,
        val missingProductLabel: String? = null,
        val isPrinting: Boolean = false,
        val actionMessage: AguinaldoQuoteActionMessage? = null
    )

    private data class ListControlState(
        val bannerMessage: AguinaldoBannerMessage? = null,
        val aguinaldoToDelete: ComputedAguinaldo? = null,
        val isDeleting: Boolean = false
    )

    private val _searchQuery = MutableStateFlow("")
    private val _pickerSearchQuery = MutableStateFlow("")
    private val _draftState = MutableStateFlow(DraftInternalState())
    private val _quoteState = MutableStateFlow(QuoteInternalState())
    private val _listControlState = MutableStateFlow(ListControlState())

    private val _debouncedSearchQuery = _searchQuery.debounce { query ->
        if (query.isEmpty()) 0L else 250L
    }

    private val _catalogIndexFlow = productRepository.getAllProducts()
        .map { allProducts ->
            val productsById = allProducts.associateBy { it.id }
            val defaultSortedActiveProducts = allProducts
                .filter { it.activo == 1L }
                .sortedWith(
                    compareByDescending<Products> { it.es_favorito == 1L }
                        .thenBy { it.nombre.lowercase() }
                )
            productsById to defaultSortedActiveProducts
        }
        .flowOn(Dispatchers.Default)

    private val _aguinaldoListFlow = combine(
        observeComputedAguinaldosUseCase(),
        _debouncedSearchQuery,
        _searchQuery
    ) { computedList, debouncedQuery, rawQuery ->
        val filtered = if (debouncedQuery.isBlank()) {
            computedList
        } else {
            val trimmed = debouncedQuery.trim()
            computedList.filter { it.aguinaldo.name.matchesSearchQuery(trimmed) }
        }
        Triple(computedList, filtered, rawQuery)
    }.onEach { (computedList, _, _) ->
        val currentTargetId = _quoteState.value.targetId ?: return@onEach
        val latest = computedList.find { it.aguinaldo.id == currentTargetId }
        if (latest != null && latest != _quoteState.value.targetSnapshot) {
            _quoteState.update { state ->
                if (state.targetId == currentTargetId) {
                    state.copy(targetSnapshot = latest)
                } else {
                    state
                }
            }
        }
    }

    private val _pickerProductsFlow = combine(
        _catalogIndexFlow,
        _pickerSearchQuery
    ) { (productsById, activeProducts), pickerQuery ->
        val pickerProducts = if (pickerQuery.isBlank()) {
            activeProducts.take(MAX_PICKER_PRODUCTS)
        } else {
            val parsed = CatalogSearchRanker.parseQuery(pickerQuery)
            activeProducts
                .filter { it.matchesSearch(pickerQuery, parsed.normBarcodeQuery) }
                .sortedWith(
                    compareByDescending<Products> {
                        CatalogSearchRanker.computeRelevanceScore(it, parsed)
                    }.thenBy { it.nombre.lowercase() }
                )
                .take(MAX_PICKER_PRODUCTS)
        }
        Triple(productsById, pickerProducts, pickerQuery)
    }.flowOn(Dispatchers.Default)

    private val _internalUiFlows = combine(
        _draftState,
        _quoteState,
        _listControlState
    ) { draft, quote, control ->
        Triple(draft, quote, control)
    }

    val uiState: StateFlow<AguinaldosUiState> = combine(
        _aguinaldoListFlow,
        _pickerProductsFlow,
        _internalUiFlows,
        settingsRepository.receiptSettingsFlow,
        syncRepository.syncState
    ) { listTriple, pickerTriple, internalTriple, receiptSettings, syncState ->
        val (aguinaldos, filteredAguinaldos, searchQuery) = listTriple
        val (productsById, pickerProducts, pickerQuery) = pickerTriple
        val (draft, quote, control) = internalTriple

        val draftComputed = if (draft.isOpen) {
            val parsedLabor = draft.laborCostText.trim().toDoubleOrNull()
                ?.takeIf { it.isFinite() && it >= 0.0 } ?: 0.0
            val draftAguinaldo = Aguinaldo(
                id = draft.editingId ?: "draft",
                name = draft.name.trim(),
                laborCost = parsedLabor,
                isActive = true,
                items = draft.items.mapIndexed { index, item ->
                    val parsedPieces = item.piecesText.trim().toDoubleOrNull()
                        ?.takeIf { it.isFinite() && it > 0.0 } ?: 0.0
                    AguinaldoItem(
                        id = item.itemId ?: "draft-item-$index",
                        aguinaldoId = draft.editingId ?: "draft",
                        productId = item.productId,
                        pieces = parsedPieces,
                        priceTier = item.priceTier,
                        sortOrder = index,
                        isActive = true
                    )
                }
            )
            AguinaldoCalculator.compute(draftAguinaldo, productsById)
        } else {
            null
        }

        val liveMatch = if (quote.targetId != null) {
            aguinaldos.find { it.aguinaldo.id == quote.targetId }
        } else {
            null
        }
        val isQuoteTargetDeleted = quote.targetId != null && liveMatch == null
        val liveQuoteTarget = if (quote.targetId != null) {
            liveMatch ?: quote.targetSnapshot
        } else {
            null
        }

        val parsedQuantity = quote.quantityText.trim().toIntOrNull()
        val quoteResult = if (liveQuoteTarget != null) {
            if (parsedQuantity != null && parsedQuantity > 0) {
                quoteAguinaldoUseCase(liveQuoteTarget, parsedQuantity).getOrNull()
            } else {
                null
            }
        } else {
            null
        }
        val quoteError = if (liveQuoteTarget != null && quoteResult == null) {
            AguinaldoQuoteError.InvalidQuantity
        } else {
            null
        }

        val effectiveTimestamp = quote.receiptTimestamp.takeIf { it > 0L } ?: currentTimeMillis()
        val receiptDoc = quoteResult?.let { q ->
            val missingLabel = quote.missingProductLabel
            if (missingLabel != null) {
                ReceiptFormatter.createAguinaldoQuote(
                    quote = q,
                    settings = receiptSettings,
                    createdAt = effectiveTimestamp,
                    missingProductLabel = missingLabel
                )
            } else {
                ReceiptFormatter.createAguinaldoQuote(
                    quote = q,
                    settings = receiptSettings,
                    createdAt = effectiveTimestamp
                )
            }
        }
        val receiptPlainText = quoteResult?.let { q ->
            val missingLabel = quote.missingProductLabel
            if (missingLabel != null) {
                ReceiptFormatter.formatAguinaldoQuotePlainText(
                    quote = q,
                    settings = receiptSettings,
                    createdAt = effectiveTimestamp,
                    missingProductLabel = missingLabel
                )
            } else {
                ReceiptFormatter.formatAguinaldoQuotePlainText(
                    quote = q,
                    settings = receiptSettings,
                    createdAt = effectiveTimestamp
                )
            }
        }

        AguinaldosUiState(
            aguinaldos = aguinaldos,
            filteredAguinaldos = filteredAguinaldos,
            searchQuery = searchQuery,
            isLoading = false,
            isSyncing = syncState == SyncStateEnum.SYNCING,
            bannerMessage = control.bannerMessage,
            isFormOpen = draft.isOpen,
            formStep = draft.step,
            editingAguinaldoId = draft.editingId,
            draftName = draft.name,
            draftLaborCostText = draft.laborCostText,
            draftItems = draft.items,
            draftComputed = draftComputed,
            formError = draft.formError,
            isSaving = draft.isSaving,
            pickerSearchQuery = pickerQuery,
            pickerProducts = pickerProducts,
            addedProductIds = draft.items.map { it.productId }.toSet(),
            aguinaldoToDelete = control.aguinaldoToDelete,
            isDeleting = control.isDeleting,
            quoteTarget = liveQuoteTarget,
            isQuoteTargetDeleted = isQuoteTargetDeleted,
            quoteQuantityText = quote.quantityText,
            currentQuote = quoteResult,
            quoteError = quoteError,
            quoteTab = quote.tab,
            receiptSettings = receiptSettings,
            receiptPreviewDocument = receiptDoc,
            receiptPlainText = receiptPlainText,
            isPrintingReceipt = quote.isPrinting,
            quoteActionMessage = quote.actionMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AguinaldosUiState(isLoading = true)
    )

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun clearBannerMessage() {
        _listControlState.update { it.copy(bannerMessage = null) }
    }

    fun openCreateDialog() {
        _pickerSearchQuery.value = ""
        _draftState.value = DraftInternalState(
            isOpen = true,
            step = AguinaldoFormStep.SELECT_PRODUCTS,
            editingId = null,
            name = "",
            laborCostText = "0",
            items = emptyList()
        )
    }

    fun openEditDialog(computed: ComputedAguinaldo) {
        _pickerSearchQuery.value = ""
        val aguinaldo = computed.aguinaldo
        val laborText = formatDecimalInput(aguinaldo.laborCost)
        val draftItems = computed.items.map { ci ->
            AguinaldoDraftItem(
                itemId = ci.item.id,
                productId = ci.item.productId,
                piecesText = formatPieceCount(ci.item.pieces),
                priceTier = ci.item.priceTier
            )
        }
        _draftState.value = DraftInternalState(
            isOpen = true,
            step = AguinaldoFormStep.SELECT_PRODUCTS,
            editingId = aguinaldo.id,
            name = aguinaldo.name,
            laborCostText = laborText,
            items = draftItems
        )
    }

    fun dismissFormDialog() {
        _pickerSearchQuery.value = ""
        _draftState.value = DraftInternalState(isOpen = false)
    }

    fun onDraftNameChange(name: String) {
        _draftState.update { it.copy(name = name, formError = null) }
    }

    fun onDraftLaborCostChange(text: String) {
        if (text.isEmpty() || text.matches(CURRENCY_INPUT_REGEX)) {
            _draftState.update { it.copy(laborCostText = text, formError = null) }
        }
    }

    fun onPickerSearchQueryChange(query: String) {
        _pickerSearchQuery.value = query
    }

    fun toggleProductInDraft(product: Products) {
        _draftState.update { current ->
            val exists = current.items.any { it.productId == product.id }
            val updatedItems = if (exists) {
                current.items.filterNot { it.productId == product.id }
            } else {
                current.items + AguinaldoDraftItem(
                    itemId = null,
                    productId = product.id,
                    piecesText = "1",
                    priceTier = AguinaldoPriceTier.REGULAR
                )
            }
            current.copy(
                items = updatedItems,
                formError = null
            )
        }
    }

    fun proceedToConfigureStep() {
        val draft = _draftState.value
        if (draft.name.trim().isBlank()) {
            _draftState.update { it.copy(formError = AguinaldoFormError.NameRequired) }
            return
        }
        if (draft.items.isEmpty()) {
            _draftState.update { it.copy(formError = AguinaldoFormError.NoItems) }
            return
        }
        _draftState.update {
            it.copy(
                step = AguinaldoFormStep.CONFIGURE_PRICING,
                formError = null
            )
        }
    }

    fun backToSelectProductsStep() {
        _draftState.update {
            it.copy(
                step = AguinaldoFormStep.SELECT_PRODUCTS,
                formError = null
            )
        }
    }

    fun updateDraftItemPieces(productId: String, text: String) {
        if (text.isEmpty() || text.matches(PIECES_INPUT_REGEX)) {
            _draftState.update { current ->
                current.copy(
                    items = current.items.map { item ->
                        if (item.productId == productId) item.copy(piecesText = text) else item
                    },
                    formError = null
                )
            }
        }
    }

    fun updateDraftItemTier(productId: String, tier: AguinaldoPriceTier) {
        _draftState.update { current ->
            current.copy(
                items = current.items.map { item ->
                    if (item.productId == productId) item.copy(priceTier = tier) else item
                },
                formError = null
            )
        }
    }

    fun removeDraftItem(productId: String) {
        _draftState.update { current ->
            current.copy(
                items = current.items.filterNot { it.productId == productId },
                formError = null
            )
        }
    }

    fun saveDraft() {
        val draft = _draftState.value
        if (draft.isSaving) return

        val cleanName = draft.name.trim()
        if (cleanName.isBlank()) {
            _draftState.update { it.copy(formError = AguinaldoFormError.NameRequired) }
            return
        }

        val laborTrimmed = draft.laborCostText.trim()
        val laborCost = if (laborTrimmed.isEmpty()) 0.0 else laborTrimmed.toDoubleOrNull()
        if (laborCost == null || !laborCost.isFinite() || laborCost < 0.0) {
            _draftState.update { it.copy(formError = AguinaldoFormError.InvalidLabor) }
            return
        }

        if (draft.items.isEmpty()) {
            _draftState.update { it.copy(formError = AguinaldoFormError.NoItems) }
            return
        }

        val itemInputs = mutableListOf<AguinaldoItemInput>()
        for ((itemId, productId, piecesText, priceTier) in draft.items) {
            val pieces = piecesText.trim().toDoubleOrNull()
            if (pieces == null || !pieces.isFinite() || pieces <= 0.0) {
                _draftState.update { it.copy(formError = AguinaldoFormError.InvalidPieces) }
                return
            }
            itemInputs.add(
                AguinaldoItemInput(
                    id = itemId,
                    productId = productId,
                    pieces = pieces,
                    priceTier = priceTier
                )
            )
        }

        _draftState.update { it.copy(isSaving = true, formError = null) }
        viewModelScope.launch {
            val result = saveAguinaldoUseCase(
                id = draft.editingId,
                name = cleanName,
                laborCost = laborCost,
                items = itemInputs
            )
            result.onSuccess {
                _pickerSearchQuery.value = ""
                _draftState.value = DraftInternalState(isOpen = false)
                _listControlState.update { it.copy(bannerMessage = AguinaldoBannerMessage.Saved) }
                launch(Dispatchers.IO) {
                    syncRepository.syncAll()
                }
            }.onFailure { error ->
                _draftState.update {
                    it.copy(
                        isSaving = false,
                        formError = AguinaldoFormError.Custom(error.message)
                    )
                }
            }
        }
    }

    fun requestDelete(computed: ComputedAguinaldo) {
        _listControlState.update { it.copy(aguinaldoToDelete = computed, isDeleting = false) }
    }

    fun dismissDelete() {
        _listControlState.update { it.copy(aguinaldoToDelete = null, isDeleting = false) }
    }

    fun confirmDelete() {
        val target = _listControlState.value.aguinaldoToDelete ?: return
        if (_listControlState.value.isDeleting) return

        _listControlState.update { it.copy(isDeleting = true) }
        viewModelScope.launch {
            val result = deleteAguinaldoUseCase(target.aguinaldo.id)
            result.onSuccess {
                _listControlState.update {
                    it.copy(
                        aguinaldoToDelete = null,
                        isDeleting = false,
                        bannerMessage = AguinaldoBannerMessage.Deleted
                    )
                }
                launch(Dispatchers.IO) {
                    syncRepository.syncAll()
                }
            }.onFailure { error ->
                _listControlState.update {
                    it.copy(
                        aguinaldoToDelete = null,
                        isDeleting = false,
                        bannerMessage = AguinaldoBannerMessage.DeleteError(error.message)
                    )
                }
            }
        }
    }

    fun openQuoteDialog(
        computed: ComputedAguinaldo,
        missingProductLabel: String? = null
    ) {
        _quoteState.value = QuoteInternalState(
            targetId = computed.aguinaldo.id,
            targetSnapshot = computed,
            quantityText = "1",
            tab = AguinaldoQuoteTab.SUMMARY,
            receiptTimestamp = currentTimeMillis(),
            missingProductLabel = missingProductLabel,
            isPrinting = false,
            actionMessage = null
        )
    }

    fun dismissQuoteDialog() {
        _quoteState.value = QuoteInternalState()
    }

    fun onQuoteQuantityChange(text: String) {
        if (text.isEmpty() || text.all { it.isDigit() }) {
            _quoteState.update {
                it.copy(
                    quantityText = text,
                    receiptTimestamp = currentTimeMillis(),
                    actionMessage = null
                )
            }
        }
    }

    fun selectQuoteTab(tab: AguinaldoQuoteTab, missingProductLabel: String? = null) {
        _quoteState.update {
            it.copy(
                tab = tab,
                receiptTimestamp = if (tab == AguinaldoQuoteTab.RECEIPT) currentTimeMillis() else it.receiptTimestamp,
                missingProductLabel = missingProductLabel ?: it.missingProductLabel,
                actionMessage = null
            )
        }
    }

    fun clearQuoteActionMessage() {
        _quoteState.update { it.copy(actionMessage = null) }
    }

    fun printQuoteReceipt() {
        val state = uiState.value
        val document = state.receiptPreviewDocument ?: return
        if (_quoteState.value.isPrinting) return

        _quoteState.update { it.copy(isPrinting = true, actionMessage = null) }
        viewModelScope.launch {
            val result = try {
                printReceiptUseCase(document)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
            result.onSuccess {
                _quoteState.update {
                    it.copy(
                        isPrinting = false,
                        actionMessage = AguinaldoQuoteActionMessage.PrintSuccess
                    )
                }
            }.onFailure { error ->
                _quoteState.update {
                    it.copy(
                        isPrinting = false,
                        actionMessage = AguinaldoQuoteActionMessage.PrintError(error.message)
                    )
                }
            }
        }
    }

    fun shareQuoteReceipt(title: String) {
        val state = uiState.value
        val document = state.receiptPreviewDocument ?: return
        val plainText = state.receiptPlainText ?: return

        QuoteShareHelper.shareQuoteReceipt(
            document = document,
            plainTextSummary = plainText,
            title = title,
            onSuccess = { message ->
                _quoteState.update {
                    it.copy(actionMessage = AguinaldoQuoteActionMessage.Shared(message))
                }
            },
            onError = { error ->
                _quoteState.update {
                    it.copy(actionMessage = AguinaldoQuoteActionMessage.ShareError(error))
                }
            }
        )
    }

    fun copyQuoteText() {
        val plainText = uiState.value.receiptPlainText ?: return
        QuoteShareHelper.copyQuoteText(
            plainTextSummary = plainText,
            onSuccess = {
                _quoteState.update {
                    it.copy(actionMessage = AguinaldoQuoteActionMessage.Copied)
                }
            },
            onError = { error ->
                _quoteState.update {
                    it.copy(actionMessage = AguinaldoQuoteActionMessage.ShareError(error))
                }
            }
        )
    }

    fun saveQuotePng() {
        val state = uiState.value
        val document = state.receiptPreviewDocument ?: return
        val quote = state.currentQuote ?: return
        val defaultFileName = buildQuotePngFileName(quote.aguinaldo.aguinaldo.name, quote.quantity)

        QuoteShareHelper.saveQuoteImage(
            document = document,
            defaultFileName = defaultFileName,
            onSuccess = { pathOrName ->
                _quoteState.update {
                    it.copy(actionMessage = AguinaldoQuoteActionMessage.SavedImage(pathOrName))
                }
            },
            onError = { error ->
                _quoteState.update {
                    it.copy(actionMessage = AguinaldoQuoteActionMessage.ShareError(error))
                }
            }
        )
    }

    private fun buildQuotePngFileName(aguinaldoName: String, quantity: Int): String {
        val slug = aguinaldoName
            .lowercase()
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .take(32)
            .ifEmpty { "aguinaldo" }
        return "cotizacion_${slug}_$quantity.png"
    }

    private fun formatDecimalInput(value: Double): String {
        return formatPlainDecimal(AguinaldoCalculator.round2(value), decimals = 2)
    }

    companion object {
        private const val MAX_PICKER_PRODUCTS = 50
        private val CURRENCY_INPUT_REGEX = Regex("^\\d*\\.?\\d{0,2}$")
        private val PIECES_INPUT_REGEX = Regex("^\\d*\\.?\\d{0,3}$")
    }
}

private const val MAX_SCALED_DECIMAL_VALUE = 4_500_000_000_000.0

internal fun formatPlainDecimal(value: Double, decimals: Int): String {
    if (!value.isFinite()) return "0"
    val scale = when (decimals) {
        0 -> 1L
        1 -> 10L
        2 -> 100L
        3 -> 1000L
        else -> error("Unsupported decimal precision: $decimals")
    }
    val isNegative = value < 0.0
    val absVal = abs(value)
    if (absVal <= MAX_SCALED_DECIMAL_VALUE) {
        val scaled = (absVal * scale.toDouble()).roundToLong()
        if (scaled == 0L) return "0"
        val intPart = scaled / scale
        val fracPart = scaled % scale
        val sign = if (isNegative) "-" else ""
        if (fracPart == 0L) return "$sign$intPart"
        val fracStr = fracPart.toString().padStart(decimals, '0').trimEnd('0')
        return "$sign$intPart.$fracStr"
    }
    return plainDecimalFromDoubleString(value.toString())
}

private fun plainDecimalFromDoubleString(raw: String): String {
    val eIndex = raw.indexOfAny(charArrayOf('E', 'e'))
    if (eIndex == -1) {
        return if (raw.endsWith(".0")) raw.dropLast(2) else raw
    }
    val sign = if (raw.startsWith('-')) "-" else ""
    val mantissa = raw.substring(if (sign.isNotEmpty()) 1 else 0, eIndex)
    val exp = raw.substring(eIndex + 1).toIntOrNull() ?: return raw
    val dotIndex = mantissa.indexOf('.')
    val intDigitsBeforeDot = if (dotIndex >= 0) dotIndex else mantissa.length
    val digits = if (dotIndex >= 0) mantissa.removeRange(dotIndex, dotIndex + 1) else mantissa
    val targetDotPos = intDigitsBeforeDot + exp
    val plain = when {
        targetDotPos <= 0 -> "0." + "0".repeat(-targetDotPos) + digits
        targetDotPos >= digits.length -> digits + "0".repeat(targetDotPos - digits.length)
        else -> {
            val intPart = digits.substring(0, targetDotPos)
            val fracPart = digits.substring(targetDotPos).trimEnd('0')
            if (fracPart.isEmpty()) intPart else "$intPart.$fracPart"
        }
    }
    return "$sign$plain"
}

internal fun formatPieceCount(value: Double): String {
    return formatPlainDecimal(AguinaldoCalculator.round3(value), decimals = 3)
}
