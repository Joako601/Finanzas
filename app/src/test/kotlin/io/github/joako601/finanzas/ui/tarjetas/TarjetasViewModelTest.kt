package io.github.joako601.finanzas.ui.tarjetas

import io.github.joako601.finanzas.ui.tarjetas.TarjetasDePrueba.estadoOctubre
import io.github.joako601.finanzas.ui.tarjetas.TarjetasDePrueba.nu
import io.github.joako601.finanzas.ui.tarjetas.TarjetasDePrueba.saldo
import io.github.joako601.finanzas.ui.tarjetas.TarjetasDePrueba.resumen
import io.github.joako601.finanzas.ui.movimientos.LibroEnMemoria
import io.github.joako601.finanzas.core.domain.tarjetas.ErrorTarjeta
import kotlinx.coroutines.flow.flowOf
import io.github.joako601.finanzas.core.domain.tarjetas.CalendarioTarjeta
import io.github.joako601.finanzas.core.domain.tarjetas.CalendarioBancario
import io.github.joako601.finanzas.core.domain.tarjetas.AjusteInhabil
import io.github.joako601.finanzas.core.domain.dinero.Dinero
import io.github.joako601.finanzas.core.domain.libro.Movimiento
import io.github.joako601.finanzas.core.domain.tarjetas.ServicioTarjetas
import io.github.joako601.finanzas.core.domain.tarjetas.Tarjeta
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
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
class TarjetasViewModelTest {

    @Before
    fun antes() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun despues() = Dispatchers.resetMain()

    private lateinit var libro: LibroEnMemoria
    private lateinit var tarjetas: TarjetasFalso

    private suspend fun TestScope.viewModel(
        hoy: LocalDate,
        movimientos: List<Movimiento>,
        tarjeta: Tarjeta = nu,
        calendario: Flow<CalendarioBancario> = flowOf(CalendarioBancario.NINGUNO),
        cetes: Double? = null,
    ): TarjetasViewModel {
        libro = TarjetasDePrueba.libro(movimientos)
        tarjetas = TarjetasFalso(listOf(tarjeta), listOf(estadoOctubre))
        val vm = TarjetasViewModel(libro, tarjetas, ServicioTarjetas(libro, tarjetas), { hoy }, calendario, flowOf(cetes))
        backgroundScope.launch { vm.estado.collect {} }
        vm.estado.first { it.tarjetas.isNotEmpty() }
        return vm
    }

    @Test
    fun terminacion_incompleta_no_deja_crear_ni_editar_la_tarjeta() = runTest {
        val vm = viewModel(LocalDate(2026, 12, 7), emptyList())

        vm.abrirNuevaTarjeta("BBVA crédito", "12")
        vm.editarNuevaTarjeta { copy(linea = "30000", diaCorte = "15", diaLimite = "5") }
        vm.guardarNuevaTarjeta()
        assertEquals(setOf(ErrorTarjeta.TERMINACION_INVALIDA), vm.nuevaTarjeta.value?.errores)

        vm.abrirEdicionTarjeta(nu)
        vm.editarTarjetaExistente { copy(terminacion = "999") }
        vm.guardarEdicionTarjeta()
        assertEquals(setOf(ErrorTarjeta.TERMINACION_INVALIDA), vm.edicionTarjeta.value?.errores)
    }

    @Test
    fun limite_predicho_en_dia_inhabil_pide_elegir_y_luego_muestra_la_fecha_ajustada() = runTest {
        // 17 de noviembre: el corte del 15 no se ha capturado.
        val nominal = CalendarioTarjeta.limiteParaCorte(nu, LocalDate(2026, 11, 15))
        val calendario = MutableStateFlow(CalendarioBancario(setOf(nominal)))
        val vm = viewModel(LocalDate(2026, 11, 17), listOf(saldo(nu.cuenta, -250_000)), calendario = calendario)
        assertEquals(FechaInhabil(nominal, null), vm.estado.value.tarjetas.single().fechaInhabil)

        calendario.value = calendario.value.copy(ajustes = mapOf(nu.id to AjusteInhabil.ANTERIOR))

        val ajustada = vm.estado.first { it.tarjetas.single().fechaInhabil?.ajustada != null }.tarjetas.single().fechaInhabil!!
        assertTrue(ajustada.ajustada!! < nominal)
        assertTrue(!calendario.value.esInhabil(ajustada.ajustada!!))
    }

    @Test
    fun sin_datos_de_mercado_no_hay_fecha_inhabil_ni_comparacion() = runTest {
        val vm = viewModel(LocalDate(2026, 11, 17), listOf(saldo(nu.cuenta, -250_000)), tarjeta = nu.copy(tasaAnual = 60))
        val resumen = vm.estado.value.tarjetas.single()
        assertNull(resumen.fechaInhabil)
        assertNull(resumen.contraCetes)
    }

    @Test
    fun con_tasa_y_cetes_compara_la_deuda() = runTest {
        val vm = viewModel(
            LocalDate(2026, 11, 17), listOf(saldo(nu.cuenta, -250_000)), tarjeta = nu.copy(tasaAnual = 60), cetes = 7.25,
        )
        val comparacion = vm.estado.value.tarjetas.single().contraCetes!!
        // $2,500 de deuda: 60 % + IVA = $1,740 al año; en CETES al 7.25 % rendiría $181.25.
        assertEquals(Dinero.pesos(1_740), comparacion.costoAnualDeuda)
        assertEquals(Dinero(18_125), comparacion.rendimientoAnualReferencia)
    }

    @Test
    fun archivar_tarjeta_pide_confirmacion() = runTest {
        val vm = viewModel(LocalDate(2026, 11, 1), listOf(saldo(nu.cuenta, -250_000)))
        vm.abrirEdicionTarjeta(nu)

        vm.archivarTarjeta()
        assertTrue(libro.cuentasActuales().none { it.archivada })

        vm.pedirArchivarTarjeta()
        vm.archivarTarjeta()

        assertEquals(listOf(nu.id), libro.cuentasActuales().filter { it.archivada }.map { it.id })
        assertNull(vm.edicionTarjeta.value)
    }
}
