package io.github.joako601.finanzas.ui

import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class FormatoFechaTest {

    @Test
    fun la_semana_empieza_en_lunes_aunque_cruce_de_mes_o_de_anio() {
        assertEquals(LocalDate(2026, 11, 30), LocalDate(2026, 12, 1).inicioDeSemana()) // martes
        assertEquals(LocalDate(2026, 11, 30), LocalDate(2026, 11, 30).inicioDeSemana()) // el lunes mismo
        assertEquals(LocalDate(2026, 12, 28), LocalDate(2027, 1, 3).inicioDeSemana()) // domingo
    }

    @Test
    fun el_dia_abreviado_va_sin_punto_y_con_mayuscula() {
        assertEquals("Mar", LocalDate(2026, 12, 1).formatoDiaSemana())
    }

    @Test
    fun el_dia_y_mes_solo_lleva_anio_si_no_es_el_actual() {
        val hoy = LocalDate(2027, 1, 3)
        assertEquals("2 ene", LocalDate(2027, 1, 2).formatoDiaYMes(hoy))
        assertEquals("20 dic 2026", LocalDate(2026, 12, 20).formatoDiaYMes(hoy))
    }
}
