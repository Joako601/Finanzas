package io.github.joako601.finanzas.ui.tarjetas

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.joako601.finanzas.FinanzasApp
import io.github.joako601.finanzas.core.domain.dinero.Dinero
import io.github.joako601.finanzas.core.domain.libro.ClaseMovimiento
import io.github.joako601.finanzas.core.domain.libro.Cuenta
import io.github.joako601.finanzas.core.domain.libro.CuentaId
import io.github.joako601.finanzas.core.domain.libro.ErrorRegistro
import io.github.joako601.finanzas.core.domain.libro.MovimientoId
import io.github.joako601.finanzas.core.domain.libro.MovimientoResumido
import io.github.joako601.finanzas.core.domain.libro.RepositorioLibro
import io.github.joako601.finanzas.core.domain.libro.ResultadoRegistro
import io.github.joako601.finanzas.core.domain.libro.ServicioLibro
import io.github.joako601.finanzas.core.domain.libro.TipoCuenta
import io.github.joako601.finanzas.core.domain.tarjetas.AnalisisTarjeta
import io.github.joako601.finanzas.core.domain.tarjetas.AnalizadorTarjeta
import io.github.joako601.finanzas.core.domain.tarjetas.RepositorioTarjetas
import io.github.joako601.finanzas.core.domain.tarjetas.Tarjeta
import io.github.joako601.finanzas.ui.hoy
import io.github.joako601.finanzas.ui.movimientos.textoEditable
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

/** Cuentas desde las que se puede pagar una tarjeta (efectivo y débito). */
data class CuentasParaPagar(
    val cuentas: List<Cuenta> = emptyList(),
    /** Saldo de cada cuenta de efectivo o débito, archivadas incluidas (para corregir pagos viejos). */
    val saldos: Map<CuentaId, Dinero> = emptyMap(),
)

/** Diálogo de pago de tarjeta con análisis y simulación de intereses en vivo. */
data class PagoTarjeta(
    val tarjeta: Tarjeta,
    val montoTexto: String,
    val desdeId: CuentaId?,
    val fecha: LocalDate,
    val analisis: AnalisisTarjeta? = null,
    val tasaAnualPorcentaje: Int = AnalizadorTarjeta.TASA_ANUAL_REFERENCIA_MEXICO,
    val errores: Set<ErrorRegistro> = emptySet(),
    val errorAlGuardar: Boolean = false,
    val guardando: Boolean = false,
    /** Pago ya guardado que se está corrigiendo; `null` si es un pago nuevo. */
    val editando: MovimientoId? = null,
    /** Nota del pago original, para no perderla al corregirlo. */
    val nota: String = "",
    /** Cuenta origen del pago que se corrige, si ya fue archivada: sigue siendo elegible. */
    val origenArchivado: Cuenta? = null,
    /** Lo que alcanza en la cuenta de origen; solo viene con [ErrorRegistro.SIN_FONDOS]. */
    val disponible: Dinero? = null,
)

