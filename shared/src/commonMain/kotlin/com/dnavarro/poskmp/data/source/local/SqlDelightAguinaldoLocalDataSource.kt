package com.dnavarro.poskmp.data.source.local

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.dnavarro.poskmp.db.Aguinaldo_items
import com.dnavarro.poskmp.db.Aguinaldo_pictures
import com.dnavarro.poskmp.db.Aguinaldos
import com.dnavarro.poskmp.db.AppDatabase
import com.dnavarro.poskmp.domain.model.Aguinaldo
import com.dnavarro.poskmp.domain.model.AguinaldoItem
import com.dnavarro.poskmp.domain.model.AguinaldoPicture
import com.dnavarro.poskmp.domain.model.AguinaldoPriceTier
import com.dnavarro.poskmp.domain.model.MAX_AGUINALDO_PICTURES
import com.dnavarro.poskmp.domain.model.MAX_AGUINALDO_PICTURE_BYTES
import com.dnavarro.poskmp.util.currentTimeMillis
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext

class SqlDelightAguinaldoLocalDataSource(
    database: AppDatabase,
    private val pictureFileStore: AguinaldoPictureFileStore = createAguinaldoPictureFileStore()
) : AguinaldoLocalDataSource {

    private val queries = database.appDatabaseQueries

    override fun observeActiveAguinaldos(): Flow<List<Aguinaldo>> {
        val parentsFlow = queries.selectActiveAguinaldos()
            .asFlow()
            .mapToList(Dispatchers.IO)
        val itemsFlow = queries.selectActiveAguinaldoItems()
            .asFlow()
            .mapToList(Dispatchers.IO)
        val picturesFlow = queries.selectActiveAguinaldoPictures()
            .asFlow()
            .mapToList(Dispatchers.IO)

        return combine(parentsFlow, itemsFlow, picturesFlow) { parents, items, pictures ->
            val itemsByParentId = items.groupBy { it.aguinaldo_id }
            val picturesByParentId = pictures.groupBy { it.aguinaldo_id }
            parents.map { parent ->
                parent.toDomain(
                    items = itemsByParentId[parent.id].orEmpty().map { it.toDomain() },
                    pictures = picturesByParentId[parent.id].orEmpty().map { it.toDomain() }
                )
            }
        }
    }

    override suspend fun getAguinaldoById(id: String): Aguinaldo? = withContext(Dispatchers.IO) {
        val parent = queries.selectAguinaldoById(id).executeAsOneOrNull() ?: return@withContext null
        val items = queries.selectActiveItemsByAguinaldoId(id).executeAsList().map { it.toDomain() }
        val pictures = queries.selectActivePicturesByAguinaldoId(id).executeAsList().map { it.toDomain() }
        parent.toDomain(items, pictures)
    }

    override suspend fun saveAguinaldo(
        aguinaldo: Aguinaldo,
        pendingPictureBytes: Map<String, ByteArray>
    ): Aguinaldo = withContext(Dispatchers.IO) {
        val cleanName = aguinaldo.name.trim()
        val activePictures = aguinaldo.pictures.filter { it.isActive }
        require(activePictures.size <= MAX_AGUINALDO_PICTURES) {
            "Máximo $MAX_AGUINALDO_PICTURES imágenes por aguinaldo"
        }

        val preExistingPicturesById = queries.selectAllPicturesByAguinaldoId(aguinaldo.id)
            .executeAsList()
            .associateBy { it.id }

        val writtenFiles = mutableListOf<Pair<String, String>>()
        val savedPathsByPictureId = LinkedHashMap<String, String>()

        try {
            for ((id, _, storagePath) in activePictures) {
                if (preExistingPicturesById[id] == null) {
                    val bytes = pendingPictureBytes[id]
                    require(bytes != null && bytes.isNotEmpty()) {
                        "Faltan los bytes de la imagen nueva ($id)"
                    }
                    require(bytes.size.toLong() <= MAX_AGUINALDO_PICTURE_BYTES) {
                        "La imagen excede el límite máximo de 5 MB"
                    }
                    val savedPath = pictureFileStore.savePicture(storagePath, bytes)
                    writtenFiles.add(storagePath to savedPath)
                    savedPathsByPictureId[id] = savedPath
                }
            }
        } catch (t: Throwable) {
            cleanupWrittenFiles(writtenFiles)
            throw t
        }

        val now = currentTimeMillis()
        val filesToDeleteAfterCommit = mutableListOf<Pair<String, String?>>()

        val savedAguinaldo: Aguinaldo = try {
            queries.transactionWithResult {
                val existingParent = queries.selectAguinaldoById(aguinaldo.id).executeAsOneOrNull()
                val existingItems = queries.selectAllItemsByAguinaldoId(aguinaldo.id).executeAsList()
                val existingPictures = queries.selectAllPicturesByAguinaldoId(aguinaldo.id).executeAsList()
                val maxExistingUpdatedAt = maxOf(
                    existingParent?.updated_at ?: 0L,
                    existingItems.maxOfOrNull { it.updated_at } ?: 0L,
                    existingPictures.maxOfOrNull { it.updated_at } ?: 0L
                )
                val parentUpdatedAt = maxOf(now, maxExistingUpdatedAt + 1L)
                val parentCreatedAt = existingParent?.created_at?.takeIf { it > 0L }
                    ?: aguinaldo.createdAt.takeIf { it > 0L }
                    ?: parentUpdatedAt
                val parentSyncState = if (existingParent == null || existingParent.sync_state == "PENDING_INSERT") {
                    "PENDING_INSERT"
                } else {
                    "PENDING_UPDATE"
                }

                queries.insertAguinaldo(
                    id = aguinaldo.id,
                    nombre = cleanName,
                    mano_obra = aguinaldo.laborCost,
                    activo = 1L,
                    created_at = parentCreatedAt,
                    updated_at = parentUpdatedAt,
                    sync_state = parentSyncState
                )

                val existingItemsById = existingItems.associateBy { it.id }
                val incomingItemIds = aguinaldo.items.map { it.id }.toHashSet()

                for ((id, _, _, _, _, _, activo, _, updated_at) in existingItems) {
                    if (activo == 1L && !incomingItemIds.contains(id)) {
                        queries.softDeleteAguinaldoItem(
                            updated_at = maxOf(parentUpdatedAt, updated_at + 1L),
                            id = id
                        )
                    }
                }

                val savedItems = aguinaldo.items.mapIndexed { index, item ->
                    val existingItem = existingItemsById[item.id]
                    val itemUpdatedAt = maxOf(parentUpdatedAt, (existingItem?.updated_at ?: 0L) + 1L)
                    val itemCreatedAt = existingItem?.created_at?.takeIf { it > 0L }
                        ?: item.createdAt.takeIf { it > 0L }
                        ?: itemUpdatedAt
                    val itemSyncState = if (existingItem == null || existingItem.sync_state == "PENDING_INSERT") {
                        "PENDING_INSERT"
                    } else {
                        "PENDING_UPDATE"
                    }

                    queries.insertAguinaldoItem(
                        id = item.id,
                        aguinaldo_id = aguinaldo.id,
                        product_id = item.productId,
                        piezas = item.pieces,
                        tipo_precio = item.priceTier.name,
                        orden = index.toLong(),
                        activo = 1L,
                        created_at = itemCreatedAt,
                        updated_at = itemUpdatedAt,
                        sync_state = itemSyncState
                    )

                    item.copy(
                        aguinaldoId = aguinaldo.id,
                        sortOrder = index,
                        isActive = true,
                        createdAt = itemCreatedAt,
                        updatedAt = itemUpdatedAt
                    )
                }

                val existingPicturesById = existingPictures.associateBy { it.id }
                val incomingPictureIds = activePictures.map { it.id }.toHashSet()

                for ((id, _, storage_path, _, _, _, activo, _, updated_at, local_file_path) in existingPictures) {
                    if (activo == 1L && !incomingPictureIds.contains(id)) {
                        val deleteUpdatedAt = maxOf(parentUpdatedAt, updated_at + 1L)
                        queries.markAguinaldoPicturePendingDelete(
                            updated_at = deleteUpdatedAt,
                            id = id
                        )
                        filesToDeleteAfterCommit.add(storage_path to local_file_path)
                    }
                }

                val savedPictures = activePictures.mapIndexed { index, pic ->
                    val existingPic = existingPicturesById[pic.id]
                    if (existingPic == null) {
                        val savedPath = savedPathsByPictureId[pic.id]
                            ?: error("Missing saved local path for picture ${pic.id}")
                        val byteSize = pendingPictureBytes[pic.id]?.size?.toLong() ?: pic.fileSizeBytes
                        val picCreatedAt = pic.createdAt.takeIf { it > 0L } ?: parentUpdatedAt

                        queries.insertAguinaldoPicture(
                            id = pic.id,
                            aguinaldo_id = aguinaldo.id,
                            storage_path = pic.storagePath,
                            mime_type = pic.mimeType,
                            file_size_bytes = byteSize,
                            orden = index.toLong(),
                            activo = 1L,
                            created_at = picCreatedAt,
                            updated_at = parentUpdatedAt,
                            local_file_path = savedPath,
                            sync_state = "PENDING_INSERT"
                        )

                        pic.copy(
                            aguinaldoId = aguinaldo.id,
                            fileSizeBytes = byteSize,
                            sortOrder = index,
                            isActive = true,
                            createdAt = picCreatedAt,
                            updatedAt = parentUpdatedAt,
                            localFilePath = savedPath
                        )
                    } else {
                        val sortOrderChanged = existingPic.orden.toInt() != index || existingPic.activo != 1L
                        val picUpdatedAt = if (sortOrderChanged) {
                            maxOf(parentUpdatedAt, existingPic.updated_at + 1L)
                        } else {
                            existingPic.updated_at
                        }
                        val picSyncState = if (sortOrderChanged) {
                            if (existingPic.sync_state == "PENDING_INSERT") "PENDING_INSERT" else "PENDING_UPDATE"
                        } else {
                            existingPic.sync_state
                        }
                        val picCreatedAt = existingPic.created_at.takeIf { it > 0L }
                            ?: pic.createdAt.takeIf { it > 0L }
                            ?: parentUpdatedAt
                        val preservedLocalPath = existingPic.local_file_path ?: pic.localFilePath

                        queries.insertAguinaldoPicture(
                            id = existingPic.id,
                            aguinaldo_id = aguinaldo.id,
                            storage_path = existingPic.storage_path,
                            mime_type = existingPic.mime_type,
                            file_size_bytes = existingPic.file_size_bytes,
                            orden = index.toLong(),
                            activo = 1L,
                            created_at = picCreatedAt,
                            updated_at = picUpdatedAt,
                            local_file_path = preservedLocalPath,
                            sync_state = picSyncState
                        )

                        pic.copy(
                            id = existingPic.id,
                            aguinaldoId = aguinaldo.id,
                            storagePath = existingPic.storage_path,
                            mimeType = existingPic.mime_type,
                            fileSizeBytes = existingPic.file_size_bytes,
                            sortOrder = index,
                            isActive = true,
                            createdAt = picCreatedAt,
                            updatedAt = picUpdatedAt,
                            localFilePath = preservedLocalPath
                        )
                    }
                }

                aguinaldo.copy(
                    name = cleanName,
                    isActive = true,
                    createdAt = parentCreatedAt,
                    updatedAt = parentUpdatedAt,
                    items = savedItems,
                    pictures = savedPictures
                )
            }
        } catch (t: Throwable) {
            cleanupWrittenFiles(writtenFiles)
            throw t
        }

        for ((storagePath, localPath) in filesToDeleteAfterCommit) {
            try {
                pictureFileStore.deletePicture(storagePath, localPath)
            } catch (_: Exception) {}
        }

        savedAguinaldo
    }

    override suspend fun softDeleteAguinaldo(id: String, updatedAt: Long) {
        withContext(Dispatchers.IO) {
            val picturesToDelete = queries.transactionWithResult {
                val existingParent = queries.selectAguinaldoById(id).executeAsOneOrNull()
                    ?: return@transactionWithResult emptyList()
                val existingItems = queries.selectAllItemsByAguinaldoId(id).executeAsList()
                val existingPictures = queries.selectAllPicturesByAguinaldoId(id).executeAsList()
                val maxExistingUpdatedAt = maxOf(
                    existingParent.updated_at,
                    existingItems.maxOfOrNull { it.updated_at } ?: 0L,
                    existingPictures.maxOfOrNull { it.updated_at } ?: 0L
                )
                val effectiveUpdatedAt = maxOf(updatedAt, maxExistingUpdatedAt + 1L)

                queries.softDeleteItemsByAguinaldoId(
                    updated_at = effectiveUpdatedAt,
                    aguinaldo_id = id
                )
                queries.softDeletePicturesByAguinaldoId(
                    updated_at = effectiveUpdatedAt,
                    aguinaldo_id = id
                )
                queries.softDeleteAguinaldo(
                    updated_at = effectiveUpdatedAt,
                    id = id
                )

                existingPictures.map { it.storage_path to it.local_file_path }
            }

            for ((storagePath, localPath) in picturesToDelete) {
                try {
                    pictureFileStore.deletePicture(storagePath, localPath)
                } catch (_: Exception) {}
            }
        }
    }

    private suspend fun cleanupWrittenFiles(writtenFiles: List<Pair<String, String>>) {
        for ((storagePath, localPath) in writtenFiles) {
            try {
                pictureFileStore.deletePicture(storagePath, localPath)
            } catch (_: Exception) {}
        }
    }

    private fun Aguinaldos.toDomain(
        items: List<AguinaldoItem>,
        pictures: List<AguinaldoPicture>
    ): Aguinaldo = Aguinaldo(
        id = id,
        name = nombre,
        laborCost = mano_obra,
        isActive = activo == 1L,
        createdAt = created_at,
        updatedAt = updated_at,
        items = items,
        pictures = pictures
    )

    private fun Aguinaldo_items.toDomain(): AguinaldoItem = AguinaldoItem(
        id = id,
        aguinaldoId = aguinaldo_id,
        productId = product_id,
        pieces = piezas,
        priceTier = AguinaldoPriceTier.fromString(tipo_precio),
        sortOrder = orden.toInt(),
        isActive = activo == 1L,
        createdAt = created_at,
        updatedAt = updated_at
    )

    private fun Aguinaldo_pictures.toDomain(): AguinaldoPicture = AguinaldoPicture(
        id = id,
        aguinaldoId = aguinaldo_id,
        storagePath = storage_path,
        mimeType = mime_type,
        fileSizeBytes = file_size_bytes,
        sortOrder = orden.toInt(),
        isActive = activo == 1L,
        createdAt = created_at,
        updatedAt = updated_at,
        localFilePath = local_file_path
    )
}
