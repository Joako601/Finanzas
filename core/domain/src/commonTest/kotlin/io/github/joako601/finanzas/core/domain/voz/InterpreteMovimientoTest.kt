package io.github.joako601.finanzas.core.domain.voz

import io.github.joako601.finanzas.core.domain.dinero.Dinero
import io.github.joako601.finanzas.core.domain.libro.ClaseRegistro
import io.github.joako601.finanzas.core.domain.libro.Cuenta
import io.github.joako601.finanzas.core.domain.libro.CuentaId
import io.github.joako601.finanzas.core.domain.libro.TipoCuenta
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class InterpreteMovimientoTest {

    private val comida = Cuenta(CuentaId(1), "Comida fuera", TipoCuenta.GASTO)
    private val transporte = Cuenta(CuentaId(2), "Transporte", TipoCuenta.GASTO)
    private val sueldo = Cuenta(CuentaId(3), "Sueldo", TipoCuenta.INGRESO)
    private val reembolsos = Cuenta(CuentaId(4), "Reembolsos", TipoCuenta.INGRESO)
    private val efectivo = Cuenta(CuentaId(10), "Efectivo", TipoCuenta.ACTIVO)
    private val nomina = Cuenta(CuentaId(11), "Nómina BBVA", TipoCuenta.ACTIVO)
    private val tarjeta = Cuenta(CuentaId(12), "Nu", TipoCuenta.PASIVO)

    private val categorias = listOf(comida, transporte, sueldo, reembolsos)
    private val cuentas = listOf(efectivo, nomina, tarjeta)
    private val sugeridas = categorias.associate { it.id to PalabrasSugeridas.para(it.nombre) }

    private fun interpretar(frase: String, palabras: Map<CuentaId, List<String>> = sugeridas) =
        interpretarMovimiento(frase, categorias, cuentas, palabras)

    @Test
    fun gastoConMontoYCategoria() {
        assertEquals(
            MovimientoDictado(ClaseRegistro.GASTO, Dinero.pesos(150), comida.id),
            interpretar("Gasté 150 en comida"),
        )
    }

    @Test
    fun ingresoConMilesYCategoria() {
        assertEquals(
            MovimientoDictado(ClaseRegistro.INGRESO, Dinero.pesos(8000), sueldo.id),
            interpretar("me pagaron 8 mil de sueldo"),
        )
    }

    @Test
    fun palabraSugeridaYTarjetaUnica() {
        assertEquals(
            MovimientoDictado(ClaseRegistro.GASTO, Dinero.pesos(120), transporte.id, tarjeta.id),
            interpretar("120 de uber con la tarjeta"),
        )
    }

    @Test
    fun sinSugeridasNoAdivinaUber() {
        assertNull(interpretar("120 de uber", palabras = emptyMap()).categoriaId)
    }

    @Test
    fun palabraPropiaDelUsuario() {
        val propias = mapOf(transporte.id to listOf("bici"))
        assertEquals(transporte.id, interpretar("45 de la bici", palabras = propias).categoriaId)
    }

    @Test
    fun ganaLaCoincidenciaMasLarga() {
        assertEquals(comida.id, interpretar("230 de uber eats").categoriaId)
    }

    @Test
    fun formasDelMonto() {
        assertEquals(Dinero.pesos(1500, 50), interpretar("pagué $1,500.50 de comida").monto)
        assertEquals(Dinero.pesos(8500), interpretar("8 mil 500 de sueldo").monto)
        assertEquals(Dinero.pesos(1000), interpretar("gasté mil pesos en tacos").monto)
        assertEquals(Dinero.pesos(80), interpretar("80 pesos de café.").monto)
    }

    @Test
    fun cuentaPorNombreSinAcentos() {
        assertEquals(nomina.id, interpretar("me depositaron 500 en nomina bbva").cuentaId)
        assertEquals(efectivo.id, interpretar("100 de comida en efectivo").cuentaId)
    }

    @Test
    fun unIngresoNuncaVaATarjeta() {
        assertNull(interpretar("me pagaron 300 con la tarjeta").cuentaId)
    }

    @Test
    fun loQueFaltaQuedaEnNull() {
        val f = interpretar("gasté en comida")
        assertNull(f.monto)
        assertEquals(comida.id, f.categoriaId)
        assertEquals(MovimientoDictado(), interpretar("hola"))
    }

    @Test
    fun elVerboManda_unGastoNoBuscaEnCategoriasDeIngreso() {
        // "reembolso" es palabra de Reembolsos (ingreso), pero "gasté" lo hace gasto.
        assertNull(interpretar("gasté 50 de reembolso").categoriaId)
        assertEquals(ClaseRegistro.GASTO, interpretar("gasté 50 de reembolso").clase)
    }
}
