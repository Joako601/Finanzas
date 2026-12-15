package io.github.joako601.finanzas.ui.recurrentes

import kotlinx.coroutines.delay
import io.github.joako601.finanzas.core.domain.recurrentes.RecurrenteId
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.Crossfade
import io.github.joako601.finanzas.ui.componentes.rectoEnPantalla
import io.github.joako601.finanzas.ui.componentes.FilasVivas
import io.github.joako601.finanzas.ui.componentes.FilaTocada
import io.github.joako601.finanzas.ui.componentes.LocalDineroEnCamino
import io.github.joako601.finanzas.ui.componentes.TextoDiscreto
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.joako601.finanzas.ui.componentes.enPantalla
import io.github.joako601.finanzas.R
import io.github.joako601.finanzas.core.domain.libro.ClaseRegistro
import io.github.joako601.finanzas.ui.componentes.IconoEnCirculo
import io.github.joako601.finanzas.ui.componentes.TarjetaFinanzas
import io.github.joako601.finanzas.nube.componentes.rememberAnimacionesDesactivadas
import io.github.joako601.finanzas.ui.componentes.iconoDeCategoria
import io.github.joako601.finanzas.ui.formatoCorto
import io.github.joako601.finanzas.ui.tema.TemaFinanzas

/** Encabezado y lista de pagos y cobros fijos, de la fecha más cercana a la más lejana. */
@Composable
fun SeccionRecurrentes(
    estado: EstadoRecurrentes,
    onAgregar: () -> Unit,
    onTocar: (ResumenRecurrente) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.fillMaxWidth().padding(start = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.recurrentes_titulo),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onAgregar) { Text(stringResource(R.string.agregar_recurrente)) }
        }
        if (estado.recurrentes.isEmpty()) {
            Text(
                stringResource(R.string.sin_recurrentes),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp),
            )
        } else {
            var verTodos by rememberSaveable { mutableStateOf(false) }
            val cercanos = remember(estado.recurrentes) { recurrentesCercanos(estado.recurrentes) }
            val visibles = if (verTodos) estado.recurrentes else cercanos
            val sinAnimaciones = rememberAnimacionesDesactivadas()
            val camino = LocalDineroEnCamino.current
            var mostrados by remember { mutableStateOf(visibles) }
            var tachado by remember { mutableStateOf<RecurrenteId?>(null) }
            LaunchedEffect(visibles) {
                val id = camino.fijoEnPago
                fun fechaEn(lista: List<ResumenRecurrente>) = lista.firstOrNull { it.recurrente.id == id }?.recurrente?.proxima
                val antes = fechaEn(mostrados)
                val ahora = fechaEn(estado.recurrentes)
                if (id != null && antes != null && ahora != null && ahora > antes && !sinAnimaciones) {
                    // Primero se tacha con su fecha vieja; luego cambia de fecha y se va a su lugar.
                    camino.fijoEnPago = null
                    try {
                        tachado = id
                        delay(430)
                        mostrados = visibles
                        delay(260)
                    } finally {
                        tachado = null
                    }
                }
                mostrados = visibles
            }
            TarjetaFinanzas(Modifier.fillMaxWidth()) {
                FilasVivas(mostrados, clave = { it.recurrente.id ?: it }) { indice, resumen ->
                    Column {
                        if (indice > 0) HorizontalDivider(Modifier.padding(start = 72.dp), color = MaterialTheme.colorScheme.outlineVariant)
                        FilaRecurrente(resumen, tachada = tachado != null && tachado == resumen.recurrente.id, onClick = { onTocar(resumen) })
                    }
                }
                if (cercanos.size < estado.recurrentes.size) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    // Fila completa y no TextButton: el gris al tocar cubre todo el ancho de la tarjeta.
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(role = Role.Button) { verTodos = !verTodos }
                            .heightIn(min = 48.dp)
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            if (verTodos) stringResource(R.string.ver_menos)
                            else stringResource(R.string.ver_todos_recurrentes, estado.recurrentes.size),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }
}

/** Días hacia adelante que cuentan como "próximo" en Inicio. */
private const val DIAS_PROXIMOS = 7

/** Cuántos se muestran en Inicio antes de "Ver todos". */
private const val MAXIMO_CERCANOS = 3

/**
 * Lo que se ve en Inicio sin desplegar: los vencidos y los de los próximos [DIAS_PROXIMOS] días,
 * hasta [MAXIMO_CERCANOS]; si no hay ninguno, el más cercano para que la sección no quede vacía.
 * La lista ya llega ordenada por fecha, así que los vencidos van primero.
 */
internal fun recurrentesCercanos(recurrentes: List<ResumenRecurrente>): List<ResumenRecurrente> =
    recurrentes.filter { it.diasParaProxima <= DIAS_PROXIMOS }
        .ifEmpty { recurrentes.take(1) }
        .take(MAXIMO_CERCANOS)

@Composable
private fun FilaRecurrente(resumen: ResumenRecurrente, tachada: Boolean, onClick: () -> Unit) {
    val camino = LocalDineroEnCamino.current
    var lugarMonto by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val raya by animateFloatAsState(if (tachada) 1f else 0f, spring(dampingRatio = 1f, stiffness = 170f), label = "tachado")
    val tinta = MaterialTheme.colorScheme.onSurface
    val recurrente = resumen.recurrente
    val (signo, colorMonto) = when (recurrente.clase) {
        ClaseRegistro.GASTO -> "−" to TemaFinanzas.colores.gasto
        ClaseRegistro.INGRESO -> "+" to TemaFinanzas.colores.ingreso
    }
    val pendiente = resumen.diasParaProxima < 0
    val cuando = when (resumen.diasParaProxima) {
        0 -> stringResource(R.string.hoy)
        1 -> stringResource(R.string.manana)
        else -> if (pendiente) {
            stringResource(R.string.pendiente_desde, recurrente.proxima.formatoCorto())
        } else {
            recurrente.proxima.formatoCorto()
        }
    }
    val frecuencia = stringResource(Frecuencia.de(recurrente.periodicidad)?.etiqueta ?: R.string.frecuencia_otra)

    ListItem(
        modifier = Modifier.clickable {
            // De aquí nace la píldora si se registra.
            camino.filaTocada = lugarMonto?.rectoEnPantalla()?.let { FilaTocada(it, recurrente.montoEstimado, recurrente.clase) }
            onClick()
        },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        leadingContent = { IconoEnCirculo(iconoDeCategoria(resumen.categoria)) },
        headlineContent = {
            Text(
                recurrente.nombre,
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.drawWithContent {
                    drawContent()
                    if (raya <= 0.001f) return@drawWithContent
                    // Tacha de izquierda a derecha y se retira en la misma dirección.
                    val margen = 4.dp.toPx()
                    val largo = (size.width + 2 * margen) * raya
                    val inicio = if (tachada) -margen else size.width + margen - largo
                    drawLine(tinta, Offset(inicio, size.height / 2), Offset(inicio + largo, size.height / 2), 3.dp.toPx(), StrokeCap.Round)
                },
            )
        },
        supportingContent = {
            Crossfade("$frecuencia · $cuando" to pendiente, animationSpec = tween(200), label = "fecha") { (texto, vencido) ->
                Text(texto, color = if (vencido) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        trailingContent = {
            TextoDiscreto(signo + recurrente.montoEstimado.enPantalla(), color = colorMonto, style = MaterialTheme.typography.titleMedium, modifier = Modifier.onGloballyPositioned { lugarMonto = it })
        },
    )
}
