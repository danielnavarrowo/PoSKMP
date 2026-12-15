package com.dnavarro.poskmp.ui.ajustes.aguinaldos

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
import com.dnavarro.poskmp.db.Products
import com.dnavarro.poskmp.domain.model.AguinaldoPriceTier
import com.dnavarro.poskmp.domain.model.MAX_AGUINALDO_PICTURES
import com.dnavarro.poskmp.domain.model.ReceiptDocument
import com.dnavarro.poskmp.domain.usecase.AguinaldoItemInput
import com.dnavarro.poskmp.domain.usecase.AguinaldoPictureInput
import com.dnavarro.poskmp.domain.usecase.DeleteAguinaldoUseCase
import com.dnavarro.poskmp.domain.usecase.ObserveComputedAguinaldosUseCase
import com.dnavarro.poskmp.domain.usecase.PrintReceiptUseCase
import com.dnavarro.poskmp.domain.usecase.QuoteAguinaldoUseCase
import com.dnavarro.poskmp.domain.usecase.SaveAguinaldoUseCase
import com.dnavarro.poskmp.printer.ReceiptPrinter
import com.dnavarro.poskmp.util.PickedPictureData
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds

class AguinaldosViewModelPicturesTest {

    private class SpySyncRepository : SyncRepository {
        private val _syncState = MutableStateFlow(SyncStateEnum.IDLE)
        override val syncState: StateFlow<SyncStateEnum> = _syncState.asStateFlow()

        private val _lastError = MutableStateFlow<String?>(null)
        override val lastError: StateFlow<String?> = _lastError.asStateFlow()

        data class SyncCall(val forceFullSync: Boolean, val isManual: Boolean, val force: Boolean)

        val calls = mutableListOf<SyncCall>()
        var result: Result<SyncReport> = Result.success(SyncReport(success = true))
        var exceptionToThrow: Throwable? = null

        override suspend fun testConnection(url: String, key: String): Result<Boolean> = Result.success(true)

        override suspend fun syncAll(
            forceFullSync: Boolean,
            isManual: Boolean,
            force: Boolean
        ): Result<SyncReport> {
            synchronized(calls) {
                calls.add(SyncCall(forceFullSync, isManual, force))
            }
            exceptionToThrow?.let { throw it }
            return result
        }

        override suspend fun getRemoteAuditLogs(limit: Int): Result<List<RemoteAuditLogDto>> =
            Result.success(emptyList())

        fun recordedCalls(): List<SyncCall> = synchronized(calls) { calls.toList() }
    }

    private class FakeReceiptPrinter : ReceiptPrinter {
        override suspend fun print(document: ReceiptDocument): Result<Unit> = Result.success(Unit)
        override suspend fun openCashDrawer(printerId: String?): Result<Unit> = Result.success(Unit)
    }

    private lateinit var driver: JdbcSqliteDriver
    private lateinit var database: AppDatabase
    private lateinit var fileStore: FakeAguinaldoPictureFileStore
    private lateinit var pictureLoader: AguinaldoPictureLoader
    private lateinit var aguinaldoRepository: AguinaldoRepositoryImpl
    private lateinit var productRepository: ProductRepositoryImpl
    private lateinit var settingsRepository: TestSettingsRepository
    private lateinit var spySyncRepository: SpySyncRepository
    private lateinit var saveUseCase: SaveAguinaldoUseCase
    private lateinit var viewModel: AguinaldosViewModel
    private lateinit var seededProduct: Products

    @BeforeTest
    fun setUp() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        AppDatabase.Schema.create(driver)
        DatabaseMigrator.migrate(driver)
        database = AppDatabase(driver)

        fileStore = FakeAguinaldoPictureFileStore()
        val fakeRemote = FakeSupabaseRemoteDataSource()
        aguinaldoRepository = AguinaldoRepositoryImpl(
            SqlDelightAguinaldoLocalDataSource(database, fileStore)
        )
        productRepository = ProductRepositoryImpl(SqlDelightProductDataSource(database))
        settingsRepository = TestSettingsRepository(
            initialSupabaseUrl = "https://test.supabase.co",
            initialSupabaseKey = "test-anon-key"
        )
        pictureLoader = AguinaldoPictureLoader(
            database = database,
            remoteDataSource = fakeRemote,
            settingsRepository = settingsRepository,
            pictureFileStore = fileStore
        )
        spySyncRepository = SpySyncRepository()

