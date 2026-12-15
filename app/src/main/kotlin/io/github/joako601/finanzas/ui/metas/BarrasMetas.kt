package io.github.joako601.finanzas.ui.metas

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import io.github.joako601.finanzas.R
import io.github.joako601.finanzas.core.domain.dinero.pesoDeFraccion
import io.github.joako601.finanzas.core.domain.metas.EstadoMetaAhorro
import io.github.joako601.finanzas.core.domain.metas.EstadoRitmoTope
import io.github.joako601.finanzas.nube.componentes.rememberAnimacionesDesactivadas
import io.github.joako601.finanzas.ui.tema.TemaFinanzas
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

/** Al volver a Metas la barra espera a que la pestaña termine de llegar; si no, se mueve sin que nadie la vea. */
private const val ESPERA_PESTANA = 250L

/** Hasta dónde la barra empuja la marca del ritmo, y hasta dónde se sale del riel al excederse. */
private const val EMPUJE_MAXIMO_DP = 13f

/** Desde aquí el exceso ya mide [EMPUJE_MAXIMO_DP]: mover la barra más lejos no se vería. */
private const val FRACCION_MAXIMA = 1.13f

private fun DrawScope.barra(color: Color, x: Float, y: Float, ancho: Float, alto: Float, alfa: Float = 1f) =
    drawRoundRect(color, Offset(x, y), Size(ancho, alto), CornerRadius(alto / 2f), alpha = alfa)

/**
 * Barra de un tope con la marca del día del mes: en un vistazo dice si el gasto va detrás o
 * delante del ritmo. Se mueve desde lo último que se vio, más lento entre más pesa el cambio. Al
 * llegar a la marca la empuja hasta que se suelta, y si el tope se excede se sale del riel por la
 * derecha, como todo lo que sale.
 */
@Composable
internal fun BarraTopeConRitmo(
    fraccionConsumida: Float,
    fraccionMes: Float,
    ritmo: EstadoRitmoTope,
    porcentajeEntero: Int,
    diaDelMes: Int,
    diasDelMes: Int,
    modifier: Modifier = Modifier,
) {
    val quieto = rememberAnimacionesDesactivadas()
    val haptica = LocalHapticFeedback.current
    val alcance = rememberCoroutineScope()
    val densidad = LocalDensity.current.density
    val meta = fraccionConsumida.coerceIn(0f, FRACCION_MAXIMA)
    var vista by rememberSaveable { mutableFloatStateOf(meta) }
    val avance = remember { Animatable(vista) }
    var empuje by remember { mutableFloatStateOf(0f) }
    var golpe by remember { mutableFloatStateOf(0f) }
    var anchoDp by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(meta) {
        if (avance.value == meta) return@LaunchedEffect
        if (!quieto) delay(ESPERA_PESTANA)
        vista = meta
        var pasada = avance.value > fraccionMes
        var excedida = avance.value > 1f

        fun soltarMarca() {
            alcance.launch { animate(empuje, 0f, animationSpec = spring(dampingRatio = 0.28f, stiffness = 420f)) { valor, _ -> empuje = valor } }
        }
        // Otro cambio interrumpió el empujón anterior y la barra ya va adelante: la marca se suelta.
        if (pasada && empuje > 0f) soltarMarca()
        avance.animateTo(
            meta,
            spring(dampingRatio = 0.96f, stiffness = lerp(160f, 60f, pesoDeFraccion(abs(meta - avance.value).toDouble())), visibilityThreshold = 0.001f),
        ) {
            val adelante = (value - fraccionMes) * anchoDp
            if (!pasada && adelante > 0f) {
                empuje = adelante.coerceAtMost(EMPUJE_MAXIMO_DP)
                if (adelante > EMPUJE_MAXIMO_DP) {
                    pasada = true
                    haptica.performHapticFeedback(HapticFeedbackType.ContextClick)
                    soltarMarca()
                }
            }
            if (!excedida && value > 1f) {
                excedida = true
                haptica.performHapticFeedback(HapticFeedbackType.LongPress)
                alcance.launch { animate(0f, 0f, 150f, spring(dampingRatio = 0.35f, stiffness = 420f)) { valor, _ -> golpe = valor } }
            }
        }
        // Se quedó empujándola sin pasarla: la marca dice qué día es, así que siempre vuelve a su lugar.
        if (!pasada && empuje > 0f) soltarMarca()
    }

    val colorPista = MaterialTheme.colorScheme.secondaryContainer
    val colorExceso = MaterialTheme.colorScheme.error
    val colorRelleno = when (ritmo) {
        EstadoRitmoTope.EN_RITMO -> MaterialTheme.colorScheme.onSurface
        EstadoRitmoTope.RITMO_ALTO -> TemaFinanzas.colores.aviso
        EstadoRitmoTope.EXCEDIDO -> colorExceso
    }
    val colorMarca = MaterialTheme.colorScheme.onSurface
    val colorHalo = MaterialTheme.colorScheme.surfaceContainerLowest
    val descripcion = stringResource(R.string.metas_barra_cd, porcentajeEntero, diaDelMes, diasDelMes)

    Spacer(
        modifier
            .fillMaxWidth()
            .height(16.dp)
            .onSizeChanged { anchoDp = it.width / densidad }
            .semantics { contentDescription = descripcion }
            .graphicsLayer { translationX = golpe.dp.toPx() }
            .drawBehind {
                if (size.width <= 0f) return@drawBehind
                val alto = 8.dp.toPx()
                val y = (size.height - alto) / 2f
                val v = avance.value
                barra(colorPista, 0f, y, size.width, alto)
                if (v > 0f) barra(colorRelleno, 0f, y, (size.width * v).coerceIn(alto, size.width), alto)
                if (v > 1f) {
                    val fuera = (4f + (v - 1f) * 70f).coerceAtMost(EMPUJE_MAXIMO_DP).dp.toPx()
                    barra(colorExceso, size.width - alto, y, alto + fuera, alto)
                }

                // Marca del día, con halo del color de la tarjeta para que se lea sobre cualquier relleno.
                val margen = 3.dp.toPx()
                val x = (size.width * fraccionMes.coerceIn(0.02f, 0.98f)).coerceIn(margen, (size.width - margen).coerceAtLeast(margen)) + empuje.dp.toPx()
                val arriba = Offset(x, 1.dp.toPx())
                val abajo = Offset(x, size.height - 1.dp.toPx())
                rotate(empuje * 1.4f, Offset(x, size.height / 2f)) {
                    drawLine(colorHalo, arriba, abajo, 4.dp.toPx(), StrokeCap.Round)
                    drawLine(colorMarca, arriba, abajo, 2.dp.toPx(), StrokeCap.Round)
                }
            },
    )
}

