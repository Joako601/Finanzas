package io.github.joako601.finanzas.ui.perfil

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.joako601.finanzas.FinanzasApp
import io.github.joako601.finanzas.core.domain.libro.Cuenta
import io.github.joako601.finanzas.core.domain.libro.ErrorCategoria
import io.github.joako601.finanzas.core.domain.libro.RepositorioLibro
import io.github.joako601.finanzas.core.domain.libro.ServicioLibro
import io.github.joako601.finanzas.core.domain.libro.TipoCuenta
import io.github.joako601.finanzas.ui.movimientos.PalabrasDictado
import io.github.joako601.finanzas.ui.movimientos.PreferenciaPalabrasDictado
import io.github.joako601.finanzas.ui.movimientos.limpiarPalabra
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Categorías de Perfil → Categorías, por nombre: aquí se buscan por nombre, no por uso como en la captura. */
data class EstadoCategorias(
    val deGasto: List<Cuenta> = emptyList(),
    val deIngreso: List<Cuenta> = emptyList(),
    val archivadas: List<Cuenta> = emptyList(),
)

/** Diálogo de crear o editar una categoría propia (Perfil → Categorías). */
data class EditorCategoria(
    val tipo: TipoCuenta,
    val editando: Cuenta? = null,
    val nombre: String = editando?.nombre.orEmpty(),
    val icono: String? = editando?.icono,
    /** Palabras con las que el dictado la reconoce; ver [PalabrasDictado]. */
    val palabras: List<String> = emptyList(),
    val palabraNueva: String = "",
    val error: ErrorCategoria? = null,
    val errorAlGuardar: Boolean = false,
    val guardando: Boolean = false,
)

/**
 * Perfil → Categorías: crear, renombrar, elegir ícono, palabras para el dictado, archivar y
 * reactivar. Solo observa las cuentas, no el historial de movimientos.
 */
class CategoriasViewModel(
    private val repositorio: RepositorioLibro,
    private val servicio: ServicioLibro,
    private val palabrasDictado: PalabrasDictado,
) : ViewModel() {

    val estado: StateFlow<EstadoCategorias> = repositorio.observarCuentas()
        .map { cuentas ->
            val categorias = cuentas.filter { it.tipo == TipoCuenta.GASTO || it.tipo == TipoCuenta.INGRESO }.sortedBy { it.nombre }
            val (archivadas, activas) = categorias.partition { it.archivada }
            EstadoCategorias(
                deGasto = activas.filter { it.tipo == TipoCuenta.GASTO },
                deIngreso = activas.filter { it.tipo == TipoCuenta.INGRESO },
                archivadas = archivadas,
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), EstadoCategorias())

    private val _editor = MutableStateFlow<EditorCategoria?>(null)
    val editor: StateFlow<EditorCategoria?> = _editor.asStateFlow()

    private val _error = MutableStateFlow(false)

    /** Falló archivar o reactivar; se limpia al salir de la pantalla. */
    val error: StateFlow<Boolean> = _error.asStateFlow()

    fun consumirError() {
        _error.value = false
    }

    /** Archivar conserva los movimientos con su categoría; al reactivarla vuelve igual. */
    fun cambiarArchivada(categoria: Cuenta, archivada: Boolean) {
        _error.value = false
        viewModelScope.launch {
            try {
                repositorio.cambiarArchivada(categoria.id, archivada)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _error.value = true
            }
        }
    }

    fun abrirNueva(tipo: TipoCuenta) {
        _editor.value = EditorCategoria(tipo)
    }

    fun abrirEditar(categoria: Cuenta) {
        _editor.value = EditorCategoria(categoria.tipo, editando = categoria, palabras = palabrasDictado.de(categoria.nombre))
    }

    fun cerrarEditor() {
        _editor.value = null
    }

    fun editar(cambio: EditorCategoria.() -> EditorCategoria) =
        _editor.update { it?.cambio()?.copy(error = null, errorAlGuardar = false) }

    fun guardar() {
        val actual = _editor.value ?: return
        if (actual.guardando) return
        _editor.value = actual.copy(guardando = true)
        viewModelScope.launch {
            try {
                val errores = servicio.guardarCategoria(actual.editando, actual.nombre, actual.tipo, actual.icono)
                if (errores.isEmpty()) palabrasDictado.guardar(actual.editando?.nombre, actual.nombre.trim(), actual.palabras)
                _editor.value = if (errores.isEmpty()) null else actual.copy(error = errores.first())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _editor.update { it?.copy(guardando = false, errorAlGuardar = true) }
            }
        }
    }

    fun agregarPalabra(texto: String) = editar {
        val palabra = limpiarPalabra(texto)
        if (palabra.isEmpty() || palabra in palabras) copy(palabraNueva = "") else copy(palabras = palabras + palabra, palabraNueva = "")
    }

    fun quitarPalabra(palabra: String) = editar { copy(palabras = palabras - palabra) }

    companion object {
        val Fabrica: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as FinanzasApp
                CategoriasViewModel(
                    repositorio = app.contenedor.repositorioLibro,
                    servicio = app.contenedor.servicioLibro,
                    palabrasDictado = PreferenciaPalabrasDictado(app),
                )
            }
        }
    }
}
