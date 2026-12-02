package com.dnavarro.poskmp.domain.usecase

import com.dnavarro.poskmp.data.AguinaldoRepository

class DeleteAguinaldoUseCase(
    private val aguinaldoRepository: AguinaldoRepository
) {
    suspend operator fun invoke(id: String): Result<Unit> {
        if (id.isBlank()) {
            return Result.failure(IllegalArgumentException("El identificador del aguinaldo es inválido"))
        }
        return try {
            aguinaldoRepository.deleteAguinaldo(id)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
