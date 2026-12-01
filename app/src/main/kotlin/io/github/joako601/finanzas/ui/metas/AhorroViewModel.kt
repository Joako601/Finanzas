package io.github.joako601.finanzas.ui.metas

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.joako601.finanzas.FinanzasApp
import io.github.joako601.finanzas.core.domain.dinero.Dinero
import io.github.joako601.finanzas.core.domain.disponible.LineaDeTiempo
import io.github.joako601.finanzas.core.domain.libro.RepositorioLibro
import io.github.joako601.finanzas.core.domain.metas.AnalisisMetaAhorro
import io.github.joako601.finanzas.core.domain.metas.AnalizadorMetas
import io.github.joako601.finanzas.core.domain.metas.AporteMeta
import io.github.joako601.finanzas.core.domain.metas.ErrorMeta
import io.github.joako601.finanzas.core.domain.metas.ErrorMovimientoMeta
import io.github.joako601.finanzas.core.domain.metas.MetaAhorro
import io.github.joako601.finanzas.core.domain.metas.MetaAhorroId
import io.github.joako601.finanzas.core.domain.metas.RepositorioMetas
import io.github.joako601.finanzas.core.domain.metas.ResumenMetasAhorro
import io.github.joako601.finanzas.core.domain.metas.ServicioMetas
import io.github.joako601.finanzas.core.domain.recurrentes.RepositorioRecurrentes
import io.github.joako601.finanzas.core.domain.tarjetas.CalendarioBancario
import io.github.joako601.finanzas.core.domain.tarjetas.RepositorioTarjetas
import io.github.joako601.finanzas.core.domain.tarjetas.comprasAMeses
import io.github.joako601.finanzas.core.domain.tarjetas.pagosATarjetas
import io.github.joako601.finanzas.ui.componentes.limpiarMonto
import io.github.joako601.finanzas.ui.diasDesde
import io.github.joako601.finanzas.ui.hoy
import io.github.joako601.finanzas.ui.movimientos.textoEditable
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

/** Lo que muestra la sub-pestaña Ahorro. */
data class EstadoAhorro(
    val cargando: Boolean = true,
    val resumen: ResumenMetasAhorro? = null,
)

/** Diálogo abierto para crear o editar una meta / apartado de ahorro. */
data class EditorMeta(
    val nombre: String = "",
    val objetivoTexto: String = "",
    val apartadoInicialTexto: String = "",
    val tieneFechaLimite: Boolean = false,
    val fechaLimite: LocalDate,
    val reservarDeDisponible: Boolean = true,
    val editando: MetaAhorro? = null,
    val errores: Set<ErrorMeta> = emptySet(),
    val errorAlGuardar: Boolean = false,
    val guardando: Boolean = false,
)

enum class TipoMovimientoMeta { APORTAR, RETIRAR }

/** Diálogo rápido para aportar o retirar/usar dinero de un apartado de ahorro. */
data class MovimientoMetaDialogo(
    val analisis: AnalisisMetaAhorro,
    val tipo: TipoMovimientoMeta,
    val montoTexto: String = "",
    val archivarAlVaciar: Boolean = true,
    /** Retiro: al guardarlo, abrir la captura de un gasto con ese monto ("Retirar y registrar gasto"). */
    val registrarComoGasto: Boolean = false,
    val error: ErrorMovimientoMeta? = null,
    val errorAlGuardar: Boolean = false,
    val guardando: Boolean = false,
)

/** Un retiro que el usuario quiere registrar también como gasto: monto y nota sugerida. */
data class GastoDesdeRetiro(val monto: Dinero, val nota: String)

/** Diálogo de confirmación para eliminar una meta de ahorro. */
data class EliminacionMeta(
    val meta: MetaAhorro,
    val eliminando: Boolean = false,
    val errorAlEliminar: Boolean = false,
)

/** Estado de una acción directa dentro de la hoja de detalle de una meta (archivar / reactivar). */
data class AccionDetalleMeta(
    val procesando: Boolean = false,
    val error: Boolean = false,
)

