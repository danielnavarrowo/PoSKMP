package com.dnavarro.poskmp.domain.usecase

import com.dnavarro.poskmp.data.ShiftRepository
import com.dnavarro.poskmp.domain.model.CashierShift
import com.dnavarro.poskmp.util.MonetaryBounds

class CloseShiftUseCase(
    private val shiftRepository: ShiftRepository
) {
    suspend operator fun invoke(shiftId: String, countedCash: Double, notes: String? = null): Result<CashierShift> {
        MonetaryBounds.validateMonetaryValue(countedCash, "El efectivo contado")?.let { error ->
            return Result.failure(IllegalArgumentException(error))
        }
        return shiftRepository.closeShift(shiftId, countedCash, notes)
    }
}
