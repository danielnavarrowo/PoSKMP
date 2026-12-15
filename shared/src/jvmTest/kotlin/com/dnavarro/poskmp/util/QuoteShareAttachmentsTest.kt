package com.dnavarro.poskmp.util

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.dnavarro.poskmp.data.AguinaldoPictureLoader
import com.dnavarro.poskmp.data.AguinaldoRepositoryImpl
import com.dnavarro.poskmp.data.ProductRepositoryImpl
import com.dnavarro.poskmp.data.source.local.FakeAguinaldoPictureFileStore
import com.dnavarro.poskmp.data.source.local.SqlDelightAguinaldoLocalDataSource
import com.dnavarro.poskmp.data.source.local.SqlDelightProductDataSource
import com.dnavarro.poskmp.data.source.remote.dto.RemoteAuditLogDto
import com.dnavarro.poskmp.data.sync.FakeSupabaseRemoteDataSource
import com.dnavarro.poskmp.data.sync.SyncReport
import com.dnavarro.poskmp.data.sync.SyncRepository
import com.dnavarro.poskmp.data.sync.SyncStateEnum
import com.dnavarro.poskmp.data.sync.TestSettingsRepository
import com.dnavarro.poskmp.db.AppDatabase
import com.dnavarro.poskmp.db.DatabaseMigrator
import com.dnavarro.poskmp.domain.model.AguinaldoPicture
import com.dnavarro.poskmp.domain.model.ReceiptDocument
import com.dnavarro.poskmp.domain.usecase.DeleteAguinaldoUseCase
import com.dnavarro.poskmp.domain.usecase.ObserveComputedAguinaldosUseCase
import com.dnavarro.poskmp.domain.usecase.PrintReceiptUseCase
import com.dnavarro.poskmp.domain.usecase.QuoteAguinaldoUseCase
import com.dnavarro.poskmp.domain.usecase.SaveAguinaldoUseCase
import com.dnavarro.poskmp.printer.ReceiptPrinter
import com.dnavarro.poskmp.ui.ajustes.aguinaldos.AguinaldosViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.runBlocking
import java.awt.Color
import java.awt.image.BufferedImage
import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class QuoteShareAttachmentsTest {

    private class NoOpSyncRepository : SyncRepository {
        private val _syncState = MutableStateFlow(SyncStateEnum.IDLE)
        override val syncState: StateFlow<SyncStateEnum> = _syncState.asStateFlow()
        private val _lastError = MutableStateFlow<String?>(null)
        override val lastError: StateFlow<String?> = _lastError.asStateFlow()
        override suspend fun testConnection(url: String, key: String): Result<Boolean> = Result.success(true)
        override suspend fun syncAll(forceFullSync: Boolean, isManual: Boolean, force: Boolean): Result<SyncReport> =
            Result.success(SyncReport(success = true))
        override suspend fun getRemoteAuditLogs(limit: Int): Result<List<RemoteAuditLogDto>> =
            Result.success(emptyList())
    }

    private class NoOpReceiptPrinter : ReceiptPrinter {
        override suspend fun print(document: ReceiptDocument): Result<Unit> = Result.success(Unit)
        override suspend fun openCashDrawer(printerId: String?): Result<Unit> = Result.success(Unit)
    }

    private lateinit var driver: JdbcSqliteDriver
    private lateinit var database: AppDatabase
    private lateinit var fileStore: FakeAguinaldoPictureFileStore

    @BeforeTest
    fun setUp() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        AppDatabase.Schema.create(driver)
        DatabaseMigrator.migrate(driver)
        database = AppDatabase(driver)
        fileStore = FakeAguinaldoPictureFileStore()
    }

    @AfterTest
    fun tearDown() {
        driver.close()
    }

    @Test
    fun writeSharedQuoteFiles_savesReceiptPngAlongsideAllAttachments() {
        val tempDir = Files.createTempDirectory("quote_share_test").toFile()
        try {
            val receiptImg = BufferedImage(120, 180, BufferedImage.TYPE_INT_RGB).apply {
                val g = createGraphics()
                g.color = Color.WHITE
                g.fillRect(0, 0, 120, 180)
                g.dispose()
            }
            val destFile = File(tempDir, "cotizacion.png")
            val pic1 = byteArrayOf(0x52, 0x49, 0x46, 0x46, 1, 2, 3)
            val pic2 = byteArrayOf(0x52, 0x49, 0x46, 0x46, 4, 5, 6)

            val savedFiles = QuoteShareHelper.writeSharedQuoteFiles(
                receiptImage = receiptImg,
                destFile = destFile,
                attachments = listOf(
                    SharedQuoteAttachment(bytes = pic1, mimeType = "image/webp", fileName = "foto_1.webp"),
                    SharedQuoteAttachment(bytes = pic2, mimeType = "image/webp", fileName = "foto_2.webp")
                )
            )

            assertEquals(3, savedFiles.size)
            assertEquals(destFile, savedFiles[0])
            assertTrue(destFile.exists() && destFile.length() > 0L)

            val file1 = File(tempDir, "cotizacion_foto_1.webp")
            val file2 = File(tempDir, "cotizacion_foto_2.webp")
            assertEquals(file1, savedFiles[1])
            assertEquals(file2, savedFiles[2])
            assertContentEquals(pic1, file1.readBytes())
            assertContentEquals(pic2, file2.readBytes())
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun loadQuoteAttachments_loadsPicturesInOrderFromPictureLoader() = runBlocking {
        val settingsRepo = TestSettingsRepository()
        val aguinaldoRepo = AguinaldoRepositoryImpl(SqlDelightAguinaldoLocalDataSource(database, fileStore))
        val productRepo = ProductRepositoryImpl(SqlDelightProductDataSource(database))
        val pictureLoader = AguinaldoPictureLoader(
            database = database,
            remoteDataSource = FakeSupabaseRemoteDataSource(),
            settingsRepository = settingsRepo,
            pictureFileStore = fileStore
        )
        val viewModel = AguinaldosViewModel(
            observeComputedAguinaldosUseCase = ObserveComputedAguinaldosUseCase(aguinaldoRepo, productRepo),
            saveAguinaldoUseCase = SaveAguinaldoUseCase(aguinaldoRepo),
            deleteAguinaldoUseCase = DeleteAguinaldoUseCase(aguinaldoRepo),
            quoteAguinaldoUseCase = QuoteAguinaldoUseCase(),
            productRepository = productRepo,
            settingsRepository = settingsRepo,
            printReceiptUseCase = PrintReceiptUseCase(NoOpReceiptPrinter()),
            syncRepository = NoOpSyncRepository(),
            pictureLoader = pictureLoader
        )

        val bytesOrder1 = byteArrayOf(10, 20, 30)
        val bytesOrder0 = byteArrayOf(1, 2, 3)
        fileStore.savePicture("ag-1/p1.webp", bytesOrder1)
        fileStore.savePicture("ag-1/p0.webp", bytesOrder0)

        val attachments = viewModel.loadQuoteAttachments(
            listOf(
                AguinaldoPicture(
                    id = "p1",
                    aguinaldoId = "ag-1",
                    storagePath = "ag-1/p1.webp",
                    mimeType = "image/webp",
                    fileSizeBytes = bytesOrder1.size.toLong(),
                    sortOrder = 1,
                    createdAt = 100L,
                    updatedAt = 100L
                ),
                AguinaldoPicture(
                    id = "p0",
                    aguinaldoId = "ag-1",
                    storagePath = "ag-1/p0.webp",
                    mimeType = "image/webp",
                    fileSizeBytes = bytesOrder0.size.toLong(),
                    sortOrder = 0,
                    createdAt = 100L,
                    updatedAt = 100L
                )
            )
        )

        assertEquals(2, attachments.size)
        assertEquals("foto_1.webp", attachments[0].fileName)
        assertEquals("image/webp", attachments[0].mimeType)
        assertContentEquals(bytesOrder0, attachments[0].bytes)

        assertEquals("foto_2.webp", attachments[1].fileName)
        assertEquals("image/webp", attachments[1].mimeType)
        assertContentEquals(bytesOrder1, attachments[1].bytes)
    }
}
