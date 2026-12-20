package com.dnavarro.poskmp.data.sync

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.dnavarro.poskmp.data.AguinaldoPictureLoader
import com.dnavarro.poskmp.data.AguinaldoRepositoryImpl
import com.dnavarro.poskmp.data.source.local.FakeAguinaldoPictureFileStore
import com.dnavarro.poskmp.data.source.local.JvmAguinaldoPictureFileStore
import com.dnavarro.poskmp.data.source.local.SqlDelightAguinaldoLocalDataSource
import com.dnavarro.poskmp.data.source.remote.SupabaseRemoteDataSource
import com.dnavarro.poskmp.data.source.remote.SupabaseRemoteDataSourceImpl
import com.dnavarro.poskmp.db.AppDatabase
import com.dnavarro.poskmp.db.DatabaseMigrator
import com.dnavarro.poskmp.domain.model.AguinaldoPicture
import com.dnavarro.poskmp.domain.model.DeviceRole
import com.dnavarro.poskmp.domain.model.MAX_AGUINALDO_PICTURES
import com.dnavarro.poskmp.domain.usecase.AguinaldoItemInput
import com.dnavarro.poskmp.domain.usecase.AguinaldoPictureInput
import com.dnavarro.poskmp.domain.usecase.DeleteAguinaldoUseCase
import com.dnavarro.poskmp.domain.usecase.SaveAguinaldoUseCase
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.nio.file.Files
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds

class AguinaldoPicturesAdversarialProbeTest {

