package io.github.joako601.finanzas.ui.escaneo

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.joako601.finanzas.FinanzasApp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** [lectura] espera a que la captura la reciba; [fallo] se muestra hasta el siguiente intento. */
data class EstadoEscaneo(val lectura: Lectura? = null, val fallo: Boolean = false)

/** Lee la foto del ticket. Vive más que la hoja de captura para que girar no pierda la lectura. */
class EscaneoViewModel(private val leerImagen: suspend (uri: String) -> Lectura) : ViewModel() {

    private val _estado = MutableStateFlow(EstadoEscaneo())
    val estado: StateFlow<EstadoEscaneo> = _estado.asStateFlow()

    private var trabajo: Job? = null

    fun leer(uri: String) {
        descartar()
        trabajo = viewModelScope.launch {
            _estado.value = try {
                EstadoEscaneo(lectura = leerImagen(uri))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                EstadoEscaneo(fallo = true)
            }
        }
    }

    /** El escáner no abrió. */
    fun fallar() {
        _estado.value = EstadoEscaneo(fallo = true)
    }

    /** La captura ya recibió la lectura; [sirvio] es `false` si no encontró nada que llenar. */
    fun entregada(sirvio: Boolean) {
        _estado.value = EstadoEscaneo(fallo = !sirvio)
    }

    /** Se cerró la captura: lo que falte por leer no debe llenar la siguiente. */
    fun descartar() {
        trabajo?.cancel()
        _estado.value = EstadoEscaneo()
    }

    companion object {
        val Fabrica: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as FinanzasApp
                EscaneoViewModel { uri -> leer(app, uri) }
            }
        }
    }
}
