package io.github.joako601.finanzas.ui.tarjetas

import io.github.joako601.finanzas.ui.tarjetas.TarjetasDePrueba.debito
import io.github.joako601.finanzas.ui.tarjetas.TarjetasDePrueba.estadoOctubre
import io.github.joako601.finanzas.ui.tarjetas.TarjetasDePrueba.nu
import io.github.joako601.finanzas.ui.tarjetas.TarjetasDePrueba.saldo
import io.github.joako601.finanzas.ui.tarjetas.TarjetasDePrueba.resumen
import io.github.joako601.finanzas.core.domain.tarjetas.ServicioTarjetas
import io.github.joako601.finanzas.core.domain.tarjetas.SituacionTarjeta
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class EstadoDeCuentaViewModelTest {

    private val libro = TarjetasDePrueba.libro(listOf(saldo(nu.cuenta, -250_000), saldo(debito, 1_000_000)))
    private val tarjetas = TarjetasFalso(listOf(nu), listOf(estadoOctubre))

    @Before
    fun antes() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun despues() = Dispatchers.resetMain()

    private fun viewModel(hoy: LocalDate) = EstadoDeCuentaViewModel(tarjetas, ServicioTarjetas(libro, tarjetas)) { hoy }

    @Test
    fun capturar_con_un_estado_vencido_de_un_ciclo_anterior_abre_el_corte_nuevo() = runTest {
        // 10 de diciembre: ya pasó el límite predicho del corte del 15 de noviembre y no se capturó.
        val vm = viewModel(LocalDate(2026, 12, 10))
        val resumen = resumen(libro, tarjetas, LocalDate(2026, 12, 10))
        assertTrue(resumen.situacion is SituacionTarjeta.EnCiclo)

        vm.abrir(resumen)

        val captura = vm.captura.value!!
        // Debe abrir el corte del 15 de noviembre en blanco, no editar el de octubre.
        assertEquals(LocalDate(2026, 11, 15), captura.fechaCorte)
        assertNull(captura.fechaCorteOriginal)
        assertEquals("", captura.pagoSinIntereses)
    }

    @Test
    fun eliminar_un_estado_de_cuenta_capturado_pide_confirmacion_y_lo_borra() = runTest {
        // 1 de noviembre: el estado de octubre sigue por pagar, así que capturar lo abre para editar.
        val vm = viewModel(LocalDate(2026, 11, 1))
        vm.abrir(resumen(libro, tarjetas, LocalDate(2026, 11, 1)))
        assertEquals(estadoOctubre.fechaCorte, vm.captura.value?.fechaCorteOriginal)

        vm.eliminar()
        assertEquals(1, tarjetas.observarEstadosDeCuenta().first().size)

        vm.pedirEliminar()
        vm.eliminar()

        assertNull(vm.captura.value)
        assertTrue(tarjetas.observarEstadosDeCuenta().first().isEmpty())
    }
}
