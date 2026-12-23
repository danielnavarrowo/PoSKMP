package com.dnavarro.poskmp.ui.venta

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dnavarro.poskmp.data.ProductRepository
import com.dnavarro.poskmp.data.SettingsRepository
import com.dnavarro.poskmp.db.Products
import com.dnavarro.poskmp.domain.model.Customer
import com.dnavarro.poskmp.domain.model.CustomerDiscountType
import com.dnavarro.poskmp.domain.model.CustomerPriceCalculator
import com.dnavarro.poskmp.domain.model.ReceiptDocument
import com.dnavarro.poskmp.domain.model.ReceiptItem
import com.dnavarro.poskmp.domain.model.SaleItem
import com.dnavarro.poskmp.domain.pricing.AguinaldoCalculator
import com.dnavarro.poskmp.domain.receipt.ReceiptFormatter
import com.dnavarro.poskmp.domain.usecase.FindProductByBarcodeUseCase
import com.dnavarro.poskmp.domain.usecase.GetCustomersUseCase
import com.dnavarro.poskmp.domain.usecase.GetProductsUseCase
import com.dnavarro.poskmp.domain.usecase.OpenCashDrawerUseCase
import com.dnavarro.poskmp.domain.usecase.PrintReceiptUseCase
import com.dnavarro.poskmp.domain.usecase.RecordSaleUseCase
import com.dnavarro.poskmp.domain.usecase.SaveProductUseCase
import com.dnavarro.poskmp.ui.CartItem
import com.dnavarro.poskmp.ui.PriceTier
import com.dnavarro.poskmp.ui.ProductSortField
import com.dnavarro.poskmp.ui.ProductSortOrder
import com.dnavarro.poskmp.util.currentTimeMillis
import com.dnavarro.poskmp.util.generateUUID
import com.dnavarro.poskmp.util.matchesSearchQuery
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.math.roundToInt
import kotlin.math.roundToLong

import com.dnavarro.poskmp.data.sync.SyncRepository
import com.dnavarro.poskmp.data.sync.SyncStateEnum
import kotlinx.coroutines.Dispatchers

