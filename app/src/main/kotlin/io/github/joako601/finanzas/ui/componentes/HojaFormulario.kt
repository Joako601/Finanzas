package io.github.joako601.finanzas.ui.componentes

import androidx.compose.material3.SheetState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.joako601.finanzas.nube.componentes.BotonPrincipal

/**
 * Hoja inferior para un formulario largo, con el mismo esqueleto que `HojaCaptura`: se abre
 * completa, el cuerpo se desplaza y [textoAccion] queda fijo abajo, sobre el teclado.
 * Se cancela deslizando hacia abajo, tocando fuera o con Atrás; mientras [trabajando] no se
 * cierra, para no perder lo que se está guardando.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HojaFormulario(
    titulo: String,
    textoAccion: String,
    onAccion: () -> Unit,
    onCerrar: () -> Unit,
    trabajando: Boolean = false,
    contenido: @Composable ColumnScope.() -> Unit,
) {
    val estadoHoja = rememberEstadoHoja(trabajando)
    ModalBottomSheet(
        onDismissRequest = onCerrar,
        sheetState = estadoHoja,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
    ) {
        Column(Modifier.fillMaxWidth().imePadding()) {
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(titulo, style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
                contenido()
            }
            BotonPrincipal(
                texto = textoAccion,
                onClick = onAccion,
                habilitado = !trabajando,
                modifier = Modifier.padding(20.dp),
            )
        }
    }
}

/** Hoja que se abre completa y no se puede bajar mientras [trabajando]. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun rememberEstadoHoja(trabajando: Boolean): SheetState {
    val ocupado by rememberUpdatedState(trabajando)
    return rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { it != SheetValue.Hidden || !ocupado },
    )
}
