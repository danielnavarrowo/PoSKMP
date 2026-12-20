package com.dnavarro.poskmp.data.sync

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.dnavarro.poskmp.data.AguinaldoPictureLoader
import com.dnavarro.poskmp.data.AguinaldoRepositoryImpl
import com.dnavarro.poskmp.data.source.local.FakeAguinaldoPictureFileStore
import com.dnavarro.poskmp.data.source.local.SqlDelightAguinaldoLocalDataSource
import com.dnavarro.poskmp.data.source.remote.dto.AguinaldoDto
import com.dnavarro.poskmp.data.source.remote.dto.AguinaldoPictureDto
import com.dnavarro.poskmp.db.AppDatabase
import com.dnavarro.poskmp.db.DatabaseMigrator
import com.dnavarro.poskmp.domain.model.DeviceRole
import com.dnavarro.poskmp.domain.usecase.AguinaldoItemInput
import com.dnavarro.poskmp.domain.usecase.AguinaldoPictureInput
import com.dnavarro.poskmp.domain.usecase.DeleteAguinaldoUseCase
import com.dnavarro.poskmp.domain.usecase.SaveAguinaldoUseCase
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds

class AguinaldoPicturesSyncIntegrationTest {

    private class DeviceHarness(
        remoteDataSource: FakeSupabaseRemoteDataSource,
        deviceRole: DeviceRole = DeviceRole.ADMIN
    ) {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        val database: AppDatabase
        val fileStore = FakeAguinaldoPictureFileStore()
        val settings = TestSettingsRepository(
            initialSupabaseUrl = "https://project.supabase.co",
            initialSupabaseKey = "anon-key",
            initialLastSyncTimestamp = 0L,
            initialAutoSyncEnabled = true,
            initialDeviceRole = deviceRole
        )
        val localDataSource: SqlDelightAguinaldoLocalDataSource
        val repository: AguinaldoRepositoryImpl
        val saveUseCase: SaveAguinaldoUseCase
        val deleteUseCase: DeleteAguinaldoUseCase
        val syncRepository: SyncRepositoryImpl
        val pictureLoader: AguinaldoPictureLoader

        init {
            AppDatabase.Schema.create(driver)
            DatabaseMigrator.migrate(driver)
            database = AppDatabase(driver)
            localDataSource = SqlDelightAguinaldoLocalDataSource(database, fileStore)
            repository = AguinaldoRepositoryImpl(localDataSource)
            saveUseCase = SaveAguinaldoUseCase(repository)
            deleteUseCase = DeleteAguinaldoUseCase(repository)
            syncRepository = SyncRepositoryImpl(database, remoteDataSource, settings, fileStore)
            pictureLoader = AguinaldoPictureLoader(database, remoteDataSource, settings, fileStore)
        }

        fun close() {
            driver.close()
        }
    }

    private lateinit var fakeRemote: FakeSupabaseRemoteDataSource
    private lateinit var deviceA: DeviceHarness
    private lateinit var deviceB: DeviceHarness

    @BeforeTest
    fun setUp() {
        fakeRemote = FakeSupabaseRemoteDataSource().apply {
            enforceAguinaldoPictureForeignKey = true
        }
        deviceA = DeviceHarness(fakeRemote, DeviceRole.ADMIN)
        deviceB = DeviceHarness(fakeRemote, DeviceRole.POS_CLIENT)
    }

    @AfterTest
    fun tearDown() {
        deviceA.close()
        deviceB.close()
    }

    private fun sampleBytes(tag: Int, size: Int = 128): ByteArray =
        ByteArray(size) { ((tag * 17 + it) % 251).toByte() }

