package io.github.joako601.finanzas.core.voz

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.speech.ModelDownloadListener
import android.speech.RecognitionListener
import android.speech.RecognitionSupport
import android.speech.RecognitionSupportCallback
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.ChecksSdkIntAtLeast
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat

enum class EstadoDictado { INACTIVO, AVISO_PERMISO, ESCUCHANDO, PROCESANDO, SIN_MODELO, DESCARGANDO, DESCARGA_PROGRAMADA, SIN_PERMISO, NO_TE_ENTENDI }

/**
 * Dictado procesado solo en el teléfono (`createOnDeviceSpeechRecognizer`, Android 12+).
 * Nunca cae al reconocedor en la nube: sin modelo de español no graba y lo dice.
 * La app recibe solo el texto; no guarda audio ni frases y no escribe nada en logs.
 */
class DictadoLocal internal constructor(private val contexto: Context) {
    var estado by mutableStateOf(EstadoDictado.INACTIVO)
        internal set

    /** Lo que va entendiendo mientras hablas; solo se muestra, no se guarda. */
    var parcial by mutableStateOf("")
        private set

    /** Volumen de la voz de 0 a 1, para que se vea que el micrófono te oye. */
    var nivel by mutableFloatStateOf(0f)
        private set

    /** Cuántas veces el dictado llenó algo: sube solo cuando se entendió, no al cancelar. */
    var aciertos by mutableIntStateOf(0)
        private set

    /** En Android 11 o menos, o sin reconocedor en el teléfono, el micrófono ni se muestra. */
    val disponible: Boolean = dictadoDisponible(contexto)

    /** Android 13+ deja pedir la descarga del modelo desde la app. */
    @get:ChecksSdkIntAtLeast(api = Build.VERSION_CODES.TIRAMISU)
    val puedeDescargarModelo: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    internal var onTexto: (String) -> Boolean = { true }
    internal var pedirPermiso: () -> Unit = {}
    private var reconocedor: SpeechRecognizer? = null

    /** El español que ofrece el reconocedor del teléfono; se usa igual para escuchar y para descargar. */
    private var idioma = IDIOMA

    /** Toque al micrófono: si ya escucha, se detiene; si falta permiso, primero el aviso. */
    fun alternar() {
        if (!disponible) return
        when {
            // Tocar mientras escucha = "ya terminé": procesa lo dicho en lugar de tirarlo.
            estado == EstadoDictado.ESCUCHANDO -> {
                reconocedor?.stopListening()
                estado = EstadoDictado.PROCESANDO
            }
            estado == EstadoDictado.PROCESANDO -> Unit
            !tienePermiso() -> estado = EstadoDictado.AVISO_PERMISO
            else -> iniciar()
        }
    }

    fun aceptarAviso() {
        estado = EstadoDictado.INACTIVO
        pedirPermiso()
    }

    fun descartar() {
        if (estado != EstadoDictado.ESCUCHANDO) estado = EstadoDictado.INACTIVO
    }

    internal fun permisoRespondido(concedido: Boolean) {
        if (concedido) iniciar() else estado = EstadoDictado.SIN_PERMISO
    }