    private class DeviceHarness(
        remoteDataSource: SupabaseRemoteDataSource,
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

    private fun sampleBytes(tag: Int, size: Int = 64): ByteArray =
        ByteArray(size) { ((tag * 19 + it) % 251).toByte() }

    @Test
    fun concurrentAdditionsOnTwoDevices_6SyncedRemotely_recoversAndBoundsTo5(): Unit = runBlocking {
        // Seed shared Aguinaldo with 0 pictures on A -> B
        val created = deviceA.saveUseCase(
            name = "Aguinaldo Concurrente",
            laborCost = 10.0,
            items = listOf(AguinaldoItemInput(productId = "prod-1", pieces = 1.0)),
            pictures = emptyList()
        ).getOrThrow()
        assertTrue(deviceA.syncRepository.syncAll(force = true).isSuccess)
        assertTrue(deviceB.syncRepository.syncAll(force = true).isSuccess)

        delay(5.milliseconds)

        // Device A adds 3 pictures concurrently and syncs
        val savedA = deviceA.saveUseCase(
            id = created.id,
            name = created.name,
            laborCost = created.laborCost,
            items = listOf(AguinaldoItemInput(id = created.items.single().id, productId = "prod-1", pieces = 1.0)),
            pictures = (1..3).map { AguinaldoPictureInput(mimeType = "image/jpeg", localBytes = sampleBytes(it)) }
        ).getOrThrow()
        assertTrue(deviceA.syncRepository.syncAll(force = true).isSuccess)

        delay(5.milliseconds)

        // Device B (without having pulled A's 3 pictures) adds 3 pictures and syncs
        val savedB = deviceB.saveUseCase(
            id = created.id,
            name = created.name,
            laborCost = created.laborCost,
            items = listOf(AguinaldoItemInput(id = created.items.single().id, productId = "prod-1", pieces = 1.0)),
            pictures = (4..6).map { AguinaldoPictureInput(mimeType = "image/png", localBytes = sampleBytes(it)) }
        ).getOrThrow()
        assertTrue(deviceB.syncRepository.syncAll(force = true).isSuccess)

        // 6 pictures exist remotely
        assertEquals(6, fakeRemote.remoteAguinaldoPictures.values.count { it.isActive })

        // Device A pulls -> sees all 6 locally without crash
        assertTrue(deviceA.syncRepository.syncAll(force = true).isSuccess)
        val onA = deviceA.repository.getAguinaldoById(created.id)
        assertNotNull(onA)
        assertEquals(6, onA.pictures.size)

        // Next edit (capped at 5) cleans up the 6th picture on save & sync
        delay(5.milliseconds)
        val keptFive = onA.pictures.take(MAX_AGUINALDO_PICTURES).map {
            AguinaldoPictureInput(
                id = it.id,
                storagePath = it.storagePath,
                mimeType = it.mimeType,
                fileSizeBytes = it.fileSizeBytes,
                localFilePath = it.localFilePath
            )
        }
        val boundedSave = deviceA.saveUseCase(
            id = created.id,
            name = created.name,
            laborCost = created.laborCost,
            items = listOf(AguinaldoItemInput(id = created.items.single().id, productId = "prod-1", pieces = 1.0)),
            pictures = keptFive
        ).getOrThrow()
        assertEquals(5, boundedSave.pictures.size)

        assertTrue(deviceA.syncRepository.syncAll(force = true).isSuccess)
        assertEquals(5, fakeRemote.remoteAguinaldoPictures.values.count { it.isActive })
        assertEquals(5, fakeRemote.remoteAguinaldoPictureObjects.size)

        assertTrue(deviceB.syncRepository.syncAll(force = true).isSuccess)
        val onB = deviceB.repository.getAguinaldoById(created.id)
        assertNotNull(onB)
        assertEquals(5, onB.pictures.size)
        assertEquals(savedA.pictures.size + savedB.pictures.size - 1, onB.pictures.size)
    }

    @Test
    fun rapidEditRemove2Add2ReorderAndOfflineDeleteBeforeSync(): Unit = runBlocking {
        // 5 synced pictures
        val created = deviceA.saveUseCase(
            name = "Aguinaldo 5 Fotos",
            laborCost = 20.0,
            items = listOf(AguinaldoItemInput(productId = "prod-1", pieces = 2.0)),
            pictures = (1..5).map { AguinaldoPictureInput(mimeType = "image/jpeg", localBytes = sampleBytes(it)) }
        ).getOrThrow()
        assertTrue(deviceA.syncRepository.syncAll(force = true).isSuccess)
        delay(5.milliseconds)

        val p = created.pictures
        // Remove 2 (p[0], p[1]), reorder remaining (p[4], p[2], p[3]), add 2 new
        val edited = deviceA.saveUseCase(
            id = created.id,
            name = "Aguinaldo Editado",
            laborCost = 20.0,
            items = listOf(AguinaldoItemInput(id = created.items.single().id, productId = "prod-1", pieces = 2.0)),
            pictures = listOf(
                AguinaldoPictureInput(id = p[4].id, storagePath = p[4].storagePath, mimeType = p[4].mimeType, fileSizeBytes = p[4].fileSizeBytes, localFilePath = p[4].localFilePath),
                AguinaldoPictureInput(id = p[2].id, storagePath = p[2].storagePath, mimeType = p[2].mimeType, fileSizeBytes = p[2].fileSizeBytes, localFilePath = p[2].localFilePath),
                AguinaldoPictureInput(id = p[3].id, storagePath = p[3].storagePath, mimeType = p[3].mimeType, fileSizeBytes = p[3].fileSizeBytes, localFilePath = p[3].localFilePath),
                AguinaldoPictureInput(mimeType = "image/png", localBytes = sampleBytes(6)),
                AguinaldoPictureInput(mimeType = "image/webp", localBytes = sampleBytes(7))
            )
        ).getOrThrow()
        assertEquals(5, edited.pictures.size)
        assertEquals(listOf(p[4].id, p[2].id, p[3].id), edited.pictures.take(3).map { it.id })
        assertEquals(listOf(0, 1, 2, 3, 4), edited.pictures.map { it.sortOrder })

        val queries = deviceA.database.appDatabaseQueries
        assertEquals("PENDING_DELETE", queries.selectAguinaldoPictureById(p[0].id).executeAsOne().sync_state)
        assertEquals("PENDING_DELETE", queries.selectAguinaldoPictureById(p[1].id).executeAsOne().sync_state)
        assertEquals("PENDING_UPDATE", queries.selectAguinaldoPictureById(p[4].id).executeAsOne().sync_state)
        assertEquals("PENDING_UPDATE", queries.selectAguinaldoPictureById(p[2].id).executeAsOne().sync_state)
        assertEquals("PENDING_UPDATE", queries.selectAguinaldoPictureById(p[3].id).executeAsOne().sync_state)

        assertTrue(deviceA.syncRepository.syncAll(force = true).isSuccess)
        assertEquals(5, fakeRemote.remoteAguinaldoPictureObjects.size)
        assertFalse(fakeRemote.remoteAguinaldoPictureObjects.containsKey(p[0].storagePath))
        assertFalse(fakeRemote.remoteAguinaldoPictureObjects.containsKey(p[1].storagePath))

        // Device B pulls -> exact same order and 5 pictures
        assertTrue(deviceB.syncRepository.syncAll(force = true).isSuccess)
        val onB = deviceB.repository.getAguinaldoById(created.id)!!
        assertEquals(edited.pictures.map { it.id }, onB.pictures.map { it.id })

        // Now offline save a brand new Aguinaldo with 2 pictures, then delete it before syncing, then sync
        delay(5.milliseconds)
        val offlineAgui = deviceA.saveUseCase(
            name = "Aguinaldo Efimero",
            laborCost = 0.0,
            items = listOf(AguinaldoItemInput(productId = "prod-1", pieces = 1.0)),
            pictures = listOf(
                AguinaldoPictureInput(mimeType = "image/jpeg", localBytes = sampleBytes(8)),
                AguinaldoPictureInput(mimeType = "image/jpeg", localBytes = sampleBytes(9))
            )
        ).getOrThrow()
        assertTrue(deviceA.deleteUseCase(offlineAgui.id).isSuccess)

        val uploadedBefore = fakeRemote.uploadedAguinaldoPicturePaths.size
        val deletedBefore = fakeRemote.deletedAguinaldoPicturePaths.size
        assertTrue(deviceA.syncRepository.syncAll(force = true).isSuccess)
        assertEquals(uploadedBefore, fakeRemote.uploadedAguinaldoPicturePaths.size)
        assertEquals(deletedBefore, fakeRemote.deletedAguinaldoPicturePaths.size)
        assertTrue(queries.selectUnsyncedAguinaldoPictures().executeAsList().isEmpty())
    }

    @Test
    fun jvmFileStore_blocksPathTraversalAndProtectsExternalFiles(): Unit = runBlocking {
        val tempRoot = Files.createTempDirectory("agui_store_probe_").toFile()
        val externalDir = Files.createTempDirectory("agui_external_probe_").toFile()
        try {
            val baseDir = File(tempRoot, "aguinaldo_pictures")
            val store = JvmAguinaldoPictureFileStore(baseDir)
            val externalSecret = File(externalDir, "secret.txt").apply { writeText("do-not-delete") }

            val unsafePaths = listOf(
                "../secret.txt",
                "agui/../../secret.txt",
                "..",
                ".",
                "",
                "   ",
                "/leading/slash.jpg",
                "trailing/slash/",
                "agui\\..\\secret.jpg",
                "agui/bad\u0000name.jpg"
            )

            for (unsafe in unsafePaths) {
                assertFailsWith<IllegalArgumentException>("savePicture should reject: '$unsafe'") {
                    store.savePicture(unsafe, byteArrayOf(1, 2, 3))
                }
                if (unsafe.isNotBlank()) {
                    assertFailsWith<IllegalArgumentException>("readPicture should reject: '$unsafe'") {
                        store.readPicture(unsafe, externalSecret.absolutePath)
                    }
                    assertFailsWith<IllegalArgumentException>("deletePicture should reject: '$unsafe'") {
                        store.deletePicture(unsafe, externalSecret.absolutePath)
                    }
                }
            }

            // Valid storagePath with external localFilePath must NOT delete externalSecret
            store.deletePicture("valid/pic.jpg", externalSecret.absolutePath)
            assertTrue(externalSecret.exists(), "External file outside baseDir must never be deleted")

            // readPicture with external localFilePath must fall back to safe storagePath, not read external file
            assertNull(store.readPicture("valid/pic.jpg", externalSecret.absolutePath))
        } finally {
            tempRoot.deleteRecursively()
            externalDir.deleteRecursively()
        }
    }

    @Test
    fun supabaseRemoteDataSource_storageHttpWireFormat_unencodedSlash_and400ObjectNotFound(): Unit = runBlocking {
        data class RecordedHttpRequest(
            val method: String,
            val encodedPath: String,
            val headers: Map<String, String>,
            val contentType: String?,
            val bodyBytes: ByteArray
        )

        val recordedRequests = CopyOnWriteArrayList<RecordedHttpRequest>()
        val storedObjects = LinkedHashMap<String, ByteArray>()
        var deleteMode = "400_OBJECT_NOT_FOUND"

        val remote = SupabaseRemoteDataSourceImpl(
            httpEngineFactory = {
                MockEngine { request ->
                    val bodyBytes = request.body.toByteArray()
                    val headerMap = request.headers.entries()
                        .associate { (k, v) -> k.lowercase() to v.joinToString(",") }
                    val encodedPath = request.url.encodedPath
                    val contentType = request.body.contentType?.toString() ?: request.headers[HttpHeaders.ContentType]
                    recordedRequests.add(
                        RecordedHttpRequest(
                            method = request.method.value,
                            encodedPath = encodedPath,
                            headers = headerMap,
                            contentType = contentType,
                            bodyBytes = bodyBytes
                        )
                    )

                    when (request.method) {
                        HttpMethod.Post if encodedPath.startsWith("/storage/v1/object/aguinaldo-pictures/") -> {
                            val keyPath = encodedPath.removePrefix("/storage/v1/object/aguinaldo-pictures/")
                            storedObjects[keyPath] = bodyBytes
                            respond(
                                content = """{"Key":"aguinaldo-pictures/$keyPath"}""",
                                status = HttpStatusCode.OK,
                                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())
                            )
                        }
                        HttpMethod.Get if encodedPath.startsWith("/storage/v1/object/authenticated/aguinaldo-pictures/") -> {
                            val keyPath = encodedPath.removePrefix("/storage/v1/object/authenticated/aguinaldo-pictures/")
                            val bytes = storedObjects[keyPath]
                            if (bytes == null) {
                                respond(
                                    content = """{"statusCode":"404","error":"not_found","message":"Object not found"}""",
                                    status = HttpStatusCode.NotFound,
                                    headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())
                                )
                            } else {
                                respond(
                                    content = bytes,
                                    status = HttpStatusCode.OK,
                                    headers = headersOf(HttpHeaders.ContentType, "image/webp")
                                )
                            }
                        }
                        HttpMethod.Delete if encodedPath == "/storage/v1/object/aguinaldo-pictures" -> {
                            when (deleteMode) {
                                "400_OBJECT_NOT_FOUND" -> respond(
                                    content = """{"statusCode":"404","error":"not_found","message":"Object not found"}""",
                                    status = HttpStatusCode.BadRequest,
                                    headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())
                                )

                                "400_OTHER" -> respond(
                                    content = """{"statusCode":"400","error":"bad_request","message":"Invalid bucket"}""",
                                    status = HttpStatusCode.BadRequest,
                                    headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())
                                )

                                else -> respond(
                                    content = "[]",
                                    status = HttpStatusCode.OK,
                                    headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())
                                )
                            }
                        }
                        else -> respond(
                            content = "",
                            status = HttpStatusCode.NotFound
                        )
                    }
                }
            }
        )

        val baseUrl = "https://mock-project.supabase.co"
        val payload = ByteArray(1024) { (it % 253).toByte() }
        val storagePath = "agui-uuid-1/pic-uuid-1.webp"

        val uploadRes = remote.uploadAguinaldoPictureObject(
            url = "$baseUrl/",
            key = "test-anon-key",
            storagePath = storagePath,
            bytes = payload,
            mimeType = "image/webp"
        )
        assertTrue(uploadRes.isSuccess, "Upload failed: ${uploadRes.exceptionOrNull()}")

        val postReq = recordedRequests.last()
        assertEquals("POST", postReq.method)
        assertEquals("/storage/v1/object/aguinaldo-pictures/agui-uuid-1/pic-uuid-1.webp", postReq.encodedPath)
        assertEquals("true", postReq.headers["x-upsert"])
        assertEquals("test-anon-key", postReq.headers["apikey"])
        assertEquals("Bearer test-anon-key", postReq.headers["authorization"])
        assertEquals("image/webp", postReq.contentType)
        assertContentEquals(payload, storedObjects[storagePath])

        val downloadRes = remote.downloadAguinaldoPictureObject(
            url = baseUrl,
            key = "test-anon-key",
            storagePath = storagePath
        )
        assertTrue(downloadRes.isSuccess, "Download failed: ${downloadRes.exceptionOrNull()}")
        val getReq = recordedRequests.last()
        assertEquals("GET", getReq.method)
        assertEquals("/storage/v1/object/authenticated/aguinaldo-pictures/agui-uuid-1/pic-uuid-1.webp", getReq.encodedPath)
        assertContentEquals(payload, downloadRes.getOrThrow())

        // HTTP 400 "Object not found" -> treated as success
        deleteMode = "400_OBJECT_NOT_FOUND"
        val delNotFound = remote.deleteAguinaldoPictureObject(baseUrl, "test-anon-key", storagePath)
        assertTrue(delNotFound.isSuccess, "HTTP 400 Object not found must succeed")
        val delReq = recordedRequests.last()
        assertEquals("DELETE", delReq.method)
        assertEquals("/storage/v1/object/aguinaldo-pictures", delReq.encodedPath)
        val prefixesJson = Json.parseToJsonElement(delReq.bodyBytes.decodeToString()).jsonObject["prefixes"]!!.jsonArray
        assertEquals(listOf(storagePath), prefixesJson.map { it.jsonPrimitive.content })

        // HTTP 400 other error -> must fail
        deleteMode = "400_OTHER"
        val delBadReq = remote.deleteAguinaldoPictureObject(baseUrl, "test-anon-key", storagePath)
        assertTrue(delBadReq.isFailure, "HTTP 400 non-not-found error must fail")
    }

    @Test
    fun supabaseRemoteDataSource_encodesSpecialCharactersInStoragePathSegments(): Unit = runBlocking {
        val recordedPaths = CopyOnWriteArrayList<String>()
        val remote = SupabaseRemoteDataSourceImpl(
            httpEngineFactory = {
                MockEngine { request ->
                    recordedPaths.add(request.url.encodedPath)
                    respond(
                        content = """{"Key":"aguinaldo-pictures/encoded"}""",
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())
                    )
                }
            }
        )

        val baseUrl = "https://mock-project.supabase.co"
        val specialPath = "agui #1/pic 1?v=2.jpg"

        val res = remote.uploadAguinaldoPictureObject(
            url = baseUrl,
            key = "test-anon-key",
            storagePath = specialPath,
            bytes = byteArrayOf(1, 2, 3),
            mimeType = "image/jpeg"
        )
        assertTrue(res.isSuccess, "Upload failed: ${res.exceptionOrNull()}")
        val actualPath = recordedPaths.single()
        assertEquals(
            "/storage/v1/object/aguinaldo-pictures/agui%20%231/pic%201%3Fv=2.jpg",
            actualPath,
            "Special chars in storagePath were not path-segment encoded (actual: $actualPath)"
        )
    }

    @Test
    fun pictureLoader_deduplicatesConcurrentFetches_andEnforces16MiBLruBudget(): Unit = runBlocking {
        // 1. Concurrent fetch deduplication
        val picId = "pic-concurrent-1"
        val storagePath = "agui-c/$picId.jpg"
        val expectedBytes = sampleBytes(42, 512)

        val baseFake = FakeSupabaseRemoteDataSource()
        val slowRemote = object : SupabaseRemoteDataSource by baseFake {
            override suspend fun downloadAguinaldoPictureObject(
                url: String,
                key: String,
                storagePath: String
            ): Result<ByteArray> {
                delay(80.milliseconds)
                return baseFake.downloadAguinaldoPictureObject(url, key, storagePath)
            }
        }
        baseFake.remoteAguinaldoPictureObjects[storagePath] = expectedBytes to "image/jpeg"

        deviceA.database.appDatabaseQueries.insertAguinaldo(
            id = "agui-c",
            nombre = "Concurrente",
            mano_obra = 0.0,
            activo = 1L,
            created_at = 1000L,
            updated_at = 1000L,
            sync_state = "SYNCED"
        )
        deviceA.database.appDatabaseQueries.upsertSyncedAguinaldoPicture(
            id = picId,
            aguinaldo_id = "agui-c",
            storage_path = storagePath,
            mime_type = "image/jpeg",
            file_size_bytes = expectedBytes.size.toLong(),
            orden = 0L,
            activo = 1L,
            created_at = 1000L,
            updated_at = 1000L,
            local_file_path = null
        )

        val loader = AguinaldoPictureLoader(
            deviceA.database,
            slowRemote,
            deviceA.settings,
            deviceA.fileStore
        )
        val domainPic = AguinaldoPicture(
            id = picId,
            aguinaldoId = "agui-c",
            storagePath = storagePath
        )

        val results = (1..12).map {
            async { loader.loadPictureBytes(domainPic) }
        }.awaitAll()
        results.forEach { assertContentEquals(expectedBytes, it) }
        assertEquals(1, baseFake.downloadAguinaldoPictureObjectCallCount, "Concurrent loads must deduplicate to 1 download")

        // 2. Memory cache LRU eviction > 16 MiB (4 x 5 MiB entries)
        loader.clearMemoryCache()
        val fiveMiB = 5 * 1024 * 1024
        val pics = (1..4).map { idx ->
            val sp = "agui-lru/p$idx.jpg"
            val bytes = ByteArray(fiveMiB) { idx.toByte() }
            baseFake.remoteAguinaldoPictureObjects[sp] = bytes to "image/jpeg"
            AguinaldoPicture(id = "lru-$idx", aguinaldoId = "agui-lru", storagePath = sp)
        }

        // Load p1, p2, p3 (15 MiB total <= 16 MiB)
        pics.take(3).forEach { assertNotNull(loader.loadPictureBytes(it)) }
        // Access p1 again so p1 becomes MRU and p2 becomes LRU
        assertNotNull(loader.loadPictureBytes(pics[0]))

        // Remove disk copies for p1 and p2 so only memory-cached item avoids network
        deviceA.fileStore.simulateMissingFileOnDisk(pics[0].storagePath)
        deviceA.fileStore.simulateMissingFileOnDisk(pics[1].storagePath)

        // Load p4 (5 MiB): 15 + 5 = 20 MiB > 16 MiB -> must evict p2 (LRU), keeping p1 & p3
        val downloadsBeforeP4 = baseFake.downloadAguinaldoPictureObjectCallCount
        assertNotNull(loader.loadPictureBytes(pics[3]))
        assertEquals(downloadsBeforeP4 + 1, baseFake.downloadAguinaldoPictureObjectCallCount)

        // p1 must still be in memory (0 extra downloads)
        assertNotNull(loader.loadPictureBytes(pics[0]))
        assertEquals(downloadsBeforeP4 + 1, baseFake.downloadAguinaldoPictureObjectCallCount, "p1 (MRU) must remain in 16 MiB cache")

        // p2 must have been evicted from memory (triggers download since disk copy was removed)
        assertNotNull(loader.loadPictureBytes(pics[1]))
        assertEquals(downloadsBeforeP4 + 2, baseFake.downloadAguinaldoPictureObjectCallCount, "p2 (LRU) must have been evicted")
    }

    @Test
    fun syncRepository_forcedSyncWhileSlowSyncInProgress_mustStillRunFollowUpSync(): Unit = runBlocking {
        val pullStarted = CompletableDeferred<Unit>()
        val releaseSlowPull = CompletableDeferred<Unit>()

        val baseFake = FakeSupabaseRemoteDataSource()
        val slowRemote = object : SupabaseRemoteDataSource by baseFake {
            override suspend fun pullCustomers(
                url: String,
                key: String,
                sinceTimestamp: Long
            ): Result<List<com.dnavarro.poskmp.data.source.remote.dto.CustomerDto>> {
                pullStarted.complete(Unit)
                releaseSlowPull.await()
                return baseFake.pullCustomers(url, key, sinceTimestamp)
            }
        }
        val harness = DeviceHarness(slowRemote, DeviceRole.ADMIN)
        try {
            // Start slow sync #1 in background (past E4 push phase, paused in Phase 2 pullCustomers)
            val sync1Job = launch {
                harness.syncRepository.syncAll(force = true)
            }
            withTimeout(2_000L.milliseconds) { pullStarted.await() }

            // While sync #1 is locked in Phase 2, save an Aguinaldo with picture and trigger syncAll(force = true)
            val created = harness.saveUseCase(
                name = "Aguinaldo Concurrent Sync",
                laborCost = 10.0,
                items = listOf(AguinaldoItemInput(productId = "prod-1", pieces = 1.0)),
                pictures = listOf(AguinaldoPictureInput(mimeType = "image/jpeg", localBytes = sampleBytes(77)))
            ).getOrThrow()

            val throttledReport = harness.syncRepository.syncAll(force = true).getOrThrow()
            assertTrue(throttledReport.isThrottled)

            // Hold sync #1 past FORCED_RETRY_DELAY_MS (1000ms) so the scheduled follow-up job fires while sync #1 is still active
            delay(1_250L.milliseconds)
            releaseSlowPull.complete(Unit)
            sync1Job.join()

            // Wait for any follow-up sync to execute
            delay(1_500L.milliseconds)

            assertTrue(
                baseFake.remoteAguinaldoPictures.containsKey(created.pictures.single().id),
                "Follow-up forced sync was dropped when sync #1 lasted >1s; picture was never pushed to Supabase"
            )
        } finally {
            harness.close()
        }
    }
}
