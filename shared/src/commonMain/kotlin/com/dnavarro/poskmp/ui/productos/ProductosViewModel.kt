package com.dnavarro.poskmp.ui.productos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dnavarro.poskmp.data.ProductRepository
import com.dnavarro.poskmp.data.SettingsRepository
import com.dnavarro.poskmp.data.sync.SyncRepository
import com.dnavarro.poskmp.data.sync.SyncStateEnum
import com.dnavarro.poskmp.db.Products
import com.dnavarro.poskmp.domain.model.DeviceRole
import com.dnavarro.poskmp.domain.model.PriceRoundingConfig
import com.dnavarro.poskmp.domain.model.ProductSalesStats
import com.dnavarro.poskmp.domain.usecase.ApplyBulkModificationUseCase
import com.dnavarro.poskmp.domain.usecase.GetProductsUseCase
import com.dnavarro.poskmp.domain.usecase.SaveProductUseCase
import com.dnavarro.poskmp.ui.BulkProductModification
import com.dnavarro.poskmp.ui.BulkProductOperation
import com.dnavarro.poskmp.ui.BulkProgressState
import com.dnavarro.poskmp.ui.ProductSortField
import com.dnavarro.poskmp.ui.ProductSortOrder
import com.dnavarro.poskmp.util.matchesBarcode
import com.dnavarro.poskmp.util.parseBarcodes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class DisplayState(
    val sortField: ProductSortField = ProductSortField.NOMBRE,
    val sortOrder: ProductSortOrder = ProductSortOrder.ASC,
    val selectedCategory: String? = null,
    val favoriteFilter: FavoriteFilterOption = FavoriteFilterOption.ALL,
    val statusFilter: StatusFilterOption = StatusFilterOption.ALL,
    val showProductDialogFor: Products? = null,
    val showBulkModificationFor: BulkProductOperation? = null,
    val selectedProductIds: Set<String> = emptySet(),
    val bulkModificationProgress: BulkProgressState? = null
)
private data class BarcodeAndAiSettings(
    val autoLookupBarcodeProducts: Boolean,
    val geminiGroundingEnabled: Boolean,
    val geminiApiKey: String,
    val googleSearchEngineId: String,
    val googleSearchApiKey: String
)

private data class ProductSettingsConfig(
    val defaultRetailMargin: Double,
    val defaultWholesaleMargin: Double,
    val defaultDeliveryMargin: Double,
    val roundRetailPrice: Boolean,
    val roundWholesalePrice: Boolean,
    val roundDeliveryPrice: Boolean,
    val prioritizeDeliveryPrice: Boolean,
    val autoLookupBarcodeProducts: Boolean,
    val geminiGroundingEnabled: Boolean,
    val geminiApiKey: String,
    val googleSearchEngineId: String,
    val googleSearchApiKey: String,
    val canEditProducts: Boolean
)

private data class ProductExtraState(
    val visibleColumns: Set<ProductTableColumn>,
    val columnOrder: List<ProductTableColumn>,
    val salesStats: Map<String, ProductSalesStats>,
    val syncState: SyncStateEnum,
    val allProducts: List<Products> = emptyList(),
    val allCategories: List<String> = emptyList()
)

