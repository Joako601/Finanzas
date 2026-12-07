package io.github.joako601.finanzas.ui.movimientos

import io.github.joako601.finanzas.core.domain.aviso.AvisoBancario
import io.github.joako601.finanzas.core.domain.aviso.AvisoPendiente
import io.github.joako601.finanzas.core.domain.aviso.LectorAvisos
import io.github.joako601.finanzas.core.domain.aviso.RepositorioAvisos
import io.github.joako601.finanzas.lectura.CuentasPorBanco
import kotlinx.datetime.LocalDateTime
import kotlinx.coroutines.flow.update
import io.github.joako601.finanzas.ui.perfil.CategoriasViewModel
import io.github.joako601.finanzas.core.domain.dinero.Dinero
import io.github.joako601.finanzas.core.domain.libro.ClaseMovimiento
import io.github.joako601.finanzas.core.domain.libro.ClaseRegistro
import io.github.joako601.finanzas.core.domain.libro.Cuenta
import io.github.joako601.finanzas.core.domain.libro.CuentaId
import io.github.joako601.finanzas.core.domain.libro.ErrorRegistro
import io.github.joako601.finanzas.core.domain.libro.Movimiento
import io.github.joako601.finanzas.core.domain.libro.MovimientoId
import io.github.joako601.finanzas.core.domain.libro.Registro
import io.github.joako601.finanzas.core.domain.libro.RepositorioLibro
import io.github.joako601.finanzas.core.domain.libro.ServicioLibro
import io.github.joako601.finanzas.core.domain.libro.TipoCuenta
import io.github.joako601.finanzas.core.domain.libro.saldosPorCuenta
import io.github.joako601.finanzas.core.domain.metas.TopeCategoria
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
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
class MovimientosViewModelTest {

    private val hoy = LocalDate(2026, 11, 19)
    private val efectivo = Cuenta(CuentaId(1), "Efectivo", TipoCuenta.ACTIVO)
    private val debito = Cuenta(CuentaId(2), "Nu débito", TipoCuenta.ACTIVO)
    private val super_ = Cuenta(CuentaId(3), "Súper y despensa", TipoCuenta.GASTO)
    private val comida = Cuenta(CuentaId(4), "Comida fuera", TipoCuenta.GASTO)
    private val gimnasio = Cuenta(CuentaId(5), "Gimnasio", TipoCuenta.GASTO, archivada = true)
    private val nu = Cuenta(CuentaId(6), "Nu", TipoCuenta.PASIVO)

    private val libro = LibroEnMemoria(
        listOf(efectivo, debito, super_, comida, gimnasio, nu),
        fondos = mapOf(efectivo.id to Dinero.pesos(10_000), debito.id to Dinero.pesos(10_000)),
    )
    private val palabras = PalabrasDictado.EnMemoria()

    @Before
    fun antes() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun despues() = Dispatchers.resetMain()

    /** Suscribe el estado como lo haría la pantalla y espera a que cargue. */
    private suspend fun kotlinx.coroutines.test.TestScope.viewModel(lineas: Map<CuentaId, Dinero> = emptyMap()): MovimientosViewModel {
        val vm = MovimientosViewModel(
            libro, ServicioLibro(libro), fechaDeHoy = { hoy }, palabrasDictado = palabras, lineasDeCredito = flowOf(lineas),
        )
        backgroundScope.launch { vm.estado.collect {} }
        vm.estado.first { !it.cargando }
        return vm
    }

    private suspend fun resumenDe(vm: MovimientosViewModel, id: MovimientoId) =
        vm.estado.first { e -> e.dias.any { d -> d.movimientos.any { it.movimiento.id == id } } }
            .dias.flatMap { it.movimientos }.single { it.movimiento.id == id }

    @Test
    fun editar_un_gasto_abre_la_hoja_con_sus_datos() = runTest {
        val id = libro.registrar(Registro.gasto(LocalDate(2026, 11, 15), Dinero(123_450), debito, super_, "despensa"))
        val vm = viewModel()

        vm.abrirEdicion(resumenDe(vm, id))

        val captura = vm.captura.value!!
        assertEquals(id, captura.editando)
        assertEquals(ClaseRegistro.GASTO, captura.clase)
        assertEquals("1234.50", captura.montoTexto)
        assertEquals(debito.id, captura.cuentaId)
        assertEquals(super_.id, captura.categoriaId)
        assertEquals(LocalDate(2026, 11, 15), captura.fecha)
        assertEquals("despensa", captura.nota)
    }

