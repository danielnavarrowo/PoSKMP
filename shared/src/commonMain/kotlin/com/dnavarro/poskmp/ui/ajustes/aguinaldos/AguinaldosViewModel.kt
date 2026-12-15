package com.dnavarro.poskmp.ui.ajustes.aguinaldos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dnavarro.poskmp.data.AguinaldoPictureLoader
import com.dnavarro.poskmp.data.ProductRepository
import com.dnavarro.poskmp.data.SettingsRepository
import com.dnavarro.poskmp.data.sync.SyncRepository
import com.dnavarro.poskmp.data.sync.SyncStateEnum
import com.dnavarro.poskmp.db.Products
import com.dnavarro.poskmp.domain.model.Aguinaldo
import com.dnavarro.poskmp.domain.model.AguinaldoItem
import com.dnavarro.poskmp.domain.model.AguinaldoPicture
import com.dnavarro.poskmp.domain.model.AguinaldoPriceTier
import com.dnavarro.poskmp.domain.model.ComputedAguinaldo
import com.dnavarro.poskmp.domain.model.MAX_AGUINALDO_PICTURES
import com.dnavarro.poskmp.domain.model.aguinaldoPictureExtensionForMimeType
import com.dnavarro.poskmp.domain.pricing.AguinaldoCalculator
import com.dnavarro.poskmp.domain.receipt.ReceiptFormatter
import com.dnavarro.poskmp.domain.usecase.AguinaldoItemInput
import com.dnavarro.poskmp.domain.usecase.AguinaldoPictureInput
import com.dnavarro.poskmp.domain.usecase.DeleteAguinaldoUseCase
import com.dnavarro.poskmp.domain.usecase.ObserveComputedAguinaldosUseCase
import com.dnavarro.poskmp.domain.usecase.PrintReceiptUseCase
import com.dnavarro.poskmp.domain.usecase.QuoteAguinaldoUseCase
import com.dnavarro.poskmp.domain.usecase.SaveAguinaldoUseCase
import com.dnavarro.poskmp.ui.venta.CatalogSearchRanker
import com.dnavarro.poskmp.util.PickedPictureData
import com.dnavarro.poskmp.util.QuoteShareHelper
import com.dnavarro.poskmp.util.SharedQuoteAttachment
import com.dnavarro.poskmp.util.currentTimeMillis
import com.dnavarro.poskmp.util.generateUUID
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
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToLong

