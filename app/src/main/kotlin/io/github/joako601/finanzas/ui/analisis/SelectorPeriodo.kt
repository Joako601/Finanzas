package io.github.joako601.finanzas.ui.analisis

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import io.github.joako601.finanzas.R
import io.github.joako601.finanzas.core.domain.analisis.PeriodoAnalisis
import io.github.joako601.finanzas.core.ui.SelectorSegmentadoSeda
import io.github.joako601.finanzas.ui.formatoMes
import io.github.joako601.finanzas.ui.formatoMesEnFrase
import kotlinx.datetime.LocalDate

/** Control segmentado del periodo ("Hoy" | "Quincena" | "Mes" | "3 meses") con área táctil >= 48 dp. */
@Composable
internal fun SelectorPeriodoAnalisis(
    seleccionado: PeriodoAnalisis,
    onSeleccionar: (PeriodoAnalisis) -> Unit,
) {
    SelectorSegmentadoSeda(
        opciones = PeriodoAnalisis.entries,
        seleccionada = seleccionado,
        etiqueta = { opcion ->
            stringResource(
                when (opcion) {
                    PeriodoAnalisis.HOY -> R.string.analisis_periodo_hoy
                    PeriodoAnalisis.QUINCENA -> R.string.analisis_periodo_quincena
                    PeriodoAnalisis.MES -> R.string.analisis_periodo_mes
                    PeriodoAnalisis.TRES_MESES -> R.string.analisis_periodo_3_meses
                },
            )
        },
        onSeleccionar = onSeleccionar,
    )
}

/** "‹ Noviembre 2026 ›" o "‹ 1.ª quincena de noviembre 2026 ›": no pasa del periodo actual. */
@Composable
internal fun SelectorMes(periodo: PeriodoAnalisis, desde: LocalDate, puedeAvanzar: Boolean, onMover: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { onMover(-1) }) {
            Icon(
                painterResource(R.drawable.ic_flecha_derecha),
                contentDescription = stringResource(R.string.analisis_periodo_anterior),
                modifier = Modifier.rotate(180f),
            )
        }
        Text(
            text = if (periodo == PeriodoAnalisis.QUINCENA) {
                stringResource(R.string.analisis_quincena_de, if (desde.day == 1) 1 else 2, desde.formatoMesEnFrase(), desde.year)
            } else {
                "${desde.formatoMes()} ${desde.year}"
            },
            style = MaterialTheme.typography.titleSmall,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite },
        )
        IconButton(onClick = { onMover(1) }, enabled = puedeAvanzar) {
            Icon(painterResource(R.drawable.ic_flecha_derecha), contentDescription = stringResource(R.string.analisis_periodo_siguiente))
        }
    }
}
