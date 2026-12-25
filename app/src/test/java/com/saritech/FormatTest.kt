package com.saritech

import com.saritech.ui.fill
import com.saritech.ui.peso
import com.saritech.ui.pesoShort
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.util.Locale

class FormatTest {

    @Before
    fun setUp() {
        Locale.setDefault(Locale.US)
    }

    @Test
    fun peso_alwaysShowsTwoDecimals() {
        assertEquals("₱12.50", 12.5.peso())
        assertEquals("₱1,234.00", 1234.0.peso())
    }

    @Test
    fun pesoShort_skipsZeroCentavos() {
        assertEquals("₱12", 12.0.pesoShort())
        assertEquals("₱12.25", 12.25.pesoShort())
    }

    @Test
    fun negativeAmounts_putTheSignBeforeThePesoSign() {
        assertEquals("−₱34.50", (-34.5).peso())
        assertEquals("−₱34.50", (-34.5).pesoShort())
        assertEquals("−₱1,200", (-1200.0).pesoShort())
    }

    @Test
    fun templateFill_replacesPlaceholders() {
        assertEquals("3 low on stock", "{n} low on stock".fill("n" to 3))
        assertEquals("Magandang araw po Nena!", "Magandang araw po {name}!".fill("name" to "Nena"))
    }
}
