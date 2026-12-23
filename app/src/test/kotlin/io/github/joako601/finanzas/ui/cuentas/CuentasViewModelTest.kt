package io.github.joako601.finanzas.ui.cuentas

import io.github.joako601.finanzas.ui.movimientos.DePrueba
import io.github.joako601.finanzas.ui.movimientos.MovimientosViewModel
import io.github.joako601.finanzas.core.domain.dinero.Dinero
import io.github.joako601.finanzas.core.domain.libro.CuentaId
import io.github.joako601.finanzas.core.domain.libro.Registro
import io.github.joako601.finanzas.core.domain.libro.ServicioLibro
import io.github.joako601.finanzas.core.domain.libro.TipoCuenta
import io.github.joako601.finanzas.core.domain.libro.saldosPorCuenta
import io.github.joako601.finanzas.ui.movimientos.DePrueba.debito
import io.github.joako601.finanzas.ui.movimientos.DePrueba.efectivo
import io.github.joako601.finanzas.ui.movimientos.DePrueba.hoy
import io.github.joako601.finanzas.ui.movimientos.DePrueba.super_
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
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
class CuentasViewModelTest {

    private val libro = DePrueba.libro()

    @Before
    fun antes() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun despues() = Dispatchers.resetMain()

    /** Espera a que carguen las cuentas: [CuentasViewModel.puedeArchivar] las necesita. */
    private suspend fun cuentas(ultima: UltimaCuentaUsada = UltimaCuentaUsada.EnMemoria()): CuentasViewModel {
        val vm = CuentasViewModel(libro, ServicioLibro(libro), { hoy }, ultima)
        vm.estado.first { it.cuentasDeDinero.isNotEmpty() }
        return vm
    }

    @Test
    fun efectivo_no_se_archiva_y_reactivar_una_cuenta_la_devuelve() = runTest {
        val vm = cuentas()
        vm.cambiarArchivada(debito, archivada = true)
        vm.estado.first { e -> e.cuentasDeDinero.map { it.cuenta } == listOf(efectivo) }
        // Efectivo nunca se archiva, así que siempre queda al menos una cuenta de dinero.
        assertEquals(false, vm.puedeArchivar(efectivo))
        vm.cambiarArchivada(efectivo, archivada = true)
        assertEquals(listOf(efectivo), vm.estado.value.cuentasDeDinero.map { it.cuenta })
        assertEquals(listOf(debito.id), vm.estado.value.archivadas.map { it.cuenta.id })

        vm.cambiarArchivada(debito.copy(archivada = true), archivada = false)
        vm.estado.first { e -> e.cuentasDeDinero.size == 2 && e.archivadas.isEmpty() }
    }

    @Test
    fun editar_cuenta_con_saldo_negativo_conserva_el_signo_y_permite_ajustarlo() = runTest {
        libro.fondos = emptyMap()
        libro.registrar(Registro.gasto(hoy, Dinero.pesos(50), efectivo, super_))
        val vm = cuentas()
        vm.abrirEditarCuenta(SaldoCuenta(efectivo, -Dinero.pesos(50)))

        assertEquals("-50", vm.nuevaCuenta.value?.saldoTexto)

        vm.cambiarSaldoCuenta("-20.50")
        assertEquals("-20.50", vm.nuevaCuenta.value?.saldoTexto)
        vm.guardarNuevaCuenta()

        assertNull(vm.nuevaCuenta.value)
        // Queda exactamente lo escrito: un ajuste de +29.50 sobre los -50.00 del libro.
        assertEquals(Dinero(-2_050), saldosPorCuenta(libro.movimientos.value)[efectivo.id])
    }

    @Test
    fun archivar_cuenta_pide_confirmacion_y_la_saca_de_las_cuentas_sin_borrar_movimientos() = runTest {
        libro.registrar(Registro.gasto(hoy, Dinero.pesos(50), debito, super_))
        val vm = cuentas()
        vm.abrirEditarCuenta(SaldoCuenta(debito, -Dinero.pesos(50)))

        // Sin confirmar no pasa nada.
        vm.archivarCuenta()
        assertEquals(false, libro.observarCuentas().first().single { it.id == debito.id }.archivada)

        vm.pedirArchivarCuenta()
        assertTrue(vm.nuevaCuenta.value!!.confirmandoArchivar)
        vm.archivarCuenta()

        assertNull(vm.nuevaCuenta.value)
        assertTrue(libro.observarCuentas().first().single { it.id == debito.id }.archivada)
        vm.estado.first { e -> e.cuentasDeDinero.none { it.cuenta.id == debito.id } }
        assertEquals(1, libro.observarMovimientos().first().size)
    }

