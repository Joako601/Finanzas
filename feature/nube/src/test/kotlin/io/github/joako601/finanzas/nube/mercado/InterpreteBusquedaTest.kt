package io.github.joako601.finanzas.nube.mercado

import io.github.joako601.finanzas.nube.catalogo.ProductoFinanciero
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InterpreteBusquedaTest {

    private val categorias = listOf("Tarjeta de crédito", "Tarjeta de débito", "Servicio", "Suscripción")
    private val entidades = listOf("BBVA", "Nu México", "Mercado Pago", "CFE")

    private fun interpretar(frase: String) = interpretarBusqueda(frase, categorias, entidades)

    @Test
    fun categoriaEnPluralYSinAnualidad() {
        assertEquals(
            FiltrosCatalogo(categoria = "Tarjeta de crédito", soloSinCosto = true),
            interpretar("Tarjetas de crédito sin anualidad"),
        )
    }

    @Test
    fun entidadPorNombreCompletoOPrimeraPalabra() {
        assertEquals("BBVA", interpretar("tarjetas de débito de BBVA").entidad)
        assertEquals("Tarjeta de débito", interpretar("tarjetas de débito de BBVA").categoria)
        assertEquals("Nu México", interpretar("las de Nu").entidad)
        assertEquals("Nu México", interpretar("Nu México").entidad)
    }

    @Test
    fun costoMaximoEnVariasFormas() {
        assertEquals(500L, interpretar("servicios de menos de 500 pesos").costoMaximo)
        assertEquals("Servicio", interpretar("servicios de menos de 500 pesos").categoria)
        assertEquals(1500L, interpretar("hasta $1,500").costoMaximo)
        assertEquals(2000L, interpretar("menos de 2 mil pesos").costoMaximo)
        assertEquals(1000L, interpretar("máximo mil pesos").costoMaximo)
    }

    @Test
    fun verificadasYGratis() {
        val f = interpretar("suscripciones gratis verificadas")
        assertEquals(FiltrosCatalogo(categoria = "Suscripción", soloSinCosto = true, soloVerificados = true), f)
    }

    @Test
    fun loQueSobraQuedaComoTexto() {
        assertEquals(FiltrosCatalogo(texto = "azul"), interpretar("Busca la azul"))
        assertEquals("Tarjeta de crédito", interpretar("tarjeta de crédito oro").categoria)
        assertEquals("oro", interpretar("tarjeta de crédito oro").texto)
    }

    @Test
    fun fraseVaciaNoFiltraNada() {
        assertEquals(FiltrosCatalogo(), interpretar("  "))
    }

    @Test
    fun aceptaAplicaTodosLosFiltros() {
        val p = ProductoFinanciero(1, "BBVA Azul", "Tarjeta de crédito", "BBVA", 0, "Anual", "", "", verificado = true)
        assertTrue(interpretar("tarjetas de crédito sin anualidad de BBVA verificadas").acepta(p))
        assertTrue(interpretar("azul").acepta(p))
        assertFalse(interpretar("servicios").acepta(p))
        assertFalse(interpretar("de Nu").acepta(p))
        assertFalse(interpretar("oro").acepta(p.copy(costoReferenciaPesos = 900)))
        assertFalse(interpretar("menos de 500").acepta(p.copy(costoReferenciaPesos = 900)))
        assertFalse(interpretar("verificadas").acepta(p.copy(verificado = false)))
    }
}
