package io.github.joako601.finanzas.ui.tarjetas

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.joako601.finanzas.FinanzasApp
import io.github.joako601.finanzas.core.domain.tarjetas.CalendarioTarjeta
import io.github.joako601.finanzas.core.domain.tarjetas.ErrorEstadoDeCuenta
import io.github.joako601.finanzas.core.domain.tarjetas.EstadoDeCuenta
import io.github.joako601.finanzas.core.domain.tarjetas.RepositorioTarjetas
import io.github.joako601.finanzas.core.domain.tarjetas.ServicioTarjetas
import io.github.joako601.finanzas.core.domain.tarjetas.SituacionTarjeta
import io.github.joako601.finanzas.core.domain.tarjetas.Tarjeta
import io.github.joako601.finanzas.ui.hoy
import io.github.joako601.finanzas.ui.movimientos.textoEditable
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

/** Diálogo de captura de estado de cuenta. */
data class CapturaEstadoDeCuenta(
    val tarjeta: Tarjeta,
    val fechaCorte: LocalDate,
    val fechaLimite: LocalDate,
    val fechaCorteOriginal: LocalDate? = null,
    val pagoSinIntereses: String = "",
    val pagoMinimo: String = "",
    val errores: Set<ErrorEstadoDeCuenta> = emptySet(),
    val errorAlGuardar: Boolean = false,
    val guardando: Boolean = false,
    /** Al editar un estado guardado: el diálogo muestra la confirmación de eliminarlo. */
    val confirmandoEliminar: Boolean = false,
)

/** Capturar, corregir o eliminar el estado de cuenta de una tarjeta. */
class EstadoDeCuentaViewModel(
    private val repositorioTarjetas: RepositorioTarjetas,
    private val servicio: ServicioTarjetas,
    private val fechaDeHoy: () -> LocalDate,
) : ViewModel() {

    private val _captura = MutableStateFlow<CapturaEstadoDeCuenta?>(null)
    val captura: StateFlow<CapturaEstadoDeCuenta?> = _captura.asStateFlow()

    fun abrir(resumen: ResumenTarjeta) {
        val hoy = fechaDeHoy()
        val ultimoCorte = CalendarioTarjeta.ultimoCorteHasta(resumen.tarjeta, hoy)
        val estadoEditable = when (val s = resumen.situacion) {
            is SituacionTarjeta.CapturaPendiente -> null
            is SituacionTarjeta.PagoPendiente -> s.estado
            is SituacionTarjeta.Pagado -> s.estado
            is SituacionTarjeta.EnCiclo -> resumen.analisis.vencidoPendiente?.estado
                ?.takeIf { it.fechaCorte >= ultimoCorte }
        }
        val (corte, limite) = when (val s = resumen.situacion) {
            is SituacionTarjeta.CapturaPendiente -> s.cortePredicho to s.limitePredicho
            else -> if (estadoEditable != null) {
                estadoEditable.fechaCorte to estadoEditable.fechaLimite
            } else {
                ultimoCorte to CalendarioTarjeta.limiteParaCorte(resumen.tarjeta, ultimoCorte)
            }
        }
        _captura.value = CapturaEstadoDeCuenta(
            tarjeta = resumen.tarjeta,
            fechaCorte = corte,
            fechaLimite = limite,
            fechaCorteOriginal = estadoEditable?.fechaCorte,
            pagoSinIntereses = estadoEditable?.pagoSinIntereses?.textoEditable().orEmpty(),
            pagoMinimo = estadoEditable?.pagoMinimo?.textoEditable().orEmpty(),
        )
    }

    /** Corregir un estado de cuenta ya capturado, aunque no sea el último (desde el historial). */
    fun abrirEdicion(tarjeta: Tarjeta, estado: EstadoDeCuenta) {
        _captura.value = CapturaEstadoDeCuenta(
            tarjeta = tarjeta,
            fechaCorte = estado.fechaCorte,
            fechaLimite = estado.fechaLimite,
            fechaCorteOriginal = estado.fechaCorte,
            pagoSinIntereses = estado.pagoSinIntereses.textoEditable(),
            pagoMinimo = estado.pagoMinimo.textoEditable(),
        )
    }

    fun cerrar() {
        _captura.value = null
    }

    fun pedirEliminar() = _captura.update {
        if (it?.fechaCorteOriginal == null || it.guardando) it else it.copy(confirmandoEliminar = true, errorAlGuardar = false)
    }

    fun cancelarEliminar() = _captura.update { it?.copy(confirmandoEliminar = false) }

    /** Borra un estado de cuenta capturado por error. Compras y pagos no cambian. */
    fun eliminar() {
        val actual = _captura.value ?: return
        val corte = actual.fechaCorteOriginal ?: return
        if (actual.guardando || !actual.confirmandoEliminar) return
        _captura.value = actual.copy(guardando = true, errorAlGuardar = false)
        viewModelScope.launch {
            try {
                repositorioTarjetas.eliminarEstadoDeCuenta(actual.tarjeta.id, corte)
                _captura.value = null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _captura.update { it?.copy(guardando = false, errorAlGuardar = true) }
            }
        }
    }

    fun editar(cambio: CapturaEstadoDeCuenta.() -> CapturaEstadoDeCuenta) =
        _captura.update { it?.cambio()?.copy(errores = emptySet(), errorAlGuardar = false) }

    fun guardar() {
        val actual = _captura.value ?: return
        if (actual.guardando) return
        _captura.value = actual.copy(guardando = true)
        viewModelScope.launch {
            try {
                val errores = servicio.capturarEstadoDeCuenta(
                    tarjeta = actual.tarjeta,
                    fechaCorte = actual.fechaCorte,
                    fechaLimite = actual.fechaLimite,
                    pagoSinInteresesTexto = actual.pagoSinIntereses,
                    pagoMinimoTexto = actual.pagoMinimo,
                    fechaCorteAnterior = actual.fechaCorteOriginal,
                )
                _captura.value = if (errores.isEmpty()) null else actual.copy(errores = errores)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _captura.update { it?.copy(guardando = false, errorAlGuardar = true) }
            }
        }
    }

    companion object {
        val Fabrica: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val contenedor = (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as FinanzasApp).contenedor
                EstadoDeCuentaViewModel(contenedor.repositorioTarjetas, contenedor.servicioTarjetas, ::hoy)
            }
        }
    }
}
