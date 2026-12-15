package com.dnavarro.poskmp.data.source.local

import com.dnavarro.poskmp.domain.model.Aguinaldo
import kotlinx.coroutines.flow.Flow

interface AguinaldoLocalDataSource {
    fun observeActiveAguinaldos(): Flow<List<Aguinaldo>>
    suspend fun getAguinaldoById(id: String): Aguinaldo?
    suspend fun saveAguinaldo(
        aguinaldo: Aguinaldo,
        pendingPictureBytes: Map<String, ByteArray> = emptyMap()
    ): Aguinaldo
    suspend fun softDeleteAguinaldo(id: String, updatedAt: Long)
}
