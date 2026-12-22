package io.github.joako601.finanzas.ui.tarjetas

import io.github.joako601.finanzas.core.domain.libro.terminacionValida
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.Flow
import io.github.joako601.finanzas.core.domain.tarjetas.CalendarioBancario
import io.github.joako601.finanzas.core.domain.tarjetas.AjusteInhabil
import io.github.joako601.finanzas.core.domain.mercado.compararDeudaContraReferencia
import io.github.joako601.finanzas.core.domain.mercado.ComparacionDeuda
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.joako601.finanzas.FinanzasApp
import io.github.joako601.finanzas.core.domain.dinero.Dinero
import io.github.joako601.finanzas.core.domain.libro.CuentaId
import io.github.joako601.finanzas.core.domain.libro.RepositorioLibro
import io.github.joako601.finanzas.core.domain.tarjetas.AnalisisTarjeta
import io.github.joako601.finanzas.core.domain.tarjetas.AnalizadorTarjeta
import io.github.joako601.finanzas.core.domain.tarjetas.CalendarioTarjeta
import io.github.joako601.finanzas.core.domain.tarjetas.ErrorTarjeta
import io.github.joako601.finanzas.core.domain.tarjetas.RepositorioTarjetas
import io.github.joako601.finanzas.core.domain.tarjetas.ServicioTarjetas
import io.github.joako601.finanzas.core.domain.tarjetas.SituacionTarjeta
import io.github.joako601.finanzas.core.domain.tarjetas.Tarjeta
import io.github.joako601.finanzas.core.domain.tarjetas.deudaDe
import io.github.joako601.finanzas.core.domain.tarjetas.CompraAMeses
import io.github.joako601.finanzas.core.domain.tarjetas.comprasAMeses
import io.github.joako601.finanzas.core.domain.tarjetas.pagosATarjetas
import io.github.joako601.finanzas.ui.diasDesde
import io.github.joako601.finanzas.ui.hoy
import io.github.joako601.finanzas.ui.movimientos.textoEditable
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

/** Una tarjeta con lo que la pantalla necesita mostrar de ella. */
data class ResumenTarjeta(
    val tarjeta: Tarjeta,
    val deuda: Dinero,
    val disponible: Dinero,
    val situacion: SituacionTarjeta,
    val analisis: AnalisisTarjeta,
    /** Compras a meses con mensualidades por facturar (D-022). */
    val compras: List<CompraAMeses> = emptyList(),
    /** La fecha límite predicha cae en día inhábil (S14); solo con datos de Mercado. */
    val fechaInhabil: FechaInhabil? = null,
    /** Costo de la deuda contra CETES 28; solo con tasa de la tarjeta y CETES guardado. */
    val contraCetes: ComparacionDeuda? = null,
)

/** [ajustada] `null` = el usuario todavía no elige día hábil anterior o siguiente. */
data class FechaInhabil(val nominal: LocalDate, val ajustada: LocalDate?)

data class EstadoTarjetas(
    /** `true` hasta la primera lectura de la base: Inicio no dibuja la sección vacía antes de tiempo. */
    val cargando: Boolean = true,
    val tarjetas: List<ResumenTarjeta> = emptyList(),
)

/** Diálogo de alta de tarjeta. Los campos son texto tal cual se escribe. */
data class NuevaTarjeta(
    val nombre: String = "",
    val linea: String = "",
    val diaCorte: String = "",
    val diaLimite: String = "",
    val deuda: String = "",
    /** Últimos 4 dígitos, opcional. */
    val terminacion: String = "",
    val acabado: AcabadoTarjeta = AcabadoTarjeta.ONIX,
    val errores: Set<ErrorTarjeta> = emptySet(),
    val errorAlGuardar: Boolean = false,
    val guardando: Boolean = false,
)

/** Diálogo de edición de los parámetros de una tarjeta existente. */
data class EdicionTarjeta(
    val actual: Tarjeta,
    val nombre: String,
    val linea: String,
    val diaCorte: String,
    val diaLimite: String,
    val terminacion: String = actual.cuenta.terminacion.orEmpty(),
    val acabado: AcabadoTarjeta = AcabadoTarjeta.de(actual.cuenta.icono),
    val errores: Set<ErrorTarjeta> = emptySet(),
    val errorAlGuardar: Boolean = false,
    val guardando: Boolean = false,
    /** El diálogo muestra la confirmación de archivar en lugar de los campos. */
    val confirmandoArchivar: Boolean = false,
)

/**
 * Las tarjetas y su alta, edición y detalle. Pagar ([PagoTarjetaViewModel]) y capturar el
 * estado de cuenta ([EstadoDeCuentaViewModel]) van aparte; todos leen la misma base, así que
 * lo que uno guarda aparece solo en los demás.
 */
