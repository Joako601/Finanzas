package io.github.joako601.finanzas.nube.asistente

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.joako601.finanzas.nube.ContenedorNube
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal data class Mensaje(val dePersona: Boolean, val texto: String)

internal data class EstadoAsistente(
    val mensajes: List<Mensaje> = emptyList(),
    val texto: String = "",
    val pensando: Boolean = false,
    val error: ResultadoAsistente? = null,
    /** La última pregunta sin respuesta, para reintentarla. */
    val pendiente: String? = null,
)

/** La conversación vive solo mientras la hoja está abierta (girar no la cierra); no se guarda en ningún lado. */
internal class AsistenteViewModel(private val repositorio: RepositorioAsistente) : ViewModel() {

    private val _estado = MutableStateFlow(EstadoAsistente())
    val estado: StateFlow<EstadoAsistente> = _estado.asStateFlow()

    private var trabajo: Job? = null

    fun escribir(texto: String) {
        if (texto.length <= RepositorioAsistente.LARGO_MAXIMO) _estado.update { it.copy(texto = texto) }
    }

    fun enviar(pregunta: String) {
        val limpia = pregunta.trim()
        if (limpia.isEmpty() || _estado.value.pensando) return
        _estado.update { it.copy(mensajes = it.mensajes + Mensaje(dePersona = true, texto = limpia)) }
        preguntar(limpia)
    }

    /** Repite la última pregunta sin volver a escribirla en la conversación. */
    fun reintentar() {
        if (!_estado.value.pensando) _estado.value.pendiente?.let(::preguntar)
    }

    /** Se cerró la hoja: la siguiente empieza en blanco y la respuesta en camino ya no interesa. */
    fun cerrar() {
        trabajo?.cancel()
        _estado.value = EstadoAsistente()
    }

    private fun preguntar(pregunta: String) {
        _estado.update { it.copy(texto = "", pensando = true, error = null, pendiente = pregunta) }
        trabajo = viewModelScope.launch {
            val r = repositorio.preguntar(pregunta)
            _estado.update {
                when (r) {
                    is ResultadoAsistente.Exito -> it.copy(
                        mensajes = it.mensajes + Mensaje(dePersona = false, texto = r.respuesta),
                        pensando = false,
                        pendiente = null,
                    )
                    else -> it.copy(pensando = false, error = r)
                }
            }
        }
    }

    companion object {
        val Fabrica: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]!!
                AsistenteViewModel(ContenedorNube.obtener(app).repositorioAsistente)
            }
        }
    }
}