/**
 * ViewModel for Venta screen managing product flow, barcode search, customers, and cart updates.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class VentaViewModel(
    private val repository: ProductRepository,
    private val settingsRepository: SettingsRepository,
    private val getProductsUseCase: GetProductsUseCase = GetProductsUseCase(repository),
    private val findProductByBarcodeUseCase: FindProductByBarcodeUseCase = FindProductByBarcodeUseCase(repository),
    private val saveProductUseCase: SaveProductUseCase = SaveProductUseCase(repository),
    getCustomersUseCase: GetCustomersUseCase,
    private val recordSaleUseCase: RecordSaleUseCase,
    private val syncRepository: SyncRepository,
    private val printReceiptUseCase: PrintReceiptUseCase,
    private val openCashDrawerUseCase: OpenCashDrawerUseCase,
    getActiveShiftUseCase: com.dnavarro.poskmp.domain.usecase.GetActiveShiftUseCase,
    getCashiersUseCase: com.dnavarro.poskmp.domain.usecase.GetCashiersUseCase,
    private val openShiftUseCase: com.dnavarro.poskmp.domain.usecase.OpenShiftUseCase,
    private val recordCashMovementUseCase: com.dnavarro.poskmp.domain.usecase.RecordCashMovementUseCase,
    private val shiftRepository: com.dnavarro.poskmp.data.ShiftRepository
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    private val _selectedCategory = MutableStateFlow<String?>(null)
    private val _catalogSortField = MutableStateFlow(ProductSortField.NOMBRE)
    private val _catalogSortOrder = MutableStateFlow(ProductSortOrder.ASC)
    private val _cartItems = MutableStateFlow<List<CartItem>>(emptyList())
    private val _heldTickets = MutableStateFlow<List<HeldTicket>>(emptyList())
    private val _cartHistory = mutableListOf<List<CartItem>>()
    private val _canUndo = MutableStateFlow(false)

    private val _selectedCustomer = MutableStateFlow<Customer?>(null)
    private val _customerSearchQuery = MutableStateFlow("")
    private val _showCustomerDialog = MutableStateFlow(false)
    private val _lastReceipt = MutableStateFlow<ReceiptDocument?>(null)
    private val _printState = MutableStateFlow(ReceiptPrintInternalState())
    private val _shouldOpenTicketPane = MutableStateFlow(false)
    val shouldOpenTicketPane: StateFlow<Boolean> = _shouldOpenTicketPane.asStateFlow()

    private val _isOpeningShift = MutableStateFlow(false)
    private val _openShiftError = MutableStateFlow<String?>(null)
    private val _showInflowDialog = MutableStateFlow(false)
    private val _showOutflowDialog = MutableStateFlow(false)
    private val _isRecordingMovement = MutableStateFlow(false)
    private val _shiftActionError = MutableStateFlow<String?>(null)
    private val _shiftActionSuccess = MutableStateFlow<String?>(null)

    private data class ReceiptDialogState(
        val customerSearchQuery: String,
        val showCustomerDialog: Boolean,
        val lastReceipt: ReceiptDocument?,
        val printState: ReceiptPrintInternalState
    )

    private data class ShiftState(
        val activeShift: com.dnavarro.poskmp.domain.model.CashierShift?,
        val cashiers: List<com.dnavarro.poskmp.domain.model.Cashier>,
        val isOpeningShift: Boolean,
        val openShiftError: String?,
        val showInflowDialog: Boolean,
        val showOutflowDialog: Boolean,
        val isRecordingMovement: Boolean,
        val shiftActionError: String?,
        val shiftActionSuccess: String?,
        val activeShiftMovements: List<com.dnavarro.poskmp.domain.model.CashMovement>
    )

    private data class ReceiptPrintInternalState(
        val isPrinting: Boolean = false,
        val hasError: Boolean = false,
        val errorMessage: String? = null,
        val successful: Boolean = false
    )

    private val _productsFlow = _searchQuery.flatMapLatest { query ->
        getProductsUseCase(query = query, activeOnly = true)
    }

    private val _allActiveProductsFlow = repository.getActiveProducts()

    private val _availableCategoriesFlow = _allActiveProductsFlow.map { products ->
        products
            .mapNotNull { it.categoria }
            .filter { it.isNotBlank() }
            .distinct()
            .sorted()
    }.distinctUntilChanged()

    private val _activeShiftFlow = getActiveShiftUseCase()

    private val _activeShiftMovementsFlow = _activeShiftFlow.flatMapLatest { shift ->
        if (shift != null) {
            shiftRepository.getMovementsForShiftFlow(shift.id)
        } else {
            kotlinx.coroutines.flow.flowOf(emptyList())
        }
    }

    private val _deviceCashiersFlow = combine(
        getCashiersUseCase(),
        settingsRepository.deviceIdFlow
    ) { cashiers, deviceId ->
        if (deviceId.isBlank()) {
            cashiers
        } else {
            cashiers.filter { it.deviceId == deviceId }
        }
    }

    private val _shiftFlow = combine(
        combine(
            _activeShiftFlow,
            _deviceCashiersFlow,
            _isOpeningShift,
            _openShiftError
        ) { activeShift, cashiers, isOpening, error ->
            Tuple4(activeShift, cashiers, isOpening, error)
        },
        combine(
            _showInflowDialog,
            _showOutflowDialog,
            _isRecordingMovement,
            _shiftActionError,
            _shiftActionSuccess
        ) { inDialog, outDialog, recording, actError, actSuccess ->
            Tuple5(inDialog, outDialog, recording, actError, actSuccess)
        },
        _activeShiftMovementsFlow
    ) { (activeShift, cashiers, isOpening, error), (inDialog, outDialog, recording, actError, actSuccess), movements ->
        ShiftState(
            activeShift = activeShift,
            cashiers = cashiers,
            isOpeningShift = isOpening,
            openShiftError = error,
            showInflowDialog = inDialog,
            showOutflowDialog = outDialog,
            isRecordingMovement = recording,
            shiftActionError = actError,
            shiftActionSuccess = actSuccess,
            activeShiftMovements = movements
        )
    }

    private val _salesStatsFlow = repository.getProductSalesStats()

    private var lastCatalogRawProducts: List<Products>? = null
    private var lastCatalogSortField: ProductSortField? = null
    private var lastCatalogSortOrder: ProductSortOrder? = null
    private var lastCatalogSearchQuery: String? = null
    private var lastCatalogSalesStats: Map<String, com.dnavarro.poskmp.domain.model.ProductSalesStats>? = null
    private var cachedDisplayedCatalogProducts: List<Products> = emptyList()

    private fun getOrComputeDisplayedCatalogProducts(
        products: List<Products>,
        sortField: ProductSortField,
        sortOrder: ProductSortOrder,
        searchQuery: String,
        salesStats: Map<String, com.dnavarro.poskmp.domain.model.ProductSalesStats>
    ): List<Products> {
        if (products === lastCatalogRawProducts &&
            sortField == lastCatalogSortField &&
            sortOrder == lastCatalogSortOrder &&
            searchQuery == lastCatalogSearchQuery &&
            salesStats === lastCatalogSalesStats
        ) {
            return cachedDisplayedCatalogProducts
        }
        val computed = computeDisplayedCatalogProducts(products, sortField, sortOrder, searchQuery, salesStats)
        lastCatalogRawProducts = products
        lastCatalogSortField = sortField
        lastCatalogSortOrder = sortOrder
        lastCatalogSearchQuery = searchQuery
        lastCatalogSalesStats = salesStats
        cachedDisplayedCatalogProducts = computed
        return computed
    }

    val uiState: StateFlow<VentaUiState> = combine(
        combine(
            combine(
                _searchQuery,
                _productsFlow,
                _selectedCategory,
                _cartItems,
                _heldTickets
            ) { q, products, cat, cart, held ->
                Tuple5(q, products, cat, cart, held)
            },
            _catalogSortField,
            _catalogSortOrder,
            _salesStatsFlow
        ) { core, sortField, sortOrder, salesStats ->
            Tuple4(core, sortField, sortOrder, salesStats)
        },
        combine(
            combine(
                _canUndo,
                settingsRepository.defaultRetailMarginFlow,
                settingsRepository.defaultWholesaleMarginFlow,
                settingsRepository.defaultDeliveryMarginFlow,
                settingsRepository.ventaSplitRatioFlow
            ) { canUndo, retailMargin, wholesaleMargin, deliveryMargin, ventaSplitRatio ->
                Tuple5(canUndo, retailMargin, wholesaleMargin, deliveryMargin, ventaSplitRatio)
            },
            combine(
                settingsRepository.useProductTableInCatalogFlow,
                getCustomersUseCase(),
                _selectedCustomer,
                settingsRepository.swapVentaLayoutOrderFlow,
                settingsRepository.beepOnBarcodeScanFlow
            ) { useProductTableInCatalog, customers, selectedCustomer, swapVentaLayoutOrder, beepOnBarcodeScan ->
                Tuple5(useProductTableInCatalog, customers, selectedCustomer, swapVentaLayoutOrder, beepOnBarcodeScan)
            }
        ) { (canUndo, retailMargin, wholesaleMargin, deliveryMargin, ventaSplitRatio), (useProductTableInCatalog, customers, selectedCustomer, swapVentaLayoutOrder, beepOnBarcodeScan) ->
            VentaCatalogConfig(
                canUndo = canUndo,
                defaultRetailMargin = retailMargin,
                defaultWholesaleMargin = wholesaleMargin,
                defaultDeliveryMargin = deliveryMargin,
                useProductTableInCatalog = useProductTableInCatalog,
                customers = customers,
                selectedCustomer = selectedCustomer,
                swapVentaLayoutOrder = swapVentaLayoutOrder,
                beepOnBarcodeScan = beepOnBarcodeScan,
                ventaSplitRatio = ventaSplitRatio
            )
        },
        combine(
            _customerSearchQuery,
            _showCustomerDialog,
            _lastReceipt,
            _printState
        ) { cQuery, showDialog, lastReceipt, printState ->
            ReceiptDialogState(cQuery, showDialog, lastReceipt, printState)
        },
        combine(
            combine(
                combine(
                    combine(
                        settingsRepository.roundRetailPriceFlow,
                        settingsRepository.roundWholesalePriceFlow,
                        settingsRepository.roundDeliveryPriceFlow,
                        settingsRepository.roundTicketTotalFlow
                    ) { roundRetailPrice, roundWholesalePrice, roundDeliveryPrice, roundTicketTotal ->
                        VentaRoundingConfig(roundRetailPrice, roundWholesalePrice, roundDeliveryPrice, roundTicketTotal)
                    },
                    settingsRepository.disallowCardPaymentOnWholesaleFlow,
                    settingsRepository.prioritizeDeliveryPriceFlow
                ) { rounding, disallowCardPaymentOnWholesale, prioritizeDeliveryPrice ->
                    Triple(rounding, disallowCardPaymentOnWholesale, prioritizeDeliveryPrice)
                },
                combine(
                    combine(
                        settingsRepository.autoWholesaleByQuantityFlow,
                        settingsRepository.autoWholesaleQuantityThresholdFlow,
                        settingsRepository.autoWholesaleByTicketTotalFlow,
                        settingsRepository.autoWholesaleTicketTotalThresholdFlow,
                        settingsRepository.autoLookupBarcodeProductsFlow
                    ) { autoWholesaleByQuantity, autoWholesaleQuantityThreshold, autoWholesaleByTicketTotal, autoWholesaleTicketTotalThreshold, autoLookupBarcodeProducts ->
                        Tuple5(autoWholesaleByQuantity, autoWholesaleQuantityThreshold, autoWholesaleByTicketTotal, autoWholesaleTicketTotalThreshold, autoLookupBarcodeProducts)
                    },
                    combine(
                        settingsRepository.geminiGroundingEnabledFlow,
                        settingsRepository.geminiApiKeyFlow,
                        settingsRepository.googleSearchEngineIdFlow,
                        settingsRepository.googleSearchApiKeyFlow
                    ) { geminiEnabled, geminiKey, searchEngineId, searchApiKey ->
                        VentaAiAndSearch(geminiEnabled, geminiKey, searchEngineId, searchApiKey)
                    }
                ) { autoWholesale, aiSearch ->
                    Pair(autoWholesale, aiSearch)
                }
            ) { (rounding, disallowCardPaymentOnWholesale, prioritizeDeliveryPrice),
                (autoWholesale, aiSearch) ->
                VentaPricingConfig(
                    roundRetailPrice = rounding.retail,
                    roundWholesalePrice = rounding.wholesale,
                    roundDeliveryPrice = rounding.delivery,
                    roundTicketTotal = rounding.ticketTotal,
                    disallowCardPaymentOnWholesale = disallowCardPaymentOnWholesale,
                    prioritizeDeliveryPrice = prioritizeDeliveryPrice,
                    autoWholesaleByQuantity = autoWholesale.a,
                    autoWholesaleQuantityThreshold = autoWholesale.b,
                    autoWholesaleByTicketTotal = autoWholesale.c,
                    autoWholesaleTicketTotalThreshold = autoWholesale.d,
                    autoLookupBarcodeProducts = autoWholesale.e,
                    geminiGroundingEnabled = aiSearch.geminiEnabled,
                    geminiApiKey = aiSearch.geminiKey,
                    googleSearchEngineId = aiSearch.googleSearchEngineId,
                    googleSearchApiKey = aiSearch.googleSearchApiKey
                )
            },
            settingsRepository.receiptSettingsFlow,
            _shiftFlow
        ) { pricingSettings, receiptSettings, shiftState ->
            Triple(pricingSettings, receiptSettings, shiftState)
        },
        combine(
            syncRepository.syncState,
            _allActiveProductsFlow,
            _availableCategoriesFlow,
            _shouldOpenTicketPane
        ) { syncState, allActive, categories, shouldOpenTicketPane ->
            Tuple4(syncState, allActive, categories, shouldOpenTicketPane)
        }
    ) { (core, sortField, sortOrder, salesStats),
        catalogConfig,
        receiptDialogState,
        (pricingSettings, receiptSettings, shiftState),
        (syncState, allActiveProducts, allCats, shouldOpenTicketPane) ->
        val (q, products, cat, cart, held) = core
        val displayedCatalog = getOrComputeDisplayedCatalogProducts(products, sortField, sortOrder, q, salesStats)
        val (cQuery, showDialog, lastReceipt, printState) = receiptDialogState
        val filteredCust = if (cQuery.isBlank()) {
            catalogConfig.customers
        } else {
            val query = cQuery.trim()
            catalogConfig.customers.filter {
                it.nombre.matchesSearchQuery(query) ||
                        it.telefono.matchesSearchQuery(query) ||
                        it.direccion.matchesSearchQuery(query)
            }
        }

        VentaUiState(
            searchQuery = q,
            activeProducts = products,
            displayedCatalogProducts = displayedCatalog,
            catalogSortField = sortField,
            catalogSortOrder = sortOrder,
            allActiveProducts = allActiveProducts,
            availableCategories = allCats,
            selectedCategory = cat,
            cartItems = cart,
            heldTickets = held,
            canUndo = catalogConfig.canUndo,
            defaultRetailMargin = catalogConfig.defaultRetailMargin,
            defaultWholesaleMargin = catalogConfig.defaultWholesaleMargin,
            defaultDeliveryMargin = catalogConfig.defaultDeliveryMargin,
            roundRetailPrice = pricingSettings.roundRetailPrice,
            roundWholesalePrice = pricingSettings.roundWholesalePrice,
            roundDeliveryPrice = pricingSettings.roundDeliveryPrice,
            roundTicketTotal = pricingSettings.roundTicketTotal,
            disallowCardPaymentOnWholesale = pricingSettings.disallowCardPaymentOnWholesale,
            prioritizeDeliveryPrice = pricingSettings.prioritizeDeliveryPrice,
            autoWholesaleByQuantity = pricingSettings.autoWholesaleByQuantity,
            autoWholesaleQuantityThreshold = pricingSettings.autoWholesaleQuantityThreshold,
            autoWholesaleByTicketTotal = pricingSettings.autoWholesaleByTicketTotal,
            autoWholesaleTicketTotalThreshold = pricingSettings.autoWholesaleTicketTotalThreshold,
            autoLookupBarcodeProducts = pricingSettings.autoLookupBarcodeProducts,
            geminiGroundingEnabled = pricingSettings.geminiGroundingEnabled,
            geminiApiKey = pricingSettings.geminiApiKey,
            googleSearchEngineId = pricingSettings.googleSearchEngineId,
            googleSearchApiKey = pricingSettings.googleSearchApiKey,
            useProductTableInCatalog = catalogConfig.useProductTableInCatalog,
            swapVentaLayoutOrder = catalogConfig.swapVentaLayoutOrder,
            beepOnBarcodeScan = catalogConfig.beepOnBarcodeScan,
            ventaSplitRatio = catalogConfig.ventaSplitRatio,
            isLoading = false,
            customers = catalogConfig.customers,
            filteredCustomers = filteredCust,
            selectedCustomer = catalogConfig.selectedCustomer,
            customerSearchQuery = cQuery,
            showCustomerDialog = showDialog,
            isSyncing = syncState == SyncStateEnum.SYNCING,
            receiptSettings = receiptSettings,
            lastReceipt = lastReceipt,
            isPrintingReceipt = printState.isPrinting,
            receiptPrintError = printState.hasError,
            receiptPrintErrorMessage = printState.errorMessage,
            receiptPrintSuccessful = printState.successful,
            activeShift = shiftState.activeShift,
            cashiers = shiftState.cashiers,
            isOpeningShift = shiftState.isOpeningShift,
            openShiftError = shiftState.openShiftError,
            showInflowDialog = shiftState.showInflowDialog,
            showOutflowDialog = shiftState.showOutflowDialog,
            isRecordingMovement = shiftState.isRecordingMovement,
            shiftActionError = shiftState.shiftActionError,
            shiftActionSuccess = shiftState.shiftActionSuccess,
            activeShiftMovements = shiftState.activeShiftMovements,
            salesStats = salesStats,
            shouldOpenTicketPane = shouldOpenTicketPane
        )
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = VentaUiState(isLoading = true)
    )

    fun onCatalogSortChanged(field: ProductSortField, order: ProductSortOrder) {
        _catalogSortField.value = field
        _catalogSortOrder.value = order
    }

    init {
        viewModelScope.launch {
            try {
                settingsRepository.getOrCreateDeviceId()
            } catch (_: Exception) {}
        }
        viewModelScope.launch {
            combine(
                settingsRepository.autoWholesaleByQuantityFlow,
                settingsRepository.autoWholesaleQuantityThresholdFlow,
                settingsRepository.autoWholesaleByTicketTotalFlow,
                settingsRepository.autoWholesaleTicketTotalThresholdFlow
            ) { byQty, qtyThreshold, byTotal, totalThreshold ->
                Tuple4(byQty, qtyThreshold, byTotal, totalThreshold)
            }.collect { (byQty, qtyThreshold, byTotal, totalThreshold) ->
                if (_cartItems.value.isNotEmpty()) {
                    val updated = applyPricingRules(
                        items = _cartItems.value,
                        autoWholesaleByQty = byQty,
                        quantityThreshold = qtyThreshold,
                        autoWholesaleByTotal = byTotal,
                        totalThreshold = totalThreshold
                    )
                    if (updated != _cartItems.value) {
                        _cartItems.value = updated
                    }
                }
            }
        }
    }

    fun openShift(cashierId: String, pin: String, initialCash: Double, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isOpeningShift.value = true
            _openShiftError.value = null
            val result = openShiftUseCase(cashierId, pin, initialCash)
            _isOpeningShift.value = false
            if (result.isSuccess) {
                onSuccess()
            } else {
                _openShiftError.value = result.exceptionOrNull()?.message ?: "Error al abrir turno"
            }
        }
    }

    fun clearOpenShiftError() {
        _openShiftError.value = null
    }

    fun dismissShiftDialogs() {
        _showInflowDialog.value = false
        _showOutflowDialog.value = false
        _shiftActionError.value = null
    }

    fun recordCashMovement(type: com.dnavarro.poskmp.domain.model.CashMovementType, amount: Double, reason: String) {
        val activeShift = uiState.value.activeShift
        if (activeShift == null) {
            _shiftActionError.value = "No hay ningún turno activo para registrar movimientos."
            return
        }
        viewModelScope.launch {
            _isRecordingMovement.value = true
            _shiftActionError.value = null
            val result = recordCashMovementUseCase(
                shiftId = activeShift.id,
                cashierId = activeShift.cashierId,
                type = type,
                amount = amount,
                reason = reason
            )
            _isRecordingMovement.value = false
            if (result.isSuccess) {
                _showInflowDialog.value = false
                _showOutflowDialog.value = false
                _shiftActionSuccess.value = if (type == com.dnavarro.poskmp.domain.model.CashMovementType.ENTRADA) {
                    "Entrada de efectivo registrada"
                } else {
                    "Salida de efectivo registrada"
                }
            } else {
                _shiftActionError.value = result.exceptionOrNull()?.message ?: "Error al registrar movimiento"
            }
        }
    }

    private data class Tuple4<A, B, C, D>(
        val a: A,
        val b: B,
        val c: C,
        val d: D
    )

    private data class Tuple5<A, B, C, D, E>(
        val a: A,
        val b: B,
        val c: C,
        val d: D,
        val e: E
    )

    private data class VentaCatalogConfig(
        val canUndo: Boolean = false,
        val defaultRetailMargin: Double = 0.0,
        val defaultWholesaleMargin: Double = 0.0,
        val defaultDeliveryMargin: Double = 0.0,
        val useProductTableInCatalog: Boolean = false,
        val customers: List<Customer> = emptyList(),
        val selectedCustomer: Customer? = null,
        val swapVentaLayoutOrder: Boolean = false,
        val beepOnBarcodeScan: Boolean = false,
        val ventaSplitRatio: Float = 0.6f
    )

    private data class VentaAiAndSearch(
        val geminiEnabled: Boolean,
        val geminiKey: String,
        val googleSearchEngineId: String,
        val googleSearchApiKey: String
    )

    private data class VentaRoundingConfig(
        val retail: Boolean,
        val wholesale: Boolean,
        val delivery: Boolean,
        val ticketTotal: Boolean
    )

    private data class VentaPricingConfig(
        val roundRetailPrice: Boolean = false,
        val roundWholesalePrice: Boolean = false,
        val roundDeliveryPrice: Boolean = false,
        val roundTicketTotal: Boolean = false,
        val disallowCardPaymentOnWholesale: Boolean = false,
        val prioritizeDeliveryPrice: Boolean = false,
        val autoWholesaleByQuantity: Boolean = false,
        val autoWholesaleQuantityThreshold: Int = 3,
        val autoWholesaleByTicketTotal: Boolean = false,
        val autoWholesaleTicketTotalThreshold: Double = 0.0,
        val autoLookupBarcodeProducts: Boolean = true,
        val geminiGroundingEnabled: Boolean = false,
        val geminiApiKey: String = "",
        val googleSearchEngineId: String = "",
        val googleSearchApiKey: String = ""
    )

    private fun pushCartHistory() {
        val current = _cartItems.value
        if (_cartHistory.isNotEmpty() && _cartHistory.last() == current) {
            return
        }
        _cartHistory.add(current)
        if (_cartHistory.size > 50) {
            _cartHistory.removeAt(0)
        }
        _canUndo.value = true
    }

    fun undoLastCartChange() {
        if (_cartHistory.isNotEmpty()) {
            val previous = _cartHistory.removeAt(_cartHistory.lastIndex)
            _cartItems.value = previous
            _canUndo.value = _cartHistory.isNotEmpty()
        }
    }

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
    }

    fun selectCustomer(customer: Customer?) {
        val previousCustomer = _selectedCustomer.value
        _selectedCustomer.value = customer
        _showCustomerDialog.value = false

        val customerChanged = customer?.id != previousCustomer?.id ||
                customer?.effectiveDiscountType != previousCustomer?.effectiveDiscountType ||
                customer?.porcentajeDescuento != previousCustomer?.porcentajeDescuento

        if (customerChanged) {
            val resetList = _cartItems.value.map { if (it.isPriceLocked) it else it.copy(manualTier = null) }
            val updated = applyPricingRules(resetList, customer = customer)
            if (updated != _cartItems.value) {
                pushCartHistory()
                _cartItems.value = updated
            }
        }
    }

    fun clearSelectedCustomer() {
        val previousCustomer = _selectedCustomer.value
        _selectedCustomer.value = null
        if (previousCustomer != null && previousCustomer.effectiveDiscountType != CustomerDiscountType.NONE) {
            val resetList = _cartItems.value.map {
                if (!it.isPriceLocked && it.manualTier == PriceTier.CUSTOMER_DISCOUNT) it.copy(manualTier = null) else it
            }
            val updated = applyPricingRules(resetList, customer = null)
            if (updated != _cartItems.value) {
                pushCartHistory()
                _cartItems.value = updated
            }
        }
    }

    private fun applyPricingRules(
        items: List<CartItem>,
        autoWholesaleByQty: Boolean = uiState.value.autoWholesaleByQuantity,
        quantityThreshold: Int = uiState.value.autoWholesaleQuantityThreshold,
        autoWholesaleByTotal: Boolean = uiState.value.autoWholesaleByTicketTotal,
        totalThreshold: Double = uiState.value.autoWholesaleTicketTotalThreshold,
        customer: Customer? = _selectedCustomer.value
    ): List<CartItem> {
        if (items.isEmpty()) return items

        val baseTicketTotal = items.sumOf {
            val unitBasePrice = if (it.originalPrice > 0.0) it.originalPrice else it.product.precio
            unitBasePrice * it.quantity
        }
        val qualifiesByTicketTotal = autoWholesaleByTotal && totalThreshold > 0.0 && baseTicketTotal >= totalThreshold
        val effectiveCustomerType = customer?.effectiveDiscountType ?: CustomerDiscountType.NONE
        val isCustomerCustomDiscount = effectiveCustomerType == CustomerDiscountType.COST_PLUS_PERCENTAGE ||
                effectiveCustomerType == CustomerDiscountType.RETAIL_MINUS_PERCENTAGE
        val isCustomerWholesale = effectiveCustomerType == CustomerDiscountType.WHOLESALE

        return items.map { item ->
            if (item.isPriceLocked) return@map item

            val targetTier: PriceTier
            val targetPrice: Double

            if (item.manualTier != null) {
                targetTier = item.manualTier
                targetPrice = when (targetTier) {
                    PriceTier.CUSTOMER_DISCOUNT -> {
                        if (isCustomerCustomDiscount) {
                            CustomerPriceCalculator.calculateEffectivePrice(
                                customer = customer,
                                retailPrice = item.originalPrice,
                                costPrice = item.product.costo,
                                wholesalePrice = item.product.precio_mayoreo
                            )
                        } else item.originalPrice
                    }
                    PriceTier.WHOLESALE -> {
                        if (item.product.precio_mayoreo > 0.0) item.product.precio_mayoreo else item.originalPrice
                    }
                    PriceTier.RETAIL -> item.originalPrice
                }
            } else {
                val qualifiesByQuantity = autoWholesaleByQty && quantityThreshold > 0 && item.quantity >= quantityThreshold
                val shouldAutoWholesale = qualifiesByTicketTotal || qualifiesByQuantity

                when {
                    isCustomerCustomDiscount -> {
                        targetTier = PriceTier.CUSTOMER_DISCOUNT
                        targetPrice = CustomerPriceCalculator.calculateEffectivePrice(
                            customer = customer,
                            retailPrice = item.originalPrice,
                            costPrice = item.product.costo,
                            wholesalePrice = item.product.precio_mayoreo
                        )
                    }
                    isCustomerWholesale && item.product.precio_mayoreo > 0.0 -> {
                        targetTier = PriceTier.WHOLESALE
                        targetPrice = item.product.precio_mayoreo
                    }
                    shouldAutoWholesale && item.product.precio_mayoreo > 0.0 -> {
                        targetTier = PriceTier.WHOLESALE
                        targetPrice = item.product.precio_mayoreo
                    }
                    else -> {
                        targetTier = PriceTier.RETAIL
                        targetPrice = item.originalPrice
                    }
                }
            }

            if (item.product.precio != targetPrice || item.appliedTier != targetTier) {
                item.copy(
                    product = item.product.copy(precio = targetPrice),
                    appliedTier = targetTier,
                    isManualWholesale = if (targetTier == PriceTier.WHOLESALE) true else if (targetTier == PriceTier.RETAIL && item.manualTier == PriceTier.RETAIL) false else null
                )
            } else {
                item
            }
        }
    }

    fun onCustomerSearchQueryChange(query: String) {
        _customerSearchQuery.value = query
    }

    fun setShowCustomerDialog(show: Boolean) {
        _showCustomerDialog.value = show
        if (show) {
            _customerSearchQuery.value = ""
        }
    }

    fun addProductToCart(product: Products, quantity: Double = 1.0) {
        val currentList = _cartItems.value.toMutableList()
        val existingIndex = currentList.indexOfFirst { it.product.id == product.id }
        if (existingIndex != -1) {
            val currentItem = currentList[existingIndex]
            val newQty = (currentItem.quantity + quantity)
            val effectiveQty = if (product.por_peso == 1L) newQty else (newQty * 1000.0).roundToInt() / 1000.0
            pushCartHistory()
            if (effectiveQty <= 0.0) {
                currentList.removeAt(existingIndex)
            } else {
                currentList[existingIndex] = if (currentItem.isPriceLocked) {
                    currentItem.copy(quantity = effectiveQty)
                } else {
                    currentItem.copy(
                        quantity = effectiveQty,
                        isManualWholesale = null,
                        manualTier = null
                    )
                }
            }
        } else if (quantity > 0.0) {
            pushCartHistory()
            val effectiveQty = if (product.por_peso == 1L) quantity else (quantity * 1000.0).roundToInt() / 1000.0
            val prioritizeDelivery = uiState.value.prioritizeDeliveryPrice
            val basePrice = if (prioritizeDelivery && product.precio_delivery > 0.0) {
                product.precio_delivery
            } else {
                product.precio
            }
            currentList.add(
                CartItem(
                    product = product.copy(precio = basePrice),
                    quantity = effectiveQty,
                    originalPrice = basePrice,
                    isManualWholesale = null,
                    appliedTier = PriceTier.RETAIL,
                    manualTier = null
                )
            )
        }
        _cartItems.value = applyPricingRules(currentList)
    }

    fun setProductQuantityInCart(product: Products, qty: Double) {
        val currentList = _cartItems.value.toMutableList()
        val existingIndex = currentList.indexOfFirst { it.product.id == product.id }
        val effectiveQty = if (product.por_peso == 1L) qty else (qty * 1000.0).roundToInt() / 1000.0
        if (existingIndex != -1) {
            if (currentList[existingIndex].quantity == effectiveQty) return
            pushCartHistory()
            if (effectiveQty <= 0.0) {
                currentList.removeAt(existingIndex)
            } else {
                val currentItem = currentList[existingIndex]
                currentList[existingIndex] = if (currentItem.isPriceLocked) {
                    currentItem.copy(quantity = effectiveQty)
                } else {
                    currentItem.copy(
                        quantity = effectiveQty,
                        isManualWholesale = null,
                        manualTier = null
                    )
                }
            }
        } else if (effectiveQty > 0.0) {
            pushCartHistory()
            val prioritizeDelivery = uiState.value.prioritizeDeliveryPrice
            val basePrice = if (prioritizeDelivery && product.precio_delivery > 0.0) {
                product.precio_delivery
            } else {
                product.precio
            }
            currentList.add(
                CartItem(
                    product = product.copy(precio = basePrice),
                    quantity = effectiveQty,
                    originalPrice = basePrice,
                    isManualWholesale = null,
                    appliedTier = PriceTier.RETAIL,
                    manualTier = null
                )
            )
        }
        _cartItems.value = applyPricingRules(currentList)
    }

    fun removeCartItem(item: CartItem) {
        pushCartHistory()
        val remaining = _cartItems.value.filterNot { it.product.id == item.product.id }
        _cartItems.value = applyPricingRules(remaining)
    }

    fun clearCart() {
        if (_cartItems.value.isNotEmpty()) {
            pushCartHistory()
            _cartItems.value = emptyList()
            _selectedCustomer.value = null
        }
    }

    fun requestOpenTicketPane() {
        _shouldOpenTicketPane.value = true
    }

    fun consumeOpenTicketPane() {
        _shouldOpenTicketPane.value = false
    }

    fun addAguinaldoToCart(
        name: String,
        unitPrice: Double,
        unitCost: Double,
        quantity: Int
    ) {
        if (quantity <= 0) return
        val safeName = name.trim().ifEmpty { "Aguinaldo" }
        val safeUnitPrice = AguinaldoCalculator.round2(
            if (!unitPrice.isFinite() || unitPrice < 0.0) 0.0 else unitPrice
        )
        val safeUnitCost = AguinaldoCalculator.round2(
            if (!unitCost.isFinite() || unitCost < 0.0) 0.0 else unitCost
        )
        val priceCents = (safeUnitPrice * 100.0).roundToLong()
        val costCents = (safeUnitCost * 100.0).roundToLong()

        val currentList = _cartItems.value.toMutableList()
        val existingIndex = currentList.indexOfFirst { item ->
            item.isPriceLocked &&
                item.product.id.startsWith("UNREG-AGUINALDO-") &&
                item.product.nombre == safeName &&
                (item.product.precio * 100.0).roundToLong() == priceCents &&
                (item.product.costo * 100.0).roundToLong() == costCents
        }

        pushCartHistory()
        if (existingIndex != -1) {
            val existing = currentList[existingIndex]
            currentList[existingIndex] = existing.copy(
                quantity = existing.quantity + quantity.toDouble()
            )
        } else {
            val now = currentTimeMillis()
            val aguinaldoProduct = Products(
                id = "UNREG-AGUINALDO-${generateUUID()}",
                codigos = "[]",
                nombre = safeName,
                precio = safeUnitPrice,
                costo = safeUnitCost,
                categoria = "Producto común",
                activo = 1L,
                por_peso = 0L,
                precio_mayoreo = 0.0,
                es_favorito = 0L,
                piezas = 1.0,
                precio_delivery = 0.0,
                created_at = now,
                updated_at = now,
                sync_state = "PENDING_INSERT"
            )
            currentList.add(
                CartItem(
                    product = aguinaldoProduct,
                    quantity = quantity.toDouble(),
                    originalPrice = safeUnitPrice,
                    isManualWholesale = null,
                    appliedTier = PriceTier.RETAIL,
                    manualTier = null,
                    isPriceLocked = true
                )
            )
        }

        _cartItems.value = applyPricingRules(currentList)
        _shouldOpenTicketPane.value = true
    }

    fun addSaleItemsToCart(saleItems: List<SaleItem>) {
        val validItems = saleItems.filter { it.cantidad > 0.0 }
        if (validItems.isEmpty()) return

        viewModelScope.launch {
            val prioritizeDelivery = settingsRepository.prioritizeDeliveryPriceFlow.first()
            val currentList = _cartItems.value.toMutableList()
            var changed = false

            for ((_, _, productId, productNombre, cantidad, precioUnitario, costoUnitario) in validItems) {
                val catalogProduct = productId
                    ?.takeIf { !it.startsWith("UNREG-") }
                    ?.let { repository.getProductById(it) }

                if (catalogProduct != null) {
                    val regularPrice = if (prioritizeDelivery && catalogProduct.precio_delivery > 0.0) {
                        catalogProduct.precio_delivery
                    } else {
                        catalogProduct.precio
                    }
                    val effectiveQty = if (catalogProduct.por_peso == 1L) {
                        cantidad
                    } else {
                        (cantidad * 1000.0).roundToInt() / 1000.0
                    }
                    if (effectiveQty <= 0.0) continue

                    val existingIndex = currentList.indexOfFirst { it.product.id == catalogProduct.id }
                    if (existingIndex != -1) {
                        val existing = currentList[existingIndex]
                        val newQty = existing.quantity + effectiveQty
                        val finalQty = if (catalogProduct.por_peso == 1L) {
                            newQty
                        } else {
                            (newQty * 1000.0).roundToInt() / 1000.0
                        }
                        currentList[existingIndex] = existing.copy(
                            product = catalogProduct.copy(precio = regularPrice),
                            quantity = finalQty,
                            originalPrice = regularPrice,
                            isManualWholesale = false,
                            appliedTier = PriceTier.RETAIL,
                            manualTier = PriceTier.RETAIL
                        )
                    } else {
                        currentList.add(
                            CartItem(
                                product = catalogProduct.copy(precio = regularPrice),
                                quantity = effectiveQty,
                                originalPrice = regularPrice,
                                isManualWholesale = false,
                                appliedTier = PriceTier.RETAIL,
                                manualTier = PriceTier.RETAIL
                            )
                        )
                    }
                    changed = true
                } else {
                    val now = currentTimeMillis()
                    val safePrice = if (precioUnitario.isFinite() && precioUnitario >= 0.0) {
                        precioUnitario
                    } else {
                        0.0
                    }
                    val safeCost = if (costoUnitario.isFinite() && costoUnitario >= 0.0) {
                        costoUnitario
                    } else {
                        0.0
                    }
                    val isWeight = cantidad % 1.0 != 0.0
                    val fallbackProduct = Products(
                        id = "UNREG-${generateUUID()}",
                        codigos = "[]",
                        nombre = productNombre,
                        precio = safePrice,
                        costo = safeCost,
                        categoria = "Producto común",
                        activo = 1L,
                        por_peso = if (isWeight) 1L else 0L,
                        precio_mayoreo = 0.0,
                        es_favorito = 0L,
                        piezas = 1.0,
                        precio_delivery = 0.0,
                        created_at = now,
                        updated_at = now,
                        sync_state = "PENDING_INSERT"
                    )
                    currentList.add(
                        CartItem(
                            product = fallbackProduct,
                            quantity = cantidad,
                            originalPrice = safePrice,
                            isManualWholesale = false,
                            appliedTier = PriceTier.RETAIL,
                            manualTier = PriceTier.RETAIL,
                            isPriceLocked = true
                        )
                    )
                    changed = true
                }
            }

            if (changed) {
                pushCartHistory()
                _cartItems.value = applyPricingRules(currentList)
                _shouldOpenTicketPane.value = true
            }
        }
    }

    fun cycleTicketPriceTier() {
        val currentList = _cartItems.value
        if (currentList.isEmpty()) return

        val customer = _selectedCustomer.value
        val effectiveCustomerType = customer?.effectiveDiscountType ?: CustomerDiscountType.NONE
        val hasCustomDiscount = effectiveCustomerType == CustomerDiscountType.COST_PLUS_PERCENTAGE ||
                effectiveCustomerType == CustomerDiscountType.RETAIL_MINUS_PERCENTAGE

        if (hasCustomDiscount) {
            val unlockedItems = currentList.filterNot { it.isPriceLocked }
            if (unlockedItems.isEmpty()) return

            pushCartHistory()
            val allCustom = unlockedItems.all { it.appliedTier == PriceTier.CUSTOMER_DISCOUNT }
            val anyHasWholesale = unlockedItems.any { it.product.precio_mayoreo > 0.0 }
            val inWholesaleTier = anyHasWholesale && unlockedItems.all {
                if (it.product.precio_mayoreo > 0.0) it.appliedTier == PriceTier.WHOLESALE else it.appliedTier == PriceTier.RETAIL
            }
            val allRetail = unlockedItems.all { it.appliedTier == PriceTier.RETAIL }

            val nextTier = when {
                allCustom -> if (anyHasWholesale) PriceTier.WHOLESALE else PriceTier.RETAIL
                inWholesaleTier -> PriceTier.RETAIL
                allRetail -> PriceTier.CUSTOMER_DISCOUNT
                else -> PriceTier.CUSTOMER_DISCOUNT
            }

            _cartItems.value = currentList.map { item ->
                if (item.isPriceLocked) return@map item

                val targetTier = when (nextTier) {
                    PriceTier.WHOLESALE -> if (item.product.precio_mayoreo > 0.0) PriceTier.WHOLESALE else PriceTier.RETAIL
                    else -> nextTier
                }
                val targetPrice = when (targetTier) {
                    PriceTier.CUSTOMER_DISCOUNT -> CustomerPriceCalculator.calculateEffectivePrice(
                        customer = customer,
                        retailPrice = item.originalPrice,
                        costPrice = item.product.costo,
                        wholesalePrice = item.product.precio_mayoreo
                    )
                    PriceTier.WHOLESALE -> item.product.precio_mayoreo
                    PriceTier.RETAIL -> item.originalPrice
                }
                item.copy(
                    product = item.product.copy(precio = targetPrice),
                    appliedTier = targetTier,
                    manualTier = targetTier,
                    isManualWholesale = (targetTier == PriceTier.WHOLESALE)
                )
            }
        } else {
            val eligibleItems = currentList.filter { !it.isPriceLocked && it.product.precio_mayoreo > 0.0 }
            if (eligibleItems.isEmpty()) return

            pushCartHistory()
            val allWholesale = eligibleItems.all { it.appliedTier == PriceTier.WHOLESALE || it.product.precio == it.product.precio_mayoreo }
            val newWholesaleState = !allWholesale

            _cartItems.value = currentList.map { item ->
                if (!item.isPriceLocked && item.product.precio_mayoreo > 0.0) {
                    val targetTier = if (newWholesaleState) PriceTier.WHOLESALE else PriceTier.RETAIL
                    val targetPrice = if (newWholesaleState) item.product.precio_mayoreo else item.originalPrice
                    item.copy(
                        product = item.product.copy(precio = targetPrice),
                        appliedTier = targetTier,
                        manualTier = targetTier,
                        isManualWholesale = newWholesaleState
                    )
                } else {
                    item
                }
            }
        }
    }

    fun cyclePriceTierForItem(item: CartItem) {
        val currentList = _cartItems.value
        val index = currentList.indexOfFirst { it.product.id == item.product.id }
        if (index < 0) return

        val targetItem = currentList[index]
        if (targetItem.isPriceLocked) return
        val customer = _selectedCustomer.value
        val effectiveCustomerType = customer?.effectiveDiscountType ?: CustomerDiscountType.NONE
        val hasCustomDiscount = effectiveCustomerType == CustomerDiscountType.COST_PLUS_PERCENTAGE ||
                effectiveCustomerType == CustomerDiscountType.RETAIL_MINUS_PERCENTAGE
        val hasWholesalePrice = targetItem.product.precio_mayoreo > 0.0

        val nextTier: PriceTier = if (hasCustomDiscount) {
            when (targetItem.appliedTier) {
                PriceTier.CUSTOMER_DISCOUNT -> if (hasWholesalePrice) PriceTier.WHOLESALE else PriceTier.RETAIL
                PriceTier.WHOLESALE -> PriceTier.RETAIL
                PriceTier.RETAIL -> PriceTier.CUSTOMER_DISCOUNT
            }
        } else {
            if (!hasWholesalePrice) return
            when (targetItem.appliedTier) {
                PriceTier.WHOLESALE -> PriceTier.RETAIL
                else -> PriceTier.WHOLESALE
            }
        }

        val targetPrice = when (nextTier) {
            PriceTier.CUSTOMER_DISCOUNT -> CustomerPriceCalculator.calculateEffectivePrice(
                customer = customer,
                retailPrice = targetItem.originalPrice,
                costPrice = targetItem.product.costo,
                wholesalePrice = targetItem.product.precio_mayoreo
            )
            PriceTier.WHOLESALE -> targetItem.product.precio_mayoreo
            PriceTier.RETAIL -> targetItem.originalPrice
        }

        pushCartHistory()
        val updated = currentList.toMutableList()
        updated[index] = targetItem.copy(
            product = targetItem.product.copy(precio = targetPrice),
            appliedTier = nextTier,
            manualTier = nextTier,
            isManualWholesale = (nextTier == PriceTier.WHOLESALE)
        )
        _cartItems.value = updated
    }

    fun toggleProductFavorite(product: Products) {
        viewModelScope.launch {
            val updated = product.copy(
                es_favorito = if (product.es_favorito == 1L) 0L else 1L,
                updated_at = currentTimeMillis(),
                sync_state = "PENDING_UPDATE"
            )
            repository.updateProduct(updated)
        }
    }

    fun updateProduct(product: Products) {
        viewModelScope.launch {
            repository.updateProduct(product)
        }
    }

    fun saveProduct(product: Products) {
        viewModelScope.launch {
            saveProductUseCase(product)
            launch(Dispatchers.IO) {
                syncRepository.syncAll()
            }
        }
    }

    fun refreshSync() {
        viewModelScope.launch(Dispatchers.IO) {
            syncRepository.syncAll(isManual = true)
        }
    }

    fun saveVentaSplitRatio(ratio: Float) {
        viewModelScope.launch {
            settingsRepository.setVentaSplitRatio(ratio)
        }
    }

    suspend fun findProductByBarcode(barcode: String): Products? {
        return findProductByBarcodeUseCase(barcode)
    }

    suspend fun validateBarcodes(codes: List<String>, excludeProductId: String?): Pair<String, Products>? {
        return repository.findConflictingProductForBarcodes(codes, excludeProductId)
    }

    fun putCurrentTicketOnHold() {
        val currentCart = _cartItems.value
        if (currentCart.isEmpty()) return
        val held = HeldTicket(items = currentCart)
        _heldTickets.value += held
        _cartItems.value = emptyList()
        _cartHistory.clear()
        _canUndo.value = false
    }

    fun resumeHeldTicket(heldTicket: HeldTicket) {
        val currentCart = _cartItems.value
        val updatedHeldList = _heldTickets.value.filterNot { it.id == heldTicket.id }.toMutableList()
        if (currentCart.isNotEmpty()) {
            updatedHeldList.add(0, HeldTicket(items = currentCart))
        }
        _heldTickets.value = updatedHeldList
        _cartItems.value = heldTicket.items
        _cartHistory.clear()
        _canUndo.value = false
    }

    fun discardHeldTicket(heldTicket: HeldTicket) {
        _heldTickets.value = _heldTickets.value.filterNot { it.id == heldTicket.id }
    }

    /**
     * Serializes checkouts so a duplicated trigger (double key press / click) can never record the
     * same cart twice nor read the same folio concurrently. The cart is re-read inside the lock:
     * once the first checkout clears it, any queued duplicate returns 0 without recording a sale.
     */
    private val checkoutMutex = Mutex()

    suspend fun processCheckout(
        pagoCon: Double,
        cambio: Double,
        metodoPago: String = "EFECTIVO",
        customerId: String? = null,
        printReceipt: Boolean = true,
        montoEfectivo: Double = 0.0,
        montoTarjeta: Double = 0.0,
        montoTransferencia: Double = 0.0,
        montoCredito: Double = 0.0
    ): Long = checkoutMutex.withLock {
        processCheckoutLocked(
            pagoCon = pagoCon,
            cambio = cambio,
            metodoPago = metodoPago,
            customerId = customerId,
            printReceipt = printReceipt,
            montoEfectivo = montoEfectivo,
            montoTarjeta = montoTarjeta,
            montoTransferencia = montoTransferencia,
            montoCredito = montoCredito
        )
    }

    private suspend fun processCheckoutLocked(
        pagoCon: Double,
        cambio: Double,
        metodoPago: String,
        customerId: String?,
        printReceipt: Boolean,
        montoEfectivo: Double,
        montoTarjeta: Double,
        montoTransferencia: Double,
        montoCredito: Double
    ): Long {
        val currentItems = _cartItems.value
        if (currentItems.isEmpty()) return 0L
        val effectiveCustomerId = customerId ?: _selectedCustomer.value?.id
        val folio = recordSaleUseCase(
            cartItems = currentItems,
            pagoCon = pagoCon,
            cambio = cambio,
            metodoPago = metodoPago,
            customerId = effectiveCustomerId,
            roundTicketTotal = uiState.value.roundTicketTotal,
            esForanea = uiState.value.prioritizeDeliveryPrice,
            montoEfectivo = montoEfectivo,
            montoTarjeta = montoTarjeta,
            montoTransferencia = montoTransferencia,
            montoCredito = montoCredito
        )
        val hasExplicitBreakdown = montoEfectivo > 0.0 || montoTarjeta > 0.0 || montoTransferencia > 0.0 || montoCredito > 0.0
        val isCashPayment = metodoPago == "EFECTIVO" || (metodoPago == "MIXTO" && if (hasExplicitBreakdown) montoEfectivo > 0.0 else pagoCon > 0.0)
        val shouldOpenDrawer = uiState.value.receiptSettings.openCashDrawerOnCashSale && isCashPayment

        if (printReceipt) {
            val receiptSettings = uiState.value.receiptSettings
            val receipt = ReceiptFormatter.create(
                folio = folio,
                createdAt = currentTimeMillis(),
                items = currentItems.map { item ->
                    val isWholesale = item.appliedTier == PriceTier.WHOLESALE || (item.product.precio == item.product.precio_mayoreo && item.product.precio_mayoreo > 0.0)
                    val isDelivery = !isWholesale && item.product.precio == item.product.precio_delivery && item.product.precio_delivery > 0.0
                    ReceiptItem(
                        name = item.product.nombre,
                        quantity = item.quantity,
                        unitPrice = item.product.precio,
                        subtotal = item.product.precio * item.quantity,
                        isWeightBased = item.product.por_peso == 1L,
                        originalUnitPrice = item.originalPrice,
                        isWholesale = isWholesale,
                        isDelivery = isDelivery
                    )
                },
                total = currentItems.sumOf { it.product.precio * it.quantity }
                    .let { if (uiState.value.roundTicketTotal) com.dnavarro.poskmp.util.roundPrice(it) else kotlin.math.round(it * 100.0) / 100.0 },
                paid = pagoCon,
                change = cambio,
                paymentMethod = metodoPago,
                customerName = _selectedCustomer.value?.nombre,
                settings = receiptSettings.copy(openCashDrawerOnCashSale = shouldOpenDrawer),
                overrideTotalPieces = currentItems.sumOf { if (it.product.por_peso == 1L) 1.0 else it.quantity },
                overrideTotalOriginal = kotlin.math.round(currentItems.sumOf { it.originalPrice * it.quantity } * 100.0) / 100.0,
                montoEfectivo = montoEfectivo,
                montoTarjeta = montoTarjeta,
                montoTransferencia = montoTransferencia,
                montoCredito = montoCredito
            )
            _lastReceipt.value = receipt
            viewModelScope.launch {
                _printState.value = ReceiptPrintInternalState(isPrinting = true)
                val result = printReceiptUseCase(receipt)
                _printState.value = ReceiptPrintInternalState(
                    hasError = result.isFailure,
                    errorMessage = result.exceptionOrNull()?.message,
                    successful = result.isSuccess
                )
            }
        } else if (shouldOpenDrawer) {
            viewModelScope.launch {
                openCashDrawerUseCase()
            }
        }
        clearCart()
        viewModelScope.launch(Dispatchers.IO) {
            syncRepository.syncAll()
        }
        return folio
    }

    fun retryLastReceiptPrint() {
        val receipt = _lastReceipt.value ?: return
        viewModelScope.launch {
            _printState.value = ReceiptPrintInternalState(isPrinting = true)
            val result = printReceiptUseCase(receipt)
            _printState.value = ReceiptPrintInternalState(
                hasError = result.isFailure,
                errorMessage = result.exceptionOrNull()?.message,
                successful = result.isSuccess
            )
        }
    }

    fun dismissReceiptPrintError() {
        _printState.value = ReceiptPrintInternalState()
    }

}
