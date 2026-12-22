package io.github.joako601.finanzas.ui.escaneo

import android.app.Activity
import android.content.Context
import android.content.pm.ApplicationInfo
import android.util.Log
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.android.gms.tasks.Task
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import io.github.joako601.finanzas.core.domain.escaneo.Fragmento
import java.io.File
import java.net.URI
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

/** Lo que salió de una foto: los renglones con su posición y el QR si había uno. */
class Lectura(val fragmentos: List<Fragmento>, val qr: String?)

/** [abrir] lanza el escáner; [fallo] dice si el último intento no sirvió. */
class Escaner(val abrir: () -> Unit, val fallo: Boolean)

/**
 * Abre el escáner de documentos de Google (Play Services; no pide permiso de cámara) y lee
 * la foto en el teléfono: texto con ML Kit y, si hay, el QR de la factura. Nada sale del
 * teléfono (D-029). [onLeido] devuelve `false` si la foto no traía nada que usar.
 */
@Composable
fun rememberEscaner(
    onLeido: (Lectura) -> Boolean,
    viewModel: EscaneoViewModel = viewModel(factory = EscaneoViewModel.Fabrica),
): Escaner {
    val contexto = LocalContext.current
    val actividad = LocalActivity.current
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val leido by rememberUpdatedState(onLeido)
    LaunchedEffect(estado.lectura) {
        estado.lectura?.let { viewModel.entregada(sirvio = leido(it)) }
    }
    DisposableEffect(Unit) {
        // Girar también desmonta la hoja, pero ahí la lectura debe seguir.
        onDispose { if (actividad?.isChangingConfigurations != true) viewModel.descartar() }
    }
    val lanzador = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { r ->
        val imagen = GmsDocumentScanningResult.fromActivityResultIntent(r.data)?.pages?.firstOrNull()?.imageUri
        // Cancelar el escáner no es un error.
        if (r.resultCode != Activity.RESULT_OK || imagen == null) return@rememberLauncherForActivityResult
        viewModel.leer(imagen.toString())
    }
    val abrir: () -> Unit = remember(actividad) {
        {
            val opciones = GmsDocumentScannerOptions.Builder()
                .setPageLimit(1)
                // Desde la galería entran las capturas de un comprobante SPEI.
                .setGalleryImportAllowed(true)
                .setResultFormats(GmsDocumentScannerOptions.RESULT_FORMAT_JPEG)
                .setScannerMode(GmsDocumentScannerOptions.SCANNER_MODE_BASE_WITH_FILTER)
                .build()
            if (actividad == null) {
                viewModel.fallar()
            } else {
                GmsDocumentScanning.getClient(opciones).getStartScanIntent(actividad)
                    .addOnSuccessListener { lanzador.launch(IntentSenderRequest.Builder(it).build()) }
                    // Sin Play Services o con el módulo aún descargándose.
                    .addOnFailureListener { registrar(contexto) { "No abrió el escáner: $it" }; viewModel.fallar() }
            }
        }
    }
    return Escaner(abrir, estado.fallo)
}

/** Lee la foto de [uri] y la borra; si no se puede leer, lo registra y lanza el error. */
internal suspend fun leer(contexto: Context, uri: String): Lectura = try {
    leerConMlKit(contexto, uri)
} catch (e: Exception) {
    registrar(contexto) { "No se pudo leer: $e" }
    throw e
} finally {
    borrarFoto(contexto.cacheDir, uri)
}

/**
 * Borra la foto que el escáner dejó en [cache]: ya leída, solo es un ticket con datos personales.
 * Solo esa y no la carpeta, porque la siguiente foto puede haber llegado mientras se cancelaba
 * esta lectura. Nunca toca algo fuera de [cache].
 */
internal fun borrarFoto(cache: File, uri: String) {
    if (!uri.startsWith("file:")) return
    val foto = File(URI(uri).path).canonicalFile
    if (foto.startsWith(cache.canonicalFile)) foto.delete()
}

/** Las que quedaron de una lectura interrumpida o de versiones que no las borraban. */
internal fun borrarFotosDelEscaner(cache: File) {
    // shortcut: el nombre de la carpeta lo pone ML Kit; revisarlo al subir la versión del escáner.
    File(cache, "mlkit_docscan_ui_client").deleteRecursively()
}

private suspend fun leerConMlKit(contexto: Context, uri: String): Lectura {
    val imagen = InputImage.fromFilePath(contexto, uri.toUri())
    val texto = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS).use { it.process(imagen).esperar() }
    val soloQr = BarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_QR_CODE).build()
    val qr = BarcodeScanning.getClient(soloQr).use { it.process(imagen).esperar() }.firstOrNull()?.rawValue
    val fragmentos = texto.textBlocks.flatMap { it.lines }.mapNotNull { linea ->
        linea.boundingBox?.let { Fragmento(linea.text, it.top, it.bottom, it.left) }
    }
    // shortcut: log del texto leído para juntar ejemplos reales; quitar al terminar la calibración.
    registrar(contexto) { fragmentos.joinToString("\n") { "${it.arriba},${it.abajo},${it.izquierda}|${it.texto}" } + "\nQR|$qr" }
    return Lectura(fragmentos, qr)
}

/** Solo en builds de depuración: los tickets traen datos personales. */
private fun registrar(contexto: Context, mensaje: () -> String) {
    if (contexto.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0) {
        // Logcat corta los mensajes largos: se manda por renglones.
        mensaje().lineSequence().forEach { Log.d("Escaneo", it) }
    }
}

private suspend fun <T> Task<T>.esperar(): T = suspendCancellableCoroutine { c ->
    addOnSuccessListener { c.resume(it) }
    addOnFailureListener { c.resumeWithException(it) }
}
