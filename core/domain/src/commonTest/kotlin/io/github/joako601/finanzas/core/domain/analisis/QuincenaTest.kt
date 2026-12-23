package io.github.joako601.finanzas.core.domain.analisis

import io.github.joako601.finanzas.core.domain.dinero.Dinero
import io.github.joako601.finanzas.core.domain.disponible.LineaDeTiempo
import io.github.joako601.finanzas.core.domain.libro.Cuenta
import io.github.joako601.finanzas.core.domain.libro.CuentaId
import io.github.joako601.finanzas.core.domain.libro.Movimiento
import io.github.joako601.finanzas.core.domain.libro.Registro
import io.github.joako601.finanzas.core.domain.libro.TipoCuenta
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlin.test.Test
import kotlin.test.assertEquals

/** La quincena: del 1 al 15 o del 16 a fin de mes. */
class QuincenaTest {

    private val debito = Cuenta(CuentaId(1), "Débito", TipoCuenta.ACTIVO)
    private val super_ = Cuenta(CuentaId(2), "Súper", TipoCuenta.GASTO)

    private fun fecha(texto: String) = LocalDate.parse(texto)

    private fun assertVentana(desde: String, hasta: String, hoy: String, desplazamiento: Int = 0) = assertEquals(
        fecha(desde) to fecha(hasta),
        CalculadorAnalisis.ventana(PeriodoAnalisis.QUINCENA, fecha(hoy), desplazamiento),
        "hoy = $hoy, desplazamiento = $desplazamiento",
    )

    private fun assertAnterior(esperadaDesde: String, esperadaHasta: String, desde: String, hasta: String) = assertEquals(
        fecha(esperadaDesde) to fecha(esperadaHasta),
        CalculadorAnalisis.ventanaAnterior(PeriodoAnalisis.QUINCENA, fecha(desde), fecha(hasta)),
        "ventana $desde a $hasta",
    )

    private fun gasto(dia: String, pesos: Long) = Registro.gasto(fecha(dia), Dinero.pesos(pesos), debito, super_)

    private fun corte(hoy: String, movimientos: List<Movimiento> = emptyList(), desplazamiento: Int = 0) = CalculadorAnalisis.calcularCorte(
        periodo = PeriodoAnalisis.QUINCENA,
        cuentasPorId = listOf(debito, super_).associateBy { it.id },
        movimientos = movimientos,
        linea = LineaDeTiempo(fecha(hoy), Dinero.pesos(5_000), fecha(hoy).plus(30, DateTimeUnit.DAY), eventos = emptyList()),
        mesDesplazamiento = desplazamiento,
    )

    @Test
    fun `la quincena en curso va del 1 o del 16 a hoy`() {
        assertVentana("2026-11-01", "2026-11-01", hoy = "2026-11-01")
        assertVentana("2026-11-01", "2026-11-15", hoy = "2026-11-15")
        assertVentana("2026-11-16", "2026-11-16", hoy = "2026-11-16")
        assertVentana("2026-02-16", "2026-02-28", hoy = "2026-02-28")
        assertVentana("2028-02-16", "2028-02-29", hoy = "2028-02-29")
        assertVentana("2026-12-16", "2026-12-31", hoy = "2026-12-31")
    }

    @Test
    fun `hacia atras cuenta quincenas completas y cruza mes y anio`() {
        assertVentana("2026-03-01", "2026-03-15", hoy = "2026-03-31", desplazamiento = -1)
        assertVentana("2026-02-16", "2026-02-28", hoy = "2026-03-31", desplazamiento = -2)
        assertVentana("2026-02-01", "2026-02-15", hoy = "2026-03-31", desplazamiento = -3)
        assertVentana("2025-12-16", "2025-12-31", hoy = "2026-01-10", desplazamiento = -1)
        assertVentana("2025-12-01", "2025-12-15", hoy = "2026-01-10", desplazamiento = -2)
        assertVentana("2025-11-16", "2025-11-30", hoy = "2026-01-10", desplazamiento = -3)
        // Un año son 24 quincenas.
        assertVentana("2025-01-01", "2025-01-15", hoy = "2026-01-10", desplazamiento = -24)
    }

