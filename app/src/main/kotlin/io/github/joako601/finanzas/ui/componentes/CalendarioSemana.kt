package io.github.joako601.finanzas.ui.componentes

import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.key
import kotlinx.datetime.daysUntil
import io.github.joako601.finanzas.nube.componentes.rememberTinta
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.joako601.finanzas.R
import io.github.joako601.finanzas.ui.formatoDiaSemana
import io.github.joako601.finanzas.ui.formatoEncabezado
import io.github.joako601.finanzas.ui.formatoMes
import io.github.joako601.finanzas.ui.hoy
import io.github.joako601.finanzas.ui.inicioDeSemana
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import io.github.joako601.finanzas.nube.componentes.rememberAnimacionesDesactivadas
import io.github.joako601.finanzas.nube.componentes.toqueTactil

/**
 * "‹ Diciembre ›" sobre la semana de lunes a domingo; el día elegido va en negro.
 * Las flechas cambian de semana; tocar el mes abre el calendario completo para saltar lejos.
 */
@Composable
fun CalendarioSemana(fecha: LocalDate, onCambiar: (LocalDate) -> Unit, modifier: Modifier = Modifier) {
    val sinAnimaciones = rememberAnimacionesDesactivadas()
    var lunes by rememberSaveable(stateSaver = GUARDAR_FECHA) { mutableStateOf(fecha.inicioDeSemana()) }
    var mostrarCalendario by rememberSaveable { mutableStateOf(false) }
    // Si la fecha cambia por fuera (dictado, editar), la tira la sigue.
    LaunchedEffect(fecha) { lunes = fecha.inicioDeSemana() }

    Column(modifier.fillMaxWidth().padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            BotonSemana(R.string.semana_anterior, espejo = true) { lunes = lunes.plus(-7, DateTimeUnit.DAY) }
            // El jueves decide el mes de una semana que cruza dos meses (como ISO 8601).
            val jueves = lunes.plus(3, DateTimeUnit.DAY)
            TextButton(
                onClick = { mostrarCalendario = true },
                modifier = Modifier.weight(1f),
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        stringResource(R.string.fecha),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    AnimatedContent(
                        targetState = jueves.formatoMes() + if (jueves.year != hoy().year) " ${jueves.year}" else "",
                        transitionSpec = { fadeIn(tween(if (sinAnimaciones) 120 else 300)) togetherWith fadeOut(tween(120)) },
                        label = "mes",
                    ) { mes ->
                        Text(
                            mes,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
            BotonSemana(R.string.semana_siguiente, espejo = false) { lunes = lunes.plus(7, DateTimeUnit.DAY) }
        }

        AnimatedContent(
            targetState = lunes,
            transitionSpec = {
                if (sinAnimaciones) {
                    fadeIn(tween(120)) togetherWith fadeOut(tween(120))
                } else {
                    // Como las hojas de un calendario: adelante sube desde abajo; atrás baja desde arriba.
                    val signo = if (targetState > initialState) 1 else -1
                    (slideInVertically(tween(300)) { signo * it / 3 } + fadeIn(tween(300))) togetherWith
                        (slideOutVertically(tween(220)) { -signo * it / 3 } + fadeOut(tween(220)))
                }
            },
            label = "semana",
        ) { inicio ->
            DiasDeSemana(inicio, fecha, onCambiar)
        }
    }

    if (mostrarCalendario) {
        DialogoCalendario(fecha, onElegir = onCambiar, onCerrar = { mostrarCalendario = false })
    }
}

@Composable
private fun BotonSemana(descripcion: Int, espejo: Boolean, onClick: () -> Unit) {
    OutlinedIconButton(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.size(52.dp),
    ) {
        // La misma flecha volteada, para que las dos se vean iguales.
        Icon(
            painterResource(R.drawable.ic_flecha_derecha),
            contentDescription = stringResource(descripcion),
            modifier = Modifier.graphicsLayer { scaleX = if (espejo) -1f else 1f },
        )
    }
}

/** Los siete días con una sola mancha de tinta que se estira hasta el elegido. */
@Composable
private fun DiasDeSemana(inicio: LocalDate, fecha: LocalDate, onCambiar: (LocalDate) -> Unit) {
    val elegido = inicio.daysUntil(fecha).takeIf { it in 0..6 }
    // Otra semana: la mancha aparece en su día, no llega desde el de la semana anterior.
    val tinta = key(elegido != null) { rememberTinta(elegido ?: 0) }
    val color = MaterialTheme.colorScheme.primary
    val forma = MaterialTheme.shapes.medium
    Row(
        Modifier
            .fillMaxWidth()
            .selectableGroup()
            .drawBehind {
                if (elegido == null) return@drawBehind
                val mancha = tinta.rectangulo(size, celdas = 7, margen = 2.dp.toPx())
                drawRoundRect(color, mancha.topLeft, mancha.size, CornerRadius(forma.topStart.toPx(mancha.size, this)))
            },
    ) {
        repeat(7) { i ->
            val dia = inicio.plus(i, DateTimeUnit.DAY)
            val cubierto by remember(tinta, elegido != null) { derivedStateOf { elegido != null && tinta.cubre(i) } }
            Dia(dia, elegido = i == elegido, cubierto, onClick = { onCambiar(dia) }, modifier = Modifier.weight(1f))
        }
    }
}

/** [cubierto]: la mancha ya está debajo, aunque vaya de paso hacia otro día. */
@Composable
private fun Dia(dia: LocalDate, elegido: Boolean, cubierto: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val interaccion = remember { MutableInteractionSource() }
    val colores = MaterialTheme.colorScheme
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .toqueTactil(interaccion)
            .selectable(
                selected = elegido,
                onClick = onClick,
                role = Role.RadioButton,
                interactionSource = interaccion,
                indication = null,
            )
            .semantics { contentDescription = dia.formatoEncabezado(hoy()) }
            .heightIn(min = 72.dp)
            .padding(vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
    ) {
        Text(
            dia.formatoDiaSemana(),
            style = MaterialTheme.typography.labelSmall,
            color = if (cubierto) colores.onPrimary else colores.onSurfaceVariant,
        )
        Text(
            dia.day.toString(),
            style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
            fontWeight = if (elegido) FontWeight.SemiBold else FontWeight.Normal,
            color = if (cubierto) colores.onPrimary else colores.onSurface,
        )
    }
}

private val GUARDAR_FECHA = androidx.compose.runtime.saveable.Saver<LocalDate, String>(
    save = { it.toString() },
    restore = { LocalDate.parse(it) },
)
