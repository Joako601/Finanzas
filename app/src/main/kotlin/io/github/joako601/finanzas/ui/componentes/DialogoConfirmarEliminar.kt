package io.github.joako601.finanzas.ui.componentes

import io.github.joako601.finanzas.nube.componentes.llegaDelDedo
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.joako601.finanzas.R

/** "¿Eliminar…?" con el botón en rojo. Mientras [trabajando], no se puede cerrar ni repetir. */
@Composable
fun DialogoConfirmarEliminar(
    titulo: String,
    texto: String,
    onConfirmar: () -> Unit,
    onCancelar: () -> Unit,
    trabajando: Boolean = false,
    errorAlGuardar: Boolean = false,
) {
    AlertDialog(
        modifier = Modifier.llegaDelDedo(),
        onDismissRequest = { if (!trabajando) onCancelar() },
        title = { Text(titulo) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TextoDiscreto(texto, style = MaterialTheme.typography.bodyMedium)
                ErrorAlGuardar(errorAlGuardar)
            }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirmar,
                enabled = !trabajando,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) { Text(stringResource(R.string.eliminar)) }
        },
        dismissButton = {
            TextButton(onClick = onCancelar, enabled = !trabajando) { Text(stringResource(R.string.cancelar)) }
        },
    )
}
