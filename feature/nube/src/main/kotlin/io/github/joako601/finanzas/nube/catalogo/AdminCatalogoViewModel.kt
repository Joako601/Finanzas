package io.github.joako601.finanzas.nube.catalogo

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.joako601.finanzas.nube.ContenedorNube
import io.github.joako601.finanzas.nube.R
import io.github.joako601.finanzas.nube.mercado.RepositorioMercado
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Para qué se abre la hoja. Duplicar parte de otro producto pero guarda uno nuevo. */
internal enum class ModoHoja { NUEVO, EDITAR, DUPLICAR }

/** El formulario abierto. [idProducto] solo importa al editar. */
internal data class HojaAbierta(
    val modo: ModoHoja,
    val idProducto: Long?,
    val borrador: BorradorProducto,
    /** Ya se intentó guardar: desde ahí se marcan los errores por campo. */
    val intentado: Boolean = false,
    /** Sigue en `true` después de guardar, para que no se guarde dos veces mientras la hoja baja. */
    val guardando: Boolean = false,
    val guardada: Boolean = false,
    @StringRes val error: Int? = null,
)

/** No es data class a propósito: dos avisos seguidos con el mismo texto son dos avisos. */
internal class AvisoAdmin(@StringRes val texto: Int)

internal data class EstadoAdmin(
    val hoja: HojaAbierta? = null,
    val porEliminar: ProductoFinanciero? = null,
    val eliminando: Boolean = false,
    /** Productos cuyo "verificado" se está cambiando. */
    val ocupados: Set<Long> = emptySet(),
    val aviso: AvisoAdmin? = null,
)

/**
 * Cambios del catálogo (solo ADMIN). Lo escrito en el formulario y las llamadas al servidor
 * viven aquí para que girar el teléfono no los pierda. Cada cambio que sale bien llama a
 * [recargar] para que el Catálogo muestre lo nuevo.
 */
internal class AdminCatalogoViewModel(
    private val repositorio: RepositorioAdminCatalogo,
    private val recargar: suspend () -> Unit,
) : ViewModel() {

    private val _estado = MutableStateFlow(EstadoAdmin())
    val estado: StateFlow<EstadoAdmin> = _estado.asStateFlow()

    fun abrirHoja(modo: ModoHoja, idProducto: Long?, borrador: BorradorProducto) =
        _estado.update { it.copy(hoja = HojaAbierta(modo, idProducto, borrador)) }

    fun editarBorrador(borrador: BorradorProducto) = cambiarHoja { it.copy(borrador = borrador) }

    fun cerrarHoja() = _estado.update { it.copy(hoja = null) }

    fun guardar() {
        val hoja = _estado.value.hoja ?: return
        if (hoja.guardando) return
        val valido = hoja.borrador.validar().isEmpty()
        cambiarHoja { it.copy(intentado = true, guardando = valido, error = null) }
        if (!valido) return
        viewModelScope.launch {
            val error = when (hoja.modo) {
                ModoHoja.EDITAR -> aplicar(R.string.admin_guardado_ok) {
                    repositorio.actualizar(checkNotNull(hoja.idProducto), hoja.borrador)
                }
                ModoHoja.NUEVO, ModoHoja.DUPLICAR -> aplicar(R.string.admin_creado_ok) { repositorio.crear(hoja.borrador) }
            }
            cambiarHoja { it.copy(guardando = error == null, guardada = error == null, error = error) }
        }
    }

    fun cambiarVerificado(producto: ProductoFinanciero, verificado: Boolean) {
        if (producto.id in _estado.value.ocupados) return
        _estado.update { it.copy(ocupados = it.ocupados + producto.id) }
        viewModelScope.launch {
            val error = aplicar(if (verificado) R.string.admin_verificado_ok else R.string.admin_sin_verificar_ok) {
                repositorio.cambiarVerificado(producto, verificado)
            }
            _estado.update { it.copy(ocupados = it.ocupados - producto.id) }
            error?.let(::avisar)
        }
    }

    fun pedirEliminar(producto: ProductoFinanciero) = _estado.update { it.copy(porEliminar = producto) }

    fun cancelarEliminar() = _estado.update { if (it.eliminando) it else it.copy(porEliminar = null) }

    fun eliminar() {
        val producto = _estado.value.porEliminar ?: return
        if (_estado.value.eliminando) return
        _estado.update { it.copy(eliminando = true) }
        viewModelScope.launch {
            val error = aplicar(R.string.admin_eliminado_ok) { repositorio.eliminar(producto.id) }
            _estado.update { it.copy(eliminando = false, porEliminar = null) }
            error?.let(::avisar)
        }
    }

    fun avisoVisto(aviso: AvisoAdmin) = _estado.update { if (it.aviso === aviso) it.copy(aviso = null) else it }

    /** Ejecuta un cambio, recarga el catálogo y avisa. Devuelve el texto de error o `null`. */
    private suspend fun aplicar(@StringRes exito: Int, accion: suspend () -> ResultadoAdmin): Int? {
        val error = mensajeDeError(accion())
        if (error == null) {
            recargar()
            avisar(exito)
        }
        return error
    }

    private fun avisar(@StringRes texto: Int) = _estado.update { it.copy(aviso = AvisoAdmin(texto)) }

    private fun cambiarHoja(cambio: (HojaAbierta) -> HojaAbierta) = _estado.update { it.copy(hoja = it.hoja?.let(cambio)) }

    companion object {
        fun factory(mercado: RepositorioMercado): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]!!
                AdminCatalogoViewModel(
                    repositorio = ContenedorNube.obtener(app).repositorioAdminCatalogo,
                    recargar = { mercado.sincronizar(forzar = true) },
                )
            }
        }
    }
}

private fun mensajeDeError(resultado: ResultadoAdmin): Int? = when (resultado) {
    ResultadoAdmin.Exito -> null
    ResultadoAdmin.Invalido -> R.string.admin_error_invalido
    ResultadoAdmin.SinPermiso -> R.string.admin_error_sin_permiso
    ResultadoAdmin.NoExiste -> R.string.admin_error_no_existe
    ResultadoAdmin.SinConexion -> R.string.admin_error_sin_conexion
    ResultadoAdmin.SesionExpirada -> R.string.admin_error_sesion
    ResultadoAdmin.ErrorServidor -> R.string.admin_error_servidor
}