/**
 * Barra de una meta de ahorro. Al completarla se parte en dos, las dos mitades forman el logo y
 * brota el punto: es la única celebración de la app, y el logo se queda como sello de la meta.
 */
@Composable
internal fun BarraProgresoMeta(
    fraccion: Float,
    estado: EstadoMetaAhorro,
    porcentajeEntero: Int,
    modifier: Modifier = Modifier,
) {
    val quieto = rememberAnimacionesDesactivadas()
    val haptica = LocalHapticFeedback.current
    val completa = estado == EstadoMetaAhorro.COMPLETADA
    val meta = if (completa) 1f else fraccion.coerceIn(0f, 1f)
    var vista by rememberSaveable { mutableFloatStateOf(meta) }
    var sellada by rememberSaveable { mutableStateOf(completa) }
    val avance = remember { Animatable(vista) }
    val sello = remember { Animatable(if (sellada) 1f else 0f) }
    val punto = remember { Animatable(if (sellada) 1f else 0f) }

    LaunchedEffect(meta, completa) {
        if (avance.value == meta && sello.value == (if (completa) 1f else 0f) && punto.value == sello.value) return@LaunchedEffect
        if (!quieto) delay(ESPERA_PESTANA)
        vista = meta
        sellada = completa
        if (completa) {
            avance.animateTo(1f, spring(dampingRatio = 1f, stiffness = 130f, visibilityThreshold = 0.004f))
            haptica.performHapticFeedback(HapticFeedbackType.ContextClick)
            sello.animateTo(1f, spring(dampingRatio = 0.8f, stiffness = 150f, visibilityThreshold = 0.002f))
            haptica.performHapticFeedback(HapticFeedbackType.LongPress)
            punto.animateTo(1f, spring(dampingRatio = 0.42f, stiffness = 300f, visibilityThreshold = 0.005f))
        } else {
            // Se retiró dinero de una meta cumplida: el logo se vuelve a cerrar en barra.
            coroutineScope {
                launch { punto.animateTo(0f, spring(dampingRatio = 1f, stiffness = 520f)) }
                launch { sello.animateTo(0f, spring(dampingRatio = 1f, stiffness = 260f)) }
                launch { avance.animateTo(meta, spring(dampingRatio = 1f, stiffness = 130f, visibilityThreshold = 0.001f)) }
            }
        }
    }

    val colorPista = MaterialTheme.colorScheme.secondaryContainer
    val colorTinta = MaterialTheme.colorScheme.onSurface
    val colorRelleno = if (estado == EstadoMetaAhorro.FECHA_ALCANZADA) TemaFinanzas.colores.aviso else colorTinta
    val colorPunto = TemaFinanzas.colores.ingreso
    val descripcion = stringResource(R.string.metas_ahorro_barra_cd, porcentajeEntero)

    Spacer(
        modifier
            .fillMaxWidth()
            .semantics { contentDescription = descripcion }
            .layout { medible, limites ->
                val alto = lerp(ALTO_BARRA_DP, LADO_SELLO_DP, sello.value).coerceAtLeast(ALTO_BARRA_DP).dp.roundToPx()
                val hijo = medible.measure(Constraints.fixed(limites.maxWidth, alto))
                layout(hijo.width, alto) { hijo.place(0, 0) }
            }
            .drawBehind {
                if (size.width <= 0f) return@drawBehind
                val q = sello.value
                // Medidas del logo en su cuadro de 66 unidades (`ic_launcher_frente.xml`).
                val u = LADO_SELLO_DP.dp.toPx() / 66f
                val izquierda = (size.width - 66f * u) / 2f
                val grosor = lerp(ALTO_BARRA_DP.dp.toPx(), 8.5f * u, q)
                barra(colorPista, 0f, 0f, size.width, ALTO_BARRA_DP.dp.toPx(), alfa = (1f - 4f * q).coerceIn(0f, 1f))
                if (avance.value > 0f) {
                    val ancho = lerp((size.width * avance.value).coerceIn(grosor, size.width), 36.5f * u, q)
                    val color = lerp(colorRelleno, colorTinta, q.coerceIn(0f, 1f))
                    barra(color, lerp(0f, izquierda + 8.75f * u, q), lerp(0f, 12.75f * u, q), ancho, grosor)
                    if (q > 0f) barra(color, lerp(0f, izquierda + 20.75f * u, q), lerp(0f, 44.75f * u, q), ancho, grosor)
                }
                val radio = 5.5f * u * punto.value.coerceAtLeast(0f)
                if (radio > 0f) drawCircle(colorPunto, radio, Offset(size.width / 2f, 33f * u))
            },
    )
}

private const val ALTO_BARRA_DP = 8f
private const val LADO_SELLO_DP = 84f