    @Test
    fun guardar_la_edicion_actualiza_el_mismo_movimiento() = runTest {
        val id = libro.registrar(Registro.gasto(hoy, Dinero.pesos(100), efectivo, super_, "tacos"))
        val vm = viewModel()
        vm.abrirEdicion(resumenDe(vm, id))

        vm.cambiarMonto("85.50")
        vm.elegirCategoria(comida.id)
        vm.guardarCaptura()

        assertNull(vm.captura.value)
        val unico = libro.movimientos.value.single()
        assertEquals(id, unico.id)
        assertEquals(Dinero(8_550), saldosPorCuenta(listOf(unico))[comida.id])
    }

    @Test
    fun gastar_mas_que_el_saldo_marca_el_monto_y_no_guarda() = runTest {
        val vm = viewModel()
        vm.abrirCaptura()
        vm.elegirCuenta(efectivo.id)
        vm.elegirCategoria(super_.id)

        vm.cambiarMonto("10000.01")
        vm.guardarCaptura()

        assertEquals(setOf(ErrorRegistro.SIN_FONDOS), vm.captura.value!!.errores)
        assertEquals(Dinero.pesos(10_000), vm.captura.value!!.disponible)
        assertTrue(libro.movimientos.value.isEmpty())

        vm.cambiarMonto("10000")
        assertTrue("el error se quita al corregir", vm.captura.value!!.errores.isEmpty())
        vm.guardarCaptura()
        assertNull(vm.captura.value)
    }

    @Test
    fun editar_un_gasto_a_otra_cuenta_valida_contra_la_nueva() = runTest {
        // Efectivo quedó en $2,000 por este gasto de $8,000; débito quedó en $9,000.
        val id = libro.registrar(Registro.gasto(hoy, Dinero.pesos(8_000), efectivo, super_))
        libro.registrar(Registro.gasto(hoy, Dinero.pesos(1_000), debito, super_))
        val vm = viewModel()
        vm.abrirEdicion(resumenDe(vm, id))

        // En efectivo cabría (2,000 + los 8,000 que ya había sacado), en débito no.
        vm.cambiarMonto("9500")
        vm.elegirCuenta(debito.id)
        vm.guardarCaptura()
        assertEquals(setOf(ErrorRegistro.SIN_FONDOS), vm.captura.value!!.errores)
        assertEquals(Dinero.pesos(9_000), vm.captura.value!!.disponible)

        vm.elegirCuenta(efectivo.id)
        vm.guardarCaptura()
        assertNull(vm.captura.value)
    }

    @Test
    fun gastar_con_tarjeta_sobre_su_linea_no_guarda() = runTest {
        libro.registrar(Registro.gasto(hoy, Dinero.pesos(4_800), nu, super_))
        val vm = viewModel(lineas = mapOf(nu.id to Dinero.pesos(5_000)))
        vm.abrirCaptura()
        vm.elegirCuenta(nu.id)
        vm.elegirCategoria(super_.id)

        vm.cambiarMonto("300")
        vm.elegirMeses(3)
        vm.guardarCaptura()

        assertEquals(setOf(ErrorRegistro.SIN_FONDOS), vm.captura.value!!.errores)
        assertEquals(Dinero.pesos(200), vm.captura.value!!.disponible)
        assertEquals(1, libro.movimientos.value.size)
    }

    @Test
    fun un_monto_entero_se_edita_sin_centavos() = runTest {
        val id = libro.registrar(Registro.gasto(hoy, Dinero.pesos(100), efectivo, super_))
        val vm = viewModel()

        vm.abrirEdicion(resumenDe(vm, id))

        assertEquals("100", vm.captura.value!!.montoTexto)
    }

    @Test
    fun transferir_propone_dos_cuentas_distintas_y_registra() = runTest {
        val vm = viewModel()

        vm.abrirTransferencia()
        val propuesta = vm.transferencia.value!!
        assertEquals(efectivo.id, propuesta.desdeId)
        assertEquals(debito.id, propuesta.haciaId)

        vm.editarTransferencia { copy(montoTexto = "500", desdeId = debito.id, haciaId = efectivo.id, nota = "cajero") }
        vm.guardarTransferencia()

        assertNull(vm.transferencia.value)
        val saldos = saldosPorCuenta(libro.movimientos.value)
        assertEquals(Dinero.pesos(500), saldos[efectivo.id])
        assertEquals(-Dinero.pesos(500), saldos[debito.id])
    }

