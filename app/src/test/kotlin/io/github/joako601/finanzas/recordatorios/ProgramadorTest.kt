package io.github.joako601.finanzas.recordatorios

import io.github.joako601.finanzas.core.domain.dinero.Dinero
import io.github.joako601.finanzas.core.domain.libro.ClaseRegistro
import io.github.joako601.finanzas.core.domain.recordatorios.HorasAviso
import io.github.joako601.finanzas.core.domain.recordatorios.Recordatorio
import io.github.joako601.finanzas.core.domain.recordatorios.RepositorioRecordatorios
import io.github.joako601.finanzas.core.domain.recordatorios.TipoRecordatorio
import io.github.joako601.finanzas.core.domain.recurrentes.Periodicidad
import io.github.joako601.finanzas.core.domain.recurrentes.Recurrente
import io.github.joako601.finanzas.core.domain.recurrentes.RecurrenteId
import io.github.joako601.finanzas.ui.movimientos.DePrueba
import io.github.joako601.finanzas.ui.recurrentes.RecurrentesFalso
import io.github.joako601.finanzas.ui.tarjetas.TarjetasFalso
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class ProgramadorTest {

    private val mexico = ZoneId.of("America/Mexico_City")
    private var ahora = ZonedDateTime.of(2026, 11, 10, 10, 0, 0, 0, mexico)
    private var horas = HorasAviso()
    private val salida = SalidaFalsa()
    private val entregas = EntregasFalsas()

    // Se avisa un día antes a las 9:00: el de internet ya venció (hoy) y el de luz es el 19.
    private val internet = pagoFijo(1, "Internet", LocalDate(2026, 11, 11))
    private val luz = pagoFijo(2, "Luz", LocalDate(2026, 11, 20))
    private val recurrentes = RecurrentesFalso(listOf(luz, internet))
    private val programador = Programador(
        DePrueba.libro(), TarjetasFalso(emptyList(), emptyList()), recurrentes, entregas, salida,
        horas = { horas }, reloj = { ahora },
    )

    @Test
    fun muestra_el_vencido_una_sola_vez_y_programa_el_siguiente() = runTest {
        programador.ejecutar()
        programador.ejecutar()

        assertEquals(listOf("Internet"), salida.mostrados.map { it.nombre })
        assertEquals(millis(10, 9), entregas.lista.single().programado)
        assertEquals(millis(10, 10), entregas.lista.single().entregado)
        assertEquals(millis(19, 9), salida.alarma)
    }

    @Test
    fun sin_permiso_no_da_nada_por_entregado_y_lo_muestra_al_concederlo() = runTest {
        salida.permiso = false
        programador.ejecutar()
        assertTrue(salida.mostrados.isEmpty())
        assertTrue(entregas.lista.isEmpty())
        assertEquals(millis(19, 9), salida.alarma)

        salida.permiso = true
        programador.ejecutar()
        assertEquals(listOf("Internet"), salida.mostrados.map { it.nombre })
    }

    @Test
    fun sin_pagos_pendientes_quita_la_alarma() = runTest {
        programador.ejecutar()
        recurrentes.lista.value = emptyList()
        programador.ejecutar()
        assertNull(salida.alarma)
    }

    @Test
    fun al_cambiar_la_zona_o_la_hora_elegida_reprograma() = runTest {
        val tijuana = ZoneId.of("America/Tijuana")
        programador.ejecutar()
        assertEquals(millis(19, 9), salida.alarma)

        // Mediodía en México, 10:00 en Tijuana.
        ahora = ahora.plusHours(2).withZoneSameInstant(tijuana)
        programador.ejecutar()
        assertEquals(millis(19, 9, tijuana), salida.alarma)

        horas = HorasAviso(dia = LocalTime(7, 0))
        programador.ejecutar()
        assertEquals(millis(19, 7, tijuana), salida.alarma)
    }

    @Test
    fun si_no_se_guarda_la_entrega_el_siguiente_aviso_conserva_su_alarma() = runTest {
        entregas.fallar = true
        assertTrue(runCatching { programador.ejecutar() }.isFailure)
        assertEquals(millis(19, 9), salida.alarma)
    }

    private fun millis(dia: Int, hora: Int, zona: ZoneId = mexico) =
        ZonedDateTime.of(2026, 11, dia, hora, 0, 0, 0, zona).toInstant().toEpochMilli()

    private fun pagoFijo(id: Long, nombre: String, proxima: LocalDate) = Recurrente(
        RecurrenteId(id), nombre, ClaseRegistro.GASTO, Dinero.pesos(500), DePrueba.super_.id, Periodicidad.MENSUAL,
        inicio = proxima, proxima = proxima,
    )
}

private class SalidaFalsa : SalidaDeAvisos {
    var permiso = true
    val mostrados = mutableListOf<Recordatorio>()
    var alarma: Long? = null

    override fun puedeMostrar() = permiso
    override fun mostrar(recordatorio: Recordatorio) {
        mostrados += recordatorio
    }
    override fun programarAlarma(momentoMillis: Long?) {
        alarma = momentoMillis
    }
}

private class EntregasFalsas : RepositorioRecordatorios {
    data class Entrega(val clave: String, val programado: Long, val entregado: Long)

    val lista = mutableListOf<Entrega>()
    var fallar = false

    override suspend fun clavesEntregadas() = lista.map { it.clave }.toSet()
    override suspend fun registrarEntrega(clave: String, tipo: TipoRecordatorio, programadoMillis: Long, entregadoMillis: Long) {
        if (fallar) throw IllegalStateException("disco lleno")
        lista += Entrega(clave, programadoMillis, entregadoMillis)
    }
}
