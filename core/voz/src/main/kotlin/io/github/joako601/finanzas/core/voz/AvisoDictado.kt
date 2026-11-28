package io.github.joako601.finanzas.core.voz

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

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
    val mensaje = when (dictado.estado) {
        EstadoDictado.INACTIVO, EstadoDictado.AVISO_PERMISO -> return
        EstadoDictado.ESCUCHANDO -> R.string.voz_escuchando
        EstadoDictado.PROCESANDO -> R.string.voz_procesando
        EstadoDictado.SIN_MODELO -> R.string.voz_sin_modelo
        EstadoDictado.DESCARGANDO -> R.string.voz_descargando
        EstadoDictado.DESCARGA_PROGRAMADA -> R.string.voz_descarga_programada
        EstadoDictado.SIN_PERMISO -> R.string.voz_sin_permiso
        EstadoDictado.NO_TE_ENTENDI -> R.string.voz_no_te_entendi
    }
    // Misma tarjeta plana de la app: borde 1 dp, radio 20 dp, padding 20 dp.
    Surface(
        modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(mensaje), style = MaterialTheme.typography.bodyMedium)
            when (dictado.estado) {
                EstadoDictado.ESCUCHANDO -> {
                    // La barra sigue el volumen: si se mueve, el micrófono te está oyendo.
                    LinearProgressIndicator(progress = { dictado.nivel }, modifier = Modifier.fillMaxWidth(), drawStopIndicator = {})
                    if (dictado.parcial.isBlank()) Secundario(ejemplo) else Text("“${dictado.parcial}”", style = MaterialTheme.typography.bodyLarge)
                    Secundario(stringResource(R.string.voz_como_terminar))
                }
                EstadoDictado.PROCESANDO -> LinearProgressIndicator(Modifier.fillMaxWidth())
                EstadoDictado.SIN_MODELO ->
                    if (dictado.puedeDescargarModelo) {
                        TextButton(onClick = dictado::descargarModelo) { Text(stringResource(R.string.voz_descargar)) }
                    } else {
                        Secundario(stringResource(R.string.voz_sin_modelo_ajustes))
                    }
                else -> Unit
            }
        }
    }
}

@Composable
private fun Secundario(texto: String) {
    Text(texto, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}
