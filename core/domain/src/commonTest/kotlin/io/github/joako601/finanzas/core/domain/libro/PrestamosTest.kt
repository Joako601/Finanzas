package io.github.joako601.finanzas.core.domain.libro

import io.github.joako601.finanzas.core.domain.analisis.CalculadorAnalisis
import io.github.joako601.finanzas.core.domain.analisis.PeriodoAnalisis
import io.github.joako601.finanzas.core.domain.dinero.Dinero
import io.github.joako601.finanzas.core.domain.disponible.LineaDeTiempo
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** "Me deben / Debo" (D-035): prestar mueve dinero, no lo gasta. */
class PrestamosTest {

    private val hoy = LocalDate(2026, 11, 22)
    private val debito = Cuenta(CuentaId(10), "Débito", TipoCuenta.ACTIVO)
    private val nu = Cuenta(CuentaId(11), "Nu", TipoCuenta.PASIVO)
    private val ana = Cuenta(CuentaId(12), "Ana", TipoCuenta.PERSONA)
    private val beto = Cuenta(CuentaId(13), "Beto", TipoCuenta.PERSONA)
    private val capital = Cuenta(CuentaId(14), "Saldos iniciales", TipoCuenta.CAPITAL)
    private val cuentas = listOf(debito, nu, ana, beto, capital)

    private val libro = RepositorioEnMemoria()
    private val servicio = ServicioLibro(libro)

    private fun mover(desde: Cuenta, hacia: Cuenta, pesos: Long, fecha: LocalDate = hoy) =
        Registro.transferencia(fecha, Dinero.pesos(pesos), desde, hacia)

    private fun fondos(cuenta: Cuenta, pesos: Long, fecha: LocalDate = LocalDate(2026, 9, 10)) =
        Registro.saldoInicial(fecha, cuenta, Dinero.pesos(pesos), capital)

    private fun linea(movimientos: List<Movimiento>, cuentas: List<Cuenta> = this.cuentas) = LineaDeTiempo.calcular(
        cuentas = cuentas, saldos = saldosPorCuenta(movimientos), tarjetas = emptyList(), estados = emptyList(),
        pagos = emptyList(), recurrentes = emptyList(), hoy = hoy, compras = emptyList(),
    )

    private fun corte(movimientos: List<Movimiento>, cuentas: List<Cuenta> = this.cuentas) =
        CalculadorAnalisis.calcularCorte(PeriodoAnalisis.MES, cuentas.associateBy { it.id }, movimientos, linea(movimientos, cuentas))

    // ---- Qué es un préstamo ----

    @Test
    fun prestar_cobrar_y_que_me_presten_son_transferencias() {
        for ((desde, hacia) in listOf(debito to ana, ana to debito)) {
            val resumen = mover(desde, hacia, 500).resumir(cuentas.associateBy { it.id })

            assertEquals(ClaseMovimiento.TRANSFERENCIA, resumen.clase)
            assertEquals(Dinero.pesos(500), resumen.monto)
            assertEquals(desde, resumen.cuenta)
            assertEquals(hacia, resumen.contraparte)
            assertEquals(null, resumen.categoria)
        }
    }

    @Test
    fun el_saldo_inicial_de_una_persona_no_es_ingreso_ni_gasto() {
        for (pesos in listOf(Dinero.pesos(500), -Dinero.pesos(500))) {
            val resumen = Registro.saldoInicial(hoy, ana, pesos, capital).resumir(cuentas.associateBy { it.id })
            assertEquals(ClaseMovimiento.SALDO_INICIAL, resumen.clase)
            assertEquals(ana, resumen.cuenta)
            assertEquals(Dinero.pesos(500), resumen.monto)
        }
    }

    @Test
    fun entre_personas_o_con_una_tarjeta_se_rechaza() {
        for ((desde, hacia) in listOf(ana to beto, ana to nu, nu to ana)) {
            assertFailsWith<IllegalArgumentException> { mover(desde, hacia, 100) }
        }
        fun errores(desde: Cuenta, hacia: Cuenta) =
            assertIs<ResultadoRegistro.Invalido>(Registro.desdeTransferencia("100", desde, hacia, hoy, "")).errores

        assertEquals(setOf(ErrorRegistro.SIN_DESTINO), errores(ana, beto))
        assertEquals(setOf(ErrorRegistro.SIN_DESTINO), errores(ana, nu))
        assertEquals(setOf(ErrorRegistro.SIN_CUENTA), errores(nu, ana))
    }

    @Test
    fun una_persona_no_paga_un_gasto_ni_recibe_un_ingreso() {
        val comida = Cuenta(CuentaId(20), "Comida", TipoCuenta.GASTO)
        val sueldo = Cuenta(CuentaId(21), "Sueldo", TipoCuenta.INGRESO)
        for ((clase, categoria) in listOf(ClaseRegistro.GASTO to comida, ClaseRegistro.INGRESO to sueldo)) {
            val resultado = Registro.desdeCaptura(clase, "100", ana, categoria, hoy, "")
            assertEquals(ResultadoRegistro.Invalido(setOf(ErrorRegistro.SIN_CUENTA)), resultado)
        }
    }

    // ---- Disponible y patrimonio ----

