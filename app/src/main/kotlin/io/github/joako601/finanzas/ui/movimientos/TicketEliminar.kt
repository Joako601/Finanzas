package io.github.joako601.finanzas.ui.movimientos

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import io.github.joako601.finanzas.R
import io.github.joako601.finanzas.core.domain.libro.ClaseMovimiento
import io.github.joako601.finanzas.core.domain.libro.MovimientoResumido
import io.github.joako601.finanzas.nube.componentes.llegaDelDedo
import io.github.joako601.finanzas.nube.componentes.rememberAnimacionesDesactivadas
import io.github.joako601.finanzas.nube.componentes.toqueTactil
import io.github.joako601.finanzas.ui.componentes.IconoEnCirculo
import io.github.joako601.finanzas.ui.componentes.TextoDiscreto
import io.github.joako601.finanzas.ui.componentes.enPantalla
import io.github.joako601.finanzas.ui.componentes.iconoDe
import io.github.joako601.finanzas.ui.formatoCorto
import io.github.joako601.finanzas.ui.tema.TemaFinanzas
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Cuánto hay que jalar el talón (en dp) para que se rasgue, y cada cuánto vibra la perforación. */
private const val JALON_PARA_RASGAR = 88f
private const val TRAMO_PERFORADO = 15f

/**
 * Confirmar que se elimina un gasto o ingreso: el movimiento impreso como recibo. Se jala el
 * talón hacia abajo (o se toca) y se rasga por la línea perforada; si se suelta antes, regresa.
 * Solo cambia la pregunta: al confirmar, el dinero regresa al saldo como siempre.
 */
