package com.dnavarro.poskmp.data.source.remote

import com.dnavarro.poskmp.data.source.remote.dto.CustomerPaymentDto
import com.dnavarro.poskmp.data.source.remote.dto.DeletedRecordDto
import com.dnavarro.poskmp.data.source.remote.dto.ProductDto
import com.dnavarro.poskmp.data.source.remote.dto.RemoteAuditLogDto
import com.dnavarro.poskmp.data.source.remote.dto.SaleDto
import com.dnavarro.poskmp.data.source.remote.dto.StoreSettingsDto
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.Parameters
import io.ktor.http.headersOf
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds

class SupabaseRemoteDataSourceTest {

    private data class CapturedRequest(
        val method: HttpMethod,
        val scheme: String,
        val host: String,
        val encodedPath: String,
        val parameters: Parameters,
        val headers: Map<String, String>,
        val contentType: String?,
        val bodyBytes: ByteArray
    ) {
        fun bodyText(): String = bodyBytes.decodeToString()
    }

    private val testJson = Json {
        prettyPrint = false
        isLenient = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private fun createRemote(
        engineCreations: AtomicInteger = AtomicInteger(0),
        capturedRequests: CopyOnWriteArrayList<CapturedRequest> = CopyOnWriteArrayList(),
        handler: suspend MockRequestHandleScope.(HttpRequestData, CapturedRequest) -> HttpResponseData
    ): SupabaseRemoteDataSourceImpl {
        return SupabaseRemoteDataSourceImpl(
            httpEngineFactory = {
                engineCreations.incrementAndGet()
                MockEngine { request ->
                    val captured = CapturedRequest(
                        method = request.method,
                        scheme = request.url.protocol.name,
                        host = request.url.host,
                        encodedPath = request.url.encodedPath,
                        parameters = request.url.parameters,
                        headers = request.headers.entries().associate { (k, v) -> k.lowercase() to v.joinToString(",") },
                        contentType = request.body.contentType?.toString() ?: request.headers[HttpHeaders.ContentType],
                        bodyBytes = request.body.toByteArray()
                    )
                    capturedRequests.add(captured)
                    handler(request, captured)
                }
            }
        )
    }

    private fun sampleProduct(id: String, updatedAt: Long = 1_000L): ProductDto = ProductDto(
        id = id,
        nombre = "Producto $id",
        updatedAt = updatedAt
    )

    private fun sampleSale(id: String, folio: Long): SaleDto = SaleDto(
        id = id,
        folio = folio,
        total = 100.0,
        totalOriginal = 100.0,
        totalCosto = 60.0,
        ganancia = 40.0,
        pagoCon = 100.0,
        cambio = 0.0,
        createdAt = 1_000L + folio
    )

    @Test
    fun testConnection_validCredentials_sendsProductsLimit1WithHeaders(): Unit = runBlocking {
        val requests = CopyOnWriteArrayList<CapturedRequest>()
        val remote = createRemote(capturedRequests = requests) { request, _ ->
            respond(
                content = "[]",
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())
            )
        }

        val result = remote.testConnection("https://proj-a.supabase.co/", "anon-key-a")
        assertTrue(result.isSuccess, "Expected success, got: ${result.exceptionOrNull()}")
        assertEquals(true, result.getOrThrow())

        val req = requests.single()
        assertEquals(HttpMethod.Get, req.method)
        assertEquals("proj-a.supabase.co", req.host)
        assertEquals("/rest/v1/products", req.encodedPath)
        assertEquals("1", req.parameters["limit"])
        assertEquals("anon-key-a", req.headers["apikey"])
        assertEquals("Bearer anon-key-a", req.headers["authorization"])
    }

    @Test
    fun testConnection_nonJson401And500_preservesHttpStatusCode(): Unit = runBlocking {
        var nextStatus = HttpStatusCode.Unauthorized
        var nextBody = "<html>Invalid API key</html>"

        val remote = createRemote { request, _ ->
            respond(
                content = nextBody,
                status = nextStatus,
                headers = headersOf(HttpHeaders.ContentType, ContentType.Text.Html.toString())
            )
        }

        val res401 = remote.testConnection("https://proj-a.supabase.co", "bad-key")
        assertTrue(res401.isFailure)
        val msg401 = res401.exceptionOrNull()?.message.orEmpty()
        assertTrue(msg401.contains("401"), "Expected HTTP 401 in message, was: $msg401")

        nextStatus = HttpStatusCode.InternalServerError
        nextBody = "upstream gateway error"
        val res500 = remote.testConnection("https://proj-a.supabase.co", "bad-key")
        assertTrue(res500.isFailure)
        val msg500 = res500.exceptionOrNull()?.message.orEmpty()
        assertTrue(msg500.contains("500"), "Expected HTTP 500 in message, was: $msg500")
    }

