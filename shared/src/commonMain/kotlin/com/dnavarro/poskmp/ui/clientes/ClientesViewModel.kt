package com.dnavarro.poskmp.ui.clientes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dnavarro.poskmp.domain.model.Customer
import com.dnavarro.poskmp.domain.model.CustomerDiscountType
import com.dnavarro.poskmp.domain.model.Sale
import com.dnavarro.poskmp.domain.model.SaleItem
import com.dnavarro.poskmp.data.SaleRepository
import com.dnavarro.poskmp.domain.usecase.CancelSaleUseCase
import com.dnavarro.poskmp.domain.usecase.ReprintSaleReceiptUseCase
import com.dnavarro.poskmp.domain.usecase.GetCustomerAccountStatementUseCase
import com.dnavarro.poskmp.domain.usecase.GetCustomersUseCase
import com.dnavarro.poskmp.domain.usecase.RecordCustomerPaymentUseCase
import com.dnavarro.poskmp.domain.usecase.SaveCustomerUseCase
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import com.dnavarro.poskmp.data.SettingsRepository
import com.dnavarro.poskmp.data.sync.SyncRepository
import com.dnavarro.poskmp.data.sync.SyncStateEnum
import com.dnavarro.poskmp.util.matchesSearchQuery
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(FlowPreview::class)
class ClientesViewModel(
    private val getCustomersUseCase: GetCustomersUseCase,
    private val saveCustomerUseCase: SaveCustomerUseCase,
    private val recordCustomerPaymentUseCase: RecordCustomerPaymentUseCase,
    private val getCustomerAccountStatementUseCase: GetCustomerAccountStatementUseCase,
    private val saleRepository: SaleRepository,
    private val cancelSaleUseCase: CancelSaleUseCase,
    private val reprintSaleReceiptUseCase: ReprintSaleReceiptUseCase,
    private val syncRepository: SyncRepository,
    settingsRepository: SettingsRepository
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    private val _internalState = MutableStateFlow(ClientesUiState(isLoading = true))

    init {
        viewModelScope.launch {
            var wasSyncing = false
            syncRepository.syncState.collect { syncState ->
                val isSyncing = syncState == SyncStateEnum.SYNCING
                if (wasSyncing && !isSyncing) {
                    _internalState.value.selectedCustomerForStatement?.let { customer ->
                        loadAccountStatement(customer.id)
                    }
                }
                wasSyncing = isSyncing
            }
        }
    }

    private val _debouncedSearchQuery = _searchQuery.debounce { query ->
        if (query.isEmpty()) 0L else 300L
    }

    private val _filteredCustomersFlow = combine(
        getCustomersUseCase(),
        _debouncedSearchQuery
    ) { customerList, query ->
        val filtered = if (query.isBlank()) {
            customerList
        } else {
            val q = query.trim()
            customerList.filter {
                it.nombre.matchesSearchQuery(q) ||
                it.telefono.matchesSearchQuery(q) ||
                it.direccion.matchesSearchQuery(q)
            }
        }

        val totalDebt = customerList.filter { it.saldoDeudor > 0.0 }.sumOf { it.saldoDeudor }
        val debtorsCount = customerList.count { it.saldoDeudor > 0.0 }.toLong()
        Triple(customerList, filtered, Pair(totalDebt, debtorsCount))
    }

    private val _baseFlow = combine(
        _filteredCustomersFlow,
        _searchQuery,
        _internalState
    ) { filteredData, query, internal ->
        Triple(filteredData, query, internal)
    }

    val uiState: StateFlow<ClientesUiState> = combine(
        _baseFlow,
        syncRepository.syncState,
        settingsRepository.receiptSettingsFlow
    ) { (filteredData, query, internal), syncState, receiptSettings ->
        val (customerList, filtered, debtPair) = filteredData
        val (totalDebt, debtorsCount) = debtPair
        val debtSummary = internal.debtSummary.copy(
            totalClientes = customerList.size.toLong(),
            totalDeudaAcumulada = totalDebt,
            clientesConDeuda = debtorsCount
        )

        internal.copy(
            clientes = customerList,
            filteredClientes = filtered,
            searchQuery = query,
            debtSummary = debtSummary,
            isLoading = false,
            isSyncing = syncState == SyncStateEnum.SYNCING,
            receiptSettings = receiptSettings
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ClientesUiState(isLoading = true)
    )

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun openCreateCustomerDialog() {
        _internalState.update {
            it.copy(showCustomerForm = true, customerToEdit = null)
        }
    }

    fun openEditCustomerDialog(customer: Customer) {
        _internalState.update {
            it.copy(showCustomerForm = true, customerToEdit = customer)
        }
    }

    fun dismissCustomerFormDialog() {
        _internalState.update {
            it.copy(showCustomerForm = false, customerToEdit = null)
        }
    }

    fun saveCustomer(
        id: String?,
        nombre: String,
        telefono: String,
        direccion: String,
        notas: String,
        limiteCredito: Double,
        siempreMayoreo: Boolean = false,
        tipoDescuento: CustomerDiscountType = if (siempreMayoreo) CustomerDiscountType.WHOLESALE else CustomerDiscountType.NONE,
        porcentajeDescuento: Double = 0.0
    ) {
        viewModelScope.launch {
            val result = saveCustomerUseCase(
                id = id,
                nombre = nombre,
                telefono = telefono,
                direccion = direccion,
                notas = notas,
                limiteCredito = limiteCredito,
                siempreMayoreo = siempreMayoreo,
                tipoDescuento = tipoDescuento,
                porcentajeDescuento = porcentajeDescuento
            )
            result.onSuccess {
                dismissCustomerFormDialog()
                launch(Dispatchers.IO) {
                    syncRepository.syncAll()
                }
            }.onFailure { error ->
                _internalState.update {
                    it.copy(errorMessage = error.message ?: "Error al guardar cliente")
                }
            }
        }
    }

    fun openAccountStatement(customer: Customer) {
        _internalState.update {
            it.copy(
                selectedCustomerForStatement = customer,
                isLoadingStatement = true,
                statementItems = emptyList()
            )
        }
        loadAccountStatement(customer.id)
    }

    private fun loadAccountStatement(customerId: String) {
        viewModelScope.launch {
            val items = getCustomerAccountStatementUseCase(customerId)
            val updatedCustomer = getCustomersUseCase.getById(customerId)
            _internalState.update {
                it.copy(
                    statementItems = items,
                    isLoadingStatement = false,
                    selectedCustomerForStatement = updatedCustomer ?: it.selectedCustomerForStatement
                )
            }
        }
    }

    fun dismissAccountStatement() {
        _internalState.update {
            it.copy(
                selectedCustomerForStatement = null,
                statementItems = emptyList(),
                isLoadingStatement = false,
                selectedSaleDetails = null,
                saleToCancel = null
            )
        }
    }

    fun openSaleDetail(saleId: String) {
        viewModelScope.launch {
            val sale = saleRepository.getSaleById(saleId) ?: return@launch
            val items = saleRepository.getItemsBySaleId(saleId)
            _internalState.update { it.copy(selectedSaleDetails = Pair(sale, items)) }
        }
    }

    fun dismissSaleDetail() {
        _internalState.update { it.copy(selectedSaleDetails = null) }
    }

    fun openCancelSaleDialog(sale: Sale) {
        _internalState.update { it.copy(saleToCancel = sale) }
    }

    fun dismissCancelSaleDialog() {
        _internalState.update { it.copy(saleToCancel = null) }
    }

    fun cancelSale(sale: Sale) {
        viewModelScope.launch {
            _internalState.update { it.copy(isCancellingSale = true) }
            val result = cancelSaleUseCase(sale.id)
            if (result.isSuccess) {
                _internalState.update {
                    it.copy(isCancellingSale = false, saleToCancel = null, selectedSaleDetails = null)
                }
                _internalState.value.selectedCustomerForStatement?.let { loadAccountStatement(it.id) }
                launch(Dispatchers.IO) {
                    syncRepository.syncAll()
                }
            } else {
                _internalState.update {
                    it.copy(
                        isCancellingSale = false,
                        errorMessage = result.exceptionOrNull()?.message ?: "Error al cancelar la venta"
                    )
                }
            }
        }
    }

    fun reprintSaleReceipt(sale: Sale, items: List<SaleItem>) {
        viewModelScope.launch {
            reprintSaleReceiptUseCase(sale, items)
        }
    }

    fun openRecordPaymentDialog(customer: Customer) {
        _internalState.update {
            it.copy(showPaymentDialogFor = customer)
        }
    }

    fun dismissRecordPaymentDialog() {
        _internalState.update {
            it.copy(showPaymentDialogFor = null)
        }
    }

    fun recordPayment(
        customerId: String,
        monto: Double,
        metodoPago: String,
        notas: String
    ) {
        viewModelScope.launch {
            val result = recordCustomerPaymentUseCase(
                customerId = customerId,
                monto = monto,
                metodoPago = metodoPago,
                notas = notas
            )
            result.onSuccess {
                dismissRecordPaymentDialog()
                if (_internalState.value.selectedCustomerForStatement?.id == customerId) {
                    loadAccountStatement(customerId)
                }
                launch(Dispatchers.IO) {
                    syncRepository.syncAll()
                }
            }.onFailure { error ->
                _internalState.update {
                    it.copy(errorMessage = error.message ?: "Error al registrar abono")
                }
            }
        }
    }

    fun deletePayment(paymentId: String, customerId: String) {
        viewModelScope.launch {
            recordCustomerPaymentUseCase.deletePayment(paymentId)
            if (_internalState.value.selectedCustomerForStatement?.id == customerId) {
                loadAccountStatement(customerId)
            }
            launch(Dispatchers.IO) {
                syncRepository.syncAll()
            }
        }
    }

    fun openDeleteConfirm(customer: Customer) {
        _internalState.update {
            it.copy(showDeleteConfirmFor = customer)
        }
    }

    fun dismissDeleteConfirm() {
        _internalState.update {
            it.copy(showDeleteConfirmFor = null)
        }
    }

    fun deleteCustomer(id: String) {
        viewModelScope.launch {
            saveCustomerUseCase.setCustomerActiveStatus(id, activo = false)
            dismissDeleteConfirm()
            if (_internalState.value.selectedCustomerForStatement?.id == id) {
                dismissAccountStatement()
            }
            launch(Dispatchers.IO) {
                syncRepository.syncAll()
            }
        }
    }

    fun refreshSync() {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    syncRepository.syncAll(isManual = true)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
            } finally {
                _internalState.value.selectedCustomerForStatement?.let { customer ->
                    loadAccountStatement(customer.id)
                }
            }
        }
    }
}
