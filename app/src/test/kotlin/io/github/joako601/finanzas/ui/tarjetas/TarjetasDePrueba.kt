package io.github.joako601.finanzas.ui.tarjetas

import io.github.joako601.finanzas.ui.movimientos.LibroEnMemoria
import io.github.joako601.finanzas.core.domain.dinero.Dinero
import io.github.joako601.finanzas.core.domain.libro.Asiento
import io.github.joako601.finanzas.core.domain.libro.Cuenta
import io.github.joako601.finanzas.core.domain.libro.CuentaId
import io.github.joako601.finanzas.core.domain.libro.Movimiento
import io.github.joako601.finanzas.core.domain.libro.RepositorioLibro
import io.github.joako601.finanzas.core.domain.libro.TipoCuenta
import io.github.joako601.finanzas.core.domain.tarjetas.EstadoDeCuenta
import io.github.joako601.finanzas.core.domain.tarjetas.RepositorioTarjetas
import io.github.joako601.finanzas.core.domain.tarjetas.ServicioTarjetas
import io.github.joako601.finanzas.core.domain.tarjetas.Tarjeta
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate

/** Lo que comparten las pruebas de tarjetas, de su pago y de su estado de cuenta. */
internal object TarjetasDePrueba {
    val debito = Cuenta(CuentaId(1), "Débito", TipoCuenta.ACTIVO)
    val efectivo = Cuenta(CuentaId(2), "Efectivo", TipoCuenta.ACTIVO)
    val capital = Cuenta(CuentaId(3), "Saldos iniciales", TipoCuenta.CAPITAL)
    val nu = Tarjeta(Cuenta(CuentaId(4), "Nu", TipoCuenta.PASIVO), Dinero.pesos(30_000), diaDeCorte = 15, diaLimite = 5)
    val cuentas = listOf(debito, efectivo, capital, nu.cuenta)

    /** Corte del 15 de octubre, límite del 5 de noviembre, sin pagar. */
    val estadoOctubre = EstadoDeCuenta(
        id = 1, tarjeta = nu.id, fechaCorte = LocalDate(2026, 10, 15), fechaLimite = LocalDate(2026, 11, 5),
        pagoSinIntereses = Dinero.pesos(2_500), pagoMinimo = Dinero.pesos(250), cortePredicho = null, limitePredicho = null,
    )

    fun saldo(cuenta: Cuenta, centavos: Long) = Movimiento(
        null, LocalDate(2026, 9, 1), "", listOf(Asiento(cuenta.id, Dinero(centavos)), Asiento(capital.id, Dinero(-centavos))),
    )

    fun libro(movimientos: List<Movimiento>, cuentas: List<Cuenta> = this.cuentas) =
        LibroEnMemoria(cuentas).also { it.movimientos.value = movimientos }

    /** La única tarjeta, con el análisis que arma la pantalla. */
    suspend fun resumen(libro: RepositorioLibro, tarjetas: RepositorioTarjetas, hoy: LocalDate): ResumenTarjeta {
        val vm = TarjetasViewModel(libro, tarjetas, ServicioTarjetas(libro, tarjetas), { hoy })
        // Se cancela para que no siga calculando en otro hilo cuando la prueba quite Main.
        return vm.estado.first { it.tarjetas.isNotEmpty() }.tarjetas.single().also { vm.viewModelScope.coroutineContext.job.cancelAndJoin() }
    }
}

internal class TarjetasFalso(tarjetas: List<Tarjeta>, estados: List<EstadoDeCuenta>) : RepositorioTarjetas {
    private val tarjetas = MutableStateFlow(tarjetas)
    private val estados = MutableStateFlow(estados)

    override fun observarTarjetas(): Flow<List<Tarjeta>> = tarjetas
    override fun observarEstadosDeCuenta(): Flow<List<EstadoDeCuenta>> = estados
    override suspend fun guardarTarjeta(cuenta: Cuenta, lineaDeCredito: Dinero, diaDeCorte: Int, diaLimite: Int): Tarjeta =
        error("no se usa")
    override suspend fun actualizarTarjeta(cuenta: Cuenta, lineaDeCredito: Dinero, diaDeCorte: Int, diaLimite: Int): Tarjeta =
        error("no se usa")
    override suspend fun guardarEstadoDeCuenta(estado: EstadoDeCuenta) = error("no se usa")
    override suspend fun guardarTasaAnual(tarjeta: CuentaId, tasa: Int) {
        tarjetas.value = tarjetas.value.map { if (it.id == tarjeta) it.copy(tasaAnual = tasa) else it }
    }
    override suspend fun eliminarEstadoDeCuenta(tarjetaId: CuentaId, fechaCorte: LocalDate) {
        estados.value = estados.value.filterNot { it.tarjeta == tarjetaId && it.fechaCorte == fechaCorte }
    }
}
