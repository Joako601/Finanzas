package io.github.joako601.finanzas.ui.movimientos

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.joako601.finanzas.R
import io.github.joako601.finanzas.nube.componentes.toqueTactil
import io.github.joako601.finanzas.core.voz.R as RVoz

/**
 * El "+" de Inicio abre la hoja de registro en un toque. Si el teléfono puede dictar sin
 * red, encima va un botón chico de micrófono que abre la hoja escuchando.
 */
@Composable
internal fun BotonRegistrar(onEscribir: () -> Unit, onPorVoz: (() -> Unit)?) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (onPorVoz != null) BotonVoz(onPorVoz)
        FloatingActionButton(onClick = onEscribir, shape = CircleShape) {
            Icon(painterResource(R.drawable.ic_agregar), contentDescription = stringResource(R.string.registrar))
        }
    }
}

/** Circular, claro y con borde fino (Tinta & Papel): secundario frente al "+". 48 dp de toque. */
@Composable
private fun BotonVoz(onClick: () -> Unit) {
    val interaccion = remember { MutableInteractionSource() }
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .size(48.dp)
            .toqueTactil(interaccion)
            .clickable(interactionSource = interaccion, indication = null, role = Role.Button, onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                painterResource(RVoz.drawable.ic_microfono),
                contentDescription = stringResource(R.string.registrar_por_voz),
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}
