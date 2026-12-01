package io.github.joako601.finanzas.core.voz

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/** Micrófono para el final de un campo: alterna entre escuchar y detenerse. Nada si no hay dictado local. */
@Composable
fun BotonMicrofono(dictado: DictadoLocal, descripcion: String) {
    if (!dictado.disponible) return
    val escuchando = dictado.estado == EstadoDictado.ESCUCHANDO
    IconButton(onClick = dictado::alternar) {
        Icon(
            painterResource(R.drawable.ic_microfono),
            contentDescription = if (escuchando) stringResource(R.string.voz_detener) else descripcion,
            tint = if (escuchando) MaterialTheme.colorScheme.primary else LocalContentColor.current,
        )
    }
}

/**
 * Aviso suave según el estado del dictado; nada cuando está inactivo. Antes de pedir el
 * permiso explica que el audio se queda en el teléfono. [ejemplo] es una frase que sirve ahí.
 */
@Composable
fun AvisoDictado(dictado: DictadoLocal, ejemplo: String) {
    VibrarAlCambiar(dictado.estado, dictado.aciertos)
    if (dictado.estado == EstadoDictado.AVISO_PERMISO) {
        AlertDialog(
            onDismissRequest = dictado::descartar,
            title = { Text(stringResource(R.string.voz_aviso_titulo)) },
            text = { Text(stringResource(R.string.voz_aviso_texto)) },
            confirmButton = { TextButton(onClick = dictado::aceptarAviso) { Text(stringResource(R.string.voz_aviso_continuar)) } },
            dismissButton = { TextButton(onClick = dictado::descartar) { Text(stringResource(R.string.voz_aviso_ahora_no)) } },
        )
        return
    }
    // Sin respuesta en 3 s, "No te entendí" se recoge solo y vuelve el formulario.
    LaunchedEffect(dictado.estado) {
        if (dictado.estado == EstadoDictado.NO_TE_ENTENDI) {
            delay(3_000)
            dictado.descartar()
        }
    }
    val quieto = rememberSinAnimaciones()
    // Crece al aparecer y se encoge al irse, sea cual sea la razón; nunca de golpe.
    AnimatedContent(
        targetState = dictado.estado,
        contentKey = { vistaDe(it) },
        transitionSpec = {
            if (quieto) {
                fadeIn(tween(120)) togetherWith fadeOut(tween(120))
            } else {
                (fadeIn(tween(300)) + scaleIn(tween(300), initialScale = 0.92f)) togetherWith
                    (fadeOut(tween(220)) + scaleOut(tween(220), targetScale = 0.92f))
            }
        },
        label = "avisoDictado",
    ) { estado ->
        when (vistaDe(estado)) {
            Vista.NADA -> Box(Modifier.fillMaxWidth())
            Vista.ESCUCHA -> EscuchaViva(dictado, estado, ejemplo, quieto)
            Vista.TARJETA -> TarjetaAviso(dictado, estado)
        }
    }
}

private enum class Vista { NADA, ESCUCHA, TARJETA }

private fun vistaDe(estado: EstadoDictado) = when (estado) {
    EstadoDictado.INACTIVO, EstadoDictado.AVISO_PERMISO -> Vista.NADA
    EstadoDictado.ESCUCHANDO, EstadoDictado.PROCESANDO, EstadoDictado.NO_TE_ENTENDI -> Vista.ESCUCHA
    else -> Vista.TARJETA
}

/** Avisos de permiso o del idioma: misma tarjeta plana de la app, con "Entendido" para cerrarla. */
@Composable
private fun TarjetaAviso(dictado: DictadoLocal, estado: EstadoDictado) {
    val mensaje = when (estado) {
        EstadoDictado.SIN_MODELO -> R.string.voz_sin_modelo
        EstadoDictado.DESCARGANDO -> R.string.voz_descargando
        EstadoDictado.DESCARGA_PROGRAMADA -> R.string.voz_descarga_programada
        else -> R.string.voz_sin_permiso
    }
    Surface(
        modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(mensaje), style = MaterialTheme.typography.bodyMedium)
            if (estado == EstadoDictado.SIN_MODELO) {
                if (dictado.puedeDescargarModelo) {
                    TextButton(onClick = dictado::descargarModelo) { Text(stringResource(R.string.voz_descargar)) }
                } else {
                    Secundario(stringResource(R.string.voz_sin_modelo_ajustes))
                }
            }
            if (estado != EstadoDictado.DESCARGANDO) {
                TextButton(onClick = dictado::descartar) { Text(stringResource(R.string.voz_entendido)) }
            }
        }
    }
}

@Composable
private fun Secundario(texto: String) {
    Text(texto, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}
