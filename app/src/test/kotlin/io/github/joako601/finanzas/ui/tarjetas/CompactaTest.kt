package io.github.joako601.finanzas.ui.tarjetas

import io.github.joako601.finanzas.core.domain.dinero.Dinero
import io.github.joako601.finanzas.core.domain.libro.CuentaId
import io.github.joako601.finanzas.core.domain.tarjetas.EstadoDeCuenta
import io.github.joako601.finanzas.core.domain.tarjetas.SituacionTarjeta
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Cuándo una tarjeta se queda completa en Inicio y cuándo puede ir compacta. */
class CompactaTest {

    private val estado = EstadoDeCuenta(
        id = 1, tarjeta = CuentaId(1), fechaCorte = LocalDate(2026, 11, 15), fechaLimite = LocalDate(2026, 12, 5),
        pagoSinIntereses = Dinero.pesos(1_000), pagoMinimo = Dinero.pesos(100), cortePredicho = null, limitePredicho = null,
    )

    private fun pendiente(dias: Int) = SituacionTarjeta.PagoPendiente(estado, Dinero.CERO, Dinero.pesos(1_000), dias)

    @Test
    fun pago_pendiente_pide_atencion_desde_tres_dias_antes() {
        assertFalse(requiereAtencion(pendiente(4), vencido = false))
        assertTrue(requiereAtencion(pendiente(3), vencido = false))
        assertTrue(requiereAtencion(pendiente(0), vencido = false))
    }

    @Test
    fun captura_pendiente_o_pago_vencido_siempre_piden_atencion() {
        assertTrue(requiereAtencion(SituacionTarjeta.CapturaPendiente(LocalDate(2026, 11, 15), LocalDate(2026, 12, 5)), vencido = false))
        assertTrue(requiereAtencion(SituacionTarjeta.EnCiclo(LocalDate(2026, 12, 15)), vencido = true))
    }

    @Test
    fun en_ciclo_o_pagada_puede_ir_compacta() {
        assertFalse(requiereAtencion(SituacionTarjeta.EnCiclo(LocalDate(2026, 12, 15)), vencido = false))
        assertFalse(requiereAtencion(SituacionTarjeta.Pagado(estado, Dinero.pesos(1_000)), vencido = false))
    }
}
