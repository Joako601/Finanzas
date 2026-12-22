package io.github.joako601.finanzas.ui

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FormularioTest {

    private data class Hoja(val texto: String, override val guardando: Boolean = false, val error: Boolean = false) : Formulario<Hoja> {
        override fun marcar(guardando: Boolean, error: Boolean) = copy(guardando = guardando, error = error)
    }

    private val vm = object : ViewModel() {}
    private val hoja = MutableStateFlow<Hoja?>(Hoja("renta"))
    private val base = CompletableDeferred<Unit>()

    @Before
    fun antes() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun despues() = Dispatchers.resetMain()

    @Test
    fun mientras_guarda_no_se_cierra_no_se_edita_ni_se_guarda_dos_veces() {
        var veces = 0
        vm.guardar(hoja) { veces++; base.await(); null }

        hoja.cerrar()
        hoja.editar { it.copy(texto = "otra") }
        vm.guardar(hoja) { veces++; null }

        assertEquals(Hoja("renta", guardando = true), hoja.value)
        assertEquals(1, veces)

        base.complete(Unit)
        assertNull(hoja.value)
    }

    @Test
    fun si_la_base_falla_queda_abierto_con_el_aviso_y_editar_lo_quita() {
        vm.guardar(hoja) { error("disco lleno") }
        assertEquals(Hoja("renta", error = true), hoja.value)

        hoja.editar { it.copy(texto = "renta y luz") }
        assertEquals(Hoja("renta y luz"), hoja.value)
    }

    @Test
    fun si_no_es_valido_queda_como_diga_la_accion_y_sin_guardar() {
        vm.guardar(hoja) { it.copy(texto = "falta el monto") }

        assertEquals(Hoja("falta el monto"), hoja.value)
    }

    @Test
    fun terminar_no_cierra_otro_formulario_abierto_mientras_tanto() {
        vm.guardar(hoja) { base.await(); null }
        hoja.value = Hoja("nueva")

        base.complete(Unit)

        assertEquals(Hoja("nueva"), hoja.value)
    }
}
