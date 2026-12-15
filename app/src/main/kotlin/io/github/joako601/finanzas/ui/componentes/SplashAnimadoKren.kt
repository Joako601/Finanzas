package io.github.joako601.finanzas.ui.componentes

import io.github.joako601.finanzas.ui.tema.TemaFinanzas
import kotlinx.coroutines.withTimeoutOrNull
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.animation.core.LinearEasing
import kotlinx.coroutines.coroutineScope
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.contentDescription
import kotlinx.coroutines.flow.first
import androidx.compose.runtime.snapshotFlow
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp as lerpColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import io.github.joako601.finanzas.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import io.github.joako601.finanzas.nube.componentes.rememberAnimacionesDesactivadas

private val FondoSplashKren = Color(0xFF111111)
private val TextoSplashKren = Color(0xFFF5F5F7)
private val VerdePuntoKren = Color(0xFF30D158)

/** Cuánto sigue cada barra al irse, en recorridos de entrada (18 unidades del logo): unas 70. */
private const val PASO_BARRA_FUERA = 3.9f
private val CurvaSedaSplash = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

/**
 * Recuerda durante la vida del proceso si el splash animado de apertura ya se mostró,
 * evitando repetirlo al rotar la pantalla o recrear la Activity.
 */
/** Dónde aterriza el logo del splash y con qué colores llega (los de la pantalla de destino). */
internal class DestinoLogoSplash(val caja: Rect, val colorBarras: Color, val colorPunto: Color)

internal object EstadoSplashKren {
    @Volatile
    var yaMostrado: Boolean = false

    /**
     * Dónde está el logo de la pantalla que queda debajo (la portada de la nube). Si existe,
     * el splash no se desvanece entero: su logo viaja hasta ahí.
     */
    var destinoLogo: DestinoLogoSplash? by mutableStateOf(null)

    /** El splash ya se fue: la pantalla de abajo puede empezar su entrada. */
    var terminado: Boolean by mutableStateOf(false)

    /** Dónde está el punto "hoy" del horizonte de Inicio (en la ventana); `null` si no se ve. */
    var puntoHoy: Offset? by mutableStateOf(null)

    /** El punto del logo va hacia [puntoHoy]: el horizonte espera sin punto ni línea. */
    var puntoEnCamino: Boolean by mutableStateOf(false)

    /** Entrada de la app de abajo mientras el splash se va: 0 = 12 dp abajo y al 98.5 %, 1 = en su lugar. */
    var entradaApp: Float by mutableFloatStateOf(1f)
}

/**
 * Entrada animada de marca **Kren** (~960 ms, estilo Apple / Linear):
 * 1. Las dos barras blancas del Logo 8 se trazan (crecen mientras se deslizan), la de abajo 55 ms después.
 * 2. El punto semántico `#30D158` brota al centro con dos anillos escalonados.
 * 3. Aparece el nombre **Kren**.
 * 4. Si Inicio ya muestra su horizonte, las barras siguen de largo y el punto baja a ser "hoy"; en
 *    la portada, el logo viaja a su lugar; si no hay ninguno, la capa se funde y la app sube.
 *
 * Si el usuario tiene desactivadas las animaciones del sistema, termina de inmediato.
 */