    @Test
    fun crossDeviceFlow_createSyncLoadEditRemoveAndDeleteAguinaldoPictures(): Unit = runBlocking {
        val bytes1 = sampleBytes(1)
        val bytes2 = sampleBytes(2)

        // 1. Device A creates Aguinaldo with 2 pictures and syncs
        val created = deviceA.saveUseCase(
            name = "Aguinaldo Familiar",
            laborCost = 25.0,
            items = listOf(AguinaldoItemInput(productId = "prod-1", pieces = 3.0)),
            pictures = listOf(
                AguinaldoPictureInput(mimeType = "image/jpeg", localBytes = bytes1),
                AguinaldoPictureInput(mimeType = "image/png", localBytes = bytes2)
            )
        ).getOrThrow()
        assertEquals(2, created.pictures.size)

        val pic1 = created.pictures[0]
        val pic2 = created.pictures[1]

        val syncA1 = deviceA.syncRepository.syncAll(force = true)
        assertTrue(syncA1.isSuccess, "Device A initial sync must succeed")

        // Verify parent aguinaldos pushed before aguinaldo_pictures
        val aguinaldoPushIdx = fakeRemote.pushOrderLog.indexOf("aguinaldos")
        val picturesPushIdx = fakeRemote.pushOrderLog.indexOf("aguinaldo_pictures")
        assertTrue(
            aguinaldoPushIdx in 0..<picturesPushIdx,
            "Parent aguinaldos must be pushed before aguinaldo_pictures (log=${fakeRemote.pushOrderLog})")

        // Verify Storage bucket objects and metadata on fake Supabase
        assertEquals(2, fakeRemote.remoteAguinaldoPictureObjects.size)
        assertContentEquals(bytes1, fakeRemote.remoteAguinaldoPictureObjects[pic1.storagePath]?.first)
        assertEquals("image/jpeg", fakeRemote.remoteAguinaldoPictureObjects[pic1.storagePath]?.second)
        assertContentEquals(bytes2, fakeRemote.remoteAguinaldoPictureObjects[pic2.storagePath]?.first)
        assertEquals("image/png", fakeRemote.remoteAguinaldoPictureObjects[pic2.storagePath]?.second)

        assertEquals(2, fakeRemote.remoteAguinaldoPictures.size)
        assertEquals(fakeRemote.remoteAguinaldoPictures[pic1.id]?.isActive, true)
        assertEquals(fakeRemote.remoteAguinaldoPictures[pic2.id]?.isActive, true)
        deviceA.database.appDatabaseQueries.selectAllPicturesByAguinaldoId(created.id).executeAsList().forEach {
            assertEquals("SYNCED", it.sync_state)
        }

        // 2. Device B pulls -> observes Aguinaldo with 2 pictures; AguinaldoPictureLoader downloads & caches locally
        val syncB1 = deviceB.syncRepository.syncAll(force = true)
        assertTrue(syncB1.isSuccess, "Device B initial pull must succeed")

        val observedOnB = deviceB.repository.observeActiveAguinaldos().first()
        assertEquals(1, observedOnB.size)
        val aguiOnB = observedOnB.first()
        assertEquals(created.id, aguiOnB.id)
        assertEquals(2, aguiOnB.pictures.size)
        assertNull(aguiOnB.pictures[0].localFilePath, "Pulled pictures start uncached locally")

        val loadedB1 = deviceB.pictureLoader.loadPictureBytes(aguiOnB.pictures[0])
        val loadedB2 = deviceB.pictureLoader.loadPictureBytes(aguiOnB.pictures[1])
        assertNotNull(loadedB1)
        assertNotNull(loadedB2)
        assertContentEquals(bytes1, loadedB1)
        assertContentEquals(bytes2, loadedB2)

        assertTrue(deviceB.fileStore.exists(pic1.storagePath))
        assertTrue(deviceB.fileStore.exists(pic2.storagePath))
        assertNotNull(deviceB.database.appDatabaseQueries.selectAguinaldoPictureById(pic1.id).executeAsOne().local_file_path)
        assertEquals(2, fakeRemote.downloadAguinaldoPictureObjectCallCount)

        // Subsequent load after memory cache eviction reads from local FileStore without remote download
        deviceB.pictureLoader.clearMemoryCache()
        val cachedLoadB1 = deviceB.pictureLoader.loadPictureBytes(aguiOnB.pictures[0])
        assertContentEquals(bytes1, cachedLoadB1)
        assertEquals(2, fakeRemote.downloadAguinaldoPictureObjectCallCount)

        // Ensure strictly advancing wall-clock beyond Device B's watermark
        delay(5.milliseconds)

        // 3. Device A edits Aguinaldo: removes pic1, keeps pic2, adds pic3, and syncs
        val bytes3 = sampleBytes(3)
        val edited = deviceA.saveUseCase(
            id = created.id,
            name = "Aguinaldo Familiar v2",
            laborCost = 30.0,
            items = listOf(AguinaldoItemInput(id = created.items.first().id, productId = "prod-1", pieces = 3.0)),
            pictures = listOf(
                AguinaldoPictureInput(
                    id = pic2.id,
                    storagePath = pic2.storagePath,
                    mimeType = pic2.mimeType,
                    fileSizeBytes = pic2.fileSizeBytes,
                    localFilePath = pic2.localFilePath
                ),
                AguinaldoPictureInput(mimeType = "image/webp", localBytes = bytes3)
            )
        ).getOrThrow()
        assertEquals(2, edited.pictures.size)
        val pic3 = edited.pictures.first { it.id != pic2.id }

        val syncA2 = deviceA.syncRepository.syncAll(force = true)
        assertTrue(syncA2.isSuccess, "Device A edit sync must succeed")

        // Verify pic1 deleted from Storage and marked activo=false remotely; pic2 kept; pic3 uploaded
        assertFalse(fakeRemote.remoteAguinaldoPictureObjects.containsKey(pic1.storagePath))
        assertFalse(fakeRemote.remoteAguinaldoPictures[pic1.id]?.isActive ?: true)
        assertTrue(fakeRemote.remoteAguinaldoPictureObjects.containsKey(pic2.storagePath))
        assertTrue(fakeRemote.remoteAguinaldoPictureObjects.containsKey(pic3.storagePath))
        assertContentEquals(bytes3, fakeRemote.remoteAguinaldoPictureObjects[pic3.storagePath]?.first)
        assertEquals(fakeRemote.remoteAguinaldoPictures[pic3.id]?.isActive, true)

        // 4. Device B pulls -> deleted pic1 removed from active list & local file cache; pic3 visible & loadable
        val syncB2 = deviceB.syncRepository.syncAll(force = true)
        assertTrue(syncB2.isSuccess, "Device B edit pull must succeed")

        val updatedOnB = deviceB.repository.getAguinaldoById(created.id)
        assertNotNull(updatedOnB)
        assertEquals(listOf(pic2.id, pic3.id), updatedOnB.pictures.map { it.id })
        assertFalse(deviceB.fileStore.exists(pic1.storagePath), "Deleted picture file must be removed from Device B cache")
        val pic1DbOnB = deviceB.database.appDatabaseQueries.selectAguinaldoPictureById(pic1.id).executeAsOne()
        assertEquals(0L, pic1DbOnB.activo)
        assertNull(pic1DbOnB.local_file_path)

        val loadedB3 = deviceB.pictureLoader.loadPictureBytes(updatedOnB.pictures.first { it.id == pic3.id })
        assertNotNull(loadedB3)
        assertContentEquals(bytes3, loadedB3)

        delay(5.milliseconds)

        // 5. Device A deletes entire Aguinaldo and syncs -> Storage objects deleted and activo=false propagated to Device B
        assertTrue(deviceA.deleteUseCase(created.id).isSuccess)
        val syncA3 = deviceA.syncRepository.syncAll(force = true)
        assertTrue(syncA3.isSuccess, "Device A delete sync must succeed")

        assertTrue(fakeRemote.remoteAguinaldoPictureObjects.isEmpty(), "All Storage objects must be deleted")
        assertFalse(fakeRemote.remoteAguinaldos[created.id]?.isActive ?: true)
        assertFalse(fakeRemote.remoteAguinaldoPictures[pic2.id]?.isActive ?: true)
        assertFalse(fakeRemote.remoteAguinaldoPictures[pic3.id]?.isActive ?: true)

        val syncB3 = deviceB.syncRepository.syncAll(force = true)
        assertTrue(syncB3.isSuccess, "Device B delete pull must succeed")

        assertTrue(deviceB.repository.observeActiveAguinaldos().first().isEmpty())
        assertEquals(0, deviceB.fileStore.storedFileCount(), "Device B must clean all local picture files on Aguinaldo delete")
    }

