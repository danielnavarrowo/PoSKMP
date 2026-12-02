package com.dnavarro.poskmp.domain.pricing

import com.dnavarro.poskmp.db.Products
import com.dnavarro.poskmp.domain.model.Aguinaldo
import com.dnavarro.poskmp.domain.model.AguinaldoPriceTier
import com.dnavarro.poskmp.domain.model.AguinaldoQuote
import com.dnavarro.poskmp.domain.model.AguinaldoQuoteLine
import com.dnavarro.poskmp.domain.model.ComputedAguinaldo
import com.dnavarro.poskmp.domain.model.ComputedAguinaldoItem
import kotlin.math.ceil
import kotlin.math.round

object AguinaldoCalculator {

    private const val RELATIVE_FP_TOLERANCE = 1e-12

    fun round2(value: Double): Double {
        if (!value.isFinite()) return 0.0
        val rounded = round(value * 100.0) / 100.0
        return if (rounded == 0.0) 0.0 else rounded
    }

    fun round3(value: Double): Double {
        if (!value.isFinite()) return 0.0
        val rounded = round(value * 1000.0) / 1000.0
        return if (rounded == 0.0) 0.0 else rounded
    }

    fun compute(aguinaldo: Aguinaldo, productsById: Map<String, Products>): ComputedAguinaldo {
        val activeItems = aguinaldo.items
            .filter { it.isActive }
            .sortedWith(compareBy({ it.sortOrder }, { it.createdAt }, { it.id }))

        val computedItems = activeItems.map { item ->
            val product = productsById[item.productId]
            if (product == null) {
                ComputedAguinaldoItem(
                    item = item,
                    product = null,
                    productName = "Producto no disponible",
                    productPiecesPerPackage = 1.0,
                    effectiveUnitPackagePrice = 0.0,
                    effectiveUnitPackageCost = 0.0,
                    proportionalSalePrice = 0.0,
                    proportionalCost = 0.0,
                    isProductMissing = true,
                    isTierFallbackToRegular = false
                )
            } else {
                val effectivePiezas = if (product.piezas > 0.0 && product.piezas.isFinite()) {
                    product.piezas
                } else {
                    1.0
                }
                val pieces = if (item.pieces.isFinite()) item.pieces.coerceAtLeast(0.0) else 0.0
                val regularPrice = if (product.precio.isFinite()) product.precio else 0.0

                val (selectedPrice, isFallback) = when (item.priceTier) {
                    AguinaldoPriceTier.REGULAR -> regularPrice to false
                    AguinaldoPriceTier.WHOLESALE -> {
                        if (product.precio_mayoreo > 0.0 && product.precio_mayoreo.isFinite()) {
                            product.precio_mayoreo to false
                        } else {
                            regularPrice to true
                        }
                    }
                    AguinaldoPriceTier.DELIVERY -> {
                        if (product.precio_delivery > 0.0 && product.precio_delivery.isFinite()) {
                            product.precio_delivery to false
                        } else {
                            regularPrice to true
                        }
                    }
                }

                val unitCost = if (product.costo.isFinite()) product.costo else 0.0
                val proportionalSalePrice = round2((selectedPrice / effectivePiezas) * pieces)
                val proportionalCost = round2((unitCost / effectivePiezas) * pieces)

                ComputedAguinaldoItem(
                    item = item,
                    product = product,
                    productName = product.nombre,
                    productPiecesPerPackage = effectivePiezas,
                    effectiveUnitPackagePrice = round2(selectedPrice),
                    effectiveUnitPackageCost = round2(unitCost),
                    proportionalSalePrice = proportionalSalePrice,
                    proportionalCost = proportionalCost,
                    isProductMissing = false,
                    isTierFallbackToRegular = isFallback
                )
            }
        }

        val laborCost = round2(if (aguinaldo.laborCost.isFinite()) aguinaldo.laborCost.coerceAtLeast(0.0) else 0.0)
        val productsSubtotal = round2(computedItems.sumOf { it.proportionalSalePrice })
        val productsCost = round2(computedItems.sumOf { it.proportionalCost })
        val finalSalePrice = round2(productsSubtotal + laborCost)
        val totalCost = round2(productsCost + laborCost)
        val profit = round2(finalSalePrice - totalCost)

        return ComputedAguinaldo(
            aguinaldo = aguinaldo,
            items = computedItems,
            productsSubtotal = productsSubtotal,
            productsCost = productsCost,
            laborCost = laborCost,
            totalCost = totalCost,
            finalSalePrice = finalSalePrice,
            profit = profit
        )
    }

    fun quote(computed: ComputedAguinaldo, quantity: Int): AguinaldoQuote {
        val safeQuantity = quantity.coerceAtLeast(0)
        val lines = computed.items.map { ci ->
            val effectivePiezas = if (ci.productPiecesPerPackage > 0.0 && ci.productPiecesPerPackage.isFinite()) {
                ci.productPiecesPerPackage
            } else {
                1.0
            }
            val piecesPerAguinaldo = if (ci.item.pieces.isFinite()) ci.item.pieces.coerceAtLeast(0.0) else 0.0
            val rawTotalPieces = piecesPerAguinaldo * safeQuantity
            val totalPiecesRequired = round3(rawTotalPieces)

            val requiredPackages = if (ci.isProductMissing || rawTotalPieces <= 0.0) {
                0
            } else {
                val ratio = rawTotalPieces / effectivePiezas
                val tolerance = RELATIVE_FP_TOLERANCE * maxOf(1.0, ratio)
                val adjusted = if (ratio > tolerance) ratio - tolerance else ratio
                ceil(adjusted).toInt().coerceAtLeast(1)
            }

            val leftoverPieces = if (ci.isProductMissing) {
                0.0
            } else {
                round3((requiredPackages * effectivePiezas) - rawTotalPieces).coerceAtLeast(0.0)
            }

            AguinaldoQuoteLine(
                productName = ci.productName,
                piecesPerAguinaldo = piecesPerAguinaldo,
                totalPiecesRequired = totalPiecesRequired,
                productPiecesPerPackage = effectivePiezas,
                requiredPackages = requiredPackages,
                leftoverPieces = leftoverPieces,
                proportionalUnitSubtotal = ci.proportionalSalePrice
            )
        }

        val unitPrice = computed.finalSalePrice
        val totalAmount = round2(unitPrice * safeQuantity)
        val totalCost = round2(computed.totalCost * safeQuantity)
        val totalProfit = round2(totalAmount - totalCost)

        return AguinaldoQuote(
            aguinaldo = computed,
            quantity = safeQuantity,
            lines = lines,
            unitPrice = unitPrice,
            totalAmount = totalAmount,
            totalCost = totalCost,
            totalProfit = totalProfit
        )
    }
}
