package io.github.joako601.finanzas.core.domain.libro

import io.github.joako601.finanzas.core.domain.dinero.Dinero
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DatosBancoTest {

    private val fecha = LocalDate(2026, 12, 7)

    @Test
    fun clabe_valida_revisa_largo_digitos_y_control() {
        // Ejemplo publicado por Banxico.
        assertTrue(clabeValida("002010077777777771"))
        assertFalse(clabeValida("002010077777777772"), "dígito de control equivocado")
        assertFalse(clabeValida("00201007777777777"), "17 dígitos")
        assertFalse(clabeValida("0020100777777777710"), "19 dígitos")
        assertFalse(clabeValida("00201007777777777a"), "letra")
    }

    @Test
    fun cuenta_rechaza_datos_mal_formados() {
        assertFailsWith<IllegalArgumentException> { Cuenta(CuentaId(2), "Nu", TipoCuenta.ACTIVO, clabe = "123") }
        assertFailsWith<IllegalArgumentException> { Cuenta(CuentaId(2), "Nu", TipoCuenta.ACTIVO, terminacion = "12a4") }
        assertFailsWith<IllegalArgumentException> { Cuenta(CuentaId(2), "Nu", TipoCuenta.ACTIVO, terminacion = "123") }
    }

    @Test
    fun crear_y_editar_cuenta_guarda_clabe_y_terminacion() = runTest {
        val repositorio = RepositorioEnMemoria()
        val servicio = ServicioLibro(repositorio)

        val cuenta = servicio.crearCuentaDeDinero(
            "BBVA débito", Dinero.CERO, fecha, clabe = "002010077777777771", terminacion = "1234",
        )
        val guardada = repositorio.observarCuentas().first().first { it.id == cuenta.id }
        assertEquals("002010077777777771", guardada.clabe)
        assertEquals("1234", guardada.terminacion)
        assertEquals(cuenta, guardada)

        val editada = servicio.editarCuentaDeDinero(
            cuenta = guardada,
            nuevoNombre = "BBVA débito",
            saldoActual = Dinero.CERO,
            nuevoSaldo = Dinero.CERO,
            fecha = fecha,
            clabe = null,
            terminacion = "9876",
        )
        val releida = repositorio.observarCuentas().first().first { it.id == cuenta.id }
        assertNull(releida.clabe)
        assertEquals("9876", releida.terminacion)
        assertEquals(releida, editada)
    }

    @Test
    fun efectivo_solo_ajusta_el_saldo_aunque_pidan_renombrarlo() = runTest {
        val repositorio = RepositorioEnMemoria()
        val servicio = ServicioLibro(repositorio)
        val efectivo = repositorio.crearCuenta(CatalogoInicial.CUENTA_EFECTIVO.nombre, TipoCuenta.ACTIVO)
        assertTrue(efectivo.esEfectivo)

        val editada = servicio.editarCuentaDeDinero(
            cuenta = efectivo,
            nuevoNombre = "Cartera",
            saldoActual = Dinero.CERO,
            nuevoSaldo = Dinero.pesos(300),
            fecha = fecha,
            clabe = "002010077777777771",
            terminacion = "1234",
        )

        val releida = repositorio.observarCuentas().first().single { it.id == efectivo.id }
        assertEquals("Efectivo", releida.nombre)
        assertNull(releida.clabe)
        assertNull(releida.terminacion)
        assertEquals(releida, editada)
        assertEquals(Dinero.pesos(300), repositorio.observarSaldos().first()[efectivo.id])
    }

    @Test
    fun solo_la_cuenta_activo_llamada_efectivo_es_efectivo() {
        assertFalse(Cuenta(CuentaId(2), "Nu débito", TipoCuenta.ACTIVO).esEfectivo)
        assertFalse(Cuenta(CuentaId(3), "Efectivo", TipoCuenta.GASTO).esEfectivo)
    }

    @Test
    fun crear_cuenta_sin_datos_los_deja_vacios() = runTest {
        val repositorio = RepositorioEnMemoria()
        val cuenta = ServicioLibro(repositorio).crearCuentaDeDinero("Cartera", Dinero.CERO, fecha)
        assertNull(cuenta.clabe)
        assertNull(cuenta.terminacion)
    }
}
