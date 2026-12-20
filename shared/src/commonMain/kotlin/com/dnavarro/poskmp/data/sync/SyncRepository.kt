package com.dnavarro.poskmp.data.sync

import com.dnavarro.poskmp.data.SettingsRepository
import com.dnavarro.poskmp.data.source.local.AguinaldoPictureFileStore
import com.dnavarro.poskmp.data.source.local.createAguinaldoPictureFileStore
import com.dnavarro.poskmp.data.source.remote.SupabaseRemoteDataSource
import com.dnavarro.poskmp.domain.model.DeviceRole
import com.dnavarro.poskmp.data.source.remote.dto.AguinaldoDto
import com.dnavarro.poskmp.data.source.remote.dto.AguinaldoItemDto
import com.dnavarro.poskmp.data.source.remote.dto.AguinaldoPictureDto
import com.dnavarro.poskmp.data.source.remote.dto.CashMovementDto
import com.dnavarro.poskmp.data.source.remote.dto.CashierDto
import com.dnavarro.poskmp.data.source.remote.dto.CustomerDto
import com.dnavarro.poskmp.data.source.remote.dto.CustomerPaymentDto
import com.dnavarro.poskmp.data.source.remote.dto.DeletedRecordDto
import com.dnavarro.poskmp.data.source.remote.dto.ProductDto
import com.dnavarro.poskmp.data.source.remote.dto.RemoteAuditLogDto
import com.dnavarro.poskmp.data.source.remote.dto.SaleDto
import com.dnavarro.poskmp.data.source.remote.dto.SaleItemDto
import com.dnavarro.poskmp.data.source.remote.dto.ShiftDto
import com.dnavarro.poskmp.data.source.remote.dto.StoreSettingsDto
import com.dnavarro.poskmp.db.AppDatabase
import com.dnavarro.poskmp.db.AppDatabaseQueries
import com.dnavarro.poskmp.db.Products
import com.dnavarro.poskmp.util.currentTimeMillis
import com.dnavarro.poskmp.util.disambiguateProductName
import com.dnavarro.poskmp.util.encodeToJsonBarcodes
import com.dnavarro.poskmp.util.isAndroid
import com.dnavarro.poskmp.util.matchesBarcode
import com.dnavarro.poskmp.util.normalizeBarcode
import com.dnavarro.poskmp.util.parseBarcodes
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.time.Duration.Companion.milliseconds

enum class SyncStateEnum {
    IDLE,
    SYNCING,
    SUCCESS,
    ERROR
}

data class SyncReport(
    val success: Boolean,
    val message: String = "",
    val itemsPushed: Int = 0,
    val itemsPulled: Int = 0,
    val isThrottled: Boolean = false
)

interface SyncRepository {
    val syncState: StateFlow<SyncStateEnum>
    val lastError: StateFlow<String?>

    suspend fun testConnection(url: String, key: String): Result<Boolean>
    suspend fun syncAll(
        forceFullSync: Boolean = false,
        isManual: Boolean = false,
        force: Boolean = false
    ): Result<SyncReport>
    suspend fun getRemoteAuditLogs(limit: Int = 100): Result<List<RemoteAuditLogDto>>
}