    @Test
    fun transferir_a_la_misma_cuenta_muestra_el_error() = runTest {
        val vm = viewModel()
        vm.abrirTransferencia()

        vm.editarTransferencia { copy(montoTexto = "500", haciaId = desdeId) }
        vm.guardarTransferencia()

        assertEquals(setOf(ErrorRegistro.MISMA_CUENTA), vm.transferencia.value!!.errores)
        assertTrue(libro.movimientos.value.isEmpty())
    }

    @Test
    fun editar_una_transferencia_actualiza_la_misma() = runTest {
        val id = libro.registrar(Registro.transferencia(hoy, Dinero.pesos(500), debito, efectivo, "cajero"))
        val vm = viewModel()

        vm.abrirEdicion(resumenDe(vm, id))
        assertNull("una transferencia no usa la hoja de gasto o ingreso", vm.captura.value)
        val abierta = vm.transferencia.value!!
        assertEquals(id, abierta.editando)
        assertEquals(debito.id, abierta.desdeId)
        assertEquals(efectivo.id, abierta.haciaId)
        assertEquals("500", abierta.montoTexto)

        vm.editarTransferencia { copy(montoTexto = "700") }
        vm.guardarTransferencia()

        val unico = libro.movimientos.value.single()
        assertEquals(id, unico.id)
        assertEquals(Dinero.pesos(700), saldosPorCuenta(listOf(unico))[efectivo.id])
    }

    @Test
    fun editar_un_gasto_de_categoria_archivada_la_conserva() = runTest {
        val id = libro.registrar(Registro.gasto(hoy, Dinero.pesos(400), efectivo, gimnasio, "mensualidad"))
        val vm = viewModel()
        vm.abrirEdicion(resumenDe(vm, id))

        vm.cambiarMonto("450")
        vm.guardarCaptura()

        assertNull("guardó sin pedir otra categoría", vm.captura.value)
        assertEquals(Dinero.pesos(450), saldosPorCuenta(libro.movimientos.value)[gimnasio.id])
    }

    @Test
    fun abrir_por_voz_lo_marca_en_la_captura_y_escribir_no() = runTest {
        val vm = viewModel()
        vm.abrirCaptura(porVoz = true)
        assertTrue(vm.captura.value!!.porVoz)
        vm.abrirCaptura()
        assertFalse(vm.captura.value!!.porVoz)
    }

    @Test
    fun un_aviso_del_banco_llena_la_hoja_y_al_guardarlo_se_quita_y_recuerda_la_cuenta() = runTest {
        val compra = AvisoPendiente(
            id = 7,
            paquete = LectorAvisos.PAQUETE_NU,
            aviso = AvisoBancario(
                ClaseRegistro.GASTO,
                Dinero.pesos(114),
                detalle = "TACOS EL GUERO",
                fecha = LocalDateTime(2026, 11, 17, 14, 17),
                verificado = true,
            ),
            recibidoMillis = 0,
        )
        val avisos = AvisosEnMemoria(listOf(compra))
        val cuentasPorBanco = CuentasPorBanco.EnMemoria()
        val vm = MovimientosViewModel(
            libro, ServicioLibro(libro), fechaDeHoy = { hoy }, palabrasDictado = palabras,
            avisosBancarios = avisos, cuentasPorBanco = cuentasPorBanco,
        )
        backgroundScope.launch { vm.estado.collect {} }
        vm.estado.first { !it.cargando }

        vm.revisarAviso(compra)
        val c = vm.captura.value!!
        assertEquals("114", c.montoTexto)
        assertEquals(comida.id, c.categoriaId)
        assertEquals(LocalDate(2026, 11, 17), c.fecha)
        assertEquals("TACOS EL GUERO", c.nota)
        assertTrue(libro.observarMovimientos().first().isEmpty())

        vm.elegirCuenta(debito.id)
        vm.guardarCaptura()
        assertEquals(1, libro.observarMovimientos().first().size)
        assertTrue(avisos.observarPendientes().first().isEmpty())
        assertEquals(debito.id, cuentasPorBanco.de(LectorAvisos.PAQUETE_NU))

        // La siguiente sugerencia de Nu ya llega con esa cuenta.
        vm.revisarAviso(compra.copy(id = 8))
        assertEquals(debito.id, vm.captura.value!!.cuentaId)
    }