    @Test
    fun testConnection_blankOrModuleUrl_failsWithoutHttpCallAndPreservesCachedClient(): Unit = runBlocking {
        val engineCreations = AtomicInteger(0)
        val requests = CopyOnWriteArrayList<CapturedRequest>()
        val remote = createRemote(engineCreations, requests) { request, captured ->
            if (captured.host == "bad-probe.supabase.co") {
                respond(
                    content = "unauthorized",
                    status = HttpStatusCode.Unauthorized,
                    headers = headersOf(HttpHeaders.ContentType, ContentType.Text.Plain.toString())
                )
            } else {
                respond(
                    content = "[]",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())
                )
            }
        }

        // Prime cached client for (proj-a, key-a)
        assertTrue(remote.pullProducts("https://proj-a.supabase.co", "key-a", 0L).isSuccess)
        assertEquals(1, engineCreations.get())

        // Blank credentials must fail fast without creating an engine or making requests
        val requestsBeforeInvalid = requests.size
        assertTrue(remote.testConnection("", "key-a").isFailure)
        assertTrue(remote.testConnection("https://proj-a.supabase.co", "   ").isFailure)
        assertEquals(requestsBeforeInvalid, requests.size)

        // URL with /rest/v1 must fail cleanly without corrupting active cached client
        val restUrlRes = remote.testConnection("https://proj-a.supabase.co/rest/v1", "key-a")
        assertTrue(restUrlRes.isFailure)

        // Failing probe against another project must NOT evict active cached client for (proj-a, key-a)
        val badProbeRes = remote.testConnection("https://bad-probe.supabase.co", "wrong-key")
        assertTrue(badProbeRes.isFailure)

