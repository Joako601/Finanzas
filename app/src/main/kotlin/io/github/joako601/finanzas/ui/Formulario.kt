package io.github.joako601.finanzas.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Una hoja o un diálogo que guarda algo. Su `ViewModel` lo tiene en un `MutableStateFlow` donde
 * `null` es cerrado, y solo lo cambia con [editar], [cerrar] y [guardar]: así ninguno se cierra,
 * se edita ni se guarda dos veces mientras la base trabaja.
 */
interface Formulario<T : Formulario<T>> {
    val guardando: Boolean

    /** Copia con estas dos marcas; [error] es "no se pudo guardar". */
    fun marcar(guardando: Boolean = false, error: Boolean = false): T
}

/** Aplica [cambio] y quita el aviso de "no se pudo guardar". No hace nada si está cerrado o guardando. */
internal inline fun <T : Formulario<T>> MutableStateFlow<T?>.editar(cambio: (T) -> T) =
    update { if (it == null || it.guardando) it else cambio(it.marcar()) }

/** Lo cierra, salvo que esté guardando: si la base falla, el aviso necesita dónde salir. */
internal fun <T : Formulario<T>> MutableStateFlow<T?>.cerrar() = update { if (it?.guardando == true) it else null }

/**
 * Corre [accion] con lo que tiene el formulario. Devuelve cómo queda abierto (con sus errores) o
 * `null` para cerrarlo. Si la base falla, sigue abierto con el aviso.
 */
internal fun <T : Formulario<T>> ViewModel.guardar(formulario: MutableStateFlow<T?>, accion: suspend (T) -> T?) {
    val actual = formulario.value?.takeUnless { it.guardando }?.marcar() ?: return
    formulario.value = actual.marcar(guardando = true)
    viewModelScope.launch {
        var queda: T? = null
        val guardado = intentar { queda = accion(actual) }
        // Si mientras tanto se abrió otro, ese no se toca.
        formulario.update { if (it?.guardando != true) it else if (guardado) queda else it.marcar(error = true) }
    }
}

/** `false` si [accion] falló. Una cancelación no es un fallo y se deja pasar. */
internal suspend fun intentar(accion: suspend () -> Unit): Boolean = try {
    accion()
    true
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    false
}
