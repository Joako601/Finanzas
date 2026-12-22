package io.github.joako601.finanzas.nube.asistente

import io.github.joako601.finanzas.nube.red.ResultadoTransporte
import io.github.joako601.finanzas.nube.red.clienteDePrueba
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AsistenteViewModelTest {

    private val despachador = StandardTestDispatcher()
    private var respuesta: ResultadoTransporte = ResultadoTransporte.Respuesta(200, """{"respuesta":"Nu"}""")

    @Before
    fun configurar() = Dispatchers.setMain(despachador)

    @After
    fun limpiar() = Dispatchers.resetMain()

    private fun viewModel() = AsistenteViewModel(RepositorioAsistente(clienteDePrueba(despachador) { respuesta }))

    @Test
    fun mientras_piensa_ignora_otra_pregunta() = runTest(despachador) {
        val vm = viewModel()
        vm.escribir("¿la más barata?")
        vm.enviar(vm.estado.value.texto)
        vm.enviar("otra")
        assertTrue(vm.estado.value.pensando)
        assertEquals("", vm.estado.value.texto)
        advanceUntilIdle()

        assertEquals(
            EstadoAsistente(mensajes = listOf(Mensaje(true, "¿la más barata?"), Mensaje(false, "Nu"))),
            vm.estado.value,
        )
    }

    @Test
    fun reintentar_no_repite_la_pregunta_en_la_conversacion() = runTest(despachador) {
        val vm = viewModel()
        val buena = respuesta
        respuesta = ResultadoTransporte.ErrorRed
        vm.enviar("hola")
        advanceUntilIdle()
        assertEquals(ResultadoAsistente.SinConexion, vm.estado.value.error)

        respuesta = buena
        vm.reintentar()
        advanceUntilIdle()
        assertNull(vm.estado.value.error)
        assertEquals(listOf(Mensaje(true, "hola"), Mensaje(false, "Nu")), vm.estado.value.mensajes)
    }

    @Test
    fun cerrar_vacia_la_conversacion_y_descarta_la_respuesta_en_camino() = runTest(despachador) {
        val vm = viewModel()
        vm.enviar("hola")
        vm.cerrar()
        advanceUntilIdle()
        assertEquals(EstadoAsistente(), vm.estado.value)
    }
}