    @Test
    fun `las quincenas hacia atras no dejan huecos ni se enciman`() {
        for (hoy in listOf("2026-11-15", "2026-11-16", "2028-02-29", "2026-12-31").map(::fecha)) {
            for (n in 0 downTo -48) {
                val (desde, _) = CalculadorAnalisis.ventana(PeriodoAnalisis.QUINCENA, hoy, n)
                val (_, hastaAnterior) = CalculadorAnalisis.ventana(PeriodoAnalisis.QUINCENA, hoy, n - 1)
                assertEquals(desde, hastaAnterior.plus(1, DateTimeUnit.DAY), "hoy = $hoy, desplazamiento = $n")
            }
        }
    }

    @Test
    fun `en curso se compara con los mismos primeros dias de la quincena anterior`() {
        assertAnterior("2026-11-01", "2026-11-07", desde = "2026-11-16", hasta = "2026-11-22")
        assertAnterior("2026-10-16", "2026-10-25", desde = "2026-11-01", hasta = "2026-11-10")
        assertAnterior("2025-12-16", "2025-12-16", desde = "2026-01-01", hasta = "2026-01-01")
        // 14 días no caben en la segunda quincena de febrero: se queda en el 28.
        assertAnterior("2026-02-16", "2026-02-28", desde = "2026-03-01", hasta = "2026-03-14")
    }

    @Test
    fun `cerrada se compara con la anterior completa sin perder el 31`() {
        assertAnterior("2026-10-16", "2026-10-31", desde = "2026-11-01", hasta = "2026-11-15")
        assertAnterior("2026-10-01", "2026-10-15", desde = "2026-10-16", hasta = "2026-10-31")
        assertAnterior("2026-02-16", "2026-02-28", desde = "2026-03-01", hasta = "2026-03-15")
        assertAnterior("2026-02-01", "2026-02-15", desde = "2026-02-16", hasta = "2026-02-28")
        assertAnterior("2025-12-16", "2025-12-31", desde = "2026-01-01", hasta = "2026-01-15")
    }

    @Test
    fun `el corte compara en curso y cerrada con los gastos que tocan`() {
        val movimientos = listOf(
            gasto("2026-11-17", 600),
            gasto("2026-11-03", 500),
            // Fuera del 1 al 7 de noviembre: no cuenta contra la quincena en curso.
            gasto("2026-11-10", 1_000),
            gasto("2026-10-31", 1_000),
        )

        val enCurso = corte("2026-11-22", movimientos)
        assertEquals(Dinero.pesos(600), enCurso.flujo.salidas)
        assertEquals(20, enCurso.flujo.variacionSalidas)
        assertEquals(6, enCurso.diasHistoricos)

        // $1,500 del 1 al 15 de noviembre contra los $1,000 del 31 de octubre.
        val cerrada = corte("2026-11-22", movimientos, desplazamiento = -1)
        assertEquals(Dinero.pesos(1_500), cerrada.flujo.salidas)
        assertEquals(50, cerrada.flujo.variacionSalidas)
    }

    @Test
    fun `el reloj trae cada dia de la quincena completa`() {
        val enCurso = corte("2026-11-22", listOf(gasto("2026-11-17", 600))).flujoDiario
        assertEquals(15, enCurso.size)
        assertEquals(fecha("2026-11-16"), enCurso.first().fecha)
        assertEquals(fecha("2026-11-30"), enCurso.last().fecha)
        assertEquals(Dinero.pesos(600), enCurso[1].salidas)

        val primera = corte("2026-11-03").flujoDiario
        assertEquals(fecha("2026-11-01") to fecha("2026-11-15"), primera.first().fecha to primera.last().fecha)

        val octubre = corte("2026-11-22", desplazamiento = -2).flujoDiario
        assertEquals(16, octubre.size)
        assertEquals(fecha("2026-10-31"), octubre.last().fecha)
        assertEquals(13, corte("2026-02-20").flujoDiario.size)
    }

    @Test
    fun `el primer dia de la quincena tiene al menos un dia de historia`() {
        for (hoy in listOf("2026-11-01", "2026-11-16")) {
            val corte = corte(hoy, listOf(gasto(hoy, 100)))
            assertEquals(1, corte.diasHistoricos)
            assertEquals(fecha(hoy), corte.puntosCurva[corte.indiceHoy].fecha)
            assertEquals(Dinero.pesos(100), corte.flujo.salidas)
            assertEquals(null, corte.flujo.variacionSalidas)
        }
    }
}