    @Test
    fun partialUploadFailure_leavesRemainingPendingInsertAndRetriesIdempotentlyWithoutAdvancingWatermark(): Unit = runBlocking {
        val initialWatermark = 50_000L
        deviceA.settings.setLastSyncTimestamp(initialWatermark)

        val created = deviceA.saveUseCase(
            name = "Aguinaldo Upload Retry",
            laborCost = 0.0,
            items = listOf(AguinaldoItemInput(productId = "prod-1", pieces = 1.0)),
            pictures = (1..3).map { AguinaldoPictureInput(mimeType = "image/jpeg", localBytes = sampleBytes(it)) }
        ).getOrThrow()

        val pic2 = created.pictures[1]
        val pic3 = created.pictures[2]
        fakeRemote.uploadAguinaldoPictureObjectErrorByPath[pic2.storagePath] =
            RuntimeException("Storage timeout on picture #2")

        val failedSync = deviceA.syncRepository.syncAll(force = true)
        assertTrue(failedSync.isFailure, "Sync must fail when Storage upload fails")
        assertEquals(initialWatermark, deviceA.settings.lastSyncTimestampFlow.first(), "Watermark must not advance on upload failure")

        val queries = deviceA.database.appDatabaseQueries
        assertEquals("PENDING_INSERT", queries.selectAguinaldoPictureById(pic2.id).executeAsOne().sync_state)
        assertEquals("PENDING_INSERT", queries.selectAguinaldoPictureById(pic3.id).executeAsOne().sync_state)

        // Clear failure and retry
        fakeRemote.resetErrors()
        val retrySync = deviceA.syncRepository.syncAll(force = true)
        assertTrue(retrySync.isSuccess, "Retry sync must succeed idempotently")
        assertTrue(deviceA.settings.lastSyncTimestampFlow.first() > initialWatermark)

        assertEquals(3, fakeRemote.remoteAguinaldoPictureObjects.size)
        assertEquals(3, fakeRemote.remoteAguinaldoPictures.size)
        assertTrue(queries.selectUnsyncedAguinaldoPictures().executeAsList().isEmpty())
    }