    fun descargarModelo() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        estado = EstadoDictado.DESCARGANDO
        descargar(obtenerReconocedor())
    }

    /** Deja de escuchar sin procesar lo dicho y quita el aviso. */
    fun cancelar() {
        reconocedor?.cancel()
        parcial = ""
        nivel = 0f
        estado = EstadoDictado.INACTIVO
    }

    internal fun liberar() {
        reconocedor?.destroy()
        reconocedor = null
    }

    /** Solo en compilaciones debug y solo códigos e idiomas: nunca el texto dictado. */
    private inline fun diagnostico(mensaje: () -> String) {
        if (contexto.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0) Log.d("Dictado", mensaje())
    }

    private fun tienePermiso() =
        ContextCompat.checkSelfPermission(contexto, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    @RequiresApi(Build.VERSION_CODES.S)
    private fun obtenerReconocedor(): SpeechRecognizer =
        reconocedor ?: SpeechRecognizer.createOnDeviceSpeechRecognizer(contexto).also {
            it.setRecognitionListener(Escucha())
            reconocedor = it
        }

    private fun iniciar() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val r = obtenerReconocedor()
        parcial = ""
        estado = EstadoDictado.ESCUCHANDO
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            // Sin forma de preguntar por el modelo: si falta, onError avisa con LANGUAGE_UNAVAILABLE.
            r.startListening(intento(IDIOMA))
            return
        }
        r.checkRecognitionSupport(
            intento(IDIOMA),
            ContextCompat.getMainExecutor(contexto),
            object : RecognitionSupportCallback {
                override fun onSupportResult(soporte: RecognitionSupport) {
                    diagnostico {
                        "soporte instalados=${soporte.installedOnDeviceLanguages} pendientes=${soporte.pendingOnDeviceLanguages} " +
                            "posibles=${soporte.supportedOnDeviceLanguages} enLinea=${soporte.onlineLanguages}"
                    }
                    if (estado != EstadoDictado.ESCUCHANDO) return
                    // No todos ofrecen es-MX (el S24 FE solo trae es-US y es-ES): se usa el español
                    // más cercano que haya, instalado o por descargar. Si falta, onError avisa con LANGUAGE_*.
                    idioma = elegirIdioma(soporte.installedOnDeviceLanguages)
                        ?: elegirIdioma(soporte.pendingOnDeviceLanguages + soporte.supportedOnDeviceLanguages)
                        ?: IDIOMA
                    r.startListening(intento(idioma))
                }

                override fun onError(error: Int) {
                    diagnostico { "soporte error=$error" }
                    if (estado == EstadoDictado.ESCUCHANDO) r.startListening(intento(idioma))
                }
            },
        )
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun descargar(r: SpeechRecognizer) {
        val listo = { estado = EstadoDictado.INACTIVO }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            r.triggerModelDownload(
                intento(idioma),
                ContextCompat.getMainExecutor(contexto),
                object : ModelDownloadListener {
                    override fun onProgress(completedPercent: Int) {
                        estado = EstadoDictado.DESCARGANDO
                    }
                    override fun onSuccess() = listo()

                    // El sistema decide cuándo bajarlo (suele esperar Wi-Fi); se avisa en vez de callar.
                    override fun onScheduled() {
                        diagnostico { "descarga programada" }
                        estado = EstadoDictado.DESCARGA_PROGRAMADA
                    }
                    override fun onError(error: Int) {
                        diagnostico { "descarga error=$error" }
                        estado = EstadoDictado.SIN_MODELO
                    }
                },
            )
        } else {
            // Android 13: el sistema muestra su propio aviso de descarga.
            r.triggerModelDownload(intento(idioma))
            listo()
        }
    }

    private inner class Escucha : RecognitionListener {
        override fun onResults(resultados: Bundle?) {
            parcial = ""
            nivel = 0f
            val texto = resultados?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.trim()
            if (texto.isNullOrEmpty()) {
                estado = EstadoDictado.NO_TE_ENTENDI
            } else {
                val entendido = onTexto(texto)
                if (entendido) aciertos++
                estado = if (entendido) EstadoDictado.INACTIVO else EstadoDictado.NO_TE_ENTENDI
            }
        }

        override fun onError(error: Int) {
            diagnostico { "escucha error=$error" }
            parcial = ""
            nivel = 0f
            if (estado != EstadoDictado.ESCUCHANDO && estado != EstadoDictado.PROCESANDO) return
            estado = when (error) {
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> EstadoDictado.SIN_PERMISO
                SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED,
                SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE -> EstadoDictado.SIN_MODELO
                else -> EstadoDictado.NO_TE_ENTENDI
            }
        }

        override fun onReadyForSpeech(params: Bundle?) = Unit
        override fun onBeginningOfSpeech() = Unit
        override fun onRmsChanged(rmsdB: Float) {
            // El reconocedor da de -2 a 10 dB, más o menos.
            nivel = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
        }
        override fun onBufferReceived(buffer: ByteArray?) = Unit
        override fun onEndOfSpeech() {
            nivel = 0f
            if (estado == EstadoDictado.ESCUCHANDO) estado = EstadoDictado.PROCESANDO
        }
        override fun onPartialResults(parciales: Bundle?) {
            parciales?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.let { parcial = it }
        }
        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }

    private companion object {
        const val IDIOMA = "es-MX"

        fun intento(idioma: String) = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, idioma)
            .putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            .putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
    }
}

/** Si el teléfono puede dictar sin red (Android 12+ con reconocedor propio); sin él no se ofrece la voz. */
fun dictadoDisponible(contexto: Context): Boolean =
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && SpeechRecognizer.isOnDeviceRecognitionAvailable(contexto)

/** Prefiere es-MX; luego es-US (el más cercano al de México); luego cualquier español (es-ES…). */
internal fun elegirIdioma(idiomas: List<String>): String? =
    idiomas.firstOrNull { it.equals("es-MX", ignoreCase = true) }
        ?: idiomas.firstOrNull { it.equals("es-US", ignoreCase = true) }
        ?: idiomas.firstOrNull { it.startsWith("es-", ignoreCase = true) || it.equals("es", ignoreCase = true) }

/** [onTexto] recibe lo dictado y devuelve `false` si no le sirvió: entonces se muestra "No te entendí". */
@Composable
fun rememberDictadoLocal(onTexto: (String) -> Boolean): DictadoLocal {
    val contexto = LocalContext.current
    val dictado = remember { DictadoLocal(contexto.applicationContext) }
    val alRecibir by rememberUpdatedState(onTexto)
    val permiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        dictado.permisoRespondido(it)
    }
    dictado.onTexto = { alRecibir(it) }
    dictado.pedirPermiso = { permiso.launch(Manifest.permission.RECORD_AUDIO) }
    DisposableEffect(dictado) {
        onDispose {
            dictado.cancelar()
            dictado.liberar()
        }
    }
    return dictado
}
