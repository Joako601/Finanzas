package io.github.joako601.finanzas.nube.mercado

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CoincideBusquedaTest {

    @Test
    fun ignoraMayusculasYAcentos() {
        assertTrue(coincideBusqueda("Tarjeta de Crédito Oro", "credito"))
        assertTrue(coincideBusqueda("Cuenta Nómina", "NOMINA"))
    }

    @Test
    fun vaciaOSoloEspaciosMuestraTodo() {
        assertTrue(coincideBusqueda("Lo que sea", ""))
        assertTrue(coincideBusqueda("Lo que sea", "   "))
    }

    @Test
    fun sinCoincidencia() {
        assertFalse(coincideBusqueda("Cuenta de ahorro", "hipoteca"))
    }
}
