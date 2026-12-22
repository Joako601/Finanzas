package io.github.joako601.finanzas.ui.tarjetas

import io.github.joako601.finanzas.ui.guardar
import io.github.joako601.finanzas.ui.cerrar
import io.github.joako601.finanzas.ui.editar
import io.github.joako601.finanzas.ui.Formulario
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
    override val guardando: Boolean = false,
    /** Al editar un estado guardado: el diálogo muestra la confirmación de eliminarlo. */
    val confirmandoEliminar: Boolean = false,
) : Formulario<CapturaEstadoDeCuenta> {
    override fun marcar(guardando: Boolean, error: Boolean) = copy(guardando = guardando, errorAlGuardar = error)
}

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

    fun cerrar() = _captura.cerrar()

    fun pedirEliminar() = _captura.editar { it.copy(confirmandoEliminar = it.fechaCorteOriginal != null) }

    fun cancelarEliminar() = _captura.editar { it.copy(confirmandoEliminar = false) }

    /** Borra un estado de cuenta capturado por error. Compras y pagos no cambian. */
    fun eliminar() {
        val corte = _captura.value?.takeIf { it.confirmandoEliminar }?.fechaCorteOriginal ?: return
        guardar(_captura) {
            repositorioTarjetas.eliminarEstadoDeCuenta(it.tarjeta.id, corte)
            null
        }
    }

    fun editar(cambio: CapturaEstadoDeCuenta.() -> CapturaEstadoDeCuenta) =
        _captura.editar { it.cambio().copy(errores = emptySet()) }

    fun guardar() = guardar(_captura) { actual ->
        val errores = servicio.capturarEstadoDeCuenta(
            tarjeta = actual.tarjeta,
            fechaCorte = actual.fechaCorte,
            fechaLimite = actual.fechaLimite,
            pagoSinInteresesTexto = actual.pagoSinIntereses,
            pagoMinimoTexto = actual.pagoMinimo,
            fechaCorteAnterior = actual.fechaCorteOriginal,
        )
        if (errores.isEmpty()) null else actual.copy(errores = errores)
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