/**
 * Sub-pestaña Ahorro de Metas: apartados con aportes y retiros. Calcula la línea de tiempo
 * (en `Dispatchers.Default`) para saber cuánto disponible real queda al reservar.
 */
class AhorroViewModel(
    libro: RepositorioLibro,
    tarjetas: RepositorioTarjetas,
    recurrentes: RepositorioRecurrentes,
    repositorioMetas: RepositorioMetas,
    private val servicio: ServicioMetas,
    calendario: Flow<CalendarioBancario> = flowOf(CalendarioBancario.NINGUNO),
    private val fechaDeHoy: () -> LocalDate,
) : ViewModel() {

    val estado: StateFlow<EstadoAhorro> = combine(
        combine(libro.observarCuentas(), libro.observarSaldos(), libro.observarMovimientos(), ::Triple),
        combine(tarjetas.observarTarjetas(), tarjetas.observarEstadosDeCuenta(), recurrentes.observarRecurrentes(), ::Triple),
        combine(repositorioMetas.observarMetas(), diasDesde(fechaDeHoy), ::Pair),
        calendario,
    ) { (cuentas, saldos, movimientos), (listaTarjetas, estados, listaRecurrentes), (metas, hoy), calendarioBancario ->
        val porId = cuentas.associateBy { it.id }
        val linea = LineaDeTiempo.calcular(
            cuentas = cuentas,
            saldos = saldos,
            tarjetas = listaTarjetas,
            estados = estados,
            pagos = pagosATarjetas(movimientos, porId),
            recurrentes = listaRecurrentes,
            hoy = hoy,
            compras = comprasAMeses(movimientos, porId, listaTarjetas),
            calendario = calendarioBancario,
        )
        EstadoAhorro(
            cargando = false,
            resumen = AnalizadorMetas.analizar(
                metas = metas,
                cuentas = cuentas,
                saldos = saldos,
                hoy = hoy,
                disponibleReal = linea.disponible,
            ),
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), EstadoAhorro())

    // ---- Flujos de Ahorro ----

    private val _editorMeta = MutableStateFlow<EditorMeta?>(null)
    val editorMeta: StateFlow<EditorMeta?> = _editorMeta.asStateFlow()

    private val _movimientoMeta = MutableStateFlow<MovimientoMetaDialogo?>(null)
    val movimientoMeta: StateFlow<MovimientoMetaDialogo?> = _movimientoMeta.asStateFlow()

    private val _detalleMetaId = MutableStateFlow<MetaAhorroId?>(null)
    val detalleMetaId: StateFlow<MetaAhorroId?> = _detalleMetaId.asStateFlow()

    /** Historial de la meta abierta en el detalle; vacío si no hay ninguna. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val aportesDetalle: StateFlow<List<AporteMeta>> = _detalleMetaId
        .flatMapLatest { id -> id?.let(repositorioMetas::observarAportes) ?: flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Retiro guardado que debe abrirse como gasto en Inicio; se consume al atenderlo. */
    private val _gastoDesdeRetiro = MutableStateFlow<GastoDesdeRetiro?>(null)
    val gastoDesdeRetiro: StateFlow<GastoDesdeRetiro?> = _gastoDesdeRetiro.asStateFlow()

    fun consumirGastoDesdeRetiro() {
        _gastoDesdeRetiro.value = null
    }

    fun cambiarRegistrarComoGasto(valor: Boolean) = _movimientoMeta.update { it?.copy(registrarComoGasto = valor) }

    private val _accionDetalleMeta = MutableStateFlow(AccionDetalleMeta())
    val accionDetalleMeta: StateFlow<AccionDetalleMeta> = _accionDetalleMeta.asStateFlow()

    private val _metaPorEliminar = MutableStateFlow<EliminacionMeta?>(null)
    val metaPorEliminar: StateFlow<EliminacionMeta?> = _metaPorEliminar.asStateFlow()

    // ---- Acciones de Apartados / Metas de ahorro ----

    private fun analisisMetaActual(id: MetaAhorroId?): AnalisisMetaAhorro? {
        if (id == null) return null
        val resumen = estado.value.resumen ?: return null
        return (resumen.metasActivas + resumen.metasArchivadas).firstOrNull { it.meta.id == id }
    }

    fun abrirNuevaMeta(
        nombreInicial: String = "",
        objetivoInicial: Dinero? = null,
        mesesSugeridos: Int? = null,
    ) {
        if (_editorMeta.value?.guardando == true) return
        val hoy = fechaDeHoy()
        val fechaPorDefecto = hoy.plus(mesesSugeridos ?: 6, DateTimeUnit.MONTH)
        _editorMeta.value = EditorMeta(
            nombre = nombreInicial.take(MetaAhorro.LARGO_MAXIMO_NOMBRE),
            objetivoTexto = objetivoInicial?.textoEditable().orEmpty(),
            tieneFechaLimite = mesesSugeridos != null,
            fechaLimite = fechaPorDefecto,
            reservarDeDisponible = true,
        )
    }

    fun abrirEditarMeta(meta: MetaAhorro) {
        if (_editorMeta.value?.guardando == true) return
        val hoy = fechaDeHoy()
        val vigente = analisisMetaActual(meta.id)?.meta ?: meta
        _detalleMetaId.value = null
        _accionDetalleMeta.value = AccionDetalleMeta()
        _editorMeta.value = EditorMeta(
            nombre = vigente.nombre,
            objetivoTexto = vigente.objetivo.textoEditable(),
            apartadoInicialTexto = vigente.apartado.textoEditable(),
            tieneFechaLimite = vigente.fechaLimite != null,
            fechaLimite = vigente.fechaLimite ?: hoy.plus(6, DateTimeUnit.MONTH),
            reservarDeDisponible = vigente.reservarDeDisponible,
            editando = vigente,
        )
    }

    fun cerrarEditorMeta() {
        if (_editorMeta.value?.guardando == true) return
        _editorMeta.value = null
    }

    fun editarMeta(cambio: EditorMeta.() -> EditorMeta) {
        _editorMeta.update { actual ->
            if (actual == null || actual.guardando) {
                actual
            } else {
                val nueva = actual.cambio()
                nueva.copy(
                    nombre = nueva.nombre.take(MetaAhorro.LARGO_MAXIMO_NOMBRE),
                    objetivoTexto = limpiarMonto(nueva.objetivoTexto),
                    apartadoInicialTexto = limpiarMonto(nueva.apartadoInicialTexto),
                    errores = emptySet(),
                    errorAlGuardar = false,
                )
            }
        }
    }

    fun guardarMeta() {
        val actual = _editorMeta.value ?: return
        if (actual.guardando) return
        val editando = actual.editando
        val errores = servicio.validarMeta(
            nombre = actual.nombre,
            objetivoTexto = actual.objetivoTexto,
            apartadoTexto = if (editando == null) actual.apartadoInicialTexto else "",
        )
        if (errores.isNotEmpty()) {
            _editorMeta.value = actual.copy(errores = errores)
            return
        }
        val objetivo = Dinero.parsear(actual.objetivoTexto)!!
        val fecha = if (actual.tieneFechaLimite) actual.fechaLimite else null
        val idEditado = editando?.id
        _editorMeta.value = actual.copy(guardando = true, errorAlGuardar = false)
        viewModelScope.launch {
            try {
                if (editando == null) {
                    val inicial = if (actual.apartadoInicialTexto.isBlank()) {
                        Dinero.CERO
                    } else {
                        Dinero.parsear(actual.apartadoInicialTexto)!!
                    }
                    servicio.crearMeta(
                        nombre = actual.nombre,
                        objetivo = objetivo,
                        apartadoInicial = inicial,
                        fechaLimite = fecha,
                        reservarDeDisponible = actual.reservarDeDisponible,
                        hoy = fechaDeHoy(),
                    )
                } else {
                    // Leer el registro vivo desde estado para nunca sobrescribir apartado/archivada con datos viejos.
                    val base = analisisMetaActual(idEditado)?.meta ?: editando
                    servicio.actualizarMeta(
                        base.copy(
                            nombre = actual.nombre,
                            objetivo = objetivo,
                            fechaLimite = fecha,
                            reservarDeDisponible = actual.reservarDeDisponible,
                        ),
                    )
                }
                _editorMeta.update { vigente ->
                    if (vigente?.guardando == true && vigente.editando?.id == idEditado) null else vigente
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _editorMeta.update { vigente ->
                    if (vigente?.guardando == true && vigente.editando?.id == idEditado) {
                        vigente.copy(guardando = false, errorAlGuardar = true)
                    } else {
                        vigente
                    }
                }
            }
        }
    }

    fun abrirMovimientoMeta(analisis: AnalisisMetaAhorro, tipo: TipoMovimientoMeta) {
        if (_movimientoMeta.value?.guardando == true) return
        val vigente = analisisMetaActual(analisis.meta.id) ?: analisis
        if (tipo == TipoMovimientoMeta.RETIRAR && !vigente.meta.apartado.esPositivo) return
        _detalleMetaId.value = null
        _accionDetalleMeta.value = AccionDetalleMeta()
        _movimientoMeta.value = MovimientoMetaDialogo(
            analisis = vigente,
            tipo = tipo,
            montoTexto = "",
            archivarAlVaciar = !vigente.meta.archivada,
        )
    }

    fun cerrarMovimientoMeta() {
        if (_movimientoMeta.value?.guardando == true) return
        _movimientoMeta.value = null
    }

    fun cambiarMontoMovimientoMeta(texto: String) {
        _movimientoMeta.update { actual ->
            if (actual == null || actual.guardando) {
                actual
            } else {
                actual.copy(montoTexto = limpiarMonto(texto), error = null, errorAlGuardar = false)
            }
        }
    }

    /** Suma [delta] al monto escrito en el diálogo (hace honor a los chips `+$100 / +$500 / +$1,000`). */
    fun sumarMontoMovimientoMeta(delta: Dinero) {
        _movimientoMeta.update { actual ->
            if (actual == null || actual.guardando) {
                actual
            } else {
                val base = Dinero.parsear(actual.montoTexto) ?: Dinero.CERO
                val nuevo = try {
                    base + delta
                } catch (_: ArithmeticException) {
                    base
                }
                actual.copy(montoTexto = nuevo.textoEditable(), error = null, errorAlGuardar = false)
            }
        }
    }

    fun cambiarArchivarAlVaciar(archivar: Boolean) {
        _movimientoMeta.update { actual ->
            if (actual == null || actual.guardando) actual else actual.copy(archivarAlVaciar = archivar)
        }
    }

    fun confirmarMovimientoMeta() {
        val actual = _movimientoMeta.value ?: return
        if (actual.guardando) return
        val metaId = actual.analisis.meta.id
        // Resolver siempre el estado vivo de la meta para validar contra el apartado real actual.
        val vigente = analisisMetaActual(metaId) ?: actual.analisis
        val maximo = if (actual.tipo == TipoMovimientoMeta.RETIRAR) vigente.meta.apartado else null
        val apartadoParaAporte = if (actual.tipo == TipoMovimientoMeta.APORTAR) vigente.meta.apartado else null
        val error = servicio.validarMovimientoMeta(
            montoTexto = actual.montoTexto,
            maximoPermitido = maximo,
            apartadoActualParaAporte = apartadoParaAporte,
        )
        if (error != null) {
            _movimientoMeta.value = actual.copy(analisis = vigente, error = error)
            return
        }
        val monto = Dinero.parsear(actual.montoTexto)!!
        _movimientoMeta.value = actual.copy(analisis = vigente, guardando = true, error = null, errorAlGuardar = false)
        viewModelScope.launch {
            try {
                when (actual.tipo) {
                    TipoMovimientoMeta.APORTAR -> servicio.aportarAMeta(vigente.meta, monto, fechaDeHoy())
                    TipoMovimientoMeta.RETIRAR -> servicio.retirarDeMeta(
                        meta = vigente.meta,
                        monto = monto,
                        fecha = fechaDeHoy(),
                        archivarSiQuedaEnCero = !vigente.meta.archivada && actual.archivarAlVaciar,
                    )
                }
                if (actual.tipo == TipoMovimientoMeta.RETIRAR && actual.registrarComoGasto) {
                    _gastoDesdeRetiro.value = GastoDesdeRetiro(monto, vigente.meta.nombre)
                }
                _movimientoMeta.update { dialog ->
                    if (dialog?.guardando == true && dialog.analisis.meta.id == metaId) null else dialog
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _movimientoMeta.update { dialog ->
                    if (dialog?.guardando == true && dialog.analisis.meta.id == metaId) {
                        dialog.copy(guardando = false, errorAlGuardar = true)
                    } else {
                        dialog
                    }
                }
            }
        }
    }

    fun abrirDetalleMeta(id: MetaAhorroId) {
        _accionDetalleMeta.value = AccionDetalleMeta()
        _detalleMetaId.value = id
    }

    fun cerrarDetalleMeta() {
        if (_accionDetalleMeta.value.procesando) return
        _detalleMetaId.value = null
        _accionDetalleMeta.value = AccionDetalleMeta()
    }

    fun alternarArchivarMeta(meta: MetaAhorro) {
        if (_accionDetalleMeta.value.procesando) return
        val id = meta.id ?: return
        val vigente = analisisMetaActual(id)?.meta ?: meta
        _accionDetalleMeta.value = AccionDetalleMeta(procesando = true, error = false)
        viewModelScope.launch {
            try {
                servicio.actualizarMeta(vigente.copy(archivada = !vigente.archivada))
                _accionDetalleMeta.value = AccionDetalleMeta()
                _detalleMetaId.update { actual -> if (actual == id) null else actual }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _accionDetalleMeta.value = AccionDetalleMeta(procesando = false, error = true)
            }
        }
    }

    fun pedirEliminarMeta(meta: MetaAhorro) {
        if (_metaPorEliminar.value?.eliminando == true || _accionDetalleMeta.value.procesando) return
        _metaPorEliminar.value = EliminacionMeta(meta)
    }

    fun cancelarEliminarMeta() {
        if (_metaPorEliminar.value?.eliminando == true) return
        _metaPorEliminar.value = null
    }

    fun confirmarEliminarMeta() {
        val actual = _metaPorEliminar.value ?: return
        val id = actual.meta.id ?: return
        if (actual.eliminando) return
        _metaPorEliminar.value = actual.copy(eliminando = true, errorAlEliminar = false)
        viewModelScope.launch {
            try {
                servicio.eliminarMeta(id)
                _metaPorEliminar.update { dialog ->
                    if (dialog?.eliminando == true && dialog.meta.id == id) null else dialog
                }
                _detalleMetaId.update { abierto -> if (abierto == id) null else abierto }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _metaPorEliminar.update { dialog ->
                    if (dialog?.eliminando == true && dialog.meta.id == id) {
                        dialog.copy(eliminando = false, errorAlEliminar = true)
                    } else {
                        dialog
                    }
                }
            }
        }
    }

    companion object {
        val Fabrica: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val contenedor = (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as FinanzasApp).contenedor
                AhorroViewModel(
                    libro = contenedor.repositorioLibro,
                    tarjetas = contenedor.repositorioTarjetas,
                    recurrentes = contenedor.repositorioRecurrentes,
                    repositorioMetas = contenedor.repositorioMetas,
                    servicio = contenedor.servicioMetas,
                    calendario = contenedor.calendarioBancario,
                    fechaDeHoy = ::hoy,
                )
            }
        }
    }
}
