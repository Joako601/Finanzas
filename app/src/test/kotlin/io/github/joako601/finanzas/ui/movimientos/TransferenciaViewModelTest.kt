package io.github.joako601.finanzas.ui.movimientos

import io.github.joako601.finanzas.core.domain.libro.Asiento
import io.github.joako601.finanzas.core.domain.libro.resumir
import io.github.joako601.finanzas.ui.movimientos.DePrueba.debito
import io.github.joako601.finanzas.ui.movimientos.DePrueba.efectivo
import io.github.joako601.finanzas.ui.movimientos.DePrueba.hoy
import io.github.joako601.finanzas.ui.movimientos.DePrueba.nu
import io.github.joako601.finanzas.core.domain.dinero.Dinero
import io.github.joako601.finanzas.core.domain.libro.ErrorRegistro
import io.github.joako601.finanzas.core.domain.libro.Movimiento
import io.github.joako601.finanzas.core.domain.libro.MovimientoId
import io.github.joako601.finanzas.core.domain.libro.Registro
import io.github.joako601.finanzas.core.domain.libro.ServicioLibro
import io.github.joako601.finanzas.core.domain.libro.TipoCuenta
import io.github.joako601.finanzas.core.domain.libro.saldosPorCuenta
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TransferenciaViewModelTest {

    private val libro = DePrueba.libro()

    @Before
    fun antes() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun despues() = Dispatchers.resetMain()

    private fun viewModel() = TransferenciaViewModel(libro, ServicioLibro(libro)) { hoy }

    private fun resumenDe(id: MovimientoId) =
        libro.movimientos.value.single { it.id == id }.resumir(libro.cuentasActuales().associateBy { it.id })

    @Test
    fun transferir_propone_dos_cuentas_distintas_y_registra() = runTest {
        val vm = viewModel()

        vm.abrir()
        val propuesta = vm.transferencia.value!!
        assertEquals(efectivo.id, propuesta.desdeId)
        assertEquals(debito.id, propuesta.haciaId)

        vm.editar { copy(montoTexto = "500", desdeId = debito.id, haciaId = efectivo.id, nota = "cajero") }
        vm.guardar()

        assertNull(vm.transferencia.value)
        val saldos = saldosPorCuenta(libro.movimientos.value)
        assertEquals(Dinero.pesos(500), saldos[efectivo.id])
        assertEquals(-Dinero.pesos(500), saldos[debito.id])
    }

    @Test
    fun transferir_a_la_misma_cuenta_muestra_el_error() = runTest {
        val vm = viewModel()
        vm.abrir()

        vm.editar { copy(montoTexto = "500", haciaId = desdeId) }
        vm.guardar()

        assertEquals(setOf(ErrorRegistro.MISMA_CUENTA), vm.transferencia.value!!.errores)
        assertTrue(libro.movimientos.value.isEmpty())
    }

    @Test
    fun editar_una_transferencia_actualiza_la_misma() = runTest {
        val id = libro.registrar(Registro.transferencia(hoy, Dinero.pesos(500), debito, efectivo, "cajero"))
        val vm = viewModel()

        vm.abrirEdicion(resumenDe(id))
        val abierta = vm.transferencia.value!!
        assertEquals(id, abierta.editando)
        assertEquals(debito.id, abierta.desdeId)
        assertEquals(efectivo.id, abierta.haciaId)
        assertEquals("500", abierta.montoTexto)

        vm.editar { copy(montoTexto = "700") }
        vm.guardar()

        val unico = libro.movimientos.value.single()
        assertEquals(id, unico.id)
        assertEquals(Dinero.pesos(700), saldosPorCuenta(listOf(unico))[efectivo.id])
    }

    @Test
    fun repetir_hoy_una_transferencia() = runTest {
        val id = libro.registrar(Registro.transferencia(LocalDate(2026, 11, 2), Dinero.pesos(500), debito, efectivo, "cajero"))
        val vm = viewModel()
        vm.abrirEdicion(resumenDe(id))

        vm.repetirHoy()
        vm.guardar()

        assertEquals(2, libro.movimientos.value.size)
        assertEquals(hoy, libro.movimientos.value.single { it.id != id }.fecha)
    }

    @Test
    fun una_transferencia_que_toca_una_tarjeta_no_se_abre_para_editar() = runTest {
        // Disposición de efectivo: sube la deuda de la tarjeta y entra dinero a efectivo.
        val id = libro.registrar(
            Movimiento(
                null, hoy, "",
                listOf(
                    Asiento(efectivo.id, Dinero.pesos(1_000)),
                    Asiento(nu.id, -Dinero.pesos(1_000)),
                ),
            ),
        )
        val vm = viewModel()
        val resumen = resumenDe(id)

        assertFalse(resumen.esTransferenciaEditable)
        vm.abrirEdicion(resumen)
        assertNull(vm.transferencia.value)
    }

    @Test
    fun transferir_mas_que_el_saldo_no_guarda_y_dice_cuanto_hay() = runTest {
        val vm = viewModel()
        vm.abrir()
        vm.editar { copy(montoTexto = "10000.01") }
        vm.guardar()

        assertEquals(setOf(ErrorRegistro.SIN_FONDOS), vm.transferencia.value!!.errores)
        assertEquals(Dinero.pesos(10_000), vm.transferencia.value!!.disponible)
        assertTrue(libro.movimientos.value.isEmpty())

        vm.editar { copy(montoTexto = "10000") }
        assertTrue("el error se quita al corregir", vm.transferencia.value!!.errores.isEmpty())
        vm.guardar()
        assertNull(vm.transferencia.value)
    }

    @Test
    fun una_transferencia_con_cuenta_archivada_la_conserva_al_editar_pero_no_al_repetir() = runTest {
        val id = libro.registrar(Registro.transferencia(hoy, Dinero.pesos(500), debito, efectivo))
        libro.cambiarArchivada(debito.id, archivada = true)
        val vm = viewModel()

        vm.abrirEdicion(resumenDe(id))
        assertEquals(listOf(efectivo.id, debito.id), vm.transferencia.value!!.cuentas.map { it.id })

        vm.repetirHoy()
        assertEquals(listOf(efectivo.id), vm.transferencia.value!!.cuentas.map { it.id })
    }

    @Test
    fun si_la_base_falla_al_editar_queda_el_aviso_y_el_formulario() = runTest {
        val id = libro.registrar(Registro.transferencia(hoy, Dinero.pesos(500), debito, efectivo))
        libro.fallarAlActualizar = true
        val vm = viewModel()
        vm.abrirEdicion(resumenDe(id))
        vm.guardar()

        assertEquals(true, vm.transferencia.value?.errorAlGuardar)
        assertEquals(false, vm.transferencia.value?.guardando)
    }

    // ---- Me deben / Debo (D-035) ----

    @Test
    fun le_di_y_me_dio_abren_en_el_sentido_correcto_y_registran() = runTest {
        val ana = libro.crearCuenta("Ana", TipoCuenta.PERSONA)
        val vm = viewModel()

        vm.abrir(ana, leDoy = true)
        assertEquals(efectivo.id to ana.id, vm.transferencia.value!!.let { it.desdeId to it.haciaId })
        vm.editar { copy(montoTexto = "500") }
        vm.guardar()
        assertNull(vm.transferencia.value)
        assertEquals(Dinero.pesos(500), saldosPorCuenta(libro.movimientos.value)[ana.id])

        // Me da más de lo que debía: no se limita y quedo a deber.
        vm.abrir(ana, leDoy = false)
        assertEquals(ana.id to efectivo.id, vm.transferencia.value!!.let { it.desdeId to it.haciaId })
        vm.editar { copy(montoTexto = "700") }
        vm.guardar()
        assertNull(vm.transferencia.value)
        val saldos = saldosPorCuenta(libro.movimientos.value)
        assertEquals(-Dinero.pesos(200), saldos[ana.id])
        assertEquals(Dinero.pesos(200), saldos[efectivo.id])
    }

    @Test
    fun una_transferencia_normal_no_ofrece_personas() = runTest {
        libro.crearCuenta("Ana", TipoCuenta.PERSONA)
        val vm = viewModel()

        vm.abrir()

        assertEquals(listOf(efectivo, debito), vm.transferencia.value!!.cuentas)
    }

    @Test
    fun editar_un_prestamo_actualiza_el_mismo() = runTest {
        val ana = libro.crearCuenta("Ana", TipoCuenta.PERSONA)
        val id = libro.registrar(Registro.transferencia(hoy, Dinero.pesos(500), debito, ana, "cena"))
        val vm = viewModel()
        assertTrue(resumenDe(id).esTransferenciaEditable)

        vm.abrirEdicion(resumenDe(id))
        val abierta = vm.transferencia.value!!
        assertEquals(debito to ana, abierta.desde to abierta.hacia)
        assertEquals("500", abierta.montoTexto)
        vm.editar { copy(montoTexto = "650", desdeId = efectivo.id) }
        vm.guardar()

        assertNull(vm.transferencia.value)
        val unico = libro.movimientos.value.single()
        assertEquals(id, unico.id)
        assertEquals(mapOf(ana.id to Dinero.pesos(650), efectivo.id to -Dinero.pesos(650)), saldosPorCuenta(listOf(unico)))
    }
}
