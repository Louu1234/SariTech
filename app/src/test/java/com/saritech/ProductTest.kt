package com.saritech

import com.saritech.data.CartLine
import com.saritech.data.Product
import com.saritech.data.StockStatus
import com.saritech.ui.EnglishStrings
import com.saritech.ui.FilipinoStrings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.Locale

class ProductTest {

    private val kape = Product(
        id = 1,
        name = "Kape 3-in-1",
        emoji = "☕",
        price = 8.0,
        cost = 6.0,
        stock = 10,
        lowStockAt = 5,
        category = "Drinks",
        sku = "4800123",
        unit = "sachet",
    )

    @Before
    fun setUp() {
        Locale.setDefault(Locale.US)
    }

    @Test
    fun stockStatus_usesThresholds() {
        assertEquals(StockStatus.OK, kape.stockStatus)
        assertEquals(StockStatus.LOW, kape.copy(stock = 5).stockStatus)
        assertEquals(StockStatus.LOW, kape.copy(stock = 1).stockStatus)
        assertEquals(StockStatus.OUT, kape.copy(stock = 0).stockStatus)
    }

    @Test
    fun margin_isSellingPriceMinusCost() {
        assertEquals(2.0, kape.margin, 0.0001)
        assertEquals(25.0, kape.marginPercent, 0.0001)
    }

    @Test
    fun suggestedPrice_uses25PercentMarkupOverCost() {
        assertEquals(7.5, kape.suggestedPrice, 0.0001)
    }

    @Test
    fun cartLine_computesSubtotalAndProfit() {
        val line = CartLine(kape, 3)
        assertEquals(24.0, line.subtotal, 0.0001)
        assertEquals(6.0, line.profit, 0.0001)
    }

    @Test
    fun bilingualSmsReminders_includeStoreAndBalance() {
        val en = EnglishStrings.smsReminder("SariTech Store", "Aling Nena", "₱100.00")
        assertTrue(en.contains("Aling Nena"))
        assertTrue(en.contains("SariTech Store"))
        assertTrue(en.contains("₱100.00"))

        val fil = FilipinoStrings.smsAll("SariTech Store")
        assertTrue(fil.contains("SariTech Store"))
        assertTrue(fil.contains("po"))
    }

    @Test
    fun batchSms_neverStatesABalance() {
        listOf(EnglishStrings, FilipinoStrings).forEach { s ->
            val text = s.smsAll("SariTech Store")
            assertFalse(text.contains("₱"))
            assertFalse(text.contains("{"))
        }
    }

    @Test
    fun categoryLabel_translatesKnownAndKeepsCustom() {
        assertEquals("Drinks", EnglishStrings.categoryLabel("Drinks"))
        assertEquals("Inumin", FilipinoStrings.categoryLabel("Drinks"))
        assertEquals("Bigas", FilipinoStrings.categoryLabel("Bigas"))
    }
}
