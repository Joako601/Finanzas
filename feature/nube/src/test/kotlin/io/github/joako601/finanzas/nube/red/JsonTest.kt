package io.github.joako601.finanzas.nube.red

import io.github.joako601.finanzas.nube.catalogo.ProductoFinanciero
import io.github.joako601.finanzas.nube.divisas.TipoCambio
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal

class JsonTest {
    private fun tipoCambio(tasa: String, desdeCache: String = "false") =
        """{"monedaBase":"USD","monedaDestino":"MXN","fecha":"2026-11-30","tasa":$tasa,"fuente":"Banxico","desdeCache":$desdeCache}"""

    @Test
    fun decimal_exacto_como_numero_o_texto() {
        assertEquals(BigDecimal("18.123456789012"), decodificarONulo<TipoCambio>(tipoCambio("18.123456789012"))?.tasa)
        assertEquals(BigDecimal("18.5"), decodificarONulo<TipoCambio>(tipoCambio("\"18.5\""))?.tasa)
    }

    @Test
    fun rechaza_decimales_invalidos_o_con_exponente_absurdo() {
        assertNull(decodificarONulo<TipoCambio>(tipoCambio("1e999999999")))
        assertNull(decodificarONulo<TipoCambio>(tipoCambio("\"abc\"")))
        assertNull(decodificarONulo<TipoCambio>(tipoCambio("null")))
        assertNull(decodificarONulo<TipoCambio>("{no es json"))
    }

    @Test
    fun un_booleano_null_vale_su_valor_por_omision() {
        assertEquals(false, decodificarONulo<TipoCambio>(tipoCambio("18.5", desdeCache = "null"))?.desdeCache)
        val producto = decodificarONulo<ProductoFinanciero>(
            """{"id":1,"nombre":"Azul","categoria":"Tarjeta","entidad":"BBVA","costoReferenciaPesos":0,""" +
                """"periodicidad":"Anual","detalleReferencia":"x","fuenteReferencia":"y","verificado":null}""",
        )
        assertEquals(false, producto?.verificado)
    }
}
