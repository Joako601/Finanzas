package io.github.joako601.finanzas.ui.disponible

import androidx.compose.runtime.DisposableEffect
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import io.github.joako601.finanzas.R
import io.github.joako601.finanzas.core.domain.dinero.pesoFrenteA
import io.github.joako601.finanzas.core.domain.disponible.LineaDeTiempo
import io.github.joako601.finanzas.nube.componentes.segunPeso
import io.github.joako601.finanzas.ui.componentes.EstadoSplashKren
import io.github.joako601.finanzas.ui.componentes.LocalMontosOcultos
import io.github.joako601.finanzas.ui.componentes.enPantalla
import io.github.joako601.finanzas.ui.formatoDiaCorto
import io.github.joako601.finanzas.ui.tema.TemaFinanzas
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.plus
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

/** Lo que sube la línea al abrirse, y el margen para que el punto de "hoy" no se corte en la orilla. */
private val ALTO_ABIERTO = 134.dp
private val ORILLA = 7.dp

/**
 * La línea que divide la tarjeta de Inicio es el horizonte: tus próximos 30 días acostados, con
 * "hoy" como punto verde. Con [abierto] se levanta y se vuelve la curva del saldo; al arrastrar
 * el punto, [onDia] avisa en qué día va (0 = hoy) y cada pago o cobro vibra según su peso.
 * Al soltar, vuelve a hoy.
 */
