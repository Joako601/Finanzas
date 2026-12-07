package io.github.joako601.finanzas.core.domain.libro

import io.github.joako601.finanzas.core.domain.dinero.Dinero
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class FondosTest {

    private val fecha = LocalDate(2026, 12, 3)
    private val vale = Cuenta(CuentaId(1), "Vale de despensa", TipoCuenta.ACTIVO)
    private val debito = Cuenta(CuentaId(2), "Nu débito", TipoCuenta.ACTIVO)
    private val nu = Cuenta(CuentaId(3), "Nu", TipoCuenta.PASIVO)
    private val super_ = Cuenta(CuentaId(4), "Súper y despensa", TipoCuenta.GASTO)
    private val sueldo = Cuenta(CuentaId(5), "Sueldo", TipoCuenta.INGRESO)

    private fun pesos(p: Long) = Dinero.pesos(p)

    private fun gasto(monto: String, cuenta: Cuenta, disponible: Dinero?, meses: Int? = null) =
        Registro.desdeCaptura(ClaseRegistro.GASTO, monto, cuenta, super_, fecha, "", meses, disponible)

    @Test
    fun disponible_en_una_cuenta_de_dinero_es_su_saldo() {
        assertEquals(pesos(100), Registro.disponibleEn(vale, pesos(100), linea = null))
    }

    @Test
    fun disponible_en_tarjeta_es_la_linea_menos_la_deuda() {
        assertEquals(pesos(200), Registro.disponibleEn(nu, -pesos(4_800), linea = pesos(5_000)))
        // Saldo a favor: el banco deja gastar más que la línea.
        assertEquals(pesos(5_300), Registro.disponibleEn(nu, pesos(300), linea = pesos(5_000)))
    }

    @Test
    fun tarjeta_sin_linea_o_categoria_no_tienen_limite() {
        assertNull(Registro.disponibleEn(nu, -pesos(100), linea = null))
        assertNull(Registro.disponibleEn(super_, pesos(100), linea = null))
    }

    @Test
    fun al_editar_regresa_lo_que_el_movimiento_viejo_saco_de_esa_cuenta() {
        val viejo = Registro.gasto(fecha, pesos(80), vale, super_)

        // El saldo de 20 ya descuenta los 80 del gasto que se edita.
        assertEquals(pesos(100), Registro.disponibleEn(vale, pesos(20), null, anterior = viejo))
    }

    @Test
    fun al_editar_cambiando_de_cuenta_la_nueva_no_recibe_nada() {
        val viejo = Registro.gasto(fecha, pesos(80), vale, super_)

        assertEquals(pesos(50), Registro.disponibleEn(debito, pesos(50), null, anterior = viejo))
    }

    @Test
    fun al_editar_un_ingreso_ese_dinero_ya_no_cuenta() {
        val viejo = Registro.ingreso(fecha, pesos(100), vale, sueldo)

        assertEquals(Dinero.CERO, Registro.disponibleEn(vale, pesos(100), null, anterior = viejo))
    }

    @Test
    fun al_editar_una_transferencia_invirtiendo_las_cuentas_el_nuevo_origen_pierde_lo_recibido() {
        val viejo = Registro.transferencia(fecha, pesos(100), debito, vale)

        // El vale tiene 150 contando los 100 que recibió; sin ellos le quedan 50.
        assertEquals(pesos(50), Registro.disponibleEn(vale, pesos(150), null, anterior = viejo))
    }

    @Test
    fun cuenta_ya_en_negativo_bloquea_lo_nuevo_pero_deja_editar_sin_empeorar() {
        assertEquals(Dinero.CERO, Registro.disponibleEn(vale, -pesos(30), null))

        val viejo = Registro.gasto(fecha, pesos(80), vale, super_)
        assertEquals(pesos(80), Registro.disponibleEn(vale, -pesos(30), null, anterior = viejo))
    }

    @Test
    fun gasto_mayor_al_disponible_es_sin_fondos_y_dice_cuanto_hay() {
        val resultado = assertIs<ResultadoRegistro.Invalido>(gasto("150", vale, disponible = pesos(100)))

        assertEquals(setOf(ErrorRegistro.SIN_FONDOS), resultado.errores)
        assertEquals(pesos(100), resultado.disponible)
    }

    @Test
    fun gasto_igual_al_disponible_es_valido() {
        assertIs<ResultadoRegistro.Valido>(gasto("100", vale, disponible = pesos(100)))
    }

    @Test
    fun sin_disponible_no_se_limita() {
        assertIs<ResultadoRegistro.Valido>(gasto("1000000", nu, disponible = null))
    }

    @Test
    fun compra_a_meses_ocupa_la_linea_completa() {
        assertIs<ResultadoRegistro.Invalido>(gasto("300", nu, disponible = pesos(200), meses = 3))
    }

    @Test
    fun un_ingreso_ignora_el_disponible() {
        val resultado = Registro.desdeCaptura(ClaseRegistro.INGRESO, "500", vale, sueldo, fecha, "", disponible = Dinero.CERO)

        assertIs<ResultadoRegistro.Valido>(resultado)
    }

    @Test
    fun con_otros_errores_no_agrega_sin_fondos() {
        val resultado = assertIs<ResultadoRegistro.Invalido>(
            Registro.desdeCaptura(ClaseRegistro.GASTO, "150", vale, null, fecha, "", disponible = pesos(100)),
        )

        assertEquals(setOf(ErrorRegistro.SIN_CATEGORIA), resultado.errores)
        assertNull(resultado.disponible)
    }

    @Test
    fun transferencia_sin_fondos_en_el_origen() {
        val resultado = assertIs<ResultadoRegistro.Invalido>(
            Registro.desdeTransferencia("600", debito, vale, fecha, "", disponible = pesos(500)),
        )

        assertEquals(setOf(ErrorRegistro.SIN_FONDOS), resultado.errores)
        assertEquals(pesos(500), resultado.disponible)
        assertIs<ResultadoRegistro.Valido>(Registro.desdeTransferencia("500", debito, vale, fecha, "", disponible = pesos(500)))
    }
}
