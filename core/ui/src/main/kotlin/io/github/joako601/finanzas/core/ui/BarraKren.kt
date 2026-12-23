package io.github.joako601.finanzas.core.ui

import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/**
 * La única barra superior de Kren: título de 22 sp, igual en las cinco pestañas y en las
 * subpantallas, para que no salte al cambiar. El tamaño de 34 sp se reserva para el dinero.
 * Sin [volver], el título empieza a 20 dp, la misma línea que las tarjetas de [PaginaKren].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BarraKren(titulo: String, volver: (@Composable () -> Unit)? = null, acciones: @Composable RowScope.() -> Unit = {}) {
    TopAppBar(
        title = {
            Text(
                titulo,
                style = MaterialTheme.typography.headlineSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                // Material deja 16 dp antes del título; faltan 4 para la línea de 20.
                modifier = Modifier.padding(start = if (volver == null) 4.dp else 0.dp).semantics { heading() },
            )
        },
        navigationIcon = { volver?.invoke() },
        actions = acciones,
    )
}
