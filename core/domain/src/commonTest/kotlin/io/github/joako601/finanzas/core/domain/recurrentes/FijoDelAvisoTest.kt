package io.github.joako601.finanzas.core.domain.recurrentes

import io.github.joako601.finanzas.core.domain.aviso.AvisoBancario
import io.github.joako601.finanzas.core.domain.dinero.Dinero
import io.github.joako601.finanzas.core.domain.libro.ClaseRegistro
import io.github.joako601.finanzas.core.domain.libro.CuentaId
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class FijoDelAvisoTest {

    private val dia = LocalDate(2026, 12, 15)

    private fun fijo(nombre: String, pesos: Long, clase: ClaseRegistro = ClaseRegistro.GASTO, proxima: LocalDate = dia) =
        Recurrente(RecurrenteId(1), nombre, clase, Dinero.pesos(pesos), CuentaId(3), Periodicidad.MENSUAL, proxima, proxima)

    private fun aviso(detalle: String?, pesos: Long) =
        AvisoBancario(ClaseRegistro.GASTO, Dinero.pesos(pesos), detalle, verificado = true)

    @Test
    fun coincide_por_nombre_con_acentos_y_signos_aunque_cambie_el_monto() {
        val luz = fijo("Teléfono", 400)
        assertEquals(luz, fijoDelAviso(aviso("PAGO*TELEFONO MX", 432), dia, listOf(luz)))
    }

    @Test
    fun coincide_por_monto_exacto_aunque_el_comercio_se_llame_distinto() {
        val internet = fijo("Internet", 599)
        assertEquals(internet, fijoDelAviso(aviso("TOTALPLAY", 599), dia, listOf(internet)))
        assertEquals(internet, fijoDelAviso(aviso(null, 599), dia, listOf(internet)))
        assertNull(fijoDelAviso(aviso("TOTALPLAY", 600), dia, listOf(internet)))
    }

    @Test
    fun el_nombre_cuenta_solo_como_palabra_completa() {
        assertNull(fijoDelAviso(aviso("GASOLINA SUR", 700), dia, listOf(fijo("Gas", 500))))
    }

    @Test
    fun el_margen_es_de_cinco_dias_antes_o_despues() {
        val gas = fijo("Gas", 500)
        assertEquals(gas, fijoDelAviso(aviso("GAS", 500), LocalDate(2026, 12, 10), listOf(gas)))
        assertEquals(gas, fijoDelAviso(aviso("GAS", 500), LocalDate(2026, 12, 20), listOf(gas)))
        assertNull(fijoDelAviso(aviso("GAS", 500), LocalDate(2026, 12, 9), listOf(gas)))
        assertNull(fijoDelAviso(aviso("GAS", 500), LocalDate(2026, 12, 21), listOf(gas)))
    }

    @Test
    fun un_ingreso_no_es_un_pago_y_con_dos_candidatos_no_se_adivina() {
        assertNull(fijoDelAviso(aviso("RENTA", 500), dia, listOf(fijo("Renta", 500, ClaseRegistro.INGRESO))))
        assertNull(fijoDelAviso(aviso("OTRO", 500), dia, listOf(fijo("Gas", 500), fijo("Luz", 500))))
    }
}
