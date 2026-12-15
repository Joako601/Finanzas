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
}
