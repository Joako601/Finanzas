package io.github.joako601.finanzas.ui.movimientos

import io.github.joako601.finanzas.core.domain.libro.Cuenta
import io.github.joako601.finanzas.ui.componentes.textoEditable
import io.github.joako601.finanzas.ui.guardar
import io.github.joako601.finanzas.ui.cerrar
import io.github.joako601.finanzas.ui.editar
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.joako601.finanzas.FinanzasApp
import io.github.joako601.finanzas.core.domain.libro.ClaseMovimiento
import io.github.joako601.finanzas.core.domain.libro.MovimientoResumido
import io.github.joako601.finanzas.core.domain.libro.Registro
import io.github.joako601.finanzas.core.domain.libro.RepositorioLibro
import io.github.joako601.finanzas.core.domain.libro.ResultadoRegistro
import io.github.joako601.finanzas.core.domain.libro.ServicioLibro
import io.github.joako601.finanzas.core.domain.libro.TipoCuenta
import io.github.joako601.finanzas.ui.componentes.limpiarMonto
import io.github.joako601.finanzas.ui.hoy
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

/**
 * Una transferencia entre efectivo y débito se corrige en su diálogo. Una que toca una tarjeta
 * (disposición de efectivo) no tiene formulario todavía: solo se puede eliminar.
 */
val MovimientoResumido.esTransferenciaEditable: Boolean
    get() = clase == ClaseMovimiento.TRANSFERENCIA && cuenta.traspasable && contraparte.traspasable

private val Cuenta?.traspasable: Boolean get() = this?.tipo == TipoCuenta.ACTIVO || this?.tipo == TipoCuenta.PERSONA

/** Diálogo de transferencia entre cuentas propias: registrar, corregir y repetir. */
class TransferenciaViewModel(
    private val libro: RepositorioLibro,
    private val servicio: ServicioLibro,
    private val fechaDeHoy: () -> LocalDate,
) : ViewModel() {

    private val _transferencia = MutableStateFlow<Transferencia?>(null)
    val transferencia: StateFlow<Transferencia?> = _transferencia.asStateFlow()

    private suspend fun cuentasActivas() = libro.observarCuentas().first().filter { it.tipo == TipoCuenta.ACTIVO && !it.archivada }

    /**
     * Propone de la primera cuenta a la segunda; lo normal es cambiar una de las dos. Con [persona],
     * de la primera cuenta a ella si [leDoy], o al revés (D-035).
     */
    fun abrir(persona: Cuenta? = null, leDoy: Boolean = true) {
        viewModelScope.launch {
            val cuentas = cuentasActivas()
            val propia = cuentas.getOrNull(0)?.id
            val otra = (persona ?: cuentas.getOrNull(1))?.id
            _transferencia.value = Transferencia(
                cuentas = cuentas + listOfNotNull(persona),
                fecha = fechaDeHoy(),
                desdeId = if (leDoy) propia else otra,
                haciaId = if (leDoy) otra else propia,
            )
        }
    }

    fun abrirEdicion(resumen: MovimientoResumido) {
        val movimiento = resumen.movimiento
        val id = movimiento.id ?: return
        if (!resumen.esTransferenciaEditable) return
        viewModelScope.launch {
            _transferencia.value = Transferencia(
                cuentas = cuentasActivas() + listOfNotNull(resumen.cuenta, resumen.contraparte).filter { it.archivada || it.tipo == TipoCuenta.PERSONA },
                montoTexto = resumen.monto.textoEditable(),
                desdeId = resumen.cuenta?.id,
                haciaId = resumen.contraparte?.id,
                fecha = movimiento.fecha,
                nota = movimiento.descripcion,
                editando = id,
            )
        }
    }

    /** Al editar: cierra la edición y abre una transferencia nueva con lo mismo, fechada hoy. */
    fun repetirHoy() = _transferencia.editar { t ->
        Transferencia(
            cuentas = t.cuentas.filterNot { c -> c.archivada }, montoTexto = t.montoTexto,
            desdeId = t.desdeId, haciaId = t.haciaId, fecha = fechaDeHoy(), nota = t.nota,
        )
    }

    fun cerrar() = _transferencia.cerrar()

    /** Como en la captura: los errores se recalculan solo después del primer intento de guardar. */
    fun editar(cambio: Transferencia.() -> Transferencia) = _transferencia.editar { actual ->
        val nueva = actual.cambio().let { it.copy(montoTexto = limpiarMonto(it.montoTexto)) }
        val invalido = if (nueva.errores.isEmpty()) null else nueva.revisar(actual) as? ResultadoRegistro.Invalido
        nueva.copy(errores = invalido?.errores.orEmpty(), disponible = invalido?.disponible)
    }

    /** Revisión en pantalla, con lo que alcanzaba al intentar guardar; la que cuenta la hace [servicio]. */
    private fun Transferencia.revisar(antes: Transferencia) = Registro.desdeTransferencia(
        montoTexto, desde, hacia, fecha, nota, disponible = disponible.takeIf { desdeId == antes.desdeId },
    )

    fun guardar() = guardar(_transferencia) { actual ->
        val resultado = servicio.guardarTransferencia(
            actual.montoTexto, actual.desde, actual.hacia, actual.fecha, actual.nota, actual.editando,
        )
        (resultado as? ResultadoRegistro.Invalido)?.let { actual.copy(errores = it.errores, disponible = it.disponible) }
    }

    companion object {
        val Fabrica: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val contenedor = (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as FinanzasApp).contenedor
                TransferenciaViewModel(contenedor.repositorioLibro, contenedor.servicioLibro, ::hoy)
            }
        }
    }
}
