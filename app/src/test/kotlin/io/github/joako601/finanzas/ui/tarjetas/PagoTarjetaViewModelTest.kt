package io.github.joako601.finanzas.ui.tarjetas

import io.github.joako601.finanzas.ui.tarjetas.TarjetasDePrueba.capital
import io.github.joako601.finanzas.ui.tarjetas.TarjetasDePrueba.cuentas
import io.github.joako601.finanzas.ui.tarjetas.TarjetasDePrueba.debito
import io.github.joako601.finanzas.ui.tarjetas.TarjetasDePrueba.efectivo
import io.github.joako601.finanzas.ui.tarjetas.TarjetasDePrueba.estadoOctubre
import io.github.joako601.finanzas.ui.tarjetas.TarjetasDePrueba.nu
import io.github.joako601.finanzas.ui.tarjetas.TarjetasDePrueba.saldo
import io.github.joako601.finanzas.ui.tarjetas.TarjetasDePrueba.resumen
import io.github.joako601.finanzas.core.domain.libro.ErrorRegistro
import io.github.joako601.finanzas.core.domain.libro.ServicioLibro
import io.github.joako601.finanzas.ui.movimientos.LibroEnMemoria
import io.github.joako601.finanzas.core.domain.dinero.Dinero
import io.github.joako601.finanzas.core.domain.libro.Cuenta
import io.github.joako601.finanzas.core.domain.libro.Movimiento
import io.github.joako601.finanzas.core.domain.libro.MovimientoId
import io.github.joako601.finanzas.core.domain.libro.Registro
import io.github.joako601.finanzas.core.domain.libro.resumir
import io.github.joako601.finanzas.core.domain.tarjetas.AnalizadorTarjeta
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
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
class PagoTarjetaViewModelTest {

    private val hoy = LocalDate(2026, 11, 1)
    private val tarjetas = TarjetasFalso(listOf(nu), listOf(estadoOctubre))
    private lateinit var libro: LibroEnMemoria

    @Before
    fun antes() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun despues() = Dispatchers.resetMain()

    /** Suscribe las cuentas como lo haría la pantalla y espera a que carguen. */
    private suspend fun TestScope.viewModel(movimientos: List<Movimiento>, conCuentas: List<Cuenta> = cuentas): PagoTarjetaViewModel {
        libro = TarjetasDePrueba.libro(movimientos, conCuentas)
        val vm = PagoTarjetaViewModel(libro, tarjetas, ServicioLibro(libro)) { hoy }
        backgroundScope.launch { vm.cuentasParaPagar.collect {} }
        vm.cuentasParaPagar.first { it.cuentas.isNotEmpty() }
        return vm
    }

    @Test
    fun la_tasa_elegida_al_simular_queda_guardada_en_la_tarjeta() = runTest {
        val vm = viewModel(listOf(saldo(nu.cuenta, -250_000), saldo(debito, 500_000)))
        vm.abrir(resumen(libro, tarjetas, hoy))
        assertEquals(AnalizadorTarjeta.TASA_ANUAL_REFERENCIA_MEXICO, vm.pago.value?.tasaAnualPorcentaje)

        vm.editar { copy(tasaAnualPorcentaje = 90) }
        vm.cerrar()

        // Al volver a abrir, la simulación parte de la tasa guardada.
        vm.abrir(resumen(libro, tarjetas, hoy))
        assertEquals(90, vm.pago.value?.tasaAnualPorcentaje)
    }

    @Test
    fun pagar_preselecciona_la_primera_cuenta_que_cubre_el_pago() = runTest {
        val vm = viewModel(listOf(saldo(nu.cuenta, -250_000), saldo(debito, 10_000), saldo(efectivo, 500_000)),
        )

        vm.abrir(resumen(libro, tarjetas, hoy))

        assertEquals("2500", vm.pago.value?.montoTexto)
        assertEquals(efectivo.id, vm.pago.value?.desdeId)
    }

    @Test
    fun si_ninguna_cuenta_cubre_el_pago_preselecciona_la_primera() = runTest {
        val vm = viewModel(listOf(saldo(nu.cuenta, -250_000), saldo(debito, 10_000), saldo(efectivo, 20_000)),
        )

        vm.abrir(resumen(libro, tarjetas, hoy))

        assertEquals(debito.id, vm.pago.value?.desdeId)
    }

    @Test
    fun pagar_mas_que_el_saldo_de_la_cuenta_no_guarda_y_dice_cuanto_hay() = runTest {
        val vm = viewModel(listOf(saldo(nu.cuenta, -250_000), saldo(debito, 10_000)))
        vm.abrir(resumen(libro, tarjetas, hoy))

        vm.editar { copy(montoTexto = "2500", desdeId = debito.id) }
        vm.guardar()

        assertEquals(setOf(ErrorRegistro.SIN_FONDOS), vm.pago.value?.errores)
        assertEquals(Dinero.pesos(100), vm.pago.value?.disponible)
    }

