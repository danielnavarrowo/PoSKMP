package com.dnavarro.poskmp.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.dnavarro.poskmp.data.source.local.SqlDelightSaleDataSource
import com.dnavarro.poskmp.db.AppDatabase
import com.dnavarro.poskmp.db.DatabaseMigrator
import kotlinx.coroutines.runBlocking
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SalesDateAndShiftFilterTest {

    private lateinit var driver: JdbcSqliteDriver
    private lateinit var database: AppDatabase
    private lateinit var saleDataSource: SqlDelightSaleDataSource

    @BeforeTest
    fun setUp() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        AppDatabase.Schema.create(driver)
        DatabaseMigrator.migrate(driver)
        database = AppDatabase(driver)
        saleDataSource = SqlDelightSaleDataSource(database)
    }

    @AfterTest
    fun tearDown() {
        driver.close()
    }

    private fun seedSaleWithItem(
        id: String,
        folio: Long,
        shiftId: String,
        createdAt: Long,
        total: Double,
        productId: String,
        productName: String,
        metodoPago: String = "EFECTIVO",
        esForanea: Long = 0L
    ) {
        val queries = database.appDatabaseQueries
        queries.insertSale(
            id = id,
            folio = folio,
            total = total,
            total_original = total,
            total_costo = total * 0.5,
            ganancia = total * 0.5,
            pago_con = total,
            cambio = 0.0,
            metodo_pago = metodoPago,
            total_items = 1.0,
            customer_id = null,
            created_at = createdAt,
            sync_state = "SYNCED",
            shift_id = shiftId,
            cashier_id = "cashier-1",
            cashier_name = "AdminWin",
            estado = "COMPLETADA",
            es_foranea = esForanea,
            monto_efectivo = if (metodoPago == "EFECTIVO") total else 0.0,
            monto_tarjeta = if (metodoPago == "TARJETA") total else 0.0,
            monto_transferencia = 0.0,
            monto_credito = 0.0,
            updated_at = createdAt
        )
        queries.insertSaleItem(
            id = "item-$id",
            sale_id = id,
            product_id = productId,
            product_nombre = productName,
            cantidad = 1.0,
            precio_unitario = total,
            costo_unitario = total * 0.5,
            subtotal = total,
            ganancia = total * 0.5,
            es_mayoreo = 0L,
            es_delivery = esForanea,
            es_descuento = 0L,
            created_at = createdAt
        )
    }

    @Test
    fun dateAndShiftFilters_areAppliedTogetherAcrossAllQueries(): Unit = runBlocking {
        val oldTimestamp = 1_792_867_200_000L // Oct 24, 2026
        val todayStart = 1_797_660_000_000L   // Dec 19, 2026 00:00
        val todaySaleTs = todayStart + 3_600_000L
        val todayEnd = todayStart + 86_399_999L

        // Same open shift has an old sale (2 months ago) and a sale today
        seedSaleWithItem(
            id = "sale-old-shift1",
            folio = 540L,
            shiftId = "shift-open-oct",
            createdAt = oldTimestamp,
            total = 762.0,
            productId = "p-old",
            productName = "Producto Viejo"
        )
        seedSaleWithItem(
            id = "sale-today-shift1",
            folio = 600L,
            shiftId = "shift-open-oct",
            createdAt = todaySaleTs,
            total = 120.0,
            productId = "p-today-1",
            productName = "Producto Hoy Shift 1",
            esForanea = 1L
        )
        // Different shift has a sale today (must be excluded when shift-open-oct is selected)
        seedSaleWithItem(
            id = "sale-today-shift2",
            folio = 601L,
            shiftId = "shift-other",
            createdAt = todaySaleTs,
            total = 300.0,
            productId = "p-today-2",
            productName = "Producto Hoy Shift 2",
            metodoPago = "TARJETA"
        )

        val queries = database.appDatabaseQueries

        // 1. Summary: only sale-today-shift1 ($120)
        val summary = saleDataSource.getSalesSummaryBetween(todayStart, todayEnd, shiftId = "shift-open-oct")
        assertEquals(1L, summary.totalTicketCount)
        assertEquals(120.0, summary.totalVentas)

        // 2. Sales list: only sale-today-shift1
        val sales = saleDataSource.getSalesBetween(todayStart, todayEnd, limit = -1, offset = 0, shiftId = "shift-open-oct")
        assertEquals(listOf("sale-today-shift1"), sales.map { it.id })

        // 3. Delivery comparison: only 1 delivery ticket ($120)
        val delivery = saleDataSource.getDeliveryComparisonBetween(todayStart, todayEnd, shiftId = "shift-open-oct")
        assertEquals(0L, delivery.localTickets)
        assertEquals(1L, delivery.deliveryTickets)
        assertEquals(120.0, delivery.deliveryVentas)

        // 4. Sold / top / least products
        val sold = saleDataSource.getSoldProductsBetween(todayStart, todayEnd, shiftId = "shift-open-oct")
        assertEquals(listOf("p-today-1"), sold.map { it.productId })
        val top = saleDataSource.getTopSellingProductsBetween(todayStart, todayEnd, limit = 10, shiftId = "shift-open-oct")
        assertEquals(listOf("p-today-1"), top.map { it.productId })
        val least = saleDataSource.getLeastSellingProductsBetween(todayStart, todayEnd, limit = 10, shiftId = "shift-open-oct")
        assertEquals(listOf("p-today-1"), least.map { it.productId })

        // 5. Payment method queries (both breakdown and legacy grouped query)
        val payments = saleDataSource.getPaymentMethodSalesBetween(todayStart, todayEnd, shiftId = "shift-open-oct")
        assertEquals(1, payments.size)
        assertEquals("EFECTIVO", payments.first().metodoPago)
        assertEquals(120.0, payments.first().totalRecaudado)

        val legacyPayments = queries.selectPaymentMethodSalesBetween(
            startTime = todayStart,
            endTime = todayEnd,
            shiftId = "shift-open-oct"
        ).executeAsList()
        assertEquals(1, legacyPayments.size)
        assertEquals(120.0, legacyPayments.first().total_recaudado)

        // 6. Category sales
        val categories = saleDataSource.getCategorySalesBetween(todayStart, todayEnd, shiftId = "shift-open-oct")
        assertEquals(1, categories.size)
        assertEquals(120.0, categories.first().totalRecaudado)

        // 7. Daily sales
        val daily = saleDataSource.getDailySalesBetween(todayStart, todayEnd, shiftId = "shift-open-oct")
        assertEquals(1, daily.size)
        assertEquals(120.0, daily.first().totalVentas)

        // 8. All shifts (shiftId = null) for today includes both today sales, still excludes Oct sale
        val allTodaySales = saleDataSource.getSalesBetween(todayStart, todayEnd, limit = -1, offset = 0, shiftId = null)
        assertEquals(setOf("sale-today-shift1", "sale-today-shift2"), allTodaySales.map { it.id }.toSet())

        // 9. Empty day with open shift selected returns 0 sales
        val futureStart = todayEnd + 1_000L
        val futureEnd = futureStart + 86_399_999L
        val emptySales = saleDataSource.getSalesBetween(futureStart, futureEnd, limit = -1, offset = 0, shiftId = "shift-open-oct")
        assertTrue(emptySales.isEmpty())
    }
}
