package io.github.joako601.finanzas.ui.movimientos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.joako601.finanzas.FinanzasApp
import io.github.joako601.finanzas.core.domain.libro.CuentaId
import io.github.joako601.finanzas.core.domain.libro.RepositorioLibro
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

/** Búsqueda y filtros sobre el historial de Inicio. */
class BusquedaViewModel(libro: RepositorioLibro) : ViewModel() {

    private val _filtro = MutableStateFlow<Filtro?>(null)

    /** `null` = búsqueda cerrada. */
    val filtro: StateFlow<Filtro?> = _filtro.asStateFlow()

    private val dias = combine(libro.observarCuentas(), libro.observarMovimientos()) { cuentas, movimientos ->
        diasDe(movimientos, cuentas.associateBy { it.id })
    }

    /** Con la búsqueda cerrada no se arma el historial: la lista de Inicio ya tiene el suyo. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val resultado: StateFlow<ResultadoFiltro?> = _filtro.map { it != null }.distinctUntilChanged()
        .flatMapLatest { abierta ->
            if (abierta) combine(dias, _filtro) { d, f -> f?.let { filtrar(d, it) } } else flowOf(null)
        }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun abrir() {
        _filtro.value = Filtro()
    }

    /** Desde la edición de una cuenta: sus movimientos, con todo lo demás sin filtrar. */
    fun verMovimientosDe(cuentaId: CuentaId) {
        _filtro.value = Filtro(cuentaId = cuentaId)
    }

    fun cerrar() {
        _filtro.value = null
    }

    fun cambiar(cambio: Filtro.() -> Filtro) = _filtro.update { it?.cambio() }

    companion object {
        val Fabrica: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as FinanzasApp
                BusquedaViewModel(app.contenedor.repositorioLibro)
            }
        }
    }
}
