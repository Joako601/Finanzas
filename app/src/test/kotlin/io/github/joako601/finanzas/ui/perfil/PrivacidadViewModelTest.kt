package io.github.joako601.finanzas.ui.perfil

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class PrivacidadViewModelTest {

    @Before
    fun antes() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun despues() = Dispatchers.resetMain()

    @Test
    fun borra_una_sola_vez_y_avisa_al_terminar() {
        val base = CompletableDeferred<Unit>()
        var veces = 0
        val vm = PrivacidadViewModel { veces++; base.await() }

        vm.borrar()
        vm.borrar()
        assertEquals(Borrado.BORRANDO, vm.borrado.value)
        assertEquals(1, veces)

        base.complete(Unit)
        assertEquals(Borrado.TERMINADO, vm.borrado.value)
    }

    @Test
    fun si_falla_lo_dice_y_deja_reintentar() {
        var falla = true
        val vm = PrivacidadViewModel { if (falla) throw IOException("disco lleno") }

        vm.borrar()
        assertEquals(Borrado.FALLO, vm.borrado.value)

        falla = false
        vm.borrar()
        assertEquals(Borrado.TERMINADO, vm.borrado.value)
    }
}
