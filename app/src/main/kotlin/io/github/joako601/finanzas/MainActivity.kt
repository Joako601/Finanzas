package io.github.joako601.finanzas

import android.content.Intent
import kotlinx.coroutines.launch
import io.github.joako601.finanzas.widget.Accesos
import io.github.joako601.finanzas.widget.WidgetDisponible
import io.github.joako601.finanzas.core.ui.UltimoToque
import androidx.compose.ui.geometry.Offset
import android.view.MotionEvent
import android.app.KeyguardManager
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.compose.setContent
import io.github.joako601.finanzas.ui.perfil.PreferenciasApp
import io.github.joako601.finanzas.ui.perfil.ModoTema
import androidx.compose.runtime.collectAsState
import androidx.compose.foundation.isSystemInDarkTheme
import android.graphics.Color
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager.Authenticators
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import io.github.joako601.finanzas.ui.componentes.EstadoSplashKren
import io.github.joako601.finanzas.ui.componentes.SplashAnimadoKren
import io.github.joako601.finanzas.core.ui.rememberAnimacionesDesactivadas
import io.github.joako601.finanzas.ui.perfil.PreferenciasPrivacidad
import io.github.joako601.finanzas.ui.perfil.aplicarPantallaSegura
import io.github.joako601.finanzas.ui.perfil.dispositivoSeguro
import io.github.joako601.finanzas.ui.tema.TemaFinanzas

/**
 * Única Activity de la app. Con Compose, las pantallas son funciones y no Activities;
 * esta solo pone el contenido en la ventana, coordina el splash animado de apertura y
 * aplica "Privacidad y seguridad": pantalla segura y bloqueo con la credencial del teléfono,
 * que se pide con el logo del splash detenido (no en una pantalla aparte).
 *
 * Es [FragmentActivity] porque [BiometricPrompt] muestra su hoja con un fragmento: así la hoja
 * de huella o PIN queda encima del splash en lugar de abrir otra Activity que lo tape.
 */
class MainActivity : FragmentActivity() {

    private val privacidad by lazy { PreferenciasPrivacidad(this) }
    private val bloqueada = mutableStateOf(false)
    private var autenticando = false
    private lateinit var promptDesbloqueo: BiometricPrompt

