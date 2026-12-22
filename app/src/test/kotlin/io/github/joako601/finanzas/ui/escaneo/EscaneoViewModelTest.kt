package io.github.joako601.finanzas.ui.escaneo

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Before
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class EscaneoViewModelTest {

    @Before
    fun antes() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun despues() = Dispatchers.resetMain()

    private val lectura = Lectura(emptyList(), qr = null, imagen = "content://foto")

    @Test
    fun la_lectura_espera_hasta_que_la_captura_la_recibe() {
        val vm = EscaneoViewModel { lectura }

        vm.leer("content://foto")
        assertSame(lectura, vm.estado.value.lectura)

        vm.entregada(sirvio = true)
        assertEquals(EstadoEscaneo(), vm.estado.value)
    }

    @Test
    fun una_foto_que_no_se_lee_o_no_trae_nada_es_un_fallo() {
        val rota = EscaneoViewModel { throw IOException("sin imagen") }
        rota.leer("content://foto")
        assertEquals(EstadoEscaneo(fallo = true), rota.estado.value)

        val vacia = EscaneoViewModel { lectura }
        vacia.leer("content://foto")
        vacia.entregada(sirvio = false)
        assertEquals(EstadoEscaneo(fallo = true), vacia.estado.value)
    }

    @Test
    fun cerrar_la_captura_descarta_la_lectura_en_camino() {
        val enCamino = CompletableDeferred<Lectura>()
        val vm = EscaneoViewModel { enCamino.await() }

        vm.leer("content://foto")
        vm.descartar()
        enCamino.complete(lectura)

        assertEquals("no debe llenar la siguiente captura", EstadoEscaneo(), vm.estado.value)
    }
}
