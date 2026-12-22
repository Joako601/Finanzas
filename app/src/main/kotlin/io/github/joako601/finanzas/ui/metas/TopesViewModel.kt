package io.github.joako601.finanzas.ui.metas

import io.github.joako601.finanzas.ui.guardar
import io.github.joako601.finanzas.ui.cerrar
import io.github.joako601.finanzas.ui.editar
import io.github.joako601.finanzas.ui.Formulario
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
import io.github.joako601.finanzas.core.domain.libro.TipoCuenta
import io.github.joako601.finanzas.core.domain.metas.AnalisisTope
import io.github.joako601.finanzas.core.domain.metas.AnalizadorTopes
import io.github.joako601.finanzas.core.domain.metas.ErrorTope
import io.github.joako601.finanzas.core.domain.metas.RepositorioMetas
import io.github.joako601.finanzas.core.domain.metas.ResumenTopesMes
import io.github.joako601.finanzas.core.domain.metas.ServicioMetas
import io.github.joako601.finanzas.core.domain.metas.SugerenciaTope
import io.github.joako601.finanzas.ui.componentes.limpiarMonto
import io.github.joako601.finanzas.ui.diasDesde
import io.github.joako601.finanzas.ui.hoy
import io.github.joako601.finanzas.ui.movimientos.textoEditable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.datetime.LocalDate

/** Lo que muestra la sub-pestaña Topes. */
data class EstadoTopes(
    val cargando: Boolean = true,
    val resumen: ResumenTopesMes? = null,
    /** Categorías activas de gasto que aún no tienen un tope configurado, ordenadas por gasto reciente. */
    val categoriasSinTope: List<Cuenta> = emptyList(),
    /** Sugerencias de límite basadas en el historial real de gasto por categoría. */
    val sugerenciasPorCategoria: Map<CuentaId, SugerenciaTope> = emptyMap(),
)

/** Diálogo abierto para crear o editar un tope mensual de categoría. */
data class EditorTope(
    val categoriaId: CuentaId?,
    val montoTexto: String = "",
    /** Categoría fija al editar un tope existente (bloquea el cambio de categoría incluso si fue archivada). */
    val categoriaEditada: Cuenta? = null,
    /** `true` en cuanto el usuario edita el monto manualmente; si es `false`, cambiar categoría actualiza la sugerencia. */
    val montoEditadoManualmente: Boolean = false,
    val errores: Set<ErrorTope> = emptySet(),
    val errorAlGuardar: Boolean = false,
    override val guardando: Boolean = false,
) : Formulario<EditorTope> {
    override fun marcar(guardando: Boolean, error: Boolean) = copy(guardando = guardando, errorAlGuardar = error)

    val editando: Boolean get() = categoriaEditada != null
}

/** Diálogo de confirmación para eliminar un tope mensual con estado de envío y error. */
data class EliminacionTope(
    val analisis: AnalisisTope,
    val eliminando: Boolean = false,
    val errorAlEliminar: Boolean = false,
) : Formulario<EliminacionTope> {
    override val guardando: Boolean get() = eliminando

    override fun marcar(guardando: Boolean, error: Boolean) = copy(eliminando = guardando, errorAlEliminar = error)
}

/**
 * Sub-pestaña Topes de Metas: un límite mensual por categoría, con sugerencias sacadas del
 * historial. No calcula la línea de tiempo del disponible: eso solo lo necesita Ahorro.
 */
