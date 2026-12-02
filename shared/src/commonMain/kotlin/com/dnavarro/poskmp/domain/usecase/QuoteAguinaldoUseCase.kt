package com.dnavarro.poskmp.domain.usecase

import com.dnavarro.poskmp.domain.model.AguinaldoQuote
import com.dnavarro.poskmp.domain.model.ComputedAguinaldo
import com.dnavarro.poskmp.domain.pricing.AguinaldoCalculator

class QuoteAguinaldoUseCase {
    operator fun invoke(computed: ComputedAguinaldo, quantity: Int): Result<AguinaldoQuote> {
        if (quantity <= 0) {
            return Result.failure(IllegalArgumentException("La cantidad de aguinaldos debe ser mayor a 0"))
        }
        return Result.success(AguinaldoCalculator.quote(computed, quantity))
    }
}
