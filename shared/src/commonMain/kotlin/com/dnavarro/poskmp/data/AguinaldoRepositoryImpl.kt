package com.dnavarro.poskmp.data

import com.dnavarro.poskmp.data.source.local.AguinaldoLocalDataSource
import com.dnavarro.poskmp.domain.model.Aguinaldo
import com.dnavarro.poskmp.util.currentTimeMillis
import kotlinx.coroutines.flow.Flow

class AguinaldoRepositoryImpl(
    private val localDataSource: AguinaldoLocalDataSource
) : AguinaldoRepository {

    override fun observeActiveAguinaldos(): Flow<List<Aguinaldo>> =
        localDataSource.observeActiveAguinaldos()

    override suspend fun getAguinaldoById(id: String): Aguinaldo? =
        localDataSource.getAguinaldoById(id)

    override suspend fun saveAguinaldo(
        aguinaldo: Aguinaldo,
        pendingPictureBytes: Map<String, ByteArray>
    ): Aguinaldo = localDataSource.saveAguinaldo(aguinaldo, pendingPictureBytes)

    override suspend fun deleteAguinaldo(id: String) {
        localDataSource.softDeleteAguinaldo(id = id, updatedAt = currentTimeMillis())
    }
}