class TopesViewModel(
    libro: RepositorioLibro,
    repositorioMetas: RepositorioMetas,
    private val servicio: ServicioMetas,
    fechaDeHoy: () -> LocalDate,
) : ViewModel() {

    val estado: StateFlow<EstadoTopes> = combine(
        libro.observarCuentas(),
        libro.observarMovimientos(),
        repositorioMetas.observarTopes(),
        diasDesde(fechaDeHoy),
    ) { cuentas, movimientos, topes, hoy ->
        val sugerencias = AnalizadorTopes.sugerenciasPorCategoria(cuentas = cuentas, movimientos = movimientos, hoy = hoy)
        val idsConTope = topes.mapTo(HashSet()) { it.categoriaId }
        EstadoTopes(
            cargando = false,
            resumen = AnalizadorTopes.analizar(topes = topes, cuentas = cuentas, movimientos = movimientos, hoy = hoy),
            categoriasSinTope = cuentas
                .filter { it.tipo == TipoCuenta.GASTO && !it.archivada && it.id !in idsConTope }
                .sortedWith(
                    compareByDescending<Cuenta> { sugerencias[it.id]?.promedioMensual?.centavos ?: 0L }
                        .thenBy { it.nombre },
                ),
            sugerenciasPorCategoria = sugerencias,
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), EstadoTopes())

    // ---- Flujos de Topes ----

    private val _editorTope = MutableStateFlow<EditorTope?>(null)
    val editorTope: StateFlow<EditorTope?> = _editorTope.asStateFlow()

    private val _detalleTopeId = MutableStateFlow<CuentaId?>(null)
    val detalleTopeId: StateFlow<CuentaId?> = _detalleTopeId.asStateFlow()

    private val _topePorEliminar = MutableStateFlow<EliminacionTope?>(null)
    val topePorEliminar: StateFlow<EliminacionTope?> = _topePorEliminar.asStateFlow()

    // ---- Acciones de Topes mensuales ----

    fun abrirNuevoTope(categoriaPreseleccionada: CuentaId? = null) {
        val actualEstado = estado.value
        if (actualEstado.categoriasSinTope.isEmpty()) return
        val elegida = categoriaPreseleccionada
            ?.takeIf { id -> actualEstado.categoriasSinTope.any { it.id == id } }
            ?: actualEstado.categoriasSinTope.first().id
        val sugerido = actualEstado.sugerenciasPorCategoria[elegida]?.montoSugeridoRedondeado
        _editorTope.value = EditorTope(
            categoriaId = elegida,
            montoTexto = sugerido?.textoEditable().orEmpty(),
            categoriaEditada = null,
            montoEditadoManualmente = false,
        )
    }

    /**
     * Desde Análisis: abre el detalle del tope de la categoría o, si aún no tiene, el editor de uno
     * nuevo con ella elegida. Espera a que Metas cargue, porque se llama justo al cambiar de pestaña.
     */
    suspend fun abrirTopeDeCategoria(id: CuentaId) {
        val listo = estado.first { !it.cargando }
        when {
            listo.resumen?.topes?.any { it.categoria.id == id } == true -> abrirDetalleTope(id)
            listo.categoriasSinTope.any { it.id == id } -> abrirNuevoTope(id)
        }
    }

    fun abrirEditarTope(analisis: AnalisisTope) {
        _detalleTopeId.value = null
        _editorTope.value = EditorTope(
            categoriaId = analisis.categoria.id,
            montoTexto = analisis.tope.limiteMensual.textoEditable(),
            categoriaEditada = analisis.categoria,
            montoEditadoManualmente = true,
        )
    }

    fun cerrarEditorTope() = _editorTope.cerrar()

    fun elegirCategoriaTope(categoriaId: CuentaId) {
        val sugerido = estado.value.sugerenciasPorCategoria[categoriaId]?.montoSugeridoRedondeado
        _editorTope.editar { actual ->
            if (actual.editando) return@editar actual
            actual.copy(
                categoriaId = categoriaId,
                montoTexto = if (actual.montoEditadoManualmente) actual.montoTexto else sugerido?.textoEditable().orEmpty(),
                errores = actual.errores - ErrorTope.SIN_CATEGORIA - ErrorTope.CATEGORIA_NO_ES_GASTO,
            )
        }
    }

    fun cambiarMontoTope(texto: String) = _editorTope.editar {
        it.copy(montoTexto = limpiarMonto(texto), montoEditadoManualmente = true, errores = it.errores - ErrorTope.MONTO_INVALIDO)
    }

    fun aplicarSugerenciaTope(monto: Dinero) {
        cambiarMontoTope(monto.textoEditable())
    }

    fun guardarTope() = guardar(_editorTope) { actual ->
        val categoria = actual.categoriaEditada
            ?: estado.value.categoriasSinTope.firstOrNull { it.id == actual.categoriaId }
        val errores = servicio.validarTope(categoria, actual.montoTexto)
        if (errores.isNotEmpty()) return@guardar actual.copy(errores = errores)
        servicio.guardarTope(categoria!!, Dinero.parsear(actual.montoTexto)!!)
        null
    }

    fun abrirDetalleTope(categoriaId: CuentaId) {
        _detalleTopeId.value = categoriaId
    }

    fun cerrarDetalleTope() {
        _detalleTopeId.value = null
    }

    fun pedirEliminarTope(analisis: AnalisisTope) {
        _topePorEliminar.value = EliminacionTope(analisis)
    }

    fun cancelarEliminarTope() = _topePorEliminar.cerrar()

    fun confirmarEliminarTope() = guardar(_topePorEliminar) {
        servicio.eliminarTope(it.analisis.categoria.id)
        _detalleTopeId.value = null
        null
    }

    companion object {
        val Fabrica: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val contenedor = (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as FinanzasApp).contenedor
                TopesViewModel(
                    libro = contenedor.repositorioLibro,
                    repositorioMetas = contenedor.repositorioMetas,
                    servicio = contenedor.servicioMetas,
                    fechaDeHoy = ::hoy,
                )
            }
        }
    }
}