    @Test
    fun editar_un_pago_cuenta_lo_que_ya_habia_salido_de_su_cuenta() = runTest {
        // Débito quedó en $0 justo por este pago de $500: corregirlo a $500 sigue cabiendo.
        val pago = Registro.pagoDeTarjeta(LocalDate(2026, 11, 1), Dinero.pesos(500), debito, nu.cuenta).copy(id = MovimientoId(9))
        val vm = viewModel(listOf(saldo(nu.cuenta, -250_000), saldo(debito, 50_000), pago))
        vm.abrirEdicion(pago.resumir(cuentas.associateBy { it.id }), nu)

        vm.editar { copy(montoTexto = "501") }
        vm.guardar()
        assertEquals(setOf(ErrorRegistro.SIN_FONDOS), vm.pago.value?.errores)

        vm.editar { copy(montoTexto = "500", nota = "quincena") }
        vm.guardar()
        assertNull(vm.pago.value)
    }

    @Test
    fun editar_un_pago_a_tarjeta_conserva_su_id_y_cambia_monto_y_cuenta() = runTest {
        val pago = Registro.pagoDeTarjeta(LocalDate(2026, 11, 1), Dinero.pesos(500), debito, nu.cuenta, "quincena")
            .copy(id = MovimientoId(9))
        val vm = viewModel(listOf(saldo(nu.cuenta, -250_000), saldo(efectivo, 500_000), pago))
        val resumen = pago.resumir(cuentas.associateBy { it.id })

        vm.abrirEdicion(resumen, nu)
        assertEquals("500", vm.pago.value?.montoTexto)
        assertEquals(debito.id, vm.pago.value?.desdeId)
        assertNull("sin sugerencias: la deuda ya descuenta este pago", vm.pago.value?.analisis)

        vm.editar { copy(montoTexto = "750", desdeId = efectivo.id) }
        vm.guardar()

        assertNull(vm.pago.value)
        val guardado = libro.movimientos.value.single { it.id == MovimientoId(9) }
        assertEquals(MovimientoId(9), guardado.id)
        assertEquals("quincena", guardado.descripcion)
        assertEquals(-Dinero.pesos(750), guardado.asientos.single { it.cuenta == efectivo.id }.monto)
    }

    @Test
    fun editar_un_pago_cuya_cuenta_origen_se_archivo_se_puede_guardar() = runTest {
        val debitoArchivado = debito.copy(archivada = true)
        val pago = Registro.pagoDeTarjeta(LocalDate(2026, 11, 1), Dinero.pesos(500), debitoArchivado, nu.cuenta)
            .copy(id = MovimientoId(9))
        val cuentas = listOf(debitoArchivado, efectivo, capital, nu.cuenta)
        val vm = viewModel(listOf(saldo(nu.cuenta, -250_000), saldo(efectivo, 500_000), saldo(debitoArchivado, 100_000), pago),
            cuentas,
        )

        vm.abrirEdicion(pago.resumir(cuentas.associateBy { it.id }), nu)
        vm.editar { copy(montoTexto = "600") }
        vm.guardar()

        assertNull("se guardó sin pedir otra cuenta", vm.pago.value)
        assertEquals(-Dinero.pesos(600), libro.movimientos.value.single { it.id == MovimientoId(9) }.asientos.single { it.cuenta == debito.id }.monto)
    }

    @Test
    fun cambiar_de_cuenta_quita_el_aviso_de_fondos_de_la_anterior() = runTest {
        val vm = viewModel(listOf(saldo(nu.cuenta, -250_000), saldo(debito, 10_000), saldo(efectivo, 500_000)))
        vm.abrir(resumen(libro, tarjetas, hoy))
        vm.editar { copy(montoTexto = "2500", desdeId = debito.id) }
        vm.guardar()
        assertEquals(setOf(ErrorRegistro.SIN_FONDOS), vm.pago.value?.errores)

        vm.seleccionarCuenta(efectivo.id)
        assertTrue(vm.pago.value!!.errores.isEmpty())
        assertNull(vm.pago.value?.disponible)

        vm.guardar()
        assertNull(vm.pago.value)
    }

    @Test
    fun pagar_sin_monto_marca_el_monto_y_no_guarda() = runTest {
        val vm = viewModel(listOf(saldo(nu.cuenta, -250_000), saldo(debito, 500_000)))
        vm.abrir(resumen(libro, tarjetas, hoy))
        vm.editar { copy(montoTexto = "") }
        vm.guardar()

        assertEquals(setOf(ErrorRegistro.MONTO_VACIO), vm.pago.value?.errores)
        assertEquals(false, vm.pago.value?.guardando)
        assertEquals(2, libro.movimientos.value.size)
    }
}
