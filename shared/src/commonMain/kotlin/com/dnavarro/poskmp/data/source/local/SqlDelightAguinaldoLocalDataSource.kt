package com.dnavarro.poskmp.data.source.local

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.dnavarro.poskmp.db.Aguinaldo_items
import com.dnavarro.poskmp.db.Aguinaldos
import com.dnavarro.poskmp.db.AppDatabase
import com.dnavarro.poskmp.domain.model.Aguinaldo
import com.dnavarro.poskmp.domain.model.AguinaldoItem
import com.dnavarro.poskmp.domain.model.AguinaldoPriceTier
import com.dnavarro.poskmp.util.currentTimeMillis
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext

class SqlDelightAguinaldoLocalDataSource(
    database: AppDatabase
) : AguinaldoLocalDataSource {

    private val queries = database.appDatabaseQueries

    override fun observeActiveAguinaldos(): Flow<List<Aguinaldo>> {
        val parentsFlow = queries.selectActiveAguinaldos()
            .asFlow()
            .mapToList(Dispatchers.IO)
        val itemsFlow = queries.selectActiveAguinaldoItems()
            .asFlow()
            .mapToList(Dispatchers.IO)

        return combine(parentsFlow, itemsFlow) { parents, items ->
            val itemsByParentId = items.groupBy { it.aguinaldo_id }
            parents.map { parent ->
                parent.toDomain(itemsByParentId[parent.id].orEmpty().map { it.toDomain() })
            }
        }
    }

    override suspend fun getAguinaldoById(id: String): Aguinaldo? = withContext(Dispatchers.IO) {
        val parent = queries.selectAguinaldoById(id).executeAsOneOrNull() ?: return@withContext null
        val items = queries.selectActiveItemsByAguinaldoId(id).executeAsList().map { it.toDomain() }
        parent.toDomain(items)
    }

    override suspend fun saveAguinaldo(aguinaldo: Aguinaldo): Aguinaldo = withContext(Dispatchers.IO) {
        val cleanName = aguinaldo.name.trim()
        val now = currentTimeMillis()

        queries.transactionWithResult {
            val existingParent = queries.selectAguinaldoById(aguinaldo.id).executeAsOneOrNull()
            val existingItems = queries.selectAllItemsByAguinaldoId(aguinaldo.id).executeAsList()
            val maxExistingUpdatedAt = maxOf(
                existingParent?.updated_at ?: 0L,
                existingItems.maxOfOrNull { it.updated_at } ?: 0L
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
            val incomingIds = aguinaldo.items.map { it.id }.toHashSet()

            for ((id, _, _, _, _, _, activo, _, updated_at) in existingItems) {
                if (activo == 1L && !incomingIds.contains(id)) {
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

            aguinaldo.copy(
                name = cleanName,
                isActive = true,
                createdAt = parentCreatedAt,
                updatedAt = parentUpdatedAt,
                items = savedItems
            )
        }
    }

    override suspend fun softDeleteAguinaldo(id: String, updatedAt: Long) {
        withContext(Dispatchers.IO) {
            queries.transaction {
                val existingParent = queries.selectAguinaldoById(id).executeAsOneOrNull() ?: return@transaction
                val existingItems = queries.selectAllItemsByAguinaldoId(id).executeAsList()
                val maxExistingUpdatedAt = maxOf(
                    existingParent.updated_at,
                    existingItems.maxOfOrNull { it.updated_at } ?: 0L
                )
                val effectiveUpdatedAt = maxOf(updatedAt, maxExistingUpdatedAt + 1L)

                queries.softDeleteItemsByAguinaldoId(
                    updated_at = effectiveUpdatedAt,
                    aguinaldo_id = id
                )
                queries.softDeleteAguinaldo(
                    updated_at = effectiveUpdatedAt,
                    id = id
                )
            }
        }
    }

    private fun Aguinaldos.toDomain(items: List<AguinaldoItem>): Aguinaldo = Aguinaldo(
        id = id,
        name = nombre,
        laborCost = mano_obra,
        isActive = activo == 1L,
        createdAt = created_at,
        updatedAt = updated_at,
        items = items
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
}
