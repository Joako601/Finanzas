package io.github.joako601.finanzas.ui.analisis

import kotlinx.coroutines.delay
import androidx.compose.ui.util.lerp
import androidx.compose.animation.core.spring
import io.github.joako601.finanzas.core.domain.analisis.CortePeriodoAnalisis
import io.github.joako601.finanzas.ui.componentes.enPantalla
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import io.github.joako601.finanzas.core.domain.disponible.TipoEvento
import io.github.joako601.finanzas.ui.componentes.LocalMontosOcultos
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.joako601.finanzas.R
import io.github.joako601.finanzas.core.domain.disponible.LineaDeTiempo
import io.github.joako601.finanzas.nube.componentes.rememberAnimacionesDesactivadas
import io.github.joako601.finanzas.ui.tema.TemaFinanzas
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private val InsetHorizontalLienzo = 12.dp
private val AltoHorizonte = 178.dp

/**
 * Horizonte del saldo: lo que ya pasó es una masa de tinta y lo que viene son rayas, una por
 * día, porque todavía no es dinero tuyo. El cero siempre está; bajo cero, en rojo. Los pagos e
 * ingresos grandes llevan su nombre y el círculo hueco marca el día más bajo.
 *
 * Incluye `systemGestureExclusion()` y bloqueo direccional (`|dx| >= |dy|`) para convivir sin
 * conflicto con el scroll vertical de la pantalla y el gesto "Atrás" de Android.
 */
