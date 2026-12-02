package io.github.joako601.finanzas.nube.recuperar

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.joako601.finanzas.nube.R
import io.github.joako601.finanzas.nube.componentes.CargandoKren
import io.github.joako601.finanzas.nube.componentes.rememberAnimacionesDesactivadasNube
import io.github.joako601.finanzas.nube.login.EstadoMascotaLogin
import io.github.joako601.finanzas.nube.login.SimboloKren
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Pantalla completa para confirmar el cierre de sesión antes de invocar
 * `RepositorioSesion.cerrarSesion()`, evitando cierres accidentales: Kren al centro, la
 * pregunta y un botón rojo grande. Mientras cierra, Kren gira y no se puede salir.
 */
@Composable
fun DialogoCerrarSesion(
    enCurso: Boolean,
    onConfirmar: () -> Unit,
    onCancelar: () -> Unit,
) {
    val descripcionEnCurso = stringResource(R.string.nube_cerrar_sesion_en_curso)
    val quieto = rememberAnimacionesDesactivadasNube()
    // Entra subiendo con un fundido (300 ms, Seda iOS); con "Quitar animaciones", ya está ahí.
    val visible = remember { MutableTransitionState(quieto).apply { targetState = true } }
    val colores = MaterialTheme.colorScheme

    // Personalidad de Kren: se sacude con el punto rojo mientras presionas "Cerrar sesión"
    // ("no te vayas") y se vuelve una palomita verde al cancelar ("¡te quedas!").
    val presionBoton = remember { MutableInteractionSource() }
    val presionando by presionBoton.collectIsPressedAsState()
    // Toda la pantalla entra y sale con un fundido: nada aparece ni se va de golpe.
    val aparicion = remember { Animatable(if (quieto) 1f else 0f) }
    LaunchedEffect(Unit) { aparicion.animateTo(1f, tween(280)) }
    var quedandose by remember { mutableStateOf(false) }
    val alcance = rememberCoroutineScope()
    val quedarse: () -> Unit = {
        if (!enCurso && !quedandose) {
            if (quieto) {
                onCancelar()
            } else {
                quedandose = true
                alcance.launch {
                    delay(450)
                    aparicion.animateTo(0f, tween(220))
                    onCancelar()
                }
            }
        }
    }
    // Dos tiempos: al abrir te mira como siempre y, al darse cuenta de que te vas, se entristece.
    var cayoEnCuenta by remember { mutableStateOf(quieto) }
    LaunchedEffect(Unit) {
        delay(700)
        cayoEnCuenta = true
    }
    val estadoKren = when {
        enCurso -> EstadoMascotaLogin.Cargando
        quedandose -> EstadoMascotaLogin.Exito
        cayoEnCuenta -> EstadoMascotaLogin.Triste
        else -> EstadoMascotaLogin.Reposo
    }

    Dialog(
        onDismissRequest = quedarse,
        properties = DialogProperties(
            dismissOnBackPress = !enCurso,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Surface(Modifier.fillMaxSize().graphicsLayer { alpha = aparicion.value }, color = colores.background) {
            Column(Modifier.fillMaxSize().systemBarsPadding()) {
                IconButton(onClick = quedarse, enabled = !enCurso, modifier = Modifier.padding(8.dp)) {
                    Icon(
                        painterResource(R.drawable.ic_volver),
                        contentDescription = stringResource(R.string.nube_cerrar_sesion_cancelar),
                    )
                }
                AnimatedVisibility(
                    visibleState = visible,
                    enter = fadeIn(tween(300)) + slideInVertically(tween(300)) { it / 12 },
                    modifier = Modifier.weight(1f),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 20.dp)
                            .padding(bottom = 16.dp),
                    ) {
                        Spacer(Modifier.weight(1f))
                        KrenDespedida(estadoKren, triste = presionando && !enCurso, quieto = quieto)
                        Spacer(Modifier.size(32.dp))
                        Text(
                            stringResource(R.string.nube_cerrar_sesion_confirmar_titulo),
                            style = MaterialTheme.typography.headlineSmall,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.semantics { heading() },
                        )
                        Spacer(Modifier.size(12.dp))
                        Text(
                            stringResource(R.string.nube_cerrar_sesion_confirmar_mensaje),
                            style = MaterialTheme.typography.bodyLarge,
                            color = colores.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.widthIn(max = 360.dp),
                        )
                        Spacer(Modifier.weight(1f))
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth(),
                        ) {
                            Button(
                                onClick = onConfirmar,
                                enabled = !enCurso,
                                interactionSource = presionBoton,
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colores.error,
                                    contentColor = colores.onError,
                                    disabledContainerColor = colores.error,
                                    disabledContentColor = colores.onError,
                                ),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                            ) {
                                if (enCurso) {
                                    CargandoKren(tamano = 24.dp, color = LocalContentColor.current, descripcion = descripcionEnCurso)
                                } else {
                                    Text(stringResource(R.string.nube_cerrar_sesion_confirmar), style = MaterialTheme.typography.titleMedium)
                                }
                            }
                            TextButton(
                                onClick = quedarse,
                                enabled = !enCurso,
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Text(stringResource(R.string.nube_cerrar_sesion_cancelar), style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Kren baja suave al aparecer y flota despacio; la tristeza la lleva su cara. Mientras
 * presionas "Cerrar sesión" se hunde un poco, como un suspiro, y al soltar vuelve.
 */
@Composable
private fun KrenDespedida(estado: EstadoMascotaLogin, triste: Boolean, quieto: Boolean) {
    val entrada = remember { Animatable(if (quieto) 1f else 0f) }
    LaunchedEffect(Unit) { entrada.animateTo(1f, spring(dampingRatio = 0.8f, stiffness = 120f)) }
    val ciclo = rememberInfiniteTransition(label = "flotar")
    val flotar by ciclo.animateFloat(
        -1f,
        1f,
        infiniteRepeatable(tween(3200, easing = EaseInOutSine), RepeatMode.Reverse),
        label = "flotar",
    )
    val suspiro by animateFloatAsState(
        if (triste && !quieto) 1f else 0f,
        spring(dampingRatio = 1f, stiffness = 120f),
        label = "suspiro",
    )
    val flota = !quieto && (estado == EstadoMascotaLogin.Reposo || estado == EstadoMascotaLogin.Triste)
    SimboloKren(
        estado = estado,
        contrasenaVisible = false,
        intentoError = 0,
        avanceCorreo = 0f,
        largoContrasena = 0,
        mayusculas = false,
        modifier = Modifier
            .size(140.dp)
            .graphicsLayer {
                val e = (0.85f + 0.15f * entrada.value) * (1f - 0.05f * suspiro)
                scaleX = e
                scaleY = e
                alpha = entrada.value.coerceIn(0f, 1f)
                translationY = (1f - entrada.value) * -24.dp.toPx() +
                    (if (flota) flotar * 2.dp.toPx() else 0f) + suspiro * 6.dp.toPx()
            },
    )
}
