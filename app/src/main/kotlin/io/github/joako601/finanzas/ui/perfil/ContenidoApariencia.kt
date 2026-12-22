package io.github.joako601.finanzas.ui.perfil

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.joako601.finanzas.R
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import io.github.joako601.finanzas.ui.tema.EsquemaClaro
import io.github.joako601.finanzas.ui.tema.EsquemaOscuro
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.border

/** Tema de la app: el del sistema, claro u oscuro. Se aplica al instante. */
@Composable
internal fun ContenidoApariencia() {
    val contexto = LocalContext.current
    val preferencias = remember { PreferenciasApp(contexto) }
    val tema by PreferenciasApp.tema.collectAsStateWithLifecycle()
    Column {
        TituloGrupo(R.string.apariencia_tema)
        Row(
            Modifier
                .height(IntrinsicSize.Min)
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ModoTema.entries.forEach { modo -> OpcionTema(modo, elegido = modo == tema) { preferencias.tema = modo } }
        }
    }
    Text(
        stringResource(R.string.apariencia_ayuda),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** Una opción de tema con su miniatura: así se ve Kren en claro, en oscuro o partida (Sistema). */
@Composable
private fun RowScope.OpcionTema(modo: ModoTema, elegido: Boolean, onElegir: () -> Unit) {
    val muestra = if (modo == ModoTema.OSCURO) EsquemaOscuro else EsquemaClaro
    val fondo = if (modo == ModoTema.SISTEMA) {
        val claro = EsquemaClaro.background
        val oscuro = EsquemaOscuro.background
        Brush.linearGradient(0f to claro, 0.5f to claro, 0.5f to oscuro, 1f to oscuro)
    } else {
        SolidColor(muestra.background)
    }
    val forma = MaterialTheme.shapes.large
    val formaMuestra = RoundedCornerShape(14.dp)
    Column(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .clip(forma)
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .border(
                width = if (elegido) 2.dp else 1.dp,
                color = if (elegido) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                shape = forma,
            )
            .selectable(selected = elegido, role = Role.RadioButton, onClick = onElegir)
            .padding(horizontal = 8.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(
            Modifier
                .size(width = 64.dp, height = 104.dp)
                .clip(formaMuestra)
                .background(fondo)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, formaMuestra)
                .padding(horizontal = 7.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Box(Modifier.fillMaxWidth(0.6f).height(8.dp).clip(CircleShape).background(muestra.onBackground))
            Box(Modifier.fillMaxWidth().height(30.dp).clip(RoundedCornerShape(7.dp)).background(muestra.surfaceContainerLowest))
            repeat(2) {
                Box(Modifier.fillMaxWidth().height(14.dp).clip(RoundedCornerShape(5.dp)).background(muestra.surfaceContainerLowest))
            }
        }
        Text(
            stringResource(
                when (modo) {
                    ModoTema.SISTEMA -> R.string.apariencia_sistema
                    ModoTema.CLARO -> R.string.apariencia_claro
                    ModoTema.OSCURO -> R.string.apariencia_oscuro
                },
            ),
            style = MaterialTheme.typography.labelLarge,
        )
        RadioButton(selected = elegido, onClick = null)
    }
}