@Composable
fun GraficoLiquidez(
    corte: CortePeriodoAnalisis,
    linea: LineaDeTiempo,
    indiceInspeccionado: Int?,
    onInspeccionarIndice: (Int?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val puntos = corte.puntosCurva
    if (puntos.size < 2) return

    val sinAnimaciones = rememberAnimacionesDesactivadas()
    val haptica = LocalHapticFeedback.current
    val corteActual by rememberUpdatedState(corte)
    val onInspeccionarActual by rememberUpdatedState(onInspeccionarIndice)

    val progresoTrazado = remember { Animatable(if (sinAnimaciones) 1f else 0f) }
    LaunchedEffect(sinAnimaciones) {
        if (sinAnimaciones) {
            progresoTrazado.snapTo(1f)
        } else if (progresoTrazado.value < 1f) {
            delay(130)
            progresoTrazado.animateTo(1f, spring(dampingRatio = 1f, stiffness = 70f, visibilityThreshold = 0.001f))
        }
    }
    // El punto sigue al dedo casi pegado y regresa a hoy despacio.
    val cursor = remember { Animatable(corte.indiceHoy.toFloat()) }
    LaunchedEffect(indiceInspeccionado, corte.indiceHoy) {
        val destino = indiceInspeccionado
        when {
            sinAnimaciones -> cursor.snapTo((destino ?: corte.indiceHoy).toFloat())
            destino == null -> cursor.animateTo(corte.indiceHoy.toFloat(), spring(dampingRatio = 1f, stiffness = 110f))
            else -> cursor.animateTo(destino.toFloat(), spring(dampingRatio = 1f, stiffness = 1400f))
        }
    }

    val colorTinta = MaterialTheme.colorScheme.onSurface
    val colorSecundario = MaterialTheme.colorScheme.onSurfaceVariant
    val colorSuperficie = MaterialTheme.colorScheme.surfaceContainerLowest
    val colorLinea = MaterialTheme.colorScheme.outlineVariant
    val colorError = MaterialTheme.colorScheme.error
    val colorAviso = TemaFinanzas.colores.aviso
    val colorIngreso = TemaFinanzas.colores.ingreso
    val ocultos = LocalMontosOcultos.current
    val medidor = rememberTextMeasurer()
    val estiloNombre = MaterialTheme.typography.labelSmall
    val estiloMontoEvento = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum")
    val bandaEventos = with(LocalDensity.current) { (estiloNombre.lineHeight.toDp() + estiloMontoEvento.lineHeight.toDp()) } + 14.dp

    // Accesibilidad TalkBack: descripción sintetizada y acciones directas sin arrastrar.
    val descripcionGrafico = stringResource(
        R.string.analisis_grafico_cd,
        corte.diasHistoricos,
        linea.enCuentas.enPantalla(),
        linea.disponible.enPantalla(),
    )
    val accionesAccesibilidad = recordarAccionesAccesibilidad(corte, indiceInspeccionado, onInspeccionarIndice)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics {
                contentDescription = descripcionGrafico
                customActions = accionesAccesibilidad
            },
    ) {
        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .height(bandaEventos + AltoHorizonte + 6.dp)
                .systemGestureExclusion()
                .gestoInspeccion({ corteActual }, { onInspeccionarActual(it) }, haptica)
                .drawBehind {
                    val n = puntos.size
                    val hoyIdx = corte.indiceHoy
                    val arriba = bandaEventos.toPx()
                    val altoUtil = size.height - arriba - 6.dp.toPx()
                    val franjas = Franjas(n, hoyIdx, size.width)
                    val dw = franjas.pasado
                    val saldos = puntos.map { it.saldo.centavos.toFloat() }
                    val minimo = saldos.min()
                    val bajo = if (minimo < 0f) minimo * 1.15f else 0f
                    val alto = max(saldos.max(), 100f) * 1.04f
                    fun y(v: Float) = arriba + (alto - v) / (alto - bajo) * altoUtil
                    fun c(i: Float) = franjas.centro(i)
                    val y0 = y(0f)
                    val e = progresoTrazado.value
                    val aparecen = ((e * 2f) - 1f).coerceIn(0f, 1f)
                    fun yi(i: Int): Float {
                        val sube = (e * 1.7f - 0.7f * i / (n - 1).coerceAtLeast(1)).coerceIn(0f, 1f)
                        return lerp(y0, y(saldos[i.coerceIn(0, n - 1)]), sube)
                    }

                    // Lo que ya pasó: una masa de tinta, escalón por día; bajo cero, en rojo.
                    val masa = Path().apply {
                        moveTo(0f, y0)
                        for (i in 0..hoyIdx) {
                            lineTo(i * dw + dw * 0.15f, yi(i))
                            lineTo(if (i == hoyIdx) c(i.toFloat()) else (i + 1) * dw - dw * 0.15f, yi(i))
                        }
                        lineTo(c(hoyIdx.toFloat()), y0)
                        close()
                    }
                    clipRect(bottom = y0) { drawPath(masa, colorTinta) }
                    clipRect(top = y0) { drawPath(masa, colorError) }

                    // Lo que viene: una raya por día, porque todavía no es dinero tuyo.
                    // Siempre más angosta que el hueco: juntas no deben verse como un bloque.
                    val grosor = (franjas.futuro * 0.42f).coerceAtMost(4.5.dp.toPx())
                    for (i in hoyIdx + 1 until n) {
                        val negativo = saldos[i] < 0f
                        val elegido = indiceInspeccionado == i
                        val medio = grosor / 2f
                        val fin = if (negativo) max(y0 + medio, yi(i)) else min(y0 - medio, yi(i) + medio)
                        drawLine(
                            color = if (negativo) colorError else colorTinta,
                            start = Offset(c(i.toFloat()), if (negativo) y0 + medio else y0 - medio),
                            end = Offset(c(i.toFloat()), fin),
                            strokeWidth = if (elegido) grosor + 1.5.dp.toPx() else grosor,
                            cap = StrokeCap.Round,
                            alpha = if (elegido || negativo) 1f else 0.62f,
                        )
                    }
                    drawLine(colorSecundario, Offset(0f, y0), Offset(size.width, y0), 1.dp.toPx())

                    if (indiceInspeccionado == null) {
                        // Los pagos e ingresos grandes llevan su nombre, solo los que caben sin encimarse.
                        val tomados = mutableListOf<Pair<Float, Float>>()
                        puntos.withIndex()
                            .filter { it.index > hoyIdx }
                            .flatMap { (i, p) -> p.eventosFuturos.filter { it.tipo == TipoEvento.INGRESO_ESPERADO || it.esSalida }.map { i to it } }
                            .sortedByDescending { it.second.monto.centavos }
                            .forEach { (i, evento) ->
                                if (tomados.size >= 4) return@forEach
                                val entra = evento.tipo == TipoEvento.INGRESO_ESPERADO
                                val nombre = medidor.measure(evento.nombre, estiloNombre.copy(color = colorSecundario), maxLines = 1)
                                val monto = medidor.measure(
                                    (if (entra) "+" else "−") + evento.monto.formatear().removeSuffix(".00"),
                                    estiloMontoEvento.copy(color = if (entra) colorIngreso else colorTinta),
                                )
                                val ancho = max(nombre.size.width, monto.size.width) + 10.dp.toPx()
                                val borde = ancho / 2f + 12.dp.toPx()
                                if (size.width < 2 * borde) return@forEach
                                val x = c(i.toFloat()).coerceIn(borde, size.width - borde)
                                if (x - ancho / 2f < c(hoyIdx.toFloat()) - 8.dp.toPx()) return@forEach
                                if (tomados.any { abs(it.first - x) < (it.second + ancho) / 2f + 8.dp.toPx() }) return@forEach
                                tomados += x to ancho
                                val tope = min(yi(i), yi(i - 1))
                                drawLine(colorLinea, Offset(c(i.toFloat()), nombre.size.height + monto.size.height + 4.dp.toPx()), Offset(c(i.toFloat()), tope - 7.dp.toPx()), 1.5.dp.toPx(), alpha = aparecen)
                                drawText(nombre, topLeft = Offset(x - nombre.size.width / 2f, 0f), alpha = aparecen)
                                val centroMonto = Offset(x, nombre.size.height + monto.size.height / 2f)
                                if (ocultos) {
                                    tapado(monto, centroMonto, colorTinta.copy(alpha = aparecen))
                                } else {
                                    drawText(monto, topLeft = Offset(x - monto.size.width / 2f, nombre.size.height.toFloat()), alpha = aparecen)
                                }
                            }
                        // El día más bajo, el que define tu disponible.
                        corte.indicePuntoMasBajo?.takeIf { it > hoyIdx }?.let { j ->
                            val centro = Offset(c(j.toFloat()), yi(j))
                            drawCircle(colorSuperficie, 5.dp.toPx(), centro, aparecen)
                            drawCircle(if (saldos[j] < 0f) colorError else colorAviso, 5.dp.toPx(), centro, aparecen, Stroke(2.5.dp.toPx()))
                        }
                    }

                    val xc = cursor.value.coerceIn(0f, (n - 1).toFloat())
                    val ic = xc.toInt()
                    val yc = lerp(yi(ic), yi((ic + 1).coerceAtMost(n - 1)), xc - ic)
                    val punto = Offset(c(xc), yc)
                    val leyendo = indiceInspeccionado != null
                    if (leyendo) drawLine(colorSecundario, Offset(punto.x, 8.dp.toPx()), Offset(punto.x, y0), 1.25.dp.toPx())
                    drawCircle(colorSuperficie, (if (leyendo) 11.dp else 9.dp).toPx(), punto)
                    drawCircle(colorIngreso, (if (leyendo) 7.5.dp else 6.dp).toPx(), punto)
                },
        )

        Spacer(Modifier.height(4.dp))

        // Eje X en Compose nativo (sin tope de font_scale = 1.3 y centrado exacto por ancho medido)
        EjeXTemporalNativo(
            diasHistoricos = corte.diasHistoricos,
            fraccionHoy = Franjas(puntos.size, corte.indiceHoy, 1f).centro(corte.indiceHoy.toFloat()),
        )
    }
}

