package io.github.joako601.finanzas.nube.catalogo

import io.github.joako601.finanzas.nube.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class BorradorProductoTest {

    private val completo = BorradorProducto(
        nombre = "Azul",
        entidad = "BBVA",
        categoria = "Tarjeta de crédito",
        costo = "1,250",
        periodicidad = "Anual",
        tasa = "45,5",
        detalle = "Anualidad de referencia",
        fuente = "BBVA · 2026",
        imageUrl = "https://ejemplo.mx/a.png",
        verificado = true,
    )

    @Test
    fun completoNoTieneErrores() {
        assertTrue(completo.validar().isEmpty())
        assertEquals(1250L, completo.costoPesos())
        assertEquals(BigDecimal("45.5"), completo.tasaAnual())
    }

    @Test
    fun vacioMarcaLosObligatorios() {
        val errores = BorradorProducto().validar()
        listOf(
            CampoProducto.NOMBRE, CampoProducto.ENTIDAD, CampoProducto.CATEGORIA, CampoProducto.COSTO,
            CampoProducto.PERIODICIDAD, CampoProducto.DETALLE, CampoProducto.FUENTE,
        ).forEach { assertEquals(it.name, R.string.admin_error_obligatorio, errores[it]) }
        // Tasa e imagen son opcionales.
        assertEquals(null, errores[CampoProducto.TASA])
        assertEquals(null, errores[CampoProducto.IMAGEN])
    }

    @Test
    fun rangosYFormatos() {
        val errores = completo.copy(
            nombre = "x".repeat(121),
            costo = "12.50",
            tasa = "500.001",
            imageUrl = "http://ejemplo.mx/a.png",
        ).validar()
        assertEquals(R.string.admin_error_muy_largo, errores[CampoProducto.NOMBRE])
        assertEquals(R.string.admin_error_costo, errores[CampoProducto.COSTO])
        assertEquals(R.string.admin_error_tasa, errores[CampoProducto.TASA])
        assertEquals(R.string.admin_error_url, errores[CampoProducto.IMAGEN])
        assertEquals(R.string.admin_error_costo, completo.copy(costo = "-5").validar()[CampoProducto.COSTO])
    }

    @Test
    fun jsonConEscapesYOpcionalesEnNull() {
        val json = completo.copy(nombre = "Tarjeta \"Oro\"", tasa = "", imageUrl = " ").aJson()
        assertEquals(
            """{"nombre":"Tarjeta \"Oro\"","categoria":"Tarjeta de crédito","entidad":"BBVA",""" +
                """"costoReferenciaPesos":1250,"periodicidad":"Anual","tasaAnualReferencia":null,""" +
                """"detalleReferencia":"Anualidad de referencia","fuenteReferencia":"BBVA · 2026",""" +
                """"imageUrl":null,"verificado":true}""",
            json,
        )
    }

    @Test
    fun idaYVueltaDesdeProducto() {
        val producto = completo.aProducto(id = 7)
        assertEquals(producto, BorradorProducto.desde(producto).aProducto(id = 7))
    }

    @Test
    fun json_para_el_backend_lleva_la_tasa_como_numero_exacto_y_escapa_textos() {
        val json = completo.copy(nombre = "  \"Azul\" \\ BBVA ", imageUrl = " ").aJson()
        assertEquals(
            "{\"nombre\":\"\\\"Azul\\\" \\\\ BBVA\",\"categoria\":\"Tarjeta de crédito\",\"entidad\":\"BBVA\"," +
                "\"costoReferenciaPesos\":1250,\"periodicidad\":\"Anual\",\"tasaAnualReferencia\":45.5," +
                "\"detalleReferencia\":\"Anualidad de referencia\",\"fuenteReferencia\":\"BBVA · 2026\"," +
                "\"imageUrl\":null,\"verificado\":true}",
            json,
        )
    }
}
