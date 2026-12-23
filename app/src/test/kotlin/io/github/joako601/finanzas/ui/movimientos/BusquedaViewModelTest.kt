package io.github.joako601.finanzas.ui.movimientos

import kotlinx.coroutines.test.TestScope
import io.github.joako601.finanzas.ui.cuentas.CuentasViewModel
import io.github.joako601.finanzas.ui.cuentas.SaldoCuenta
import io.github.joako601.finanzas.ui.movimientos.DePrueba.comida
import io.github.joako601.finanzas.ui.movimientos.DePrueba.debito
import io.github.joako601.finanzas.ui.movimientos.DePrueba.efectivo
import io.github.joako601.finanzas.ui.movimientos.DePrueba.hoy
import io.github.joako601.finanzas.ui.movimientos.DePrueba.super_
import io.github.joako601.finanzas.core.domain.dinero.Dinero
import io.github.joako601.finanzas.core.domain.libro.ClaseMovimiento
import io.github.joako601.finanzas.core.domain.libro.Registro
import io.github.joako601.finanzas.core.domain.libro.ServicioLibro
import io.github.joako601.finanzas.core.domain.libro.TipoCuenta
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BusquedaViewModelTest {

    private val libro = DePrueba.libro()

    @Before
    fun antes() = Dispatchers.setMain(UnconfinedTestDispatcher())

    private lateinit var abierto: BusquedaViewModel

    /** El filtro corre en otro hilo: se espera a que termine de cancelarse antes de quitar Main. */
    @After
    fun despues() {
        runBlocking { abierto.viewModelScope.coroutineContext.job.cancelAndJoin() }
        Dispatchers.resetMain()
    }

    /** Suscribe el resultado como lo haría la pantalla. */
    private fun TestScope.viewModel() = BusquedaViewModel(libro).also { vm ->
        abierto = vm
        backgroundScope.launch { vm.resultado.collect {} }
    }

    @Test
    fun buscar_por_texto_sin_acentos_en_nota_o_categoria_y_sumar_el_neto() = runTest {
        libro.registrar(Registro.gasto(LocalDate(2026, 11, 3), Dinero.pesos(300), efectivo, super_, "despensa"))
        libro.registrar(Registro.gasto(LocalDate(2026, 11, 4), Dinero.pesos(120), debito, comida, "super tacos"))
        libro.registrar(Registro.gasto(LocalDate(2026, 10, 30), Dinero.pesos(50), efectivo, super_, ""))
        val vm = viewModel()
        vm.abrir()

        vm.cambiar { copy(texto = "SUPER") }
        val porTexto = vm.resultado.first { it?.conteo == 3 }!!
        // Sin tipo elegido el total es el neto: tres gastos restan.
        assertEquals(-Dinero.pesos(470), porTexto.total)

        vm.cambiar { copy(mes = LocalDate(2026, 11, 1), cuentaId = efectivo.id) }
        val filtrado = vm.resultado.first { it?.conteo == 1 }!!
        assertEquals(LocalDate(2026, 11, 3), filtrado.dias.single().fecha)

        vm.cambiar { Filtro(clase = ClaseMovimiento.GASTO) }
        assertEquals(Dinero.pesos(470), vm.resultado.first { it?.conteo == 3 }!!.total)

        vm.cerrar()
        assertEquals(null, vm.resultado.first { it == null })
    }

    @Test
    fun buscar_a_una_persona_encuentra_su_saldo_y_lo_que_se_le_entrego() = runTest {
        val jose = ServicioLibro(libro).crearCuentaDeDinero("José", Dinero.pesos(500), hoy, tipo = TipoCuenta.PERSONA)
        libro.registrar(Registro.transferencia(hoy, Dinero.pesos(200), debito, jose))
        libro.registrar(Registro.transferencia(hoy, Dinero.pesos(100), debito, efectivo))
        val vm = viewModel()
        vm.abrir()

        vm.cambiar { copy(texto = "jose") }
        assertEquals(2, vm.resultado.first { it != null && it.conteo < 3 }!!.conteo)
        // Las cuentas propias siguen saliendo solo con su filtro.
        vm.cambiar { copy(texto = "efectivo") }
        assertEquals(0, vm.resultado.first { it?.conteo != 2 }!!.conteo)
    }

    @Test
    fun filtrar_por_categoria_y_total_del_dia_con_la_misma_regla() = runTest {
        libro.registrar(Registro.gasto(LocalDate(2026, 11, 3), Dinero.pesos(300), efectivo, super_, ""))
        libro.registrar(Registro.gasto(LocalDate(2026, 11, 3), Dinero.pesos(120), efectivo, comida, ""))
        libro.registrar(Registro.gasto(LocalDate(2026, 11, 4), Dinero.pesos(80), debito, comida, ""))
        val vm = viewModel()
        vm.abrir()

        vm.cambiar { copy(categoriaId = comida.id) }
        val porCategoria = vm.resultado.first { it?.conteo == 2 }!!
        assertEquals(-Dinero.pesos(200), porCategoria.total)

        // El día 3 tiene dos gastos: su total neto es −420; con tipo Gasto, +420.
        val dia3 = diasDe(libro.movimientos.value, libro.cuentasActuales().associateBy { it.id }).single { it.fecha == LocalDate(2026, 11, 3) }.movimientos
        assertEquals(-Dinero.pesos(420), totalDe(dia3, null))
        assertEquals(Dinero.pesos(420), totalDe(dia3, ClaseMovimiento.GASTO))
    }

    @Test
    fun ver_movimientos_de_una_cuenta_cierra_la_edicion_y_filtra_por_ella() = runTest {
        val vm = viewModel()
        val cuentas = CuentasViewModel(libro, ServicioLibro(libro), { hoy })
        cuentas.abrirEditarCuenta(SaldoCuenta(debito, Dinero.pesos(10_000)))

        // Lo que hace "Ver movimientos" del diálogo de cuenta en Inicio.
        cuentas.cerrarNuevaCuenta()
        vm.verMovimientosDe(debito.id)

        assertNull(cuentas.nuevaCuenta.value)
        assertEquals(Filtro(cuentaId = debito.id), vm.filtro.value)
    }
}
