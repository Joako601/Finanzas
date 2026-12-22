package io.github.joako601.finanzas.ui.movimientos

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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

/**
 * Una transferencia entre efectivo y débito se corrige en su diálogo. Una que toca una tarjeta
 * (disposición de efectivo) no tiene formulario todavía: solo se puede eliminar.
 */
val MovimientoResumido.esTransferenciaEditable: Boolean
    get() = clase == ClaseMovimiento.TRANSFERENCIA && cuenta?.tipo == TipoCuenta.ACTIVO && contraparte?.tipo == TipoCuenta.ACTIVO

/** Diálogo de transferencia entre cuentas propias: registrar, corregir y repetir. */
class TransferenciaViewModel(
    private val libro: RepositorioLibro,
    private val servicio: ServicioLibro,
    private val fechaDeHoy: () -> LocalDate,
) : ViewModel() {

    private val _transferencia = MutableStateFlow<Transferencia?>(null)
    val transferencia: StateFlow<Transferencia?> = _transferencia.asStateFlow()

    private suspend fun cuentasActivas() = libro.observarCuentas().first().filter { it.tipo == TipoCuenta.ACTIVO && !it.archivada }

    /** Propone de la primera cuenta a la segunda; lo normal es cambiar una de las dos. */
    fun abrir() {
        viewModelScope.launch {
            val cuentas = cuentasActivas()
            _transferencia.value = Transferencia(
                cuentas = cuentas, fecha = fechaDeHoy(), desdeId = cuentas.getOrNull(0)?.id, haciaId = cuentas.getOrNull(1)?.id,
            )
        }
    }

    fun abrirEdicion(resumen: MovimientoResumido) {
        val movimiento = resumen.movimiento
        val id = movimiento.id ?: return
        if (!resumen.esTransferenciaEditable) return
        viewModelScope.launch {
            _transferencia.value = Transferencia(
                cuentas = cuentasActivas() + listOfNotNull(resumen.cuenta, resumen.contraparte).filter { it.archivada },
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
    fun repetirHoy() = _transferencia.update {
        it?.let { t ->
            Transferencia(
                cuentas = t.cuentas.filterNot { c -> c.archivada }, montoTexto = t.montoTexto,
                desdeId = t.desdeId, haciaId = t.haciaId, fecha = fechaDeHoy(), nota = t.nota,
            )
        }
    }

    fun cerrar() {
        _transferencia.value = null
    }

    /** Como en la captura: los errores se recalculan solo después del primer intento de guardar. */
    fun editar(cambio: Transferencia.() -> Transferencia) = _transferencia.update { actual ->
        actual?.cambio()?.let { editada ->
            val nueva = editada.copy(montoTexto = limpiarMonto(editada.montoTexto), errorAlGuardar = false)
            val invalido = if (nueva.errores.isEmpty()) null else nueva.revisar(actual) as? ResultadoRegistro.Invalido
            nueva.copy(errores = invalido?.errores.orEmpty(), disponible = invalido?.disponible)
        }
    }

    /** Revisión en pantalla, con lo que alcanzaba al intentar guardar; la que cuenta la hace [servicio]. */
    private fun Transferencia.revisar(antes: Transferencia) = Registro.desdeTransferencia(
        montoTexto, desde, hacia, fecha, nota, disponible = disponible.takeIf { desdeId == antes.desdeId },
    )

    fun guardar() {
        val actual = _transferencia.value ?: return
        if (actual.guardando) return
        _transferencia.value = actual.copy(guardando = true, errorAlGuardar = false)
        viewModelScope.launch {
            try {
                val resultado = servicio.guardarTransferencia(
                    actual.montoTexto, actual.desde, actual.hacia, actual.fecha, actual.nota, actual.editando,
                )
                _transferencia.update {
                    if (resultado is ResultadoRegistro.Invalido) {
                        it?.copy(errores = resultado.errores, disponible = resultado.disponible, guardando = false)
                    } else {
                        null
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _transferencia.update { it?.copy(guardando = false, errorAlGuardar = true) }
            }
        }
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
