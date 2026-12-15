package io.github.joako601.finanzas.ui.analisis

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import io.github.joako601.finanzas.R
import io.github.joako601.finanzas.core.domain.analisis.GastoCategoria
import io.github.joako601.finanzas.nube.componentes.rememberAnimacionesDesactivadas
import io.github.joako601.finanzas.ui.componentes.iconoDeCategoria
import androidx.compose.ui.res.stringResource
import kotlin.math.PI
import kotlin.math.sin

private const val FILAS = 5
private const val COLUMNAS = 100 / FILAS

/** Lo que no se ha gastado: los puntos huecos. */
internal const val PUNTOS_LIBRES = -1

/** Puntos de cada categoría: al menos uno y nunca más de cien entre todas. */
internal fun puntosPorCategoria(categorias: List<GastoCategoria>): List<Int> {
    val puntos = categorias.map { it.porcentajeRedondeado.coerceIn(1, 100) }.toMutableList()
    while (puntos.sum() > 100) {
        val mayor = puntos.indices.maxBy { puntos[it] }
        puntos[mayor]--
    }
    return puntos
}

@Composable
internal fun colorDeFila(item: GastoCategoria): ColorCategoria =
    colorDeCategoria(if (item.esAgrupacionOtras) R.drawable.ic_cat_otros else iconoDeCategoria(item.nombre, item.icono))

/**
 * Cien puntos: cada uno es el 1% del dinero que tenías en el periodo. Los llenos ya se fueron
 * y llevan el color de su categoría; los huecos siguen siendo tuyos. Al deslizar el dedo, los
 * de la categoría tocada crecen y los demás se encogen.
 */
@Composable
internal fun CienPuntos(
    categorias: List<GastoCategoria>,
    seleccion: Int?,
    onSeleccion: (Int?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val sinAnimaciones = rememberAnimacionesDesactivadas()
    val puntos = puntosPorCategoria(categorias)
    // A qué categoría pertenece cada punto; PUNTOS_LIBRES para los huecos.
    val duenos = remember(puntos) {
        buildList {
            puntos.forEachIndexed { i, n -> repeat(n) { add(i) } }
            while (size < 100) add(PUNTOS_LIBRES)
        }
    }
    val colores = categorias.map { colorDeFila(it).fondo }
    val hueco = MaterialTheme.colorScheme.onSurfaceVariant
    // Escala de cada grupo; el último es el de los huecos.
    val escalas = (0..categorias.size).map { i ->
        val grupo = if (i == categorias.size) PUNTOS_LIBRES else i
        key(i) {
            animateFloatAsState(
                targetValue = when (seleccion) {
                    null -> 1f
                    grupo -> 1.12f
                    else -> 0.62f
                },
                animationSpec = spring(dampingRatio = 0.95f, stiffness = 520f),
                label = "escalaPuntos",
            )
        }
    }
    val llenado = remember { Animatable(if (sinAnimaciones) 1f else 0f) }
    LaunchedEffect(sinAnimaciones) {
        if (sinAnimaciones) llenado.snapTo(1f) else llenado.animateTo(1f, spring(dampingRatio = 1f, stiffness = 24f, visibilityThreshold = 0.001f))
    }
    val duenosActuales by rememberUpdatedState(duenos)
    val onSeleccionActual by rememberUpdatedState(onSeleccion)
    val haptica = LocalHapticFeedback.current
    val descripcion = stringResource(R.string.analisis_puntos_cd)

    BoxWithConstraints(modifier.fillMaxWidth()) {
        val paso = maxWidth / COLUMNAS
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(paso * FILAS)
                .semantics { contentDescription = descripcion }
                .recorrerConDedo(haptica, { onSeleccionActual(it) }) { posicion, tamano ->
                    val p = tamano.width.toFloat() / COLUMNAS
                    val columna = (posicion.x / p).toInt().coerceIn(0, COLUMNAS - 1)
                    val fila = (posicion.y / p).toInt().coerceIn(0, FILAS - 1)
                    duenosActuales[columna * FILAS + fila]
                },
        ) {
            val p = size.width / COLUMNAS
            val anilloPx = 1.6.dp.toPx()
            for (i in 0 until 100) {
                val dueno = duenos[i]
                val u = (llenado.value * 1.9f - 0.9f * i / 100f).coerceIn(0f, 1f)
                val lleno = if (dueno == PUNTOS_LIBRES) 0f else u
                val escala = escalas[if (dueno == PUNTOS_LIBRES) categorias.size else dueno].value *
                    (1f + 0.35f * sin(PI * u).toFloat() * lleno)
                val alfa = if (seleccion == null || seleccion == dueno) 1f else 0.45f
                val centro = Offset((i / FILAS + 0.5f) * p, (i % FILAS + 0.5f) * p)
                val radio = p * 0.42f * escala
                if (lleno < 0.98f) {
                    drawCircle(hueco, (radio - anilloPx / 2).coerceAtLeast(0f), centro, alfa, Stroke(anilloPx))
                }
                if (lleno > 0.02f) {
                    drawCircle(colores.getOrElse(dueno) { Color.Transparent }, radio * lleno, centro, alfa)
                }
            }
        }
    }
}

/**
 * Tocar y deslizar elige lo que está bajo el dedo; al soltar, nada. Si la pantalla empieza a
 * moverse en vertical, suelta: el gesto es de la pantalla.
 */
internal fun Modifier.recorrerConDedo(
    haptica: HapticFeedback,
    onSeleccion: (Int?) -> Unit,
    queHay: (Offset, IntSize) -> Int,
): Modifier = pointerInput(Unit) {
    awaitEachGesture {
        val abajo = awaitFirstDown(requireUnconsumed = false)
        var ultimo = queHay(abajo.position, size)
        onSeleccion(ultimo)
        haptica.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        while (true) {
            val cambio = awaitPointerEvent(PointerEventPass.Final).changes.firstOrNull { it.id == abajo.id } ?: break
            if (!cambio.pressed || cambio.isConsumed) break
            val ahora = queHay(cambio.position, size)
            if (ahora != ultimo) {
                ultimo = ahora
                onSeleccion(ahora)
                haptica.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
        }
        onSeleccion(null)
    }
}
