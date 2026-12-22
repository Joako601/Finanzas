package io.github.joako601.finanzas.nube

import android.content.Context
import io.github.joako601.finanzas.nube.catalogo.RepositorioAdminCatalogo
import io.github.joako601.finanzas.nube.asistente.RepositorioAsistente
import io.github.joako601.finanzas.nube.catalogo.RepositorioCatalogo
import io.github.joako601.finanzas.nube.catalogo.RepositorioCatalogoFalso
import io.github.joako601.finanzas.nube.catalogo.RepositorioCatalogoRemoto
import io.github.joako601.finanzas.nube.catalogo.ResultadoCatalogo
import io.github.joako601.finanzas.nube.divisas.RepositorioDivisas
import io.github.joako601.finanzas.nube.divisas.RepositorioDivisasFalso
import io.github.joako601.finanzas.nube.divisas.RepositorioDivisasRemoto
import io.github.joako601.finanzas.nube.divisas.ResultadoDivisasActuales
import io.github.joako601.finanzas.nube.red.ClienteHttpBackend
import io.github.joako601.finanzas.nube.red.borrarImagenes
import io.github.joako601.finanzas.nube.sesion.InicializadorFirebase
import io.github.joako601.finanzas.nube.sesion.RepositorioSesion
import io.github.joako601.finanzas.nube.sesion.RepositorioSesionFirebase
import io.github.joako601.finanzas.nube.mercado.AlertasLocales
import io.github.joako601.finanzas.nube.mercado.CacheMercado
import io.github.joako601.finanzas.nube.mercado.EstadoMercado
import io.github.joako601.finanzas.nube.mercado.FuenteMercado
import io.github.joako601.finanzas.nube.mercado.FuenteMercadoFalsa
import io.github.joako601.finanzas.nube.mercado.FuenteMercadoRemota
import io.github.joako601.finanzas.nube.mercado.MonitorConexion
import io.github.joako601.finanzas.nube.mercado.RepositorioMercado
import io.github.joako601.finanzas.nube.mercado.ResultadoFuente
import io.github.joako601.finanzas.nube.sesion.EstadoSesion
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Contenedor manual de dependencias de `:feature:nube` (D-007, D-020).
 *
 * Vive separado del `Contenedor` principal de `:app` para que `:feature:nube` no tenga
 * acceso a la base de Room.
 */
class ContenedorNube(private val context: Context) {

    private val sesionFirebase: RepositorioSesion? =
        InicializadorFirebase.obtenerAuth(context)?.let(::RepositorioSesionFirebase)

    private val clienteHttpBackend: ClienteHttpBackend? =
        sesionFirebase?.let { sesion ->
            ClienteHttpBackend(
                baseUrl = BuildConfig.BACKEND_BASE_URL,
                repositorioSesion = sesion,
                permitirHttpLocal = BuildConfig.DEBUG,
            ).takeIf { it.configurado }
        }

    val repositorioCatalogo: RepositorioCatalogo = when {
        clienteHttpBackend != null -> RepositorioCatalogoRemoto(clienteHttpBackend)
        BuildConfig.DEBUG -> RepositorioCatalogoFalso()
        // En release nunca servimos datos ficticios silenciosamente si falta backend.baseUrl.release.
        else -> RepositorioCatalogoNoConfigurado
    }

    /** Alta, edición y borrado del catálogo; solo responde a cuentas ADMIN. */
    internal val repositorioAdminCatalogo = RepositorioAdminCatalogo(clienteHttpBackend)

    /** Preguntas sobre el catálogo; el backend llama a Gemini. */
    internal val repositorioAsistente = RepositorioAsistente(clienteHttpBackend)

    val repositorioDivisas: RepositorioDivisas = when {
        clienteHttpBackend != null -> RepositorioDivisasRemoto(clienteHttpBackend)
        BuildConfig.DEBUG -> RepositorioDivisasFalso()
        else -> RepositorioDivisasNoConfigurado
    }

    private val alcance = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val monitorConexion = MonitorConexion(context)

    /** Datos de la pestaña Mercado. Sin Firebase configurado queda en [EstadoMercado.Oculto]. */
    val repositorioMercado: RepositorioMercado = RepositorioMercado(
        fuente = when {
            clienteHttpBackend != null -> FuenteMercadoRemota(clienteHttpBackend, repositorioDivisas, repositorioCatalogo)
            BuildConfig.DEBUG -> FuenteMercadoFalsa(repositorioDivisas, repositorioCatalogo)
            else -> FuenteMercado { ResultadoFuente.ErrorServidor }
        },
        cache = CacheMercado(File(context.noBackupFilesDir, "mercado")),
        alertas = AlertasLocales(File(context.noBackupFilesDir, "mercado")),
        conectado = monitorConexion.conectado,
        sesion = sesionFirebase?.estado ?: MutableStateFlow(EstadoSesion.SinSesion),
        alcance = alcance,
    )

    /**
     * La sesión de Firebase con el cierre centralizado: cerrar sesión a propósito, desde
     * cualquier pantalla, borra también lo de [limpiar]. Una sesión que se cae por fuera
     * (token revocado) no pasa por aquí y conserva los datos.
     */
    val repositorioSesion: RepositorioSesion? = sesionFirebase?.let { base ->
        SesionConLimpieza(base, ::limpiar)
    }

    /** Cierra la sesión y borra lo demás que este módulo guarda en el teléfono. */
    suspend fun borrarDatosLocales() {
        // Cerrar sesión ya limpia; sin Firebase configurado no hay sesión que cerrar.
        repositorioSesion?.cerrarSesion() ?: limpiar()
    }

    /** Datos y alertas de Mercado, e imágenes descargadas. */
    private suspend fun limpiar() {
        repositorioMercado.borrar()
        withContext(Dispatchers.IO) {
            repositorioMercado.alertas?.borrar()
            borrarImagenes(context)
        }
    }

    companion object {
        @Volatile
        private var instancia: ContenedorNube? = null

        fun obtener(context: Context): ContenedorNube =
            instancia ?: synchronized(this) {
                instancia ?: ContenedorNube(context.applicationContext).also { instancia = it }
            }
    }
}

private class SesionConLimpieza(
    private val base: RepositorioSesion,
    private val limpiar: suspend () -> Unit,
) : RepositorioSesion by base {
    override suspend fun cerrarSesion() {
        base.cerrarSesion()
        limpiar()
    }
}

private object RepositorioCatalogoNoConfigurado : RepositorioCatalogo {
    override suspend fun obtenerProductos(): ResultadoCatalogo = ResultadoCatalogo.ErrorServidor
}

private object RepositorioDivisasNoConfigurado : RepositorioDivisas {
    override suspend fun obtenerCotizacionesPrincipales(): ResultadoDivisasActuales =
        ResultadoDivisasActuales.ErrorServidor
}
