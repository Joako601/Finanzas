package io.github.joako601.finanzas.nube.red

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.core.graphics.get
import coil3.compose.AsyncImage
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import io.github.joako601.finanzas.nube.R

/**
 * Foto de la cuenta como [ImageBitmap] para el Perfil de `:app`, que no depende de Coil.
 * Solo acepta `https`; ante cualquier falla devuelve `null`. Coil la guarda en caché.
 */
suspend fun descargarImagen(context: Context, url: String): ImageBitmap? {
    if (!url.startsWith("https://")) return null
    val resultado = context.imageLoader.execute(ImageRequest.Builder(context).data(url).build())
    return (resultado as? SuccessResult)?.image?.toBitmap()?.asImageBitmap()
}

/** Olvida las imágenes descargadas: las del catálogo y la foto de la cuenta. Hace E/S de disco. */
internal fun borrarImagenes(context: Context) {
    context.imageLoader.memoryCache?.clear()
    context.imageLoader.diskCache?.clear()
}

/**
 * Imagen remota con respaldo: mientras carga queda el fondo suave y, si falla, un ícono de
 * "imagen no disponible". Es decorativa: el texto de al lado ya dice qué es.
 *
 * Se ve completa (sin recortar) aunque el espacio tenga otra proporción; lo que sobra se
 * pinta con el color de la esquina de la imagen para que no se note el borde.
 */
@Composable
internal fun ImagenRemota(url: String, modifier: Modifier = Modifier) {
    var fallo by remember(url) { mutableStateOf(!url.startsWith("https://")) }
    var fondo by remember(url) { mutableStateOf<Color?>(null) }
    Box(
        modifier = modifier.background(fondo ?: MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        if (fallo) {
            Icon(
                painter = painterResource(R.drawable.ic_imagen_no_disponible),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            val context = LocalContext.current
            AsyncImage(
                // Sin bitmap de hardware: hay que leer el pixel de la esquina para el fondo.
                model = remember(url) { ImageRequest.Builder(context).data(url).allowHardware(false).build() },
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.matchParentSize(),
                onSuccess = { fondo = Color(it.result.image.toBitmap()[0, 0]) },
                onError = { fallo = true },
            )
        }
    }
}