class TarjetasViewModel(
    private val libro: RepositorioLibro,
    repositorioTarjetas: RepositorioTarjetas,
    private val servicio: ServicioTarjetas,
    private val fechaDeHoy: () -> LocalDate,
    calendario: Flow<CalendarioBancario> = flowOf(CalendarioBancario.NINGUNO),
    cetes28: Flow<Double?> = flowOf(null),
    private val elegirAjusteGuardado: (CuentaId, AjusteInhabil) -> Unit = { _, _ -> },
) : ViewModel() {

    private val dias = diasDesde(fechaDeHoy)

    /** CETES 28 guardado de Mercado, para estimar compras a MSI en la captura. */
    val tasaCetes: StateFlow<Double?> = cetes28.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val estado: StateFlow<EstadoTarjetas> = combine(
        combine(libro.observarCuentas(), libro.observarSaldos(), libro.observarMovimientos(), ::Triple),
        combine(repositorioTarjetas.observarTarjetas(), repositorioTarjetas.observarEstadosDeCuenta(), dias, ::Triple),
        combine(calendario, cetes28, ::Pair),
    ) { (cuentas, saldos, movimientos), (tarjetas, estadosDeCuenta, hoy), (calendarioBancario, cetes) ->
        val porId = cuentas.associateBy { it.id }
        val pagos = pagosATarjetas(movimientos, porId)
        val compras = comprasAMeses(movimientos, porId, tarjetas).filter { it.activaAl(hoy) }

        EstadoTarjetas(
            cargando = false,
            tarjetas = tarjetas.filterNot { it.cuenta.archivada }.map { tarjeta ->
                val deuda = deudaDe(tarjeta, saldos)
                val analisis = AnalizadorTarjeta.analizar(
                    tarjeta = tarjeta,
                    deuda = deuda,
                    estados = estadosDeCuenta,
                    pagos = pagos,
                    hoy = hoy,
                    calendario = calendarioBancario,
                )
                ResumenTarjeta(
                    tarjeta = tarjeta,
                    deuda = deuda,
                    disponible = analisis.desglose.creditoDisponible,
                    situacion = analisis.situacion,
                    analisis = analisis,
                    compras = compras.filter { it.tarjeta.id == tarjeta.id },
                    fechaInhabil = fechaInhabil(tarjeta, analisis.situacion, calendarioBancario),
                    contraCetes = cetes?.let { c ->
                        tarjeta.tasaAnual?.let { compararDeudaContraReferencia(it, c, deuda) }
                    },
                )
            },
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), EstadoTarjetas())

    private val _nuevaTarjeta = MutableStateFlow<NuevaTarjeta?>(null)
    val nuevaTarjeta: StateFlow<NuevaTarjeta?> = _nuevaTarjeta.asStateFlow()

    private val _edicionTarjeta = MutableStateFlow<EdicionTarjeta?>(null)
    val edicionTarjeta: StateFlow<EdicionTarjeta?> = _edicionTarjeta.asStateFlow()

    private val _detalleTarjetaId = MutableStateFlow<CuentaId?>(null)
    val detalleTarjetaId: StateFlow<CuentaId?> = _detalleTarjetaId.asStateFlow()

    // ---- Detalle y Edición ----

    /** El usuario elige mover la fecha límite predicha al día hábil anterior o al siguiente (S14). */
    fun elegirAjusteInhabil(tarjeta: CuentaId, ajuste: AjusteInhabil) = elegirAjusteGuardado(tarjeta, ajuste)

    fun abrirDetalle(resumen: ResumenTarjeta) {
        _detalleTarjetaId.value = resumen.tarjeta.id
    }

    fun cerrarDetalle() {
        _detalleTarjetaId.value = null
    }

    fun abrirEdicionTarjeta(tarjeta: Tarjeta) {
        _edicionTarjeta.value = EdicionTarjeta(
            actual = tarjeta,
            nombre = tarjeta.cuenta.nombre,
            linea = tarjeta.lineaDeCredito.textoEditable(),
            diaCorte = tarjeta.diaDeCorte.toString(),
            diaLimite = tarjeta.diaLimite.toString(),
        )
    }

    fun cerrarEdicionTarjeta() {
        _edicionTarjeta.value = null
    }

    fun pedirArchivarTarjeta() = _edicionTarjeta.update {
        if (it == null || it.guardando) it else it.copy(confirmandoArchivar = true, errorAlGuardar = false)
    }

    fun cancelarArchivarTarjeta() = _edicionTarjeta.update { it?.copy(confirmandoArchivar = false) }

    /** Archiva la tarjeta en edición: sale de Inicio, del registro y de los avisos; su historial queda. */
    fun archivarTarjeta() {
        val actual = _edicionTarjeta.value ?: return
        if (actual.guardando || !actual.confirmandoArchivar) return
        _edicionTarjeta.value = actual.copy(guardando = true, errorAlGuardar = false)
        viewModelScope.launch {
            try {
                libro.cambiarArchivada(actual.actual.cuenta.id, archivada = true)
                _edicionTarjeta.value = null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _edicionTarjeta.update { it?.copy(guardando = false, errorAlGuardar = true) }
            }
        }
    }

    fun editarTarjetaExistente(cambio: EdicionTarjeta.() -> EdicionTarjeta) =
        _edicionTarjeta.update { it?.cambio()?.copy(errores = emptySet(), errorAlGuardar = false) }

    fun guardarEdicionTarjeta() {
        val actual = _edicionTarjeta.value ?: return
        if (actual.guardando) return
        val errores = servicio.validarEdicion(actual.nombre, actual.linea, actual.diaCorte, actual.diaLimite) +
            erroresTerminacion(actual.terminacion)
        if (errores.isNotEmpty()) {
            _edicionTarjeta.value = actual.copy(errores = errores)
            return
        }
        _edicionTarjeta.value = actual.copy(guardando = true)
        viewModelScope.launch {
            try {
                servicio.actualizarTarjeta(
                    actual = actual.actual,
                    nombre = actual.nombre,
                    lineaDeCredito = Dinero.parsear(actual.linea)!!,
                    diaDeCorte = actual.diaCorte.trim().toInt(),
                    diaLimite = actual.diaLimite.trim().toInt(),
                    acabado = actual.acabado.claveGuardada,
                    terminacion = actual.terminacion.ifBlank { null },
                )
                _edicionTarjeta.value = null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _edicionTarjeta.update { it?.copy(guardando = false, errorAlGuardar = true) }
            }
        }
    }

    // ---- Alta ----

    /** [nombre] y [terminacion] llegan puestos cuando se cambia de "Nueva cuenta" a Crédito. */
    fun abrirNuevaTarjeta(nombre: String = "", terminacion: String = "") {
        _nuevaTarjeta.value = NuevaTarjeta(nombre = nombre, terminacion = terminacion)
    }

    fun cerrarNuevaTarjeta() {
        _nuevaTarjeta.value = null
    }

    /** Cambia un campo; los errores se limpian para no regañar mientras se corrige. */
    fun editarNuevaTarjeta(cambio: NuevaTarjeta.() -> NuevaTarjeta) =
        _nuevaTarjeta.update { it?.cambio()?.copy(errores = emptySet(), errorAlGuardar = false) }

    fun guardarNuevaTarjeta() {
        val actual = _nuevaTarjeta.value ?: return
        if (actual.guardando) return
        val errores = servicio.validarAlta(actual.nombre, actual.linea, actual.diaCorte, actual.diaLimite, actual.deuda) +
            erroresTerminacion(actual.terminacion)
        if (errores.isNotEmpty()) {
            _nuevaTarjeta.value = actual.copy(errores = errores)
            return
        }
        _nuevaTarjeta.value = actual.copy(guardando = true)
        viewModelScope.launch {
            try {
                servicio.crearTarjeta(
                    nombre = actual.nombre,
                    lineaDeCredito = Dinero.parsear(actual.linea)!!,
                    diaDeCorte = actual.diaCorte.trim().toInt(),
                    diaLimite = actual.diaLimite.trim().toInt(),
                    deudaActual = if (actual.deuda.isBlank()) Dinero.CERO else Dinero.parsear(actual.deuda)!!,
                    hoy = fechaDeHoy(),
                    acabado = actual.acabado.claveGuardada,
                    terminacion = actual.terminacion.ifBlank { null },
                )
                _nuevaTarjeta.value = null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _nuevaTarjeta.update { it?.copy(guardando = false, errorAlGuardar = true) }
            }
        }
    }

    companion object {
        val Fabrica: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val contenedor = (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as FinanzasApp).contenedor
                TarjetasViewModel(
                    libro = contenedor.repositorioLibro,
                    repositorioTarjetas = contenedor.repositorioTarjetas,
                    servicio = contenedor.servicioTarjetas,
                    fechaDeHoy = ::hoy,
                    calendario = contenedor.calendarioBancario,
                    cetes28 = contenedor.datosPublicos.map { it.cetes28 },
                    elegirAjusteGuardado = contenedor.ajustesInhabiles::elegir,
                )
            }
        }
    }
}

private fun fechaInhabil(tarjeta: Tarjeta, situacion: SituacionTarjeta, calendario: CalendarioBancario): FechaInhabil? {
    if (calendario === CalendarioBancario.NINGUNO || situacion !is SituacionTarjeta.CapturaPendiente) return null
    val nominal = CalendarioTarjeta.limiteParaCorte(tarjeta, situacion.cortePredicho)
    if (!calendario.esInhabil(nominal)) return null
    return FechaInhabil(nominal, situacion.limitePredicho.takeUnless { calendario.requiereEleccion(tarjeta, situacion.cortePredicho) })
}

/** Vacío es válido: la terminación es opcional. */
private fun erroresTerminacion(texto: String): Set<ErrorTarjeta> =
    if (texto.isBlank() || terminacionValida(texto)) emptySet() else setOf(ErrorTarjeta.TERMINACION_INVALIDA)