        val creationsAfterProbe = engineCreations.get()
        assertTrue(remote.pullProducts("https://proj-a.supabase.co", "key-a", 0L).isSuccess)
        assertEquals(
            creationsAfterProbe,
            engineCreations.get(),
            "testConnection must not evict or recreate active cached client"
        )
    }

    @Test
    fun pushProducts_serializesDefaults_chunksOver500_andSkipsEmpty(): Unit = runBlocking {
        val requests = CopyOnWriteArrayList<CapturedRequest>()
        val remote = createRemote(capturedRequests = requests) { request, _ ->
            respond(
                content = "",
                status = HttpStatusCode.Created,
                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())
            )
        }

        // Empty lists should be a no-op
        assertTrue(remote.pushProducts("https://proj.supabase.co", "key", emptyList()).isSuccess)
        assertTrue(remote.pushSales("https://proj.supabase.co", "key", emptyList()).isSuccess)
        assertTrue(remote.pushCustomers("https://proj.supabase.co", "key", emptyList()).isSuccess)
        assertTrue(remote.pushDeletedRecords("https://proj.supabase.co", "key", emptyList()).isSuccess)
        assertEquals(0, requests.size)

        // 1 item with default values must serialize all default fields (encodeDefaults = true)
        assertTrue(remote.pushProducts("https://proj.supabase.co", "key", listOf(sampleProduct("p-1", 500L))).isSuccess)
        val singleReq = requests.single()
        assertEquals(HttpMethod.Post, singleReq.method)
        assertEquals("/rest/v1/products", singleReq.encodedPath)
        assertTrue(
            singleReq.headers["prefer"]?.contains("resolution=merge-duplicates") == true,
            "Expected Prefer header to contain resolution=merge-duplicates, got: ${singleReq.headers["prefer"]}"
        )
        val firstObj = Json.parseToJsonElement(singleReq.bodyText()).jsonArray.single().jsonObject
        assertEquals("[]", firstObj["codigos"]?.jsonPrimitive?.content)
        assertEquals("true", firstObj["activo"]?.jsonPrimitive?.content)
        assertEquals("false", firstObj["por_peso"]?.jsonPrimitive?.content)
        assertEquals("0.0", firstObj["precio_mayoreo"]?.jsonPrimitive?.content)
        assertEquals("0.0", firstObj["precio_delivery"]?.jsonPrimitive?.content)
        assertEquals("false", firstObj["es_favorito"]?.jsonPrimitive?.content)
        assertEquals("0", firstObj["created_at"]?.jsonPrimitive?.content)

        // > 500 products (1,201 -> 500 + 500 + 201)
        requests.clear()
        val bulkProducts = (1..1201).map { sampleProduct("p-$it", it.toLong()) }
        assertTrue(remote.pushProducts("https://proj.supabase.co", "key", bulkProducts).isSuccess)
        assertEquals(3, requests.size)
        assertEquals(listOf(500, 500, 201), requests.map { Json.parseToJsonElement(it.bodyText()).jsonArray.size })

        // > 500 sales (501 -> 500 + 1)
        requests.clear()
        val bulkSales = (1..501).map { sampleSale("s-$it", it.toLong()) }
        assertTrue(remote.pushSales("https://proj.supabase.co", "key", bulkSales).isSuccess)
        assertEquals(2, requests.size)
        assertEquals(listOf("/rest/v1/sales", "/rest/v1/sales"), requests.map { it.encodedPath })
        assertEquals(listOf(500, 1), requests.map { Json.parseToJsonElement(it.bodyText()).jsonArray.size })
    }

    @Test
    fun pushProducts_postgrest23505Conflict_preservesCodeAndConstraintName(): Unit = runBlocking {
        val remote = createRemote { request, _ ->
            respond(
                content = """{"code":"23505","details":"Key (nombre)=(Dup) already exists.","hint":null,"message":"duplicate key value violates unique constraint \"uq_products_nombre\""}""",
                status = HttpStatusCode.Conflict,
                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())
            )
        }

        val res = remote.pushProducts("https://proj.supabase.co", "key", listOf(sampleProduct("p-dup")))
        assertTrue(res.isFailure)
        val errMsg = res.exceptionOrNull()?.message.orEmpty()
        assertTrue(errMsg.contains("23505"), "Expected 23505 in error message: $errMsg")
        assertTrue(errMsg.contains("uq_products_nombre"), "Expected constraint name in error message: $errMsg")
        assertTrue(errMsg.contains("duplicate key"), "Expected duplicate key token in error message: $errMsg")
    }

    @Test
    fun pullProducts_sinceZeroVsPositive_andMultiPagePagination(): Unit = runBlocking {
        val requests = CopyOnWriteArrayList<CapturedRequest>()
        val page1 = (1..1000).map { sampleProduct("p-${it.toString().padStart(4, '0')}", 2000L + it) }
        val page2 = (1001..1250).map { sampleProduct("p-$it", 2000L + it) }

        val remote = createRemote(capturedRequests = requests) { request, captured ->
            val offset = captured.parameters["offset"]?.toIntOrNull() ?: 0
            val jsonBody = when (offset) {
                0 -> testJson.encodeToString(page1)
                1000 -> testJson.encodeToString(page2)
                else -> "[]"
            }
            respond(
                content = jsonBody,
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())
            )
        }

        // Incremental pull sinceTimestamp = 1500L across 1,250 rows (3 pages: 0..999, 1000..1999, empty)
        val incRes = remote.pullProducts("https://proj.supabase.co", "key", 1500L)
        assertTrue(incRes.isSuccess, "Pull failed: ${incRes.exceptionOrNull()}")
        val items = incRes.getOrThrow()
        assertEquals(1250, items.size)
        assertEquals("p-0001", items.first().id)
        assertEquals("p-1250", items.last().id)

        assertEquals(3, requests.size)
        assertEquals(listOf("0", "1000", "1250"), requests.map { it.parameters["offset"] })
        requests.forEach { req ->
            assertEquals(HttpMethod.Get, req.method)
            assertEquals("/rest/v1/products", req.encodedPath)
            assertEquals("1000", req.parameters["limit"])
            assertEquals("gt.1500", req.parameters["updated_at"])
            val orderParam = req.parameters["order"].orEmpty()
            assertTrue(orderParam.contains("updated_at.asc"), "Expected updated_at.asc in order=$orderParam")
            assertTrue(orderParam.contains("id.asc"), "Expected id.asc tie-breaker in order=$orderParam")
        }

        // Full pull sinceTimestamp = 0L must omit gt filter
        requests.clear()
        val remoteZero = createRemote(capturedRequests = requests) { request, _ ->
            respond(
                content = "[]",
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())
            )
        }
        assertTrue(remoteZero.pullProducts("https://proj.supabase.co", "key", 0L).isSuccess)
        val zeroReq = requests.single()
        assertNull(zeroReq.parameters["updated_at"], "sinceTimestamp=0 must not apply updated_at gt filter")
    }

    @Test
    fun pullCustomerPaymentsAndDeletedRecords_useCorrectTimestampColumns(): Unit = runBlocking {
        val requests = CopyOnWriteArrayList<CapturedRequest>()
        val remote = createRemote(capturedRequests = requests) { request, captured ->
            val body = when (captured.encodedPath) {
                "/rest/v1/customer_payments" -> {
                    if ((captured.parameters["offset"]?.toIntOrNull() ?: 0) == 0) {
                        testJson.encodeToString(
                            listOf(
                                CustomerPaymentDto(
                                    id = "pay-1",
                                    customerId = "c-1",
                                    monto = 150.0,
                                    createdAt = 6000L
                                )
                            )
                        )
                    } else "[]"
                }

                "/rest/v1/deleted_records" -> {
                    if ((captured.parameters["offset"]?.toIntOrNull() ?: 0) == 0) {
                        testJson.encodeToString(
                            listOf(
                                DeletedRecordDto(
                                    id = "del-1",
                                    entityType = "PRODUCT",
                                    deletedAt = 9500L
                                )
                            )
                        )
                    } else "[]"
                }

                else -> "[]"
            }
            respond(
                content = body,
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())
            )
        }

        val payments = remote.pullCustomerPayments("https://proj.supabase.co", "key", 5000L).getOrThrow()
        assertEquals(1, payments.size)
        assertEquals("pay-1", payments.single().id)

        val paymentReq = requests.first { it.encodedPath == "/rest/v1/customer_payments" }
        assertEquals("gt.5000", paymentReq.parameters["created_at"])
        assertTrue(paymentReq.parameters["order"].orEmpty().contains("created_at.asc"))
        assertTrue(paymentReq.parameters["order"].orEmpty().contains("id.asc"))

        val deleted = remote.pullDeletedRecords("https://proj.supabase.co", "key", 9000L).getOrThrow()
        assertEquals(1, deleted.size)
        assertEquals("del-1", deleted.single().id)

        val deletedReq = requests.first { it.encodedPath == "/rest/v1/deleted_records" }
        assertEquals("gt.9000", deletedReq.parameters["deleted_at"])
        assertTrue(deletedReq.parameters["order"].orEmpty().contains("deleted_at.asc"))
        assertTrue(deletedReq.parameters["order"].orEmpty().contains("id.asc"))
    }

    @Test
    fun hardDeletes_sendDeleteWithIdEqFilter(): Unit = runBlocking {
        val requests = CopyOnWriteArrayList<CapturedRequest>()
        val remote = createRemote(capturedRequests = requests) { request, _ ->
            respond(
                content = "",
                status = HttpStatusCode.NoContent
            )
        }

        assertTrue(remote.deleteRemoteProduct("https://proj.supabase.co", "key", "prod-99").isSuccess)
        assertTrue(remote.deleteRemoteCustomer("https://proj.supabase.co", "key", "cust-42").isSuccess)
        assertTrue(remote.deleteRemoteCustomerPayment("https://proj.supabase.co", "key", "pay-7").isSuccess)

        assertEquals(3, requests.size)
        assertEquals(HttpMethod.Delete, requests[0].method)
        assertEquals("/rest/v1/products", requests[0].encodedPath)
        assertEquals("eq.prod-99", requests[0].parameters["id"])

        assertEquals(HttpMethod.Delete, requests[1].method)
        assertEquals("/rest/v1/customers", requests[1].encodedPath)
        assertEquals("eq.cust-42", requests[1].parameters["id"])

        assertEquals(HttpMethod.Delete, requests[2].method)
        assertEquals("/rest/v1/customer_payments", requests[2].encodedPath)
        assertEquals("eq.pay-7", requests[2].parameters["id"])
    }

    @Test
    fun storeSettingsAndAuditLogs_roundTripQueriesAndDecoding(): Unit = runBlocking {
        val requests = CopyOnWriteArrayList<CapturedRequest>()
        var returnEmptySettings = false

        val expectedSettings = StoreSettingsDto(
            id = "default",
            storeName = "Tienda Central",
            autoWholesaleQuantityThreshold = 5,
            updatedAt = 8888L
        )
        val expectedLogs = listOf(
            RemoteAuditLogDto(
                id = 10L,
                tableName = "products",
                operation = "UPDATE",
                recordId = "prod-1",
                summary = "Precio actualizado",
                deviceId = "dev-1",
                createdAt = "2026-12-20T20:00:00Z"
            )
        )

        val remote = createRemote(capturedRequests = requests) { request, captured ->
            when {
                captured.method == HttpMethod.Post && captured.encodedPath == "/rest/v1/store_settings" ->
                    respond("", HttpStatusCode.Created)

                captured.method == HttpMethod.Get && captured.encodedPath == "/rest/v1/store_settings" ->
                    respond(
                        content = if (returnEmptySettings) "[]" else testJson.encodeToString(listOf(expectedSettings)),
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())
                    )

                captured.method == HttpMethod.Get && captured.encodedPath == "/rest/v1/remote_audit_logs" ->
                    respond(
                        content = testJson.encodeToString(expectedLogs),
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())
                    )

                else -> respond("[]", HttpStatusCode.NotFound)
            }
        }

        assertTrue(remote.pushStoreSettings("https://proj.supabase.co", "key", expectedSettings).isSuccess)
        val pushReq = requests.last()
        assertEquals(HttpMethod.Post, pushReq.method)
        assertEquals("/rest/v1/store_settings", pushReq.encodedPath)
        assertTrue(pushReq.headers["prefer"]?.contains("resolution=merge-duplicates") == true)
        val settingsObj = Json.parseToJsonElement(pushReq.bodyText()).jsonArray.single().jsonObject
        assertEquals("default", settingsObj["id"]?.jsonPrimitive?.content)
        assertEquals("Tienda Central", settingsObj["store_name"]?.jsonPrimitive?.content)
        assertEquals("false", settingsObj["round_ticket_total"]?.jsonPrimitive?.content)

        val pulled = remote.pullStoreSettings("https://proj.supabase.co", "key").getOrThrow()
        assertEquals(expectedSettings, pulled)
        val pullReq = requests.last()
        assertEquals("eq.default", pullReq.parameters["id"])
        assertEquals("1", pullReq.parameters["limit"])

        returnEmptySettings = true
        assertNull(remote.pullStoreSettings("https://proj.supabase.co", "key").getOrThrow())

        val logs = remote.fetchRemoteAuditLogs("https://proj.supabase.co", "key", limit = 25).getOrThrow()
        assertEquals(expectedLogs, logs)
        val logsReq = requests.last()
        assertEquals("/rest/v1/remote_audit_logs", logsReq.encodedPath)
        assertTrue(logsReq.parameters["order"].orEmpty().contains("created_at.desc"))
        assertEquals("25", logsReq.parameters["limit"])
    }

    @Test
    fun storageOperations_validationSpecialCharsIdempotencyAndErrors(): Unit = runBlocking {
        val requests = CopyOnWriteArrayList<CapturedRequest>()
        var deleteStatus = HttpStatusCode.NotFound
        var deleteBody = """{"statusCode":"404","error":"not_found","message":"Object not found"}"""
        val stored = mutableMapOf<String, ByteArray>()

        val remote = createRemote(capturedRequests = requests) { request, captured ->
            when {
                captured.method == HttpMethod.Post &&
                    captured.encodedPath.startsWith("/storage/v1/object/aguinaldo-pictures/") -> {
                    val key = captured.encodedPath.removePrefix("/storage/v1/object/aguinaldo-pictures/")
                    stored[key] = captured.bodyBytes
                    respond(
                        content = """{"Key":"aguinaldo-pictures/$key"}""",
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())
                    )
                }

                captured.method == HttpMethod.Get &&
                    captured.encodedPath.startsWith("/storage/v1/object/authenticated/aguinaldo-pictures/") -> {
                    val key = captured.encodedPath.removePrefix("/storage/v1/object/authenticated/aguinaldo-pictures/")
                    val bytes = stored[key]
                    if (bytes != null) {
                        respond(
                            content = bytes,
                            status = HttpStatusCode.OK,
                            headers = headersOf(HttpHeaders.ContentType, "image/webp")
                        )
                    } else {
                        respond(
                            content = """{"statusCode":"404","error":"not_found","message":"Object not found"}""",
                            status = HttpStatusCode.NotFound,
                            headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())
                        )
                    }
                }

                captured.method == HttpMethod.Delete &&
                    captured.encodedPath == "/storage/v1/object/aguinaldo-pictures" -> {
                    respond(
                        content = deleteBody,
                        status = deleteStatus,
                        headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())
                    )
                }

                else -> respond("", HttpStatusCode.NotFound)
            }
        }

        // Empty upload & invalid paths rejected without HTTP calls
        assertTrue(remote.uploadAguinaldoPictureObject("https://proj.supabase.co", "key", "a/b.webp", ByteArray(0), "image/webp").isFailure)
        assertTrue(remote.uploadAguinaldoPictureObject("https://proj.supabase.co", "key", "  ///  ", byteArrayOf(1), "image/webp").isFailure)
        assertTrue(remote.downloadAguinaldoPictureObject("https://proj.supabase.co", "key", "").isFailure)
        assertTrue(remote.deleteAguinaldoPictureObject("https://proj.supabase.co", "key", "/").isFailure)
        assertEquals(0, requests.size)

        // Upload & download with special characters (#, ?, space) and leading slash normalized
        val specialPath = "/agui #1/pic 1?v=2.webp"
        val expectedEncodedSuffix = "agui%20%231/pic%201%3Fv=2.webp"
        val bytes = byteArrayOf(10, 20, 30, 40)

        assertTrue(remote.uploadAguinaldoPictureObject("https://proj.supabase.co", "key", specialPath, bytes, "image/webp").isSuccess)
        val upReq = requests.last()
        assertEquals("/storage/v1/object/aguinaldo-pictures/$expectedEncodedSuffix", upReq.encodedPath)
        assertEquals("true", upReq.headers["x-upsert"])
        assertEquals("image/webp", upReq.contentType)
        assertContentEquals(bytes, stored[expectedEncodedSuffix])

        val downloaded = remote.downloadAguinaldoPictureObject("https://proj.supabase.co", "key", specialPath).getOrThrow()
        assertContentEquals(bytes, downloaded)
        assertEquals("/storage/v1/object/authenticated/aguinaldo-pictures/$expectedEncodedSuffix", requests.last().encodedPath)

        // Delete idempotency: HTTP 404 succeeds
        deleteStatus = HttpStatusCode.NotFound
        deleteBody = """{"statusCode":"404","error":"not_found","message":"Object not found"}"""
        assertTrue(remote.deleteAguinaldoPictureObject("https://proj.supabase.co", "key", specialPath).isSuccess)
        val delReq = requests.last()
        assertEquals("/storage/v1/object/aguinaldo-pictures", delReq.encodedPath)
        val prefixes = Json.parseToJsonElement(delReq.bodyText()).jsonObject["prefixes"]!!.jsonArray.map { it.jsonPrimitive.content }
        assertEquals(listOf("agui #1/pic 1?v=2.webp"), prefixes)

        // Delete idempotency: Supabase HTTP 400 with "statusCode":"404" / "Object not found" succeeds
        deleteStatus = HttpStatusCode.BadRequest
        deleteBody = """{"statusCode":"404","error":"not_found","message":"Object not found"}"""
        assertTrue(remote.deleteAguinaldoPictureObject("https://proj.supabase.co", "key", specialPath).isSuccess)

        // Non-404 HTTP 400, 403, 500 must fail and preserve HTTP status code
        val errorCases = listOf(
            HttpStatusCode.BadRequest to """{"statusCode":"400","error":"bad_request","message":"Invalid bucket"}""",
            HttpStatusCode.Forbidden to """{"statusCode":"403","error":"Unauthorized","message":"RLS denied"}""",
            HttpStatusCode.InternalServerError to "internal storage failure"
        )
        for ((status, body) in errorCases) {
            deleteStatus = status
            deleteBody = body
            val failRes = remote.deleteAguinaldoPictureObject("https://proj.supabase.co", "key", specialPath)
            assertTrue(failRes.isFailure, "Expected failure for status $status")
            val msg = failRes.exceptionOrNull()?.message.orEmpty()
            assertTrue(msg.contains(status.value.toString()), "Expected ${status.value} in error message: $msg")
        }
    }

    @Test
    fun runtimeCredentialReconfiguration_switchesImmediatelyAndHandlesConcurrentInFlight(): Unit = runBlocking {
        val requests = CopyOnWriteArrayList<CapturedRequest>()
        val inFlightStarted = CompletableDeferred<Unit>()
        val releaseInFlight = CompletableDeferred<Unit>()

        val remote = createRemote(capturedRequests = requests) { request, captured ->
            if (captured.host == "proj-a.supabase.co" && captured.parameters["updated_at"] == "gt.10") {
                inFlightStarted.complete(Unit)
                releaseInFlight.await()
            }
            respond(
                content = "[]",
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())
            )
        }

        // 1. Initial credentials (urlA, keyA)
        assertTrue(remote.pullProducts("https://proj-a.supabase.co", "key-a", 0L).isSuccess)
        assertEquals("proj-a.supabase.co", requests.last().host)
        assertEquals("key-a", requests.last().headers["apikey"])
        assertEquals("Bearer key-a", requests.last().headers["authorization"])

        // 2. Start in-flight request on (urlA, keyA) and pause it mid-flight
        val inFlightJob = async {
            remote.pullProducts("https://proj-a.supabase.co", "key-a", 10L)
        }
        withTimeout(2_000L.milliseconds) { inFlightStarted.await() }

        // 3. Switch credentials at runtime to uppercase HTTPS://(urlB, keyB) while request A is in flight
        val switchedRes = remote.pullProducts("HTTPS://proj-b.supabase.co/", "key-b", 20L)
        assertTrue(switchedRes.isSuccess, "Switched credential call failed: ${switchedRes.exceptionOrNull()}")

        val switchedReq = requests.last()
        assertEquals("https", switchedReq.scheme)
        assertEquals("proj-b.supabase.co", switchedReq.host)
        assertEquals("key-b", switchedReq.headers["apikey"])
        assertEquals("Bearer key-b", switchedReq.headers["authorization"])

        // 4. Release in-flight request on (urlA, keyA) -> must complete cleanly without premature client closure
        releaseInFlight.complete(Unit)
        val inFlightRes = inFlightJob.await()
        assertTrue(inFlightRes.isSuccess, "Concurrent in-flight request failed: ${inFlightRes.exceptionOrNull()}")
    }

    @Test
    fun cancellationException_propagatesAndIsNotSwallowedIntoResultFailure(): Unit = runBlocking {
        val requestStarted = CompletableDeferred<Unit>()
        val holdForever = CompletableDeferred<Unit>()

        val remote = createRemote { _, _ ->
            requestStarted.complete(Unit)
            holdForever.await()
            error("unreachable")
        }

        val job = async {
            remote.pullProducts("https://proj.supabase.co", "key", 0L)
        }
        withTimeout(2_000L.milliseconds) { requestStarted.await() }
        job.cancel()
        assertFailsWith<CancellationException> {
            job.await()
        }

        val testConnStarted = CompletableDeferred<Unit>()
        val testConnRemote = createRemote { _, _ ->
            testConnStarted.complete(Unit)
            holdForever.await()
            error("unreachable")
        }
        val testConnJob = async {
            testConnRemote.testConnection("https://proj.supabase.co", "key")
        }
        withTimeout(2_000L.milliseconds) { testConnStarted.await() }
        testConnJob.cancel()
        assertFailsWith<CancellationException> {
            testConnJob.await()
        }
    }

    @Test
    fun pullProducts_serverMaxRowsBelowPageSize_paginatesUntilEmptyPage(): Unit = runBlocking {
        val requests = CopyOnWriteArrayList<CapturedRequest>()
        val allRows = (1..1200).map { sampleProduct("p-${it.toString().padStart(4, '0')}", 10_000L + it) }
        val serverMaxRows = 500

        val remote = createRemote(capturedRequests = requests) { _, captured ->
            val offset = captured.parameters["offset"]?.toIntOrNull() ?: 0
            val slice = if (offset >= allRows.size) {
                emptyList()
            } else {
                allRows.subList(offset, minOf(offset + serverMaxRows, allRows.size))
            }
            respond(
                content = testJson.encodeToString(slice),
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())
            )
        }

        val res = remote.pullProducts("https://proj.supabase.co", "key", 0L)
        assertTrue(res.isSuccess, "Expected capped-page pull to succeed: ${res.exceptionOrNull()}")
        val items = res.getOrThrow()
        assertEquals(1200, items.size)
        assertEquals("p-0001", items.first().id)
        assertEquals("p-1200", items.last().id)
        assertEquals(listOf("0", "500", "1000", "1200"), requests.map { it.parameters["offset"] })
    }

    @Test
    fun storageAndCredentials_slashNormalization_blankMimeType_andInvalidUrlValidation(): Unit = runBlocking {
        val engineCreations = AtomicInteger(0)
        val requests = CopyOnWriteArrayList<CapturedRequest>()
        val remote = createRemote(engineCreations = engineCreations, capturedRequests = requests) { _, captured ->
            val body = if (captured.method == HttpMethod.Post && captured.encodedPath.startsWith("/storage/v1/object/")) {
                """{"Key":"aguinaldo-pictures/a/b"}"""
            } else {
                "[]"
            }
            respond(
                content = body,
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())
            )
        }

        // 1. Storage path slash normalization & blank mimeType fallback to image/jpeg (not */*)
        assertTrue(
            remote.uploadAguinaldoPictureObject(
                url = "https://proj-a.supabase.co",
                key = "key-a",
                storagePath = "a//b/",
                bytes = byteArrayOf(1, 2, 3),
                mimeType = ""
            ).isSuccess
        )
        val req1 = requests.last()
        assertEquals("/storage/v1/object/aguinaldo-pictures/a/b", req1.encodedPath)
        assertEquals("image/jpeg", req1.contentType)

        assertTrue(
            remote.uploadAguinaldoPictureObject(
                url = "https://proj-a.supabase.co",
                key = "key-a",
                storagePath = "//a///b//",
                bytes = byteArrayOf(4, 5, 6),
                mimeType = "   "
            ).isSuccess
        )
        val req2 = requests.last()
        assertEquals("/storage/v1/object/aguinaldo-pictures/a/b", req2.encodedPath)
        assertEquals("image/jpeg", req2.contentType)

        assertEquals(1, engineCreations.get())

        // 2. Invalid URLs must fail with IllegalArgumentException without HTTP requests or evicting active cached client
        val requestsBeforeInvalid = requests.size
        val invalidUrls = listOf(
            "not-a-url",
            "https://",
            "http://",
            "ftp://proj.supabase.co",
            "https://proj.supabase.co/REST/V1"
        )
        for (invalidUrl in invalidUrls) {
            val testConnRes = remote.testConnection(invalidUrl, "key-a")
            assertTrue(testConnRes.isFailure, "testConnection should reject '$invalidUrl'")
            assertTrue(
                testConnRes.exceptionOrNull() is IllegalArgumentException,
                "Expected IllegalArgumentException from testConnection for '$invalidUrl', got ${testConnRes.exceptionOrNull()}"
            )

            val pullRes = remote.pullProducts(invalidUrl, "key-a", 0L)
            assertTrue(pullRes.isFailure, "withClient should reject '$invalidUrl'")
            assertTrue(
                pullRes.exceptionOrNull() is IllegalArgumentException,
                "Expected IllegalArgumentException from pullProducts for '$invalidUrl', got ${pullRes.exceptionOrNull()}"
            )
        }
        assertEquals(requestsBeforeInvalid, requests.size, "Invalid URLs must not issue any HTTP requests")

        // Cached client for (proj-a, key-a) must still be active and not evicted/recreated
        assertTrue(remote.pullProducts("https://proj-a.supabase.co", "key-a", 0L).isSuccess)
        assertEquals(1, engineCreations.get(), "Invalid URL calls must not evict valid cached client")
    }
}