@OptIn(FlowPreview::class)
class AguinaldosViewModel(
    observeComputedAguinaldosUseCase: ObserveComputedAguinaldosUseCase,
    private val saveAguinaldoUseCase: SaveAguinaldoUseCase,
    private val deleteAguinaldoUseCase: DeleteAguinaldoUseCase,
    private val quoteAguinaldoUseCase: QuoteAguinaldoUseCase,
    productRepository: ProductRepository,
    private val settingsRepository: SettingsRepository,
    private val printReceiptUseCase: PrintReceiptUseCase,
    private val syncRepository: SyncRepository,
    private val pictureLoader: AguinaldoPictureLoader? = null
) : ViewModel() {

    private data class DraftInternalState(
        val isOpen: Boolean = false,
        val step: AguinaldoFormStep = AguinaldoFormStep.SELECT_PRODUCTS,
        val editingId: String? = null,
        val name: String = "",
        val targetPriceText: String = "",
        val items: List<AguinaldoDraftItem> = emptyList(),
        val pictures: List<AguinaldoDraftPicture> = emptyList(),
        val removedPictureIds: Set<String> = emptySet(),
        val pictureError: String? = null,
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
        val isDeleting: Boolean = false,
        val duplicatingAguinaldoId: String? = null
    )

    private val _searchQuery = MutableStateFlow("")
    private val _pickerSearchQuery = MutableStateFlow("")
    private val _draftState = MutableStateFlow(DraftInternalState())
    private val _quoteState = MutableStateFlow(QuoteInternalState())
    private val _listControlState = MutableStateFlow(ListControlState())
    private val _latestProductsById = MutableStateFlow<Map<String, Products>>(emptyMap())
    private var isSharingQuote = false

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
        .onEach { (productsById, _) ->
            _latestProductsById.value = productsById
        }
        .flowOn(Dispatchers.Default)

    private val _computedAguinaldosFlow = observeComputedAguinaldosUseCase()
        .shareIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            replay = 1
        )

    private val _pickerSelectionFlow = _draftState
        .map { draft -> draft.editingId to draft.items.map { it.productId }.toSet() }
        .distinctUntilChanged()

    private val _aguinaldoListFlow = combine(
        _computedAguinaldosFlow,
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
        _computedAguinaldosFlow,
        _pickerSearchQuery,
        _pickerSelectionFlow
    ) { (productsById, activeProducts), computedAguinaldos, pickerQuery, (editingId, selectedIds) ->
        val usedInOtherAguinaldosCount = buildMap {
            for ((aguinaldo, items) in computedAguinaldos) {
                if (aguinaldo.id != editingId) {
                    for ((item1) in items) {
                        val productId = item1.productId
                        put(productId, (get(productId) ?: 0) + 1)
                    }
                }
            }
        }

        val pickerProducts = if (pickerQuery.isBlank()) {
            activeProducts
                .sortedWith(
                    compareByDescending<Products> { it.id in selectedIds }
                        .thenByDescending { (usedInOtherAguinaldosCount[it.id] ?: 0) > 0 }
                        .thenByDescending { usedInOtherAguinaldosCount[it.id] ?: 0 }
                        .thenByDescending { it.es_favorito == 1L }
                        .thenBy { it.nombre.lowercase() }
                )
                .take(maxOf(MAX_PICKER_PRODUCTS, selectedIds.size))
        } else {
            val parsed = CatalogSearchRanker.parseQuery(pickerQuery)
            activeProducts
                .filter { it.matchesSearch(pickerQuery, parsed.normBarcodeQuery) }
                .sortedWith(
                    compareByDescending<Products> { it.id in selectedIds }
                        .thenByDescending { (usedInOtherAguinaldosCount[it.id] ?: 0) > 0 }
                        .thenByDescending { CatalogSearchRanker.computeRelevanceScore(it, parsed) }
                        .thenByDescending { usedInOtherAguinaldosCount[it.id] ?: 0 }
                        .thenBy { it.nombre.lowercase() }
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

        val (draftComputed, isTargetBelowSubtotal) = if (draft.isOpen) {
            val baseDraftAguinaldo = Aguinaldo(
                id = draft.editingId ?: "draft",
                name = draft.name.trim(),
                laborCost = 0.0,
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
            val baseComputed = AguinaldoCalculator.compute(baseDraftAguinaldo, productsById)
            val targetTrimmed = draft.targetPriceText.trim()
            if (targetTrimmed.isEmpty()) {
                baseComputed to false
            } else {
                val parsedTarget = targetTrimmed.toDoubleOrNull()
                if (parsedTarget != null && parsedTarget.isFinite() && parsedTarget >= 0.0) {
                    val roundedTarget = AguinaldoCalculator.round2(parsedTarget)
                    if (roundedTarget < baseComputed.productsSubtotal) {
                        baseComputed to true
                    } else {
                        val derivedLabor = AguinaldoCalculator.round2(roundedTarget - baseComputed.productsSubtotal)
                        val computedWithLabor = if (derivedLabor > 0.0) {
                            AguinaldoCalculator.compute(
                                baseDraftAguinaldo.copy(laborCost = derivedLabor),
                                productsById
                            )
                        } else {
                            baseComputed
                        }
                        computedWithLabor to false
                    }
                } else {
                    baseComputed to false
                }
            }
        } else {
            null to false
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
            draftTargetPriceText = draft.targetPriceText,
            isTargetPriceBelowSubtotal = isTargetBelowSubtotal,
            draftItems = draft.items,
            draftPictures = draft.pictures,
            removedPictureIds = draft.removedPictureIds,
            pictureError = draft.pictureError,
            draftComputed = draftComputed,
            formError = draft.formError,
            isSaving = draft.isSaving,
            pickerSearchQuery = pickerQuery,
            pickerProducts = pickerProducts,
            addedProductIds = draft.items.map { it.productId }.toSet(),
            aguinaldoToDelete = control.aguinaldoToDelete,
            isDeleting = control.isDeleting,
            duplicatingAguinaldoId = control.duplicatingAguinaldoId,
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
            targetPriceText = "",
            items = emptyList()
        )
    }

    fun openEditDialog(computed: ComputedAguinaldo) {
        _pickerSearchQuery.value = ""
        val aguinaldo = computed.aguinaldo
        val targetText = if (aguinaldo.laborCost > 0.0) {
            formatDecimalInput(computed.finalSalePrice)
        } else {
            ""
        }
        val draftItems = computed.items.map { ci ->
            AguinaldoDraftItem(
                itemId = ci.item.id,
                productId = ci.item.productId,
                piecesText = formatPieceCount(ci.item.pieces),
                priceTier = ci.item.priceTier
            )
        }
        val draftPictures = aguinaldo.pictures
            .take(MAX_AGUINALDO_PICTURES)
            .mapIndexed { index, pic ->
                AguinaldoDraftPicture(
                    draftKey = "existing-${pic.id}",
                    existingId = pic.id,
                    storagePath = pic.storagePath,
                    mimeType = pic.mimeType,
                    fileSizeBytes = pic.fileSizeBytes,
                    localBytes = null,
                    localFilePath = pic.localFilePath,
                    sortOrder = index
                )
            }
        _draftState.value = DraftInternalState(
            isOpen = true,
            step = AguinaldoFormStep.SELECT_PRODUCTS,
            editingId = aguinaldo.id,
            name = aguinaldo.name,
            targetPriceText = targetText,
            items = draftItems,
            pictures = draftPictures,
            removedPictureIds = emptySet(),
            pictureError = null
        )
    }

    fun dismissFormDialog() {
        _pickerSearchQuery.value = ""
        _draftState.value = DraftInternalState(isOpen = false)
    }

    fun onPicturesPicked(picked: List<PickedPictureData>) {
        if (picked.isEmpty()) return
        _draftState.update { current ->
            val remainingSlots = (MAX_AGUINALDO_PICTURES - current.pictures.size).coerceAtLeast(0)
            if (remainingSlots == 0) {
                return@update current.copy(
                    formError = AguinaldoFormError.PictureLimitExceeded(MAX_AGUINALDO_PICTURES)
                )
            }
            val accepted = picked.take(remainingSlots)
            val newDrafts = accepted.mapIndexed { idx, data ->
                AguinaldoDraftPicture(
                    draftKey = "new-${generateUUID()}",
                    existingId = null,
                    storagePath = null,
                    mimeType = data.mimeType,
                    fileSizeBytes = data.bytes.size.toLong(),
                    localBytes = data.bytes,
                    localFilePath = null,
                    sortOrder = current.pictures.size + idx
                )
            }
            val limitExceeded = picked.size > remainingSlots
            current.copy(
                pictures = current.pictures + newDrafts,
                pictureError = null,
                formError = if (limitExceeded) {
                    AguinaldoFormError.PictureLimitExceeded(MAX_AGUINALDO_PICTURES)
                } else if (current.formError is AguinaldoFormError.PictureLimitExceeded) {
                    null
                } else {
                    current.formError
                }
            )
        }
    }

    fun onPictureCaptured(captured: PickedPictureData) {
        onPicturesPicked(listOf(captured))
    }

    fun onPictureSelectionError(message: String) {
        val clean = message.trim()
        if (clean.isEmpty()) return
        _draftState.update { it.copy(pictureError = clean) }
    }

    fun removeDraftPicture(draftKey: String) {
        _draftState.update { current ->
            val target = current.pictures.find { it.draftKey == draftKey } ?: return@update current
            val remaining = current.pictures
                .filterNot { it.draftKey == draftKey }
                .mapIndexed { index, pic -> pic.copy(sortOrder = index) }
            val updatedRemoved = if (!target.existingId.isNullOrBlank()) {
                current.removedPictureIds + target.existingId
            } else {
                current.removedPictureIds
            }
            current.copy(
                pictures = remaining,
                removedPictureIds = updatedRemoved,
                pictureError = null,
                formError = if (current.formError is AguinaldoFormError.PictureLimitExceeded) {
                    null
                } else {
                    current.formError
                }
            )
        }
    }

    fun clearPictureError() {
        _draftState.update { current ->
            current.copy(
                pictureError = null,
                formError = if (current.formError is AguinaldoFormError.PictureLimitExceeded) {
                    null
                } else {
                    current.formError
                }
            )
        }
    }

    fun onDraftNameChange(name: String) {
        _draftState.update { it.copy(name = name, formError = null) }
    }

    fun onDraftTargetPriceChange(text: String) {
        if (text.isEmpty() || text.matches(CURRENCY_INPUT_REGEX)) {
            _draftState.update { it.copy(targetPriceText = text, formError = null) }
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

        if (draft.items.isEmpty()) {
            _draftState.update { it.copy(formError = AguinaldoFormError.NoItems) }
            return
        }

        val itemInputs = mutableListOf<AguinaldoItemInput>()
        val draftModelItems = mutableListOf<AguinaldoItem>()
        for ((index, draftItem) in draft.items.withIndex()) {
            val (itemId, productId, piecesText, priceTier) = draftItem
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
            draftModelItems.add(
                AguinaldoItem(
                    id = itemId ?: "draft-item-$index",
                    aguinaldoId = draft.editingId ?: "draft",
                    productId = productId,
                    pieces = pieces,
                    priceTier = priceTier,
                    sortOrder = index,
                    isActive = true
                )
            )
        }

        val productsSubtotal = AguinaldoCalculator.compute(
            Aguinaldo(
                id = draft.editingId ?: "draft",
                name = cleanName,
                laborCost = 0.0,
                isActive = true,
                items = draftModelItems
            ),
            _latestProductsById.value
        ).productsSubtotal

        val targetTrimmed = draft.targetPriceText.trim()
        val laborCost = if (targetTrimmed.isEmpty()) {
            0.0
        } else {
            val parsedTarget = targetTrimmed.toDoubleOrNull()
            if (parsedTarget == null || !parsedTarget.isFinite() || parsedTarget < 0.0) {
                _draftState.update { it.copy(formError = AguinaldoFormError.InvalidTargetPrice) }
                return
            }
            val roundedTarget = AguinaldoCalculator.round2(parsedTarget)
            if (roundedTarget < productsSubtotal) {
                _draftState.update { it.copy(formError = AguinaldoFormError.TargetBelowSubtotal) }
                return
            }
            AguinaldoCalculator.round2(roundedTarget - productsSubtotal)
        }

        if (draft.pictures.size > MAX_AGUINALDO_PICTURES) {
            _draftState.update {
                it.copy(formError = AguinaldoFormError.PictureLimitExceeded(MAX_AGUINALDO_PICTURES))
            }
            return
        }

        val pictureInputs = draft.pictures
            .take(MAX_AGUINALDO_PICTURES)
            .map { pic ->
                AguinaldoPictureInput(
                    id = pic.existingId,
                    storagePath = pic.storagePath,
                    mimeType = pic.mimeType,
                    fileSizeBytes = pic.fileSizeBytes,
                    localBytes = pic.localBytes,
                    localFilePath = pic.localFilePath
                )
            }

        _draftState.update { it.copy(isSaving = true, formError = null, pictureError = null) }
        viewModelScope.launch {
            val result = saveAguinaldoUseCase(
                id = draft.editingId,
                name = cleanName,
                laborCost = laborCost,
                items = itemInputs,
                pictures = pictureInputs
            )
            result.onSuccess {
                _pickerSearchQuery.value = ""
                _draftState.value = DraftInternalState(isOpen = false)
                _listControlState.update { it.copy(bannerMessage = AguinaldoBannerMessage.Saved) }
                launch(Dispatchers.IO) {
                    triggerSyncIfConfigured()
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

    fun duplicateAguinaldo(
        computed: ComputedAguinaldo,
        copiedName: String = "${computed.aguinaldo.name.trim()} (Copia)",
        pictureLoadErrorMessage: String = "No se pudieron copiar las imágenes del aguinaldo. Verifica tu conexión e inténtalo de nuevo."
    ) {
        if (_listControlState.value.duplicatingAguinaldoId != null) return

        val aguinaldo = computed.aguinaldo
        val targetName = copiedName.trim().ifBlank { "${aguinaldo.name.trim()} (Copia)" }
        _listControlState.update {
            it.copy(
                duplicatingAguinaldoId = aguinaldo.id,
                bannerMessage = null
            )
        }

        viewModelScope.launch {
            try {
                val activeItems = aguinaldo.items
                    .filter { it.isActive }
                    .sortedBy { it.sortOrder }
                val itemInputs = activeItems.map { item ->
                    AguinaldoItemInput(
                        id = null,
                        productId = item.productId,
                        pieces = item.pieces,
                        priceTier = item.priceTier
                    )
                }

                val activePictures = aguinaldo.pictures
                    .filter { it.isActive }
                    .sortedBy { it.sortOrder }
                    .take(MAX_AGUINALDO_PICTURES)
                val pictureInputs = mutableListOf<AguinaldoPictureInput>()
                for (pic in activePictures) {
                    val bytes = pictureLoader?.loadPictureBytes(pic)?.takeIf { it.isNotEmpty() }
                    if (bytes == null) {
                        _listControlState.update {
                            it.copy(
                                duplicatingAguinaldoId = null,
                                bannerMessage = AguinaldoBannerMessage.DuplicateError(pictureLoadErrorMessage)
                            )
                        }
                        return@launch
                    }
                    pictureInputs.add(
                        AguinaldoPictureInput(
                            id = null,
                            storagePath = null,
                            mimeType = pic.mimeType,
                            fileSizeBytes = bytes.size.toLong(),
                            localBytes = bytes,
                            localFilePath = null
                        )
                    )
                }

                val result = saveAguinaldoUseCase(
                    id = null,
                    name = targetName,
                    laborCost = aguinaldo.laborCost,
                    items = itemInputs,
                    pictures = pictureInputs
                )
                result.onSuccess {
                    _listControlState.update {
                        it.copy(
                            duplicatingAguinaldoId = null,
                            bannerMessage = AguinaldoBannerMessage.Duplicated
                        )
                    }
                    launch(Dispatchers.IO) {
                        triggerSyncIfConfigured()
                    }
                }.onFailure { error ->
                    _listControlState.update {
                        it.copy(
                            duplicatingAguinaldoId = null,
                            bannerMessage = AguinaldoBannerMessage.DuplicateError(error.message)
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _listControlState.update {
                    it.copy(
                        duplicatingAguinaldoId = null,
                        bannerMessage = AguinaldoBannerMessage.DuplicateError(e.message)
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
                target.aguinaldo.pictures.forEach { pic ->
                    pictureLoader?.evict(pic.storagePath)
                }
                _listControlState.update {
                    it.copy(
                        aguinaldoToDelete = null,
                        isDeleting = false,
                        bannerMessage = AguinaldoBannerMessage.Deleted
                    )
                }
                launch(Dispatchers.IO) {
                    triggerSyncIfConfigured()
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
        if (isSharingQuote) return
        val state = uiState.value
        val document = state.receiptPreviewDocument ?: return
        val plainText = state.receiptPlainText ?: return
        val pictures = state.quoteTarget?.aguinaldo?.pictures
            ?.take(MAX_AGUINALDO_PICTURES)
            .orEmpty()

        isSharingQuote = true
        viewModelScope.launch {
            try {
                val attachments = loadQuoteAttachments(pictures)
                QuoteShareHelper.shareQuoteReceipt(
                    document = document,
                    plainTextSummary = plainText,
                    title = title,
                    attachments = attachments,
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
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _quoteState.update {
                    it.copy(actionMessage = AguinaldoQuoteActionMessage.ShareError(e.message))
                }
            } finally {
                isSharingQuote = false
            }
        }
    }

    internal suspend fun loadQuoteAttachments(pictures: List<AguinaldoPicture>): List<SharedQuoteAttachment> {
        val loader = pictureLoader ?: return emptyList()
        if (pictures.isEmpty()) return emptyList()
        val attachments = mutableListOf<SharedQuoteAttachment>()
        pictures.sortedBy { it.sortOrder }.forEachIndexed { index, pic ->
            val bytes = loader.loadPictureBytes(pic)?.takeIf { it.isNotEmpty() } ?: return@forEachIndexed
            val ext = aguinaldoPictureExtensionForMimeType(pic.mimeType) ?: "webp"
            attachments.add(
                SharedQuoteAttachment(
                    bytes = bytes,
                    mimeType = pic.mimeType,
                    fileName = "foto_${index + 1}.$ext"
                )
            )
        }
        return attachments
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

    private suspend fun triggerSyncIfConfigured() {
        try {
            val url = settingsRepository.supabaseUrlFlow.first()
            val key = settingsRepository.supabaseKeyFlow.first()
            if (url.isNotBlank() && key.isNotBlank()) {
                syncRepository.syncAll(force = true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Local save/delete already succeeded; offline-safe
        }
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