/** TalkBack: saltar al inicio, a hoy, al punto más bajo o restablecer, sin tener que arrastrar. */
@Composable
private fun recordarAccionesAccesibilidad(
    corte: CortePeriodoAnalisis,
    indiceInspeccionado: Int?,
    onInspeccionarIndice: (Int?) -> Unit,
): List<CustomAccessibilityAction> {
    val corteActual by rememberUpdatedState(corte)
    val onInspeccionarActual by rememberUpdatedState(onInspeccionarIndice)
    val etiquetaAccionInicio = stringResource(R.string.analisis_accion_inicio_periodo)
    val etiquetaAccionHoy = stringResource(R.string.analisis_accion_saldo_hoy)
    val etiquetaAccionBajo = stringResource(R.string.analisis_accion_punto_mas_bajo)
    val etiquetaAccionRestablecer = stringResource(R.string.analisis_accion_restablecer)

    return remember(
        corte.indiceHoy,
        corte.indicePuntoMasBajo,
        indiceInspeccionado,
        etiquetaAccionInicio,
        etiquetaAccionHoy,
        etiquetaAccionBajo,
        etiquetaAccionRestablecer,
    ) {
        buildList {
            add(
                CustomAccessibilityAction(etiquetaAccionInicio) {
                    onInspeccionarActual(0)
                    true
                },
            )
            add(
                CustomAccessibilityAction(etiquetaAccionHoy) {
                    onInspeccionarActual(corteActual.indiceHoy)
                    true
                },
            )
            corte.indicePuntoMasBajo?.let { idxBajo ->
                add(
                    CustomAccessibilityAction(etiquetaAccionBajo) {
                        onInspeccionarActual(idxBajo)
                        true
                    },
                )
            }
            if (indiceInspeccionado != null) {
                add(
                    CustomAccessibilityAction(etiquetaAccionRestablecer) {
                        onInspeccionarActual(null)
                        true
                    },
                )
            }
        }
    }
}

