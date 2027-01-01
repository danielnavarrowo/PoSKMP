package com.dnavarro.poskmp.ui.ventas

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dnavarro.poskmp.data.SaleRepository
import com.dnavarro.poskmp.data.SettingsRepository
import com.dnavarro.poskmp.domain.model.CashMovement
import com.dnavarro.poskmp.domain.model.CashMovementType
import com.dnavarro.poskmp.domain.model.CashierShift
import com.dnavarro.poskmp.domain.model.CategorySalesMetric
import com.dnavarro.poskmp.domain.model.DailySalesMetric
import com.dnavarro.poskmp.domain.model.DeliveryComparisonMetric
import com.dnavarro.poskmp.domain.model.PaymentMethodMetric
import com.dnavarro.poskmp.domain.model.ProductSalesMetric
import com.dnavarro.poskmp.domain.model.Sale
import com.dnavarro.poskmp.domain.model.SaleItem
import com.dnavarro.poskmp.domain.model.SalesSummary
import com.dnavarro.poskmp.domain.model.ShiftSummary
import com.dnavarro.poskmp.domain.usecase.CancelSaleUseCase
import com.dnavarro.poskmp.domain.usecase.CloseShiftUseCase
import com.dnavarro.poskmp.domain.usecase.GetActiveShiftUseCase
import com.dnavarro.poskmp.domain.usecase.GetSalesSummaryUseCase
import com.dnavarro.poskmp.domain.usecase.GetShiftSummaryUseCase
import com.dnavarro.poskmp.domain.usecase.RecordCashMovementUseCase
import com.dnavarro.poskmp.domain.usecase.ReprintSaleReceiptUseCase
import com.dnavarro.poskmp.util.currentTimeMillis
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

import com.dnavarro.poskmp.data.ShiftRepository
import com.dnavarro.poskmp.data.sync.SyncRepository
import com.dnavarro.poskmp.data.sync.SyncStateEnum

enum class SalesPeriodPreset {
    HOY, AYER, ULTIMOS_7_DIAS, ULTIMAS_4_SEMANAS, RANGO
}

enum class VentasDashboardCard(
    val isKpi: Boolean = false,
    val supportsIntrinsicRowHeight: Boolean = false
) {
    SHIFT_DETAILS,
    SOLD_PRODUCTS(supportsIntrinsicRowHeight = true),
    SALES_HISTORY(supportsIntrinsicRowHeight = true),
    KPI_TOTAL_SALES(isKpi = true, supportsIntrinsicRowHeight = true),
    KPI_NET_PROFIT(isKpi = true, supportsIntrinsicRowHeight = true),
    KPI_ISSUED_TICKETS(isKpi = true, supportsIntrinsicRowHeight = true),
    DAILY_SALES,
    PAYMENT_METHODS,
    CATEGORY_SALES,
    DELIVERY_COMPARISON
}

val DEFAULT_VENTAS_CARD_ORDER: List<VentasDashboardCard> = VentasDashboardCard.entries

fun normalizeVentasDashboardCardOrder(savedNames: List<String>): List<VentasDashboardCard> {
    if (savedNames.isEmpty()) return DEFAULT_VENTAS_CARD_ORDER
    val byName = VentasDashboardCard.entries.associateBy { it.name }
    val parsed = savedNames.mapNotNull { byName[it] }.distinct()
    val missing = VentasDashboardCard.entries.filter { it !in parsed }
    return parsed + missing
}

fun mergeVisibleVentasCardOrder(
    fullOrder: List<VentasDashboardCard>,
    reorderedVisibleCards: List<VentasDashboardCard>
): List<VentasDashboardCard> {
    val normalizedFull = if (fullOrder.size == VentasDashboardCard.entries.size &&
        fullOrder.distinct().size == VentasDashboardCard.entries.size
    ) {
        fullOrder
    } else {
        normalizeVentasDashboardCardOrder(fullOrder.map { it.name })
    }
    val visibleDistinct = reorderedVisibleCards.distinct()
    val visibleSet = visibleDistinct.toSet()
    if (visibleSet.isEmpty()) return normalizedFull
    val iterator = visibleDistinct.iterator()
    return normalizedFull.map { existing ->
        if (existing in visibleSet && iterator.hasNext()) iterator.next() else existing
    }
}