@Composable
fun SplashAnimadoKren(
    onTerminar: () -> Unit,
    modifier: Modifier = Modifier,
    bloqueada: () -> Boolean = { false },
    onPedirDesbloqueo: () -> Unit = {},
) {
    val sinAnimaciones = rememberAnimacionesDesactivadas()
    val haptica = LocalHapticFeedback.current
    // Con el logo armado, esperando la huella: tocarlo la vuelve a pedir.
    var esperando by remember { mutableStateOf(false) }

    // Evita que pulsar Atrás durante los ~960 ms cierre la app o afecte la pantalla inferior.
    // Esperando la huella no hay nada que cerrar: Atrás lo atiende el sistema (al fondo desde
    // Android 12, cerrar antes; `desbloqueada` no se pierde), con Atrás predictivo,
    // porque bloqueada la app de abajo no está compuesta.
    BackHandler(enabled = !esperando) {}

    val progresoBarraSup = remember { Animatable(0f) }
    val progresoBarraInf = remember { Animatable(0f) }
    val progresoPunto = remember { Animatable(0f) }
    val progresoHalo = remember { Animatable(0f) }
    val progresoHaloExterior = remember { Animatable(0f) }
    val progresoNombre = remember { Animatable(0f) }
    val opacidadSalida = remember { Animatable(1f) }
    val escalaSalida = remember { Animatable(1f) }
    val opacidadFondo = remember { Animatable(1f) }
    val viaje = remember { Animatable(0f) }
    val progresoPista = remember { Animatable(0f) }

    /** Pide la huella y espera a que se confirme; mientras, el logo queda armado. */
    suspend fun esperarDesbloqueo() {
        if (!bloqueada()) return
        esperando = true
        onPedirDesbloqueo()
        coroutineScope {
            val pista = launch { progresoPista.animateTo(1f, tween(durationMillis = 320, easing = CurvaSedaSplash)) }
            // El punto respira mientras espera: dice "sigo aquí" sin texto ni movimiento brusco.
            val respiracion = if (sinAnimaciones) null else launch {
                while (true) {
                    progresoPunto.animateTo(1.12f, tween(durationMillis = 1200, easing = CurvaSedaSplash))
                    progresoPunto.animateTo(1f, tween(durationMillis = 1200, easing = CurvaSedaSplash))
                }
            }
            snapshotFlow { bloqueada() }.first { !it }
            pista.cancel()
            respiracion?.cancel()
        }
        progresoPista.snapTo(0f)
        // La respiración se cortó a medio camino: el punto vuelve a su tamaño antes de salir.
        if (!sinAnimaciones) progresoPunto.animateTo(1f, tween(durationMillis = 160, easing = CurvaSedaSplash))
        esperando = false
        haptica.performHapticFeedback(HapticFeedbackType.Confirm)
    }
    // Dónde quedó el logo del splash (centrado, 84 dp), para calcular el viaje al destino.
    var origenLogo by remember { mutableStateOf<Rect?>(null) }
    // Salida hacia Inicio: las barras siguen de largo y el punto baja hasta "hoy".
    val salidaBarras = remember { Animatable(0f) }
    val puntoX = remember { Animatable(0f) }
    val puntoY = remember { Animatable(0f) }
    var destinoPunto by remember { mutableStateOf<Offset?>(null) }
    val colorPuntoHoy = TemaFinanzas.colores.ingreso

    LaunchedEffect(sinAnimaciones) {
        if (sinAnimaciones) {
            // Sin animaciones: el logo ya armado espera la huella, si hace falta, y se va.
            if (bloqueada()) {
                progresoBarraSup.snapTo(1f)
                progresoBarraInf.snapTo(1f)
                progresoPunto.snapTo(1f)
                progresoNombre.snapTo(1f)
                esperarDesbloqueo()
            }
            EstadoSplashKren.yaMostrado = true
            EstadoSplashKren.terminado = true
            onTerminar()
            return@LaunchedEffect
        }
        launch {
            progresoBarraSup.animateTo(1f, spring(dampingRatio = 0.84f, stiffness = 360f))
        }
        launch {
            delay(55)
            progresoBarraInf.animateTo(1f, spring(dampingRatio = 0.84f, stiffness = 360f))
        }
        launch {
            delay(180)
            progresoPunto.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.62f, stiffness = 420f),
            )
        }
        launch {
            delay(200)
            progresoHalo.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 480, easing = CurvaSedaSplash),
            )
        }
        launch {
            delay(270)
            progresoHaloExterior.animateTo(1f, tween(durationMillis = 540, easing = CurvaSedaSplash))
        }
        launch {
            delay(280)
            progresoNombre.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 320, easing = CurvaSedaSplash),
            )
        }

        delay(720)
        // El saldo puede tardar más que el logo: se le espera poco y, si no llega, se sale sin él. Con
        // huella la app se compone apenas al desbloquear y necesita más.
        val espera = if (bloqueada()) 600L else 250L
        esperarDesbloqueo()
        withTimeoutOrNull(espera) { snapshotFlow { EstadoSplashKren.run { destinoLogo != null || puntoHoy != null } }.first { it } }
        val hoy = EstadoSplashKren.puntoHoy
        if (EstadoSplashKren.destinoLogo != null) {
            // Con destino: el fondo y el nombre se van mientras el logo viaja a su lugar.
            val fondo = launch { opacidadFondo.animateTo(0f, tween(durationMillis = 300, easing = CurvaSedaSplash)) }
            viaje.animateTo(1f, spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessLow))
            fondo.join()
        } else if (hoy != null) {
            // El punto no se va: baja a ser "hoy" en el horizonte de Inicio. Las barras siguen su
            // camino (lo que sale a la derecha, la otra a la izquierda) y el fondo deja ver la app.
            destinoPunto = hoy
            EstadoSplashKren.puntoEnCamino = true
            coroutineScope {
                launch { salidaBarras.animateTo(1f, spring(dampingRatio = 1f, stiffness = 200f)) }
                launch { progresoNombre.animateTo(0f, tween(durationMillis = 140)) }
                launch { opacidadFondo.animateTo(0f, tween(durationMillis = 340, easing = LinearEasing)) }
                launch { puntoX.animateTo(1f, spring(dampingRatio = 0.95f, stiffness = 120f, visibilityThreshold = 0.002f)) }
                launch { puntoY.animateTo(1f, spring(dampingRatio = 0.82f, stiffness = 150f, visibilityThreshold = 0.002f)) }
            }
            haptica.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            EstadoSplashKren.puntoEnCamino = false
        } else {
            val salidaAlpha = launch {
                opacidadSalida.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 240, easing = CurvaSedaSplash),
                )
            }
            val salidaEscala = launch {
                escalaSalida.animateTo(
                    targetValue = 1.035f,
                    animationSpec = tween(durationMillis = 240, easing = CurvaSedaSplash),
                )
            }
            // La app de abajo sube a su lugar mientras el splash se va. El salto a 0 no se ve:
            // en este instante el fondo del splash todavía la tapa entera.
            val entrada = Animatable(0f)
            EstadoSplashKren.entradaApp = 0f
            val entradaApp = launch {
                entrada.animateTo(1f, tween(durationMillis = 300, easing = CurvaSedaSplash)) {
                    EstadoSplashKren.entradaApp = value
                }
            }
            salidaAlpha.join()
            salidaEscala.join()
            entradaApp.join()
        }
        EstadoSplashKren.yaMostrado = true
        EstadoSplashKren.terminado = true
        onTerminar()
    }

    // Si el splash se va a medias (otra vuelta por el bloqueo), la app no queda corrida.
    DisposableEffect(Unit) {
        onDispose {
            EstadoSplashKren.entradaApp = 1f
            EstadoSplashKren.puntoEnCamino = false
        }
    }

    val desplazamientoNombrePx = with(LocalDensity.current) { 8.dp.toPx() }
    val descripcionBloqueo = stringResource(R.string.app_name)
    val accionBloqueo = stringResource(R.string.bloqueo_tocar)

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                alpha = opacidadSalida.value
                scaleX = escalaSalida.value
                scaleY = escalaSalida.value
            }
            .drawBehind { drawRect(FondoSplashKren, alpha = opacidadFondo.value) }
            .drawWithContent {
                drawContent()
                val hasta = destinoPunto?.let { EstadoSplashKren.puntoHoy ?: it } ?: return@drawWithContent
                val desde = origenLogo?.center ?: return@drawWithContent
                val avance = puntoY.value.coerceIn(0f, 1f)
                drawCircle(
                    color = lerpColor(VerdePuntoKren, colorPuntoHoy, avance),
                    radius = lerp(7f, 5f, avance).dp.toPx(),
                    center = Offset(lerp(desde.x, hasta.x, puntoX.value), lerp(desde.y, hasta.y, puntoY.value)),
                )
            }
            // Bloquea toques accidentales hacia la pantalla inferior; esperando, un toque pide la huella.
            .pointerInput(esperando) { detectTapGestures { if (esperando) onPedirDesbloqueo() } }
            .clearAndSetSemantics {
                if (esperando) {
                    contentDescription = descripcionBloqueo
                    onClick(label = accionBloqueo) {
                        onPedirDesbloqueo()
                        true
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            LogoKrenAnimado(
                progresoBarraSup = { progresoBarraSup.value + salidaBarras.value * PASO_BARRA_FUERA },
                progresoBarraInf = { progresoBarraInf.value + salidaBarras.value * PASO_BARRA_FUERA },
                progresoPunto = { if (destinoPunto == null) progresoPunto.value else 0f },
                progresoHalo = { progresoHalo.value },
                progresoHaloExterior = { progresoHaloExterior.value },
                // Durante el viaje toma los colores de la pantalla de destino (tinta y verde del
                // tema): al aterrizar es idéntico al símbolo que queda debajo.
                colorBarras = {
                    val destino = EstadoSplashKren.destinoLogo
                    if (destino == null) Color.White.copy(alpha = (1f - 1.6f * salidaBarras.value).coerceIn(0f, 1f)) else lerpColor(Color.White, destino.colorBarras, viaje.value.coerceIn(0f, 1f))
                },
                colorPunto = {
                    val destino = EstadoSplashKren.destinoLogo
                    if (destino == null) VerdePuntoKren else lerpColor(VerdePuntoKren, destino.colorPunto, viaje.value.coerceIn(0f, 1f))
                },
                modifier = Modifier
                    .size(84.dp)
                    .onGloballyPositioned { origenLogo = it.boundsInRoot() }
                    .graphicsLayer {
                        val desde = origenLogo
                        val hasta = EstadoSplashKren.destinoLogo?.caja
                        val p = viaje.value
                        if (desde != null && hasta != null && p > 0f) {
                            // Escala desde la esquina para que el viaje sea de esquina a esquina.
                            transformOrigin = TransformOrigin(0f, 0f)
                            val escala = lerp(1f, hasta.width / desde.width, p)
                            scaleX = escala
                            scaleY = escala
                            translationX = (hasta.left - desde.left) * p
                            translationY = (hasta.top - desde.top) * p
                        }
                    },
            )

            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontSize = 24.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.4).sp,
                ),
                color = TextoSplashKren,
                modifier = Modifier.graphicsLayer {
                    val p = progresoNombre.value.coerceIn(0f, 1f)
                    alpha = p * opacidadFondo.value
                    translationY = (1f - p) * desplazamientoNombrePx
                },
            )
        }

        // Pista discreta mientras espera la huella, debajo del nombre y fuera de la columna para
        // que el logo no cambie de lugar; no es una pantalla aparte.
        Text(
            text = stringResource(R.string.bloqueo_tocar),
            style = MaterialTheme.typography.bodyMedium,
            color = TextoSplashKren,
            modifier = Modifier
                .offset(y = 112.dp)
                .graphicsLayer { alpha = 0.7f * progresoPista.value },
        )
    }
}

