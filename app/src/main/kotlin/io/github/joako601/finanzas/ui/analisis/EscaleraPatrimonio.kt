package io.github.joako601.finanzas.ui.analisis

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import io.github.joako601.finanzas.ui.componentes.recorrerConDedo
import io.github.joako601.finanzas.R
import io.github.joako601.finanzas.core.domain.analisis.CierrePatrimonio
import io.github.joako601.finanzas.core.domain.dinero.Dinero
import io.github.joako601.finanzas.core.ui.rememberAnimacionesDesactivadas
import io.github.joako601.finanzas.ui.formatoMesCorto
import io.github.joako601.finanzas.ui.tema.TemaFinanzas
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.sin

private val Arriba = 38.dp
private val AltoEscalera = 118.dp
private val Orilla = 4.dp

/**
 * Escalera del patrimonio: cada escalón es el cierre de un mes y el último es hoy. Verde si
 * subiste, rojo si bajaste. El punto sube escalón por escalón; al pasar el dedo salta al mes
 * tocado. La escala se acerca a tus cambios: un cambio mínimo se ve como un escalón bajo.
 */
@Composable
internal fun EscaleraPatrimonio(
    cierres: List<CierrePatrimonio>,
    seleccion: Int?,
    onSeleccion: (Int?) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (cierres.isEmpty()) return
    val n = cierres.size
    val ultimo = n - 1
    val valores = cierres.map { it.neto.centavos.toFloat() }
    val minimo = valores.min()
    val maximo = valores.max()
    val medio = (minimo + maximo) / 2f
    // Un cambio mínimo no se dibuja como un salto: el rango nunca baja de $500 ni del 4%.
    val rango = max(maximo - minimo, max(abs(medio) * 0.04f, 50_000f))
    val bajo = medio - rango / 2f
    val alto = medio + rango / 2f

    val sinAnimaciones = rememberAnimacionesDesactivadas()
    val entrada = remember { Animatable(if (sinAnimaciones) 1f else 0f) }
    val cursor = remember(n) { Animatable(ultimo.toFloat()) }
    LaunchedEffect(sinAnimaciones) {
        if (sinAnimaciones) entrada.snapTo(1f) else entrada.animateTo(1f, spring(dampingRatio = 1f, stiffness = 11f, visibilityThreshold = 0.001f))
    }
    LaunchedEffect(seleccion, n) {
        val destino = seleccion
        when {
            sinAnimaciones -> cursor.snapTo((destino ?: ultimo).toFloat())
            destino == null -> cursor.animateTo(ultimo.toFloat(), spring(dampingRatio = 0.95f, stiffness = 60f))
            else -> cursor.animateTo(destino.toFloat(), spring(dampingRatio = 0.9f, stiffness = 190f))
        }
    }

    val tinta = MaterialTheme.colorScheme.onSurface
    val secundario = MaterialTheme.colorScheme.onSurfaceVariant
    val linea = MaterialTheme.colorScheme.outlineVariant
    val ingreso = TemaFinanzas.colores.ingreso
    val gasto = TemaFinanzas.colores.gasto
    val estilo = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum")
    val medidor = rememberTextMeasurer()
    val textoHoy = stringResource(R.string.hoy)
    val etiquetas = cierres.mapIndexed { i, c -> if (i == ultimo) textoHoy else c.fecha.formatoMesCorto() }
    val cero = Dinero.CERO.formatear()
    val altoEtiqueta = with(LocalDensity.current) { estilo.lineHeight.toDp() }
    val orillaPx = with(LocalDensity.current) { Orilla.toPx() }
    val descripcion = stringResource(R.string.analisis_escalera_cd)
    val haptica = LocalHapticFeedback.current
    val onSeleccionActual by rememberUpdatedState(onSeleccion)

    Canvas(
        modifier
            .fillMaxWidth()
            .height(Arriba + AltoEscalera + altoEtiqueta + 14.dp)
            .semantics { contentDescription = descripcion }
            .recorrerConDedo(haptica, { onSeleccionActual(it) }) { p, tamano ->
                ((p.x - orillaPx) / (tamano.width - 2 * orillaPx) * n).toInt().coerceIn(0, ultimo)
            },
    ) {
        val orilla = Orilla.toPx()
        val arriba = Arriba.toPx()
        val altoUtil = AltoEscalera.toPx()
        val paso = (size.width - 2 * orilla) / n
        val grosor = 6.dp.toPx()
        fun y(v: Float) = arriba + (alto - v) / (alto - bajo) * altoUtil
        fun x(i: Float) = orilla + (i + 0.5f) * paso
        val terminado = entrada.value > 0.999f
        val t = if (terminado) cursor.value.coerceIn(0f, ultimo.toFloat()) else entrada.value * ultimo
        val visibles = if (terminado) n.toFloat() else t + 0.55f
        val elegido = seleccion ?: ultimo

        if (bajo < 0f && alto > 0f) {
            drawLine(secundario, Offset(orilla, y(0f)), Offset(size.width - orilla, y(0f)), 1.dp.toPx(), StrokeCap.Round, PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 5.dp.toPx())))
            val r = medidor.measure(cero, estilo.copy(color = secundario))
            drawText(r, topLeft = Offset(size.width - orilla - r.size.width, y(0f) - r.size.height - 2.dp.toPx()))
        }
        for (i in 0 until n) {
            val yi = y(valores[i])
            val inicio = orilla + i * paso
            val visible = i < visibles
            if (i > 0) {
                val antes = y(valores[i - 1])
                if (abs(yi - antes) > 1f) {
                    val color = if (!visible) linea else if (valores[i] >= valores[i - 1]) ingreso else gasto
                    drawLine(color, Offset(inicio, antes), Offset(inicio, yi), grosor, StrokeCap.Round)
                }
            }
            drawLine(
                if (visible) tinta else linea,
                Offset(inicio, yi),
                Offset(inicio + paso, yi),
                grosor,
                StrokeCap.Round,
                alpha = if (seleccion == null || i == seleccion) 1f else 0.35f,
            )
            val r = medidor.measure(
                etiquetas[i],
                if (i == elegido) estilo.copy(color = tinta, fontWeight = FontWeight.SemiBold) else estilo.copy(color = secundario),
            )
            drawText(r, topLeft = Offset(x(i.toFloat()) - r.size.width / 2f, size.height - r.size.height))
        }

        // El punto salta de escalón en escalón; nunca atraviesa la línea.
        val i = floor(t).toInt().coerceAtMost(max(0, n - 2))
        val q = if (n > 1) t - i else 0f
        val suave = q * q * (3 - 2 * q)
        val ya = if (n > 1) lerp(y(valores[i]), y(valores[i + 1]), suave) else y(valores[0])
        val xa = if (n > 1) lerp(x(i.toFloat()), x(i + 1f), q) else x(0f)
        val salto = sin(PI * q.coerceIn(0f, 1f)).toFloat() *
            (14.dp.toPx() + if (n > 1) abs(y(valores[i]) - y(valores[i + 1])) * 0.35f else 0f)
        drawCircle(ingreso, 7.5.dp.toPx(), Offset(xa, ya - 12.dp.toPx() - salto))
    }
}
