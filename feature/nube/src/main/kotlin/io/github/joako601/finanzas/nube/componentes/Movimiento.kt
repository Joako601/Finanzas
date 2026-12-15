package io.github.joako601.finanzas.nube.componentes

import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.animation.togetherWith
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/*
 * Movimiento propio de Kren, "el dinero se mueve como el logo" (D-030):
 * 1. Lo que entra llega por la izquierda y lo que sale se va por la derecha; nada más viaja en horizontal.
 * 2. El monto pesa: recorrido, velocidad y vibración salen de `Dinero.pesoFrenteA`.
 * 3. La tinta se estira: toda selección es una mancha que se alarga y se recoge ([Tinta]).
 * 4. Nunca una cifra falsa ni un adorno.
 *
 * Los resortes no revisan *Quitar animaciones*: con la escala del sistema en 0, Compose ya los
 * termina en el primer cuadro. Solo las esperas (`delay`) tienen que revisarlo.
 */

/** Vibra según lo que pesa el monto: un café apenas se siente; una renta, sí. */
fun HapticFeedback.segunPeso(peso: Float) = performHapticFeedback(
    when {
        peso < 0.12f -> HapticFeedbackType.TextHandleMove
        peso < 0.5f -> HapticFeedbackType.ContextClick
        else -> HapticFeedbackType.LongPress
    },
)

/** Último punto tocado en la ventana de la app (no en una hoja), en coordenadas de la pantalla: de ahí nacen la tinta del modo discreto y los diálogos. */
object UltimoToque {
    var enPantalla: Offset = Offset.Zero
}

/** Un diálogo llega desde el último toque (hasta 60 dp) y se asienta en el centro. */
@Composable
fun Modifier.llegaDelDedo(): Modifier {
    val llegada = remember { Animatable(0f) }
    val dedo = remember { UltimoToque.enPantalla }
    var centro by remember { mutableStateOf<Float?>(null) }
    LaunchedEffect(Unit) { llegada.animateTo(1f, spring(dampingRatio = 0.95f, stiffness = 400f, visibilityThreshold = 0.001f)) }
    return onGloballyPositioned { centro = it.positionOnScreen().y + it.size.height / 2f }
        .graphicsLayer {
            val falta = 1f - llegada.value
            val tope = 120.dp.toPx()
            translationY = falta * (dedo.y - (centro ?: dedo.y)).coerceIn(-tope, tope) * 0.5f
            scaleX = 1f - 0.04f * falta
            scaleY = scaleX
        }
}

/**
 * Cambio de paso o de subpantalla: en vertical, porque de lado solo viaja el dinero. Al avanzar,
 * lo nuevo sube [recorridoPx]; al regresar, baja.
 */
fun cambioVertical(adelante: Boolean, recorridoPx: Int): ContentTransform {
    val signo = if (adelante) 1 else -1
    return (slideInVertically(spring(0.94f, 250f, IntOffset.VisibilityThreshold)) { signo * recorridoPx } + fadeIn(tween(220, delayMillis = 60))) togetherWith
        fadeOut(tween(120))
}

/**
 * Mancha que marca lo elegido en una fila de celdas iguales. El borde que avanza va más rápido
 * que el que lo sigue, así que en el camino se alarga, adelgaza y se recoge al llegar.
 * [inicio] y [fin] se miden en celdas.
 */
class Tinta internal constructor(indice: Int) {
    private val izquierdo = Animatable(indice.toFloat())
    private val derecho = Animatable(indice.toFloat())

    val inicio: Float get() = izquierdo.value
    val fin: Float get() = derecho.value + 1f

    /** Si la mancha ya tapa el centro de esa celda: su texto cambia de color en ese momento. */
    fun cubre(indice: Int): Boolean = indice + 0.5f in inicio..fin

    /** Dónde dibujarla en una fila de [celdas] celdas, con [margen] a cada lado de la celda. */
    fun rectangulo(tamano: Size, celdas: Int, margen: Float): Rect {
        val celda = tamano.width / celdas
        val adelgaza = ((fin - inicio - 1f) * 0.13f).coerceIn(0f, 0.3f)
        val alto = (tamano.height - 2 * margen) * (1f - adelgaza)
        return Rect(Offset(inicio * celda + margen, (tamano.height - alto) / 2), Size((fin - inicio) * celda - 2 * margen, alto))
    }

    internal suspend fun irA(indice: Int) = coroutineScope {
        val adelante = indice > izquierdo.targetValue
        launch { izquierdo.animateTo(indice.toFloat(), borde(delantero = !adelante)) }
        launch { derecho.animateTo(indice.toFloat(), borde(delantero = adelante)) }
    }

    private fun borde(delantero: Boolean) =
        spring(dampingRatio = 0.95f, stiffness = if (delantero) 900f else 230f, visibilityThreshold = 0.001f)
}

@Composable
fun rememberTinta(indice: Int): Tinta {
    val tinta = remember { Tinta(indice) }
    LaunchedEffect(indice) { tinta.irA(indice) }
    return tinta
}

/**
 * Al presionar, todo se hunde los mismos 4 dp desde donde está el dedo (un botón ancho y un
 * ícono ceden igual) y vibra apenas. Al soltar regresa con un rebote corto.
 */
@Composable
fun Modifier.toqueTactil(interactionSource: InteractionSource): Modifier {
    val hundido = remember { Animatable(0f) }
    var dedo by remember { mutableStateOf(Offset.Zero) }
    val haptica = LocalHapticFeedback.current
    LaunchedEffect(interactionSource) {
        interactionSource.interactions.collect { interaccion ->
            when (interaccion) {
                is PressInteraction.Press -> {
                    dedo = interaccion.pressPosition
                    haptica.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    launch { hundido.animateTo(1f, spring(dampingRatio = 0.9f, stiffness = 900f)) }
                }
                is PressInteraction.Release, is PressInteraction.Cancel ->
                    launch { hundido.animateTo(0f, spring(dampingRatio = 0.6f, stiffness = 420f)) }
            }
        }
    }
    return graphicsLayer {
        scaleX = 1f - hundido.value * 4.dp.toPx() / maxOf(size.width, 48.dp.toPx())
        scaleY = scaleX
        if (size.width > 0f && size.height > 0f) transformOrigin = TransformOrigin(dedo.x / size.width, dedo.y / size.height)
    }
}
