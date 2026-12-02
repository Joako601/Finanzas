package io.github.joako601.finanzas.nube.componentes

import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.joako601.finanzas.nube.R

/**
 * Indicador de carga de Kren para apartados completos: su punto verde al centro y sus dos
 * barras vueltas arcos que giran alrededor, alargándose y acortándose como si respiraran.
 * Es la única animación de carga o espera de la app: apartados, diálogos y botones (24 dp).
 * Dentro de un botón, [color] = `LocalContentColor.current` para que los arcos se vean sobre
 * su fondo. Con "Quitar animaciones" queda quieto.
 */
@Composable
fun CargandoKren(
    modifier: Modifier = Modifier,
    tamano: Dp = 48.dp,
    descripcion: String = stringResource(R.string.nube_cargando),
    color: Color = MaterialTheme.colorScheme.onSurface,
) {
    val quieto = rememberAnimacionesDesactivadasNube()
    val ciclo = rememberInfiniteTransition(label = "cargandoKren")
    val giro by ciclo.animateFloat(0f, 360f, infiniteRepeatable(tween(1400, easing = LinearEasing)), label = "giro")
    // 0 = arcos cortos, 1 = largos; el punto late al mismo ritmo.
    val respiro by ciclo.animateFloat(
        0f,
        1f,
        infiniteRepeatable(tween(900, easing = EaseInOutSine), RepeatMode.Reverse),
        label = "respiro",
    )
    val colorArcos = color
    val colorPunto = ColoresSemanticosNube.exito()

    Canvas(
        modifier
            .size(tamano)
            .semantics {
                contentDescription = descripcion
                progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
            },
    ) {
        val grosor = size.minDimension * 0.09f
        val radio = size.minDimension / 2f - grosor / 2f
        val esquina = Offset(center.x - radio, center.y - radio)
        val caja = Size(radio * 2f, radio * 2f)
        val r = if (quieto) 0.5f else respiro
        val barrido = 70f + 60f * r
        val inicio = if (quieto) -90f else giro - 90f
        // Las dos barras de Kren, opuestas: una arriba y otra abajo del punto.
        repeat(2) { i ->
            drawArc(
                color = colorArcos,
                startAngle = inicio + i * 180f,
                sweepAngle = barrido,
                useCenter = false,
                topLeft = esquina,
                size = caja,
                style = Stroke(width = grosor, cap = StrokeCap.Round),
            )
        }
        drawCircle(colorPunto, radius = size.minDimension * (0.10f + 0.02f * r), center = center)
    }
}