    @Test
    fun prestar_baja_el_disponible_y_cobrar_lo_regresa() {
        val conFondos = listOf(fondos(debito, 5_000))
        val prestado = conFondos + mover(debito, ana, 1_000)

        assertEquals(Dinero.pesos(4_000), linea(prestado).disponible)
        assertEquals(Dinero.pesos(4_400), linea(prestado + mover(ana, debito, 400)).disponible)
        // Que me presten sube lo que hay en cuentas.
        assertEquals(Dinero.pesos(7_000), linea(conFondos + mover(ana, debito, 2_000)).disponible)
    }

    @Test
    fun prestar_no_cambia_el_patrimonio_ni_hoy_ni_en_los_cierres() {
        val movimientos = listOf(
            fondos(debito, 5_000),
            mover(debito, ana, 1_000, LocalDate(2026, 10, 20)),
            mover(ana, debito, 400, LocalDate(2026, 11, 5)),
            mover(beto, debito, 2_000, LocalDate(2026, 11, 6)),
        )

        val corte = corte(movimientos)

        assertEquals(Dinero.pesos(6_400), corte.patrimonio.enCuentas)
        assertEquals(-Dinero.pesos(1_400), corte.patrimonio.conPersonas)
        assertEquals(Dinero.pesos(5_000), corte.patrimonio.neto)
        assertEquals(listOf(LocalDate(2026, 9, 30), LocalDate(2026, 10, 31), hoy), corte.patrimonioMensual.map { it.fecha })
        assertTrue(corte.patrimonioMensual.all { it.neto == Dinero.pesos(5_000) }, "${corte.patrimonioMensual}")
        // Ni ingreso ni gasto: los $2,400 de noviembre van aparte.
        assertEquals(Dinero.CERO, corte.flujo.entradas)
        assertEquals(Dinero.CERO, corte.flujo.salidas)
        assertEquals(Dinero.pesos(2_400), corte.flujo.entreCuentas)
    }

    @Test
    fun una_persona_archivada_no_cuenta_en_el_patrimonio() {
        val movimientos = listOf(fondos(debito, 5_000), fondos(ana, 700), fondos(beto, 300))

        assertEquals(Dinero.pesos(6_000), corte(movimientos).patrimonio.neto)
        val sinAna = corte(movimientos, cuentas.map { if (it == ana) it.copy(archivada = true) else it })
        assertEquals(Dinero.pesos(300), sinAna.patrimonio.conPersonas)
        assertEquals(Dinero.pesos(5_300), sinAna.patrimonio.neto)
    }

    // ---- Guardar ----

    @Test
    fun prestar_se_limita_por_mi_cuenta_y_recibir_no_revisa_a_la_persona() = runTest {
        libro.registrar(fondos(debito, 500))

        assertEquals(
            ResultadoRegistro.Invalido(setOf(ErrorRegistro.SIN_FONDOS), Dinero.pesos(500)),
            servicio.guardarTransferencia("501", debito, ana, hoy, ""),
        )
        assertEquals(1, libro.observarMovimientos().first().size)

        // Ana no debe nada: que me dé $800 deja que yo le deba $800.
        assertIs<ResultadoRegistro.Valido>(servicio.guardarTransferencia("800", ana, debito, hoy, ""))
        assertEquals(-Dinero.pesos(800), libro.saldoDe(ana.id))
        assertEquals(Dinero.pesos(1_300), libro.saldoDe(debito.id))
    }

    @Test
    fun crear_una_persona_con_lo_que_me_debe_o_lo_que_le_debo() = runTest {
        val meDebe = servicio.crearCuentaDeDinero(" Ana ", Dinero.pesos(500), hoy, tipo = TipoCuenta.PERSONA)
        val leDebo = servicio.crearCuentaDeDinero("Beto", -Dinero.pesos(300), hoy, tipo = TipoCuenta.PERSONA)

        assertEquals("Ana" to TipoCuenta.PERSONA, meDebe.nombre to meDebe.tipo)
        assertEquals(Dinero.pesos(500), libro.saldoDe(meDebe.id))
        assertEquals(-Dinero.pesos(300), libro.saldoDe(leDebo.id))
        assertFailsWith<IllegalArgumentException> { servicio.crearCuentaDeDinero("Nu", Dinero.CERO, hoy, tipo = TipoCuenta.PASIVO) }
    }

    @Test
    fun editar_una_persona_cambia_nombre_y_saldo_en_los_dos_sentidos() = runTest {
        val creada = servicio.crearCuentaDeDinero("Ana", Dinero.pesos(500), hoy, tipo = TipoCuenta.PERSONA)

        val editada = servicio.editarCuentaDeDinero(creada, " Ana López ", Dinero.pesos(500), -Dinero.pesos(200), hoy)
        assertEquals(editada, libro.observarCuentas().first().single { it.id == creada.id })
        assertEquals("Ana López", editada.nombre)
        assertEquals(-Dinero.pesos(200), libro.saldoDe(creada.id))

        servicio.editarCuentaDeDinero(editada, "Ana López", -Dinero.pesos(200), Dinero.pesos(300), hoy)
        assertEquals(Dinero.pesos(300), libro.saldoDe(creada.id))
    }
}