    @Test
    fun storageDeleteFailure_leavesRowPendingDeleteAndRetriesBeforeMarkingSynced(): Unit = runBlocking {
        val created = deviceA.saveUseCase(
            name = "Aguinaldo Delete Retry",
            laborCost = 0.0,
            items = listOf(AguinaldoItemInput(productId = "prod-1", pieces = 1.0)),
            pictures = listOf(AguinaldoPictureInput(mimeType = "image/jpeg", localBytes = sampleBytes(5)))
        ).getOrThrow()
        val pic = created.pictures.single()

        assertTrue(deviceA.syncRepository.syncAll(force = true).isSuccess)
        val syncedWatermark = deviceA.settings.lastSyncTimestampFlow.first()
        delay(5.milliseconds)

        // Remove picture and save -> PENDING_DELETE
        val editedRemoved = deviceA.saveUseCase(
            id = created.id,
            name = created.name,
            laborCost = created.laborCost,
            items = listOf(AguinaldoItemInput(id = created.items.single().id, productId = "prod-1", pieces = 1.0)),
            pictures = emptyList()
        ).getOrThrow()
        assertTrue(editedRemoved.pictures.isEmpty())

        val queries = deviceA.database.appDatabaseQueries
        assertEquals("PENDING_DELETE", queries.selectAguinaldoPictureById(pic.id).executeAsOne().sync_state)

        // Fail Storage delete
        fakeRemote.deleteAguinaldoPictureObjectErrorByPath[pic.storagePath] =
            RuntimeException("HTTP 500 Storage unavailable")

        val failedDeleteSync = deviceA.syncRepository.syncAll(force = true)
        assertTrue(failedDeleteSync.isFailure)
        assertEquals(syncedWatermark, deviceA.settings.lastSyncTimestampFlow.first())
        assertEquals("PENDING_DELETE", queries.selectAguinaldoPictureById(pic.id).executeAsOne().sync_state)
        assertEquals(
            fakeRemote.remoteAguinaldoPictures[pic.id]?.isActive,
            true,
            "Remote metadata must remain active until Storage delete succeeds"
        )

        // Clear failure and retry
        fakeRemote.resetErrors()
        val retrySync = deviceA.syncRepository.syncAll(force = true)
        assertTrue(retrySync.isSuccess)
        assertEquals("SYNCED", queries.selectAguinaldoPictureById(pic.id).executeAsOne().sync_state)
        assertFalse(fakeRemote.remoteAguinaldoPictureObjects.containsKey(pic.storagePath))
        assertFalse(fakeRemote.remoteAguinaldoPictures[pic.id]?.isActive ?: true)
    }