    @Test
    fun dictar_llena_la_hoja_sin_guardar_y_marca_lo_que_falta() = runTest {
        val vm = viewModel()
        vm.abrirCaptura()
        assertTrue(vm.aplicarDictado("gasté 230 en tacos con la tarjeta"))
        val c = vm.captura.value!!
        assertEquals("230", c.montoTexto)
        assertEquals(comida.id, c.categoriaId)
        assertEquals(nu.id, c.cuentaId)
        assertTrue(c.errores.isEmpty())
        assertTrue(libro.observarMovimientos().first().isEmpty())

        vm.abrirCaptura()
        assertTrue(vm.aplicarDictado("gasté en el súper"))
        assertEquals(super_.id, vm.captura.value!!.categoriaId)
        assertEquals(setOf(ErrorRegistro.MONTO_VACIO), vm.captura.value!!.errores)

        assertFalse(vm.aplicarDictado("hola"))
    }

    @Test
    fun dictar_conserva_la_nota_ayer_y_el_plazo() = runTest {
        val vm = viewModel()
        vm.abrirCaptura()
        vm.cambiarNota("se queda si no se dicta otra")
        assertTrue(vm.aplicarDictado("ayer gasté 6000 en tacos el califa con la tarjeta a 6 meses"))
        val c = vm.captura.value!!
        assertEquals("6000", c.montoTexto)
        assertEquals(comida.id, c.categoriaId)
        assertEquals(nu.id, c.cuentaId)
        assertEquals(6, c.meses)
        assertEquals(LocalDate(2026, 11, 18), c.fecha)
        assertEquals("Tacos el califa", c.nota)

        vm.abrirCaptura()
        vm.cambiarNota("despensa")
        vm.aplicarDictado("gasté 150 en comida")
        assertEquals("despensa", vm.captura.value!!.nota)
        assertEquals(hoy, vm.captura.value!!.fecha)
    }

    @Test
    fun una_cuenta_en_el_monto_guarda_su_resultado() = runTest {
        val vm = viewModel()
        vm.abrirCaptura()
        vm.cambiarMonto("940 ÷ 4")
        assertEquals("940÷4", vm.captura.value!!.montoTexto)
        vm.elegirCategoria(comida.id)
        vm.guardarCaptura()
        assertEquals(Dinero.pesos(235), saldosPorCuenta(libro.movimientos.value)[comida.id])

        vm.abrirCaptura()
        vm.cambiarMonto("100−200")
        vm.elegirCategoria(comida.id)
        vm.guardarCaptura()
        assertEquals(setOf(ErrorRegistro.MONTO_INVALIDO), vm.captura.value!!.errores)
    }

    @Test
    fun repetir_hoy_abre_una_captura_nueva_igual() = runTest {
        val id = libro.registrar(Registro.gasto(LocalDate(2026, 11, 2), Dinero.pesos(6000), nu, super_, "tele").copy(meses = 6))
        val vm = viewModel()
        vm.abrirEdicion(resumenDe(vm, id))

        vm.repetirHoy()
        vm.guardarCaptura()

        val nuevo = libro.movimientos.value.single { it.id != id }
        assertEquals(hoy, nuevo.fecha)
        assertEquals("tele", nuevo.descripcion)
        assertEquals(6, nuevo.meses)
        assertEquals(Dinero.pesos(6000), saldosPorCuenta(listOf(nuevo))[super_.id])
        assertEquals(LocalDate(2026, 11, 2), libro.movimientos.value.single { it.id == id }.fecha)
    }

    @Test
    fun repetir_hoy_una_transferencia() = runTest {
        val id = libro.registrar(Registro.transferencia(LocalDate(2026, 11, 2), Dinero.pesos(500), debito, efectivo, "cajero"))
        val vm = viewModel()
        vm.abrirEdicion(resumenDe(vm, id))

        vm.repetirTransferenciaHoy()
        vm.guardarTransferencia()

        assertEquals(2, libro.movimientos.value.size)
        assertEquals(hoy, libro.movimientos.value.single { it.id != id }.fecha)
    }

