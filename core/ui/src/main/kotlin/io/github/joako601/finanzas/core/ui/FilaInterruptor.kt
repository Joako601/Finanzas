package io.github.joako601.finanzas.core.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

/** Tamaño del interruptor respecto al de Material (52 × 32): queda en 44 × 27. */
private const val ESCALA = 0.84f

/**
 * La única fila con interruptor de Kren. El interruptor se centra con toda la fila y el aire es
 * igual arriba y abajo. Toda la fila es el control, así que el toque sigue midiendo ≥ 56 dp
 * aunque el interruptor se vea más chico.
 */
@Composable
fun FilaInterruptor(
    titulo: String,
    texto: String?,
    activo: Boolean,
    habilitado: Boolean = true,
    onCambiar: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = activo, enabled = habilitado, role = Role.Switch, onValueChange = onCambiar)
            .padding(vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(titulo, style = MaterialTheme.typography.titleMedium)
            if (texto != null) {
                Text(texto, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Box(Modifier.size(52.dp * ESCALA, 32.dp * ESCALA), contentAlignment = Alignment.Center) {
            Switch(
                checked = activo,
                onCheckedChange = null,
                enabled = habilitado,
                modifier = Modifier.requiredSize(52.dp, 32.dp).scale(ESCALA),
                // Apagado en gris: con el contorno en tinta pesaba igual que encendido.
                colors = SwitchDefaults.colors(
                    uncheckedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            )
        }
    }
}
