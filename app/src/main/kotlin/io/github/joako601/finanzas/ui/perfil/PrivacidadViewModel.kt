package io.github.joako601.finanzas.ui.perfil

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.joako601.finanzas.ETIQUETA_LOG
import io.github.joako601.finanzas.FinanzasApp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** En qué va "Borrar datos". Al llegar a [TERMINADO] la pantalla reinicia la app. */
enum class Borrado { SIN_EMPEZAR, BORRANDO, FALLO, TERMINADO }

/** Lo que muestra Privacidad. [bloqueo] es lo elegido; sin PIN en el teléfono no protege nada y no cuenta. */
data class EstadoPrivacidad(
    val iniciarOculto: Boolean,
    val ocultarEnRecientes: Boolean,
    val bloqueo: Boolean,
    val dispositivoSeguro: Boolean,
    val leeBancos: Boolean,
) {
    val bloqueoActivo: Boolean get() = bloqueo && dispositivoSeguro

    /** Con bloqueo, la miniatura de recientes tampoco debe mostrar nada. */
    val pantallaSegura: Boolean get() = ocultarEnRecientes || bloqueoActivo

    val protecciones: Int get() = listOf(iniciarOculto, pantallaSegura, bloqueoActivo).count { it }
}

/** Privacidad: sus interruptores y "Borrar datos", que vive aquí para que girar no pierda el resultado. */
class PrivacidadViewModel(
    private val ajustes: AjustesPrivacidad,
    private val dispositivoSeguro: () -> Boolean,
    private val leeBancos: () -> Boolean,
    private val borrarDatos: suspend () -> Unit,
) : ViewModel() {

    private val _estado = MutableStateFlow(leer())
    val estado: StateFlow<EstadoPrivacidad> = _estado.asStateFlow()

    private fun leer() =
        EstadoPrivacidad(ajustes.iniciarOculto, ajustes.ocultarEnRecientes, ajustes.bloqueo, dispositivoSeguro(), leeBancos())

    /** Vuelve a leer todo: el PIN y el acceso a los avisos se cambian fuera de la app. */
    fun alRegresar() {
        _estado.value = leer()
    }

    fun iniciarOculto(activo: Boolean) {
        ajustes.iniciarOculto = activo
        _estado.value = leer()
    }

    fun ocultarEnRecientes(activo: Boolean) {
        ajustes.ocultarEnRecientes = activo
        _estado.value = leer()
    }

    fun bloquear(activo: Boolean) {
        ajustes.bloqueo = activo
        _estado.value = leer()
    }

    private val _borrado = MutableStateFlow(Borrado.SIN_EMPEZAR)
    val borrado: StateFlow<Borrado> = _borrado.asStateFlow()

    fun borrar() {
        if (_borrado.value == Borrado.BORRANDO) return
        _borrado.value = Borrado.BORRANDO
        viewModelScope.launch {
            _borrado.value = try {
                borrarDatos()
                Borrado.TERMINADO
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Borrado.FALLO
            }
        }
    }

    companion object {
        val Fabrica: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as FinanzasApp
                PrivacidadViewModel(
                    ajustes = PreferenciasPrivacidad(app),
                    dispositivoSeguro = { dispositivoSeguro(app) },
                    leeBancos = app.contenedor.preferenciasLectura::accesoConcedido,
                    borrarDatos = {
                        try {
                            app.contenedor.borrarDatosLocales()
                        } catch (e: Exception) {
                            Log.w(ETIQUETA_LOG, "No se borraron los datos locales", e)
                            throw e
                        }
                    },
                )
            }
        }
    }
}
