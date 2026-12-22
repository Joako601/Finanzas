package io.github.joako601.finanzas

import io.github.joako601.finanzas.nube.sesion.EstadoSesion
import io.github.joako601.finanzas.nube.sesion.RepositorioSesion
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Cerrar sesión desde el Perfil: preguntar, cerrar una sola vez y no dejar el diálogo atorado. */
class CierreDeSesion(
    private val repositorio: RepositorioSesion?,
    private val sesion: StateFlow<EstadoSesion>,
    private val alcance: CoroutineScope,
) {
    private val _confirmar = MutableStateFlow(false)
    val confirmar: StateFlow<Boolean> = _confirmar.asStateFlow()

    private val _cerrando = MutableStateFlow(false)
    val cerrando: StateFlow<Boolean> = _cerrando.asStateFlow()

    init {
        // Si la sesión se cerró por fuera (token revocado, desde el catálogo), el diálogo ya no aplica.
        alcance.launch {
            sesion.collect { if (it !is EstadoSesion.Autenticado) _confirmar.value = false }
        }
    }

    fun pedir() {
        if (sesion.value is EstadoSesion.Autenticado) _confirmar.value = true
    }

    fun cancelar() {
        if (!_cerrando.value) _confirmar.value = false
    }

    fun cerrar() {
        val repositorio = repositorio ?: return
        if (_cerrando.value) return
        _cerrando.value = true
        alcance.launch {
            try {
                repositorio.cerrarSesion()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Igual que el catálogo: si falla, el diálogo se cierra y la sesión sigue visible.
            } finally {
                _cerrando.value = false
                _confirmar.value = false
            }
        }
    }
}
