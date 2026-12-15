package io.github.joako601.finanzas.nube.mercado

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.joako601.finanzas.nube.ContenedorNube
import io.github.joako601.finanzas.nube.asistente.RepositorioAsistente
import io.github.joako601.finanzas.nube.catalogo.RepositorioAdminCatalogo
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Estado de la pestaña Mercado que no es del repositorio: el "jalar para actualizar" y si la
 * cuenta administra el catálogo. Sobrevive a rotar el teléfono, así el rol no se vuelve a pedir.
 */
internal class MercadoViewModel(
    private val repositorio: RepositorioMercado,
    val admin: RepositorioAdminCatalogo,
    val asistente: RepositorioAsistente,
) : ViewModel() {

    private val _jalando = MutableStateFlow(false)
    val jalando: StateFlow<Boolean> = _jalando.asStateFlow()

    /** Se pregunta el rol una vez por cuenta; mientras responde, la cuenta nueva no es admin. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val esAdmin: StateFlow<Boolean> = repositorio.estado
        .map { (it as? EstadoMercado.Datos)?.datos?.uid }
        .distinctUntilChanged()
        .transformLatest { uid ->
            emit(false)
            if (uid != null) emit(admin.esAdmin())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    fun actualizar() {
        viewModelScope.launch {
            _jalando.value = true
            try {
                repositorio.sincronizar(forzar = true)
            } finally {
                _jalando.value = false
            }
        }
    }

    companion object {
        fun factory(repositorio: RepositorioMercado): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]!!
                val contenedor = ContenedorNube.obtener(app)
                MercadoViewModel(repositorio, contenedor.repositorioAdminCatalogo, contenedor.repositorioAsistente)
            }
        }
    }
}