/**
 * Dibuja el isotipo oficial de **Kren** (Logo 8, proporción 1:1 con `ic_launcher_frente.xml`)
 * animado sin alocaciones por frame en `drawWithCache`.
 */
@Composable
internal fun LogoKrenAnimado(
    progresoBarraSup: () -> Float,
    progresoBarraInf: () -> Float,
    progresoPunto: () -> Float,
    progresoHalo: () -> Float = { 0f },
    progresoHaloExterior: () -> Float = { 0f },
    colorBarras: () -> Color = { Color.White },
    colorPunto: () -> Color = { VerdePuntoKren },
    modifier: Modifier = Modifier,
) {
    Spacer(
        modifier = modifier.drawWithCache {
            val u = size.minDimension / 66f
            val grosor = 8.5f * u
            val trazoHalo = Stroke(width = 1.6f * u)
            val trazoHaloExterior = Stroke(width = 1.2f * u)
            val ySup = 17f * u
            val yInf = 49f * u
            val centro = Offset(33f * u, 33f * u)
            val radioPunto = 5.5f * u
            val recorridoX = 18f * u
            val largoInicial = 4f * u
            val largoFinal = 28f * u

            onDrawBehind {
                val color = colorBarras()
                // Cada barra se traza: crece de 4u a 28u (más rápido que el deslizamiento) con la
                // punta delantera por delante; la de arriba entra por la izquierda, la de abajo por la derecha.
                val pSup = progresoBarraSup()
                val offSup = (1f - pSup) * recorridoX
                val largoSup = lerp(largoInicial, largoFinal, 1f - (1f - pSup.coerceIn(0f, 1f)).let { it * it })
                drawLine(
                    color = color.copy(alpha = color.alpha * (pSup * 3f).coerceIn(0f, 1f)),
                    start = Offset(41f * u - offSup - largoSup, ySup),
                    end = Offset(41f * u - offSup, ySup),
                    strokeWidth = grosor,
                    cap = StrokeCap.Round,
                )
                val pInf = progresoBarraInf()
                val offInf = (1f - pInf) * recorridoX
                val largoInf = lerp(largoInicial, largoFinal, 1f - (1f - pInf.coerceIn(0f, 1f)).let { it * it })
                drawLine(
                    color = color.copy(alpha = color.alpha * (pInf * 3f).coerceIn(0f, 1f)),
                    start = Offset(25f * u + offInf, yInf),
                    end = Offset(25f * u + offInf + largoInf, yInf),
                    strokeWidth = grosor,
                    cap = StrokeCap.Round,
                )

                val pHalo = progresoHalo().coerceIn(0f, 1f)
                if (pHalo > 0f && pHalo < 1f) {
                    val radioHalo = radioPunto + (15f * u * pHalo)
                    val alphaHalo = (1f - pHalo) * 0.34f
                    drawCircle(
                        color = VerdePuntoKren.copy(alpha = alphaHalo),
                        radius = radioHalo,
                        center = centro,
                        style = trazoHalo,
                    )
                }

                val pExterior = progresoHaloExterior().coerceIn(0f, 1f)
                if (pExterior > 0f && pExterior < 1f) {
                    drawCircle(
                        color = VerdePuntoKren.copy(alpha = (1f - pExterior) * 0.2f),
                        radius = 6f * u + 24f * u * pExterior,
                        center = centro,
                        style = trazoHaloExterior,
                    )
                }

                val pPunto = progresoPunto().coerceAtLeast(0f)
                if (pPunto > 0.01f) {
                    drawCircle(
                        color = colorPunto().copy(alpha = pPunto.coerceIn(0f, 1f)),
                        radius = radioPunto * pPunto,
                        center = centro,
                    )
                }
            }
        },
    )
}
