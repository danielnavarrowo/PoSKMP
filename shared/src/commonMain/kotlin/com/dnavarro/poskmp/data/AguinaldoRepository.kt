package com.dnavarro.poskmp.data

import com.dnavarro.poskmp.domain.model.Aguinaldo
import kotlinx.coroutines.flow.Flow

interface AguinaldoRepository {
    fun observeActiveAguinaldos(): Flow<List<Aguinaldo>>
    suspend fun getAguinaldoById(id: String): Aguinaldo?
    suspend fun saveAguinaldo(
        aguinaldo: Aguinaldo,
        pendingPictureBytes: Map<String, ByteArray> = emptyMap()
    ): Aguinaldo
    suspend fun deleteAguinaldo(id: String)
}
