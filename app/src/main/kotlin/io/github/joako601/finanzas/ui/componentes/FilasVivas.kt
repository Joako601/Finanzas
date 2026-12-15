package io.github.joako601.finanzas.ui.componentes

import kotlinx.coroutines.launch
import kotlin.math.abs
import androidx.compose.animation.core.animate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.Modifier
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember

private class FilaViva<T>(var valor: T, val visible: MutableTransitionState<Boolean>) {
    /** Lo que le falta para llegar a su lugar después de un cambio de orden. */
    var corrida by mutableFloatStateOf(0f)
    var y = 0f
    var ordenVisto: Any? = null
}

/**
 * Filas de una tarjeta: la que llega abre su lugar, la que se va lo cierra y la que cambia de
 * orden se desliza, sin que las demás brinquen. Las que ya estaban al aparecer la tarjeta no se
 * animan; con [animar] en falso (una búsqueda que cambia con cada letra), ninguna.
 */
@Composable
fun <T> ColumnScope.FilasVivas(
    filas: List<T>,
    clave: (T) -> Any,
    animar: Boolean = true,
    fila: @Composable (indice: Int, T) -> Unit,
) {
    val alcance = rememberCoroutineScope()
    val vivas = remember { mutableMapOf<Any, FilaViva<T>>() }
    val orden = remember(filas, animar) {
        if (!animar) vivas.clear()
        val primeraVez = vivas.isEmpty()
        val nuevas = filas.associateBy(clave)
        // Las que ya terminaron de irse se olvidan en el siguiente cambio.
        val previas = vivas.filterValues { it.visible.currentState || it.visible.targetState }.keys.toList()
        val mezcladas = conLasQueSeVan(previas, nuevas.keys.toList())
        val anteriores = vivas.toMap()
        vivas.clear()
        mezcladas.forEach { id ->
            val viva = anteriores[id] ?: FilaViva(nuevas.getValue(id), MutableTransitionState(primeraVez))
            nuevas[id]?.let { viva.valor = it }
            viva.visible.targetState = id in nuevas
            vivas[id] = viva
        }
        mezcladas
    }
    var siguiente = 0
    orden.forEach { id ->
        val viva = vivas.getValue(id)
        // Las que se van no cuentan: la que queda primera no debe dibujar el divisor de arriba.
        val indice = if (viva.visible.targetState) siguiente++ else siguiente
        key(id) {
            AnimatedVisibility(
                visibleState = viva.visible,
                modifier = Modifier
                    .onPlaced { lugar ->
                        val y = lugar.positionInParent().y
                        val salto = viva.y - y
                        if (viva.ordenVisto != null && viva.ordenVisto !== orden && abs(salto) > 1f) {
                            // Antes de dibujar: en este mismo cuadro sigue donde estaba.
                            viva.corrida = salto
                            alcance.launch {
                                animate(salto, 0f, animationSpec = spring(dampingRatio = 0.88f, stiffness = 200f)) { valor, _ -> viva.corrida = valor }
                            }
                        }
                        viva.y = y
                        viva.ordenVisto = orden
                    }
                    .graphicsLayer { translationY = viva.corrida },
                enter = expandVertically(spring(dampingRatio = 0.95f, stiffness = 300f)) + fadeIn(),
                exit = shrinkVertically(spring(dampingRatio = 1f, stiffness = 210f)) + fadeOut(tween(140)),
            ) { fila(indice, viva.valor) }
        }
    }
}

/** El orden nuevo con las que ya no están, cada una detrás de la que tenía arriba. */
internal fun <K> conLasQueSeVan(previas: List<K>, nuevas: List<K>): List<K> {
    val orden = nuevas.toMutableList()
    previas.forEachIndexed { i, id ->
        if (id !in orden) orden.add(previas.take(i).lastOrNull { it in orden }?.let { orden.indexOf(it) + 1 } ?: 0, id)
    }
    return orden
}
