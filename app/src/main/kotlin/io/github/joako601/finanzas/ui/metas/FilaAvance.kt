package io.github.joako601.finanzas.ui.metas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.joako601.finanzas.core.domain.dinero.Dinero
import io.github.joako601.finanzas.ui.componentes.TextoDiscreto
import io.github.joako601.finanzas.ui.componentes.TextoMontoAnimado
import io.github.joako601.finanzas.ui.componentes.enPantalla

/**
 * Lo que llevas y de cuánto, en un tope o una meta: "$572.00 · de $1,200.00". Si no caben juntos,
 * [detalle] baja de renglón. [grande] es la versión de la hoja de detalle, sin animar.
 */
@Composable
internal fun FilaAvance(monto: Dinero, detalle: String, color: Color, grande: Boolean = false) {
    val textos = MaterialTheme.typography
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(if (grande) 4.dp else 2.dp),
        itemVerticalAlignment = Alignment.Bottom,
    ) {
        if (grande) {
            TextoDiscreto(text = monto.enPantalla(), style = textos.headlineSmall.copy(fontFeatureSettings = "tnum"), color = color)
        } else {
            TextoMontoAnimado(monto = monto, style = textos.titleLarge, color = color)
        }
        TextoDiscreto(
            text = detalle,
            style = (if (grande) textos.bodyMedium else textos.bodySmall).copy(fontFeatureSettings = "tnum"),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