    @Test
    fun eliminar_avisa_y_deshacer_lo_restaura_completo() = runTest {
        val id = libro.registrar(Registro.gasto(hoy, Dinero.pesos(6000), nu, super_, "tele").copy(meses = 6))
        val original = libro.movimientos.value.single()
        val vm = viewModel()

        vm.eliminar(original)
        val eliminado = vm.eliminados.first()
        assertTrue(libro.movimientos.value.isEmpty())

        assertTrue(vm.restaurar(eliminado).await())
        val restaurado = libro.movimientos.value.single()
        assertEquals(original.copy(id = restaurado.id), restaurado)
        assertTrue(restaurado.id != id)
    }

    @Test
    fun las_palabras_propias_de_una_categoria_sirven_al_dictar() = runTest {
        val vm = viewModel()
        val categorias = CategoriasViewModel(libro, ServicioLibro(libro), palabras)
        categorias.abrirEditar(super_)
        assertTrue("walmart" in categorias.editor.value!!.palabras)
        categorias.agregarPalabra("  La Comer ")
        categorias.agregarPalabra("la comer")
        categorias.quitarPalabra("walmart")
        assertEquals(1, categorias.editor.value!!.palabras.count { it == "la comer" })
        categorias.guardar()
        categorias.editor.first { it == null }

        vm.abrirCaptura()
        vm.aplicarDictado("300 en la comer")
        assertEquals(super_.id, vm.captura.value!!.categoriaId)
        vm.abrirCaptura()
        vm.aplicarDictado("300 en walmart")
        assertEquals(null, vm.captura.value!!.categoriaId)
    }

    @Test
    fun una_compra_a_meses_guarda_el_plazo_y_al_editarla_lo_conserva() = runTest {
        val vm = viewModel()
        vm.abrirCaptura()
        vm.cambiarMonto("6000")
        vm.elegirCuenta(nu.id)
        vm.elegirCategoria(super_.id)
        vm.elegirMeses(6)
        vm.guardarCaptura()

        val guardado = libro.observarMovimientos().first().single()
        assertEquals(6, guardado.meses)
        vm.abrirEdicion(resumenDe(vm, guardado.id!!))
        assertEquals(6, vm.captura.value!!.meses)
    }

    @Test
    fun buscar_por_texto_sin_acentos_en_nota_o_categoria_y_sumar_el_neto() = runTest {
        libro.registrar(Registro.gasto(LocalDate(2026, 11, 3), Dinero.pesos(300), efectivo, super_, "despensa"))
        libro.registrar(Registro.gasto(LocalDate(2026, 11, 4), Dinero.pesos(120), debito, comida, "super tacos"))
        libro.registrar(Registro.gasto(LocalDate(2026, 10, 30), Dinero.pesos(50), efectivo, super_, ""))
        val vm = viewModel()
        backgroundScope.launch { vm.resultado.collect {} }
        vm.abrirBusqueda()

        vm.cambiarFiltro { copy(texto = "SUPER") }
        val porTexto = vm.resultado.first { it?.conteo == 3 }!!
        // Sin tipo elegido el total es el neto: tres gastos restan.
        assertEquals(-Dinero.pesos(470), porTexto.total)

        vm.cambiarFiltro { copy(mes = LocalDate(2026, 11, 1), cuentaId = efectivo.id) }
        val filtrado = vm.resultado.first { it?.conteo == 1 }!!
        assertEquals(LocalDate(2026, 11, 3), filtrado.dias.single().fecha)

        vm.cambiarFiltro { Filtro(clase = ClaseMovimiento.GASTO) }
        assertEquals(Dinero.pesos(470), vm.resultado.first { it?.conteo == 3 }!!.total)

        vm.cerrarBusqueda()
        assertEquals(null, vm.resultado.first { it == null })
    }

