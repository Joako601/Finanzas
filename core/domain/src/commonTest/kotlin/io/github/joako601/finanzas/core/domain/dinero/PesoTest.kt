package io.github.joako601.finanzas.core.domain.dinero

import kotlin.test.Test
import kotlin.test.assertEquals

class PesoTest {

    private val disponible = Dinero.pesos(27_000)

    @Test
    fun pesa_segun_lo_que_queda_disponible() {
        assertEquals(0.02f, Dinero.pesos(30).pesoFrenteA(disponible), 0.01f)
        assertEquals(0.14f, Dinero.pesos(236).pesoFrenteA(disponible), 0.01f)
        assertEquals(0.74f, Dinero.pesos(8_000).pesoFrenteA(disponible), 0.01f)
    }

    @Test
    fun va_de_cero_a_uno_aunque_no_alcance() {
        assertEquals(0f, Dinero.CERO.pesoFrenteA(disponible))
        assertEquals(1f, Dinero.pesos(90_000).pesoFrenteA(disponible))
        assertEquals(1f, Dinero.pesos(30).pesoFrenteA(Dinero.CERO))
        assertEquals(1f, Dinero.pesos(30).pesoFrenteA(-Dinero.pesos(100)))
    }

    @Test
    fun el_signo_no_cambia_el_peso() {
        assertEquals(Dinero.pesos(236).pesoFrenteA(disponible), (-Dinero.pesos(236)).pesoFrenteA(disponible))
    }
}
