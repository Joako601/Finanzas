package io.github.joako601.finanzas.ui.movimientos

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.util.lerp
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/** El trazo horizontal del "+" de Inicio, que al abrir la hoja viaja hasta volverse su "−". */
internal class TrazoDelMas(private val desde: Offset?) {
    private val x = Animatable(if (desde == null) 1f else 0f)
    private val y = Animatable(if (desde == null) 1f else 0f)
    var hoja: LayoutCoordinates? = null
    var signo: LayoutCoordinates? = null

    val enCamino: Boolean get() = y.value < 0.99f && x.value < 1f

    suspend fun viajar() = coroutineScope {
        launch { x.animateTo(1f, spring(dampingRatio = 0.95f, stiffness = 210f, visibilityThreshold = 0.001f)) }
        launch { y.animateTo(1f, spring(dampingRatio = 0.92f, stiffness = 290f, visibilityThreshold = 0.001f)) }
    }

    /** Dónde va, dentro de la hoja. Se calcula en cada cuadro porque la hoja también se está moviendo. */
    fun lugar(): Offset? {
        val hoja = hoja?.takeIf { it.isAttached } ?: return null
        val signo = signo?.takeIf { it.isAttached } ?: return null
        val inicio = (desde ?: return null) - hoja.positionOnScreen()
        val fin = hoja.localPositionOf(signo, signo.size.toSize().center)
        return Offset(lerp(inicio.x, fin.x, x.value), lerp(inicio.y, fin.y, y.value))
    }
}

/** [desde]: centro del "+" en la pantalla; `null` si la hoja no se abrió con él. */
@Composable
internal fun rememberTrazoDelMas(desde: Offset?): TrazoDelMas {
    val trazo = remember { TrazoDelMas(desde) }
    LaunchedEffect(Unit) { trazo.viajar() }
    return trazo
}

/** En la hoja: dibuja el trazo encima de todo mientras viaja. */
internal fun Modifier.conTrazoDelMas(trazo: TrazoDelMas, color: Color): Modifier =
    onGloballyPositioned { trazo.hoja = it }.drawWithContent {
        drawContent()
        if (trazo.enCamino) trazo.lugar()?.let { raya(color, it) }
    }

/**
 * El signo del monto, hecho con las dos barras: juntas son "−" y al girar una, "+".
 * [clase] va de 0 (gasto) a 1 (ingreso).
 */
internal fun Modifier.signoDeClase(trazo: TrazoDelMas, color: Color, clase: () -> Float): Modifier =
    onGloballyPositioned { trazo.signo = it }.drawBehind {
        if (trazo.enCamino) return@drawBehind
        rotate(clase() * 180f) { raya(color, size.center) }
        rotate(clase() * 90f) { raya(color, size.center) }
    }

private fun DrawScope.raya(color: Color, centro: Offset) {
    val medio = Offset(7.dp.toPx(), 0f)
    drawLine(color, centro - medio, centro + medio, strokeWidth = 2.5.dp.toPx(), cap = StrokeCap.Round)
}
