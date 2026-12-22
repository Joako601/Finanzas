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

/** "Borrar datos" de Privacidad: aquí y no en la pantalla, para que girar no pierda el resultado. */
class PrivacidadViewModel(private val borrarDatos: suspend () -> Unit) : ViewModel() {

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