    @Test
    fun filtrar_por_categoria_y_total_del_dia_con_la_misma_regla() = runTest {
        libro.registrar(Registro.gasto(LocalDate(2026, 11, 3), Dinero.pesos(300), efectivo, super_, ""))
        libro.registrar(Registro.gasto(LocalDate(2026, 11, 3), Dinero.pesos(120), efectivo, comida, ""))
        libro.registrar(Registro.gasto(LocalDate(2026, 11, 4), Dinero.pesos(80), debito, comida, ""))
        val vm = viewModel()
        backgroundScope.launch { vm.resultado.collect {} }
        vm.abrirBusqueda()

        vm.cambiarFiltro { copy(categoriaId = comida.id) }
        val porCategoria = vm.resultado.first { it?.conteo == 2 }!!
        assertEquals(-Dinero.pesos(200), porCategoria.total)

        // El día 3 tiene dos gastos: su total neto es −420; con tipo Gasto, +420.
        val dia3 = vm.estado.value.dias.single { it.fecha == LocalDate(2026, 11, 3) }.movimientos
        assertEquals(-Dinero.pesos(420), totalDe(dia3, null))
        assertEquals(Dinero.pesos(420), totalDe(dia3, ClaseMovimiento.GASTO))
    }

    @Test
    fun ver_movimientos_de_una_cuenta_cierra_la_edicion_y_filtra_por_ella() = runTest {
        val vm = viewModel()
        vm.abrirEditarCuenta(vm.estado.value.cuentasDeDinero.first { it.cuenta.id == debito.id })

        vm.verMovimientosDe(debito.id)

        assertNull(vm.nuevaCuenta.value)
        assertEquals(Filtro(cuentaId = debito.id), vm.filtro.value)
    }

    @Test
    fun las_categorias_mas_usadas_en_90_dias_van_primero_y_los_empates_conservan_su_orden() = runTest {
        libro.registrar(Registro.gasto(LocalDate(2026, 11, 10), Dinero.pesos(50), efectivo, comida, ""))
        libro.registrar(Registro.gasto(LocalDate(2026, 11, 11), Dinero.pesos(50), efectivo, comida, ""))
        // Hace más de 90 días: no cuenta.
        repeat(3) { libro.registrar(Registro.gasto(LocalDate(2026, 7, 1), Dinero.pesos(10), efectivo, super_, "")) }
        val vm = viewModel()

        val orden = vm.estado.first { e -> e.dias.size == 3 }.categoriasDeGasto
        assertEquals(listOf(comida, super_), orden)
    }

    @Test
    fun aviso_de_tope_solo_al_acercarse_o_pasarse_y_sin_contar_el_movimiento_editado() = runTest {
        val id = libro.registrar(Registro.gasto(LocalDate(2026, 11, 3), Dinero.pesos(700), efectivo, comida, ""))
        // Otro mes: no cuenta.
        libro.registrar(Registro.gasto(LocalDate(2026, 10, 3), Dinero.pesos(5_000), efectivo, comida, ""))
        val dias = viewModel().estado.value.dias
        val topes = listOf(TopeCategoria(comida.id, Dinero.pesos(1_000)))
        fun captura(monto: String, editando: MovimientoId? = null) =
            Captura(montoTexto = monto, categoriaId = comida.id, fecha = hoy, editando = editando)

        // 700 + 50 = 75 % del tope: todavía sin aviso.
        assertNull(avisoTope(captura("50"), topes, dias, listOf(comida)))
        // 700 + 150 = 85 %: quedarían 150.
        assertEquals(AvisoTope("Comida fuera", restante = Dinero.pesos(150)), avisoTope(captura("150"), topes, dias, listOf(comida)))
        // 700 + 500: lo pasa por 200.
        assertEquals(AvisoTope("Comida fuera", excedente = Dinero.pesos(200)), avisoTope(captura("500"), topes, dias, listOf(comida)))
        // Al editar el gasto de 700 a 900 no se cuenta dos veces: 900 = 90 %.
        assertEquals(AvisoTope("Comida fuera", restante = Dinero.pesos(100)), avisoTope(captura("900", editando = id), topes, dias, listOf(comida)))
        // Un ingreso nunca avisa.
        assertNull(avisoTope(captura("900").copy(clase = ClaseRegistro.INGRESO), topes, dias, listOf(comida)))
    }