/**
 * Arrastrar en horizontal inspecciona día por día con háptica en los días clave. Un gesto
 * vertical se cede al scroll de la pantalla (bloqueo direccional |dx| >= |dy|).
 */
private fun Modifier.gestoInspeccion(
    corteActual: () -> CortePeriodoAnalisis,
    onInspeccionarActual: (Int?) -> Unit,
    haptica: HapticFeedback,
): Modifier = pointerInput(Unit) {
    val touchSlop = viewConfiguration.touchSlop

    // Un día por franja, igual que en el dibujo.
    fun xAIndice(x: Float, totalPuntos: Int): Int =
        Franjas(totalPuntos, corteActual().indiceHoy, size.width.toFloat()).indice(x).coerceIn(0, totalPuntos - 1)

    fun emitirHapticaDeDia(indice: Int) {
        val actual = corteActual()
        val punto = actual.puntosCurva.getOrNull(indice) ?: return
        when {
            indice == actual.indiceHoy ||
                punto.esPuntoMasBajo ||
                punto.esPrimerFaltante -> {
                haptica.performHapticFeedback(HapticFeedbackType.LongPress)
            }
            punto.tieneActividad -> {
                haptica.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
        }
    }

    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        var acumuladoDx = 0f
        var acumuladoDy = 0f
        var scrubbingActivo = false
        var ultimoIndice = -1

        while (true) {
            val evento = awaitPointerEvent()
            val cambio = evento.changes.firstOrNull { it.id == down.id } ?: evento.changes.firstOrNull() ?: break

            if (cambio.changedToUpIgnoreConsumed() || !cambio.pressed) {
                if (scrubbingActivo) {
                    cambio.consume()
                    onInspeccionarActual(null)
                }
                break
            }

            val totalPuntos = corteActual().puntosCurva.size
            if (totalPuntos < 2) break

            val delta = cambio.positionChange()
            if (!scrubbingActivo) {
                acumuladoDx += delta.x
                acumuladoDy += delta.y
                if (abs(acumuladoDx) > touchSlop || abs(acumuladoDy) > touchSlop) {
                    if (abs(acumuladoDx) >= abs(acumuladoDy)) {
                        scrubbingActivo = true
                        cambio.consume()
                        val idxInicial = xAIndice(cambio.position.x, totalPuntos)
                        ultimoIndice = idxInicial
                        onInspeccionarActual(idxInicial)
                        emitirHapticaDeDia(idxInicial)
                    } else {
                        // Gesto vertical: cede el control al verticalScroll de la pantalla.
                        break
                    }
                }
            } else {
                cambio.consume()
                val nuevoIndice = xAIndice(cambio.position.x, totalPuntos)
                if (nuevoIndice != ultimoIndice) {
                    ultimoIndice = nuevoIndice
                    onInspeccionarActual(nuevoIndice)
                    emitirHapticaDeDia(nuevoIndice)
                }
            }
        }
    }
}