    // Android 8: la hoja de huella de androidx.biometric pide un tema AppCompat y la app no lo usa.
    private val pedirCredencial = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        autenticando = false
        if (it.resultCode == RESULT_OK) desbloquear()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Al girar, el pedido del widget o del atajo ya se atendió.
        if (savedInstanceState == null) Accesos.recibir(intent)
        // Se crea en onCreate: si la Activity se recrea con la hoja abierta, la hoja vuelve a este callback.
        promptDesbloqueo = BiometricPrompt(
            this,
            ContextCompat.getMainExecutor(this),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    autenticando = false
                    desbloquear()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    autenticando = false
                    // Si el teléfono ya no tiene PIN, no se puede confirmar nada: no se deja al usuario fuera.
                    // Cancelar o fallar deja el logo esperando; tocarlo vuelve a pedirla.
                    if (errorCode == BiometricPrompt.ERROR_NO_DEVICE_CREDENTIAL) bloqueada.value = false
                }
            },
        )
        // Dibuja detrás de las barras del sistema; Scaffold aplica los márgenes necesarios.
        enableEdgeToEdge()
        // Con bloqueo pero sin PIN en el teléfono no hay nada que proteger: no se fuerza la pantalla segura.
        aplicarPantallaSegura(window, privacidad.ocultarEnRecientes || (privacidad.bloqueo && dispositivoSeguro(this)))
        bloqueada.value = debeBloquear()
        PreferenciasApp.cargarTema(this)
        setContent {
            val modoTema by PreferenciasApp.tema.collectAsState()
            val oscuro = when (modoTema) {
                ModoTema.SISTEMA -> isSystemInDarkTheme()
                ModoTema.CLARO -> false
                ModoTema.OSCURO -> true
            }
            TemaFinanzas(oscuro = oscuro) {
                val sinAnimaciones = rememberAnimacionesDesactivadas()
                // `remember` (no `rememberSaveable`) + `EstadoSplashKren.yaMostrado` garantiza:
                // 1) 0 frames de parpadeo si las animaciones del sistema están desactivadas.
                // 2) No reinicia el splash si el usuario rota a mitad o después de la apertura.
                var mostrarSplash by remember {
                    // Bloqueada, el splash sale siempre: es donde se pide la huella.
                    val debeMostrar = (!sinAnimaciones && !EstadoSplashKren.yaMostrado) || bloqueada.value
                    EstadoSplashKren.yaMostrado = true
                    // Sin splash, la pantalla de abajo no tiene que esperar a nadie.
                    if (!debeMostrar) EstadoSplashKren.terminado = true
                    mutableStateOf(debeMostrar)
                }
                val estaBloqueada by bloqueada
                // Al volver tras la gracia, el logo se vuelve a armar y se detiene para pedir la huella.
                LaunchedEffect(estaBloqueada) { if (estaBloqueada) mostrarSplash = true }
                // Bloqueada, el splash se ve siempre: sin él quedaría una pantalla vacía sin salida.
                val splashVisible = mostrarSplash || estaBloqueada
                // Un solo lugar decide las barras: claras sobre el fondo oscuro del splash, y luego
                // según el tema de la app (un tema fijo distinto al del sistema también cuenta).
                LaunchedEffect(oscuro, splashVisible) {
                    val estilo = if (oscuro || splashVisible) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    }
                    enableEdgeToEdge(statusBarStyle = estilo, navigationBarStyle = estilo)
                }
                // Si se vuelve a bloquear mientras el splash se iba, otra vuelta del splash pide la huella.
                var vueltaSplash by remember { mutableIntStateOf(0) }
                // Guarda el estado de la app (pestaña, modo de entrada…) mientras está fuera por el bloqueo.
                val guardadorApp = rememberSaveableStateHolder()
                Box(modifier = Modifier.fillMaxSize()) {
                    // Bloqueada no se compone la app: ni sus diálogos ni sus hojas (ventanas aparte)
                    // quedan encima del splash, y TalkBack no tiene nada que leer debajo.
                    if (!estaBloqueada) {
                        // Mientras el splash se va, la app sube 12 dp y crece del 98.5 % a su tamaño.
                        Box(
                            Modifier.fillMaxSize().graphicsLayer {
                                val p = EstadoSplashKren.entradaApp
                                translationY = (1f - p) * 12.dp.toPx()
                                scaleX = 0.985f + 0.015f * p
                                scaleY = scaleX
                            },
                        ) {
                            guardadorApp.SaveableStateProvider("app") { ContenidoApp() }
                        }
                    }
                    if (splashVisible) {
                        key(vueltaSplash) {
                            SplashAnimadoKren(
                                onTerminar = { if (bloqueada.value) vueltaSplash++ else mostrarSplash = false },
                                bloqueada = { bloqueada.value },
                                onPedirDesbloqueo = ::pedirDesbloqueo,
                            )
                        }
                    }
                }
            }
        }
    }

    /** Los diálogos y la tinta del modo discreto nacen del último toque en esta ventana (las hojas son otra). */
    override fun dispatchTouchEvent(evento: MotionEvent): Boolean {
        UltimoToque.enPantalla = Offset(evento.rawX, evento.rawY)
        return super.dispatchTouchEvent(evento)
    }

    override fun onStart() {
        super.onStart()
        val desde = enSegundoPlanoDesde
        if (desde != 0L && SystemClock.elapsedRealtime() - desde > GRACIA_MS) desbloqueada = false
        enSegundoPlanoDesde = 0L
        bloqueada.value = debeBloquear()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        Accesos.recibir(intent)
    }

    override fun onStop() {
        super.onStop()
        if (isChangingConfigurations) return
        enSegundoPlanoDesde = SystemClock.elapsedRealtime()
        val app = applicationContext as FinanzasApp
        app.contenedor.alcance.launch {
            WidgetDisponible.actualizar(app, app.contenedor)
            Accesos.publicarAtajos(app)
        }
    }

    // Si el teléfono ya no tiene PIN, no se puede confirmar nada: no se deja al usuario fuera.
    private fun debeBloquear(): Boolean = privacidad.bloqueo && !desbloqueada && dispositivoSeguro(this)

    private fun desbloquear() {
        desbloqueada = true
        bloqueada.value = false
    }

    private fun pedirDesbloqueo() {
        // Con la Activity ya guardada (se fue al fondo) BiometricPrompt ignora la llamada sin avisar:
        // no se marca `autenticando` para que tocar el logo al volver la pida otra vez.
        if (autenticando || supportFragmentManager.isStateSaved) return
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            @Suppress("DEPRECATION")
            val intento = getSystemService(KeyguardManager::class.java)
                .createConfirmDeviceCredentialIntent(getString(R.string.app_name), getString(R.string.bloqueo_motivo))
            if (intento == null) {
                bloqueada.value = false
            } else {
                autenticando = true
                pedirCredencial.launch(intento)
            }
            return
        }
        autenticando = true
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(getString(R.string.app_name))
            .setSubtitle(getString(R.string.bloqueo_motivo))
            .setAllowedAuthenticators(autenticadoresDesbloqueo(Build.VERSION.SDK_INT))
            .build()
        promptDesbloqueo.authenticate(info)
    }

    companion object {
        /**
         * Vive lo que el proceso: sobrevive a girar la pantalla, no a que Android cierre la app.
         * Perfil la pone en `true` al activar el bloqueo (quien lo activa ya está dentro).
         */
        internal var desbloqueada = false
        private var enSegundoPlanoDesde = 0L

        /** Elegir un archivo de respaldo o abrir ajustes no debe volver a pedir el PIN. */
        private const val GRACIA_MS = 30_000L

        /**
         * Huella fuerte o PIN del teléfono. En Android 9 y 10 el sistema no acepta esa combinación
         * (BiometricPrompt lanza una excepción): ahí va la biometría débil, también con PIN.
         */
        internal fun autenticadoresDesbloqueo(sdk: Int): Int =
            if (sdk >= Build.VERSION_CODES.R) {
                Authenticators.BIOMETRIC_STRONG or Authenticators.DEVICE_CREDENTIAL
            } else {
                Authenticators.BIOMETRIC_WEAK or Authenticators.DEVICE_CREDENTIAL
            }
    }
}
