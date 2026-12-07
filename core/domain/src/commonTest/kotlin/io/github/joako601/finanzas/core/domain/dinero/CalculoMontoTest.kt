package io.github.joako601.finanzas.core.domain.dinero

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CalculoMontoTest {

    @Test
    fun operacionesBasicas() {
        assertEquals(Dinero.pesos(235), evaluarMonto("940 ÷ 4"))
        assertEquals(Dinero.pesos(249, 50), evaluarMonto("185 + 64.50"))
        assertEquals(Dinero.pesos(360), evaluarMonto("3×120"))
        assertEquals(Dinero.pesos(50), evaluarMonto("$1,000 − 950"))
        assertEquals(Dinero.pesos(120), evaluarMonto("100*1.2"))
    }

    @Test
    fun multiplicarYDividirVanPrimero() {
        assertEquals(Dinero.pesos(110), evaluarMonto("10 + 20 × 5"))
        assertEquals(Dinero.pesos(5), evaluarMonto("20 - 30 ÷ 2"))
    }

    @Test
    fun redondeaAlCentavo() {
        assertEquals(Dinero.pesos(33, 33), evaluarMonto("100 ÷ 3"))
        assertEquals(Dinero.pesos(66, 67), evaluarMonto("200 / 3"))
        assertEquals(Dinero(2), evaluarMonto("0.15 × 0.15"))
    }

    @Test
    fun unNumeroSoloEsComoParsear() {
        assertEquals(Dinero.pesos(1234, 50), evaluarMonto("1,234.50"))
    }

    @Test
    fun puedeDarCeroONegativo() {
        assertEquals(-Dinero.pesos(100), evaluarMonto("100 - 200"))
        assertEquals(Dinero.CERO, evaluarMonto("5 - 5"))
    }

    @Test
    fun rechazaLoInvalido() {
        assertNull(evaluarMonto("940 ÷ 0"))
        assertNull(evaluarMonto("940 ÷"))
        assertNull(evaluarMonto("+ 5"))
        assertNull(evaluarMonto("1.005 + 1"))
        assertNull(evaluarMonto(""))
        assertNull(evaluarMonto("9999999999999 × 9999999999999"))
        assertNull(evaluarMonto("9999999999999 + 9999999999999 × 1000000"))
    }
}