class SyncRepositoryImpl(
    private val database: AppDatabase,
    private val remoteDataSource: SupabaseRemoteDataSource,
    private val settingsRepository: SettingsRepository,
    private val pictureFileStore: AguinaldoPictureFileStore = createAguinaldoPictureFileStore()
) : SyncRepository {

    private val _syncState = MutableStateFlow(SyncStateEnum.IDLE)
    override val syncState: StateFlow<SyncStateEnum> = _syncState.asStateFlow()

    private val _lastError = MutableStateFlow<String?>(null)
    override val lastError: StateFlow<String?> = _lastError.asStateFlow()

    private val syncMutex = Mutex()
    private val scheduleMutex = Mutex()
    private val syncScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var pendingDebouncedSyncJob: Job? = null
    private var pendingSyncIsForced: Boolean = false
    private var lastAttemptTimestamp: Long = 0L

    companion object {
        const val ANDROID_MIN_SYNC_INTERVAL_MS = 20 * 1000L // 20 segundos en Android
        const val JVM_MIN_SYNC_INTERVAL_MS = 2 * 60 * 1000L // 2 minutos en JVM
        private const val FORCED_RETRY_DELAY_MS = 1000L
        val MIN_SYNC_INTERVAL_MS: Long
            get() = if (isAndroid()) ANDROID_MIN_SYNC_INTERVAL_MS else JVM_MIN_SYNC_INTERVAL_MS
    }

    private suspend fun schedulePendingSync(delayMs: Long, force: Boolean = false) {
        val currentCallerJob = currentCoroutineContext()[Job]
        scheduleMutex.withLock {
            val activeJob = pendingDebouncedSyncJob
            if (activeJob != null && activeJob.isActive && activeJob != currentCallerJob) {
                if (force && !pendingSyncIsForced) {
                    activeJob.cancel()
                } else {
                    return
                }
            }
            pendingSyncIsForced = force
            val effectiveDelay = if (force) {
                maxOf(FORCED_RETRY_DELAY_MS, delayMs)
            } else {
                maxOf(FORCED_RETRY_DELAY_MS, delayMs + 500L)
            }
            pendingDebouncedSyncJob = syncScope.launch {
                delay(effectiveDelay.milliseconds)
                val shouldForce = scheduleMutex.withLock {
                    val forced = pendingSyncIsForced
                    if (pendingDebouncedSyncJob == coroutineContext[Job]) {
                        pendingDebouncedSyncJob = null
                        pendingSyncIsForced = false
                    }
                    forced
                }
                if (shouldForce) {
                    syncAll(force = true)
                } else {
                    syncAll()
                }
            }
        }
    }

    override suspend fun testConnection(url: String, key: String): Result<Boolean> = withContext(Dispatchers.IO) {
        remoteDataSource.testConnection(url, key)
    }

    override suspend fun syncAll(
        forceFullSync: Boolean,
        isManual: Boolean,
        force: Boolean
    ): Result<SyncReport> = withContext(Dispatchers.IO) {
        val autoSync = settingsRepository.autoSyncEnabledFlow.first()
        if (!isManual && !autoSync && !force) {
            // Sincronización automática desactivada por el usuario en Ajustes
            return@withContext Result.success(SyncReport(success = true, message = "Auto sync disabled"))
        }

        val url = settingsRepository.supabaseUrlFlow.first()
        val key = settingsRepository.supabaseKeyFlow.first()

        if (url.isBlank() || key.isBlank()) {
            if (isManual) {
                val msg = "Credenciales de Supabase no configuradas"
                _lastError.value = msg
                _syncState.value = SyncStateEnum.ERROR
                return@withContext Result.failure(IllegalStateException(msg))
            } else {
                return@withContext Result.success(SyncReport(success = true, message = "Not configured"))
            }
        }

        // 1. Evitar ejecuciones simultáneas / spam concurrente
        if (syncMutex.isLocked || _syncState.value == SyncStateEnum.SYNCING) {
            if (force) {
                schedulePendingSync(FORCED_RETRY_DELAY_MS, force = true)
            } else if (!isManual) {
                schedulePendingSync(MIN_SYNC_INTERVAL_MS)
            }
            return@withContext Result.success(
                SyncReport(
                    success = true,
                    message = "Sincronización en curso",
                    isThrottled = true
                )
            )
        }

        val now = currentTimeMillis()

        // 2. Control de intervalo / cooldown (20s en Android, 2m en JVM entre sincronizaciones)
        if (!force && !forceFullSync) {
            val elapsedSinceAttempt = now - lastAttemptTimestamp
            if (lastAttemptTimestamp > 0L && elapsedSinceAttempt in 0..5000L) {
                return@withContext Result.success(
                    SyncReport(
                        success = true,
                        message = "Espera unos segundos antes de reintentar",
                        isThrottled = true
                    )
                )
            }

            val lastSync = settingsRepository.lastSyncTimestampFlow.first()
            val elapsedSinceSuccess = now - lastSync
            if (lastSync > 0L && elapsedSinceSuccess in 0 until MIN_SYNC_INTERVAL_MS) {
                val remainingMs = MIN_SYNC_INTERVAL_MS - elapsedSinceSuccess
                val remainingMin = remainingMs / 60_000L
                val remainingSec = (remainingMs / 1000L) % 60
                val formattedTime = if (remainingMin > 0) "${remainingMin}m ${remainingSec}s" else "${remainingSec}s"
                val msg = "Sincronizado recientemente. Espera $formattedTime para la siguiente sincronización."

                if (!isManual) {
                    schedulePendingSync(remainingMs)
                }

                return@withContext Result.success(
                    SyncReport(
                        success = true,
                        message = msg,
                        isThrottled = true
                    )
                )
            }
        }

        syncMutex.withLock {
            val callerJob = coroutineContext[Job]
            scheduleMutex.withLock {
                val activeJob = pendingDebouncedSyncJob
                if (activeJob != null && activeJob != callerJob) {
                    activeJob.cancel()
                }
                pendingDebouncedSyncJob = null
                pendingSyncIsForced = false
            }

            val syncStartTime = currentTimeMillis()

            _syncState.value = SyncStateEnum.SYNCING
            _lastError.value = null
            lastAttemptTimestamp = syncStartTime

            try {
                val queries = database.appDatabaseQueries
                var totalPushed = 0
                var totalPulled = 0
                val numericValidationIssues = mutableListOf<SyncNumericIssue>()
                var earliestDeferredTimestamp: Long? = null
                var hasDeferredAguinaldoItems = false
                var hasDeferredAguinaldoPictures = false

                val deviceRole = settingsRepository.deviceRoleFlow.first()
                val canPushCatalogAndSettings = deviceRole == DeviceRole.ADMIN
                val canPushSalesAndPayments = deviceRole == DeviceRole.ADMIN || deviceRole == DeviceRole.POS_CLIENT
                val canPushCashiers = deviceRole == DeviceRole.ADMIN || deviceRole == DeviceRole.POS_CLIENT

                val lastSync = if (forceFullSync) 0L else settingsRepository.lastSyncTimestampFlow.first()
                var productsAlreadyPulled = false

            // ----------------------------------------------------
            // 1. FASE PUSH (Subir datos locales pendientes)
            // ----------------------------------------------------

            // A) Productos (Solo ADMIN puede sincronizar catálogo hacia la nube)
            if (canPushCatalogAndSettings) {
                // Pre-pull: Descargar novedades remotas previo a la subida para resolver conflictos de nombres y códigos
                val prePulledProductsResult = remoteDataSource.pullProducts(url, key, lastSync)
                if (prePulledProductsResult.isFailure) {
                    throw prePulledProductsResult.exceptionOrNull() ?: Exception("Error al descargar catálogo previo a la sincronización")
                }
                val remoteProducts = prePulledProductsResult.getOrDefault(emptyList())
                syncRemoteProducts(queries, remoteProducts)
                totalPulled += remoteProducts.size
                productsAlreadyPulled = true

                var unsyncedProducts = queries.selectUnsyncedProducts().executeAsList()
                if (unsyncedProducts.isNotEmpty()) {
                    var productDtos = unsyncedProducts.map { p ->
                        ProductDto(
                            id = p.id,
                            codigos = p.codigos,
                            nombre = p.nombre,
                            precio = p.precio,
                            costo = p.costo,
                            categoria = p.categoria,
                            activo = p.activo == 1L,
                            porPeso = p.por_peso == 1L,
                            precioMayoreo = p.precio_mayoreo,
                            precioDelivery = p.precio_delivery,
                            esFavorito = p.es_favorito == 1L,
                            piezas = p.piezas,
                            createdAt = p.created_at,
                            updatedAt = p.updated_at
                        )
                    }.filter { dto ->
                        val issues = SyncNumericBoundsValidator.validateProduct(dto)
                        if (issues.isNotEmpty()) {
                            numericValidationIssues.addAll(issues)
                            false
                        } else {
                            true
                        }
                    }
                    if (productDtos.isNotEmpty()) {
                        var pushResult = remoteDataSource.pushProducts(url, key, productDtos)
                        if (pushResult.isFailure) {
                            val errorMsg = pushResult.exceptionOrNull()?.message ?: ""
                            val isDuplicateError = errorMsg.contains("23505") ||
                                errorMsg.contains("uq_products_nombre", ignoreCase = true) ||
                                errorMsg.contains("idx_products_nombre_unique", ignoreCase = true) ||
                                errorMsg.contains("idx_products_codigos", ignoreCase = true) ||
                                errorMsg.contains("product_barcodes", ignoreCase = true) ||
                                errorMsg.contains("duplicate key", ignoreCase = true) ||
                                errorMsg.contains("already exists", ignoreCase = true)

                            if (isDuplicateError) {
                                // En caso de carrera concurrente, descargar todo el catálogo remoto y desambiguar
                                val fullPullResult = remoteDataSource.pullProducts(url, key, 0L)
                                if (fullPullResult.isSuccess) {
                                    val allRemote = fullPullResult.getOrDefault(emptyList())
                                    syncRemoteProducts(queries, allRemote)
                                    unsyncedProducts = queries.selectUnsyncedProducts().executeAsList()
                                    productDtos = unsyncedProducts.map { p ->
                                        ProductDto(
                                            id = p.id,
                                            codigos = p.codigos,
                                            nombre = p.nombre,
                                            precio = p.precio,
                                            costo = p.costo,
                                            categoria = p.categoria,
                                            activo = p.activo == 1L,
                                            porPeso = p.por_peso == 1L,
                                            precioMayoreo = p.precio_mayoreo,
                                            precioDelivery = p.precio_delivery,
                                            esFavorito = p.es_favorito == 1L,
                                            piezas = p.piezas,
                                            createdAt = p.created_at,
                                            updatedAt = p.updated_at
                                        )
                                    }.filter { dto ->
                                        val issues = SyncNumericBoundsValidator.validateProduct(dto)
                                        if (issues.isNotEmpty()) {
                                            numericValidationIssues.addAll(issues)
                                            false
                                        } else {
                                            true
                                        }
                                    }
                                    pushResult = if (productDtos.isNotEmpty()) {
                                        remoteDataSource.pushProducts(url, key, productDtos)
                                    } else {
                                        Result.success(Unit)
                                    }
                                }
                            }
                        }
                        if (pushResult.isFailure) {
                            throw pushResult.exceptionOrNull() ?: Exception("Error al subir productos")
                        }
                        val validProductIds = productDtos.map { it.id }.toSet()
                        queries.transaction {
                            for (id in validProductIds) {
                                queries.updateProductSyncState(sync_state = "SYNCED", id = id)
                            }
                        }
                        totalPushed += validProductIds.size
                    }
                }
            }

            // B) Clientes (ADMIN y POS_CLIENT pueden sincronizar clientes)
            if (canPushSalesAndPayments) {
                val unsyncedCustomers = queries.selectUnsyncedCustomers().executeAsList()
                if (unsyncedCustomers.isNotEmpty()) {
                    val customerDtos = unsyncedCustomers.map { c ->
                        val isWholesale = c.tipo_descuento == "WHOLESALE" || (c.siempre_mayoreo == 1L && c.tipo_descuento == "NONE")
                        CustomerDto(
                            id = c.id,
                            nombre = c.nombre,
                            telefono = c.telefono,
                            direccion = c.direccion,
                            notas = c.notas,
                            limiteCredito = c.limite_credito,
                            siempreMayoreo = isWholesale,
                            activo = c.activo == 1L,
                            createdAt = c.created_at,
                            updatedAt = c.updated_at,
                            tipoDescuento = if (isWholesale && c.tipo_descuento == "NONE") "WHOLESALE" else c.tipo_descuento,
                            porcentajeDescuento = c.porcentaje_descuento
                        )
                    }.filter { dto ->
                        val issues = SyncNumericBoundsValidator.validateCustomer(dto)
                        if (issues.isNotEmpty()) {
                            numericValidationIssues.addAll(issues)
                            false
                        } else {
                            true
                        }
                    }
                    if (customerDtos.isNotEmpty()) {
                        val pushResult = remoteDataSource.pushCustomers(url, key, customerDtos)
                        if (pushResult.isFailure) {
                            throw pushResult.exceptionOrNull() ?: Exception("Error al subir clientes")
                        }
                        queries.transaction {
                            for (dto in customerDtos) {
                                queries.updateCustomerSyncState(sync_state = "SYNCED", id = dto.id)
                            }
                        }
                        totalPushed += customerDtos.size
                    }
                }
            }

            // C) Abonos de Clientes (ADMIN y POS_CLIENT pueden sincronizar abonos)
            if (canPushSalesAndPayments) {
                val unsyncedPayments = queries.selectUnsyncedCustomerPayments().executeAsList()
                if (unsyncedPayments.isNotEmpty()) {
                    val paymentDtos = unsyncedPayments.map { cp ->
                        CustomerPaymentDto(
                            id = cp.id,
                            customerId = cp.customer_id,
                            monto = cp.monto,
                            metodoPago = cp.metodo_pago,
                            notas = cp.notas,
                            createdAt = cp.created_at
                        )
                    }.filter { dto ->
                        val issues = SyncNumericBoundsValidator.validateCustomerPayment(dto)
                        if (issues.isNotEmpty()) {
                            numericValidationIssues.addAll(issues)
                            false
                        } else {
                            true
                        }
                    }
                    if (paymentDtos.isNotEmpty()) {
                        val pushResult = remoteDataSource.pushCustomerPayments(url, key, paymentDtos)
                        if (pushResult.isFailure) {
                            throw pushResult.exceptionOrNull() ?: Exception("Error al subir abonos")
                        }
                        queries.transaction {
                            for (dto in paymentDtos) {
                                queries.updateCustomerPaymentSyncState(sync_state = "SYNCED", id = dto.id)
                            }
                        }
                        totalPushed += paymentDtos.size
                    }
                }
            }

            // D) Cajeros (ADMIN y POS_CLIENT pueden sincronizar cajeros)
            if (canPushCashiers) {
                val unsyncedCashiers = queries.selectUnsyncedCashiers().executeAsList()
                if (unsyncedCashiers.isNotEmpty()) {
                    val cashierDtos = unsyncedCashiers.map { c ->
                        CashierDto(
                            id = c.id,
                            nombre = c.nombre,
                            pin = c.pin,
                            activo = c.activo == 1L,
                            createdAt = c.created_at,
                            updatedAt = c.updated_at,
                            deviceId = c.device_id
                        )
                    }
                    val pushCashierResult = remoteDataSource.pushCashiers(url, key, cashierDtos)
                    if (pushCashierResult.isFailure) {
                        throw pushCashierResult.exceptionOrNull() ?: Exception("Error al subir cajeros")
                    }
                    queries.transaction {
                        for ((id) in unsyncedCashiers) {
                            queries.updateCashierSyncState(sync_state = "SYNCED", id = id)
                        }
                    }
                    totalPushed += unsyncedCashiers.size
                }
            }

            // E1) Turnos de Caja (ADMIN y POS_CLIENT pueden registrar y subir turnos)
            if (canPushSalesAndPayments) {
                val unsyncedShifts = queries.selectUnsyncedShifts().executeAsList()
                if (unsyncedShifts.isNotEmpty()) {
                    val shiftDtos = unsyncedShifts.map { sh ->
                        ShiftDto(
                            id = sh.id,
                            cashierId = sh.cashier_id,
                            cashierName = sh.cashier_name,
                            startTime = sh.start_time,
                            endTime = sh.end_time,
                            initialCash = sh.initial_cash,
                            finalCashExpected = sh.final_cash_expected,
                            finalCashCounted = sh.final_cash_counted,
                            difference = sh.difference,
                            notes = sh.notes,
                            isClosed = sh.is_closed == 1L,
                            updatedAt = sh.updated_at
                        )
                    }.filter { dto ->
                        val issues = SyncNumericBoundsValidator.validateShift(dto)
                        if (issues.isNotEmpty()) {
                            numericValidationIssues.addAll(issues)
                            false
                        } else {
                            true
                        }
                    }
                    if (shiftDtos.isNotEmpty()) {
                        val pushShiftResult = remoteDataSource.pushShifts(url, key, shiftDtos)
                        if (pushShiftResult.isFailure) {
                            throw pushShiftResult.exceptionOrNull() ?: Exception("Error al subir turnos de caja")
                        }
                        queries.transaction {
                            for (dto in shiftDtos) {
                                queries.updateShiftSyncState(sync_state = "SYNCED", id = dto.id)
                            }
                        }
                        totalPushed += shiftDtos.size
                    }
                }

                // E2) Movimientos de Caja
                val unsyncedMovements = queries.selectUnsyncedCashMovements().executeAsList()
                if (unsyncedMovements.isNotEmpty()) {
                    val movementDtos = unsyncedMovements.map { m ->
                        CashMovementDto(
                            id = m.id,
                            shiftId = m.shift_id,
                            cashierId = m.cashier_id,
                            tipo = m.tipo,
                            monto = m.monto,
                            motivo = m.motivo,
                            createdAt = m.created_at
                        )
                    }.filter { dto ->
                        val issues = SyncNumericBoundsValidator.validateCashMovement(dto)
                        if (issues.isNotEmpty()) {
                            numericValidationIssues.addAll(issues)
                            false
                        } else {
                            true
                        }
                    }
                    if (movementDtos.isNotEmpty()) {
                        val pushMovementsResult = remoteDataSource.pushCashMovements(url, key, movementDtos)
                        if (pushMovementsResult.isFailure) {
                            throw pushMovementsResult.exceptionOrNull() ?: Exception("Error al subir movimientos de caja")
                        }
                        queries.transaction {
                            for (dto in movementDtos) {
                                queries.updateCashMovementSyncState(sync_state = "SYNCED", id = dto.id)
                            }
                        }
                        totalPushed += movementDtos.size
                    }
                }
            }

            // E3) Ventas y Partidas de Ventas (ADMIN y POS_CLIENT pueden registrar y subir ventas)
            if (canPushSalesAndPayments) {
                val unsyncedSales = queries.selectUnsyncedSales().executeAsList()
                if (unsyncedSales.isNotEmpty()) {
                    val allSaleDtos = unsyncedSales.map { s ->
                        SaleDto(
                            id = s.id,
                            folio = s.folio,
                            total = s.total,
                            totalOriginal = s.total_original,
                            totalCosto = s.total_costo,
                            ganancia = s.ganancia,
                            pagoCon = s.pago_con,
                            cambio = s.cambio,
                            metodoPago = s.metodo_pago,
                            totalItems = s.total_items,
                            customerId = s.customer_id,
                            createdAt = s.created_at,
                            cashierId = s.cashier_id,
                            cashierName = s.cashier_name,
                            estado = s.estado,
                            esForanea = s.es_foranea == 1L,
                            shiftId = s.shift_id,
                            montoEfectivo = s.monto_efectivo,
                            montoTarjeta = s.monto_tarjeta,
                            montoTransferencia = s.monto_transferencia,
                            montoCredito = s.monto_credito,
                            updatedAt = s.updated_at
                        )
                    }
                    val folioBySaleId = allSaleDtos.associate { it.id to it.folio }
                    val rawItems = allSaleDtos.map { it.id }.chunked(500).flatMap { chunk ->
                        queries.selectItemsBySaleIds(chunk).executeAsList()
                    }
                    val allSaleItemDtos = rawItems.map { item ->
                        SaleItemDto(
                            id = item.id,
                            saleId = item.sale_id,
                            productId = if (item.product_id?.startsWith("UNREG-") == true) null else item.product_id,
                            productNombre = item.product_nombre,
                            cantidad = item.cantidad,
                            precioUnitario = item.precio_unitario,
                            costoUnitario = item.costo_unitario,
                            subtotal = item.subtotal,
                            ganancia = item.ganancia,
                            esMayoreo = item.es_mayoreo == 1L,
                            esDelivery = item.es_delivery == 1L,
                            esDescuento = item.es_descuento == 1L,
                            createdAt = item.created_at
                        )
                    }

                    // Validate both sales and their items BEFORE pushing so a single bad row never
                    // poisons the whole batch or leaves a parent sale without its items.
                    val invalidSaleIds = mutableSetOf<String>()
                    for (saleDto in allSaleDtos) {
                        val issues = SyncNumericBoundsValidator.validateSale(saleDto)
                        if (issues.isNotEmpty()) {
                            invalidSaleIds.add(saleDto.id)
                            numericValidationIssues.addAll(issues)
                        }
                    }
                    for (itemDto in allSaleItemDtos) {
                        val issues = SyncNumericBoundsValidator.validateSaleItem(
                            itemDto,
                            parentFolio = folioBySaleId[itemDto.saleId]
                        )
                        if (issues.isNotEmpty()) {
                            invalidSaleIds.add(itemDto.saleId)
                            numericValidationIssues.addAll(issues)
                        }
                    }

                    val validSaleDtos = allSaleDtos.filterNot { it.id in invalidSaleIds }
                    val validSaleItemDtos = allSaleItemDtos.filterNot { it.saleId in invalidSaleIds }

                    if (validSaleDtos.isNotEmpty()) {
                        val pushSaleResult = remoteDataSource.pushSales(url, key, validSaleDtos)
                        if (pushSaleResult.isFailure) {
                            throw pushSaleResult.exceptionOrNull() ?: Exception("Error al subir ventas")
                        }

                        if (validSaleItemDtos.isNotEmpty()) {
                            val pushItemsResult = remoteDataSource.pushSaleItems(url, key, validSaleItemDtos)
                            if (pushItemsResult.isFailure) {
                                throw pushItemsResult.exceptionOrNull() ?: Exception("Error al subir partidas de venta")
                            }
                        }

                        queries.transaction {
                            for (saleDto in validSaleDtos) {
                                queries.updateSaleSyncState(sync_state = "SYNCED", id = saleDto.id)
                            }
                        }
                        totalPushed += validSaleDtos.size
                    }
                }
            }

            // E4) Aguinaldos y Partidas de Aguinaldos (ADMIN y POS_CLIENT pueden sincronizar aguinaldos)
            if (canPushSalesAndPayments) {
                val unsyncedAguinaldos = queries.selectUnsyncedAguinaldos().executeAsList()
                if (unsyncedAguinaldos.isNotEmpty()) {
                    val aguinaldoDtos = unsyncedAguinaldos.map { a ->
                        AguinaldoDto(
                            id = a.id,
                            name = a.nombre,
                            laborCost = a.mano_obra,
                            isActive = a.activo == 1L,
                            createdAt = a.created_at,
                            updatedAt = a.updated_at
                        )
                    }.filter { dto ->
                        val issues = SyncNumericBoundsValidator.validateAguinaldo(dto)
                        if (issues.isNotEmpty()) {
                            numericValidationIssues.addAll(issues)
                            false
                        } else {
                            true
                        }
                    }
                    if (aguinaldoDtos.isNotEmpty()) {
                        val pushAguinaldosResult = remoteDataSource.pushAguinaldos(url, key, aguinaldoDtos)
                        if (pushAguinaldosResult.isFailure) {
                            throw pushAguinaldosResult.exceptionOrNull() ?: Exception("Error al subir aguinaldos")
                        }
                        queries.transaction {
                            for (dto in aguinaldoDtos) {
                                queries.updateAguinaldoSyncState(sync_state = "SYNCED", id = dto.id)
                            }
                        }
                        totalPushed += aguinaldoDtos.size
                    }
                }

                val unsyncedAguinaldoItems = queries.selectUnsyncedAguinaldoItems().executeAsList()
                if (unsyncedAguinaldoItems.isNotEmpty()) {
                    val aguinaldoItemDtos = unsyncedAguinaldoItems.map { item ->
                        AguinaldoItemDto(
                            id = item.id,
                            aguinaldoId = item.aguinaldo_id,
                            productId = item.product_id,
                            pieces = item.piezas,
                            priceTier = item.tipo_precio,
                            sortOrder = item.orden.toInt(),
                            isActive = item.activo == 1L,
                            createdAt = item.created_at,
                            updatedAt = item.updated_at
                        )
                    }.filter { dto ->
                        val issues = SyncNumericBoundsValidator.validateAguinaldoItem(dto)
                        if (issues.isNotEmpty()) {
                            numericValidationIssues.addAll(issues)
                            false
                        } else {
                            true
                        }
                    }
                    if (aguinaldoItemDtos.isNotEmpty()) {
                        val pushItemsResult = remoteDataSource.pushAguinaldoItems(url, key, aguinaldoItemDtos)
                        if (pushItemsResult.isFailure) {
                            throw pushItemsResult.exceptionOrNull() ?: Exception("Error al subir productos de aguinaldos")
                        }
                        queries.transaction {
                            for (dto in aguinaldoItemDtos) {
                                queries.updateAguinaldoItemSyncState(sync_state = "SYNCED", id = dto.id)
                            }
                        }
                        totalPushed += aguinaldoItemDtos.size
                    }
                }

                val unsyncedAguinaldoPictures = queries.selectUnsyncedAguinaldoPictures().executeAsList()
                if (unsyncedAguinaldoPictures.isNotEmpty()) {
                    val pendingUpdates = mutableListOf<com.dnavarro.poskmp.db.Aguinaldo_pictures>()
                    for (pic in unsyncedAguinaldoPictures) {
                        when (pic.sync_state) {
                            "PENDING_DELETE" -> {
                                val deleteObjectResult = remoteDataSource.deleteAguinaldoPictureObject(
                                    url = url,
                                    key = key,
                                    storagePath = pic.storage_path
                                )
                                if (deleteObjectResult.isFailure) {
                                    throw deleteObjectResult.exceptionOrNull()
                                        ?: Exception("Error al eliminar imagen de aguinaldo en Storage")
                                }
                                val tombstoneDto = AguinaldoPictureDto(
                                    id = pic.id,
                                    aguinaldoId = pic.aguinaldo_id,
                                    storagePath = pic.storage_path,
                                    mimeType = pic.mime_type,
                                    fileSizeBytes = pic.file_size_bytes,
                                    sortOrder = pic.orden.toInt(),
                                    isActive = false,
                                    createdAt = pic.created_at,
                                    updatedAt = pic.updated_at
                                )
                                val pushTombstoneResult = remoteDataSource.pushAguinaldoPictures(
                                    url = url,
                                    key = key,
                                    pictures = listOf(tombstoneDto)
                                )
                                if (pushTombstoneResult.isFailure) {
                                    throw pushTombstoneResult.exceptionOrNull()
                                        ?: Exception("Error al subir eliminación de imagen de aguinaldo")
                                }
                                queries.updateAguinaldoPictureSyncState(sync_state = "SYNCED", id = pic.id)
                                totalPushed++
                            }
                            "PENDING_INSERT" -> {
                                val bytes = pictureFileStore.readPicture(pic.storage_path, pic.local_file_path)
                                if (bytes == null) {
                                    println("WARN: Missing local file for aguinaldo_picture id=${pic.id}, storagePath=${pic.storage_path}; marking inactive and synced")
                                    queries.upsertSyncedAguinaldoPicture(
                                        id = pic.id,
                                        aguinaldo_id = pic.aguinaldo_id,
                                        storage_path = pic.storage_path,
                                        mime_type = pic.mime_type,
                                        file_size_bytes = pic.file_size_bytes,
                                        orden = pic.orden,
                                        activo = 0L,
                                        created_at = pic.created_at,
                                        updated_at = pic.updated_at,
                                        local_file_path = null
                                    )
                                } else {
                                    val uploadResult = remoteDataSource.uploadAguinaldoPictureObject(
                                        url = url,
                                        key = key,
                                        storagePath = pic.storage_path,
                                        bytes = bytes,
                                        mimeType = pic.mime_type
                                    )
                                    if (uploadResult.isFailure) {
                                        throw uploadResult.exceptionOrNull()
                                            ?: Exception("Error al subir imagen de aguinaldo a Storage")
                                    }
                                    val insertDto = AguinaldoPictureDto(
                                        id = pic.id,
                                        aguinaldoId = pic.aguinaldo_id,
                                        storagePath = pic.storage_path,
                                        mimeType = pic.mime_type,
                                        fileSizeBytes = pic.file_size_bytes,
                                        sortOrder = pic.orden.toInt(),
                                        isActive = pic.activo == 1L,
                                        createdAt = pic.created_at,
                                        updatedAt = pic.updated_at
                                    )
                                    val pushMetaResult = remoteDataSource.pushAguinaldoPictures(
                                        url = url,
                                        key = key,
                                        pictures = listOf(insertDto)
                                    )
                                    if (pushMetaResult.isFailure) {
                                        throw pushMetaResult.exceptionOrNull()
                                            ?: Exception("Error al subir metadatos de imagen de aguinaldo")
                                    }
                                    queries.updateAguinaldoPictureSyncState(sync_state = "SYNCED", id = pic.id)
                                    totalPushed++
                                }
                            }
                            else -> {
                                pendingUpdates.add(pic)
                            }
                        }
                    }

                    if (pendingUpdates.isNotEmpty()) {
                        val updateDtos = pendingUpdates.map { pic ->
                            AguinaldoPictureDto(
                                id = pic.id,
                                aguinaldoId = pic.aguinaldo_id,
                                storagePath = pic.storage_path,
                                mimeType = pic.mime_type,
                                fileSizeBytes = pic.file_size_bytes,
                                sortOrder = pic.orden.toInt(),
                                isActive = pic.activo == 1L,
                                createdAt = pic.created_at,
                                updatedAt = pic.updated_at
                            )
                        }
                        val pushUpdatesResult = remoteDataSource.pushAguinaldoPictures(url, key, updateDtos)
                        if (pushUpdatesResult.isFailure) {
                            throw pushUpdatesResult.exceptionOrNull()
                                ?: Exception("Error al actualizar imágenes de aguinaldo")
                        }
                        queries.transaction {
                            for ((id) in pendingUpdates) {
                                queries.updateAguinaldoPictureSyncState(sync_state = "SYNCED", id = id)
                            }
                        }
                        totalPushed += pendingUpdates.size
                    }
                }
            }

            // F) Ajustes de Negocio (Márgenes, Redondeo, Datos de Tienda, Políticas - Solo ADMIN)
            if (canPushCatalogAndSettings) {
                val localSettingsUpdatedAt = settingsRepository.businessSettingsUpdatedAtFlow.first()
                val lastSyncForPush = settingsRepository.lastSyncTimestampFlow.first()
                if (localSettingsUpdatedAt > lastSyncForPush) {
                    val receiptSettings = settingsRepository.receiptSettingsFlow.first()
                    val storeSettingsDto = StoreSettingsDto(
                        id = "default",
                        storeName = receiptSettings.storeName,
                        storeAddress = receiptSettings.storeAddress,
                        storePhone = receiptSettings.storePhone,
                        transferClabe = receiptSettings.transferClabe,
                        transferBeneficiary = receiptSettings.transferBeneficiary,
                        receiptFooter = receiptSettings.footerMessage,
                        defaultRetailMargin = settingsRepository.defaultRetailMarginFlow.first(),
                        defaultWholesaleMargin = settingsRepository.defaultWholesaleMarginFlow.first(),
                        defaultDeliveryMargin = settingsRepository.defaultDeliveryMarginFlow.first(),
                        roundRetailPrice = settingsRepository.roundRetailPriceFlow.first(),
                        roundWholesalePrice = settingsRepository.roundWholesalePriceFlow.first(),
                        roundDeliveryPrice = settingsRepository.roundDeliveryPriceFlow.first(),
                        roundTicketTotal = settingsRepository.roundTicketTotalFlow.first(),
                        disallowCardPaymentOnWholesale = settingsRepository.disallowCardPaymentOnWholesaleFlow.first(),
                        prioritizeDeliveryPrice = settingsRepository.prioritizeDeliveryPriceFlow.first(),
                        autoWholesaleByQuantity = settingsRepository.autoWholesaleByQuantityFlow.first(),
                        autoWholesaleQuantityThreshold = settingsRepository.autoWholesaleQuantityThresholdFlow.first(),
                        autoWholesaleByTicketTotal = settingsRepository.autoWholesaleByTicketTotalFlow.first(),
                        autoWholesaleTicketTotalThreshold = settingsRepository.autoWholesaleTicketTotalThresholdFlow.first(),
                        updatedAt = if (localSettingsUpdatedAt > 0L) localSettingsUpdatedAt else currentTimeMillis()
                    )
                    val settingsIssues = SyncNumericBoundsValidator.validateStoreSettings(storeSettingsDto)
                    if (settingsIssues.isNotEmpty()) {
                        numericValidationIssues.addAll(settingsIssues)
                    } else {
                        val pushSettingsResult = remoteDataSource.pushStoreSettings(url, key, storeSettingsDto)
                        if (pushSettingsResult.isFailure) {
                            throw pushSettingsResult.exceptionOrNull() ?: Exception("Error al subir ajustes de negocio")
                        }
                        totalPushed++
                    }
                }
            }

            // G) Eliminaciones Locales (Tombstones - Solo ADMIN puede eliminar remotamente)
            if (canPushCatalogAndSettings) {
                val pendingDeletes = queries.selectDeletedSyncRecords().executeAsList()
                if (pendingDeletes.isNotEmpty()) {
                    val deleteDtos = pendingDeletes.map { DeletedRecordDto(it.id, it.entity_type, it.deleted_at) }
                    for ((id, entityType) in pendingDeletes) {
                        when (entityType) {
                            "PRODUCT" -> remoteDataSource.deleteRemoteProduct(url, key, id)
                            "CUSTOMER" -> remoteDataSource.deleteRemoteCustomer(url, key, id)
                            "PAYMENT" -> remoteDataSource.deleteRemoteCustomerPayment(url, key, id)
                        }
                    }
                    val pushDeletesResult = remoteDataSource.pushDeletedRecords(url, key, deleteDtos)
                    if (pushDeletesResult.isFailure) {
                        throw pushDeletesResult.exceptionOrNull() ?: Exception("Error al registrar eliminaciones remotas")
                    }
                    queries.transaction {
                        for ((id) in pendingDeletes) {
                            queries.deleteDeletedSyncRecord(id)
                        }
                    }
                    totalPushed += pendingDeletes.size
                }
            }

            // ----------------------------------------------------
            // 2. FASE PULL (Descargar novedades remotas en orden topológico)
            // Customers -> Cashiers -> Products & Barcodes -> Shifts -> Cash Movements -> Sales -> Sale Items -> Customer Payments -> Deleted Records -> Store Settings
            // ----------------------------------------------------

            // 1) Clientes Remotos (Customers)
            val pulledCustomersResult = remoteDataSource.pullCustomers(url, key, lastSync)
            if (pulledCustomersResult.isFailure) {
                throw pulledCustomersResult.exceptionOrNull() ?: Exception("Error al descargar clientes")
            }
            val remoteCustomers = pulledCustomersResult.getOrDefault(emptyList())
            queries.transaction {
                for ((id, nombre, telefono, direccion, notas, limiteCredito, siempreMayoreo, activo, createdAt, updatedAt, tipoDescuento, porcentajeDescuento) in remoteCustomers) {
                    val local = queries.selectCustomerById(id).executeAsOneOrNull()
                    if (local == null || updatedAt >= local.updated_at) {
                        val effectiveType = when {
                            tipoDescuento != "NONE" -> tipoDescuento
                            siempreMayoreo -> "WHOLESALE"
                            else -> "NONE"
                        }
                        queries.upsertSyncedCustomer(
                            id = id,
                            nombre = nombre,
                            telefono = telefono,
                            direccion = direccion,
                            notas = notas,
                            limite_credito = limiteCredito,
                            siempre_mayoreo = if (effectiveType == "WHOLESALE") 1L else 0L,
                            activo = if (activo) 1L else 0L,
                            created_at = createdAt,
                            updated_at = updatedAt,
                            tipo_descuento = effectiveType,
                            porcentaje_descuento = porcentajeDescuento
                        )
                    }
                }
            }
            totalPulled += remoteCustomers.size

            // 2) Cajeros Remotos (Cashiers)
            val pulledCashiersResult = remoteDataSource.pullCashiers(url, key, lastSync)
            if (pulledCashiersResult.isFailure) {
                throw pulledCashiersResult.exceptionOrNull() ?: Exception("Error al descargar cajeros")
            }
            val remoteCashiers = pulledCashiersResult.getOrDefault(emptyList())
            queries.transaction {
                for ((id, nombre, pin, activo, createdAt, updatedAt, deviceId) in remoteCashiers) {
                    val local = queries.selectCashierById(id).executeAsOneOrNull()
                    if (local == null || updatedAt >= local.updated_at) {
                        queries.upsertSyncedCashier(
                            id = id,
                            nombre = nombre,
                            pin = pin,
                            activo = if (activo) 1L else 0L,
                            created_at = createdAt,
                            updated_at = updatedAt,
                            device_id = deviceId
                        )
                    }
                }
            }
            totalPulled += remoteCashiers.size

            // 3) Productos Remotos (Products & Barcodes)
            if (!productsAlreadyPulled) {
                val pulledProductsResult = remoteDataSource.pullProducts(url, key, lastSync)
                if (pulledProductsResult.isFailure) {
                    throw pulledProductsResult.exceptionOrNull() ?: Exception("Error al descargar productos")
                }
                val remoteProducts = pulledProductsResult.getOrDefault(emptyList())
                syncRemoteProducts(queries, remoteProducts)
                totalPulled += remoteProducts.size
            }

            // 3b) Aguinaldos Remotos
            val pulledAguinaldosResult = remoteDataSource.pullAguinaldos(url, key, lastSync)
            if (pulledAguinaldosResult.isFailure) {
                throw pulledAguinaldosResult.exceptionOrNull() ?: Exception("Error al descargar aguinaldos")
            }
            val remoteAguinaldos = pulledAguinaldosResult.getOrDefault(emptyList())
            if (remoteAguinaldos.isNotEmpty()) {
                queries.transaction {
                    for ((id, name, laborCost, isActive, createdAt, updatedAt) in remoteAguinaldos) {
                        val local = queries.selectAguinaldoById(id).executeAsOneOrNull()
                        val shouldUpsert = local == null || if (local.sync_state != "SYNCED") {
                            updatedAt > local.updated_at
                        } else {
                            forceFullSync || updatedAt >= local.updated_at
                        }
                        if (shouldUpsert) {
                            val effectiveCreatedAt = local?.created_at?.takeIf { it > 0L }
                                ?: createdAt.takeIf { it > 0L }
                                ?: updatedAt
                            queries.upsertSyncedAguinaldo(
                                id = id,
                                nombre = name,
                                mano_obra = laborCost,
                                activo = if (isActive) 1L else 0L,
                                created_at = effectiveCreatedAt,
                                updated_at = updatedAt
                            )
                        }
                    }
                }
            }
            totalPulled += remoteAguinaldos.size

            // 3c) Partidas de Aguinaldos Remotas (Aguinaldo Items)
            val pulledAguinaldoItemsResult = remoteDataSource.pullAguinaldoItems(url, key, lastSync)
            if (pulledAguinaldoItemsResult.isFailure) {
                throw pulledAguinaldoItemsResult.exceptionOrNull() ?: Exception("Error al descargar productos de aguinaldos")
            }
            val remoteAguinaldoItems = pulledAguinaldoItemsResult.getOrDefault(emptyList())
            if (remoteAguinaldoItems.isNotEmpty()) {
                val existingAguinaldoIds = queries.selectAllAguinaldoIds().executeAsList().toHashSet()
                queries.transaction {
                    for ((id, aguinaldoId, productId, pieces, priceTier, sortOrder, isActive, createdAt, updatedAt) in remoteAguinaldoItems) {
                        if (!existingAguinaldoIds.contains(aguinaldoId)) {
                            println("WARN: Deferring aguinaldo_item id=$id due to missing parent aguinaldo_id=$aguinaldoId")
                            earliestDeferredTimestamp = minOf(earliestDeferredTimestamp ?: Long.MAX_VALUE,
                                updatedAt
                            )
                            hasDeferredAguinaldoItems = true
                            continue
                        }
                        val local = queries.selectAguinaldoItemById(id).executeAsOneOrNull()
                        val shouldUpsert = local == null || if (local.sync_state != "SYNCED") {
                            updatedAt > local.updated_at
                        } else {
                            forceFullSync || updatedAt >= local.updated_at
                        }
                        if (shouldUpsert) {
                            val effectiveCreatedAt = local?.created_at?.takeIf { it > 0L }
                                ?: createdAt.takeIf { it > 0L }
                                ?: updatedAt
                            queries.upsertSyncedAguinaldoItem(
                                id = id,
                                aguinaldo_id = aguinaldoId,
                                product_id = productId,
                                piezas = pieces,
                                tipo_precio = priceTier,
                                orden = sortOrder.toLong(),
                                activo = if (isActive) 1L else 0L,
                                created_at = effectiveCreatedAt,
                                updated_at = updatedAt
                            )
                        }
                    }
                }
            }
            totalPulled += remoteAguinaldoItems.size

            // 3d) Imágenes de Aguinaldos Remotas (Aguinaldo Pictures)
            val pulledAguinaldoPicturesResult = remoteDataSource.pullAguinaldoPictures(url, key, lastSync)
            if (pulledAguinaldoPicturesResult.isFailure) {
                throw pulledAguinaldoPicturesResult.exceptionOrNull()
                    ?: Exception("Error al descargar imágenes de aguinaldos")
            }
            val remoteAguinaldoPictures = pulledAguinaldoPicturesResult.getOrDefault(emptyList())
            if (remoteAguinaldoPictures.isNotEmpty()) {
                val existingAguinaldoIds = queries.selectAllAguinaldoIds().executeAsList().toHashSet()
                val filesToDeleteAfterCommit = mutableListOf<Pair<String, String?>>()
                queries.transaction {
                    for ((id, aguinaldoId, storagePath, mimeType, fileSizeBytes, sortOrder, isActive, createdAt, updatedAt) in remoteAguinaldoPictures) {
                        if (!existingAguinaldoIds.contains(aguinaldoId)) {
                            println("WARN: Deferring aguinaldo_picture id=$id due to missing parent aguinaldo_id=$aguinaldoId")
                            earliestDeferredTimestamp = minOf(
                                earliestDeferredTimestamp ?: Long.MAX_VALUE,
                                updatedAt
                            )
                            hasDeferredAguinaldoPictures = true
                            continue
                        }
                        val local = queries.selectAguinaldoPictureById(id).executeAsOneOrNull()
                        val shouldUpsert = local == null || if (local.sync_state != "SYNCED") {
                            updatedAt > local.updated_at
                        } else {
                            forceFullSync || updatedAt >= local.updated_at
                        }
                        if (shouldUpsert) {
                            val effectiveCreatedAt = local?.created_at?.takeIf { it > 0L }
                                ?: createdAt.takeIf { it > 0L }
                                ?: updatedAt
                            if (!isActive) {
                                queries.upsertSyncedAguinaldoPicture(
                                    id = id,
                                    aguinaldo_id = aguinaldoId,
                                    storage_path = storagePath,
                                    mime_type = mimeType,
                                    file_size_bytes = fileSizeBytes,
                                    orden = sortOrder.toLong(),
                                    activo = 0L,
                                    created_at = effectiveCreatedAt,
                                    updated_at = updatedAt,
                                    local_file_path = null
                                )
                                filesToDeleteAfterCommit.add(storagePath to local?.local_file_path)
                            } else {
                                queries.upsertSyncedAguinaldoPicture(
                                    id = id,
                                    aguinaldo_id = aguinaldoId,
                                    storage_path = storagePath,
                                    mime_type = mimeType,
                                    file_size_bytes = fileSizeBytes,
                                    orden = sortOrder.toLong(),
                                    activo = 1L,
                                    created_at = effectiveCreatedAt,
                                    updated_at = updatedAt,
                                    local_file_path = local?.local_file_path
                                )
                            }
                        }
                    }
                }
                for ((storagePath, localPath) in filesToDeleteAfterCommit) {
                    try {
                        pictureFileStore.deletePicture(storagePath, localPath)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {}
                }
            }
            totalPulled += remoteAguinaldoPictures.size

            // 4) Turnos de Caja Remotos (Shifts)
            val pulledShiftsResult = remoteDataSource.pullShifts(url, key, lastSync)
            if (pulledShiftsResult.isFailure) {
                throw pulledShiftsResult.exceptionOrNull() ?: Exception("Error al descargar turnos de caja")
            }
            val remoteShifts = pulledShiftsResult.getOrDefault(emptyList())
            if (remoteShifts.isNotEmpty()) {
                val existingCashierIds = queries.selectAllCashierIds().executeAsList().toHashSet()
                queries.transaction {
                    for ((id, cashierId, cashierName, startTime, endTime, initialCash, finalCashExpected, finalCashCounted, difference, notes, isClosed, updatedAt) in remoteShifts) {
                        val remoteUpdatedAt = if (updatedAt > 0L) updatedAt else (endTime
                            ?: startTime)
                        if (!existingCashierIds.contains(cashierId)) {
                            println("WARN: Deferring shift id=$id due to missing cashier_id=$cashierId")
                            earliestDeferredTimestamp = minOf(earliestDeferredTimestamp ?: Long.MAX_VALUE, remoteUpdatedAt)
                            continue
                        }
                        val local = queries.selectShiftById(id).executeAsOneOrNull()
                        val shouldUpsert = if (local == null) {
                            true
                        } else {
                            val isLocalClosed = local.is_closed == 1L || local.sync_state == "PENDING_UPDATE"
                            val isRemoteUnclosed = !isClosed
                            if (isLocalClosed && isRemoteUnclosed) {
                                remoteUpdatedAt > local.updated_at
                            } else if (local.sync_state != "SYNCED") {
                                remoteUpdatedAt > local.updated_at
                            } else {
                                forceFullSync || remoteUpdatedAt >= local.updated_at
                            }
                        }
                        if (shouldUpsert) {
                            queries.upsertSyncedShift(
                                id = id,
                                cashier_id = cashierId,
                                cashier_name = cashierName,
                                start_time = startTime,
                                end_time = endTime,
                                initial_cash = initialCash,
                                final_cash_expected = finalCashExpected,
                                final_cash_counted = finalCashCounted,
                                difference = difference,
                                notes = notes,
                                is_closed = if (isClosed) 1L else 0L,
                                updated_at = remoteUpdatedAt
                            )
                        }
                    }
                }
            }
            totalPulled += remoteShifts.size

            // 5) Movimientos de Caja Remotos (Cash Movements)
            val pulledMovementsResult = remoteDataSource.pullCashMovements(url, key, lastSync)
            if (pulledMovementsResult.isFailure) {
                throw pulledMovementsResult.exceptionOrNull() ?: Exception("Error al descargar movimientos de caja")
            }
            val remoteMovements = pulledMovementsResult.getOrDefault(emptyList())
            if (remoteMovements.isNotEmpty()) {
                val existingShiftIds = queries.selectAllShiftIds().executeAsList().toHashSet()
                val existingCashierIds = queries.selectAllCashierIds().executeAsList().toHashSet()
                queries.transaction {
                    for ((id, shiftId, cashierId, tipo, monto, motivo, createdAt) in remoteMovements) {
                        if (existingShiftIds.contains(shiftId) && existingCashierIds.contains(cashierId)) {
                            queries.upsertSyncedCashMovement(
                                id = id,
                                shift_id = shiftId,
                                cashier_id = cashierId,
                                tipo = tipo,
                                monto = monto,
                                motivo = motivo,
                                created_at = createdAt
                            )
                        } else {
                            println("WARN: Deferring cash_movement id=$id due to missing shift_id=$shiftId or cashier_id=$cashierId")
                            earliestDeferredTimestamp = minOf(earliestDeferredTimestamp ?: Long.MAX_VALUE, createdAt)
                        }
                    }
                }
            }
            totalPulled += remoteMovements.size

            // 6) Ventas Remotas (Sales)
            val pulledSalesResult = remoteDataSource.pullSales(url, key, lastSync)
            if (pulledSalesResult.isFailure) {
                throw pulledSalesResult.exceptionOrNull() ?: Exception("Error al descargar ventas")
            }
            val remoteSales = pulledSalesResult.getOrDefault(emptyList())
            var salesPulledCount = 0
            if (remoteSales.isNotEmpty()) {
                val existingCustomerIds = queries.selectAllCustomerIds().executeAsList().toHashSet()
                val existingShiftIds = queries.selectAllShiftIds().executeAsList().toHashSet()
                queries.transaction {
                    for ((id, folio, total, totalOriginal, totalCosto, ganancia, pagoCon, cambio, metodoPago, totalItems, customerId, createdAt, cashierId, cashierName, estado, esForanea, shiftId, montoEfectivo, montoTarjeta, montoTransferencia, montoCredito, updatedAt) in remoteSales) {
                        val localSale = queries.selectSaleById(id).executeAsOneOrNull()
                        val remoteUpdatedAt = if (updatedAt > 0L) updatedAt else createdAt
                        val shouldUpsert = localSale == null || if (localSale.sync_state == "PENDING_UPDATE" || localSale.sync_state == "PENDING_INSERT") {
                            !(localSale.estado == "CANCELADA" && estado != "CANCELADA") && remoteUpdatedAt > localSale.updated_at
                        } else {
                            forceFullSync || remoteUpdatedAt >= localSale.updated_at || localSale.estado != estado
                        }

                        if (shouldUpsert) {
                            val validCustomerId = if (customerId != null && existingCustomerIds.contains(
                                    customerId
                                )) {
                                customerId
                            } else {
                                null
                            }
                            val validShiftId = if (shiftId != null && existingShiftIds.contains(
                                    shiftId
                                )) {
                                shiftId
                            } else {
                                null
                            }
                            queries.upsertSyncedSale(
                                id = id,
                                folio = folio,
                                total = total,
                                total_original = totalOriginal,
                                total_costo = totalCosto,
                                ganancia = ganancia,
                                pago_con = pagoCon,
                                cambio = cambio,
                                metodo_pago = metodoPago,
                                total_items = totalItems,
                                customer_id = validCustomerId,
                                created_at = createdAt,
                                shift_id = validShiftId,
                                cashier_id = cashierId ?: localSale?.cashier_id,
                                cashier_name = cashierName,
                                estado = estado,
                                es_foranea = if (esForanea) 1L else 0L,
                                monto_efectivo = montoEfectivo,
                                monto_tarjeta = montoTarjeta,
                                monto_transferencia = montoTransferencia,
                                monto_credito = montoCredito,
                                updated_at = remoteUpdatedAt
                            )
                            salesPulledCount++
                        }
                    }
                }
            }
            totalPulled += salesPulledCount

            // 7) Partidas de Venta Remotas (Sale Items)
            val pulledItemsResult = remoteDataSource.pullSaleItems(url, key, lastSync)
            if (pulledItemsResult.isFailure) {
                throw pulledItemsResult.exceptionOrNull() ?: Exception("Error al descargar partidas de venta")
            }
            val remoteItems = pulledItemsResult.getOrDefault(emptyList())
            if (remoteItems.isNotEmpty()) {
                val existingSaleIds = queries.selectAllSaleIds().executeAsList().toHashSet()
                queries.transaction {
                    for ((id, saleId, productId, productNombre, cantidad, precioUnitario, costoUnitario, subtotal, ganancia, esMayoreo, esDelivery, esDescuento, createdAt) in remoteItems) {
                        if (existingSaleIds.contains(saleId)) {
                            queries.upsertSyncedSaleItem(
                                id = id,
                                sale_id = saleId,
                                product_id = productId,
                                product_nombre = productNombre,
                                cantidad = cantidad,
                                precio_unitario = precioUnitario,
                                costo_unitario = costoUnitario,
                                subtotal = subtotal,
                                ganancia = ganancia,
                                es_mayoreo = if (esMayoreo) 1L else 0L,
                                es_delivery = if (esDelivery) 1L else 0L,
                                es_descuento = if (esDescuento) 1L else 0L,
                                created_at = createdAt
                            )
                        } else {
                            println("WARN: Deferring sale_item id=$id due to missing parent sale_id=$saleId")
                            earliestDeferredTimestamp = minOf(earliestDeferredTimestamp ?: Long.MAX_VALUE, createdAt)
                        }
                    }
                }
            }
            totalPulled += remoteItems.size

            // 8) Abonos Remotos (Customer Payments)
            val pulledPaymentsResult = remoteDataSource.pullCustomerPayments(url, key, lastSync)
            if (pulledPaymentsResult.isFailure) {
                throw pulledPaymentsResult.exceptionOrNull() ?: Exception("Error al descargar abonos")
            }
            val remotePayments = pulledPaymentsResult.getOrDefault(emptyList())
            if (remotePayments.isNotEmpty()) {
                val existingCustomerIds = queries.selectAllCustomerIds().executeAsList().toHashSet()
                queries.transaction {
                    for ((id, customerId, monto, metodoPago, notas, createdAt) in remotePayments) {
                        if (existingCustomerIds.contains(customerId)) {
                            queries.upsertSyncedCustomerPayment(
                                id = id,
                                customer_id = customerId,
                                monto = monto,
                                metodo_pago = metodoPago,
                                notas = notas,
                                created_at = createdAt
                            )
                        } else {
                            println("WARN: Deferring customer_payment id=$id due to missing customer_id=$customerId")
                            earliestDeferredTimestamp = minOf(earliestDeferredTimestamp ?: Long.MAX_VALUE, createdAt)
                        }
                    }
                }
            }
            totalPulled += remotePayments.size

            // 9) Eliminaciones Remotas (Tombstones)
            val pulledDeletesResult = remoteDataSource.pullDeletedRecords(url, key, lastSync)
            if (pulledDeletesResult.isFailure) {
                throw pulledDeletesResult.exceptionOrNull() ?: Exception("Error al descargar eliminaciones remotas")
            }
            val remoteDeletes = pulledDeletesResult.getOrDefault(emptyList())
            if (remoteDeletes.isNotEmpty()) {
                queries.transaction {
                    for ((id, entityType) in remoteDeletes) {
                        when (entityType) {
                            "PRODUCT" -> {
                                try {
                                    queries.deleteBarcodesByProductId(id)
                                } catch (_: Exception) {}
                                queries.deleteProductHard(id)
                            }
                            "CUSTOMER" -> queries.deleteCustomerHard(id)
                            "PAYMENT" -> queries.deleteCustomerPayment(id)
                            "CASHIER" -> {
                                queries.deactivateCashier(updated_at = currentTimeMillis(), id = id)
                                queries.updateCashierSyncState(sync_state = "SYNCED", id = id)
                            }
                        }
                    }
                }
                totalPulled += remoteDeletes.size
            }

            // 10) Ajustes de Negocio Remotos (Store Settings)
            val pulledSettingsResult = remoteDataSource.pullStoreSettings(url, key)
            if (pulledSettingsResult.isFailure) {
                throw pulledSettingsResult.exceptionOrNull() ?: Exception("Error al descargar ajustes de negocio")
            }
            val remoteSettings = pulledSettingsResult.getOrNull()
            if (remoteSettings != null) {
                val localSettingsUpdatedAt = settingsRepository.businessSettingsUpdatedAtFlow.first()
                if (remoteSettings.updatedAt > localSettingsUpdatedAt) {
                    settingsRepository.setBusinessSettings(
                        defaultRetailMargin = remoteSettings.defaultRetailMargin,
                        defaultWholesaleMargin = remoteSettings.defaultWholesaleMargin,
                        defaultDeliveryMargin = remoteSettings.defaultDeliveryMargin,
                        roundRetailPrice = remoteSettings.roundRetailPrice,
                        roundWholesalePrice = remoteSettings.roundWholesalePrice,
                        roundDeliveryPrice = remoteSettings.roundDeliveryPrice,
                        roundTicketTotal = remoteSettings.roundTicketTotal,
                        disallowCardPaymentOnWholesale = remoteSettings.disallowCardPaymentOnWholesale,
                        prioritizeDeliveryPrice = remoteSettings.prioritizeDeliveryPrice,
                        autoWholesaleByQuantity = remoteSettings.autoWholesaleByQuantity,
                        autoWholesaleQuantityThreshold = remoteSettings.autoWholesaleQuantityThreshold,
                        autoWholesaleByTicketTotal = remoteSettings.autoWholesaleByTicketTotal,
                        autoWholesaleTicketTotalThreshold = remoteSettings.autoWholesaleTicketTotalThreshold,
                        storeName = remoteSettings.storeName,
                        storeAddress = remoteSettings.storeAddress,
                        storePhone = remoteSettings.storePhone,
                        transferClabe = remoteSettings.transferClabe,
                        transferBeneficiary = remoteSettings.transferBeneficiary,
                        receiptFooter = remoteSettings.receiptFooter,
                        updatedAt = remoteSettings.updatedAt
                    )
                    totalPulled++
                }
            }

            // Watermark progression:
            // Advance watermark to syncStartTime (captured before network calls)
            // but do not advance past any deferred record's timestamp.
            // If aguinaldo_items were deferred, keep lastSync unchanged so a parent
            // aguinaldo with an earlier updated_at than the child is still pulled next sync.
            val targetWatermark = if (hasDeferredAguinaldoItems || hasDeferredAguinaldoPictures) {
                lastSync
            } else if (earliestDeferredTimestamp != null) {
                minOf(syncStartTime, earliestDeferredTimestamp - 1L).coerceAtLeast(lastSync)
            } else {
                syncStartTime
            }
            settingsRepository.setLastSyncTimestamp(targetWatermark)

            if (numericValidationIssues.isNotEmpty()) {
                val summary = SyncNumericBoundsValidator.formatIssuesSummary(numericValidationIssues)
                _lastError.value = summary
                _syncState.value = SyncStateEnum.ERROR
                Result.failure(IllegalArgumentException(summary))
            } else {
                _syncState.value = SyncStateEnum.SUCCESS
                val report = SyncReport(
                    success = true,
                    message = "Sincronización exitosa",
                    itemsPushed = totalPushed,
                    itemsPulled = totalPulled
                )
                Result.success(report)
            }
        } catch (e: CancellationException) {
            if (_syncState.value == SyncStateEnum.SYNCING) {
                _syncState.value = SyncStateEnum.IDLE
            }
            throw e
        } catch (e: Exception) {
            val msg = e.message ?: "Error desconocido durante la sincronización"
            _lastError.value = msg
            _syncState.value = SyncStateEnum.ERROR
            Result.failure(e)
        } finally {
            if (_syncState.value == SyncStateEnum.SYNCING) {
                _syncState.value = SyncStateEnum.IDLE
            }
        }
        }
    }

    override suspend fun getRemoteAuditLogs(limit: Int): Result<List<RemoteAuditLogDto>> = withContext(Dispatchers.IO) {
        val url = settingsRepository.supabaseUrlFlow.first()
        val key = settingsRepository.supabaseKeyFlow.first()
        remoteDataSource.fetchRemoteAuditLogs(url, key, limit)
    }

    private class LocalSyncCatalog(
        val productsById: MutableMap<String, Products>,
        val productsByName: MutableMap<String, Products>,
        val barcodeToProductIds: MutableMap<String, MutableSet<String>>
    )

    private fun resolveLocalProductConflicts(
        queries: AppDatabaseQueries,
        remoteProduct: ProductDto,
        catalog: LocalSyncCatalog,
        remoteProductNames: Map<String, String>
    ) {
        val remoteBarcodes = parseBarcodes(remoteProduct.codigos)
        val remoteNameKey = remoteProduct.nombre.trim().lowercase()

        // 1. Resolver colisión de nombre con otro producto local (en memoria O(1))
        val existingWithSameName = catalog.productsByName[remoteNameKey]
        if (existingWithSameName != null && existingWithSameName.id != remoteProduct.id) {
            val newName = disambiguateProductName(existingWithSameName.nombre) { candidate ->
                val candidateKey = candidate.trim().lowercase()
                val localConflict = catalog.productsByName[candidateKey]?.let { it.id != existingWithSameName.id } ?: false
                val remoteConflict = remoteProductNames[candidateKey]?.let { it != existingWithSameName.id } ?: false
                localConflict || remoteConflict
            }

            // Limpiar códigos de barras si también colisionan con el producto remoto
            val existingCodes = parseBarcodes(existingWithSameName.codigos)
            val keptCodes = if (remoteBarcodes.isNotEmpty()) {
                existingCodes.filterNot { ec -> remoteBarcodes.matchesBarcode(ec) }
            } else {
                existingCodes
            }
            val newCodigos = keptCodes.encodeToJsonBarcodes()
            val newSyncState = if (existingWithSameName.sync_state == "PENDING_INSERT") "PENDING_INSERT" else "PENDING_UPDATE"
            val now = currentTimeMillis()

            queries.updateProduct(
                id = existingWithSameName.id,
                codigos = newCodigos,
                nombre = newName,
                precio = existingWithSameName.precio,
                costo = existingWithSameName.costo,
                categoria = existingWithSameName.categoria,
                activo = existingWithSameName.activo,
                por_peso = existingWithSameName.por_peso,
                precio_mayoreo = existingWithSameName.precio_mayoreo,
                es_favorito = existingWithSameName.es_favorito,
                piezas = existingWithSameName.piezas,
                precio_delivery = existingWithSameName.precio_delivery,
                created_at = existingWithSameName.created_at,
                updated_at = now,
                sync_state = newSyncState
            )
            syncBarcodesForProduct(queries, existingWithSameName.id, newCodigos)

            // Actualizar catálogo en memoria
            catalog.productsByName.remove(remoteNameKey)
            val updatedLocal = existingWithSameName.copy(
                nombre = newName,
                codigos = newCodigos,
                updated_at = now,
                sync_state = newSyncState
            )
            catalog.productsById[existingWithSameName.id] = updatedLocal
            catalog.productsByName[newName.trim().lowercase()] = updatedLocal

            if (keptCodes.size != existingCodes.size) {
                val removedCodes = existingCodes.filter { ec -> remoteBarcodes.matchesBarcode(ec) }
                for (rc in removedCodes) {
                    val t = rc.trim().lowercase()
                    catalog.barcodeToProductIds[t]?.remove(existingWithSameName.id)
                    catalog.barcodeToProductIds[normalizeBarcode(t)]?.remove(existingWithSameName.id)
                }
            }
        }

        // 2. Resolver colisión de código de barras para cualquier otro producto local (en memoria O(1))
        if (remoteBarcodes.isNotEmpty()) {
            val candidateProductIds = mutableSetOf<String>()
            for (rb in remoteBarcodes) {
                val t = rb.trim().lowercase()
                if (t.isNotEmpty()) {
                    catalog.barcodeToProductIds[t]?.let { candidateProductIds.addAll(it) }
                    val norm = normalizeBarcode(t)
                    if (norm.isNotEmpty()) {
                        catalog.barcodeToProductIds[norm]?.let { candidateProductIds.addAll(it) }
                    }
                }
            }

            for (candidateId in candidateProductIds) {
                if (candidateId == remoteProduct.id || (existingWithSameName != null && candidateId == existingWithSameName.id)) continue
                val localProd = catalog.productsById[candidateId] ?: continue
                val localCodes = parseBarcodes(localProd.codigos)
                if (localCodes.isEmpty()) continue

                val colliding = localCodes.filter { lc -> remoteBarcodes.matchesBarcode(lc) }
                if (colliding.isNotEmpty()) {
                    val keptCodes = localCodes.filterNot { lc -> remoteBarcodes.matchesBarcode(lc) }
                    val newSyncState = if (localProd.sync_state == "PENDING_INSERT") "PENDING_INSERT" else "PENDING_UPDATE"
                    val now = currentTimeMillis()
                    val newCodigos = keptCodes.encodeToJsonBarcodes()

                    queries.updateProduct(
                        id = localProd.id,
                        codigos = newCodigos,
                        nombre = localProd.nombre,
                        precio = localProd.precio,
                        costo = localProd.costo,
                        categoria = localProd.categoria,
                        activo = localProd.activo,
                        por_peso = localProd.por_peso,
                        precio_mayoreo = localProd.precio_mayoreo,
                        es_favorito = localProd.es_favorito,
                        piezas = localProd.piezas,
                        precio_delivery = localProd.precio_delivery,
                        created_at = localProd.created_at,
                        updated_at = now,
                        sync_state = newSyncState
                    )
                    syncBarcodesForProduct(queries, localProd.id, newCodigos)

                    val updatedProd = localProd.copy(
                        codigos = newCodigos,
                        updated_at = now,
                        sync_state = newSyncState
                    )
                    catalog.productsById[candidateId] = updatedProd
                    for (c in colliding) {
                        val t = c.trim().lowercase()
                        catalog.barcodeToProductIds[t]?.remove(candidateId)
                        catalog.barcodeToProductIds[normalizeBarcode(t)]?.remove(candidateId)
                    }
                }
            }
        }
    }

    private fun syncRemoteProducts(
        queries: AppDatabaseQueries,
        remoteProducts: List<ProductDto>
    ) {
        if (remoteProducts.isEmpty()) return

        // Cargar todo el catálogo local en memoria una sola vez para resolver conflictos en O(1)
        val allLocal = queries.selectAllProducts().executeAsList()
        val productsById = allLocal.associateBy { it.id }.toMutableMap()
        val productsByName = HashMap<String, Products>()
        for (p in allLocal) {
            productsByName[p.nombre.trim().lowercase()] = p
        }
        val barcodeToProductIds = HashMap<String, MutableSet<String>>()
        for ((id, codigos) in allLocal) {
            val codes = parseBarcodes(codigos)
            for (code in codes) {
                val t = code.trim().lowercase()
                if (t.isNotEmpty()) {
                    barcodeToProductIds.getOrPut(t) { mutableSetOf() }.add(id)
                    val norm = normalizeBarcode(t)
                    if (norm.isNotEmpty()) {
                        barcodeToProductIds.getOrPut(norm) { mutableSetOf() }.add(id)
                    }
                }
            }
        }
        val catalog = LocalSyncCatalog(productsById, productsByName, barcodeToProductIds)
        val remoteProductNames = remoteProducts.associate { it.nombre.trim().lowercase() to it.id }

        queries.transaction {
            for (remote in remoteProducts) {
                val local = catalog.productsById[remote.id]
                if (local != null && local.sync_state != "SYNCED") {
                    // Catalog Pre-pull Protection:
                    // If a local product exists with sync_state != "SYNCED" (PENDING_INSERT or PENDING_UPDATE),
                    // do NOT overwrite it with remote data. Preserve local unpushed catalog changes so they can be pushed.
                    continue
                }

                resolveLocalProductConflicts(queries, remote, catalog, remoteProductNames)

                if ((local == null) || (remote.updatedAt >= local.updated_at)) {
                    val effectiveCreatedAt = local?.created_at?.takeIf { it > 0L } ?: (if (remote.createdAt > 0L) remote.createdAt else remote.updatedAt)
                    queries.upsertSyncedProduct(
                        id = remote.id,
                        codigos = remote.codigos,
                        nombre = remote.nombre,
                        precio = remote.precio,
                        costo = remote.costo,
                        categoria = remote.categoria ?: "Sin categoría",
                        activo = if (remote.activo) 1L else 0L,
                        por_peso = if (remote.porPeso) 1L else 0L,
                        precio_mayoreo = remote.precioMayoreo,
                        precio_delivery = remote.precioDelivery,
                        es_favorito = if (remote.esFavorito) 1L else 0L,
                        piezas = remote.piezas,
                        created_at = effectiveCreatedAt,
                        updated_at = remote.updatedAt
                    )
                    syncBarcodesForProduct(queries, remote.id, remote.codigos)

                    // Actualizar el catálogo en memoria para iteraciones posteriores
                    val syncedProduct = Products(
                        id = remote.id,
                        codigos = remote.codigos,
                        nombre = remote.nombre,
                        precio = remote.precio,
                        costo = remote.costo,
                        categoria = remote.categoria ?: "Sin categoría",
                        activo = if (remote.activo) 1L else 0L,
                        por_peso = if (remote.porPeso) 1L else 0L,
                        precio_mayoreo = remote.precioMayoreo,
                        precio_delivery = remote.precioDelivery,
                        es_favorito = if (remote.esFavorito) 1L else 0L,
                        piezas = remote.piezas,
                        created_at = effectiveCreatedAt,
                        updated_at = remote.updatedAt,
                        sync_state = "SYNCED"
                    )
                    catalog.productsById[remote.id] = syncedProduct
                    catalog.productsByName[remote.nombre.trim().lowercase()] = syncedProduct
                    val remoteCodes = parseBarcodes(remote.codigos)
                    for (code in remoteCodes) {
                        val t = code.trim().lowercase()
                        if (t.isNotEmpty()) {
                            catalog.barcodeToProductIds.getOrPut(t) { mutableSetOf() }.add(remote.id)
                            val norm = normalizeBarcode(t)
                            if (norm.isNotEmpty()) {
                                catalog.barcodeToProductIds.getOrPut(norm) { mutableSetOf() }.add(remote.id)
                            }
                        }
                    }
                }
            }
        }
    }

    private fun syncBarcodesForProduct(queries: AppDatabaseQueries, productId: String, codigosJson: String) {
        try {
            val trimmedCodes = parseBarcodes(codigosJson)
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinct()

            queries.deleteBarcodesByProductId(productId)
            for (code in trimmedCodes) {
                queries.insertProductBarcode(
                    barcode = code,
                    product_id = productId
                )
                val norm = normalizeBarcode(code)
                if (norm.isNotEmpty() && norm != code) {
                    queries.insertProductBarcode(
                        barcode = norm,
                        product_id = productId
                    )
                }
            }
        } catch (_: Exception) {}
    }
}
