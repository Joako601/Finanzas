package io.github.joako601.finanzas.ui.analisis

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import io.github.joako601.finanzas.R
import io.github.joako601.finanzas.core.domain.analisis.FlujoDia
import io.github.joako601.finanzas.core.domain.analisis.PeriodoAnalisis
import io.github.joako601.finanzas.nube.componentes.rememberAnimacionesDesactivadas
import io.github.joako601.finanzas.ui.componentes.LocalMontosOcultos
import io.github.joako601.finanzas.ui.formatoDiaCorto
import io.github.joako601.finanzas.ui.formatoDiaSemana
import io.github.joako601.finanzas.ui.formatoMesCorto
import io.github.joako601.finanzas.ui.tema.TemaFinanzas
import kotlinx.datetime.LocalDate
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

private val RadioAro = 98.dp
private val LargoRayo = 26.dp
private const val HUECO_GRADOS = 16f

/**
 * Reloj del flujo: los días del periodo dan la vuelta. Lo que entra apunta hacia adentro y lo
 * que sale se va hacia afuera; el largo está suavizado (raíz cuadrada) para que un café se vea
 * junto a la renta. Girar el dedo sobre el aro lee un día; el centro y las orillas siguen
 * moviendo la pantalla.
 */
@Composable
internal fun RelojFlujo(
    dias: List<FlujoDia>,
    hoy: LocalDate,
    primerRegistro: LocalDate?,
    periodo: PeriodoAnalisis,
    modifier: Modifier = Modifier,
) {
    if (dias.isEmpty()) return
    val n = dias.size
    val indiceHoy = dias.indexOfFirst { it.fecha == hoy }.takeIf { it >= 0 } ?: if (dias.last().fecha < hoy) n - 1 else 0
    val libres = dias.withIndex().count { (i, d) ->
        i <= indiceHoy && primerRegistro != null && d.fecha >= primerRegistro && !d.salidas.esPositivo
    }
    val tope = dias.maxOf { maxOf(it.entradas.centavos, it.salidas.centavos) }.coerceAtLeast(1L).toFloat()

    val sinAnimaciones = rememberAnimacionesDesactivadas()
    val haptica = LocalHapticFeedback.current
    var seleccion by remember(dias.first().fecha, n) { mutableStateOf<Int?>(null) }
    val entrada = remember(dias.first().fecha, n) { Animatable(if (sinAnimaciones) 1f else 0f) }
    val cursor = remember(dias.first().fecha, n) { Animatable(indiceHoy.toFloat()) }
    LaunchedEffect(entrada, sinAnimaciones) {
        if (sinAnimaciones) entrada.snapTo(1f) else entrada.animateTo(1f, spring(dampingRatio = 1f, stiffness = 9f, visibilityThreshold = 0.001f))
    }
    LaunchedEffect(seleccion, indiceHoy) {
        val destino = seleccion
        when {
            sinAnimaciones -> cursor.snapTo((destino ?: indiceHoy).toFloat())
            destino == null -> cursor.animateTo(indiceHoy.toFloat(), spring(dampingRatio = 1f, stiffness = 70f))
            else -> {
                if (abs(destino - cursor.value) > n / 2f) cursor.snapTo(destino.toFloat())
                cursor.animateTo(destino.toFloat(), spring(dampingRatio = 0.95f, stiffness = 700f))
            }
        }
    }

    val etiquetas = remember(dias, periodo) { etiquetasDelReloj(dias, periodo) }
    val tinta = MaterialTheme.colorScheme.onSurface
    val secundario = MaterialTheme.colorScheme.onSurfaceVariant
    val linea = MaterialTheme.colorScheme.outlineVariant
    val superficie = MaterialTheme.colorScheme.surfaceContainerLowest
    val ingreso = TemaFinanzas.colores.ingreso
    val gasto = TemaFinanzas.colores.gasto
    val ocultos = LocalMontosOcultos.current
    val medidor = rememberTextMeasurer()
    val estiloChico = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum", textAlign = TextAlign.Center)
    val estiloMonto = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum", textAlign = TextAlign.Center)
    val estiloGrande = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum")
    val textoLibres = pluralStringResource(R.plurals.analisis_dias_sin_gastar, libres)
    val sinMovimientos = stringResource(R.string.analisis_sin_movimientos)
    val aunNoLlega = stringResource(R.string.analisis_aun_no_llega)
    val textoHoy = stringResource(R.string.hoy)
    val descripcion = stringResource(R.string.analisis_reloj_cd)
    val diaEnCentro = seleccion ?: indiceHoy.takeIf { periodo == PeriodoAnalisis.HOY || primerRegistro == hoy }
    val fechaCentro = diaEnCentro?.let { dias[it].fecha }
    val tituloCentro = when (fechaCentro) {
        null -> ""
        hoy -> textoHoy
        else -> fechaCentro.formatoDiaCorto(hoy).replaceFirstChar { it.titlecase() }
    }
    val montosCentro = diaEnCentro?.let { i ->
        listOfNotNull(
            dias[i].entradas.takeIf { it.esPositivo }?.let { "+" + it.formatear() to ingreso },
            dias[i].salidas.takeIf { it.esPositivo }?.let { "−" + it.formatear() to gasto },
        )
    }.orEmpty()
    val onSeleccionActual by rememberUpdatedState<(Int?) -> Unit>({ nuevo ->
        if (nuevo != seleccion) {
            if (nuevo != null) haptica.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            seleccion = nuevo
        }
    })

    Canvas(
        modifier
            .fillMaxWidth()
            .height((RadioAro + LargoRayo + 24.dp) * 2)
            .semantics { contentDescription = descripcion }
            .pointerInput(n) {
                val interior = (RadioAro - LargoRayo).toPx()
                val exterior = (RadioAro + LargoRayo + 22.dp).toPx()
                fun diaEn(p: Offset): Int {
                    var grados = atan2(p.y - size.height / 2f, p.x - size.width / 2f) * 180f / PI.toFloat() + 90f
                    if (grados < 0f) grados += 360f
                    return ((grados - HUECO_GRADOS / 2f) / (360f - HUECO_GRADOS) * n).toInt().coerceIn(0, n - 1)
                }
                awaitEachGesture {
                    val abajo = awaitFirstDown(requireUnconsumed = false)
                    val r = hypot(abajo.position.x - size.width / 2f, abajo.position.y - size.height / 2f)
                    // Solo el aro atrapa el dedo; el centro y las orillas mueven la pantalla.
                    if (r !in interior..exterior) return@awaitEachGesture
                    abajo.consume()
                    onSeleccionActual(diaEn(abajo.position))
                    while (true) {
                        val cambio = awaitPointerEvent().changes.firstOrNull { it.id == abajo.id } ?: break
                        if (!cambio.pressed) break
                        cambio.consume()
                        onSeleccionActual(diaEn(cambio.position))
                    }
                    onSeleccionActual(null)
                }
            },
    ) {
        val centro = Offset(size.width / 2f, size.height / 2f)
        val ra = RadioAro.toPx()
        val la = LargoRayo.toPx()
        val grosor = (if (n < 10) 10.dp else if (n < 40) 8.dp else 3.4.dp).toPx()
        val terminado = entrada.value > 0.999f
        val t = if (terminado) cursor.value.coerceIn(0f, (n - 1).toFloat()) else entrada.value * indiceHoy
        fun angulo(i: Float) = ((-90f + HUECO_GRADOS / 2f + (i + 0.5f) / n * (360f - HUECO_GRADOS)) * PI / 180f).toFloat()
        fun punto(a: Float, r: Float) = Offset(centro.x + cos(a) * r, centro.y + sin(a) * r)
        fun rayo(a: Float, desde: Float, hasta: Float, color: Color, alfa: Float) =
            drawLine(color, punto(a, desde), punto(a, hasta), grosor, StrokeCap.Round, alpha = alfa)

        for (i in 0 until n) {
            val a = angulo(i.toFloat())
            val pasado = i <= indiceHoy
            val crece = if (terminado) 1f else ((t - i) / 1.5f + 0.3f).coerceIn(0f, 1f)
            val alfa = when {
                seleccion != null -> if (i == seleccion) 1f else 0.22f
                periodo == PeriodoAnalisis.HOY && i != indiceHoy -> 0.3f
                else -> 1f
            }
            drawCircle(if (pasado) secundario else linea, (if (n > 40) 1.2.dp else 2.dp).toPx(), punto(a, ra), if (pasado) alfa else 1f)
            if (!pasado || crece <= 0f) continue
            val b = grosor / 2f
            val sale = dias[i].salidas.centavos
            val entra = dias[i].entradas.centavos
            if (sale > 0) rayo(a, ra + 11.dp.toPx() + b, ra + 11.dp.toPx() + b + (la * sqrt(sale / tope) * crece - b).coerceAtLeast(0.1f), tinta, alfa)
            if (entra > 0) rayo(a, ra - 11.dp.toPx() - b, ra - 11.dp.toPx() - b - (la * sqrt(entra / tope) * crece - b).coerceAtLeast(0.1f), ingreso, alfa)
        }

        etiquetas.forEach { (i, texto) ->
            val estilo = if (i == seleccion) estiloChico.copy(fontWeight = FontWeight.SemiBold, color = tinta) else estiloChico.copy(color = secundario)
            centrado(medidor.measure(texto, estilo), punto(angulo(i.toFloat()), ra + la + 20.dp.toPx()))
        }

        val pc = punto(angulo(t), ra)
        drawCircle(superficie, 9.5.dp.toPx(), pc)
        drawCircle(ingreso, 7.dp.toPx(), pc)

        val ancho = Constraints(maxWidth = ((ra - la) * 2f - 16.dp.toPx()).toInt().coerceAtLeast(1))
        if (diaEnCentro == null) {
            val numero = medidor.measure(libres.toString(), estiloGrande.copy(color = tinta))
            val leyenda = medidor.measure(textoLibres, estiloChico.copy(color = secundario), constraints = ancho)
            val alto = numero.size.height + leyenda.size.height
            centrado(numero, Offset(centro.x, centro.y - alto / 2f + numero.size.height / 2f))
            centrado(leyenda, Offset(centro.x, centro.y + alto / 2f - leyenda.size.height / 2f))
        } else {
            val titulo = medidor.measure(tituloCentro, estiloChico.copy(color = secundario), constraints = ancho)
            val renglones = montosCentro.map { (texto, color) -> medidor.measure(texto, estiloMonto.copy(color = color)) }
            val vacio = medidor.measure(if (diaEnCentro > indiceHoy) aunNoLlega else sinMovimientos, estiloChico.copy(color = secundario))
            val cuerpo = renglones.ifEmpty { listOf(vacio) }
            var y = centro.y - (titulo.size.height + cuerpo.sumOf { it.size.height }) / 2f
            centrado(titulo, Offset(centro.x, y + titulo.size.height / 2f))
            y += titulo.size.height
            cuerpo.forEach { r ->
                val c = Offset(centro.x, y + r.size.height / 2f)
                if (ocultos && renglones.isNotEmpty()) tapado(r, c, tinta) else centrado(r, c)
                y += r.size.height
            }
        }
    }
}

