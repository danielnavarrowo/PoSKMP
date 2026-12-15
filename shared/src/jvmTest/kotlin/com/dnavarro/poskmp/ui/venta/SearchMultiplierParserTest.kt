package com.dnavarro.poskmp.ui.venta

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SearchMultiplierParserTest {

    @Test
    fun parseMultiplierPrefix_validInputs() {
        assertEquals(
            ParsedMultiplierInput(3.0, ""),
            SearchMultiplierParser.parseMultiplierPrefix("3*")
        )
        assertEquals(
            ParsedMultiplierInput(3.0, "CHURRO"),
            SearchMultiplierParser.parseMultiplierPrefix("3*CHURRO")
        )
        assertEquals(
            ParsedMultiplierInput(1.5, "MANZANA"),
            SearchMultiplierParser.parseMultiplierPrefix("1.5*MANZANA")
        )
        assertEquals(
            ParsedMultiplierInput(0.5, "CAFE"),
            SearchMultiplierParser.parseMultiplierPrefix(".5*CAFE")
        )
        assertEquals(
            ParsedMultiplierInput(12.0, "7501055300075 "),
            SearchMultiplierParser.parseMultiplierPrefix(" 12*7501055300075 ")
        )
    }

    @Test
    fun parseMultiplierPrefix_invalidOrNonPositiveInputsReturnNull() {
        assertNull(SearchMultiplierParser.parseMultiplierPrefix("0*CHURRO"))
        assertNull(SearchMultiplierParser.parseMultiplierPrefix("0.0*CHURRO"))
        assertNull(SearchMultiplierParser.parseMultiplierPrefix("*CHURRO"))
        assertNull(SearchMultiplierParser.parseMultiplierPrefix("CHURRO"))
        assertNull(SearchMultiplierParser.parseMultiplierPrefix("abc*CHURRO"))
        assertNull(SearchMultiplierParser.parseMultiplierPrefix("-3*CHURRO"))
    }

    @Test
    fun resolveQuantityForProduct_regularProductsRoundToNearestWholeMinimumOne() {
        assertEquals(3.0, SearchMultiplierParser.resolveQuantityForProduct(3.0, isByWeight = false))
        assertEquals(2.0, SearchMultiplierParser.resolveQuantityForProduct(1.5, isByWeight = false))
        assertEquals(1.0, SearchMultiplierParser.resolveQuantityForProduct(0.4, isByWeight = false))
        assertEquals(3.0, SearchMultiplierParser.resolveQuantityForProduct(2.6, isByWeight = false))
    }

    @Test
    fun resolveQuantityForProduct_weightProductsPreserveUpToThreeDecimals() {
        assertEquals(1.5, SearchMultiplierParser.resolveQuantityForProduct(1.5, isByWeight = true))
        assertEquals(0.25, SearchMultiplierParser.resolveQuantityForProduct(0.25, isByWeight = true))
        assertEquals(1.235, SearchMultiplierParser.resolveQuantityForProduct(1.2346, isByWeight = true))
        assertEquals(3.0, SearchMultiplierParser.resolveQuantityForProduct(3.0, isByWeight = true))
    }

    @Test
    fun formatMultiplierBadge_formatsIntegersWithoutDecimalsAndPreservesFractions() {
        assertEquals("3×", SearchMultiplierParser.formatMultiplierBadge(3.0))
        assertEquals("1.5×", SearchMultiplierParser.formatMultiplierBadge(1.5))
        assertEquals("0.25×", SearchMultiplierParser.formatMultiplierBadge(0.25))
    }
}
