package io.github.joako601.finanzas.ui.perfil

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

@Composable
internal fun FilaInterruptor(
    @StringRes titulo: Int,
    @StringRes texto: Int,
    activo: Boolean,
    habilitado: Boolean = true,
    onCambiar: (Boolean) -> Unit,
) = FilaInterruptor(stringResource(titulo), stringResource(texto), activo, habilitado, onCambiar)

/** Toda la fila es el interruptor (≥ 56 dp), como en Ajustes de Android. */
@Composable
internal fun FilaInterruptor(
    titulo: String,
    texto: String,
    activo: Boolean,
    habilitado: Boolean = true,
    onCambiar: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .toggleable(value = activo, enabled = habilitado, role = Role.Switch, onValueChange = onCambiar)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(titulo, style = MaterialTheme.typography.bodyLarge)
            Text(
                texto,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = activo, onCheckedChange = null, enabled = habilitado)
    }
}
