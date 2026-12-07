package io.github.joako601.finanzas.ui.tarjetas

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.joako601.finanzas.R

/** Textos que van sobre el plástico; cada acabado debe darles contraste AA (AcabadosTest). */
internal val TextoSobreTarjeta = Color.White
internal val TextoSecundarioPlastico = Color(0xFFD1D1D6)
internal val AvisoSobrePlastico = Color(0xFFFFB340)
internal val ErrorSobrePlastico = Color(0xFFFF6961)

/**
 * Acabados sobrios del plástico para distinguir varias tarjetas. La clave se guarda en
 * `cuenta.icono` de la tarjeta; una clave nula o desconocida es [ONIX], el de siempre.
 */
enum class AcabadoTarjeta(val clave: String, @StringRes val nombre: Int, val inicio: Color, val fin: Color) {
    ONIX("onix", R.string.acabado_onix, Color(0xFF18181B), Color(0xFF2C2C2E)),
    TITANIO("titanio", R.string.acabado_titanio, Color(0xFF1E2227), Color(0xFF2B3138)),
    GRAFITO_AZUL("grafito_azul", R.string.acabado_grafito_azul, Color(0xFF0E1A30), Color(0xFF1C2E4C)),
    VERDE_BOSQUE("verde_bosque", R.string.acabado_verde_bosque, Color(0xFF0E241B), Color(0xFF183628)),
    BURDEOS("burdeos", R.string.acabado_burdeos, Color(0xFF2E0C15), Color(0xFF481523)),
    BRONCE("bronce", R.string.acabado_bronce, Color(0xFF2C1C10), Color(0xFF3F2B1A)),
    ;

    val degradado: Brush get() = Brush.linearGradient(listOf(inicio, fin))

    /** Lo que se guarda en `cuenta.icono`: ónix es el de siempre y queda en `null`. */
    val claveGuardada: String? get() = clave.takeUnless { this == ONIX }

    companion object {
        fun de(clave: String?): AcabadoTarjeta = entries.firstOrNull { it.clave == clave } ?: ONIX
    }
}

/** Círculos de 48 dp con el degradado; TalkBack lee el nombre y si está elegido. */
@Composable
internal fun SelectorAcabado(elegido: AcabadoTarjeta, onElegir: (AcabadoTarjeta) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.acabado_titulo), style = MaterialTheme.typography.bodyMedium)
        FlowRow(
            modifier = Modifier.selectableGroup(),
            // 3 por fila: en el ancho del diálogo caben 5 y el sexto quedaba solo abajo.
            maxItemsInEachRow = 3,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AcabadoTarjeta.entries.forEach { acabado ->
                val nombre = stringResource(acabado.nombre)
                val seleccionado = acabado == elegido
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .selectable(selected = seleccionado, role = Role.RadioButton, onClick = { onElegir(acabado) })
                        .semantics { contentDescription = nombre },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        Modifier
                            .size(40.dp)
                            .then(
                                if (seleccionado) {
                                    Modifier.border(2.dp, MaterialTheme.colorScheme.onSurface, CircleShape).padding(4.dp)
                                } else {
                                    // Borde fino: ónix casi se funde con el fondo del diálogo en oscuro.
                                    Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                                },
                            )
                            .clip(CircleShape)
                            .background(acabado.degradado),
                    )
                }
            }
        }
        Text(
            stringResource(elegido.nombre),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
