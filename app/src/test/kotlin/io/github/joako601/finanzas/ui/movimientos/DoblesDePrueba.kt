package io.github.joako601.finanzas.ui.movimientos

import io.github.joako601.finanzas.core.domain.dinero.Dinero
import io.github.joako601.finanzas.core.domain.libro.Cuenta
import io.github.joako601.finanzas.core.domain.libro.CuentaId
import io.github.joako601.finanzas.core.domain.libro.Movimiento
import io.github.joako601.finanzas.core.domain.libro.MovimientoId
import io.github.joako601.finanzas.core.domain.libro.RepositorioLibro
import io.github.joako601.finanzas.core.domain.libro.TipoCuenta
import io.github.joako601.finanzas.core.domain.libro.saldosPorCuenta
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate

/** Lo que comparten las pruebas de Inicio y de Cuentas: el mismo día, las mismas cuentas y el mismo libro. */
internal object DePrueba {
    val hoy = LocalDate(2026, 11, 19)
    val efectivo = Cuenta(CuentaId(1), "Efectivo", TipoCuenta.ACTIVO)
    val debito = Cuenta(CuentaId(2), "Nu débito", TipoCuenta.ACTIVO)
    val super_ = Cuenta(CuentaId(3), "Súper y despensa", TipoCuenta.GASTO)
    val comida = Cuenta(CuentaId(4), "Comida fuera", TipoCuenta.GASTO)
    val gimnasio = Cuenta(CuentaId(5), "Gimnasio", TipoCuenta.GASTO, archivada = true)
    val nu = Cuenta(CuentaId(6), "Nu", TipoCuenta.PASIVO)

    /** Nuevo en cada prueba: efectivo y débito con $10,000 cada uno para poder gastar. */
    fun libro() = LibroEnMemoria(
        listOf(efectivo, debito, super_, comida, gimnasio, nu),
        fondos = mapOf(efectivo.id to Dinero.pesos(10_000), debito.id to Dinero.pesos(10_000)),
    )
}

/** Libro en memoria con registrar, actualizar y eliminar reales, para probar el ViewModel. */
/** [fondos] es dinero que ya había en las cuentas, fuera de [movimientos], para poder gastar. */
internal class LibroEnMemoria(cuentas: List<Cuenta>, var fondos: Map<CuentaId, Dinero> = emptyMap()) : RepositorioLibro {
    private val capital = Cuenta(CuentaId(99), "Saldos iniciales", TipoCuenta.CAPITAL)
    // Como en Room, la de capital también se observa: sin ella un saldo inicial no se reconoce.
    private val cuentas = MutableStateFlow(cuentas + capital)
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
