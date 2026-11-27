package io.github.joako601.finanzas.nube.voz

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.speech.ModelDownloadListener
import android.speech.RecognitionListener
import android.speech.RecognitionSupport
import android.speech.RecognitionSupportCallback
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.ChecksSdkIntAtLeast
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat

enum class EstadoDictado { INACTIVO, AVISO_PERMISO, ESCUCHANDO, SIN_MODELO, DESCARGANDO, SIN_PERMISO, NO_TE_ENTENDI }

/**
 * Dictado procesado solo en el teléfono (`createOnDeviceSpeechRecognizer`, Android 12+).
 * Nunca cae al reconocedor en la nube: sin modelo de español no graba y lo dice.
 * La app recibe solo el texto; no guarda audio ni frases y no escribe nada en logs.
 */
class DictadoLocal internal constructor(private val contexto: Context) {
    var estado by mutableStateOf(EstadoDictado.INACTIVO)
        internal set

    /** En Android 11 o menos, o sin reconocedor en el teléfono, el micrófono ni se muestra. */
    val disponible: Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && SpeechRecognizer.isOnDeviceRecognitionAvailable(contexto)

    /** Android 13+ deja pedir la descarga del modelo desde la app. */
    @get:ChecksSdkIntAtLeast(api = Build.VERSION_CODES.TIRAMISU)
    val puedeDescargarModelo: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    internal var onTexto: (String) -> Unit = {}
    internal var pedirPermiso: () -> Unit = {}
    private var reconocedor: SpeechRecognizer? = null

    /** Toque al micrófono: si ya escucha, se detiene; si falta permiso, primero el aviso. */
    fun alternar() {
        if (!disponible) return
        when {
            estado == EstadoDictado.ESCUCHANDO -> cancelar()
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

    internal fun cancelar() {
        reconocedor?.cancel()
        estado = EstadoDictado.INACTIVO
    }

    internal fun liberar() {
        reconocedor?.destroy()
        reconocedor = null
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
                    if (estado != EstadoDictado.ESCUCHANDO) return
                    val idioma = elegirIdioma(soporte.installedOnDeviceLanguages)
                    if (idioma == null) estado = EstadoDictado.SIN_MODELO else r.startListening(intento(idioma))
                }

                override fun onError(error: Int) {
                    if (estado == EstadoDictado.ESCUCHANDO) estado = EstadoDictado.SIN_MODELO
                }
            },
        )
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun descargar(r: SpeechRecognizer) {
        val listo = { estado = EstadoDictado.INACTIVO }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            r.triggerModelDownload(
                intento(IDIOMA),
                ContextCompat.getMainExecutor(contexto),
                object : ModelDownloadListener {
                    override fun onProgress(completedPercent: Int) = Unit
                    override fun onSuccess() = listo()
                    override fun onScheduled() = listo()
                    override fun onError(error: Int) {
                        estado = EstadoDictado.SIN_MODELO
                    }
                },
            )
        } else {
            // Android 13: el sistema muestra su propio aviso de descarga.
            r.triggerModelDownload(intento(IDIOMA))
            listo()
        }
    }

    private inner class Escucha : RecognitionListener {
        override fun onResults(resultados: Bundle?) {
            val texto = resultados?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.trim()
            if (texto.isNullOrEmpty()) {
                estado = EstadoDictado.NO_TE_ENTENDI
            } else {
                estado = EstadoDictado.INACTIVO
                onTexto(texto)
            }
        }

        override fun onError(error: Int) {
            if (estado != EstadoDictado.ESCUCHANDO) return
            estado = when (error) {
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> EstadoDictado.SIN_PERMISO
                SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED,
                SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE -> EstadoDictado.SIN_MODELO
                else -> EstadoDictado.NO_TE_ENTENDI
            }
        }

        override fun onReadyForSpeech(params: Bundle?) = Unit
        override fun onBeginningOfSpeech() = Unit
        override fun onRmsChanged(rmsdB: Float) = Unit
        override fun onBufferReceived(buffer: ByteArray?) = Unit
        override fun onEndOfSpeech() = Unit
        override fun onPartialResults(parciales: Bundle?) = Unit
        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }

    private companion object {
        const val IDIOMA = "es-MX"

        fun intento(idioma: String) = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, idioma)
            .putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            .putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
    }
}

/** Prefiere es-MX; si no está, cualquier español ya descargado (es-US, es-ES…). */
internal fun elegirIdioma(instalados: List<String>): String? =
    instalados.firstOrNull { it.equals("es-MX", ignoreCase = true) }
        ?: instalados.firstOrNull { it.startsWith("es", ignoreCase = true) }

@Composable
fun rememberDictadoLocal(onTexto: (String) -> Unit): DictadoLocal {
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