private fun DrawScope.centrado(texto: TextLayoutResult, centro: Offset) =
    drawText(texto, topLeft = Offset(centro.x - texto.size.width / 2f, centro.y - texto.size.height / 2f))

/** Modo discreto: el monto se vuelve una barra de tinta del mismo largo. */
internal fun DrawScope.tapado(texto: TextLayoutResult, centro: Offset, tinta: Color) {
    val alto = texto.size.height * 0.5f
    drawRoundRect(
        color = tinta,
        topLeft = Offset(centro.x - texto.size.width / 2f, centro.y - alto / 2f),
        size = Size(texto.size.width.toFloat(), alto),
        cornerRadius = CornerRadius(alto / 2f),
    )
}

private fun etiquetasDelReloj(dias: List<FlujoDia>, periodo: PeriodoAnalisis): List<Pair<Int, String>> =
    dias.mapIndexedNotNull { i, d ->
        val dia = d.fecha.day
        when (periodo) {
            PeriodoAnalisis.HOY -> i to d.fecha.formatoDiaSemana()
            PeriodoAnalisis.TRES_MESES -> if (dia == 1) i to d.fecha.formatoMesCorto() else null
            else -> when {
                periodo == PeriodoAnalisis.TREINTA_DIAS && dia == 1 -> i to d.fecha.formatoMesCorto()
                dia in setOf(1, 8, 15, 22, 29) -> i to dia.toString()
                else -> null
            }
        }
    }