data class VentasUiState(
    val cardOrder: List<VentasDashboardCard> = DEFAULT_VENTAS_CARD_ORDER,
    val selectedPeriod: SalesPeriodPreset = SalesPeriodPreset.HOY,
    val customStartDate: Long? = null,
    val customEndDate: Long? = null,
    val showDateRangePicker: Boolean = false,
    val shiftsForSelectedPeriod: List<CashierShift> = emptyList(),
    val selectedShiftId: String? = null,
    val isLoading: Boolean = false,
    val isSyncing: Boolean = false,
    val summary: SalesSummary = SalesSummary(0.0, 0.0, 0.0, 0.0, 0.0, 0L, 0.0),
    val deliveryComparison: DeliveryComparisonMetric = DeliveryComparisonMetric(),
    val soldProducts: List<ProductSalesMetric> = emptyList(),
    val topSellers: List<ProductSalesMetric> = emptyList(),
    val leastSellers: List<ProductSalesMetric> = emptyList(),
    val paymentMethodMetrics: List<PaymentMethodMetric> = emptyList(),
    val categorySalesMetrics: List<CategorySalesMetric> = emptyList(),
    val dailySalesMetrics: List<DailySalesMetric> = emptyList(),
    val recentSales: List<Sale> = emptyList(),
    val selectedSaleDetails: Pair<Sale, List<SaleItem>>? = null,
    val saleToCancel: Sale? = null,
    val isCancellingSale: Boolean = false,
    val activeShift: CashierShift? = null,
    val activeShiftMovements: List<CashMovement> = emptyList(),
    val showInflowDialog: Boolean = false,
    val showOutflowDialog: Boolean = false,
    val showCloseShiftDialog: Boolean = false,
    val shiftSummary: ShiftSummary? = null,
    val displayedShiftSummary: ShiftSummary? = null,
    val isRecordingMovement: Boolean = false,
    val isClosingShift: Boolean = false,
    val shiftActionError: String? = null,
    val shiftActionSuccess: String? = null
)

internal fun resolveDisplayedShiftId(
    selectedShiftId: String?,
    shiftsForSelectedPeriod: List<CashierShift>,
    activeShift: CashierShift?
): String? {
    val validSelectedId = selectedShiftId?.takeIf { id ->
        shiftsForSelectedPeriod.any { it.id == id }
    }
    return validSelectedId ?: activeShift?.id
}

