package io.github.joako601.finanzas.core.domain.libro

import io.github.joako601.finanzas.core.domain.dinero.Dinero
import io.github.joako601.finanzas.core.domain.tarjetas.lineaDe
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** "No gastar más de lo que hay", revisado con el saldo guardado y no con el de la pantalla. */
class ServicioLibroFondosTest {

    private val fecha = LocalDate(2026, 12, 22)
    private val debito = Cuenta(CuentaId(10), "Débito", TipoCuenta.ACTIVO)
    private val efectivo = Cuenta(CuentaId(11), "Efectivo", TipoCuenta.ACTIVO)
    private val nu = Cuenta(CuentaId(12), "Nu", TipoCuenta.PASIVO)
    private val comida = Cuenta(CuentaId(13), "Comida", TipoCuenta.GASTO)

    private val libro = RepositorioEnMemoria()
    private val tarjetas = RepositorioTarjetasEnMemoria()
    private val servicio = ServicioLibro(libro, tarjetas::lineaDe)

    private suspend fun fondear(cuenta: Cuenta, pesos: Long) =
        libro.registrar(Registro.saldoInicial(fecha, cuenta, Dinero.pesos(pesos), libro.cuentaDeSaldosIniciales()))

    private suspend fun gastar(
        monto: String,
        cuenta: Cuenta,
        editando: MovimientoId? = null,
        con: ServicioLibro = servicio,
        alGuardar: suspend () -> Unit = {},
    ) = con.guardarCaptura(ClaseRegistro.GASTO, monto, cuenta, comida, fecha, "", editando = editando, alGuardar = alGuardar)

    private fun assertSinFondos(disponible: Long, resultado: ResultadoRegistro) = assertEquals(
        ResultadoRegistro.Invalido(setOf(ErrorRegistro.SIN_FONDOS), Dinero.pesos(disponible)),
        resultado,
    )

    @Test
    fun un_gasto_que_cabe_se_guarda_y_devuelve_su_id() = runTest {
        fondear(debito, 500)
        val transacciones = libro.transacciones

        val guardado = assertIs<ResultadoRegistro.Valido>(gastar("500", debito)).movimiento

        assertEquals(guardado, libro.observarMovimientos().first().first())
        assertEquals(Dinero.CERO, libro.saldoDe(debito.id))
        assertEquals(1, libro.transacciones - transacciones)
    }

    @Test
    fun un_gasto_que_no_cabe_no_guarda_nada() = runTest {
        fondear(debito, 500)
        var alGuardar = 0

        assertSinFondos(500, gastar("500.01", debito) { alGuardar++ })

        assertEquals(1, libro.observarMovimientos().first().size)
        assertEquals(0, alGuardar)
    }

    @Test
    fun cuenta_el_gasto_que_entro_justo_antes_de_la_transaccion() = runTest {
        fondear(debito, 500)
        val conCarrera = object : RepositorioLibro by libro {
            override suspend fun <T> enTransaccion(bloque: suspend () -> T): T {
                libro.registrar(Registro.gasto(fecha, Dinero.pesos(400), debito, comida))
                return libro.enTransaccion(bloque)
            }
        }

        assertSinFondos(100, gastar("300", debito, con = ServicioLibro(conCarrera)))
    }

    @Test
    fun un_gasto_con_tarjeta_respeta_su_linea() = runTest {
        tarjetas.guardarTarjeta(nu, Dinero.pesos(5_000), diaDeCorte = 5, diaLimite = 25)
        libro.registrar(Registro.gasto(fecha, Dinero.pesos(4_800), nu, comida))

        assertSinFondos(200, gastar("300", nu))
        assertIs<ResultadoRegistro.Valido>(gastar("200", nu))
    }

    @Test
    fun corregir_un_gasto_devuelve_lo_que_ya_habia_sacado_y_conserva_el_id() = runTest {
        fondear(debito, 500)
        val id = assertIs<ResultadoRegistro.Valido>(gastar("400", debito)).movimiento.id

        assertSinFondos(500, gastar("501", debito, editando = id))
        assertEquals(id, assertIs<ResultadoRegistro.Valido>(gastar("500", debito, editando = id)).movimiento.id)

        assertEquals(2, libro.observarMovimientos().first().size)
        assertEquals(Dinero.CERO, libro.saldoDe(debito.id))
    }

    @Test
    fun corregir_un_movimiento_que_ya_no_existe_falla_en_vez_de_duplicarlo() = runTest {
        fondear(debito, 500)

        assertFailsWith<IllegalStateException> { gastar("100", debito, editando = MovimientoId(99)) }

        assertEquals(1, libro.observarMovimientos().first().size)
    }

    @Test
    fun un_ingreso_no_se_limita() = runTest {
        val sueldo = Cuenta(CuentaId(14), "Sueldo", TipoCuenta.INGRESO)
        assertIs<ResultadoRegistro.Valido>(servicio.guardarCaptura(ClaseRegistro.INGRESO, "9000", debito, sueldo, fecha, ""))
    }

    @Test
    fun una_transferencia_se_limita_por_su_origen() = runTest {
        fondear(debito, 500)

        assertSinFondos(500, servicio.guardarTransferencia("600", debito, efectivo, fecha, ""))
        assertIs<ResultadoRegistro.Valido>(servicio.guardarTransferencia("500", debito, efectivo, fecha, ""))

        assertEquals(Dinero.pesos(500), libro.saldoDe(efectivo.id))
    }

    @Test
    fun un_pago_de_tarjeta_se_limita_por_su_origen_y_baja_la_deuda() = runTest {
        fondear(debito, 500)
        libro.registrar(Registro.gasto(fecha, Dinero.pesos(800), nu, comida))

        assertSinFondos(500, servicio.guardarPagoDeTarjeta("800", debito, nu, fecha))
        assertIs<ResultadoRegistro.Valido>(servicio.guardarPagoDeTarjeta("500", debito, nu, fecha))

        assertEquals(-Dinero.pesos(300), libro.saldoDe(nu.id))
        assertEquals(Dinero.CERO, libro.saldoDe(debito.id))
    }

    @Test
    fun un_pago_de_tarjeta_sin_monto_ni_cuenta_junta_los_errores() = runTest {
        assertEquals(
            ResultadoRegistro.Invalido(setOf(ErrorRegistro.MONTO_VACIO, ErrorRegistro.SIN_CUENTA)),
            servicio.guardarPagoDeTarjeta("", null, nu, fecha),
        )
        assertTrue(libro.observarMovimientos().first().isEmpty())
    }
}