/**
 * ViewModel for Productos screen, hosting state and handling UI events according to Google UI & Domain Layer architecture.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ProductosViewModel(
    private val repository: ProductRepository,
    private val settingsRepository: SettingsRepository,
    private val getProductsUseCase: GetProductsUseCase = GetProductsUseCase(repository),
    private val saveProductUseCase: SaveProductUseCase = SaveProductUseCase(repository),
    private val applyBulkModificationUseCase: ApplyBulkModificationUseCase = ApplyBulkModificationUseCase(repository),
    private val syncRepository: SyncRepository
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    private val _displayState = MutableStateFlow(DisplayState())

    private val _visibleColumnsFlow: Flow<Set<ProductTableColumn>> =
        settingsRepository.productTableVisibleColumnsFlow.map { savedNames ->
            val parsed = savedNames.mapNotNull { name ->
                try {
                    ProductTableColumn.valueOf(name)
                } catch (_: Exception) {
                    null
                }
            }.toSet()
            parsed.ifEmpty { DEFAULT_PRODUCT_TABLE_COLUMNS }
        }.distinctUntilChanged()

    private val _columnOrderFlow: Flow<List<ProductTableColumn>> =
        settingsRepository.productTableColumnOrderFlow
            .map { savedNames -> normalizeProductTableColumnOrder(savedNames) }
            .distinctUntilChanged()

    private val _columnsConfigFlow: Flow<Pair<Set<ProductTableColumn>, List<ProductTableColumn>>> =
        combine(_visibleColumnsFlow, _columnOrderFlow) { visible, order -> visible to order }

    private val _queryAndProductsFlow = _searchQuery.flatMapLatest { query ->
        getProductsUseCase(query = query, activeOnly = false).map { products ->
            query to products
        }
    }

    private val _allProductsFlow: Flow<List<Products>> = repository.getAllProducts()

    private val _allCategoriesFlow: Flow<List<String>> = _allProductsFlow.map { allProducts ->
        allProducts
            .mapNotNull { it.categoria }
            .filter { it.isNotBlank() }
            .distinct()
            .sorted()
    }.distinctUntilChanged().flowOn(Dispatchers.Default)

    private val _needsSalesStats = combine(_displayState, _visibleColumnsFlow) { display, visibleCols ->
        visibleCols.contains(ProductTableColumn.VENTAS_TOTALES) ||
            visibleCols.contains(ProductTableColumn.ULTIMA_VENTA) ||
            display.sortField == ProductSortField.VENTAS_TOTALES ||
            display.sortField == ProductSortField.ULTIMA_VENTA
    }.distinctUntilChanged()

    private val _salesStatsFlow = _needsSalesStats.flatMapLatest { needed ->
        if (needed) {
            repository.getProductSalesStats()
        } else {
            flowOf(emptyMap())
        }
    }

    private var lastRawProducts: List<Products>? = null
    private var lastCategory: String? = null
    private var lastFavorite: FavoriteFilterOption? = null
    private var lastStatus: StatusFilterOption? = null
    private var lastSortField: ProductSortField? = null
    private var lastSortOrder: ProductSortOrder? = null
    private var lastSalesStats: Map<String, ProductSalesStats>? = null
    private var cachedSortedProducts: List<Products> = emptyList()

    private fun getOrComputeSortedProducts(
        products: List<Products>,
        display: DisplayState,
        salesStats: Map<String, ProductSalesStats>
    ): List<Products> {
        val sameInputs = products === lastRawProducts &&
            display.selectedCategory == lastCategory &&
            display.favoriteFilter == lastFavorite &&
            display.statusFilter == lastStatus &&
            display.sortField == lastSortField &&
            display.sortOrder == lastSortOrder &&
            salesStats === lastSalesStats

        if (sameInputs) {
            return cachedSortedProducts
        }

        val computed = computeSortedProducts(
            rawProducts = products,
            selectedCategory = display.selectedCategory,
            favoriteFilter = display.favoriteFilter,
            statusFilter = display.statusFilter,
            sortField = display.sortField,
            sortOrder = display.sortOrder,
            salesStats = salesStats
        )

        lastRawProducts = products
        lastCategory = display.selectedCategory
        lastFavorite = display.favoriteFilter
        lastStatus = display.statusFilter
        lastSortField = display.sortField
        lastSortOrder = display.sortOrder
        lastSalesStats = salesStats
        cachedSortedProducts = computed

        return computed
    }

    val uiState: StateFlow<ProductosUiState> = combine(
        combine(
            _queryAndProductsFlow,
            _displayState
        ) { (query, products), display ->
            Triple(query, products, display)
        },
        combine(
            _columnsConfigFlow,
            _salesStatsFlow,
            syncRepository.syncState,
            _allProductsFlow,
            _allCategoriesFlow
        ) { (visibleColumns, columnOrder), salesStats, syncState, allProducts, allCats ->
            ProductExtraState(
                visibleColumns = visibleColumns,
                columnOrder = columnOrder,
                salesStats = salesStats,
                syncState = syncState,
                allProducts = allProducts,
                allCategories = allCats
            )
        },
        combine(
            combine(
                settingsRepository.defaultRetailMarginFlow,
                settingsRepository.defaultWholesaleMarginFlow,
                settingsRepository.defaultDeliveryMarginFlow
            ) { retail, wholesale, delivery -> Triple(retail, wholesale, delivery) },
            combine(
                settingsRepository.roundRetailPriceFlow,
                settingsRepository.roundWholesalePriceFlow,
                settingsRepository.roundDeliveryPriceFlow
            ) { retail, wholesale, delivery -> PriceRoundingConfig(retail, wholesale, delivery) },
            combine(
                settingsRepository.autoLookupBarcodeProductsFlow,
                settingsRepository.geminiGroundingEnabledFlow,
                settingsRepository.geminiApiKeyFlow,
                settingsRepository.googleSearchEngineIdFlow,
                settingsRepository.googleSearchApiKeyFlow
            ) { autoLookup, geminiEnabled, geminiKey, searchEngineId, searchApiKey ->
                BarcodeAndAiSettings(autoLookup, geminiEnabled, geminiKey, searchEngineId, searchApiKey)
            },
            combine(
                settingsRepository.deviceRoleFlow,
                settingsRepository.prioritizeDeliveryPriceFlow
            ) { role, prioritizeDelivery -> Pair(role, prioritizeDelivery) }
        ) { (retail, wholesale, delivery), rounding, aiSettings, (role, prioritizeDelivery) ->
            ProductSettingsConfig(
                defaultRetailMargin = retail,
                defaultWholesaleMargin = wholesale,
                defaultDeliveryMargin = delivery,
                roundRetailPrice = rounding.retail,
                roundWholesalePrice = rounding.wholesale,
                roundDeliveryPrice = rounding.delivery,
                prioritizeDeliveryPrice = prioritizeDelivery,
                autoLookupBarcodeProducts = aiSettings.autoLookupBarcodeProducts,
                geminiGroundingEnabled = aiSettings.geminiGroundingEnabled,
                geminiApiKey = aiSettings.geminiApiKey,
                googleSearchEngineId = aiSettings.googleSearchEngineId,
                googleSearchApiKey = aiSettings.googleSearchApiKey,
                canEditProducts = role == DeviceRole.ADMIN
            )
        }
    ) { (query, products, display), extra, settings ->
        val sorted = getOrComputeSortedProducts(products, display, extra.salesStats)
        ProductosUiState(
            searchQuery = query,
            rawProducts = products,
            allExistingProducts = extra.allProducts,
            availableCategories = extra.allCategories,
            salesStats = extra.salesStats,
            sortField = display.sortField,
            sortOrder = display.sortOrder,
            selectedCategory = display.selectedCategory,
            favoriteFilter = display.favoriteFilter,
            statusFilter = display.statusFilter,
            visibleColumns = extra.visibleColumns,
            columnOrder = extra.columnOrder,
            showProductDialogFor = display.showProductDialogFor,
            showBulkModificationFor = display.showBulkModificationFor,
            selectedProductIds = display.selectedProductIds,
            bulkModificationProgress = display.bulkModificationProgress,
            defaultRetailMargin = settings.defaultRetailMargin,
            defaultWholesaleMargin = settings.defaultWholesaleMargin,
            defaultDeliveryMargin = settings.defaultDeliveryMargin,
            roundRetailPrice = settings.roundRetailPrice,
            roundWholesalePrice = settings.roundWholesalePrice,
            roundDeliveryPrice = settings.roundDeliveryPrice,
            prioritizeDeliveryPrice = settings.prioritizeDeliveryPrice,
            autoLookupBarcodeProducts = settings.autoLookupBarcodeProducts,
            geminiGroundingEnabled = settings.geminiGroundingEnabled,
            geminiApiKey = settings.geminiApiKey,
            googleSearchEngineId = settings.googleSearchEngineId,
            googleSearchApiKey = settings.googleSearchApiKey,
            isLoading = false,
            isSyncing = extra.syncState == SyncStateEnum.SYNCING,
            canEditProducts = settings.canEditProducts,
            sortedProducts = sorted
        )
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ProductosUiState(isLoading = true)
    )

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
    }

    fun onSortFieldChanged(field: ProductSortField) {
        _displayState.update { it.copy(sortField = field) }
    }

    fun onSortOrderChanged(order: ProductSortOrder) {
        _displayState.update { it.copy(sortOrder = order) }
    }

    fun onCategoryFilterChanged(category: String?) {
        _displayState.update { it.copy(selectedCategory = category) }
    }

    fun onFavoriteFilterChanged(filter: FavoriteFilterOption) {
        _displayState.update { it.copy(favoriteFilter = filter) }
    }

    fun onStatusFilterChanged(filter: StatusFilterOption) {
        _displayState.update { it.copy(statusFilter = filter) }
    }

    fun onToggleColumn(column: ProductTableColumn) {
        viewModelScope.launch {
            settingsRepository.toggleProductTableColumn(
                columnName = column.name,
                defaultColumns = DEFAULT_PRODUCT_TABLE_COLUMNS.map { it.name }.toSet()
            )
        }
    }

    fun onReorderColumns(newOrder: List<ProductTableColumn>) {
        val normalized = normalizeProductTableColumnOrder(newOrder.map { it.name })
        viewModelScope.launch {
            settingsRepository.setProductTableColumnOrder(normalized.map { it.name })
        }
    }

    fun onResetFilters() {
        _displayState.update {
            it.copy(
                selectedCategory = null,
                favoriteFilter = FavoriteFilterOption.ALL,
                statusFilter = StatusFilterOption.ALL,
                sortField = ProductSortField.NOMBRE,
                sortOrder = ProductSortOrder.ASC
            )
        }
    }

    fun onShowProductDialog(product: Products?) {
        _displayState.update { it.copy(showProductDialogFor = product) }
    }

    fun onDismissProductDialog() {
        _displayState.update { it.copy(showProductDialogFor = null) }
    }

    fun onShowBulkModificationDialog(op: BulkProductOperation?) {
        _displayState.update {
            it.copy(
                showBulkModificationFor = op,
                bulkModificationProgress = if (op == null) null else it.bulkModificationProgress
            )
        }
    }

    fun onToggleSelectProduct(productId: String) {
        _displayState.update { state ->
            val set = state.selectedProductIds
            val updated = if (set.contains(productId)) set - productId else set + productId
            state.copy(selectedProductIds = updated)
        }
    }

    fun onSetSelectedProductIds(productIds: Set<String>) {
        _displayState.update { state ->
            state.copy(selectedProductIds = productIds)
        }
    }

    fun onSelectAllProducts(productIds: List<String>) {
        _displayState.update { state ->
            if (productIds.isEmpty()) return@update state
            val containsAll = state.selectedProductIds.containsAll(productIds)
            val updated = if (containsAll) {
                state.selectedProductIds - productIds.toSet()
            } else {
                state.selectedProductIds + productIds.toSet()
            }
            state.copy(selectedProductIds = updated)
        }
    }

    fun saveProduct(product: Products) {
        viewModelScope.launch {
            val role = settingsRepository.deviceRoleFlow.first()
            if (role != DeviceRole.ADMIN) return@launch
            saveProductUseCase(product)
            _displayState.update { it.copy(showProductDialogFor = null) }
            launch(Dispatchers.IO) {
                syncRepository.syncAll()
            }
        }
    }

    fun applyBulkModification(modification: BulkProductModification) {
        viewModelScope.launch {
            val role = settingsRepository.deviceRoleFlow.first()
            if (role != DeviceRole.ADMIN) return@launch
            val state = uiState.value
            val selectedIds = _displayState.value.selectedProductIds
            val total = selectedIds.size
            _displayState.update {
                it.copy(
                    bulkModificationProgress = BulkProgressState(
                        operation = modification.operation,
                        current = 0,
                        total = total,
                        toggleMode = modification.toggleMode
                    )
                )
            }
            withContext(Dispatchers.IO) {
                applyBulkModificationUseCase(
                    selectedIds = selectedIds,
                    modification = modification,
                    rounding = PriceRoundingConfig(
                        retail = state.roundRetailPrice,
                        wholesale = state.roundWholesalePrice,
                        delivery = state.roundDeliveryPrice
                    ),
                    onProgress = { current, count ->
                        _displayState.update {
                            it.copy(
                                bulkModificationProgress = BulkProgressState(
                                    operation = modification.operation,
                                    current = current,
                                    total = count,
                                    toggleMode = modification.toggleMode
                                )
                            )
                        }
                    }
                )
            }
            _displayState.update {
                it.copy(
                    selectedProductIds = emptySet(),
                    showBulkModificationFor = null,
                    bulkModificationProgress = null
                )
            }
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

    suspend fun validateBarcodes(codes: List<String>, excludeProductId: String?): Pair<String, Products>? {
        return repository.findConflictingProductForBarcodes(codes, excludeProductId)
    }

    suspend fun findProductByBarcode(barcode: String): Products? = withContext(Dispatchers.Default) {
        val trimmed = barcode.trim()
        if (trimmed.isEmpty()) return@withContext null
        uiState.value.rawProducts.firstOrNull { product ->
            product.parseBarcodes().matchesBarcode(trimmed) || product.id == trimmed
        } ?: withContext(Dispatchers.IO) {
            repository.findProductByBarcode(trimmed)
                ?: repository.getProductById(trimmed)
        }
    }
}