@Composable
private fun EjeXTemporalNativo(
    diasHistoricos: Int,
    fraccionHoy: Float,
) {
    val estiloEtiqueta = MaterialTheme.typography.labelSmall.copy(
        fontFeatureSettings = "tnum",
    )
    val etiquetaInicio = stringResource(R.string.analisis_eje_menos_dias, diasHistoricos)
    val etiquetaHoy = stringResource(R.string.hoy)
    val etiquetaFin = stringResource(R.string.analisis_eje_mas_30)

    Layout(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = InsetHorizontalLienzo),
        content = {
            Text(
                text = etiquetaInicio,
                style = estiloEtiqueta,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            Text(
                text = etiquetaHoy,
                style = estiloEtiqueta.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
            Text(
                text = etiquetaFin,
                style = estiloEtiqueta,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        },
    ) { measurables, constraints ->
        val ancho = constraints.maxWidth
        val sueltas = constraints.copy(minWidth = 0, minHeight = 0)
        val pInicio = measurables[0].measure(sueltas)
        val pHoy = measurables[1].measure(sueltas)
        val pFin = measurables[2].measure(sueltas)
        val separacion = 8.dp.roundToPx()

        val xFin = (ancho - pFin.width).coerceAtLeast(0)
        val minXHoy = pInicio.width + separacion
        val maxXHoy = xFin - separacion - pHoy.width
        val centroDeseado = (ancho * fraccionHoy).roundToInt() - pHoy.width / 2

        if (minXHoy <= maxXHoy) {
            val alto = maxOf(pInicio.height, pHoy.height, pFin.height)
            val xHoy = centroDeseado.coerceIn(minXHoy, maxXHoy)
            layout(ancho, alto) {
                pInicio.placeRelative(0, (alto - pInicio.height) / 2)
                pHoy.placeRelative(xHoy, (alto - pHoy.height) / 2)
                pFin.placeRelative(xFin, (alto - pFin.height) / 2)
            }
        } else {
            // A font_scale extremo en pantallas angostas, "Hoy" baja a una segunda línea sin encimarse.
            val altoFila1 = maxOf(pInicio.height, pFin.height)
            val altoTotal = altoFila1 + 2.dp.roundToPx() + pHoy.height
            val xHoy = centroDeseado.coerceIn(0, (ancho - pHoy.width).coerceAtLeast(0))
            layout(ancho, altoTotal) {
                pInicio.placeRelative(0, 0)
                pFin.placeRelative(xFin, 0)
                pHoy.placeRelative(xHoy, altoFila1 + 2.dp.roundToPx())
            }
        }
    }
}

/**
 * Ancho de cada día en el Horizonte. Los próximos 30 días ocupan al menos el 45% del ancho:
 * con 90 días de historia, una raya por día quedaría tan junta que se vería como un bloque.
 */
private class Franjas(n: Int, private val hoy: Int, ancho: Float) {
    private val anchoFuturo = if (n - 1 > hoy) ancho * max((n - 1 - hoy).toFloat() / n, 0.45f) else 0f
    private val inicioFuturo = ancho - anchoFuturo
    val pasado = inicioFuturo / (hoy + 1)
    val futuro = if (n - 1 > hoy) anchoFuturo / (n - 1 - hoy) else pasado

    fun centro(i: Float): Float = if (i <= hoy) (i + 0.5f) * pasado else inicioFuturo + (i - hoy - 0.5f) * futuro

    fun indice(x: Float): Int = if (x < inicioFuturo) (x / pasado).toInt().coerceIn(0, hoy) else hoy + 1 + ((x - inicioFuturo) / futuro).toInt()
}
