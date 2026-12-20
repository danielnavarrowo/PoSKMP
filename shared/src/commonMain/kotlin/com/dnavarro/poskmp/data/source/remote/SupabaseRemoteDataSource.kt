package com.dnavarro.poskmp.data.source.remote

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
import com.dnavarro.poskmp.domain.model.AGUINALDO_PICTURES_BUCKET
import com.dnavarro.poskmp.domain.model.AGUINALDO_PICTURES_TABLE
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.annotations.SupabaseInternal
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.exceptions.RestException
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.postgrest.exception.PostgrestRestException
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.serializer.KotlinXSerializer
import io.github.jan.supabase.storage.Storage
import io.github.jan.supabase.storage.storage
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlin.time.Duration.Companion.milliseconds

interface SupabaseRemoteDataSource {
    suspend fun testConnection(url: String, key: String): Result<Boolean>
    suspend fun pushProducts(url: String, key: String, products: List<ProductDto>): Result<Unit>
    suspend fun pullProducts(url: String, key: String, sinceTimestamp: Long): Result<List<ProductDto>>
    suspend fun pushCustomers(url: String, key: String, customers: List<CustomerDto>): Result<Unit>
    suspend fun pullCustomers(url: String, key: String, sinceTimestamp: Long): Result<List<CustomerDto>>
    suspend fun pushCustomerPayments(url: String, key: String, payments: List<CustomerPaymentDto>): Result<Unit>
    suspend fun pullCustomerPayments(url: String, key: String, sinceTimestamp: Long): Result<List<CustomerPaymentDto>>
    suspend fun pushCashiers(url: String, key: String, cashiers: List<CashierDto>): Result<Unit>
    suspend fun pullCashiers(url: String, key: String, sinceTimestamp: Long): Result<List<CashierDto>>
    suspend fun pushShifts(url: String, key: String, shifts: List<ShiftDto>): Result<Unit>
    suspend fun pullShifts(url: String, key: String, sinceTimestamp: Long): Result<List<ShiftDto>>
    suspend fun pushCashMovements(url: String, key: String, movements: List<CashMovementDto>): Result<Unit>
    suspend fun pullCashMovements(url: String, key: String, sinceTimestamp: Long): Result<List<CashMovementDto>>
    suspend fun pushSales(url: String, key: String, sales: List<SaleDto>): Result<Unit>
    suspend fun pullSales(url: String, key: String, sinceTimestamp: Long): Result<List<SaleDto>>
    suspend fun pushSaleItems(url: String, key: String, items: List<SaleItemDto>): Result<Unit>
    suspend fun pullSaleItems(url: String, key: String, sinceTimestamp: Long): Result<List<SaleItemDto>>
    suspend fun pushAguinaldos(url: String, key: String, aguinaldos: List<AguinaldoDto>): Result<Unit>
    suspend fun pullAguinaldos(url: String, key: String, sinceTimestamp: Long): Result<List<AguinaldoDto>>
    suspend fun pushAguinaldoItems(url: String, key: String, items: List<AguinaldoItemDto>): Result<Unit>
    suspend fun pullAguinaldoItems(url: String, key: String, sinceTimestamp: Long): Result<List<AguinaldoItemDto>>
    suspend fun pushAguinaldoPictures(url: String, key: String, pictures: List<AguinaldoPictureDto>): Result<Unit>
    suspend fun pullAguinaldoPictures(url: String, key: String, sinceTimestamp: Long): Result<List<AguinaldoPictureDto>>
    suspend fun uploadAguinaldoPictureObject(
        url: String,
        key: String,
        storagePath: String,
        bytes: ByteArray,
        mimeType: String
    ): Result<Unit>
    suspend fun downloadAguinaldoPictureObject(
        url: String,
        key: String,
        storagePath: String
    ): Result<ByteArray>
    suspend fun deleteAguinaldoPictureObject(
        url: String,
        key: String,
        storagePath: String
    ): Result<Unit>
    suspend fun pushStoreSettings(url: String, key: String, settings: StoreSettingsDto): Result<Unit>
    suspend fun pullStoreSettings(url: String, key: String): Result<StoreSettingsDto?>
    suspend fun deleteRemoteProduct(url: String, key: String, id: String): Result<Unit>
    suspend fun deleteRemoteCustomer(url: String, key: String, id: String): Result<Unit>
    suspend fun deleteRemoteCustomerPayment(url: String, key: String, id: String): Result<Unit>
    suspend fun pushDeletedRecords(url: String, key: String, records: List<DeletedRecordDto>): Result<Unit>
    suspend fun pullDeletedRecords(url: String, key: String, sinceTimestamp: Long): Result<List<DeletedRecordDto>>
    suspend fun fetchRemoteAuditLogs(url: String, key: String, limit: Int = 100): Result<List<RemoteAuditLogDto>>
}