class VentasViewModel(
    private val getSalesSummaryUseCase: GetSalesSummaryUseCase,
    private val saleRepository: SaleRepository,
    private val shiftRepository: ShiftRepository,
    private val getActiveShiftUseCase: GetActiveShiftUseCase,
    private val recordCashMovementUseCase: RecordCashMovementUseCase,
    private val getShiftSummaryUseCase: GetShiftSummaryUseCase,
    private val closeShiftUseCase: CloseShiftUseCase,
    private val cancelSaleUseCase: CancelSaleUseCase,
    private val reprintSaleReceiptUseCase: ReprintSaleReceiptUseCase,
    private val syncRepository: SyncRepository,
    private val settingsRepository: SettingsRepository? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(VentasUiState())
    val uiState: StateFlow<VentasUiState> = _uiState.asStateFlow()
    private var movementsJob: Job? = null
    private var loadDataJob: Job? = null
    private var isManualSyncActive = false

    init {
        loadDataForPeriod(SalesPeriodPreset.HOY)
        observeActiveShift()
        observeSyncState()
        observeCardOrder()
    }

    private fun observeCardOrder() {
        val repo = settingsRepository ?: return
        viewModelScope.launch {
            repo.ventasCardOrderFlow.collect { savedNames ->
                val normalized = normalizeVentasDashboardCardOrder(savedNames)
                _uiState.update { state ->
                    if (state.cardOrder == normalized) state else state.copy(cardOrder = normalized)
                }
            }
        }
    }

    fun updateCardOrder(reorderedVisibleCards: List<VentasDashboardCard>) {
        val updatedFullOrder = mergeVisibleVentasCardOrder(
            fullOrder = _uiState.value.cardOrder,
            reorderedVisibleCards = reorderedVisibleCards
        )
        if (updatedFullOrder == _uiState.value.cardOrder) return
        _uiState.update { it.copy(cardOrder = updatedFullOrder) }
        val repo = settingsRepository ?: return
        viewModelScope.launch {
            repo.setVentasCardOrder(updatedFullOrder.map { it.name })
        }
    }

    private fun observeSyncState() {
        viewModelScope.launch {
            var wasSyncing = false
            syncRepository.syncState.collect { syncState ->
                val isSyncing = syncState == SyncStateEnum.SYNCING
                if (!isManualSyncActive) {
                    _uiState.update { it.copy(isSyncing = isSyncing) }
                }
                if (wasSyncing && !isSyncing && !isManualSyncActive) {
                    refresh()
                }
                wasSyncing = isSyncing
            }
        }
    }

    private suspend fun fetchDisplayedShiftSummary(
        selectedShiftId: String?,
        shiftsForSelectedPeriod: List<CashierShift>,
        activeShift: CashierShift?
    ): ShiftSummary? {
        val targetShiftId = resolveDisplayedShiftId(
            selectedShiftId = selectedShiftId,
            shiftsForSelectedPeriod = shiftsForSelectedPeriod,
            activeShift = activeShift
        ) ?: return null
        return getShiftSummaryUseCase(targetShiftId).getOrNull()
    }

    private fun observeActiveShift() {
        viewModelScope.launch {
            getActiveShiftUseCase().collect { shift ->
                _uiState.update { it.copy(activeShift = shift) }
                movementsJob?.cancel()
                if (shift != null) {
                    val initialSummary = fetchDisplayedShiftSummary(
                        selectedShiftId = _uiState.value.selectedShiftId,
                        shiftsForSelectedPeriod = _uiState.value.shiftsForSelectedPeriod,
                        activeShift = shift
                    )
                    _uiState.update { it.copy(displayedShiftSummary = initialSummary) }
                    movementsJob = viewModelScope.launch {
                        shiftRepository.getMovementsForShiftFlow(shift.id).collect { movements ->
                            _uiState.update { it.copy(activeShiftMovements = movements) }
                            val updatedSummary = fetchDisplayedShiftSummary(
                                selectedShiftId = _uiState.value.selectedShiftId,
                                shiftsForSelectedPeriod = _uiState.value.shiftsForSelectedPeriod,
                                activeShift = _uiState.value.activeShift
                            )
                            _uiState.update { it.copy(displayedShiftSummary = updatedSummary) }
                        }
                    }
                } else {
                    val summary = fetchDisplayedShiftSummary(
                        selectedShiftId = _uiState.value.selectedShiftId,
                        shiftsForSelectedPeriod = _uiState.value.shiftsForSelectedPeriod,
                        activeShift = null
                    )
                    _uiState.update {
                        it.copy(
                            activeShiftMovements = emptyList(),
                            displayedShiftSummary = summary
                        )
                    }
                }
            }
        }
    }

    fun selectShiftFilter(shiftId: String?) {
        _uiState.update { it.copy(selectedShiftId = shiftId) }
        val (startTime, endTime) = if (_uiState.value.selectedPeriod == SalesPeriodPreset.RANGO &&
            _uiState.value.customStartDate != null && _uiState.value.customEndDate != null
        ) {
            Pair(_uiState.value.customStartDate!!, _uiState.value.customEndDate!!)
        } else {
            getPeriodTimeRange(_uiState.value.selectedPeriod)
        }
        loadDataForRange(startTime, endTime, shiftId = shiftId, preserveSelectedShift = true)
    }

    fun selectPeriod(preset: SalesPeriodPreset) {
        if (preset == SalesPeriodPreset.RANGO) {
            _uiState.update { it.copy(showDateRangePicker = true) }
        } else {
            _uiState.update { it.copy(selectedPeriod = preset, showDateRangePicker = false, selectedShiftId = null) }
            loadDataForPeriod(preset)
        }
    }

    fun setCustomDateRange(startDateMillis: Long, endDateMillis: Long) {
        _uiState.update {
            it.copy(
                selectedPeriod = SalesPeriodPreset.RANGO,
                customStartDate = startDateMillis,
                customEndDate = endDateMillis,
                showDateRangePicker = false,
                selectedShiftId = null
            )
        }
        loadDataForRange(startDateMillis, endDateMillis)
    }

    fun openDateRangePicker() {
        _uiState.update { it.copy(showDateRangePicker = true) }
    }

    fun dismissDateRangePicker() {
        _uiState.update { it.copy(showDateRangePicker = false) }
    }

    fun refresh() {
        val currentState = _uiState.value
        val (startTime, endTime) = if (currentState.selectedPeriod == SalesPeriodPreset.RANGO &&
            currentState.customStartDate != null && currentState.customEndDate != null
        ) {
            Pair(currentState.customStartDate, currentState.customEndDate)
        } else {
            getPeriodTimeRange(currentState.selectedPeriod)
        }
        loadDataForRange(startTime, endTime, shiftId = currentState.selectedShiftId, preserveSelectedShift = true)
    }

    fun refreshSync() {
        viewModelScope.launch {
            isManualSyncActive = true
            _uiState.update { it.copy(isSyncing = true) }
            try {
                withContext(Dispatchers.IO) {
                    syncRepository.syncAll(isManual = true)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
            } finally {
                isManualSyncActive = false
                refresh()
                _uiState.update { it.copy(isSyncing = false) }
            }
        }
    }

    fun selectSaleForDetail(sale: Sale?) {
        if (sale == null) {
            _uiState.update { it.copy(selectedSaleDetails = null) }
            return
        }
        viewModelScope.launch {
            val items = saleRepository.getItemsBySaleId(sale.id)
            _uiState.update { it.copy(selectedSaleDetails = Pair(sale, items)) }
        }
    }

    fun openCancelSaleDialog(sale: Sale) {
        _uiState.update { it.copy(saleToCancel = sale) }
    }

    fun dismissCancelSaleDialog() {
        _uiState.update { it.copy(saleToCancel = null) }
    }

    fun cancelSale(sale: Sale) {
        viewModelScope.launch {
            _uiState.update { it.copy(isCancellingSale = true) }
            val result = cancelSaleUseCase(sale.id)
            if (result.isSuccess) {
                _uiState.update {
                    it.copy(
                        isCancellingSale = false,
                        saleToCancel = null,
                        selectedSaleDetails = null,
                        shiftActionSuccess = "Venta #${sale.folio} cancelada exitosamente"
                    )
                }
                refresh()
            } else {
                _uiState.update {
                    it.copy(
                        isCancellingSale = false,
                        shiftActionError = result.exceptionOrNull()?.message ?: "Error al cancelar la venta"
                    )
                }
            }
        }
    }

    // Acciones de Turno y Movimientos
    fun openInflowDialog() {
        _uiState.update {
            it.copy(
                showInflowDialog = true,
                showOutflowDialog = false,
                showCloseShiftDialog = false,
                shiftActionError = null
            )
        }
    }

    fun openOutflowDialog() {
        _uiState.update {
            it.copy(
                showInflowDialog = false,
                showOutflowDialog = true,
                showCloseShiftDialog = false,
                shiftActionError = null
            )
        }
    }

    fun openCloseShiftDialog() {
        val activeShift = _uiState.value.activeShift
        if (activeShift == null) {
            _uiState.update { it.copy(shiftActionError = "No hay ningún turno activo.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, shiftActionError = null) }
            val summaryResult = getShiftSummaryUseCase(activeShift.id)
            if (summaryResult.isSuccess) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        showCloseShiftDialog = true,
                        shiftSummary = summaryResult.getOrNull()
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        shiftActionError = summaryResult.exceptionOrNull()?.message ?: "Error al obtener resumen de turno"
                    )
                }
            }
        }
    }

    fun dismissShiftDialogs() {
        _uiState.update {
            it.copy(
                showInflowDialog = false,
                showOutflowDialog = false,
                showCloseShiftDialog = false,
                shiftActionError = null
            )
        }
    }

    fun recordCashMovement(type: CashMovementType, amount: Double, reason: String) {
        val activeShift = _uiState.value.activeShift
        if (activeShift == null) {
            _uiState.update { it.copy(shiftActionError = "No hay ningún turno activo para registrar movimientos.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isRecordingMovement = true, shiftActionError = null) }
            val result = recordCashMovementUseCase(
                shiftId = activeShift.id,
                cashierId = activeShift.cashierId,
                type = type,
                amount = amount,
                reason = reason
            )
            _uiState.update {
                if (result.isSuccess) {
                    it.copy(
                        isRecordingMovement = false,
                        showInflowDialog = false,
                        showOutflowDialog = false,
                        shiftActionSuccess = if (type == CashMovementType.ENTRADA) "Entrada de efectivo registrada" else "Salida de efectivo registrada"
                    )
                } else {
                    it.copy(
                        isRecordingMovement = false,
                        shiftActionError = result.exceptionOrNull()?.message ?: "Error al registrar movimiento"
                    )
                }
            }
        }
    }

    fun closeShift(countedCash: Double, notes: String?) {
        val activeShift = _uiState.value.activeShift
        if (activeShift == null) {
            _uiState.update { it.copy(shiftActionError = "No hay ningún turno activo.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isClosingShift = true, shiftActionError = null) }
            val result = closeShiftUseCase(activeShift.id, countedCash, notes)
            _uiState.update {
                if (result.isSuccess) {
                    it.copy(
                        isClosingShift = false,
                        showCloseShiftDialog = false,
                        shiftSummary = null,
                        shiftActionSuccess = "Turno cerrado exitosamente. Corte de caja guardado."
                    )
                } else {
                    it.copy(
                        isClosingShift = false,
                        shiftActionError = result.exceptionOrNull()?.message ?: "Error al cerrar turno"
                    )
                }
            }
            if (result.isSuccess) {
                refresh()
            }
        }
    }

    fun clearShiftActionResult() {
        _uiState.update { it.copy(shiftActionError = null, shiftActionSuccess = null) }
    }

    private fun loadDataForPeriod(preset: SalesPeriodPreset) {
        val (startTime, endTime) = getPeriodTimeRange(preset)
        loadDataForRange(startTime, endTime)
    }

    private fun loadDataForRange(
        startTime: Long,
        endTime: Long,
        shiftId: String? = null,
        preserveSelectedShift: Boolean = false
    ) {
        loadDataJob?.cancel()
        loadDataJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }

            val shifts = shiftRepository.getShiftsBetween(startTime, endTime)

            val summary = getSalesSummaryUseCase.getSummary(startTime, endTime, shiftId)
            val deliveryComparison = getSalesSummaryUseCase.getDeliveryComparison(startTime, endTime,
                shiftId
            )
            val soldProducts = getSalesSummaryUseCase.getSoldProducts(startTime, endTime, shiftId = shiftId)
            val topSellers = getSalesSummaryUseCase.getTopSellers(startTime, endTime, limit = 10, shiftId = shiftId)
            val leastSellers = getSalesSummaryUseCase.getLeastSellers(startTime, endTime, limit = 10, shiftId = shiftId)
            val paymentMethodMetrics = getSalesSummaryUseCase.getPaymentMethodMetrics(startTime, endTime, summary.totalVentas, shiftId = shiftId)
            val categorySalesMetrics = getSalesSummaryUseCase.getCategorySalesMetrics(startTime, endTime, summary.totalVentas, shiftId = shiftId)
            val dailySalesMetrics = getSalesSummaryUseCase.getDailySalesMetrics(startTime, endTime, shiftId = shiftId)
            val recentSales = saleRepository.getSalesBetween(startTime, endTime, limit = -1, offset = 0, shiftId = shiftId)
            val displayedShiftSummary = fetchDisplayedShiftSummary(
                selectedShiftId = shiftId,
                shiftsForSelectedPeriod = shifts,
                activeShift = _uiState.value.activeShift
            )

            _uiState.update {
                it.copy(
                    isLoading = false,
                    shiftsForSelectedPeriod = shifts,
                    selectedShiftId = shiftId,
                    summary = summary,
                    displayedShiftSummary = displayedShiftSummary,
                    deliveryComparison = deliveryComparison,
                    soldProducts = soldProducts,
                    topSellers = topSellers,
                    leastSellers = leastSellers,
                    paymentMethodMetrics = paymentMethodMetrics,
                    categorySalesMetrics = categorySalesMetrics,
                    dailySalesMetrics = dailySalesMetrics,
                    recentSales = recentSales
                )
            }
        }
    }

    private fun getPeriodTimeRange(preset: SalesPeriodPreset): Pair<Long, Long> {
        val zoneId = java.time.ZoneId.systemDefault()
        val today = java.time.LocalDate.now(zoneId)
        val nowMillis = currentTimeMillis()

        val startOfToday = today.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val endOfToday = today.atTime(23, 59, 59, 999_000_000).atZone(zoneId).toInstant().toEpochMilli()

        return when (preset) {
            SalesPeriodPreset.HOY -> Pair(startOfToday, maxOf(nowMillis, endOfToday))
            SalesPeriodPreset.AYER -> {
                val yesterday = today.minusDays(1)
                val startOfYesterday = yesterday.atStartOfDay(zoneId).toInstant().toEpochMilli()
                val endOfYesterday = yesterday.atTime(23, 59, 59, 999_000_000).atZone(zoneId).toInstant().toEpochMilli()
                Pair(startOfYesterday, endOfYesterday)
            }
            SalesPeriodPreset.ULTIMOS_7_DIAS -> {
                val startOf7Days = today.minusDays(6).atStartOfDay(zoneId).toInstant().toEpochMilli()
                Pair(startOf7Days, maxOf(nowMillis, endOfToday))
            }
            SalesPeriodPreset.ULTIMAS_4_SEMANAS -> {
                val startOf4Weeks = today.minusDays(27).atStartOfDay(zoneId).toInstant().toEpochMilli()
                Pair(startOf4Weeks, maxOf(nowMillis, endOfToday))
            }
            SalesPeriodPreset.RANGO -> {
                val start = _uiState.value.customStartDate ?: startOfToday
                val end = _uiState.value.customEndDate ?: endOfToday
                Pair(start, end)
            }
        }
    }

    fun reprintSaleReceipt(sale: Sale, items: List<SaleItem>? = null) {
        viewModelScope.launch {
            reprintSaleReceiptUseCase(sale, items)
        }
    }
}
