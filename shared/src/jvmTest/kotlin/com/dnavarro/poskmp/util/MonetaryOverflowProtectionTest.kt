package com.dnavarro.poskmp.util

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.dnavarro.poskmp.data.SaleRepository
import com.dnavarro.poskmp.data.ShiftRepositoryImpl
import com.dnavarro.poskmp.data.source.local.SqlDelightShiftDataSource
import com.dnavarro.poskmp.data.source.remote.dto.SaleItemDto
import com.dnavarro.poskmp.data.sync.FakeSupabaseRemoteDataSource
import com.dnavarro.poskmp.data.sync.SyncNumericBoundsValidator
import com.dnavarro.poskmp.data.sync.SyncRepositoryImpl
import com.dnavarro.poskmp.data.sync.SyncStateEnum
import com.dnavarro.poskmp.data.sync.TestSettingsRepository
import com.dnavarro.poskmp.db.AppDatabase
import com.dnavarro.poskmp.db.DatabaseMigrator
import com.dnavarro.poskmp.db.Products
import com.dnavarro.poskmp.domain.model.DeviceRole
import com.dnavarro.poskmp.domain.model.Sale
import com.dnavarro.poskmp.domain.model.SaleItem
import com.dnavarro.poskmp.domain.usecase.CloseShiftUseCase
import com.dnavarro.poskmp.domain.usecase.RecordSaleUseCase
import com.dnavarro.poskmp.ui.CartItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class MonetaryOverflowProtectionTest {

    private lateinit var driver: JdbcSqliteDriver
    private lateinit var database: AppDatabase
    private lateinit var settingsRepository: TestSettingsRepository
    private lateinit var shiftRepository: ShiftRepositoryImpl
    private lateinit var closeShiftUseCase: CloseShiftUseCase

    private class RecordingSaleRepository : SaleRepository {
        var recordedSale: Sale? = null
        var recordedItems: List<SaleItem> = emptyList()
        var nextFolioRequested = false

        override suspend fun getNextFolio(): Long {
            nextFolioRequested = true
            return 1L
        }

        override suspend fun recordSale(sale: Sale, items: List<SaleItem>): Long {
            recordedSale = sale
            recordedItems = items
            return sale.folio
        }

        override suspend fun getSalesSummaryBetween(
            startTime: Long,
            endTime: Long,
            shiftId: String?
        ): com.dnavarro.poskmp.domain.model.SalesSummary =
            com.dnavarro.poskmp.domain.model.SalesSummary(0.0, 0.0, 0.0, 0.0, 0.0, 0L, 0.0)

        override suspend fun getDeliveryComparisonBetween(
            startTime: Long,
            endTime: Long,
            shiftId: String?
        ): com.dnavarro.poskmp.domain.model.DeliveryComparisonMetric =
            com.dnavarro.poskmp.domain.model.DeliveryComparisonMetric()

        override suspend fun getSoldProductsBetween(
            startTime: Long,
            endTime: Long,
            shiftId: String?
        ): List<com.dnavarro.poskmp.domain.model.ProductSalesMetric> = emptyList()

        override suspend fun getTopSellingProductsBetween(
            startTime: Long,
            endTime: Long,
            limit: Long,
            shiftId: String?
        ): List<com.dnavarro.poskmp.domain.model.ProductSalesMetric> = emptyList()

        override suspend fun getLeastSellingProductsBetween(
            startTime: Long,
            endTime: Long,
            limit: Long,
            shiftId: String?
        ): List<com.dnavarro.poskmp.domain.model.ProductSalesMetric> = emptyList()

        override suspend fun getRecentSales(limit: Long, offset: Long): List<Sale> = emptyList()

        override suspend fun getSalesBetween(
            startTime: Long,
            endTime: Long,
            limit: Long,
            offset: Long,
            shiftId: String?
        ): List<Sale> = emptyList()

        override suspend fun getPaymentMethodSalesBetween(
            startTime: Long,
            endTime: Long,
            shiftId: String?
        ): List<com.dnavarro.poskmp.domain.model.PaymentMethodMetric> = emptyList()

        override suspend fun getCategorySalesBetween(
            startTime: Long,
            endTime: Long,
            shiftId: String?
        ): List<com.dnavarro.poskmp.domain.model.CategorySalesMetric> = emptyList()

        override suspend fun getDailySalesBetween(
            startTime: Long,
            endTime: Long,
            shiftId: String?
        ): List<com.dnavarro.poskmp.domain.model.DailySalesMetric> = emptyList()

        override suspend fun getSaleById(id: String): Sale? = recordedSale
        override suspend fun getItemsBySaleId(saleId: String): List<SaleItem> = recordedItems
        override suspend fun getTotalSalesCount(): Long = if (recordedSale != null) 1L else 0L
        override suspend fun cancelSale(saleId: String) {}
        override fun getLastSale(): Flow<Sale?> = flowOf(recordedSale)
    }

    @BeforeTest
    fun setUp() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        AppDatabase.Schema.create(driver)
        DatabaseMigrator.migrate(driver)
        database = AppDatabase(driver)
        settingsRepository = TestSettingsRepository(
            initialSupabaseUrl = "https://test.supabase.co",
            initialSupabaseKey = "test-anon-key",
            initialLastSyncTimestamp = 0L,
            initialAutoSyncEnabled = true,
            initialDeviceRole = DeviceRole.ADMIN
        )
        shiftRepository = ShiftRepositoryImpl(
            localDataSource = SqlDelightShiftDataSource(database),
            settingsRepository = settingsRepository
        )
        closeShiftUseCase = CloseShiftUseCase(shiftRepository)
    }

    @AfterTest
    fun tearDown() {
        driver.close()
    }

    private fun sampleProduct(price: Double = 25.0): Products = Products(
        id = "prod-1",
        codigos = "[\"832207000011\"]",
        nombre = "Refresco 600ml",
        precio = price,
        costo = 15.0,
        categoria = "Bebidas",
        activo = 1L,
        por_peso = 0L,
        precio_mayoreo = 0.0,
        es_favorito = 0L,
        piezas = 1.0,
        precio_delivery = 0.0,
        created_at = 100L,
        updated_at = 100L,
        sync_state = "SYNCED"
    )

    @Test
    fun monetaryInputRegex_rejectsBarcodeBurstsAndMalformedDecimals() {
        assertTrue(MonetaryBounds.isValidMonetaryInput(""))
        assertTrue(MonetaryBounds.isValidMonetaryInput("0"))
        assertTrue(MonetaryBounds.isValidMonetaryInput("500"))
        assertTrue(MonetaryBounds.isValidMonetaryInput("9999999"))
        assertTrue(MonetaryBounds.isValidMonetaryInput("9999999.99"))
        assertTrue(MonetaryBounds.isValidMonetaryInput("12.5"))
        assertTrue(MonetaryBounds.isValidMonetaryInput(".50"))

        assertFalse(MonetaryBounds.isValidMonetaryInput("832207000011"))
        assertFalse(MonetaryBounds.isValidMonetaryInput("10000000"))
        assertFalse(MonetaryBounds.isValidMonetaryInput("100.123"))
        assertFalse(MonetaryBounds.isValidMonetaryInput("12..34"))
        assertFalse(MonetaryBounds.isValidMonetaryInput("12.3.4"))
        assertFalse(MonetaryBounds.isValidMonetaryInput("-10"))
    }

    @Test
    fun suspiciousPaymentGuard_allowsNormalBillsAndFlagsHugeOverpayments() {
        // Normal MXN bills for small sales must NOT trigger confirmation
        assertFalse(MonetaryBounds.isSuspiciouslyHighPayment(pagoCon = 500.0, total = 15.0))
        assertFalse(MonetaryBounds.isSuspiciouslyHighPayment(pagoCon = 1000.0, total = 20.0))
        assertFalse(MonetaryBounds.isSuspiciouslyHighPayment(pagoCon = 5000.0, total = 3000.0))

        // Unreasonably large payments trigger confirmation
        assertTrue(MonetaryBounds.isSuspiciouslyHighPayment(pagoCon = 50_000.0, total = 25.0))
        assertTrue(MonetaryBounds.isSuspiciouslyHighPayment(pagoCon = 500_000.0, total = 100.0))
    }

    @Test
    fun recordSaleUseCase_rejectsBarcodeSizedAndNonFinitePaymentValues() = runBlocking {
        val saleRepo = RecordingSaleRepository()
        val useCase = RecordSaleUseCase(saleRepo)
        val cart = listOf(CartItem(product = sampleProduct(25.0), quantity = 1.0, originalPrice = 25.0))

        // Barcode-sized cash input (EAN/UPC)
        assertFailsWith<IllegalArgumentException> {
            useCase(cartItems = cart, pagoCon = 832207000011.0, cambio = 832206999986.0, metodoPago = "EFECTIVO")
        }
        // Non-finite pagoCon
        assertFailsWith<IllegalArgumentException> {
            useCase(cartItems = cart, pagoCon = Double.NaN, cambio = 0.0, metodoPago = "EFECTIVO")
        }
        assertFailsWith<IllegalArgumentException> {
            useCase(cartItems = cart, pagoCon = Double.POSITIVE_INFINITY, cambio = 0.0, metodoPago = "EFECTIVO")
        }
        // Barcode-sized mixed payment component
        assertFailsWith<IllegalArgumentException> {
            useCase(
                cartItems = cart,
                pagoCon = 25.0,
                cambio = 0.0,
                metodoPago = "MIXTO",
                montoEfectivo = 832207000011.0
            )
        }
        // Underpaid cash checkout
        assertFailsWith<IllegalArgumentException> {
            useCase(cartItems = cart, pagoCon = 10.0, cambio = 0.0, metodoPago = "EFECTIVO")
        }

        assertEquals(null, saleRepo.recordedSale)
        assertFalse(saleRepo.nextFolioRequested)
    }

    @Test
    fun closeShiftUseCaseAndRepository_rejectBarcodeSizedCountedCash() = runBlocking {
        val queries = database.appDatabaseQueries
        queries.insertCashier(
            id = "cashier-1",
            nombre = "Ana",
            pin = "1234",
            activo = 1L,
            created_at = 100L,
            updated_at = 100L,
            sync_state = "SYNCED",
            device_id = "dev-1"
        )
        val openShift = shiftRepository.openShift("cashier-1", initialCash = 500.0).getOrThrow()

        // Through CloseShiftUseCase
        assertTrue(closeShiftUseCase(openShift.id, countedCash = 832207000011.0).isFailure)
        assertTrue(closeShiftUseCase(openShift.id, countedCash = Double.NaN).isFailure)
        assertTrue(closeShiftUseCase(openShift.id, countedCash = Double.POSITIVE_INFINITY).isFailure)
        assertTrue(closeShiftUseCase(openShift.id, countedCash = -1.0).isFailure)

        // Directly through ShiftRepository.closeShift (e.g., App exit flow)
        assertTrue(shiftRepository.closeShift(openShift.id, countedCash = 832207000011.0, notes = null).isFailure)
        assertTrue(shiftRepository.closeShift(openShift.id, countedCash = Double.POSITIVE_INFINITY, notes = null).isFailure)

        val stillOpen = shiftRepository.getShiftById(openShift.id)
        assertNotNull(stillOpen)
        assertFalse(stillOpen.isClosed)
    }

    @Test
    fun syncAll_skipsOverflowingSaleAndReportsExactTableIdFolioAndField() = runBlocking {
        val queries = database.appDatabaseQueries
        val fakeRemote = FakeSupabaseRemoteDataSource()
        val syncRepository = SyncRepositoryImpl(
            database = database,
            remoteDataSource = fakeRemote,
            settingsRepository = settingsRepository
        )

        // Bad sale with barcode-sized pago_con already sitting in SQLite
        queries.insertSale(
            id = "sale-bad-1",
            folio = 42L,
            total = 25.0,
            total_original = 25.0,
            total_costo = 15.0,
            ganancia = 10.0,
            pago_con = 832207000011.0,
            cambio = 832206999986.0,
            metodo_pago = "EFECTIVO",
            total_items = 1.0,
            customer_id = null,
            created_at = 1000L,
            sync_state = "PENDING_INSERT",
            shift_id = null,
            cashier_id = null,
            cashier_name = null,
            estado = "COMPLETADA",
            es_foranea = 0L,
            monto_efectivo = 25.0,
            monto_tarjeta = 0.0,
            monto_transferencia = 0.0,
            monto_credito = 0.0,
            updated_at = 1000L
        )
        queries.insertSaleItem(
            id = "item-bad-1",
            sale_id = "sale-bad-1",
            product_id = "prod-1",
            product_nombre = "Refresco",
            cantidad = 1.0,
            precio_unitario = 25.0,
            costo_unitario = 15.0,
            subtotal = 25.0,
            ganancia = 10.0,
            es_mayoreo = 0L,
            es_delivery = 0L,
            es_descuento = 0L,
            created_at = 1000L
        )

        // Good sale in the same unsynced batch must still be pushed and marked SYNCED
        queries.insertSale(
            id = "sale-good-1",
            folio = 43L,
            total = 50.0,
            total_original = 50.0,
            total_costo = 30.0,
            ganancia = 20.0,
            pago_con = 100.0,
            cambio = 50.0,
            metodo_pago = "EFECTIVO",
            total_items = 2.0,
            customer_id = null,
            created_at = 1001L,
            sync_state = "PENDING_INSERT",
            shift_id = null,
            cashier_id = null,
            cashier_name = null,
            estado = "COMPLETADA",
            es_foranea = 0L,
            monto_efectivo = 50.0,
            monto_tarjeta = 0.0,
            monto_transferencia = 0.0,
            monto_credito = 0.0,
            updated_at = 1001L
        )
        queries.insertSaleItem(
            id = "item-good-1",
            sale_id = "sale-good-1",
            product_id = "prod-1",
            product_nombre = "Refresco",
            cantidad = 2.0,
            precio_unitario = 25.0,
            costo_unitario = 15.0,
            subtotal = 50.0,
            ganancia = 20.0,
            es_mayoreo = 0L,
            es_delivery = 0L,
            es_descuento = 0L,
            created_at = 1001L
        )

        val result = syncRepository.syncAll(force = true)
        assertTrue(result.isFailure, "syncAll must fail when any row fails numeric bounds validation")
        assertEquals(SyncStateEnum.ERROR, syncRepository.syncState.value)

        val errorMsg = syncRepository.lastError.value.orEmpty()
        assertTrue(errorMsg.contains("sales"), "Error should report table 'sales': $errorMsg")
        assertTrue(errorMsg.contains("sale-bad-1"), "Error should report offending id: $errorMsg")
        assertTrue(errorMsg.contains("folio=42"), "Error should report offending folio: $errorMsg")
        assertTrue(errorMsg.contains("pago_con"), "Error should report offending field: $errorMsg")

        // Verify valid sale was pushed & marked SYNCED while invalid sale remained pending
        assertEquals(listOf("sale-good-1"), fakeRemote.remoteSales.keys.toList())
        assertEquals(listOf("item-good-1"), fakeRemote.remoteSaleItems.keys.toList())
        assertEquals("SYNCED", queries.selectSaleById("sale-good-1").executeAsOne().sync_state)
        assertEquals("PENDING_INSERT", queries.selectSaleById("sale-bad-1").executeAsOne().sync_state)
    }

    @Test
    fun syncNumericBoundsValidator_reportsSaleItemOverflowWithParentFolio() {
        val dto = SaleItemDto(
            id = "item-overflow",
            saleId = "sale-99",
            productId = "prod-1",
            productNombre = "Granel",
            cantidad = 832207000011.0,
            precioUnitario = 10.0,
            costoUnitario = 5.0,
            subtotal = 10.0,
            ganancia = 5.0,
            createdAt = 1000L
        )
        val issues = SyncNumericBoundsValidator.validateSaleItem(dto, parentFolio = 99L)
        assertEquals(1, issues.size)
        val msg = issues.first().formatMessage()
        assertTrue(msg.contains("sale_items"))
        assertTrue(msg.contains("item-overflow"))
        assertTrue(msg.contains("sale-99"))
        assertTrue(msg.contains("folio=99"))
        assertTrue(msg.contains("cantidad"))
        assertTrue(msg.contains("NUMERIC(10,3)"))
    }
}