@Composable
internal fun TicketEliminar(movimiento: MovimientoResumido, onConfirmar: () -> Unit, onCancelar: () -> Unit) {
    val quieto = rememberAnimacionesDesactivadas()
    val haptica = LocalHapticFeedback.current
    val alcance = rememberCoroutineScope()
    // En dp, como el prototipo: lo que va jalado el talón y lo que lleva de caída al rasgarse (0 a 1).
    val jalon = remember { Animatable(0f) }
    val caida = remember { Animatable(0f) }
    var roto by remember { mutableStateOf(false) }

    fun rasgar() {
        if (roto) return
        roto = true
        haptica.performHapticFeedback(HapticFeedbackType.LongPress)
        alcance.launch {
            launch { caida.animateTo(1f, spring(dampingRatio = 1f, stiffness = 60f)) }
            if (!quieto) delay(190)
            onConfirmar()
        }
    }

    // Un toque o TalkBack: el talón baja solo hasta rasgarse.
    fun rasgarSolo() {
        if (roto) return
        if (quieto) rasgar() else alcance.launch { jalon.animateTo(96f, spring(dampingRatio = 1f, stiffness = 210f)) }
    }

    LaunchedEffect(Unit) {
        var tramo = 0
        snapshotFlow { jalon.value }.collect { y ->
            if (roto) return@collect
            val n = (y / TRAMO_PERFORADO).toInt()
            if (n > tramo) haptica.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            tramo = n
            if (y >= JALON_PARA_RASGAR) rasgar()
        }
    }

    val esIngreso = movimiento.clase == ClaseMovimiento.INGRESO
    val descripcionTalon = stringResource(if (esIngreso) R.string.eliminar_este_ingreso else R.string.eliminar_este_gasto)

    Dialog(onDismissRequest = { if (!roto) onCancelar() }) {
        // El papel es papel: blanco también en modo oscuro.
        TemaFinanzas(oscuro = false) {
            Column(Modifier.widthIn(max = 322.dp).llegaDelDedo(), horizontalAlignment = Alignment.CenterHorizontally) {
                CuerpoTicket(
                    movimiento = movimiento,
                    esIngreso = esIngreso,
                    modifier = Modifier.graphicsLayer {
                        val g = (jalon.value * 0.11f).coerceIn(0f, 8f)
                        val q = caida.value
                        translationY = (if (roto) -4f - q * 26f else -jalon.value * 0.05f).dp.toPx()
                        rotationZ = if (roto) -1f - q * 2f else -g * 0.12f
                    },
                )
                Talon(
                    modifier = Modifier
                        .semantics(mergeDescendants = true) {
                            role = Role.Button
                            contentDescription = descripcionTalon
                            onClick { rasgarSolo(); true }
                        }
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                val abajo = awaitFirstDown()
                                var maximo = 0f
                                while (!roto) {
                                    val cambio = awaitPointerEvent().changes.firstOrNull { it.id == abajo.id } ?: break
                                    if (!cambio.pressed) break
                                    val y = ((cambio.position.y - abajo.position.y) / density).coerceAtLeast(0f)
                                    maximo = maxOf(maximo, y)
                                    cambio.consume()
                                    alcance.launch { jalon.animateTo(y, spring(dampingRatio = 0.95f, stiffness = 900f)) }
                                }
                                if (roto) return@awaitEachGesture
                                if (maximo < 6f) {
                                    rasgarSolo()
                                } else {
                                    alcance.launch { jalon.animateTo(0f, spring(dampingRatio = 0.6f, stiffness = 300f)) }
                                }
                            }
                        }
                        .graphicsLayer {
                            // Se dobla desde la esquina izquierda, como un papel que se desprende.
                            transformOrigin = TransformOrigin(0f, 0f)
                            val q = caida.value
                            if (roto) {
                                translationY = (14f + q * 420f).dp.toPx()
                                rotationZ = 8f + q * 26f
                                alpha = (1.5f - q * 1.5f).coerceIn(0f, 1f)
                            } else {
                                translationY = ((jalon.value - 60f).coerceAtLeast(0f) * 0.5f).dp.toPx()
                                rotationZ = (jalon.value * 0.11f).coerceIn(0f, 8f)
                            }
                        },
                )
                val fuente = remember { MutableInteractionSource() }
                Surface(
                    onClick = onCancelar,
                    enabled = !roto,
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary,
                    interactionSource = fuente,
                    modifier = Modifier.padding(top = 18.dp).heightIn(min = 48.dp).toqueTactil(fuente),
                ) {
                    Text(
                        stringResource(R.string.conservar),
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 13.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun CuerpoTicket(movimiento: MovimientoResumido, esIngreso: Boolean, modifier: Modifier) {
    val colores = MaterialTheme.colorScheme
    val linea = colores.outlineVariant
    Column(
        modifier
            .fillMaxWidth()
            .clip(Perforado(arriba = false, esquina = 6.dp))
            .background(colores.surfaceContainerLowest)
            .padding(start = 22.dp, end = 22.dp, top = 24.dp, bottom = 22.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IconoEnCirculo(iconoDe(movimiento), tamano = 36.dp)
            Column {
                Text(etiqueta(movimiento), style = MaterialTheme.typography.titleMedium, color = colores.onSurface)
                movimiento.movimiento.descripcion.ifBlank { null }?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = colores.onSurfaceVariant)
                }
            }
        }
        Column(
            Modifier
                .padding(top = 20.dp, bottom = 16.dp)
                .fillMaxWidth()
                .drawBehind {
                    val trazo = 1.5.dp.toPx()
                    val punteado = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()))
                    listOf(trazo / 2, size.height - trazo / 2).forEach { y ->
                        drawLine(linea, Offset(0f, y), Offset(size.width, y), trazo, pathEffect = punteado)
                    }
                }
                .padding(vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Renglon(stringResource(R.string.fecha), movimiento.movimiento.fecha.formatoCorto())
            movimiento.cuenta?.let { Renglon(stringResource(R.string.cuenta), it.nombre) }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
            Text(stringResource(R.string.total), style = MaterialTheme.typography.titleMedium, color = colores.onSurface)
            TextoDiscreto(
                (if (esIngreso) "+" else "−") + movimiento.monto.enPantalla(),
                color = if (esIngreso) TemaFinanzas.colores.ingreso else TemaFinanzas.colores.gasto,
                style = MaterialTheme.typography.headlineLarge.copy(fontSize = 28.sp, lineHeight = 34.sp),
            )
        }
    }
}

@Composable
private fun Renglon(etiqueta: String, valor: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(etiqueta, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            valor,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun Talon(modifier: Modifier) {
    val colores = MaterialTheme.colorScheme
    Row(
        modifier
            .fillMaxWidth()
            .clip(Perforado(arriba = true))
            .background(colores.surfaceContainerLowest)
            .heightIn(min = 74.dp)
            .padding(start = 22.dp, end = 22.dp, top = 6.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(R.string.rasga_para_eliminar), fontWeight = FontWeight.SemiBold, color = colores.onSurface)
        val tinta = colores.onSurface
        Canvas(Modifier.size(24.dp)) {
            val u = size.width / 24f
            val flecha = Path().apply {
                moveTo(12f * u, 5f * u)
                lineTo(12f * u, 18f * u)
                moveTo(6.5f * u, 12.5f * u)
                lineTo(12f * u, 18f * u)
                lineTo(17.5f * u, 12.5f * u)
            }
            drawPath(flecha, tinta, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

/** Papel con la línea perforada (medios círculos de 4 dp cada 14 dp) en el borde de arriba o el de abajo. */
private class Perforado(private val arriba: Boolean, private val esquina: Dp = 0.dp) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val r = with(density) { 4.dp.toPx() }
        val paso = with(density) { 14.dp.toPx() }
        val e = CornerRadius(with(density) { esquina.toPx() })
        val papel = Path().apply { addRoundRect(RoundRect(Rect(Offset.Zero, size), topLeft = e, topRight = e)) }
        val huecos = Path()
        val y = if (arriba) 0f else size.height
        var x = paso / 2
        while (x - r < size.width) {
            huecos.addOval(Rect(Offset(x, y), r))
            x += paso
        }
        return Outline.Generic(Path.combine(PathOperation.Difference, papel, huecos))
    }
}
