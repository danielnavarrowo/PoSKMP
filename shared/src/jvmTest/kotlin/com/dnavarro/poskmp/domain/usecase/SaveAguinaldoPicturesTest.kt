package com.dnavarro.poskmp.domain.usecase

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.dnavarro.poskmp.data.AguinaldoRepositoryImpl
import com.dnavarro.poskmp.data.source.local.FakeAguinaldoPictureFileStore
import com.dnavarro.poskmp.data.source.local.SqlDelightAguinaldoLocalDataSource
import com.dnavarro.poskmp.db.AppDatabase
import com.dnavarro.poskmp.db.DatabaseMigrator
import com.dnavarro.poskmp.domain.model.AguinaldoPicture
import com.dnavarro.poskmp.domain.model.MAX_AGUINALDO_PICTURES
import com.dnavarro.poskmp.domain.model.MAX_AGUINALDO_PICTURE_BYTES
import kotlinx.coroutines.runBlocking
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SaveAguinaldoPicturesTest {

    private lateinit var driver: JdbcSqliteDriver
    private lateinit var database: AppDatabase
    private lateinit var fileStore: FakeAguinaldoPictureFileStore
    private lateinit var localDataSource: SqlDelightAguinaldoLocalDataSource
    private lateinit var repository: AguinaldoRepositoryImpl
    private lateinit var saveUseCase: SaveAguinaldoUseCase
    private lateinit var deleteUseCase: DeleteAguinaldoUseCase

    @BeforeTest
    fun setUp() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        AppDatabase.Schema.create(driver)
        DatabaseMigrator.migrate(driver)
        database = AppDatabase(driver)

        fileStore = FakeAguinaldoPictureFileStore()
        localDataSource = SqlDelightAguinaldoLocalDataSource(database, fileStore)
        repository = AguinaldoRepositoryImpl(localDataSource)
        saveUseCase = SaveAguinaldoUseCase(repository)
        deleteUseCase = DeleteAguinaldoUseCase(repository)
    }

    @AfterTest
    fun tearDown() {
        driver.close()
    }

    private fun defaultItems() = listOf(
        AguinaldoItemInput(productId = "prod-1", pieces = 2.0)
    )

    private fun newPictureInput(
        seed: Int,
        mimeType: String = "image/jpeg",
        sizeBytes: Int = 64
    ): AguinaldoPictureInput {
        val bytes = ByteArray(sizeBytes) { ((seed + it) % 251).toByte() }
        return AguinaldoPictureInput(
            id = null,
            storagePath = null,
            mimeType = mimeType,
            fileSizeBytes = sizeBytes.toLong(),
            localBytes = bytes,
            localFilePath = null
        )
    }

    private fun AguinaldoPicture.toKeepInput(): AguinaldoPictureInput = AguinaldoPictureInput(
        id = id,
        storagePath = storagePath,
        mimeType = mimeType,
        fileSizeBytes = fileSizeBytes,
        localBytes = null,
        localFilePath = localFilePath
    )

    @Test
    fun createAguinaldo_allowsZeroToFivePictures_andRejectsSix(): Unit = runBlocking {
        for (count in 0..MAX_AGUINALDO_PICTURES) {
            val inputs = (1..count).map { newPictureInput(seed = it, mimeType = if (it % 2 == 0) "image/png" else "image/jpeg") }
            val result = saveUseCase(
                name = "Aguinaldo $count fotos",
                laborCost = 10.0,
                items = defaultItems(),
                pictures = inputs
            )
            assertTrue(result.isSuccess, "Creating aguinaldo with $count pictures should succeed")
            val saved = result.getOrThrow()
            assertEquals(count, saved.pictures.size)

            val dbPics = database.appDatabaseQueries.selectActivePicturesByAguinaldoId(saved.id).executeAsList()
            assertEquals(count, dbPics.size)
            dbPics.forEachIndexed { idx, row ->
                assertEquals("PENDING_INSERT", row.sync_state)
                assertEquals(idx.toLong(), row.orden)
                assertTrue(row.storage_path.startsWith("${saved.id}/${row.id}."))
                assertTrue(fileStore.exists(row.storage_path, row.local_file_path))
                assertContentEquals(inputs[idx].localBytes, fileStore.getStoredBytes(row.storage_path))
            }
        }

        val beforeFailedCount = fileStore.storedFileCount()
        val sixPicturesResult = saveUseCase(
            name = "Aguinaldo 6 fotos",
            laborCost = 10.0,
            items = defaultItems(),
            pictures = (1..6).map { newPictureInput(seed = it) }
        )
        assertTrue(sixPicturesResult.isFailure, "Creating aguinaldo with 6 pictures must fail")
        assertTrue(sixPicturesResult.exceptionOrNull() is IllegalArgumentException)
        assertEquals(beforeFailedCount, fileStore.storedFileCount(), "Failed save must not write picture files")
    }

    @Test
    fun editAguinaldo_enforcesFivePictureLimitAcrossExistingAndNewlyAdded(): Unit = runBlocking {
        // Seed aguinaldo with 3 existing pictures
        val created = saveUseCase(
            name = "Aguinaldo Limite Edit",
            laborCost = 5.0,
            items = defaultItems(),
            pictures = (1..3).map { newPictureInput(seed = it) }
        ).getOrThrow()
        assertEquals(3, created.pictures.size)

        // 3 existing + 3 new = 6 -> must fail and preserve the 3 existing pictures
        val sixAttempt = saveUseCase(
            id = created.id,
            name = created.name,
            laborCost = created.laborCost,
            items = defaultItems(),
            pictures = created.pictures.map { it.toKeepInput() } + (10..12).map { newPictureInput(seed = it) }
        )
        assertTrue(sixAttempt.isFailure, "3 existing + 3 new = 6 must fail")
        assertEquals(3, repository.getAguinaldoById(created.id)?.pictures?.size)

        // 3 existing + 2 new = 5 -> succeeds
        val fiveAttempt = saveUseCase(
            id = created.id,
            name = created.name,
            laborCost = created.laborCost,
            items = defaultItems(),
            pictures = created.pictures.map { it.toKeepInput() } + (20..21).map { newPictureInput(seed = it, mimeType = "image/webp") }
        )
        assertTrue(fiveAttempt.isSuccess, "3 existing + 2 new = 5 must succeed")
        val updated5 = fiveAttempt.getOrThrow()
        assertEquals(5, updated5.pictures.size)

        // Removing 1 of 5 existing (4 kept) and adding 1 new = 5 -> succeeds
        val keptFour = updated5.pictures.drop(1).map { it.toKeepInput() }
        val replacedOneAttempt = saveUseCase(
            id = created.id,
            name = created.name,
            laborCost = created.laborCost,
            items = defaultItems(),
            pictures = keptFour + newPictureInput(seed = 99)
        )
        assertTrue(replacedOneAttempt.isSuccess, "4 kept + 1 new = 5 must succeed")
        val finalSaved = replacedOneAttempt.getOrThrow()
        assertEquals(5, finalSaved.pictures.size)
        assertFalse(finalSaved.pictures.any { it.id == updated5.pictures.first().id })
    }

    @Test
    fun editAguinaldo_preservesUncachedKeptExistingPictureWithoutLocalBytesOrLocalPath(): Unit = runBlocking {
        val queries = database.appDatabaseQueries
        val aguinaldoId = "agui-uncached-1"
        val picId = "pic-uncached-1"
        val storagePath = "$aguinaldoId/$picId.jpg"

        queries.insertAguinaldo(
            id = aguinaldoId,
            nombre = "Aguinaldo Remoto",
            mano_obra = 15.0,
            activo = 1L,
            created_at = 1000L,
            updated_at = 1000L,
            sync_state = "SYNCED"
        )
        queries.insertAguinaldoItem(
            id = "item-uncached-1",
            aguinaldo_id = aguinaldoId,
            product_id = "prod-1",
            piezas = 1.0,
            tipo_precio = "REGULAR",
            orden = 0L,
            activo = 1L,
            created_at = 1000L,
            updated_at = 1000L,
            sync_state = "SYNCED"
        )
        queries.upsertSyncedAguinaldoPicture(
            id = picId,
            aguinaldo_id = aguinaldoId,
            storage_path = storagePath,
            mime_type = "image/jpeg",
            file_size_bytes = 2048L,
            orden = 0L,
            activo = 1L,
            created_at = 1000L,
            updated_at = 1000L,
            local_file_path = null
        )

        val uncachedKeepInput = AguinaldoPictureInput(
            id = picId,
            storagePath = storagePath,
            mimeType = "image/jpeg",
            fileSizeBytes = 2048L,
            localBytes = null,
            localFilePath = null
        )
        val newPic = newPictureInput(seed = 7, mimeType = "image/png")

        val result = saveUseCase(
            id = aguinaldoId,
            name = "Aguinaldo Remoto Editado",
            laborCost = 20.0,
            items = defaultItems(),
            pictures = listOf(uncachedKeepInput, newPic)
        )

        assertTrue(result.isSuccess, "Edit preserving uncached remote picture must succeed")
        val saved = result.getOrThrow()
        assertEquals(2, saved.pictures.size)

        val kept = saved.pictures.first { it.id == picId }
        assertEquals(storagePath, kept.storagePath)
        assertNull(kept.localFilePath)
        assertEquals(2048L, kept.fileSizeBytes)

        val row = queries.selectAguinaldoPictureById(picId).executeAsOne()
        assertEquals(1L, row.activo)
        assertEquals("SYNCED", row.sync_state)
        assertNull(row.local_file_path)
    }

    @Test
    fun saveAguinaldo_validationRejectsInvalidMimeTypesEmptyBytesAndOversizedBytes(): Unit = runBlocking {
        val valid5MiB = MAX_AGUINALDO_PICTURE_BYTES.toInt()
        val invalidCases = listOf(
            "unsupported mime gif" to AguinaldoPictureInput(mimeType = "image/gif", localBytes = byteArrayOf(1, 2, 3)),
            "unsupported mime pdf" to AguinaldoPictureInput(mimeType = "application/pdf", localBytes = byteArrayOf(1, 2, 3)),
            "blank mime" to AguinaldoPictureInput(mimeType = "   ", localBytes = byteArrayOf(1, 2, 3)),
            "empty bytes" to AguinaldoPictureInput(mimeType = "image/jpeg", localBytes = ByteArray(0)),
            "null bytes on new picture" to AguinaldoPictureInput(mimeType = "image/jpeg", localBytes = null),
            "oversized > 5 MiB" to AguinaldoPictureInput(mimeType = "image/jpeg", localBytes = ByteArray(valid5MiB + 1) { 1 }),
            "existing picture blank storagePath" to AguinaldoPictureInput(id = "existing-1", storagePath = "  ", mimeType = "image/jpeg"),
        )

        for ((label, badInput) in invalidCases) {
            val result = saveUseCase(
                name = "Test $label",
                laborCost = 0.0,
                items = defaultItems(),
                pictures = listOf(badInput)
            )
            assertTrue(result.isFailure, "Expected validation failure for $label")
            assertTrue(result.exceptionOrNull() is IllegalArgumentException, "Expected IllegalArgumentException for $label")
        }

        // Duplicate existing picture ID rejected
        val dupInput = AguinaldoPictureInput(id = "dup-1", storagePath = "a/dup-1.jpg", mimeType = "image/jpeg")
        val dupResult = saveUseCase(
            name = "Test duplicate",
            laborCost = 0.0,
            items = defaultItems(),
            pictures = listOf(dupInput, dupInput)
        )
        assertTrue(dupResult.isFailure)

        // Exact 5 MiB boundary succeeds
        val exactLimitResult = saveUseCase(
            name = "Exact 5 MiB",
            laborCost = 0.0,
            items = defaultItems(),
            pictures = listOf(AguinaldoPictureInput(mimeType = "image/jpeg", localBytes = ByteArray(valid5MiB) { 7 }))
        )
        assertTrue(exactLimitResult.isSuccess, "Exact 5 MiB picture must succeed")
    }

    @Test
    fun removePictureOnEdit_marksSyncedAsPendingDeleteAndUnsyncedAsSynced_andDeletesLocalFiles(): Unit = runBlocking {
        val queries = database.appDatabaseQueries

        // Create aguinaldo with 2 pictures (initially PENDING_INSERT)
        val created = saveUseCase(
            name = "Aguinaldo Remocion",
            laborCost = 0.0,
            items = defaultItems(),
            pictures = listOf(newPictureInput(seed = 1), newPictureInput(seed = 2))
        ).getOrThrow()

        val syncedPic = created.pictures[0]
        val unsyncedPic = created.pictures[1]

        // Simulate pic 0 already synced to Supabase
        queries.updateAguinaldoSyncState(sync_state = "SYNCED", id = created.id)
        queries.updateAguinaldoPictureSyncState(sync_state = "SYNCED", id = syncedPic.id)

        assertTrue(fileStore.exists(syncedPic.storagePath, syncedPic.localFilePath))
        assertTrue(fileStore.exists(unsyncedPic.storagePath, unsyncedPic.localFilePath))

        // Edit aguinaldo removing BOTH pictures
        val edited = saveUseCase(
            id = created.id,
            name = created.name,
            laborCost = created.laborCost,
            items = defaultItems(),
            pictures = emptyList()
        ).getOrThrow()
        assertTrue(edited.pictures.isEmpty())

        // Synced picture must transition to activo = 0, sync_state = PENDING_DELETE, local_file_path = null
        val syncedRow = queries.selectAguinaldoPictureById(syncedPic.id).executeAsOne()
        assertEquals(0L, syncedRow.activo)
        assertEquals("PENDING_DELETE", syncedRow.sync_state)
        assertNull(syncedRow.local_file_path)
        assertTrue(syncedRow.updated_at > syncedPic.updatedAt, "Delete timestamp must be strictly monotonic")
        assertFalse(fileStore.exists(syncedPic.storagePath, syncedPic.localFilePath), "Synced local file must be deleted")

        // Unsynced picture (never pushed) must transition to activo = 0, sync_state = SYNCED, local_file_path = null
        val unsyncedRow = queries.selectAguinaldoPictureById(unsyncedPic.id).executeAsOne()
        assertEquals(0L, unsyncedRow.activo)
        assertEquals("SYNCED", unsyncedRow.sync_state)
        assertNull(unsyncedRow.local_file_path)
        assertTrue(unsyncedRow.updated_at > unsyncedPic.updatedAt, "Delete timestamp must be strictly monotonic")
        assertFalse(fileStore.exists(unsyncedPic.storagePath, unsyncedPic.localFilePath), "Unsynced local file must be deleted")
    }

    @Test
    fun softDeleteAguinaldo_cascadesSoftDeleteToPicturesAndCleansLocalFiles(): Unit = runBlocking {
        val queries = database.appDatabaseQueries

        val created = saveUseCase(
            name = "Aguinaldo Cascada",
            laborCost = 10.0,
            items = defaultItems(),
            pictures = listOf(newPictureInput(seed = 10), newPictureInput(seed = 20))
        ).getOrThrow()

        val picSynced = created.pictures[0]
        val picPending = created.pictures[1]

        // Mark parent and picSynced as SYNCED; leave picPending as PENDING_INSERT
        queries.updateAguinaldoSyncState(sync_state = "SYNCED", id = created.id)
        queries.updateAguinaldoPictureSyncState(sync_state = "SYNCED", id = picSynced.id)

        assertEquals(2, fileStore.storedFileCount())

        val deleteResult = deleteUseCase(created.id)
        assertTrue(deleteResult.isSuccess)

        val parentRow = queries.selectAguinaldoById(created.id).executeAsOne()
        assertEquals(0L, parentRow.activo)
        assertEquals("PENDING_UPDATE", parentRow.sync_state)

        val rowSynced = queries.selectAguinaldoPictureById(picSynced.id).executeAsOne()
        assertEquals(0L, rowSynced.activo)
        assertEquals("PENDING_DELETE", rowSynced.sync_state)
        assertNull(rowSynced.local_file_path)
        assertTrue(rowSynced.updated_at > picSynced.updatedAt)

        val rowPending = queries.selectAguinaldoPictureById(picPending.id).executeAsOne()
        assertEquals(0L, rowPending.activo)
        assertEquals("SYNCED", rowPending.sync_state)
        assertNull(rowPending.local_file_path)
        assertTrue(rowPending.updated_at > picPending.updatedAt)

        assertEquals(0, fileStore.storedFileCount(), "All cached local picture files must be deleted")
    }
}
