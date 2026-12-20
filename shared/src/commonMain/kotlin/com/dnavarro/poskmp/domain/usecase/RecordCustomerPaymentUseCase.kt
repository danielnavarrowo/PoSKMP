package com.dnavarro.poskmp.domain.usecase

import com.dnavarro.poskmp.data.CustomerRepository
import com.dnavarro.poskmp.domain.model.CustomerPayment
import com.dnavarro.poskmp.util.MonetaryBounds
import com.dnavarro.poskmp.util.currentTimeMillis
import com.dnavarro.poskmp.util.generateUUID
import kotlin.math.roundToLong

class RecordCustomerPaymentUseCase(
    private val customerRepository: CustomerRepository
) {
    suspend operator fun invoke(
        customerId: String,
        monto: Double,
        metodoPago: String = "EFECTIVO",
        notas: String = ""
    ): Result<CustomerPayment> {
        if (customerId.isBlank()) {
            return Result.failure(IllegalArgumentException("El ID del cliente no es válido"))
        }
        MonetaryBounds.validateMonetaryValue(monto, "El monto del abono")?.let { error ->
            return Result.failure(IllegalArgumentException(error))
        }
        if (monto <= 0.0) {
            return Result.failure(IllegalArgumentException("El monto del abono debe ser mayor a 0"))
        }

        val customer = customerRepository.getCustomerById(customerId)
            ?: return Result.failure(IllegalArgumentException("Cliente no encontrado"))
        val debtCents = (customer.saldoDeudor * 100.0).roundToLong().coerceAtLeast(0L)
        if (debtCents <= 0L) {
            return Result.failure(IllegalStateException("El cliente no tiene saldo deudor pendiente."))
        }
        val appliedCents = minOf((monto * 100.0).roundToLong(), debtCents)
        val appliedAmount = appliedCents / 100.0

        val payment = CustomerPayment(
            id = generateUUID(),
            customerId = customerId,
            monto = appliedAmount,
            metodoPago = metodoPago,
            notas = notas.trim(),
            createdAt = currentTimeMillis(),
            syncState = "PENDING_INSERT"
        )

        customerRepository.recordCustomerPayment(payment)
        return Result.success(payment)
    }

    suspend fun deletePayment(paymentId: String) {
        customerRepository.deleteCustomerPayment(paymentId)
    }
}
