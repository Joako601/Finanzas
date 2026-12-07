package io.github.joako601.finanzas.core.domain.voz

import io.github.joako601.finanzas.core.domain.libro.CatalogoInicial
import io.github.joako601.finanzas.core.domain.libro.Cuenta
import io.github.joako601.finanzas.core.domain.libro.CuentaId
import io.github.joako601.finanzas.core.domain.libro.TipoCuenta
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PalabrasSugeridasTest {

    private val gastos = CatalogoInicial.categoriasDeGasto.mapIndexed { i, n -> Cuenta(CuentaId(i + 1L), n, TipoCuenta.GASTO) }
    private val ingresos = CatalogoInicial.categoriasDeIngreso.mapIndexed { i, n -> Cuenta(CuentaId(i + 100L), n, TipoCuenta.INGRESO) }
    private val todas = gastos + ingresos

    @Test
    fun ninguna_palabra_esta_en_dos_categorias_ni_repetida() {
        val palabras = todas.flatMap { PalabrasSugeridas.para(it.nombre) }
        assertEquals(emptyList(), palabras.groupBy { it }.filterValues { it.size > 1 }.keys.toList())
    }

    @Test
    fun las_palabras_ya_vienen_como_las_deja_normalizarVoz() {
        // Si una lleva acento, nunca coincide: el texto se compara ya normalizado.
        val malas = todas.flatMap { PalabrasSugeridas.para(it.nombre) }.filter { normalizarVoz(it) != it }
        assertEquals(emptyList(), malas)
    }

    @Test
    fun al_dictar_sin_verbo_un_gasto_no_se_vuelve_ingreso() {
        val palabras = todas.associate { it.id to PalabrasSugeridas.para(it.nombre) }
        listOf("súper semanal 1500", "comida con el cliente 450", "uber a la chamba 85", "honorarios del contador 1500").forEach { frase ->
            val tipo = todas.firstOrNull { it.id == interpretarMovimiento(frase, todas, emptyList(), palabras).categoriaId }?.tipo
            assertTrue(tipo != TipoCuenta.INGRESO, frase)
        }
    }

    @Test
    fun cada_categoria_del_catalogo_tiene_palabras_salvo_las_de_otros() {
        val sinPalabras = todas.filter { PalabrasSugeridas.para(it.nombre).isEmpty() }.map { it.nombre }
        assertEquals(listOf("Otros gastos", "Otros ingresos"), sinPalabras)
    }

    @Test
    fun marcas_y_nombres_comunes_llegan_a_su_categoria() {
        fun categoriaDe(nombre: String, categorias: List<Cuenta> = gastos) = categorias.firstOrNull {
            it.id == interpretarMovimiento(nombre, categorias, emptyList(), categorias.associate { c -> c.id to PalabrasSugeridas.para(c.nombre) }).categoriaId
        }?.nombre
        assertEquals("Luz, agua y gas", categoriaDe("CFE"))
        assertEquals("Gasolina", categoriaDe("Oxxo Gas"))
        assertEquals("Súper y despensa", categoriaDe("Oxxo"))
        assertEquals("Salud", categoriaDe("Dr. Simi"))
        assertEquals("Suscripciones", categoriaDe("Spotify premium"))
        assertEquals("Regalos", categoriaDe("Cumpleaños de mi mamá"))
        assertEquals("Ropa y calzado", categoriaDe("H&M"))
        assertEquals("Aguinaldo", categoriaDe("Bono navideño", ingresos))
        assertEquals("Súper y despensa", categoriaDe("7-Eleven"))
        assertEquals("Suscripciones", categoriaDe("PAYPAL *SPOTIFY"))
        assertEquals("Comida fuera", categoriaDe("UBER *EATS"))
        assertEquals("Suscripciones", categoriaDe("Microsoft 365"))
        assertEquals("Comida fuera", categoriaDe("Una torta"))
        assertEquals("Mascotas", categoriaDe("Comida para perro"))
        assertEquals("Transporte", categoriaDe("Viaje en uber"))
        assertEquals("Salud", categoriaDe("Membresía del gimnasio"))
        assertEquals("Transporte", categoriaDe("Recarga del tag"))
        // Office Max no es HBO Max.
        assertTrue(categoriaDe("Office Max") != "Suscripciones")
    }
}
