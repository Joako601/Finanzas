package io.github.joako601.finanzas.ui.movimientos

import io.github.joako601.finanzas.core.domain.recurrentes.Periodicidad
import io.github.joako601.finanzas.core.domain.recurrentes.Recurrente
import io.github.joako601.finanzas.core.domain.recurrentes.RecurrenteId
import io.github.joako601.finanzas.ui.cuentas.UltimaCuentaUsada
import io.github.joako601.finanzas.ui.dictado.PalabrasDictado
import io.github.joako601.finanzas.core.domain.metas.AvisoTope
import io.github.joako601.finanzas.core.domain.aviso.AvisoBancario
import io.github.joako601.finanzas.core.domain.aviso.AvisoPendiente
import io.github.joako601.finanzas.core.domain.aviso.LectorAvisos
import io.github.joako601.finanzas.core.domain.aviso.RepositorioAvisos
import io.github.joako601.finanzas.lectura.CuentasPorBanco
import kotlinx.datetime.LocalDateTime
import kotlinx.coroutines.flow.update
import io.github.joako601.finanzas.ui.perfil.CategoriasViewModel
import io.github.joako601.finanzas.ui.movimientos.DePrueba.comida
import io.github.joako601.finanzas.ui.movimientos.DePrueba.debito
import io.github.joako601.finanzas.ui.movimientos.DePrueba.efectivo
import io.github.joako601.finanzas.ui.movimientos.DePrueba.gimnasio
import io.github.joako601.finanzas.ui.movimientos.DePrueba.hoy
import io.github.joako601.finanzas.ui.movimientos.DePrueba.nu
import io.github.joako601.finanzas.ui.movimientos.DePrueba.super_
import io.github.joako601.finanzas.core.domain.dinero.Dinero
import io.github.joako601.finanzas.core.domain.escaneo.Fragmento
import io.github.joako601.finanzas.core.domain.libro.ClaseRegistro
import io.github.joako601.finanzas.core.domain.libro.CatalogoInicial
import io.github.joako601.finanzas.core.domain.libro.CuentaId
import io.github.joako601.finanzas.core.domain.libro.ErrorRegistro
import io.github.joako601.finanzas.core.domain.libro.MovimientoId
import io.github.joako601.finanzas.core.domain.libro.Registro
import io.github.joako601.finanzas.core.domain.libro.ServicioLibro
import io.github.joako601.finanzas.core.domain.libro.TipoCuenta
import io.github.joako601.finanzas.core.domain.libro.saldosPorCuenta
import io.github.joako601.finanzas.core.domain.metas.TopeCategoria
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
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

    private val libro = DePrueba.libro()
    private val palabras = PalabrasDictado.EnMemoria()

    @Before
    fun antes() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun despues() = Dispatchers.resetMain()

    /** Suscribe el estado como lo haría la pantalla y espera a que cargue. */
    private suspend fun kotlinx.coroutines.test.TestScope.viewModel(
        lineas: Map<CuentaId, Dinero> = emptyMap(),
        ultima: UltimaCuentaUsada = UltimaCuentaUsada.EnMemoria(),
    ): MovimientosViewModel {
        val vm = MovimientosViewModel(libro, ServicioLibro(libro) { lineas[it] }, { hoy }, ultima, palabras)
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
    fun cambiar_a_otra_cuenta_quita_el_aviso_de_fondos_de_la_anterior() = runTest {
        libro.registrar(Registro.gasto(hoy, Dinero.pesos(9_900), efectivo, super_))
        val vm = viewModel()
        vm.abrirCaptura()
        vm.elegirCategoria(super_.id)
        vm.elegirCuenta(efectivo.id)
        vm.cambiarMonto("500")
        vm.guardarCaptura()
        assertEquals(setOf(ErrorRegistro.SIN_FONDOS), vm.captura.value!!.errores)

        // Otro monto que tampoco cabe conserva el error; otra cuenta ya no usa el saldo de efectivo.
        vm.cambiarMonto("400")
        assertEquals(setOf(ErrorRegistro.SIN_FONDOS), vm.captura.value!!.errores)
        vm.elegirCuenta(debito.id)
        assertTrue(vm.captura.value!!.errores.isEmpty())
        assertNull(vm.captura.value!!.disponible)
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
    fun un_gasto_con_tarjeta_no_se_anuncia_como_dinero_que_sale_del_saldo() = runTest {
        val vm = viewModel(lineas = mapOf(nu.id to Dinero.pesos(5_000)))
        fun gastarCon(cuenta: CuentaId) {
            vm.abrirCaptura()
            vm.elegirCuenta(cuenta)
            vm.elegirCategoria(super_.id)
            vm.cambiarMonto("300")
            vm.guardarCaptura()
        }

        gastarCon(nu.id)
        assertEquals(false, vm.registrados.first().mueveSaldo)
        gastarCon(efectivo.id)
        assertEquals(true, vm.registrados.first().mueveSaldo)
    }

    @Test
    fun un_monto_entero_se_edita_sin_centavos() = runTest {
        val id = libro.registrar(Registro.gasto(hoy, Dinero.pesos(100), efectivo, super_))
        val vm = viewModel()

        vm.abrirEdicion(resumenDe(vm, id))

        assertEquals("100", vm.captura.value!!.montoTexto)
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
    fun un_aviso_de_un_pago_fijo_avanza_su_fecha_solo_al_guardar() = runTest {
        val internet = Recurrente(
            RecurrenteId(1), "Internet", ClaseRegistro.GASTO, Dinero.pesos(599), super_.id,
            Periodicidad.MENSUAL, LocalDate(2026, 11, 18), LocalDate(2026, 11, 18), cuenta = debito.id,
        )
        val pago = AvisoPendiente(
            id = 7,
            paquete = LectorAvisos.PAQUETE_NU,
            aviso = AvisoBancario(
                ClaseRegistro.GASTO, Dinero.pesos(599), "TOTALPLAY", LocalDateTime(2026, 11, 17, 9, 0), verificado = true,
            ),
            recibidoMillis = 0,
        )
        val avisos = AvisosEnMemoria(listOf(pago))
        val avanzados = mutableListOf<Recurrente>()
        val vm = MovimientosViewModel(
            libro, ServicioLibro(libro), fechaDeHoy = { hoy }, palabrasDictado = palabras,
            avisosBancarios = avisos, avanzarFijo = { avanzados += it },
        )
        backgroundScope.launch { vm.estado.collect {} }
        vm.estado.first { !it.cargando }

        vm.revisarAviso(pago, internet)
        val c = vm.captura.value!!
        assertEquals("Internet", c.nota)
        assertEquals(super_.id, c.categoriaId)
        assertEquals(debito.id, c.cuentaId)

        // Más de lo que hay en la cuenta: no se guarda y nada cambia.
        vm.cambiarMonto("99999")
        vm.guardarCaptura()
        assertTrue(avanzados.isEmpty())
        assertEquals(1, avisos.observarPendientes().first().size)

        vm.cambiarMonto("599")
        vm.guardarCaptura()
        assertEquals(listOf(internet), avanzados)
        assertTrue(avisos.observarPendientes().first().isEmpty())
        assertEquals(1, libro.observarMovimientos().first().size)

        // Sin decir que es el pago fijo, no se toca su fecha.
        vm.revisarAviso(pago)
        vm.elegirCuenta(debito.id)
        vm.elegirCategoria(super_.id)
        vm.guardarCaptura()
        assertEquals(2, libro.observarMovimientos().first().size)
        assertEquals(1, avanzados.size)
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
    fun escanear_llena_gasto_monto_fecha_y_comercio_sin_guardar() = runTest {
        val vm = viewModel()
        vm.abrirCaptura()
        vm.cambiarClase(ClaseRegistro.INGRESO)
        val ticket = listOf(
            Fragmento("Soriana", 0, 100, 500),
            Fragmento("15/11/2026 19:01", 120, 160, 50),
            Fragmento("TOTAL", 200, 240, 400),
            Fragmento("109.90", 210, 250, 1000),
        )
        assertTrue(vm.aplicarEscaneo(ticket, qr = null))
        val c = vm.captura.value!!
        assertEquals(ClaseRegistro.GASTO, c.clase)
        assertEquals("109.90", c.montoTexto)
        assertEquals(LocalDate(2026, 11, 15), c.fecha)
        assertEquals("Soriana", c.nota)
        assertEquals(super_.id, c.categoriaId)
        assertTrue(c.errores.isEmpty())
        assertTrue(libro.observarMovimientos().first().isEmpty())

        assertFalse(vm.aplicarEscaneo(listOf(Fragmento("GRACIAS", 0, 40, 0)), qr = null))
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
        assertEquals(efectivo.id, guardada.actual.value)
    }

    // ---- Devolución a una tarjeta y personas (D-035) ----

    @Test
    fun una_devolucion_abre_un_ingreso_a_la_tarjeta_y_al_guardar_baja_la_deuda() = runTest {
        val reembolsos = libro.crearCuenta(CatalogoInicial.REEMBOLSOS, TipoCuenta.INGRESO)
        libro.registrar(Registro.gasto(hoy, Dinero.pesos(1_000), nu, super_))
        val ultima = UltimaCuentaUsada.EnMemoria(debito.id)
        val vm = viewModel(ultima = ultima)

        vm.abrirCaptura(devolucionA = nu.id)
        val captura = vm.captura.value!!
        assertEquals(ClaseRegistro.INGRESO, captura.clase)
        assertEquals(nu.id, captura.cuentaId)
        assertEquals(reembolsos.id, captura.categoriaId)
        vm.cambiarMonto("300")
        vm.guardarCaptura()

        assertNull(vm.captura.value)
        assertEquals(-Dinero.pesos(700), saldosPorCuenta(libro.movimientos.value)[nu.id])
        assertEquals("no entró dinero a las cuentas", false, vm.registrados.first().mueveSaldo)

        // El siguiente gasto abre con la cuenta de antes, no con la tarjeta.
        assertEquals(debito.id, ultima.actual.value)
        vm.abrirCaptura()
        assertEquals(ClaseRegistro.GASTO to debito.id, vm.captura.value!!.let { it.clase to it.cuentaId })
    }

    @Test
    fun una_devolucion_sin_reembolsos_activa_pide_la_categoria() = runTest {
        val reembolsos = libro.crearCuenta(CatalogoInicial.REEMBOLSOS, TipoCuenta.INGRESO)
        libro.cambiarArchivada(reembolsos.id, archivada = true)
        val vm = viewModel()

        vm.abrirCaptura(devolucionA = nu.id)
        assertNull(vm.captura.value!!.categoriaId)
        vm.cambiarMonto("300")
        vm.guardarCaptura()

        assertEquals(setOf(ErrorRegistro.SIN_CATEGORIA), vm.captura.value!!.errores)
        assertTrue(libro.movimientos.value.isEmpty())
    }

    @Test
    fun un_ingreso_solo_ofrece_la_tarjeta_de_su_devolucion() = runTest {
        val otra = libro.crearCuenta("Plata", TipoCuenta.PASIVO)
        val estado = viewModel().estado.value
        val ingreso = Captura(clase = ClaseRegistro.INGRESO, fecha = hoy)

        assertEquals(listOf(efectivo, debito), estado.cuentasPara(ingreso))
        assertEquals(listOf(efectivo, debito, nu), estado.cuentasPara(ingreso.copy(devolucionA = nu.id)))
        assertEquals(listOf(efectivo, debito, nu, otra), estado.cuentasPara(Captura(fecha = hoy)))
        // La tarjeta de una devolución vieja sigue al editarla aunque ya esté archivada.
        val archivada = otra.copy(archivada = true)
        val vieja = ingreso.copy(devolucionA = otra.id, archivadas = listOf(archivada))
        assertTrue(archivada in estado.copy(tarjetas = listOf(nu)).cuentasPara(vieja))
    }

    @Test
    fun una_devolucion_se_edita_y_se_repite_hoy_en_su_tarjeta() = runTest {
        val reembolsos = libro.crearCuenta(CatalogoInicial.REEMBOLSOS, TipoCuenta.INGRESO)
        val id = libro.registrar(Registro.ingreso(LocalDate(2026, 11, 2), Dinero.pesos(300), nu, reembolsos, "zapatos"))
        val vm = viewModel()

        vm.abrirEdicion(resumenDe(vm, id))
        assertEquals(nu.id, vm.captura.value!!.devolucionA)
        vm.cambiarMonto("350")
        vm.guardarCaptura()
        assertNull(vm.captura.value)
        assertEquals(id, libro.movimientos.value.single().id)
        assertEquals(Dinero.pesos(350), saldosPorCuenta(libro.movimientos.value)[nu.id])

        vm.estado.first { e -> e.dias.single().movimientos.single().monto == Dinero.pesos(350) }
        vm.abrirEdicion(resumenDe(vm, id))
        vm.repetirHoy()
        vm.guardarCaptura()
        assertNull(vm.captura.value)
        val nueva = libro.movimientos.value.single { it.id != id }
        assertEquals(hoy, nueva.fecha)
        assertEquals(mapOf(nu.id to Dinero.pesos(350), reembolsos.id to -Dinero.pesos(350)), saldosPorCuenta(listOf(nueva)))
    }

    @Test
    fun una_persona_no_se_ofrece_para_pagar_un_gasto() = runTest {
        val ana = libro.crearCuenta("Ana", TipoCuenta.PERSONA)
        val vm = viewModel()
        val estado = vm.estado.value
        assertEquals(listOf(ana), estado.personas.map { it.cuenta })
        assertEquals(Dinero.pesos(20_000), estado.totalEnCuentas)
        for (clase in ClaseRegistro.entries) assertFalse(ana in estado.cuentasPara(Captura(clase = clase, fecha = hoy)))

        vm.abrirCaptura()
        vm.cambiarMonto("100")
        vm.elegirCategoria(super_.id)
        vm.elegirCuenta(ana.id)
        vm.guardarCaptura()

        assertEquals(setOf(ErrorRegistro.SIN_CUENTA), vm.captura.value!!.errores)
        assertTrue(libro.movimientos.value.isEmpty())
    }
}

private class AvisosEnMemoria(iniciales: List<AvisoPendiente>) : RepositorioAvisos {
    private val lista = MutableStateFlow(iniciales)
    override fun observarPendientes(): Flow<List<AvisoPendiente>> = lista
    override suspend fun agregar(clave: String, paquete: String, aviso: AvisoBancario, recibidoMillis: Long) = Unit
    override suspend fun quitar(id: Long) = lista.update { l -> l.filterNot { it.id == id } }
}
