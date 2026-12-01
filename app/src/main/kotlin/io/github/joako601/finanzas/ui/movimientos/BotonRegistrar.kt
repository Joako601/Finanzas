package io.github.joako601.finanzas.ui.movimientos

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import io.github.joako601.finanzas.R
import io.github.joako601.finanzas.ui.componentes.rememberAnimacionesDesactivadas
import io.github.joako601.finanzas.ui.componentes.toqueTactil
import io.github.joako601.finanzas.core.voz.R as RVoz

/**
 * El "+" de Inicio. Si el teléfono puede dictar, al tocarlo gira a "×", oscurece la pantalla
 * y despliega "Por voz" y "Escribir" desde el botón; si no, abre la hoja de registro directo.
 */
@Composable
internal fun BotonRegistrar(onEscribir: () -> Unit, onPorVoz: (() -> Unit)?) {
    val abierto = remember { MutableTransitionState(false) }
    var limites by remember { mutableStateOf(Rect.Zero) }

    FloatingActionButton(
        onClick = { if (onPorVoz == null) onEscribir() else abierto.targetState = true },
        shape = CircleShape,
        modifier = Modifier
            // En pantalla, no en ventana: el Popup es otra ventana y empieza en otro lugar.
            .onGloballyPositioned { limites = Rect(it.positionOnScreen(), it.size.toSize()) }
            // Mientras el menú está abierto, la "×" del menú ocupa su lugar.
            .graphicsLayer { alpha = if (abierto.currentState || abierto.targetState) 0f else 1f },
    ) {
        Icon(painterResource(R.drawable.ic_agregar), contentDescription = stringResource(R.string.registrar))
    }

    // El Popup vive mientras anima la salida, no solo mientras está abierto.
    if (onPorVoz != null && (abierto.currentState || abierto.targetState)) {
        val cerrar = { abierto.targetState = false }
        Popup(
            popupPositionProvider = PantallaCompleta,
            onDismissRequest = cerrar,
            // Sin recorte: el velo cubre también la barra de estado y la de navegación.
            properties = PopupProperties(focusable = true, clippingEnabled = false),
        ) {
            MenuDesplegado(
                abierto = abierto,
                limitesBoton = limites,
                cerrar = cerrar,
                opciones = listOf(
                    Opcion(RVoz.drawable.ic_microfono, R.string.registrar_por_voz) { cerrar(); onPorVoz() },
                    Opcion(R.drawable.ic_escribir, R.string.registrar_escribiendo) { cerrar(); onEscribir() },
                ),
            )
        }
    }
}

private class Opcion(@DrawableRes val icono: Int, val texto: Int, val accion: () -> Unit)

@Composable
@OptIn(ExperimentalAnimationApi::class)
private fun MenuDesplegado(
    abierto: MutableTransitionState<Boolean>,
    limitesBoton: Rect,
    cerrar: () -> Unit,
    opciones: List<Opcion>,
) {
    val sinAnimaciones = rememberAnimacionesDesactivadas()
    val transicion = rememberTransition(abierto, label = "menuRegistrar")
    val resorte = spring<Float>(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)
    val giro by transicion.animateFloat({ if (sinAnimaciones) tween(0) else resorte }, label = "giro") { if (it) 45f else 0f }
    val velo by transicion.animateFloat({ tween(if (sinAnimaciones) 120 else 300) }, label = "velo") { if (it) 0.5f else 0f }

    var origen by remember { mutableStateOf(Offset.Zero) }
    Box(
        Modifier
            .fillMaxSize()
            .onGloballyPositioned { origen = it.positionOnScreen() }
            .background(Color.Black.copy(alpha = velo))
            .clickable(interactionSource = null, indication = null, onClick = cerrar),
    ) {
        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            // La columna termina justo donde está el "+", así la "×" queda encima de él.
            modifier = Modifier.layout { medible, restricciones ->
                val p = medible.measure(restricciones.copy(minWidth = 0, minHeight = 0))
                layout(restricciones.maxWidth, restricciones.maxHeight) {
                    p.place(
                        (limitesBoton.right - origen.x).toInt() - p.width,
                        (limitesBoton.bottom - origen.y).toInt() - p.height,
                    )
                }
            },
        ) {
            opciones.forEachIndexed { i, opcion ->
                // La de más abajo sale primero; entrar tarda 300 ms y salir 220 ms (Seda iOS).
                val retraso = (opciones.lastIndex - i) * 40
                transicion.AnimatedVisibility(
                    visible = { it },
                    enter = if (sinAnimaciones) {
                        fadeIn(tween(120))
                    } else {
                        fadeIn(tween(300, retraso)) +
                            slideInVertically(tween(300, retraso)) { it / 2 } +
                            scaleIn(tween(300, retraso), initialScale = 0.85f, transformOrigin = TransformOrigin(1f, 1f))
                    },
                    exit = if (sinAnimaciones) {
                        fadeOut(tween(120))
                    } else {
                        fadeOut(tween(220)) + slideOutVertically(tween(220)) { it / 3 } +
                            scaleOut(tween(220), targetScale = 0.9f, transformOrigin = TransformOrigin(1f, 1f))
                    },
                ) {
                    FilaOpcion(opcion)
                }
            }
            FloatingActionButton(onClick = cerrar, shape = CircleShape) {
                Icon(
                    painterResource(R.drawable.ic_agregar),
                    contentDescription = stringResource(R.string.registrar_cerrar_opciones),
                    modifier = Modifier.graphicsLayer { rotationZ = giro },
                )
            }
        }
    }
}

/** "Por voz (●)": etiqueta en píldora y el ícono en círculo, alineados con el "+". */
@Composable
private fun FilaOpcion(opcion: Opcion) {
    val interaccion = remember { MutableInteractionSource() }
    val colores = MaterialTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .toqueTactil(interaccion)
            .clickable(interactionSource = interaccion, indication = null, role = Role.Button, onClick = opcion.accion)
            // El círculo mide 48 dp y el "+" 56 dp: 4 dp de cada lado los centra.
            .padding(end = 4.dp),
    ) {
        Surface(
            shape = CircleShape,
            color = colores.surfaceContainerLowest,
            border = BorderStroke(1.dp, colores.outlineVariant),
        ) {
            Text(
                stringResource(opcion.texto),
                style = MaterialTheme.typography.titleMedium,
                color = colores.onSurface,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            )
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(48.dp).background(colores.surfaceContainerLowest, CircleShape),
        ) {
            Icon(painterResource(opcion.icono), contentDescription = null, tint = colores.onSurface)
        }
    }
}

/** El Popup ocupa toda la ventana desde la esquina; el menú se acomoda solo junto al "+". */
private object PantallaCompleta : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ) = IntOffset.Zero
}