@Composable
fun Horizonte(linea: LineaDeTiempo, abierto: Boolean, dia: Int, onDia: (Int) -> Unit, modifier: Modifier = Modifier) {
    val alza = remember { Animatable(if (abierto) 1f else 0f) }
    val punto = remember { Animatable(0f) }
    val presion = remember { Animatable(0f) }
    val largo = remember { Animatable(if (EstadoSplashKren.puntoEnCamino) 0f else 1f) }
    val alcance = rememberCoroutineScope()
    val haptica = LocalHapticFeedback.current
    val diaActual by rememberUpdatedState(dia)
    val alCambiar by rememberUpdatedState(onDia)
    val eventos = remember(linea) { linea.eventos.filter { it.mueveDinero }.map { linea.diaDe(it) to it } }

    fun mover(destino: Float) {
        alcance.launch { punto.animateTo(destino, spring(dampingRatio = 0.95f, stiffness = 900f, visibilityThreshold = 0.001f)) }
        val nuevo = destino.roundToInt()
        if (nuevo == diaActual) return
        val cruzados = if (nuevo > diaActual) diaActual + 1..nuevo else nuevo + 1..diaActual
        eventos.filter { it.first in cruzados }.maxOfOrNull { it.second.monto }
            ?.let { haptica.segunPeso(it.pesoFrenteA(linea.disponible)) }
        alCambiar(nuevo)
    }

    fun soltar() {
        alcance.launch { presion.animateTo(0f, spring(dampingRatio = 1f, stiffness = 400f)) }
        alcance.launch { punto.animateTo(0f, spring(dampingRatio = 1f, stiffness = 70f, visibilityThreshold = 0.001f)) }
        alCambiar(0)
    }

    // Si los datos cambian a medio arrastre el gesto se corta sin avisar: el punto regresa a hoy.
    LaunchedEffect(linea) { if (diaActual != 0) soltar() }
    LaunchedEffect(abierto) {
        if (!abierto && diaActual != 0) soltar()
        alza.animateTo(
            if (abierto) 1f else 0f,
            if (abierto) spring(0.88f, 95f, 0.001f) else spring(1f, 170f, 0.001f),
        )
    }
    // Al abrir la app, el punto del logo baja hasta aquí y la línea se desenrolla desde él.
    LaunchedEffect(EstadoSplashKren.puntoEnCamino) {
        if (EstadoSplashKren.puntoEnCamino) largo.snapTo(0f) else largo.animateTo(1f, spring(1f, 70f, 0.001f))
    }

    DisposableEffect(Unit) { onDispose { EstadoSplashKren.puntoHoy = null } }

    val colores = MaterialTheme.colorScheme
    val colorPunto = TemaFinanzas.colores.ingreso
    val letras = rememberTextMeasurer()
    val estilo = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum")
    val oculto = LocalMontosOcultos.current
    val orilla = with(LocalDensity.current) { ORILLA.toPx() }
    val descripcion = stringResource(R.string.horizonte_cd)
    val enEseDia = linea.hoy.plus(dia, DateTimeUnit.DAY).formatoDiaCorto(linea.hoy) + ", " + linea.saldoPorDia[dia].enPantalla()

    Column(modifier) {
        Spacer(
            Modifier
                .fillMaxWidth()
                .then(
                    if (!abierto) Modifier else Modifier
                        .semantics {
                            contentDescription = descripcion
                            stateDescription = enEseDia
                            progressBarRangeInfo = ProgressBarRangeInfo(dia.toFloat(), 0f..LineaDeTiempo.DIAS.toFloat(), LineaDeTiempo.DIAS - 1)
                            setProgress { mover(it.coerceIn(0f, LineaDeTiempo.DIAS.toFloat())); true }
                        }
                        .pointerInput(linea) {
                            fun diaEn(x: Float) = ((x - orilla) / (size.width - 2 * orilla)).coerceIn(0f, 1f) * LineaDeTiempo.DIAS
                            detectHorizontalDragGestures(
                                onDragStart = {
                                    alcance.launch { presion.animateTo(1f, spring(dampingRatio = 1f, stiffness = 400f)) }
                                    mover(diaEn(it.x))
                                },
                                onDragEnd = ::soltar,
                                onDragCancel = ::soltar,
                            ) { cambio, _ ->
                                cambio.consume()
                                mover(diaEn(cambio.position.x))
                            }
                        },
                )
                .onGloballyPositioned {
                    EstadoSplashKren.puntoHoy = if (abierto) null else it.boundsInRoot().let { caja -> if (caja.isEmpty) null else Offset(caja.left + orilla, caja.center.y) }
                }
                .layout { medible, limites ->
                    val alto = (8.dp + ALTO_ABIERTO * alza.value.coerceAtLeast(0f)).roundToPx()
                    val hijo = medible.measure(Constraints.fixed(limites.maxWidth, alto))
                    layout(hijo.width, alto) { hijo.place(0, 0) }
                }
                .drawBehind {
                    val e = alza.value
                    val saldos = linea.saldoPorDia
                    val ultimo = saldos.lastIndex
                    val minimo = saldos.min().centavos
                    val rango = (saldos.max().centavos - minimo).coerceAtLeast(1L)
                    val base = size.height - 4.dp.toPx()
                    val recorrido = (ALTO_ABIERTO - 28.dp).toPx()

                    /** Dónde cae un día (con fracción). Se levanta en onda, de izquierda a derecha. */
                    fun lugar(diaConFraccion: Float): Offset {
                        val avance = diaConFraccion / ultimo
                        val onda = (e * 1.7f - avance * 0.7f).coerceIn(0f, 1.03f)
                        val antes = floor(diaConFraccion).toInt().coerceIn(0, ultimo)
                        val despues = (antes + 1).coerceAtMost(ultimo)
                        val altura = lerp(
                            (saldos[antes].centavos - minimo).toFloat() / rango,
                            (saldos[despues].centavos - minimo).toFloat() / rango,
                            diaConFraccion - antes,
                        )
                        return Offset(orilla + avance * (size.width - 2 * orilla), base - (altura * recorrido + 4.dp.toPx() * e) * onda)
                    }

                    fun tramo(desde: Float, hasta: Float) = Path().apply {
                        lugar(desde).let { moveTo(it.x, it.y) }
                        for (d in floor(desde).toInt() + 1 until ceil(hasta).toInt()) lugar(d.toFloat()).let { lineTo(it.x, it.y) }
                        lugar(hasta).let { lineTo(it.x, it.y) }
                    }

                    val aqui = punto.value.coerceIn(0f, ultimo.toFloat())
                    val fin = ultimo * largo.value.coerceIn(0f, 1f)
                    if (fin > aqui) {
                        // Lo que falta: la línea divisoria de siempre, que al levantarse se vuelve punteada.
                        drawPath(
                            tramo(aqui, fin),
                            lerp(colores.outlineVariant, colores.onSurfaceVariant, e.coerceIn(0f, 1f)),
                            style = Stroke(
                                width = (1f + e * 0.9f).dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round,
                                pathEffect = if (e > 0.04f) PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 6.dp.toPx() * e.coerceAtMost(1f))) else null,
                            ),
                        )
                    }
                    if (aqui > 0.01f) {
                        val recorrida = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                        drawPath(tramo(0f, aqui), colores.onSurface, alpha = (e * 2f).coerceIn(0f, 1f), style = recorrida)
                    }
                    val alfaEventos = (e * 2f - 1f).coerceIn(0f, 1f)
                    if (alfaEventos > 0f) {
                        eventos.forEach { (d, _) ->
                            drawCircle(colores.surfaceContainerLowest, 3.dp.toPx(), lugar(d.toFloat()), alfaEventos)
                            drawCircle(colores.onSurfaceVariant, 3.dp.toPx(), lugar(d.toFloat()), alfaEventos, Stroke(1.5.dp.toPx()))
                        }
                    }
                    if (EstadoSplashKren.puntoEnCamino) return@drawBehind
                    val centro = lugar(aqui)
                    drawCircle(colorPunto, (5f + 2.5f * presion.value).dp.toPx(), centro)

                    val cerca = eventos.filter { abs(it.first - aqui) < 0.9f }.maxByOrNull { it.second.monto }?.second
                    if (cerca != null && e > 0.6f && presion.value > 0.01f) {
                        val signo = if (cerca.esSalida) "−" else "+"
                        val letrero = letras.measure(cerca.nombre + if (oculto) "" else " $signo${cerca.monto.formatear()}", estilo, maxLines = 1)
                        val x = (centro.x - letrero.size.width / 2f).coerceIn(0f, (size.width - letrero.size.width).coerceAtLeast(0f))
                        drawText(letrero, colores.onSurface, Offset(x, centro.y - 14.dp.toPx() - letrero.size.height), presion.value.coerceIn(0f, 1f))
                    }
                },
        )
        AnimatedVisibility(abierto) {
            Row(Modifier.fillMaxWidth().clearAndSetSemantics {}, horizontalArrangement = Arrangement.SpaceBetween) {
                listOf(R.string.hoy, R.string.horizonte_arrastra, R.string.horizonte_fin).forEach {
                    Text(stringResource(it), style = MaterialTheme.typography.labelSmall, color = colores.onSurfaceVariant)
                }
            }
        }
    }
}
