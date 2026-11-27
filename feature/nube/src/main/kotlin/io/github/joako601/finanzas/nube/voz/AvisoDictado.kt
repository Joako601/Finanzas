package io.github.joako601.finanzas.nube.voz

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import io.github.joako601.finanzas.nube.R
import io.github.joako601.finanzas.nube.mercado.Tarjeta
import io.github.joako601.finanzas.nube.mercado.TextoSecundario

/** Aviso suave bajo el buscador según el estado del dictado; nada cuando está inactivo. */
@Composable
fun AvisoDictado(dictado: DictadoLocal) {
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
        EstadoDictado.SIN_MODELO -> R.string.voz_sin_modelo
        EstadoDictado.DESCARGANDO -> R.string.voz_descargando
        EstadoDictado.SIN_PERMISO -> R.string.voz_sin_permiso
        EstadoDictado.NO_TE_ENTENDI -> R.string.voz_no_te_entendi
    }
    Tarjeta(Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
        Text(stringResource(mensaje), style = MaterialTheme.typography.bodyMedium)
        when (dictado.estado) {
            EstadoDictado.ESCUCHANDO -> TextoSecundario(stringResource(R.string.voz_ejemplo))
            EstadoDictado.SIN_MODELO ->
                if (dictado.puedeDescargarModelo) {
                    TextButton(onClick = dictado::descargarModelo) { Text(stringResource(R.string.voz_descargar)) }
                } else {
                    TextoSecundario(stringResource(R.string.voz_sin_modelo_ajustes))
                }
            else -> Unit
        }
    }
}
