package io.github.joako601.finanzas.ui.componentes

import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.Path
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.dp

/**
 * Cambio de pestaña: lo que es igual en las dos (la tarjeta principal y el disponible real) viaja
 * a su lugar, y lo demás se abre en vertical desde esa tarjeta. Nada va de lado: en Kren lo
 * horizontal es dinero que entra o sale.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
private class CambioDePestana(val compartido: SharedTransitionScope, val pagina: AnimatedVisibilityScope) {
    var tarjeta: LayoutCoordinates? by mutableStateOf(null)
}

private val LocalCambioDePestana = staticCompositionLocalOf<CambioDePestana?> { null }

/** Una pestaña dentro del `AnimatedContent` de la barra inferior. */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun AnimatedVisibilityScope.PaginaDePestana(compartido: SharedTransitionScope, contenido: @Composable () -> Unit) {
    val cambio = remember(compartido, this) { CambioDePestana(compartido, this) }
    val avance = transition.animateFloat({ spring(0.94f, 250f, 0.004f) }, label = "avancePestana") {
        if (it == EnterExitState.Visible) 1f else 0f
    }
    val sale = transition.targetState == EnterExitState.PostExit
    Box(
        Modifier
            .fillMaxSize()
            // Lo viejo se va pronto y lo nuevo espera a que se haya ido: sus textos no se enciman.
            .graphicsLayer { alpha = (if (sale) 1f - (1f - avance.value) * 3.2f else avance.value * 1.8f - 0.6f).coerceIn(0f, 1f) }
            .drawWithContent {
                val falta = if (sale) 0f else 1f - avance.value
                if (falta <= 0f) {
                    drawContent()
                    return@drawWithContent
                }
                val tarjeta = cambio.tarjeta?.takeIf { it.isAttached }?.boundsInRoot()?.takeUnless { it.isEmpty }
                if (tarjeta == null) {
                    translate(top = 18.dp.toPx() * falta) { this@drawWithContent.drawContent() }
                } else {
                    clipRect(bottom = tarjeta.top) { translate(top = 18.dp.toPx() * falta) { this@drawWithContent.drawContent() } }
                    clipRect(top = tarjeta.bottom) { translate(top = -30.dp.toPx() * falta) { this@drawWithContent.drawContent() } }
                    // La tarjeta misma no se mueve aquí: la lleva [tarjetaCompartida].
                    clipRect(top = tarjeta.top, bottom = tarjeta.bottom) { this@drawWithContent.drawContent() }
                }
            },
    ) {
        CompositionLocalProvider(LocalCambioDePestana provides cambio) { contenido() }
    }
}

/** La tarjeta principal de la pestaña: se estira hasta ser la de la siguiente. */
@OptIn(ExperimentalSharedTransitionApi::class, ExperimentalMaterial3Api::class)
@Composable
fun Modifier.tarjetaCompartida(): Modifier {
    val cambio = LocalCambioDePestana.current ?: return this
    val encabezado = WindowInsets.statusBars.getTop(LocalDensity.current) + with(LocalDensity.current) { TopAppBarDefaults.TopAppBarExpandedHeight.toPx() }
    // Al viajar se dibuja encima de todo: sin este corte, con la lista recorrida taparía el título.
    val bajoElEncabezado = remember(encabezado) {
        object : SharedTransitionScope.OverlayClip {
            override fun getClipPath(sharedContentState: SharedTransitionScope.SharedContentState, bounds: Rect, layoutDirection: LayoutDirection, density: Density) =
                Path().apply { addRect(Rect(bounds.left, minOf(encabezado, bounds.bottom), bounds.right, bounds.bottom)) }
        }
    }
    return with(cambio.compartido) {
        onGloballyPositioned { cambio.tarjeta = it }.sharedBounds(
            rememberSharedContentState("tarjeta"),
            cambio.pagina,
            // La nueva cubre a la vieja y solo entonces la vieja se quita: el papel nunca se transparenta.
            enter = fadeIn(tween(120)),
            exit = fadeOut(tween(60, delayMillis = 120)),
            boundsTransform = { _, _ -> spring(0.94f, 250f, Rect.VisibilityThreshold) },
            resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
            clipInOverlayDuringTransition = bajoElEncabezado,
        )
    }
}

/** El disponible real: la misma cifra en Inicio y en Análisis, así que viaja en lugar de fundirse. */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.disponibleCompartido(): Modifier {
    val cambio = LocalCambioDePestana.current ?: return this
    return with(cambio.compartido) {
        sharedElement(
            rememberSharedContentState("disponible"),
            cambio.pagina,
            boundsTransform = { _, _ -> spring(0.94f, 250f, Rect.VisibilityThreshold) },
        )
    }
}