    @Test
    fun categorias_por_nombre_y_archivar_la_mueve_a_archivadas() = runTest {
        val categorias = CategoriasViewModel(libro, ServicioLibro(libro), palabras)
        backgroundScope.launch { categorias.estado.collect {} }
        assertEquals(listOf(comida, super_), categorias.estado.first { it.deGasto.isNotEmpty() }.deGasto)
        assertEquals(listOf(gimnasio), categorias.estado.value.archivadas)

        categorias.cambiarArchivada(comida, archivada = true)
        categorias.estado.first { it.deGasto == listOf(super_) }
        assertEquals(listOf("Comida fuera", "Gimnasio"), categorias.estado.value.archivadas.map { it.nombre })
    }

    @Test
    fun efectivo_no_se_archiva_y_reactivar_una_cuenta_la_devuelve() = runTest {
        val vm = viewModel()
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
    fun editar_un_gasto_con_tarjeta_conserva_la_tarjeta() = runTest {
        val id = libro.registrar(Registro.gasto(hoy, Dinero.pesos(300), nu, super_))
        val vm = viewModel()
        vm.abrirEdicion(resumenDe(vm, id))

        vm.cambiarMonto("350")
        vm.guardarCaptura()

        assertNull(vm.captura.value)
        assertEquals(-Dinero.pesos(350), saldosPorCuenta(libro.movimientos.value)[nu.id])
    }

    @Test
    fun una_transferencia_que_toca_una_tarjeta_no_se_abre_para_editar() = runTest {
        // Disposición de efectivo: sube la deuda de la tarjeta y entra dinero a efectivo.
        val id = libro.registrar(
            Movimiento(
                null, hoy, "",
                listOf(
                    io.github.joako601.finanzas.core.domain.libro.Asiento(efectivo.id, Dinero.pesos(1_000)),
                    io.github.joako601.finanzas.core.domain.libro.Asiento(nu.id, -Dinero.pesos(1_000)),
                ),
            ),
        )
        val vm = viewModel()
        val resumen = resumenDe(vm, id)

        assertEquals(false, vm.esEditable(resumen))
        vm.abrirEdicion(resumen)
        assertNull(vm.transferencia.value)
    }

    @Test
    fun si_la_base_falla_al_editar_queda_el_aviso_y_el_formulario() = runTest {
        val id = libro.registrar(Registro.gasto(hoy, Dinero.pesos(100), efectivo, super_))
        libro.fallarAlActualizar = true
        val vm = viewModel()
        vm.abrirEdicion(resumenDe(vm, id))

        vm.cambiarMonto("90")
        vm.guardarCaptura()

        assertEquals(true, vm.captura.value?.errorAlGuardar)
        assertEquals(false, vm.captura.value?.guardando)
    }

    @Test
    fun si_la_base_falla_al_eliminar_queda_el_aviso_y_el_movimiento() = runTest {
        val id = libro.registrar(Registro.gasto(hoy, Dinero.pesos(100), efectivo, super_))
        libro.fallarAlEliminar = true
        val vm = viewModel()

        vm.eliminar(libro.observarMovimientos().first().single { it.id == id })

        assertEquals(true, vm.errorAlEliminar.value)
        assertEquals(1, libro.observarMovimientos().first().size)
    }

    @Test
    fun editar_cuenta_con_saldo_negativo_conserva_el_signo_y_permite_ajustarlo() = runTest {
        libro.fondos = emptyMap()
        libro.registrar(Registro.gasto(hoy, Dinero.pesos(50), efectivo, super_))
        val vm = viewModel()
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
        val vm = viewModel()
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
    fun la_ultima_cuenta_guardada_se_preselecciona_al_abrir_la_app() = runTest {
        val guardada = UltimaCuentaUsada.EnMemoria(debito.id)
        val vm = MovimientosViewModel(libro, ServicioLibro(libro), { hoy }, guardada)
        backgroundScope.launch { vm.estado.collect {} }
        vm.estado.first { !it.cargando }

        vm.abrirCaptura()
        assertEquals(debito.id, vm.captura.value?.cuentaId)

        vm.cambiarMonto("80")
        vm.elegirCategoria(super_.id)
        vm.elegirCuenta(efectivo.id)
        vm.guardarCaptura()
        assertEquals(efectivo.id, guardada.leer())
    }

    @Test
    fun cancelar_archivar_vuelve_a_la_edicion() = runTest {
        val vm = viewModel()
        vm.abrirEditarCuenta(SaldoCuenta(efectivo, Dinero.CERO))
        vm.pedirArchivarCuenta()
        vm.cancelarArchivarCuenta()

        assertEquals(false, vm.nuevaCuenta.value!!.confirmandoArchivar)
        assertEquals(false, libro.observarCuentas().first().single { it.id == efectivo.id }.archivada)
    }

    @Test
    fun crear_cuenta_invoca_callback_con_el_id_creado() = runTest {
        val vm = viewModel()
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
        val vm = viewModel()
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
        val vm = viewModel()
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
        val vm = viewModel()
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
}

/** Libro en memoria con registrar, actualizar y eliminar reales, para probar el ViewModel. */
/** [fondos] es dinero que ya había en las cuentas, fuera de [movimientos], para poder gastar. */
private class LibroEnMemoria(cuentas: List<Cuenta>, var fondos: Map<CuentaId, Dinero> = emptyMap()) : RepositorioLibro {
    private val cuentas = MutableStateFlow(cuentas)
    private val capital = Cuenta(CuentaId(99), "Saldos iniciales", TipoCuenta.CAPITAL)
    val movimientos = MutableStateFlow(emptyList<Movimiento>())
    private var siguiente = 1L
    private var siguienteCuenta = 100L
    var fallarAlActualizar = false
    var fallarAlEliminar = false

    fun cuentasActuales(): List<Cuenta> = cuentas.value

    override fun observarCuentas(): Flow<List<Cuenta>> = cuentas
    override fun observarSaldos(): Flow<Map<CuentaId, Dinero>> = movimientos.map { m ->
        val saldos = saldosPorCuenta(m)
        (saldos.keys + fondos.keys).associateWith { (saldos[it] ?: Dinero.CERO) + (fondos[it] ?: Dinero.CERO) }
    }
    override fun observarMovimientos(): Flow<List<Movimiento>> = movimientos
    override suspend fun registrar(movimiento: Movimiento): MovimientoId {
        val id = MovimientoId(siguiente++)
        movimientos.value = listOf(movimiento.copy(id = id)) + movimientos.value
        return id
    }
    override suspend fun actualizar(movimiento: Movimiento) {
        if (fallarAlActualizar) throw IllegalStateException("base no disponible")
        check(movimientos.value.any { it.id == movimiento.id })
        movimientos.value = movimientos.value.map { if (it.id == movimiento.id) movimiento else it }
    }
    override suspend fun eliminar(id: MovimientoId) {
        if (fallarAlEliminar) throw IllegalStateException("base no disponible")
        movimientos.value = movimientos.value.filterNot { it.id == id }
    }
    override suspend fun crearCuenta(nombre: String, tipo: TipoCuenta): Cuenta {
        val nueva = Cuenta(CuentaId(siguienteCuenta++), nombre, tipo)
        cuentas.value = cuentas.value + nueva
        return nueva
    }
    override suspend fun actualizarNombreCuenta(id: CuentaId, nombre: String) {
        cuentas.value = cuentas.value.map { if (it.id == id) it.copy(nombre = nombre) else it }
    }
    override suspend fun actualizarIcono(id: CuentaId, icono: String?) {
        cuentas.value = cuentas.value.map { if (it.id == id) it.copy(icono = icono) else it }
    }
    override suspend fun actualizarDatosBanco(id: CuentaId, clabe: String?, terminacion: String?) {
        cuentas.value = cuentas.value.map { if (it.id == id) it.copy(clabe = clabe, terminacion = terminacion) else it }
    }
    override suspend fun cambiarArchivada(id: CuentaId, archivada: Boolean) {
        cuentas.value = cuentas.value.map { if (it.id == id) it.copy(archivada = archivada) else it }
    }
    override suspend fun cuentaDeSaldosIniciales(): Cuenta = capital
    override suspend fun <T> enTransaccion(bloque: suspend () -> T): T = bloque()
}

private class AvisosEnMemoria(iniciales: List<AvisoPendiente>) : RepositorioAvisos {
    private val lista = MutableStateFlow(iniciales)
    override fun observarPendientes(): Flow<List<AvisoPendiente>> = lista
    override suspend fun agregar(clave: String, paquete: String, aviso: AvisoBancario, recibidoMillis: Long) = Unit
    override suspend fun quitar(id: Long) = lista.update { l -> l.filterNot { it.id == id } }
}
