package io.github.joako601.finanzas.ui.componentes

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** Título de una sección, sobre su tarjeta. Gris: la tinta es para lo que va adentro. */
@Composable
fun TituloSeccion(texto: String, modifier: Modifier = Modifier) {
    Text(
        text = texto,
        style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.semantics { heading() },
    )
}

/**
 * Acción de texto alineada con lo que tiene arriba. El botón de Material agrega margen a los lados y
 * centra los textos cortos en 58 dp; aquí el texto empieza en la misma línea que el resto de la tarjeta.
 */
@Composable
fun AccionTexto(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    habilitado: Boolean = true,
    color: Color = Color.Unspecified,
) {
    TextButton(
        onClick = onClick,
        enabled = habilitado,
        colors = ButtonDefaults.textButtonColors(contentColor = color),
        contentPadding = PaddingValues(0.dp),
        // Cualquier mínimo propio reemplaza los 58 dp de Material; el toque sigue midiendo 48.
        modifier = modifier.defaultMinSize(minWidth = 1.dp),
    ) {
        Text(texto)
    }
}