    @Test
    fun deferredPicturePull_whenParentArrivesLater_doesNotAdvanceWatermarkPastDeferredPicture(): Unit = runBlocking {
        val initialWatermark = 100_000L
        deviceB.settings.setLastSyncTimestamp(initialWatermark)

        val missingParentId = "agui-delayed-parent"
        val picId = "pic-orphaned-1"
        val storagePath = "$missingParentId/$picId.jpg"
        fakeRemote.remoteAguinaldoPictures[picId] = AguinaldoPictureDto(
            id = picId,
            aguinaldoId = missingParentId,
            storagePath = storagePath,
            mimeType = "image/jpeg",
            fileSizeBytes = 64L,
            sortOrder = 0,
            isActive = true,
            createdAt = 120_000L,
            updatedAt = 150_000L
        )
        fakeRemote.remoteAguinaldoPictureObjects[storagePath] = sampleBytes(9, 64) to "image/jpeg"

        // First pull: parent missing -> picture deferred, watermark must stay at initialWatermark
        val pull1 = deviceB.syncRepository.syncAll(force = true)
        assertTrue(pull1.isSuccess)
        assertEquals(initialWatermark, deviceB.settings.lastSyncTimestampFlow.first())
        assertNull(deviceB.database.appDatabaseQueries.selectAguinaldoPictureById(picId).executeAsOneOrNull())

        // Now parent arrives with updatedAt = 120_000L (earlier than deferred picture's 150_000L, > initialWatermark)
        fakeRemote.remoteAguinaldos[missingParentId] = AguinaldoDto(
            id = missingParentId,
            name = "Aguinaldo Padre Tardío",
            laborCost = 10.0,
            isActive = true,
            createdAt = 120_000L,
            updatedAt = 120_000L
        )

        val pull2 = deviceB.syncRepository.syncAll(force = true)
        assertTrue(pull2.isSuccess)
        assertTrue(deviceB.settings.lastSyncTimestampFlow.first() > initialWatermark)

        val onB = deviceB.repository.getAguinaldoById(missingParentId)
        assertNotNull(onB)
        assertEquals(1, onB.pictures.size)
        assertEquals(picId, onB.pictures.single().id)
    }

    @Test
    fun pendingInsertWithMissingLocalFile_marksRowInactiveAndSyncedWithoutFailingSync(): Unit = runBlocking {
        val created = deviceA.saveUseCase(
            name = "Aguinaldo Archivo Perdido",
            laborCost = 0.0,
            items = listOf(AguinaldoItemInput(productId = "prod-1", pieces = 1.0)),
            pictures = listOf(AguinaldoPictureInput(mimeType = "image/jpeg", localBytes = sampleBytes(4)))
        ).getOrThrow()
        val pic = created.pictures.single()

        // Simulate local file lost on disk before first sync
        deviceA.fileStore.simulateMissingFileOnDisk(pic.storagePath)
        assertFalse(deviceA.fileStore.exists(pic.storagePath, pic.localFilePath))

        val syncResult = deviceA.syncRepository.syncAll(force = true)
        assertTrue(syncResult.isSuccess, "syncAll must not fail permanently when PENDING_INSERT file is missing")

        val row = deviceA.database.appDatabaseQueries.selectAguinaldoPictureById(pic.id).executeAsOne()
        assertEquals(0L, row.activo)
        assertEquals("SYNCED", row.sync_state)
        assertNull(row.local_file_path)
        assertTrue(fakeRemote.remoteAguinaldoPictureObjects.isEmpty())
        assertTrue(fakeRemote.pushedAguinaldoPictures.isEmpty())
    }
}
