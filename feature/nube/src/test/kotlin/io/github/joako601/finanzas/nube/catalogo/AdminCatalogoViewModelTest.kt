package io.github.joako601.finanzas.nube.catalogo

import io.github.joako601.finanzas.nube.R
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AdminCatalogoViewModelTest {

    private val despachador = StandardTestDispatcher()
    private val metodos = mutableListOf<String>()
    private var recargas = 0
    private var codigo = 200

    private val borrador = BorradorProducto(
        nombre = "Azul", entidad = "BBVA", categoria = "Tarjeta de crédito", costo = "748",
        periodicidad = "Anual", detalle = "d", fuente = "f",
    )
    private val producto = borrador.aProducto(id = 7)

    @Before
    fun configurar() = Dispatchers.setMain(despachador)

    @After
    fun limpiar() = Dispatchers.resetMain()

    private fun viewModel() = AdminCatalogoViewModel(
        RepositorioAdminCatalogo(
            clienteDePrueba(despachador) { metodo ->
                metodos += metodo
                ResultadoTransporte.Respuesta(codigo, "")
            },
        ),
        recargar = { recargas++ },
    )

    @Test
    fun un_borrador_incompleto_marca_errores_y_no_llama() = runTest(despachador) {
        val vm = viewModel()
        vm.abrirHoja(ModoHoja.NUEVO, null, BorradorProducto())
        vm.guardar()
        advanceUntilIdle()

        assertTrue(vm.estado.value.hoja!!.intentado)
        assertFalse(vm.estado.value.hoja!!.guardando)
        assertTrue(metodos.isEmpty())
    }

    @Test
    fun guardar_dos_veces_seguidas_crea_un_solo_producto() = runTest(despachador) {
        val vm = viewModel()
        vm.abrirHoja(ModoHoja.NUEVO, null, borrador)
        vm.guardar()
        vm.guardar()
        advanceUntilIdle()
        vm.guardar() // Mientras la hoja baja.
        advanceUntilIdle()

        assertEquals(listOf("POST"), metodos)
        assertEquals(1, recargas)
        assertTrue(vm.estado.value.hoja!!.guardada)
        assertEquals(R.string.admin_creado_ok, vm.estado.value.aviso?.texto)
    }

    @Test
    fun si_falla_al_guardar_conserva_lo_escrito_y_deja_reintentar() = runTest(despachador) {
        codigo = 500
        val vm = viewModel()
        vm.abrirHoja(ModoHoja.EDITAR, 7, borrador)
        vm.editarBorrador(borrador.copy(nombre = "Oro"))
        vm.guardar()
        advanceUntilIdle()

        val hoja = vm.estado.value.hoja!!
        assertEquals("Oro", hoja.borrador.nombre)
        assertEquals(R.string.admin_error_servidor, hoja.error)
        assertFalse(hoja.guardando)
        assertEquals(0, recargas)

        codigo = 200
        vm.guardar()
        advanceUntilIdle()
        assertEquals(listOf("PUT", "PUT"), metodos)
        assertTrue(vm.estado.value.hoja!!.guardada)
    }

    @Test
    fun eliminar_no_se_puede_cancelar_a_medias_y_avisa_el_error() = runTest(despachador) {
        codigo = 404
        val vm = viewModel()
        vm.pedirEliminar(producto)
        vm.eliminar()
        vm.cancelarEliminar()
        assertEquals(producto, vm.estado.value.porEliminar)
        advanceUntilIdle()

        assertNull(vm.estado.value.porEliminar)
        assertEquals(listOf("DELETE"), metodos)
        assertEquals(R.string.admin_error_no_existe, vm.estado.value.aviso?.texto)
    }

    @Test
    fun verificar_marca_ocupado_cada_producto_por_separado() = runTest(despachador) {
        val vm = viewModel()
        vm.cambiarVerificado(producto, true)
        vm.cambiarVerificado(producto.copy(id = 8), true)
        assertEquals(setOf(7L, 8L), vm.estado.value.ocupados)
        advanceUntilIdle()

        assertTrue(vm.estado.value.ocupados.isEmpty())
        assertEquals(2, recargas)
    }
}
