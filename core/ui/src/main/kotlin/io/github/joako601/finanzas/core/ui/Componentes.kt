package io.github.joako601.finanzas.core.ui

import android.provider.Settings
import androidx.annotation.RawRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition

/** Lo que se muestra en lugar de un monto en modo discreto. Espacio duro: nunca se parte en dos renglones. */
const val MONTO_OCULTO = "$\u00A0••••"

/**
 * Colores semánticos compartidos por `:core:ui` y las pantallas de `:feature:nube` (paleta "Tinta & Papel").
 *
 * Centraliza el verde de éxito claro/oscuro, el color de contraste sobre verde y los tonos
 * monocromáticos de la mascota para evitar hex duplicados entre Login y MascotaLogin.
 */
object ColoresSemanticos {
    private val ExitoClaro = Color(0xFF16803C)
    private val ExitoOscuro = Color(0xFF30D158)

    @Composable
    @ReadOnlyComposable
    fun esTemaOscuro(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f

    @Composable
    @ReadOnlyComposable
    fun exito(): Color = if (esTemaOscuro()) ExitoOscuro else ExitoClaro

    private val AvisoClaro = Color(0xFFB54708)
    private val AvisoOscuro = Color(0xFFFF9F0A)

    /** Mismo tono que `TemaFinanzas.colores.aviso` de la app: datos viejos o sin conexión. */
    @Composable
    @ReadOnlyComposable
    fun aviso(): Color = if (esTemaOscuro()) AvisoOscuro else AvisoClaro
}

/** Indica si el usuario desactivó las animaciones del sistema (`ANIMATOR_DURATION_SCALE == 0f`). */
@Composable
fun rememberAnimacionesDesactivadas(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        try {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) == 0f
        } catch (_: Throwable) {
            false
        }
    }
}

/**
 * Botón de la acción principal: tinta con texto blanco (blanco con texto negro en oscuro),
 * ancho completo. Con [cargando] muestra el indicador de Kren antes de [texto]; [icono] va en el mismo lugar.
 */
@Composable
fun BotonPrincipal(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    habilitado: Boolean = true,
    cargando: Boolean = false,
    icono: (@Composable () -> Unit)? = null,
) {
    val interaccion = remember { MutableInteractionSource() }
    Button(
        onClick = onClick,
        enabled = habilitado,
        interactionSource = interaccion,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .toqueTactil(interaccion),
        shape = MaterialTheme.shapes.small,
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            // Gris claro con texto oscuro: se distingue del activo y se sigue leyendo (~13:1).
            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            disabledContentColor = MaterialTheme.colorScheme.onSurface,
        ),
    ) {
        if (cargando) {
            CargandoKren(tamano = 24.dp, color = LocalContentColor.current)
            Spacer(Modifier.width(10.dp))
        }
        if (icono != null) {
            icono()
            Spacer(Modifier.width(8.dp))
        }
        Text(texto, style = MaterialTheme.typography.labelLarge)
    }
}

/**
 * Botón de una acción secundaria: borde y texto del color del texto (negro en claro, blanco
 * en oscuro), del mismo tamaño que [BotonPrincipal]. El estilo de Material 3 por omisión
 * los pone grises y parecen deshabilitados; es el mismo trato que "Estado de cuenta".
 */
@Composable
fun BotonSecundario(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    habilitado: Boolean = true,
    icono: (@Composable () -> Unit)? = null,
) {
    val interaccion = remember { MutableInteractionSource() }
    OutlinedButton(
        onClick = onClick,
        enabled = habilitado,
        interactionSource = interaccion,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .toqueTactil(interaccion),
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(
            1.dp,
            if (habilitado) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
        ),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
    ) {
        if (icono != null) {
            icono()
            Spacer(Modifier.width(8.dp))
        }
        Text(texto, style = MaterialTheme.typography.labelLarge)
    }
}

/**
 * Animación Lottie 100% local desde `res/raw/`, respetuosa con movimiento reducido.
 *
 * Si el usuario tiene desactivadas las animaciones del sistema (`ANIMATOR_DURATION_SCALE == 0f`),
 * congela la composición en el último frame (`1f`) para mostrar el ícono completo sin movimiento.
 * Si [descripcionContenido] es `null`, se marca como decorativa para TalkBack.
 */
@Composable
fun AnimacionLottie(
    @RawRes resId: Int,
    modifier: Modifier = Modifier,
    iteraciones: Int = 1,
    descripcionContenido: String? = null,
) {
    val animacionesDesactivadas = rememberAnimacionesDesactivadas()
    val composicion by rememberLottieComposition(LottieCompositionSpec.RawRes(resId))
    val progreso by animateLottieCompositionAsState(
        composition = composicion,
        iterations = iteraciones,
        isPlaying = !animacionesDesactivadas,
    )
    val modificadorSemantica = if (descripcionContenido != null) {
        modifier.semantics { contentDescription = descripcionContenido }
    } else {
        modifier.clearAndSetSemantics {}
    }

    LottieAnimation(
        composition = composicion,
        progress = { if (animacionesDesactivadas) 1f else progreso },
        modifier = modificadorSemantica,
    )
}
