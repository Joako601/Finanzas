package io.github.joako601.finanzas

import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.joako601.finanzas.core.domain.mercado.UsoPropio
import io.github.joako601.finanzas.core.domain.mercado.calcularUsoPropio
import io.github.joako601.finanzas.nube.ContenedorNube
import io.github.joako601.finanzas.nube.mercado.RepositorioMercado
import io.github.joako601.finanzas.nube.mercado.textoDisparo
import io.github.joako601.finanzas.nube.red.descargarImagen
import io.github.joako601.finanzas.nube.sesion.EstadoSesion
import io.github.joako601.finanzas.recordatorios.Avisos
import io.github.joako601.finanzas.ui.diasDesde
import io.github.joako601.finanzas.ui.hoy
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Lo que la raíz de la app necesita de la sesión y de Mercado: la cuenta para el Perfil, cerrar
 * sesión y el uso propio que pide el comparador. Es el único lugar donde se juntan
 * `:feature:nube` y el libro, porque `:feature:nube` no puede ver la base (D-020).
 */
class RaizViewModel(app: FinanzasApp) : ViewModel() {

    private val nube = ContenedorNube.obtener(app)
    private val repositorioSesion = nube.repositorioSesion
    val repositorioMercado: RepositorioMercado = nube.repositorioMercado

    /** Sin Firebase configurado no hay sesión posible: el Perfil invita a entrar y la nube explica qué falta. */
    val sesion: StateFlow<EstadoSesion> = repositorioSesion?.estado ?: MutableStateFlow(EstadoSesion.SinSesion)

    @OptIn(ExperimentalCoroutinesApi::class)
    val foto: StateFlow<ImageBitmap?> = sesion
        .map { (it as? EstadoSesion.Autenticado)?.usuario?.fotoUrl }
        .distinctUntilChanged()
        .mapLatest { url -> url?.let { descargarImagen(app, it) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** El comparador de Mercado necesita el uso propio; se calcula aquí porque `:feature:nube` no ve la base. */
    val usoPropio: StateFlow<UsoPropio?> = app.contenedor.let { contenedor ->
        val libro = contenedor.repositorioLibro
        combine(
            contenedor.repositorioTarjetas.observarTarjetas(),
            libro.observarSaldos(),
            libro.observarMovimientos(),
            libro.observarCuentas(),
            // Como las demás pantallas: se recalcula también al cambiar el día.
            diasDesde(::hoy),
        ) { tarjetas, saldos, movimientos, cuentas, dia ->
            calcularUsoPropio(tarjetas, saldos, movimientos, cuentas.associateBy { it.id }, dia)
        }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _confirmarCierre = MutableStateFlow(false)
    val confirmarCierre: StateFlow<Boolean> = _confirmarCierre.asStateFlow()

    private val _cerrando = MutableStateFlow(false)
    val cerrando: StateFlow<Boolean> = _cerrando.asStateFlow()

    init {
        // Si la sesión se cerró por fuera (token revocado, desde el catálogo), el diálogo ya no aplica.
        viewModelScope.launch {
            sesion.collect { if (it !is EstadoSesion.Autenticado) _confirmarCierre.value = false }
        }
        // Las alertas se evalúan al sincronizar Mercado, que solo pasa con la app al frente.
        viewModelScope.launch {
            val avisos = Avisos(app)
            repositorioMercado.alertas?.disparos?.collect { disparo ->
                val (titulo, texto) = textoDisparo(app, disparo)
                avisos.mostrarAlertaCambio(disparo.alerta.id, titulo, texto)
            }
        }
    }

    fun pedirCierreDeSesion() {
        if (sesion.value is EstadoSesion.Autenticado) _confirmarCierre.value = true
    }

    fun cancelarCierreDeSesion() {
        if (!_cerrando.value) _confirmarCierre.value = false
    }

    fun cerrarSesion() {
        val repositorio = repositorioSesion ?: return
        if (_cerrando.value) return
        _cerrando.value = true
        viewModelScope.launch {
            try {
                repositorio.cerrarSesion()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Igual que el catálogo: si falla, el diálogo se cierra y la sesión sigue visible.
            } finally {
                _cerrando.value = false
                _confirmarCierre.value = false
            }
        }
    }

    companion object {
        val Fabrica: ViewModelProvider.Factory = viewModelFactory {
            initializer { RaizViewModel(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as FinanzasApp) }
        }
    }
}
