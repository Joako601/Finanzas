package io.github.joako601.finanzas.ui.componentes

import org.junit.Assert.assertEquals
import org.junit.Test

class PasoDeDigitoTest {

    @Test
    fun rueda_en_la_direccion_del_dinero() {
        assertEquals(2, pasoDeDigito(desde = 3, hasta = 5, sube = true))
        assertEquals(-8, pasoDeDigito(desde = 3, hasta = 5, sube = false))
        assertEquals(1, pasoDeDigito(desde = 9, hasta = 0, sube = true))
        assertEquals(-1, pasoDeDigito(desde = 0, hasta = 9, sube = false))
    }

    @Test
    fun un_digito_igual_no_se_mueve() {
        assertEquals(0, pasoDeDigito(desde = 7, hasta = 7, sube = true))
        assertEquals(0, pasoDeDigito(desde = 7, hasta = 7, sube = false))
    }

    @Test
    fun siempre_llega_al_digito_correcto_aunque_la_columna_ya_haya_dado_vueltas() {
        for (desde in -25..25) for (hasta in 0..9) for (sube in listOf(true, false)) {
            assertEquals(hasta, (desde + pasoDeDigito(desde, hasta, sube)).mod(10))
        }
    }
}
