package io.github.joako601.finanzas.ui.componentes

import org.junit.Assert.assertEquals
import org.junit.Test

class FilasVivasTest {

    @Test
    fun la_que_se_va_conserva_su_lugar() {
        assertEquals(listOf("a", "b", "c"), conLasQueSeVan(listOf("a", "b", "c"), listOf("a", "c")))
        assertEquals(listOf("a", "b", "c"), conLasQueSeVan(listOf("a", "b", "c"), listOf("b", "c")))
        assertEquals(listOf("a", "b", "c"), conLasQueSeVan(listOf("a", "b", "c"), listOf("a")))
    }

    @Test
    fun las_nuevas_mandan_en_el_orden() {
        assertEquals(listOf("n", "a", "b"), conLasQueSeVan(listOf("a", "b"), listOf("n", "a")))
        assertEquals(listOf("b", "a"), conLasQueSeVan(listOf("a", "b"), listOf("b", "a")))
        assertEquals(listOf("a"), conLasQueSeVan(emptyList(), listOf("a")))
    }
}
