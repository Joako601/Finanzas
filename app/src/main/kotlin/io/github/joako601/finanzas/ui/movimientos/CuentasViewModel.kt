package io.github.joako601.finanzas.ui.movimientos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.joako601.finanzas.FinanzasApp
import io.github.joako601.finanzas.core.domain.dinero.Dinero
import io.github.joako601.finanzas.core.domain.libro.Cuenta
import io.github.joako601.finanzas.core.domain.libro.CuentaId
import io.github.joako601.finanzas.core.domain.libro.RepositorioLibro
import io.github.joako601.finanzas.core.domain.libro.ServicioLibro
import io.github.joako601.finanzas.core.domain.libro.TipoCuenta
import io.github.joako601.finanzas.core.domain.libro.clabeValida
import io.github.joako601.finanzas.core.domain.libro.esEfectivo
import io.github.joako601.finanzas.core.domain.libro.terminacionValida
import io.github.joako601.finanzas.ui.componentes.limpiarMonto
import io.github.joako601.finanzas.ui.hoy
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

/**
 * Efectivo, débito y tarjetas: crear, editar, archivar y reactivar, y con cuál se abre la
 * captura. Lo usan Inicio (diálogo de cuenta) y Perfil → Cuentas.
 */
class CuentasViewModel(
    private val repositorio: RepositorioLibro,
    private val servicio: ServicioLibro,
    private val fechaDeHoy: () -> LocalDate,
    private val ultimaCuentaUsada: UltimaCuentaUsada = UltimaCuentaUsada.EnMemoria(),
) : ViewModel() {

    /** Eagerly: [puedeArchivar] lo lee aunque la pantalla solo muestre el diálogo y no la lista. */
    val estado: StateFlow<EstadoCuentas> =
        combine(repositorio.observarCuentas(), repositorio.observarSaldos(), ::estadoCuentas)
            .stateIn(viewModelScope, SharingStarted.Eagerly, EstadoCuentas())

    /** La cuenta con la que se abre la captura: la última usada o la que se eligió en Perfil. */
    val cuentaAlRegistrar: StateFlow<CuentaId?> = ultimaCuentaUsada.actual

    fun elegirCuentaAlRegistrar(id: CuentaId) = ultimaCuentaUsada.guardar(id)

    /** Una cuenta archivada ya no se ofrece al registrar. */
    private fun olvidarSiEraLaUltima(id: CuentaId) {
        if (ultimaCuentaUsada.actual.value == id) ultimaCuentaUsada.guardar(null)
    }

    // ---- Archivar y reactivar cuentas desde Perfil ----

    private val _errorCuentas = MutableStateFlow(false)
    val errorCuentas: StateFlow<Boolean> = _errorCuentas.asStateFlow()

    fun consumirErrorCuentas() {
        _errorCuentas.value = false
    }

    /** Nunca deja sin efectivo ni débito activos: sin ellos no hay disponible ni dónde registrar un ingreso. */
    fun puedeArchivar(cuenta: Cuenta): Boolean = !cuenta.esEfectivo &&
        (cuenta.tipo != TipoCuenta.ACTIVO || estado.value.cuentasDeDinero.count { it.cuenta.id != cuenta.id } > 0)

    /** Archivar o reactivar conserva el historial; solo cambia si aparece y si cuenta en los totales. */
    fun cambiarArchivada(cuenta: Cuenta, archivada: Boolean) {
        if (archivada && !puedeArchivar(cuenta)) return
        _errorCuentas.value = false
        viewModelScope.launch {
            try {
                repositorio.cambiarArchivada(cuenta.id, archivada)
                if (archivada) olvidarSiEraLaUltima(cuenta.id)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _errorCuentas.value = true
            }
        }
    }

    // ---- Nueva cuenta y edición de cuenta ----

    private val _nuevaCuenta = MutableStateFlow<NuevaCuenta?>(null)
    val nuevaCuenta: StateFlow<NuevaCuenta?> = _nuevaCuenta.asStateFlow()

    fun abrirNuevaCuenta(permitirCredito: Boolean = false) {
        _nuevaCuenta.value = NuevaCuenta(permitirCredito = permitirCredito)
    }

    fun abrirEditarCuenta(saldoCuenta: SaldoCuenta) {
        val monto = saldoCuenta.saldo.textoEditable()
        _nuevaCuenta.value = NuevaCuenta(
            nombre = saldoCuenta.cuenta.nombre,
            saldoTexto = if (saldoCuenta.saldo.esNegativo) "-$monto" else monto,
            clabe = saldoCuenta.cuenta.clabe.orEmpty(),
            terminacion = saldoCuenta.cuenta.terminacion.orEmpty(),
            editando = saldoCuenta,
        )
    }

    fun cerrarNuevaCuenta() {
        _nuevaCuenta.value = null
    }

    fun pedirArchivarCuenta() = _nuevaCuenta.update {
        if (it?.editando == null || it.guardando) it else it.copy(confirmandoArchivar = true, errorAlGuardar = false)
    }

    fun cancelarArchivarCuenta() = _nuevaCuenta.update { it?.copy(confirmandoArchivar = false) }

    /** Archiva la cuenta en edición: deja de aparecer y de contar, pero conserva su historial. */
    fun archivarCuenta() {
        val actual = _nuevaCuenta.value ?: return
        val cuenta = actual.editando?.cuenta ?: return
        if (actual.guardando || !actual.confirmandoArchivar || !puedeArchivar(cuenta)) return
        _nuevaCuenta.value = actual.copy(guardando = true, errorAlGuardar = false)
        viewModelScope.launch {
            try {
                repositorio.cambiarArchivada(cuenta.id, archivada = true)
                olvidarSiEraLaUltima(cuenta.id)
                _nuevaCuenta.value = null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _nuevaCuenta.update { it?.copy(guardando = false, errorAlGuardar = true) }
            }
        }
    }

    fun cambiarNombreCuenta(nombre: String) =
        _nuevaCuenta.update { it?.copy(nombre = nombre.take(Cuenta.LARGO_MAXIMO_NOMBRE), errorNombre = false, errorAlGuardar = false) }

    fun cambiarSaldoCuenta(texto: String) = _nuevaCuenta.update { actual ->
        actual?.let {
            val limpio = if (it.editando != null && texto.startsWith("-")) {
                "-" + limpiarMonto(texto.removePrefix("-"))
            } else {
                limpiarMonto(texto)
            }
            it.copy(
                saldoTexto = limpio,
                saldoModificado = true,
                errorSaldo = false,
                errorAlGuardar = false,
            )
        }
    }

    fun cambiarClabe(texto: String) =
        _nuevaCuenta.update { it?.copy(clabe = texto.filter(Char::isDigit).take(18), errorClabe = false, errorAlGuardar = false) }

    fun cambiarTerminacion(texto: String) =
        _nuevaCuenta.update { it?.copy(terminacion = texto.filter(Char::isDigit).take(4), errorTerminacion = false, errorAlGuardar = false) }

    /** [onCuentaCreada]: quien abrió el diálogo desde otra hoja (captura, pago, fijo) la selecciona ahí. */
    fun guardarNuevaCuenta(onCuentaCreada: (CuentaId) -> Unit = {}) {
        val actual = _nuevaCuenta.value ?: return
        if (actual.guardando) return
        val editando = actual.editando
        val saldo = when {
            editando != null && !actual.saldoModificado -> editando.saldo
            actual.saldoTexto.isBlank() -> Dinero.CERO
            editando != null && actual.saldoTexto.startsWith("-") ->
                Dinero.parsear(actual.saldoTexto.removePrefix("-"))?.let { -it }
            else -> Dinero.parsear(actual.saldoTexto)
        }
        val clabe = actual.clabe.ifBlank { null }
        val terminacion = actual.terminacion.ifBlank { null }
        val errorNombre = actual.nombre.isBlank()
        val errorSaldo = saldo == null
        val errorClabe = clabe != null && !clabeValida(clabe)
        val errorTerminacion = terminacion != null && !terminacionValida(terminacion)
        if (errorNombre || errorSaldo || errorClabe || errorTerminacion) {
            _nuevaCuenta.value = actual.copy(
                errorNombre = errorNombre,
                errorSaldo = errorSaldo,
                errorClabe = errorClabe,
                errorTerminacion = errorTerminacion,
                errorAlGuardar = false,
            )
            return
        }
        _nuevaCuenta.value = actual.copy(guardando = true, errorAlGuardar = false)
        viewModelScope.launch {
            try {
                if (editando == null) {
                    val creada = servicio.crearCuentaDeDinero(actual.nombre, saldo, fechaDeHoy(), clabe, terminacion)
                    ultimaCuentaUsada.guardar(creada.id)
                    onCuentaCreada(creada.id)
                } else {
                    servicio.editarCuentaDeDinero(
                        cuenta = editando.cuenta,
                        nuevoNombre = actual.nombre,
                        saldoActual = editando.saldo,
                        nuevoSaldo = saldo,
                        fecha = fechaDeHoy(),
                        clabe = clabe,
                        terminacion = terminacion,
                    )
                }
                _nuevaCuenta.value = null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _nuevaCuenta.update { it?.copy(guardando = false, errorAlGuardar = true) }
            }
        }
    }

    companion object {
        /** Cómo crear este ViewModel con sus dependencias tomadas del contenedor de la app. */
        val Fabrica: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as FinanzasApp
                CuentasViewModel(
                    repositorio = app.contenedor.repositorioLibro,
                    servicio = app.contenedor.servicioLibro,
                    fechaDeHoy = ::hoy,
                    ultimaCuentaUsada = app.contenedor.ultimaCuentaUsada,
                )
            }
        }
    }
}
