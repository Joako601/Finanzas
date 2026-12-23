package io.github.joako601.finanzas.ui.perfil

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.joako601.finanzas.R
import io.github.joako601.finanzas.recordatorios.dispararProgramadorAvisos
import io.github.joako601.finanzas.recordatorios.abrirAjustesDeAvisos
import io.github.joako601.finanzas.ui.tarjetas.recordarAvisos
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.material3.FilterChip
import androidx.compose.foundation.layout.FlowRow
import io.github.joako601.finanzas.core.ui.BotonPrincipal

/** Activar los avisos y elegir a qué hora llegan; al cambiar la hora se reprograma la alarma. */
@Composable
internal fun ContenidoAvisos() {
    val contexto = LocalContext.current
    val avisos = recordarAvisos()
    val preferencias = remember { PreferenciasApp(contexto) }
    var horaDia by remember { mutableIntStateOf(preferencias.horaDia) }
    var horaNoche by remember { mutableIntStateOf(preferencias.horaNoche) }

    Grupo(titulo = null) {
    Text(
        stringResource(if (avisos.activos) R.string.avisos_estado_activos else R.string.avisos_estado_inactivos),
        style = MaterialTheme.typography.bodyMedium,
    )
    if (avisos.activos) {
        TextButton(onClick = { abrirAjustesDeAvisos(contexto) }, modifier = Modifier.heightIn(min = 48.dp)) {
            Text(stringResource(R.string.perfil_abrir_ajustes_avisos))
        }
    } else {
        BotonPrincipal(
            texto = stringResource(if (avisos.abreAjustes) R.string.activar_avisos_abrir_ajustes else R.string.activar_avisos_boton),
            onClick = avisos.activar,
        )
    }
    }
    Grupo(R.string.avisos_hora_dia) {
        Text(stringResource(R.string.avisos_hora_dia_ayuda), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        SelectorHora(HORAS_DIA, horaDia) {
            horaDia = it
            preferencias.horaDia = it
            dispararProgramadorAvisos(contexto)
        }
    }
    Grupo(R.string.avisos_hora_noche) {
        Text(stringResource(R.string.avisos_hora_noche_ayuda), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        SelectorHora(HORAS_NOCHE, horaNoche) {
            horaNoche = it
            preferencias.horaNoche = it
            dispararProgramadorAvisos(contexto)
        }
    }

}

@Composable
private fun SelectorHora(opciones: List<Int>, elegida: Int, onElegir: (Int) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        opciones.forEach { hora ->
            FilterChip(
                selected = hora == elegida,
                onClick = { onElegir(hora) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                ),
                label = { Text(stringResource(R.string.avisos_hora, hora), style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum")) },
            )
        }
    }
}
