package io.github.joako601.finanzas.ui.tarjetas

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AcabadosTest {

    @Test
    fun clave_nula_o_desconocida_es_onix_y_cada_clave_vuelve_a_su_acabado() {
        assertEquals(AcabadoTarjeta.ONIX, AcabadoTarjeta.de(null))
        assertEquals(AcabadoTarjeta.ONIX, AcabadoTarjeta.de("ic_cat_comida"))
        AcabadoTarjeta.entries.forEach { assertEquals(it, AcabadoTarjeta.de(it.clave)) }
        assertEquals(6, AcabadoTarjeta.entries.map { it.clave }.toSet().size)
        // Ónix se guarda como null: elegirlo deja la tarjeta como si nunca se hubiera tocado.
        assertEquals(null, AcabadoTarjeta.ONIX.claveGuardada)
        assertEquals("burdeos", AcabadoTarjeta.BURDEOS.claveGuardada)
    }

    /** WCAG 2.x: (L1 + 0.05) / (L2 + 0.05) con L la luminancia relativa. */
    private fun contraste(a: Color, b: Color): Double {
        val (claro, oscuro) = listOf(a.luminance(), b.luminance()).sortedDescending()
        return (claro + 0.05) / (oscuro + 0.05)
    }

    @Test
    fun todo_texto_del_plastico_tiene_contraste_aa_en_cada_acabado() {
        val textos = listOf(TextoSobreTarjeta, TextoSecundarioPlastico, AvisoSobrePlastico, ErrorSobrePlastico)
        for (acabado in AcabadoTarjeta.entries) {
            for (fondo in listOf(acabado.inicio, acabado.fin)) {
                for (texto in textos) {
                    val c = contraste(texto, fondo)
                    assertTrue("$acabado: $texto sobre $fondo da %.2f".format(c), c >= 4.5)
                }
            }
        }
    }
}
