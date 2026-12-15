package io.github.joako601.finanzas.core.voz

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

private const val ANILLOS = 3

/**
 * El dictado en marcha: un círculo negro con el micrófono y anillos que laten con tu voz,
 * lo que vas diciendo en grande palabra por palabra, y tres puntos mientras lo procesa.
 * Tocar el círculo termina de escuchar. Con "Quitar animaciones" todo queda quieto.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun EscuchaViva(dictado: DictadoLocal, estado: EstadoDictado, ejemplo: String, quieto: Boolean) {
    val colores = MaterialTheme.colorScheme
    val mensaje = stringResource(
        when (estado) {
            EstadoDictado.PROCESANDO -> R.string.voz_procesando
            EstadoDictado.NO_TE_ENTENDI -> R.string.voz_no_te_entendi
            else -> R.string.voz_escuchando
        },
    )

    // "No te entendí": un leve sacudón de lado a lado, como un "no" con la cabeza.
    val sacudon = remember { Animatable(0f) }
    LaunchedEffect(estado) {
        if (estado == EstadoDictado.NO_TE_ENTENDI && !quieto) {
            sacudon.animateTo(
                0f,
                keyframes {
                    durationMillis = 360
                    -10f at 60
                    9f at 140
                    -6f at 220
                    3f at 290
                },
            )
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .graphicsLayer { translationX = sacudon.value * density },
    ) {
        CirculoMicrofono(dictado, estado, quieto)

        Text(
            mensaje,
            style = MaterialTheme.typography.bodyMedium,
            color = if (estado == EstadoDictado.NO_TE_ENTENDI) colores.error else colores.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )

        if (estado == EstadoDictado.ESCUCHANDO) {
            val palabras = dictado.parcial.split(' ').filter { it.isNotBlank() }
            if (palabras.isEmpty()) {
                Text(
                    ejemplo,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colores.outline,
                    textAlign = TextAlign.Center,
                )
            } else {
                // Cada palabra nueva entra con un fundido; las que ya estaban no se mueven.
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    palabras.forEachIndexed { i, palabra ->
                        key(i, palabra) { PalabraQueAparece(palabra, quieto) }
                    }
                }
            }
            Text(
                stringResource(R.string.voz_como_terminar),
                style = MaterialTheme.typography.bodySmall,
                color = colores.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        // Salida siempre a mano: corta sin procesar lo dicho.
        if (estado == EstadoDictado.ESCUCHANDO || estado == EstadoDictado.PROCESANDO) {
            TextButton(onClick = dictado::cancelar, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.voz_cancelar), color = colores.onSurfaceVariant)
            }
        }
    }
}

/** El círculo negro de 64 dp. Escuchando: anillos que laten con el volumen. Procesando: tres puntos. */
@Composable
private fun CirculoMicrofono(dictado: DictadoLocal, estado: EstadoDictado, quieto: Boolean) {
    val colores = MaterialTheme.colorScheme
    val escuchando = estado == EstadoDictado.ESCUCHANDO
    val procesando = estado == EstadoDictado.PROCESANDO
    // El volumen llega a saltos; el resorte lo vuelve un latido suave.
    val volumen by animateFloatAsState(
        if (escuchando && !quieto) dictado.nivel else 0f,
        spring(dampingRatio = 0.7f, stiffness = 300f),
        label = "volumen",
    )
    val ciclo = rememberInfiniteTransition(label = "anillos")
    val fase by ciclo.animateFloat(
        0f,
        1f,
        infiniteRepeatable(tween(1800, easing = LinearEasing)),
        label = "fase",
    )
    val colorAnillo = colores.primary

    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(140.dp)) {
        if (escuchando && !quieto) {
            Canvas(Modifier.matchParentSize()) {
                val base = 32.dp.toPx()
                val alcance = 38.dp.toPx() * (0.35f + 0.65f * volumen)
                repeat(ANILLOS) { i ->
                    // Anillos escalonados que nacen del círculo y se desvanecen al crecer.
                    val t = (fase + i / ANILLOS.toFloat()) % 1f
                    drawCircle(
                        color = colorAnillo,
                        radius = base + alcance * t,
                        alpha = (1f - t) * (0.12f + 0.25f * volumen),
                    )
                }
            }
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(64.dp)
                .background(colores.primary, CircleShape)
                .clickable(
                    enabled = escuchando || estado == EstadoDictado.NO_TE_ENTENDI,
                    onClickLabel = stringResource(if (escuchando) R.string.voz_detener else R.string.voz_otra_vez),
                    role = Role.Button,
                    onClick = dictado::alternar,
                ),
        ) {
            if (procesando) {
                Puntos(quieto)
            } else {
                Icon(
                    painterResource(R.drawable.ic_microfono),
                    contentDescription = stringResource(if (escuchando) R.string.voz_detener else R.string.voz_otra_vez),
                    tint = colores.onPrimary,
                )
            }
        }
    }
}

/** Tres puntos que laten uno tras otro mientras el teléfono entiende lo dicho. */
@Composable
private fun Puntos(quieto: Boolean) {
    val ciclo = rememberInfiniteTransition(label = "puntos")
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        repeat(3) { i ->
            val escala by ciclo.animateFloat(
                0.6f,
                1f,
                infiniteRepeatable(tween(420, delayMillis = i * 140), RepeatMode.Reverse),
                label = "punto$i",
            )
            Box(
                Modifier
                    .size(7.dp)
                    .graphicsLayer {
                        val e = if (quieto) 1f else escala
                        scaleX = e
                        scaleY = e
                    }
                    .background(MaterialTheme.colorScheme.onPrimary, CircleShape),
            )
        }
    }
}

@Composable
private fun PalabraQueAparece(palabra: String, quieto: Boolean) {
    val alfa = remember { Animatable(if (quieto) 1f else 0f) }
    LaunchedEffect(Unit) { alfa.animateTo(1f, tween(220)) }
    Text(
        palabra,
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.graphicsLayer {
            alpha = alfa.value
            translationY = (1f - alfa.value) * 6.dp.toPx()
        },
    )
}

/** Vibración suave al empezar a escuchar, de confirmación al entender y de rechazo si no. */
@Composable
internal fun VibrarAlCambiar(estado: EstadoDictado, aciertos: Int) {
    val haptica = LocalHapticFeedback.current
    LaunchedEffect(aciertos) {
        if (aciertos > 0) haptica.performHapticFeedback(HapticFeedbackType.Confirm)
    }
    var anterior by remember { mutableStateOf(estado) }
    LaunchedEffect(estado) {
        when {
            estado == EstadoDictado.ESCUCHANDO && anterior != EstadoDictado.ESCUCHANDO ->
                haptica.performHapticFeedback(HapticFeedbackType.ToggleOn)
            estado == EstadoDictado.NO_TE_ENTENDI && anterior != EstadoDictado.NO_TE_ENTENDI ->
                haptica.performHapticFeedback(HapticFeedbackType.Reject)
        }
        anterior = estado
    }
}

/** `ANIMATOR_DURATION_SCALE == 0`: el usuario pidió quitar animaciones. */
@Composable
internal fun rememberSinAnimaciones(): Boolean {
    val contexto = LocalContext.current
    return remember(contexto) {
        try {
            Settings.Global.getFloat(contexto.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        } catch (_: Throwable) {
            false
        }
    }
}