    @Test
    fun cancelar_archivar_vuelve_a_la_edicion() = runTest {
        val vm = cuentas()
        vm.abrirEditarCuenta(SaldoCuenta(efectivo, Dinero.CERO))
        vm.pedirArchivarCuenta()
        vm.cancelarArchivarCuenta()

        assertEquals(false, vm.nuevaCuenta.value!!.confirmandoArchivar)
        assertEquals(false, libro.observarCuentas().first().single { it.id == efectivo.id }.archivada)
    }

    @Test
    fun crear_cuenta_invoca_callback_con_el_id_creado() = runTest {
        val vm = cuentas()
        var creadaId: CuentaId? = null
        vm.abrirNuevaCuenta()
        vm.cambiarNombreCuenta("BBVA")
        vm.cambiarSaldoCuenta("1000")
        vm.guardarNuevaCuenta { creadaId = it }

        assertNull(vm.nuevaCuenta.value)
        assertTrue(creadaId != null)
        assertEquals("BBVA", libro.cuentasActuales().last().nombre)
    }

    @Test
    fun efectivo_solo_cambia_de_saldo_y_no_se_archiva() = runTest {
        libro.fondos = emptyMap()
        val vm = cuentas()
        assertTrue(vm.puedeArchivar(debito))
        assertEquals(false, vm.puedeArchivar(efectivo))

        vm.abrirEditarCuenta(SaldoCuenta(efectivo, Dinero.CERO))
        vm.cambiarNombreCuenta("Cartera")
        vm.cambiarSaldoCuenta("250")
        vm.guardarNuevaCuenta()

        assertNull(vm.nuevaCuenta.value)
        assertEquals("Efectivo", libro.cuentasActuales().single { it.id == efectivo.id }.nombre)
        assertEquals(Dinero.pesos(250), saldosPorCuenta(libro.movimientos.value)[efectivo.id])
    }

    @Test
    fun clabe_o_terminacion_mal_escritas_no_guardan_y_marcan_el_campo() = runTest {
        val vm = cuentas()
        vm.abrirNuevaCuenta()
        vm.cambiarNombreCuenta("BBVA débito")
        vm.cambiarClabe("002010077777777772") // dígito de control equivocado
        vm.cambiarTerminacion("12")
        val antes = libro.cuentasActuales().size
        vm.guardarNuevaCuenta()

        assertTrue(vm.nuevaCuenta.value!!.errorClabe)
        assertTrue(vm.nuevaCuenta.value!!.errorTerminacion)
        assertEquals(antes, libro.cuentasActuales().size)
    }

    @Test
    fun clabe_y_terminacion_se_guardan_se_precargan_y_se_pueden_quitar() = runTest {
        val vm = cuentas()
        vm.abrirNuevaCuenta()
        vm.cambiarNombreCuenta("BBVA débito")
        // Lo que no es dígito se descarta al escribir.
        vm.cambiarClabe("002 010 077777777771")
        vm.cambiarTerminacion("12-34")
        vm.guardarNuevaCuenta()

        assertNull(vm.nuevaCuenta.value)
        val creada = libro.cuentasActuales().last()
        assertEquals("002010077777777771", creada.clabe)
        assertEquals("1234", creada.terminacion)

        vm.abrirEditarCuenta(SaldoCuenta(creada, Dinero.CERO))
        assertEquals("002010077777777771", vm.nuevaCuenta.value?.clabe)
        assertEquals("1234", vm.nuevaCuenta.value?.terminacion)

        vm.cambiarClabe("")
        vm.guardarNuevaCuenta()
        assertNull(libro.cuentasActuales().single { it.id == creada.id }.clabe)
        assertEquals("1234", libro.cuentasActuales().single { it.id == creada.id }.terminacion)
    }

