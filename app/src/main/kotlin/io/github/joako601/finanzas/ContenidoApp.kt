package io.github.joako601.finanzas

import android.app.Activity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.joako601.finanzas.nube.ContenedorNube
import io.github.joako601.finanzas.nube.EntradaNube
import io.github.joako601.finanzas.nube.SeccionNube
import io.github.joako601.finanzas.nube.mercado.EstadoMercado
import io.github.joako601.finanzas.nube.mercado.PantallaMercado
import io.github.joako601.finanzas.ui.tarjetas.recordarAvisos
import io.github.joako601.finanzas.nube.recuperar.DialogoCerrarSesion
import io.github.joako601.finanzas.nube.sesion.EstadoSesion
import io.github.joako601.finanzas.ui.componentes.DestinoLogoSplash
import io.github.joako601.finanzas.ui.componentes.EstadoSplashKren
import io.github.joako601.finanzas.ui.navegacion.ContenedorPrincipal
import io.github.joako601.finanzas.ui.perfil.CuentaPerfil
import io.github.joako601.finanzas.ui.perfil.PreferenciasPrivacidad
import kotlinx.coroutines.launch
import io.github.joako601.finanzas.ui.componentes.LocalMontosOcultos

private enum class ModoInicioNube {
    /** Primera pantalla sin sesión: el login es la entrada y ofrece usar la app sin cuenta. */
    ENTRADA,

    /** La nube abierta desde el menú ⋮ de finanzas. */
    NUBE,
    PRIVADO,
}

/**
 * Contenido raíz de la app. Sin sesión iniciada, la app abre en el
 * login (una sola pantalla: correo, Google o "usar sin cuenta") y el logo del splash aterriza
 * en su símbolo. Con sesión iniciada, o si ya eligió usarla sin cuenta, entra directo a finanzas.
 */
@Composable
fun ContenidoApp() {
    val context = LocalContext.current
    val privacidad = remember { PreferenciasPrivacidad(context) }
    var modo by rememberSaveable {
        // El estado inicial de la sesión es síncrono (Firebase ya conoce currentUser): sin parpadeo.
        val sesion = ContenedorNube.obtener(context).repositorioSesion?.estado?.value
        mutableStateOf(if (sesion is EstadoSesion.Autenticado || privacidad.sinCuenta) ModoInicioNube.PRIVADO else ModoInicioNube.ENTRADA)
    }

    // Solo se llama con sesión. Si después la cierra, la app vuelve a abrir en el login.
    val entrarConCuenta = {
        privacidad.sinCuenta = false
        modo = ModoInicioNube.PRIVADO
    }

    // Guarda pestaña y subpantalla de finanzas mientras la nube está abierta: al volver, sigues donde estabas.
    val guardadorFinanzas = rememberSaveableStateHolder()

    when (modo) {
        ModoInicioNube.ENTRADA -> {
            // Se olvida el destino al salir de la entrada, para que otro splash se despida normal.
            DisposableEffect(Unit) {
                onDispose { EstadoSplashKren.destinoLogo = null }
            }
            val entrada = remember {
                EntradaNube(
                    onUsarSinCuenta = {
                        privacidad.sinCuenta = true
                        modo = ModoInicioNube.PRIVADO
                    },
                    splashTerminado = { EstadoSplashKren.terminado },
                    onDestinoLogo = { caja, barras, punto ->
                        EstadoSplashKren.destinoLogo = DestinoLogoSplash(caja, barras, punto)
                    },
                )
            }
            SeccionNube(
                // Atrás en la entrada cierra la app, como en cualquier primera pantalla.
                onSalir = { (context as? Activity)?.finish() },
                onIrAFinanzas = entrarConCuenta,
                entrada = entrada,
            )
        }

        ModoInicioNube.NUBE -> SeccionNube(
            onSalir = { modo = ModoInicioNube.PRIVADO },
            onIrAFinanzas = entrarConCuenta,
        )

        // En modo privado la nube se abre desde el Perfil o desde Mercado para iniciar sesión.
        ModoInicioNube.PRIVADO -> guardadorFinanzas.SaveableStateProvider("finanzas") {
            FinanzasConPerfil(onAbrirNube = { modo = ModoInicioNube.NUBE })
        }
    }
}

/** Finanzas con el Perfil al tanto de la sesión: muestra la cuenta y deja cerrar sesión. */
@Composable
private fun FinanzasConPerfil(onAbrirNube: () -> Unit, viewModel: RaizViewModel = viewModel(factory = RaizViewModel.Fabrica)) {
    val sesion by viewModel.sesion.collectAsStateWithLifecycle()
    val usuario = (sesion as? EstadoSesion.Autenticado)?.usuario
    val foto by viewModel.foto.collectAsStateWithLifecycle()
    val cuenta = remember(usuario, foto, onAbrirNube) {
        CuentaPerfil(
            correo = usuario?.correo,
            nombre = usuario?.nombre,
            onEntrar = onAbrirNube,
            onCerrarSesion = viewModel::pedirCierreDeSesion,
            uid = usuario?.uid,
            foto = foto,
            creadaEnMs = usuario?.creadaEnMs,
        )
    }
    val repositorioMercado = viewModel.repositorioMercado
    val estadoMercado by repositorioMercado.estado.collectAsStateWithLifecycle()
    // Sin WorkManager: Mercado se actualiza solo con la app al frente (la espera de 15 min evita llamadas de más).
    val alcance = rememberCoroutineScope()
    LifecycleStartEffect(repositorioMercado, usuario?.uid) {
        val tarea = alcance.launch { repositorioMercado.sincronizar() }
        onStopOrDispose { tarea.cancel() }
    }
    val avisos = recordarAvisos()
    val usoPropio by viewModel.usoPropio.collectAsStateWithLifecycle()
    ContenedorPrincipal(
        cuenta = cuenta,
        mercado = if (estadoMercado is EstadoMercado.Oculto) {
            null
        } else {
            { margenInferior ->
                PantallaMercado(
                    repositorio = repositorioMercado,
                    margenInferior = margenInferior,
                    onIniciarSesion = onAbrirNube,
                    avisosActivos = avisos.activos,
                    onActivarAvisos = avisos.activar,
                    usoPropio = usoPropio,
                    montosOcultos = LocalMontosOcultos.current,
                )
            }
        },
    )

    val confirmarCierre by viewModel.confirmarCierre.collectAsStateWithLifecycle()
    val cerrando by viewModel.cerrando.collectAsStateWithLifecycle()
    if (confirmarCierre) {
        DialogoCerrarSesion(
            enCurso = cerrando,
            onConfirmar = viewModel::cerrarSesion,
            onCancelar = viewModel::cancelarCierreDeSesion,
        )
    }
}