/** Pagar una tarjeta o corregir un pago, desde Inicio o Análisis. */
class PagoTarjetaViewModel(
    libro: RepositorioLibro,
    private val repositorioTarjetas: RepositorioTarjetas,
    private val servicio: ServicioLibro,
    private val fechaDeHoy: () -> LocalDate,
) : ViewModel() {

    val cuentasParaPagar: StateFlow<CuentasParaPagar> = combine(libro.observarCuentas(), libro.observarSaldos()) { cuentas, saldos ->
        val deDinero = cuentas.filter { it.tipo == TipoCuenta.ACTIVO }
        CuentasParaPagar(deDinero.filterNot { it.archivada }, deDinero.associate { it.id to (saldos[it.id] ?: Dinero.CERO) })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CuentasParaPagar())

    private val _pago = MutableStateFlow<PagoTarjeta?>(null)
    val pago: StateFlow<PagoTarjeta?> = _pago.asStateFlow()

    /**
     * Abre el pago. Sugiere [montoSugerido] si se indica (por ejemplo, desde la línea de
     * tiempo: un estado vencido o el estimado sin estado de cuenta); si no, lo que falta
     * para no generar intereses del estado vigente o vencido, o la deuda total si está en ciclo.
     */
    fun abrir(resumen: ResumenTarjeta, montoSugerido: Dinero? = null) {
        val exigibleCiclo = resumen.analisis.progresoCiclo?.restanteSinIntereses
        val sugerido = montoSugerido
            ?: exigibleCiclo?.takeIf { it.esPositivo }
            ?: resumen.analisis.desglose.deudaTotal.takeIf { it.esPositivo }
        val tasa = resumen.tarjeta.tasaAnual ?: AnalizadorTarjeta.TASA_ANUAL_REFERENCIA_MEXICO

        // Preseleccionar la primera cuenta cuyo saldo cubra el pago, o la primera cuenta disponible.
        val (cuentas, saldos) = cuentasParaPagar.value
        val cuentaPreferida = if (sugerido != null) {
            cuentas.firstOrNull { (saldos[it.id] ?: Dinero.CERO) >= sugerido } ?: cuentas.firstOrNull()
        } else {
            cuentas.firstOrNull()
        }

        _pago.value = PagoTarjeta(
            tarjeta = resumen.tarjeta,
            montoTexto = sugerido?.textoEditable().orEmpty(),
            desdeId = cuentaPreferida?.id,
            fecha = fechaDeHoy(),
            analisis = resumen.analisis,
            tasaAnualPorcentaje = tasa,
        )
    }

    /**
     * Abre un pago a [tarjeta] ya registrado para corregir monto, cuenta o fecha. Sin el análisis
     * de la tarjeta: la deuda actual ya descuenta este pago y sus sugerencias confundirían.
     */
    fun abrirEdicion(resumen: MovimientoResumido, tarjeta: Tarjeta) {
        val id = resumen.movimiento.id ?: return
        if (resumen.clase != ClaseMovimiento.PAGO_TARJETA) return
        _pago.value = PagoTarjeta(
            tarjeta = tarjeta,
            montoTexto = resumen.monto.textoEditable(),
            desdeId = resumen.cuenta?.id,
            fecha = resumen.movimiento.fecha,
            editando = id,
            nota = resumen.movimiento.descripcion,
            origenArchivado = resumen.cuenta?.takeIf { it.archivada },
        )
    }

    fun cerrar() {
        _pago.value = null
    }

    /** Selecciona explícitamente una cuenta recién creada desde "+ Agregar cuenta" mientras el diálogo de pago está abierto. */
    fun seleccionarCuenta(id: CuentaId) = editar { copy(desdeId = id) }

    fun editar(cambio: PagoTarjeta.() -> PagoTarjeta) {
        val antes = _pago.value ?: return
        val despues = antes.cambio().copy(errores = emptySet(), disponible = null, errorAlGuardar = false)
        _pago.value = despues
        // La tasa elegida queda guardada en la tarjeta (v7) para la próxima simulación.
        if (despues.tasaAnualPorcentaje != antes.tasaAnualPorcentaje) {
            viewModelScope.launch {
                try {
                    repositorioTarjetas.guardarTasaAnual(despues.tarjeta.id, despues.tasaAnualPorcentaje)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    // Sin dinero de por medio: la simulación sigue con la tasa elegida; solo no se recuerda.
                }
            }
        }
    }

    fun guardar() {
        val actual = _pago.value ?: return
        if (actual.guardando) return
        val desde = (cuentasParaPagar.value.cuentas + listOfNotNull(actual.origenArchivado)).firstOrNull { it.id == actual.desdeId }
        _pago.value = actual.copy(guardando = true, errorAlGuardar = false)
        viewModelScope.launch {
            try {
                val resultado = servicio.guardarPagoDeTarjeta(
                    actual.montoTexto, desde, actual.tarjeta.cuenta, actual.fecha, actual.nota, actual.editando,
                )
                _pago.update {
                    if (resultado is ResultadoRegistro.Invalido) {
                        it?.copy(errores = resultado.errores, disponible = resultado.disponible, guardando = false)
                    } else {
                        null
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _pago.update { it?.copy(guardando = false, errorAlGuardar = true) }
            }
        }
    }

    companion object {
        val Fabrica: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val contenedor = (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as FinanzasApp).contenedor
                PagoTarjetaViewModel(contenedor.repositorioLibro, contenedor.repositorioTarjetas, contenedor.servicioLibro, ::hoy)
            }
        }
    }
}