        seededProduct = Products(
            id = "prod-agui-1",
            codigos = "[\"12345\"]",
            nombre = "Paleta Payaso",
            precio = 25.0,
            costo = 15.0,
            categoria = "Dulces",
            activo = 1L,
            por_peso = 0L,
            precio_mayoreo = 22.0,
            es_favorito = 1L,
            piezas = 1.0,
            precio_delivery = 28.0,
            created_at = 1000L,
            updated_at = 1000L,
            sync_state = "SYNCED"
        )
        database.appDatabaseQueries.insertProduct(
            id = seededProduct.id,
            codigos = seededProduct.codigos,
            nombre = seededProduct.nombre,
            precio = seededProduct.precio,
            costo = seededProduct.costo,
            categoria = seededProduct.categoria,
            activo = seededProduct.activo,
            por_peso = seededProduct.por_peso,
            precio_mayoreo = seededProduct.precio_mayoreo,
            es_favorito = seededProduct.es_favorito,
            piezas = seededProduct.piezas,
            precio_delivery = seededProduct.precio_delivery,
            created_at = seededProduct.created_at,
            updated_at = seededProduct.updated_at,
            sync_state = seededProduct.sync_state
        )

        saveUseCase = SaveAguinaldoUseCase(aguinaldoRepository)
        viewModel = AguinaldosViewModel(
            observeComputedAguinaldosUseCase = ObserveComputedAguinaldosUseCase(aguinaldoRepository, productRepository),
            saveAguinaldoUseCase = saveUseCase,
            deleteAguinaldoUseCase = DeleteAguinaldoUseCase(aguinaldoRepository),
            quoteAguinaldoUseCase = QuoteAguinaldoUseCase(),
            productRepository = productRepository,
            settingsRepository = settingsRepository,
            printReceiptUseCase = PrintReceiptUseCase(FakeReceiptPrinter()),
            syncRepository = spySyncRepository,
            pictureLoader = pictureLoader
        )
    }

    @AfterTest
    fun tearDown() {
        driver.close()
    }

    private fun fakePickedPicture(index: Int): PickedPictureData = PickedPictureData(
        bytes = ByteArray(32) { ((index + it) % 127).toByte() },
        mimeType = if (index % 2 == 0) "image/png" else "image/jpeg",
        fileName = "foto_$index.jpg"
    )

    private suspend fun awaitState(
        timeoutMs: Long = 5_000L,
        predicate: (AguinaldosUiState) -> Boolean
    ): AguinaldosUiState {
        return withTimeout(timeoutMs.milliseconds) {
            viewModel.uiState.first(predicate)
        }
    }

    private suspend fun awaitCondition(timeoutMs: Long = 5_000L, condition: () -> Boolean) {
        withTimeout(timeoutMs.milliseconds) {
            while (!condition()) {
                delay(15.milliseconds)
            }
        }
    }

    @Test
    fun createForm_selectingAndCapturingCapsToFiveAndSurfacesLimitExceededError(): Unit = runBlocking {
        val collector = launch { viewModel.uiState.collect {} }
        try {
            awaitState { !it.isLoading }

            viewModel.openCreateDialog()
            var state = awaitState { it.isFormOpen }
            assertTrue(state.draftPictures.isEmpty())

            // Pick 3 pictures -> 3/5
            viewModel.onPicturesPicked((1..3).map { fakePickedPicture(it) })
            state = awaitState { it.draftPictures.size == 3 }
            assertNull(state.formError)

            // Capture 1 picture -> 4/5
            viewModel.onPictureCaptured(fakePickedPicture(4))
            state = awaitState { it.draftPictures.size == 4 }
            assertNull(state.formError)

            // Pick 3 more when only 1 slot remains -> caps to 5 and surfaces PictureLimitExceeded
            viewModel.onPicturesPicked((5..7).map { fakePickedPicture(it) })
            state = awaitState {
                it.draftPictures.size == MAX_AGUINALDO_PICTURES &&
                    it.formError is AguinaldoFormError.PictureLimitExceeded
            }
            assertEquals(MAX_AGUINALDO_PICTURES, state.draftPictures.size)
            val err = assertIs<AguinaldoFormError.PictureLimitExceeded>(state.formError)
            assertEquals(MAX_AGUINALDO_PICTURES, err.maxPictures)

            // Clear error, then try capturing another at 5/5 -> adds none and re-surfaces error
            viewModel.clearPictureError()
            awaitState { it.formError == null }

            viewModel.onPictureCaptured(fakePickedPicture(8))
            state = awaitState { it.formError is AguinaldoFormError.PictureLimitExceeded }
            assertEquals(MAX_AGUINALDO_PICTURES, state.draftPictures.size)
        } finally {
            collector.cancel()
        }
    }

    @Test
    fun editForm_removingExistingPictureFreesSlot_andDismissingDiscardsChangesWithoutTouchingDb(): Unit = runBlocking {
        val saved = saveUseCase(
            name = "Aguinaldo Navideño",
            laborCost = 10.0,
            items = listOf(AguinaldoItemInput(productId = seededProduct.id, pieces = 2.0)),
            pictures = (1..4).map {
                AguinaldoPictureInput(
                    mimeType = "image/jpeg",
                    localBytes = ByteArray(24) { (it * 3).toByte() }
                )
            }
        ).getOrThrow()

        val collector = launch { viewModel.uiState.collect {} }
        try {
            val loadedState = awaitState { state ->
                !state.isLoading && state.aguinaldos.any { it.aguinaldo.id == saved.id }
            }
            val computed = loadedState.aguinaldos.first { it.aguinaldo.id == saved.id }

            viewModel.openEditDialog(computed)
            var state = awaitState { it.isFormOpen && it.editingAguinaldoId == saved.id }
            assertEquals(4, state.draftPictures.size)
            assertTrue(state.removedPictureIds.isEmpty())

            // Pick 3 more when 1 slot left -> caps at 5 and sets PictureLimitExceeded
            viewModel.onPicturesPicked((10..12).map { fakePickedPicture(it) })
            state = awaitState {
                it.draftPictures.size == 5 && it.formError is AguinaldoFormError.PictureLimitExceeded
            }

            // Remove 1 existing picture -> frees a slot, records removedPictureIds, clears limit error
            val existingDraft = state.draftPictures.first { it.existingId != null }
            val removedId = existingDraft.existingId!!
            viewModel.removeDraftPicture(existingDraft.draftKey)
            state = awaitState {
                it.draftPictures.size == 4 && removedId in it.removedPictureIds
            }
            assertNull(state.formError)

            // Add 1 new picture into freed slot -> 5/5 with no error
            viewModel.onPictureCaptured(fakePickedPicture(99))
            state = awaitState { it.draftPictures.size == 5 }
            assertNull(state.formError)

            // Dismissing Edit discards both removals and additions without modifying DB or FileStore
            viewModel.dismissFormDialog()
            awaitState { !it.isFormOpen }

            val dbAfterDismiss = aguinaldoRepository.getAguinaldoById(saved.id)
            assertNotNull(dbAfterDismiss)
            assertEquals(saved.pictures.map { it.id }, dbAfterDismiss.pictures.map { it.id })
            assertEquals(4, fileStore.storedFileCount())
        } finally {
            collector.cancel()
        }
    }

    @Test
    fun saveAndDelete_triggerForcedSyncWhenConfigured_andSucceedLocallyWhenSyncFails(): Unit = runBlocking {
        val collector = launch { viewModel.uiState.collect {} }
        try {
            awaitState { !it.isLoading }

            // Inject sync failure to prove offline-first local save still succeeds
            spySyncRepository.exceptionToThrow = RuntimeException("No internet connection")

            viewModel.openCreateDialog()
            viewModel.onDraftNameChange("Aguinaldo Offline Safe")
            viewModel.toggleProductInDraft(seededProduct)
            viewModel.onPicturesPicked(listOf(fakePickedPicture(1), fakePickedPicture(2)))
            awaitState { it.isFormOpen && it.draftPictures.size == 2 && it.draftItems.size == 1 }

            viewModel.saveDraft()

            val afterSave = awaitState {
                !it.isFormOpen &&
                    it.bannerMessage is AguinaldoBannerMessage.Saved &&
                    it.aguinaldos.firstOrNull()?.aguinaldo?.pictures?.size == 2
            }
            assertEquals(1, afterSave.aguinaldos.size)
            val createdComputed = afterSave.aguinaldos.first()
            assertEquals(2, createdComputed.aguinaldo.pictures.size)

            awaitCondition { spySyncRepository.recordedCalls().size == 1 }
            val saveSyncCall = spySyncRepository.recordedCalls().last()
            assertTrue(saveSyncCall.force, "Save must trigger syncAll(force = true)")

            // Now test delete with failing Result.failure sync
            spySyncRepository.exceptionToThrow = null
            spySyncRepository.result = Result.failure(IllegalStateException("HTTP 503"))

            viewModel.requestDelete(createdComputed)
            awaitState { it.aguinaldoToDelete?.aguinaldo?.id == createdComputed.aguinaldo.id }
            viewModel.confirmDelete()

            val afterDelete = awaitState {
                it.aguinaldoToDelete == null &&
                    it.bannerMessage is AguinaldoBannerMessage.Deleted &&
                    it.aguinaldos.isEmpty()
            }
            assertTrue(afterDelete.aguinaldos.isEmpty(), "Local soft-delete must succeed even if sync fails")

            awaitCondition { spySyncRepository.recordedCalls().size == 2 }
            val deleteSyncCall = spySyncRepository.recordedCalls().last()
            assertTrue(deleteSyncCall.force, "Delete must trigger syncAll(force = true)")
        } finally {
            collector.cancel()
        }
    }

    @Test
    fun saveAndDelete_doNotTriggerSyncWhenSupabaseCredentialsAreBlank(): Unit = runBlocking {
        settingsRepository.setSupabaseUrl("")
        settingsRepository.setSupabaseKey("")

        val collector = launch { viewModel.uiState.collect {} }
        try {
            awaitState { !it.isLoading }

            viewModel.openCreateDialog()
            viewModel.onDraftNameChange("Aguinaldo Sin Nube")
            viewModel.toggleProductInDraft(seededProduct)
            viewModel.onPicturesPicked(listOf(fakePickedPicture(3)))
            awaitState { it.isFormOpen && it.draftPictures.size == 1 }

            viewModel.saveDraft()
            val afterSave = awaitState {
                !it.isFormOpen &&
                    it.bannerMessage is AguinaldoBannerMessage.Saved &&
                    it.aguinaldos.firstOrNull()?.aguinaldo?.pictures?.size == 1
            }
            val createdComputed = afterSave.aguinaldos.first()

            viewModel.requestDelete(createdComputed)
            viewModel.confirmDelete()
            awaitState {
                it.aguinaldoToDelete == null &&
                    it.bannerMessage is AguinaldoBannerMessage.Deleted &&
                    it.aguinaldos.isEmpty()
            }

            // Brief wait to ensure background launch(Dispatchers.IO) completed without invoking syncAll
            delay(150.milliseconds)
            assertFalse(
                spySyncRepository.recordedCalls().isNotEmpty(),
                "syncAll must not be called when Supabase URL/key are blank"
            )
        } finally {
            collector.cancel()
        }
    }

    @Test
    fun duplicateAguinaldo_copiesLaborItemsTiersAndPicturesIndependently(): Unit = runBlocking {
        val secondProductId = "prod-agui-2"
        database.appDatabaseQueries.insertProduct(
            id = secondProductId,
            codigos = "[\"67890\"]",
            nombre = "Mazapán",
            precio = 12.0,
            costo = 7.0,
            categoria = "Dulces",
            activo = 1L,
            por_peso = 0L,
            precio_mayoreo = 10.0,
            es_favorito = 0L,
            piezas = 1.0,
            precio_delivery = 14.0,
            created_at = 1000L,
            updated_at = 1000L,
            sync_state = "SYNCED"
        )

        val pic1Bytes = fakePickedPicture(1).bytes
        val pic2Bytes = fakePickedPicture(2).bytes
        val savedOriginal = saveUseCase(
            name = "Aguinaldo Especial",
            laborCost = 17.5,
            items = listOf(
                AguinaldoItemInput(
                    productId = seededProduct.id,
                    pieces = 2.0,
                    priceTier = AguinaldoPriceTier.WHOLESALE
                ),
                AguinaldoItemInput(
                    productId = secondProductId,
                    pieces = 3.5,
                    priceTier = AguinaldoPriceTier.DELIVERY
                )
            ),
            pictures = listOf(
                AguinaldoPictureInput(
                    mimeType = "image/png",
                    localBytes = pic1Bytes
                ),
                AguinaldoPictureInput(
                    mimeType = "image/jpeg",
                    localBytes = pic2Bytes
                )
            )
        ).getOrThrow()

        val collector = launch { viewModel.uiState.collect {} }
        try {
            val loadedState = awaitState { !it.isLoading && it.aguinaldos.size == 1 }
            val originalComputed = loadedState.aguinaldos.first()

            viewModel.duplicateAguinaldo(originalComputed)

            val afterDuplicate = awaitState {
                it.duplicatingAguinaldoId == null &&
                    it.bannerMessage is AguinaldoBannerMessage.Duplicated &&
                    it.aguinaldos.size == 2 &&
                    it.aguinaldos.any { entry ->
                        entry.aguinaldo.id != savedOriginal.id &&
                            entry.aguinaldo.items.size == 2 &&
                            entry.aguinaldo.pictures.size == 2
                    }
            }

            val copyComputed = afterDuplicate.aguinaldos.first { it.aguinaldo.id != savedOriginal.id }
            val copy = copyComputed.aguinaldo

            assertNotEquals(savedOriginal.id, copy.id)
            assertEquals("Aguinaldo Especial (Copia)", copy.name)
            assertEquals(savedOriginal.laborCost, copy.laborCost)
            assertEquals(originalComputed.finalSalePrice, copyComputed.finalSalePrice)
            assertEquals(originalComputed.productsSubtotal, copyComputed.productsSubtotal)
            assertEquals(savedOriginal.items.size, copy.items.size)

            savedOriginal.items.zip(copy.items).forEach { (origItem, copyItem) ->
                assertNotEquals(origItem.id, copyItem.id)
                assertEquals(copy.id, copyItem.aguinaldoId)
                assertEquals(origItem.productId, copyItem.productId)
                assertEquals(origItem.pieces, copyItem.pieces)
                assertEquals(origItem.priceTier, copyItem.priceTier)
                assertEquals(origItem.sortOrder, copyItem.sortOrder)
            }

            assertEquals(2, copy.pictures.size)
            savedOriginal.pictures.zip(copy.pictures).forEach { (origPic, copyPic) ->
                assertNotEquals(origPic.id, copyPic.id)
                assertNotEquals(origPic.storagePath, copyPic.storagePath)
                assertEquals(copy.id, copyPic.aguinaldoId)
                assertEquals(origPic.mimeType, copyPic.mimeType)
                assertEquals(origPic.fileSizeBytes, copyPic.fileSizeBytes)
                assertEquals(origPic.sortOrder, copyPic.sortOrder)
                assertTrue(
                    fileStore.readPicture(origPic.storagePath)!!
                        .contentEquals(fileStore.readPicture(copyPic.storagePath)!!)
                )
            }
        } finally {
            collector.cancel()
        }
    }

    @Test
    fun duplicateAguinaldo_reportsErrorAndDoesNotCreatePartialCopyWhenPicturesCannotLoad(): Unit = runBlocking {
        val pic1Bytes = fakePickedPicture(1).bytes
        val savedOriginal = saveUseCase(
            name = "Aguinaldo Con Foto Perdida",
            laborCost = 5.0,
            items = listOf(AguinaldoItemInput(productId = seededProduct.id, pieces = 1.0)),
            pictures = listOf(AguinaldoPictureInput(mimeType = "image/png", localBytes = pic1Bytes))
        ).getOrThrow()

        // Remove picture file so loader returns null (offline + not cached)
        fileStore.deletePicture(savedOriginal.pictures.first().storagePath)

        val collector = launch { viewModel.uiState.collect {} }
        try {
            val loadedState = awaitState { !it.isLoading && it.aguinaldos.size == 1 }
            viewModel.duplicateAguinaldo(loadedState.aguinaldos.first())

            val errorState = awaitState {
                it.duplicatingAguinaldoId == null && it.bannerMessage is AguinaldoBannerMessage.DuplicateError
            }
            assertEquals(1, errorState.aguinaldos.size)
            assertIs<AguinaldoBannerMessage.DuplicateError>(errorState.bannerMessage)
        } finally {
            collector.cancel()
        }
    }
}