class SupabaseRemoteDataSourceImpl(
    private val httpEngineFactory: (() -> HttpClientEngine)? = null
) : SupabaseRemoteDataSource {

    companion object {
        private const val DEFAULT_REQUEST_TIMEOUT_MS = 30_000L
        private const val STORAGE_REQUEST_TIMEOUT_MS = 60_000L
        private const val CONNECT_TIMEOUT_MS = 15_000L
        private const val PAGE_SIZE = 1000
        private const val UPSERT_CHUNK_SIZE = 500
    }

    private class ManagedClient(
        val url: String,
        val key: String,
        val client: SupabaseClient,
        var activeRequests: Int = 0,
        var retired: Boolean = false,
        var closed: Boolean = false
    )

    private val clientMutex = Mutex()
    private var currentClient: ManagedClient? = null

    private val supabaseJson = Json {
        prettyPrint = false
        isLenient = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private fun normalizeUrl(url: String): String {
        val trimmed = url.trim().trimEnd('/')
        return when {
            trimmed.startsWith("https://", ignoreCase = true) ->
                "https://" + trimmed.substring("https://".length)
            trimmed.startsWith("http://", ignoreCase = true) ->
                "http://" + trimmed.substring("http://".length)
            else -> trimmed
        }
    }

    private fun validateCredentials(url: String, key: String): Pair<String, String> {
        val cleanUrl = normalizeUrl(url)
        val cleanKey = key.trim()
        if (cleanUrl.isBlank() || cleanKey.isBlank()) {
            throw IllegalArgumentException("URL o API Key vacías")
        }
        if (!cleanUrl.startsWith("http://") && !cleanUrl.startsWith("https://")) {
            throw IllegalArgumentException("La URL de Supabase debe iniciar con http:// o https://")
        }
        val afterScheme = cleanUrl.substringAfter("://")
        val authority = afterScheme.substringBefore('/').substringBefore('?').substringBefore('#')
        val hostPart = authority.substringAfter('@')
        val host = if (hostPart.startsWith("[")) {
            hostPart.substringBefore(']', missingDelimiterValue = "")
        } else {
            hostPart.substringBefore(':')
        }
        if (host.isBlank() || host == "[" || host.any { it.isWhitespace() }) {
            throw IllegalArgumentException("URL de Supabase inválida: host vacío o inválido")
        }
        val lowerUrl = cleanUrl.lowercase()
        val forbiddenModules = listOf("/rest/v1", "/storage/v1", "/auth/v1", "/realtime/v1")
        if (forbiddenModules.any { lowerUrl.contains(it) }) {
            throw IllegalArgumentException("La URL de Supabase no debe incluir rutas de módulos (/rest/v1, /storage/v1, /auth/v1, /realtime/v1)")
        }
        return cleanUrl to cleanKey
    }

    @OptIn(SupabaseInternal::class)
    private fun buildSupabaseClient(cleanUrl: String, cleanKey: String): SupabaseClient {
        return createSupabaseClient(
            supabaseUrl = cleanUrl,
            supabaseKey = cleanKey
        ) {
            requestTimeout = DEFAULT_REQUEST_TIMEOUT_MS.milliseconds
            defaultSerializer = KotlinXSerializer(supabaseJson)
            if (httpEngineFactory != null) {
                httpEngine = httpEngineFactory.invoke()
            }
            install(Postgrest)
            install(Storage) {
                transferTimeout = STORAGE_REQUEST_TIMEOUT_MS.milliseconds
            }
            httpConfig {
                install(HttpTimeout) {
                    connectTimeoutMillis = CONNECT_TIMEOUT_MS
                    socketTimeoutMillis = STORAGE_REQUEST_TIMEOUT_MS
                }
            }
        }
    }

    private suspend fun closeClientSafely(client: SupabaseClient) {
        try {
            client.close()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
    }

    private suspend fun <T> withClient(
        url: String,
        key: String,
        block: suspend (SupabaseClient) -> T
    ): T {
        val (cleanUrl, cleanKey) = validateCredentials(url, key)

        var clientToCloseBeforeBlock: SupabaseClient? = null
        val entry: ManagedClient = clientMutex.withLock {
            val existing = currentClient
            if (existing != null && existing.url == cleanUrl && existing.key == cleanKey) {
                existing.activeRequests++
                existing
            } else {
                val newSupabaseClient = buildSupabaseClient(cleanUrl, cleanKey)
                if (existing != null) {
                    existing.retired = true
                    if (existing.activeRequests == 0 && !existing.closed) {
                        existing.closed = true
                        clientToCloseBeforeBlock = existing.client
                    }
                }
                val created = ManagedClient(
                    url = cleanUrl,
                    key = cleanKey,
                    client = newSupabaseClient,
                    activeRequests = 1
                )
                currentClient = created
                created
            }
        }

        return try {
            if (clientToCloseBeforeBlock != null) {
                withContext(NonCancellable) {
                    closeClientSafely(clientToCloseBeforeBlock)
                }
            }
            block(entry.client)
        } finally {
            withContext(NonCancellable) {
                var clientToCloseAfterBlock: SupabaseClient? = null
                clientMutex.withLock {
                    entry.activeRequests = (entry.activeRequests - 1).coerceAtLeast(0)
                    if (entry.retired && entry.activeRequests == 0 && !entry.closed) {
                        entry.closed = true
                        clientToCloseAfterBlock = entry.client
                    }
                }
                if (clientToCloseAfterBlock != null) {
                    closeClientSafely(clientToCloseAfterBlock)
                }
            }
        }
    }

    private suspend inline fun <T> executeWithClient(
        url: String,
        key: String,
        contextMessage: String? = null,
        crossinline block: suspend (SupabaseClient) -> T
    ): Result<T> = withContext(Dispatchers.IO) {
        try {
            val result = withClient(url, key) { client ->
                block(client)
            }
            Result.success(result)
        } catch (e: CancellationException) {
            throw e
        } catch (e: RestException) {
            val rawBody = readResponseBodySafely(e)
            Result.failure(formatRestException(e, rawBody, contextMessage))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun readResponseBodySafely(e: RestException): String {
        return try {
            e.response.bodyAsText()
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Exception) {
            ""
        }
    }

    private fun formatRestException(
        e: RestException,
        rawBody: String,
        contextMessage: String? = null
    ): Exception {
        val statusCode = e.statusCode.takeIf { it > 0 } ?: e.response.status.value
        val parts = buildList {
            if (!contextMessage.isNullOrBlank()) add(contextMessage)
            add("HTTP $statusCode")
            if (e is PostgrestRestException) {
                val msg = e.error.takeIf { it.isNotBlank() && it != "Unknown error" }
                if (msg != null) add(msg)
                e.code?.takeIf { it.isNotBlank() }?.let { add("code=$it") }
                e.details?.let { add("details=$it") }
                e.hint?.takeIf { it.isNotBlank() }?.let { add("hint=$it") }
                if (e.error == "Unknown error" && rawBody.isNotBlank()) add(rawBody)
            } else {
                val err = e.error.takeIf { it.isNotBlank() && it != "Unknown error" }
                if (err != null) add(err)
                val desc = e.description?.takeIf { it.isNotBlank() }
                if (desc != null) add(desc)
                if ((e.error == "Unknown error" || desc == null) && rawBody.isNotBlank()) {
                    add(rawBody)
                }
            }
        }
        return Exception(parts.joinToString(" | "), e)
    }

    private fun normalizeStoragePath(storagePath: String): String {
        val cleanPath = storagePath.trim().trimStart('/')
        val segments = cleanPath.split('/').filter { it.isNotEmpty() }
        if (cleanPath.isBlank() || segments.isEmpty()) {
            throw IllegalArgumentException("Ruta de almacenamiento inválida")
        }
        return segments.joinToString("/")
    }

    private fun isStorageObjectNotFound(e: RestException, rawBody: String): Boolean {
        val statusCode = e.statusCode.takeIf { it > 0 } ?: e.response.status.value
        if (statusCode == HttpStatusCode.NotFound.value || e.response.status == HttpStatusCode.NotFound) {
            return true
        }
        if (statusCode == HttpStatusCode.BadRequest.value || e.response.status == HttpStatusCode.BadRequest) {
            val combinedText = listOfNotNull(e.error, e.description, e.message, rawBody)
                .joinToString("\n")
            return isStorageObjectNotFoundBody(combinedText)
        }
        return false
    }

    private fun isStorageObjectNotFoundBody(body: String): Boolean {
        return body.isNotBlank() && (
            body.contains("Object not found", ignoreCase = true) ||
                body.contains("not_found", ignoreCase = true) ||
                body.contains("NoSuchKey", ignoreCase = true) ||
                body.contains("\"statusCode\":\"404\"") ||
                body.contains("\"statusCode\": \"404\"")
            )
    }

    private suspend inline fun <reified T> fetchAllPaged(
        client: SupabaseClient,
        table: String,
        timestampColumn: String,
        sinceTimestamp: Long,
        pageSize: Int = PAGE_SIZE
    ): List<T> {
        val allResults = mutableListOf<T>()
        var offset = 0L

        while (true) {
            val page = client.from(table).select {
                if (sinceTimestamp > 0L) {
                    filter {
                        gt(timestampColumn, sinceTimestamp)
                    }
                }
                order(column = timestampColumn, order = Order.ASCENDING)
                order(column = "id", order = Order.ASCENDING)
                range(from = offset, to = offset + pageSize - 1)
            }.decodeList<T>()

            if (page.isEmpty()) {
                break
            }
            allResults.addAll(page)
            offset += page.size
        }
        return allResults
    }

    private suspend inline fun <reified T : Any> pushInChunks(
        client: SupabaseClient,
        table: String,
        items: List<T>,
        chunkSize: Int = UPSERT_CHUNK_SIZE
    ) {
        for (chunk in items.chunked(chunkSize)) {
            client.from(table).upsert(chunk)
        }
    }

    override suspend fun testConnection(url: String, key: String): Result<Boolean> = withContext(Dispatchers.IO) {
        var client: SupabaseClient? = null
        try {
            val (cleanUrl, cleanKey) = validateCredentials(url, key)
            client = buildSupabaseClient(cleanUrl, cleanKey)
            client.from("products").select {
                limit(1)
            }
            Result.success(true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: RestException) {
            val rawBody = readResponseBodySafely(e)
            Result.failure(formatRestException(e, rawBody, "Error de conexión"))
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            if (client != null) {
                withContext(NonCancellable) {
                    closeClientSafely(client)
                }
            }
        }
    }

    override suspend fun pushProducts(
        url: String,
        key: String,
        products: List<ProductDto>
    ): Result<Unit> {
        if (products.isEmpty()) return Result.success(Unit)
        return executeWithClient(url, key, "Error al subir datos a products") { client ->
            pushInChunks(client, "products", products)
        }
    }

    override suspend fun pullProducts(
        url: String,
        key: String,
        sinceTimestamp: Long
    ): Result<List<ProductDto>> = executeWithClient(url, key, "Error al descargar products") { client ->
        fetchAllPaged(client, "products", "updated_at", sinceTimestamp)
    }

    override suspend fun pushCustomers(
        url: String,
        key: String,
        customers: List<CustomerDto>
    ): Result<Unit> {
        if (customers.isEmpty()) return Result.success(Unit)
        return executeWithClient(url, key, "Error al subir datos a customers") { client ->
            pushInChunks(client, "customers", customers)
        }
    }

    override suspend fun pullCustomers(
        url: String,
        key: String,
        sinceTimestamp: Long
    ): Result<List<CustomerDto>> = executeWithClient(url, key, "Error al descargar customers") { client ->
        fetchAllPaged(client, "customers", "updated_at", sinceTimestamp)
    }

    override suspend fun pushCustomerPayments(
        url: String,
        key: String,
        payments: List<CustomerPaymentDto>
    ): Result<Unit> {
        if (payments.isEmpty()) return Result.success(Unit)
        return executeWithClient(url, key, "Error al subir datos a customer_payments") { client ->
            pushInChunks(client, "customer_payments", payments)
        }
    }

    override suspend fun pullCustomerPayments(
        url: String,
        key: String,
        sinceTimestamp: Long
    ): Result<List<CustomerPaymentDto>> = executeWithClient(url, key, "Error al descargar customer_payments") { client ->
        fetchAllPaged(client, "customer_payments", "created_at", sinceTimestamp)
    }

    override suspend fun pushCashiers(
        url: String,
        key: String,
        cashiers: List<CashierDto>
    ): Result<Unit> {
        if (cashiers.isEmpty()) return Result.success(Unit)
        return executeWithClient(url, key, "Error al subir datos a cashiers") { client ->
            pushInChunks(client, "cashiers", cashiers)
        }
    }

    override suspend fun pullCashiers(
        url: String,
        key: String,
        sinceTimestamp: Long
    ): Result<List<CashierDto>> = executeWithClient(url, key, "Error al descargar cashiers") { client ->
        fetchAllPaged(client, "cashiers", "updated_at", sinceTimestamp)
    }

    override suspend fun pushShifts(
        url: String,
        key: String,
        shifts: List<ShiftDto>
    ): Result<Unit> {
        if (shifts.isEmpty()) return Result.success(Unit)
        return executeWithClient(url, key, "Error al subir datos a shifts") { client ->
            pushInChunks(client, "shifts", shifts)
        }
    }

    override suspend fun pullShifts(
        url: String,
        key: String,
        sinceTimestamp: Long
    ): Result<List<ShiftDto>> = executeWithClient(url, key, "Error al descargar shifts") { client ->
        fetchAllPaged(client, "shifts", "updated_at", sinceTimestamp)
    }

    override suspend fun pushCashMovements(
        url: String,
        key: String,
        movements: List<CashMovementDto>
    ): Result<Unit> {
        if (movements.isEmpty()) return Result.success(Unit)
        return executeWithClient(url, key, "Error al subir datos a cash_movements") { client ->
            pushInChunks(client, "cash_movements", movements)
        }
    }

    override suspend fun pullCashMovements(
        url: String,
        key: String,
        sinceTimestamp: Long
    ): Result<List<CashMovementDto>> = executeWithClient(url, key, "Error al descargar cash_movements") { client ->
        fetchAllPaged(client, "cash_movements", "created_at", sinceTimestamp)
    }

    override suspend fun pushSales(
        url: String,
        key: String,
        sales: List<SaleDto>
    ): Result<Unit> {
        if (sales.isEmpty()) return Result.success(Unit)
        return executeWithClient(url, key, "Error al subir datos a sales") { client ->
            pushInChunks(client, "sales", sales)
        }
    }

    override suspend fun pullSales(
        url: String,
        key: String,
        sinceTimestamp: Long
    ): Result<List<SaleDto>> = executeWithClient(url, key, "Error al descargar sales") { client ->
        fetchAllPaged(client, "sales", "updated_at", sinceTimestamp)
    }

    override suspend fun pushSaleItems(
        url: String,
        key: String,
        items: List<SaleItemDto>
    ): Result<Unit> {
        if (items.isEmpty()) return Result.success(Unit)
        return executeWithClient(url, key, "Error al subir datos a sale_items") { client ->
            pushInChunks(client, "sale_items", items)
        }
    }

    override suspend fun pullSaleItems(
        url: String,
        key: String,
        sinceTimestamp: Long
    ): Result<List<SaleItemDto>> = executeWithClient(url, key, "Error al descargar sale_items") { client ->
        fetchAllPaged(client, "sale_items", "created_at", sinceTimestamp)
    }

    override suspend fun pushAguinaldos(
        url: String,
        key: String,
        aguinaldos: List<AguinaldoDto>
    ): Result<Unit> {
        if (aguinaldos.isEmpty()) return Result.success(Unit)
        return executeWithClient(url, key, "Error al subir datos a aguinaldos") { client ->
            pushInChunks(client, "aguinaldos", aguinaldos)
        }
    }

    override suspend fun pullAguinaldos(
        url: String,
        key: String,
        sinceTimestamp: Long
    ): Result<List<AguinaldoDto>> = executeWithClient(url, key, "Error al descargar aguinaldos") { client ->
        fetchAllPaged(client, "aguinaldos", "updated_at", sinceTimestamp)
    }

    override suspend fun pushAguinaldoItems(
        url: String,
        key: String,
        items: List<AguinaldoItemDto>
    ): Result<Unit> {
        if (items.isEmpty()) return Result.success(Unit)
        return executeWithClient(url, key, "Error al subir datos a aguinaldo_items") { client ->
            pushInChunks(client, "aguinaldo_items", items)
        }
    }

    override suspend fun pullAguinaldoItems(
        url: String,
        key: String,
        sinceTimestamp: Long
    ): Result<List<AguinaldoItemDto>> = executeWithClient(url, key, "Error al descargar aguinaldo_items") { client ->
        fetchAllPaged(client, "aguinaldo_items", "updated_at", sinceTimestamp)
    }

    override suspend fun pushAguinaldoPictures(
        url: String,
        key: String,
        pictures: List<AguinaldoPictureDto>
    ): Result<Unit> {
        if (pictures.isEmpty()) return Result.success(Unit)
        return executeWithClient(url, key, "Error al subir datos a $AGUINALDO_PICTURES_TABLE") { client ->
            pushInChunks(client, AGUINALDO_PICTURES_TABLE, pictures)
        }
    }

    override suspend fun pullAguinaldoPictures(
        url: String,
        key: String,
        sinceTimestamp: Long
    ): Result<List<AguinaldoPictureDto>> = executeWithClient(url, key, "Error al descargar $AGUINALDO_PICTURES_TABLE") { client ->
        fetchAllPaged(client, AGUINALDO_PICTURES_TABLE, "updated_at", sinceTimestamp)
    }

    override suspend fun uploadAguinaldoPictureObject(
        url: String,
        key: String,
        storagePath: String,
        bytes: ByteArray,
        mimeType: String
    ): Result<Unit> {
        if (bytes.isEmpty()) {
            return Result.failure(IllegalArgumentException("Los bytes de la imagen están vacíos"))
        }
        val cleanPath = runCatching { normalizeStoragePath(storagePath) }.getOrElse {
            return Result.failure(it)
        }
        val parsedContentType = if (mimeType.isBlank()) {
            ContentType.Image.JPEG
        } else {
            runCatching { ContentType.parse(mimeType) }.getOrDefault(ContentType.Image.JPEG)
        }

        return executeWithClient(url, key, "Error al subir imagen ($cleanPath)") { client ->
            client.storage.from(AGUINALDO_PICTURES_BUCKET).upload(path = cleanPath, data = bytes) {
                upsert = true
                contentType = parsedContentType
            }.let { }
        }
    }

    override suspend fun downloadAguinaldoPictureObject(
        url: String,
        key: String,
        storagePath: String
    ): Result<ByteArray> {
        val cleanPath = runCatching { normalizeStoragePath(storagePath) }.getOrElse {
            return Result.failure(it)
        }
        return executeWithClient(url, key, "Error al descargar imagen ($cleanPath)") { client ->
            client.storage.from(AGUINALDO_PICTURES_BUCKET).downloadAuthenticated(path = cleanPath)
        }
    }

    override suspend fun deleteAguinaldoPictureObject(
        url: String,
        key: String,
        storagePath: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val cleanPath = normalizeStoragePath(storagePath)
            withClient(url, key) { client ->
                client.storage.from(AGUINALDO_PICTURES_BUCKET).delete(listOf(cleanPath))
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: RestException) {
            val rawBody = readResponseBodySafely(e)
            if (isStorageObjectNotFound(e, rawBody)) {
                Result.success(Unit)
            } else {
                Result.failure(
                    formatRestException(
                        e,
                        rawBody,
                        "Error al eliminar imagen ($storagePath)"
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun pushStoreSettings(
        url: String,
        key: String,
        settings: StoreSettingsDto
    ): Result<Unit> = executeWithClient(url, key, "Fallo al sincronizar ajustes de negocio") { client ->
        client.from("store_settings").upsert(settings).let { }
    }

    override suspend fun pullStoreSettings(
        url: String,
        key: String
    ): Result<StoreSettingsDto?> = executeWithClient(url, key, "Fallo al descargar ajustes de negocio") { client ->
        client.from("store_settings").select {
            filter {
                eq("id", "default")
            }
            limit(1)
        }.decodeList<StoreSettingsDto>().firstOrNull()
    }

    override suspend fun deleteRemoteProduct(
        url: String,
        key: String,
        id: String
    ): Result<Unit> = executeWithClient(url, key, "Error al borrar producto remoto") { client ->
        client.from("products").delete {
            filter {
                eq("id", id)
            }
        }.let { }
    }

    override suspend fun deleteRemoteCustomer(
        url: String,
        key: String,
        id: String
    ): Result<Unit> = executeWithClient(url, key, "Error al borrar cliente remoto") { client ->
        client.from("customers").delete {
            filter {
                eq("id", id)
            }
        }.let { }
    }

    override suspend fun deleteRemoteCustomerPayment(
        url: String,
        key: String,
        id: String
    ): Result<Unit> = executeWithClient(url, key, "Error al borrar abono remoto") { client ->
        client.from("customer_payments").delete {
            filter {
                eq("id", id)
            }
        }.let { }
    }

    override suspend fun pushDeletedRecords(
        url: String,
        key: String,
        records: List<DeletedRecordDto>
    ): Result<Unit> {
        if (records.isEmpty()) return Result.success(Unit)
        return executeWithClient(url, key, "Error al subir datos a deleted_records") { client ->
            pushInChunks(client, "deleted_records", records)
        }
    }

    override suspend fun pullDeletedRecords(
        url: String,
        key: String,
        sinceTimestamp: Long
    ): Result<List<DeletedRecordDto>> = executeWithClient(url, key, "Error al descargar deleted_records") { client ->
        fetchAllPaged(client, "deleted_records", "deleted_at", sinceTimestamp)
    }

    override suspend fun fetchRemoteAuditLogs(
        url: String,
        key: String,
        limit: Int
    ): Result<List<RemoteAuditLogDto>> = executeWithClient(url, key) { client ->
        client.from("remote_audit_logs").select {
            order(column = "created_at", order = Order.DESCENDING)
            limit(limit.toLong())
        }.decodeList<RemoteAuditLogDto>()
    }
}