    @Test
    fun crear_o_archivar_una_cuenta_cambia_con_cual_abre_la_captura() = runTest {
        val ultima = UltimaCuentaUsada.EnMemoria(debito.id)
        val inicio = inicio(ultima)
        val vm = cuentas(ultima)
        assertEquals(debito.id, vm.cuentaAlRegistrar.value)

        // Archivar la última usada: la captura vuelve a abrir con la primera cuenta.
        vm.cambiarArchivada(debito, archivada = true)
        assertNull(vm.cuentaAlRegistrar.value)
        inicio.estado.first { e -> e.cuentasDeDinero.none { it.cuenta.id == debito.id } }
        inicio.abrirCaptura()
        assertEquals(efectivo.id, inicio.captura.value?.cuentaId)

        // Crearla desde "+ Agregar cuenta" de la hoja: queda elegida ahí y en la próxima captura.
        vm.abrirNuevaCuenta()
        vm.cambiarNombreCuenta("BBVA")
        var creada: CuentaId? = null
        vm.guardarNuevaCuenta {
            creada = it
            inicio.seleccionarCuentaCreada(it)
        }
        assertEquals(creada, inicio.captura.value?.cuentaId)
        assertEquals(creada, vm.cuentaAlRegistrar.value)
        inicio.cerrarCaptura()
        inicio.estado.first { e -> e.cuentasDeDinero.any { it.cuenta.id == creada } }
        inicio.abrirCaptura()
        assertEquals(creada, inicio.captura.value?.cuentaId)
    }

    // ---- Me deben / Debo (D-035) ----

    @Test
    fun crear_una_persona_guarda_quien_debe_y_no_la_elige_para_pagar() = runTest {
        val ultima = UltimaCuentaUsada.EnMemoria(debito.id)
        val vm = cuentas(ultima)
        var elegida: CuentaId? = null
        fun crear(nombre: String, leDebo: Boolean) {
            vm.abrirNuevaCuenta(persona = true)
            vm.cambiarNombreCuenta(nombre)
            vm.cambiarSaldoCuenta("500")
            if (leDebo) vm.cambiarLeDebo(true)
            vm.guardarNuevaCuenta { elegida = it }
            assertNull(vm.nuevaCuenta.value)
        }

        crear("Ana", leDebo = false)
        crear("Beto", leDebo = true)

        val personas = vm.estado.first { it.personas.size == 2 && it.personas.none { p -> p.saldo.esCero } }.personas
        assertEquals(listOf("Ana" to Dinero.pesos(500), "Beto" to -Dinero.pesos(500)), personas.map { it.cuenta.nombre to it.saldo })
        assertTrue(personas.all { it.cuenta.tipo == TipoCuenta.PERSONA })
        assertEquals(listOf(efectivo, debito), vm.estado.value.cuentasDeDinero.map { it.cuenta })
        assertEquals(debito.id, ultima.actual.value)
        assertNull(elegida)
    }

    @Test
    fun editar_a_quien_le_debo_muestra_el_monto_sin_signo_y_cambia_de_sentido() = runTest {
        val vm = cuentas()
        val ana = libro.crearCuenta("Ana", TipoCuenta.PERSONA)
        libro.registrar(Registro.saldoInicial(hoy, ana, -Dinero.pesos(300), libro.cuentaDeSaldosIniciales()))
        fun saldo() = saldosPorCuenta(libro.movimientos.value)[ana.id]

        vm.abrirEditarCuenta(SaldoCuenta(ana, -Dinero.pesos(300)))
        assertEquals("300", vm.nuevaCuenta.value?.saldoTexto)
        assertEquals(true, vm.nuevaCuenta.value?.leDebo)

        // Solo cambiar el nombre no toca el saldo.
        vm.cambiarNombreCuenta("Ana López")
        vm.guardarNuevaCuenta()
        assertEquals("Ana López", libro.cuentasActuales().single { it.id == ana.id }.nombre)
        assertEquals(1, libro.movimientos.value.size)

        vm.abrirEditarCuenta(SaldoCuenta(ana, -Dinero.pesos(300)))
        vm.cambiarSaldoCuenta("120")
        vm.guardarNuevaCuenta()
        assertEquals(-Dinero.pesos(120), saldo())

        // El mismo monto al revés: ahora me debe.
        vm.abrirEditarCuenta(SaldoCuenta(ana, -Dinero.pesos(120)))
        vm.cambiarLeDebo(false)
        vm.guardarNuevaCuenta()
        assertEquals(Dinero.pesos(120), saldo())
    }

    /** El ViewModel de Inicio con la misma última cuenta que Cuentas, como en la app. */
    private suspend fun TestScope.inicio(ultima: UltimaCuentaUsada): MovimientosViewModel {
        val vm = MovimientosViewModel(libro, ServicioLibro(libro), { hoy }, ultima)
        backgroundScope.launch { vm.estado.collect {} }
        vm.estado.first { !it.cargando }
        return vm
    }
}
