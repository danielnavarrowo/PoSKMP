package com.dnavarro.poskmp.domain.usecase

import com.dnavarro.poskmp.data.AguinaldoRepository
import com.dnavarro.poskmp.data.ProductRepository
import com.dnavarro.poskmp.domain.model.ComputedAguinaldo
import com.dnavarro.poskmp.domain.pricing.AguinaldoCalculator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class ObserveComputedAguinaldosUseCase(
    private val aguinaldoRepository: AguinaldoRepository,
    private val productRepository: ProductRepository
) {
    operator fun invoke(): Flow<List<ComputedAguinaldo>> {
        return combine(
            aguinaldoRepository.observeActiveAguinaldos(),
            productRepository.getAllProducts()
        ) { aguinaldos, products ->
            val productsById = products.associateBy { it.id }
            aguinaldos.map { aguinaldo ->
                AguinaldoCalculator.compute(aguinaldo, productsById)
            }
        }
    }
}
