package io.github.joako601.finanzas.ui.movimientos

import io.github.joako601.finanzas.core.domain.libro.Cuenta
import io.github.joako601.finanzas.core.domain.libro.CuentaId
import io.github.joako601.finanzas.core.domain.libro.TipoCuenta
import org.junit.Assert.assertEquals
import org.junit.Test

class CategoriasInicialesTest {
    private val categorias = (1L..9L).map { Cuenta(CuentaId(it), "C$it", TipoCuenta.GASTO) }

    @Test
    fun muestra_las_primeras_siete_y_suma_la_elegida_si_quedo_fuera() {
        assertEquals((1L..7L).toList(), categoriasIniciales(categorias, null).map { it.id.valor })
        assertEquals((1L..7L).toList(), categoriasIniciales(categorias, CuentaId(3)).map { it.id.valor })
        assertEquals((1L..7L).toList() + 9L, categoriasIniciales(categorias, CuentaId(9)).map { it.id.valor })
        assertEquals(listOf(1L, 2L), categoriasIniciales(categorias.take(2), CuentaId(2)).map { it.id.valor })
    }
}
