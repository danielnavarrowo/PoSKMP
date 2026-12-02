package com.dnavarro.poskmp.domain.usecase

import com.dnavarro.poskmp.data.AguinaldoRepository
import com.dnavarro.poskmp.domain.model.Aguinaldo
import com.dnavarro.poskmp.domain.model.AguinaldoItem
import com.dnavarro.poskmp.domain.model.AguinaldoPriceTier
import com.dnavarro.poskmp.util.generateUUID

data class AguinaldoItemInput(
    val id: String? = null,
    val productId: String,
    val pieces: Double = 1.0,
    val priceTier: AguinaldoPriceTier = AguinaldoPriceTier.REGULAR
)

class SaveAguinaldoUseCase(
    private val aguinaldoRepository: AguinaldoRepository
) {
    suspend operator fun invoke(
        id: String? = null,
        name: String,
        laborCost: Double,
        items: List<AguinaldoItemInput>
    ): Result<Aguinaldo> {
        val cleanName = name.trim()
        if (cleanName.isBlank()) {
            return Result.failure(IllegalArgumentException("El nombre del aguinaldo es obligatorio"))
        }
        if (!laborCost.isFinite() || laborCost < 0.0) {
            return Result.failure(IllegalArgumentException("La mano de obra debe ser mayor o igual a 0"))
        }
        if (items.isEmpty()) {
            return Result.failure(IllegalArgumentException("Agrega al menos un producto al aguinaldo"))
        }

        val aguinaldoId = id?.takeIf { it.isNotBlank() } ?: generateUUID()
        val domainItems = mutableListOf<AguinaldoItem>()

        for ((index, itemInput) in items.withIndex()) {
            if (itemInput.productId.isBlank()) {
                return Result.failure(IllegalArgumentException("Todos los productos seleccionados deben ser válidos"))
            }
            if (!itemInput.pieces.isFinite() || itemInput.pieces <= 0.0) {
                return Result.failure(IllegalArgumentException("La cantidad de piezas debe ser mayor a 0"))
            }
            val itemId = itemInput.id?.takeIf { it.isNotBlank() } ?: generateUUID()
            domainItems.add(
                AguinaldoItem(
                    id = itemId,
                    aguinaldoId = aguinaldoId,
                    productId = itemInput.productId,
                    pieces = itemInput.pieces,
                    priceTier = itemInput.priceTier,
                    sortOrder = index,
                    isActive = true
                )
            )
        }

        return try {
            val saved = aguinaldoRepository.saveAguinaldo(
                Aguinaldo(
                    id = aguinaldoId,
                    name = cleanName,
                    laborCost = laborCost,
                    isActive = true,
                    items = domainItems
                )
            )
            Result.success(saved)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
