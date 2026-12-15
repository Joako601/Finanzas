package io.github.joako601.finanzas.ui.componentes

import androidx.compose.runtime.neverEqualPolicy
import io.github.joako601.finanzas.core.domain.recurrentes.RecurrenteId
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotateRad
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.util.lerp
import io.github.joako601.finanzas.R
import io.github.joako601.finanzas.core.domain.dinero.Dinero
import io.github.joako601.finanzas.core.domain.dinero.pesoFrenteA
import io.github.joako601.finanzas.core.domain.libro.ClaseRegistro
import io.github.joako601.finanzas.core.domain.libro.Cuenta
import io.github.joako601.finanzas.core.domain.libro.MovimientoId
import io.github.joako601.finanzas.nube.componentes.rememberAnimacionesDesactivadas
import io.github.joako601.finanzas.nube.componentes.segunPeso
import io.github.joako601.finanzas.ui.tema.TemaFinanzas
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.roundToInt

/** Un gasto o ingreso que se acaba de guardar. [movimiento] es su fila en la lista, si se conoce. */
data class RegistroGuardado(
    val clase: ClaseRegistro,
    val monto: Dinero,
    val nombre: String,
    val categoria: Cuenta?,
    val movimiento: MovimientoId? = null,
    /** Falso si se pagó con tarjeta de crédito: es deuda, ese dinero no sale del saldo. */
    val mueveSaldo: Boolean = true,
)

/** La fila que se tocó en Inicio: si se elimina, su dinero regresa al saldo desde ahí. */
class FilaTocada(val lugar: Rect, val monto: Dinero, val clase: ClaseRegistro, val movimiento: MovimientoId? = null)

/** Cómo se veía la hoja de captura al guardar, para que baje mientras su botón se vuelve la píldora. */
class FotoHoja(val imagen: ImageBitmap, val lugar: Rect)

/**
 * El dinero que se ve moverse entre el saldo, la lista y el registro recién hecho.
 * Guarda dónde está cada cosa (en coordenadas de la pantalla, porque la hoja de captura es otra
 * ventana) y la coreografía; [CapaDineroEnCamino] la dibuja encima de las pestañas.
 */
class DineroEnCamino(private val densidad: Density, private val haptica: HapticFeedback?, private val quieto: Boolean) {
    var cifra: LayoutCoordinates? = null
    var fab: Rect? = null
    var botonGuardar: Rect? = null
    var fotoHoja: FotoHoja? = null
    var filaTocada: FilaTocada? = null
    var disponible: Dinero = Dinero.CERO

    /** El pago fijo que se está registrando: si su fecha avanza, su fila se tacha antes de cambiar. */
    var fijoEnPago: RecurrenteId? = null

    /** La hoja de captura está abierta: el "+" se guarda. */
    var hojaAbierta by mutableStateOf(false)

    /** El dinero todavía no llega: las cifras esperan para rodar. */
    var retenerCifras by mutableStateOf(false)
        private set

    /** Movimiento cuya fila sigue cerrada porque su píldora aún no llega. */
    var porLlegar by mutableStateOf<MovimientoId?>(null)
        private set

    /** Dónde abrirá esa fila y cuánto medirá. Solo hay si la lista la tiene a la vista. */
    var lugarPorLlegar: Pair<LayoutCoordinates, Int>? = null

    val golpeCifra = Animatable(0f)
    val golpeTarjeta = Animatable(0f)

    internal var lienzo: LayoutCoordinates? = null
    internal val pildoras = mutableStateListOf<Pildora>()
    internal val trozos = mutableStateListOf<Trozo>()
    internal var hojaQueBaja by mutableStateOf<FotoHoja?>(null)
    internal val bajada = Animatable(0f)

    private val ancho get() = lienzo?.size?.width?.toFloat() ?: 0f
    private val alto get() = lienzo?.size?.height?.toFloat() ?: 0f
    private fun dp(valor: Float) = valor * densidad.density

    /** De coordenadas de la pantalla a las del lienzo. */
    private fun Rect.enLienzo(): Rect = translate(-(lienzo?.positionOnScreen() ?: Offset.Zero))

    /** Del botón Guardar a la píldora, con el dinero saliendo del saldo (o llegando a él). */
    suspend fun registrar(registro: RegistroGuardado, origen: Rect?) = coroutineScope {
        if (lienzo?.isAttached != true) return@coroutineScope
        val peso = registro.monto.pesoFrenteA(disponible)
        pildoras.forEach { anterior -> launch { despedir(anterior) } }
        val centro = fab?.enLienzo()?.center?.y ?: (alto - dp(134f))
        val reposo = centro - dp(24f)
        val pildora = Pildora(
            registro,
            conTextoDeGuardar = origen != null && origen == botonGuardar,
            origen = origen?.enLienzo() ?: Rect(Offset(dp(16f), reposo), Size(dp(48f), dp(48f))),
        )
        porLlegar = registro.movimiento
        lugarPorLlegar = null
        bajarHoja(pildora)
        pildoras += pildora
        launch { pildora.forma.animateTo(1f, spring(dampingRatio = 0.88f, stiffness = 420f, visibilityThreshold = 0.001f)) }
        launch { pildora.y.animateTo(reposo, spring(dampingRatio = 0.9f, stiffness = 300f)) }
        launch { pildora.contenido.animateTo(1f, spring(dampingRatio = 1f, stiffness = 200f)) }
        if (!registro.mueveSaldo) {
            haptica?.segunPeso(peso)
            launch { pildora.abrir(peso) }
            delay(1_900)
            despedir(pildora)
            return@coroutineScope
        }
        retenerCifras = true
        try {
            if (registro.clase == ClaseRegistro.INGRESO) {
                launch { pildora.abrir(0f) }
                esperar(170)
                val borde = bordeDeCifra(derecho = false)
                lanzar(Trozo(Offset(dp(24f), centro), Offset(-dp(26f), lerp(borde.y, centro, 0.35f)), borde, peso, entra = true))
                haptica?.segunPeso(peso)
                launch { golpear(-peso) }
            } else {
                esperar(150)
                val borde = bordeDeCifra(derecho = true)
                launch { golpear(peso) }
                retenerCifras = false
                val destino = Offset(dp(120f).coerceAtMost(ancho / 2), centro)
                lanzar(Trozo(borde, Offset(ancho + dp(14f), lerp(borde.y, centro, 0.4f)), destino, peso, entra = false))
                haptica?.segunPeso(peso)
                launch { pildora.abrir(peso) }
                launch { pildora.y.animateTo(reposo, spring(dampingRatio = 0.6f, stiffness = 300f), initialVelocity = dp(peso * 420f)) }
            }
        } finally {
            retenerCifras = false
        }
        delay(1_500)
        despedir(pildora)
    }

    /** El registro al revés: el dinero sale de la fila borrada y regresa al saldo por donde se fue. */
    suspend fun eliminar(id: MovimientoId?) = coroutineScope {
        val fila = filaTocada?.takeIf { it.movimiento == id } ?: return@coroutineScope
        filaTocada = null
        if (lienzo?.isAttached != true) return@coroutineScope
        val peso = fila.monto.pesoFrenteA(disponible)
        val eraIngreso = fila.clase == ClaseRegistro.INGRESO
        haptica?.performHapticFeedback(HapticFeedbackType.ContextClick)
        val de = fila.lugar.enLienzo().center
        val borde = bordeDeCifra(derecho = !eraIngreso)
        retenerCifras = true
        try {
            lanzar(Trozo(de, Offset(if (eraIngreso) -dp(20f) else ancho + dp(14f), (de.y + borde.y) / 2), borde, peso, entra = !eraIngreso))
        } finally {
            retenerCifras = false
        }
        haptica?.segunPeso(peso)
        launch { golpear(if (eraIngreso) peso else -peso) }
    }

    /** La píldora se vuelve su fila si la lista está a la vista; si no, baja hacia ella detrás de la barra. */
    private suspend fun despedir(pildora: Pildora) {
        if (pildora.saliendo) return
        pildora.saliendo = true
        // La fila está cerrada (mide 0 de alto), así que `boundsInWindow` la daría por oculta: se
        // mira si su lugar cae entre el encabezado y el borde de abajo.
        val destino = lugarPorLlegar?.takeIf { porLlegar != null && porLlegar == pildora.registro.movimiento && it.first.isAttached }
            ?.let { (lugar, altoFila) -> Rect(lugar.positionOnScreen(), Size(lugar.size.width.toFloat(), altoFila.toFloat())).enLienzo() }
            ?.takeIf { it.height > 0f && it.top in dp(80f)..alto }
        if (porLlegar == pildora.registro.movimiento) porLlegar = null
        if (destino != null) {
            pildora.destino = destino
            coroutineScope {
                launch { pildora.y.animateTo(destino.top, spring(dampingRatio = 0.92f, stiffness = 260f)) }
                pildora.vuelo.animateTo(1f, spring(dampingRatio = 0.92f, stiffness = 260f, visibilityThreshold = 0.001f))
            }
            haptica?.segunPeso(0f)
        } else {
            pildora.y.animateTo(alto + dp(12f), spring(dampingRatio = 1f, stiffness = 150f))
        }
        pildoras -= pildora
    }

    private fun CoroutineScope.bajarHoja(pildora: Pildora) {
        val foto = fotoHoja?.takeIf { pildora.conTextoDeGuardar }
        fotoHoja = null
        if (foto == null || quieto) return
        hojaQueBaja = FotoHoja(foto.imagen, foto.lugar.enLienzo())
        launch {
            bajada.snapTo(0f)
            bajada.animateTo(1f, spring(dampingRatio = 1f, stiffness = 260f, visibilityThreshold = 0.002f))
            hojaQueBaja = null
        }
    }

    /** La cifra cede por el peso: hacia abajo si sale (positivo), hacia arriba si entra. Con un monto grande cede también la tarjeta. */
    private suspend fun golpear(pesoConSigno: Float) = coroutineScope {
        val peso = abs(pesoConSigno)
        val signo = if (pesoConSigno < 0) -1 else 1
        launch { golpeCifra.animateTo(0f, spring(0.55f, lerp(380f, 170f, peso)), initialVelocity = signo * dp(30f + peso * 300f)) }
        if (pesoConSigno > 0.5f) golpeTarjeta.animateTo(0f, spring(0.55f, 190f), initialVelocity = dp(peso * 130f))
    }

    private suspend fun lanzar(trozo: Trozo) = coroutineScope {
        trozos += trozo
        val viaje = launch { trozo.avance.animateTo(1f, spring(dampingRatio = 1f, stiffness = lerp(150f, 42f, trozo.peso), visibilityThreshold = 0.001f)) }
        // Llega antes de que el resorte termine de asentarse: el último 4 % ya no se distingue.
        snapshotFlow { trozo.avance.value }.first { it >= 0.96f }
        viaje.cancel()
        trozos -= trozo
    }

    private suspend fun esperar(ms: Long) {
        if (!quieto) delay(ms)
    }

    private fun LayoutCoordinates.estaALaVista() = isAttached && !boundsInWindow().isEmpty

    /** Por dónde sale o entra el dinero; con el saldo fuera de la vista, por arriba de la pantalla. */
    private fun bordeDeCifra(derecho: Boolean): Offset {
        val lugar = cifra?.takeIf { it.estaALaVista() }?.rectoEnPantalla()?.enLienzo()
            ?: return Offset(if (derecho) ancho * 0.6f else dp(36f), dp(90f))
        return Offset(if (derecho) lugar.right else lugar.left, lugar.center.y)
    }
}

/** Lo que se acaba de guardar, mientras va del botón a su lugar en la lista. */
internal class Pildora(val registro: RegistroGuardado, val conTextoDeGuardar: Boolean, val origen: Rect) {
    /** 0 = todavía es el botón, 1 = ya es la píldora. */
    val forma = Animatable(0f)
    val contenido = Animatable(0f)
    val apertura = Animatable(0f)

    /** 0 = en reposo, 1 = ya es su fila. */
    val vuelo = Animatable(0f)
    val y = Animatable(origen.top)
    var destino = origen
    var saliendo = false

    /** Aparece el monto: hasta que el dinero llega, la píldora no dice cuánto. */
    suspend fun abrir(peso: Float) {
        apertura.animateTo(1f, spring(dampingRatio = 0.78f, stiffness = lerp(420f, 170f, peso), visibilityThreshold = 0.001f))
    }
}

/** Dinero viajando en curva de [de] a [a]; más grueso, largo y lento entre más [peso]. */
internal class Trozo(val de: Offset, val via: Offset, val a: Offset, val peso: Float, val entra: Boolean) {
    val avance = Animatable(0f)
}

/** Dónde está en la pantalla; `null` si ya no se muestra. */
internal fun LayoutCoordinates.rectoEnPantalla(): Rect? = if (isAttached) Rect(positionOnScreen(), size.toSize()) else null

/** El de la app; el de omisión no dibuja nada y sirve a las vistas previas y a las pruebas. */
val LocalDineroEnCamino = staticCompositionLocalOf { DineroEnCamino(Density(1f), haptica = null, quieto = true) }

@Composable
fun rememberDineroEnCamino(): DineroEnCamino {
    val densidad = LocalDensity.current
    val haptica = LocalHapticFeedback.current
    val quieto = rememberAnimacionesDesactivadas()
    return remember(densidad, haptica, quieto) { DineroEnCamino(densidad, haptica, quieto) }
}

/** Dibuja lo que está en camino. Va encima de las pestañas y debajo de la barra inferior; no recibe toques. */
@Composable
fun CapaDineroEnCamino(camino: DineroEnCamino) {
    val colorEntra = TemaFinanzas.colores.ingreso
    val colorSale = TemaFinanzas.colores.gasto
    val colorHoja = MaterialTheme.colorScheme.surfaceContainerLowest
    Box(Modifier.fillMaxSize().onGloballyPositioned { camino.lienzo = it }) {
        camino.hojaQueBaja?.let { foto ->
            Canvas(Modifier.fillMaxSize()) { dibujarHoja(foto, camino.bajada.value, colorHoja, camino.pildoras.lastOrNull()?.origen) }
        }
        camino.pildoras.forEach { pildora -> key(pildora) { PildoraEnCamino(pildora) } }
        if (camino.trozos.isNotEmpty()) {
            Canvas(Modifier.fillMaxSize()) { camino.trozos.forEach { dibujar(it, if (it.entra) colorEntra else colorSale) } }
        }
    }
}

/** La hoja de captura terminando de bajar, sin su botón: ese ya es la píldora. */
private fun DrawScope.dibujarHoja(foto: FotoHoja, bajada: Float, color: Color, boton: Rect?) {
    drawRect(Color.Black, alpha = 0.32f * (1f - bajada).coerceIn(0f, 1f))
    val asa = 48.dp.toPx()
    val arriba = foto.lugar.top - asa + bajada * (size.height - foto.lugar.top + asa)
    drawRoundRect(color, Offset(foto.lugar.left, arriba), Size(foto.lugar.width, size.height), CornerRadius(28.dp.toPx()))
    drawImage(foto.imagen, Offset(foto.lugar.left, arriba + asa))
    boton?.let { drawRect(color, it.topLeft.copy(y = it.top - foto.lugar.top + arriba + asa), it.size) }
}

private fun DrawScope.dibujar(trozo: Trozo, color: Color) {
    val p = trozo.avance.value.coerceIn(0f, 1f)
    val resto = 1f - p
    val centro = trozo.de * (resto * resto) + trozo.via * (2f * resto * p) + trozo.a * (p * p)
    val rumbo = (trozo.via - trozo.de) * resto + (trozo.a - trozo.via) * p
    val grosor = lerp(5f, 17f, trozo.peso).dp.toPx()
    val completo = lerp(18f, 92f, trozo.peso).dp.toPx()
    // Nace y muere como un punto; en medio es una barra del logo.
    val largo = grosor + (completo - grosor) * minOf(1f, p * 5f, resto * 6f)
    rotateRad(atan2(rumbo.y, rumbo.x), pivot = centro) {
        drawRoundRect(
            color,
            topLeft = Offset(centro.x - largo / 2f, centro.y - grosor / 2f),
            size = Size(largo, grosor),
            cornerRadius = CornerRadius(grosor / 2f),
            alpha = (p * 12f).coerceIn(0f, 1f),
        )
    }
}

@Composable
private fun PildoraEnCamino(pildora: Pildora) {
    val registro = pildora.registro
    val esIngreso = registro.clase == ClaseRegistro.INGRESO
    val anuncio = stringResource(if (esIngreso) R.string.ingreso_registrado else R.string.gasto_registrado)
    val colores = MaterialTheme.colorScheme
    val monto = registro.monto.enPantalla()
    CompositionLocalProvider(LocalContentColor provides colores.onPrimary) {
        Box(
            contentAlignment = Alignment.CenterStart,
            modifier = Modifier
                .clearAndSetSemantics {
                    liveRegion = LiveRegionMode.Polite
                    contentDescription = anuncio
                }
                .layout { medible, limites ->
                    val forma = pildora.forma.value
                    val vuelo = pildora.vuelo.value
                    // En reposo mide lo que su contenido, sin llegar a tapar el "+".
                    val natural = medible.maxIntrinsicWidth(Constraints.Infinity).toFloat().coerceAtMost(limites.maxWidth - 96.dp.toPx())
                    val ancho = lerp(lerp(pildora.origen.width, natural, forma), pildora.destino.width, vuelo)
                    val alto = lerp(lerp(pildora.origen.height, 48.dp.toPx(), forma), pildora.destino.height, vuelo)
                    val x = lerp(lerp(pildora.origen.left, 16.dp.toPx(), forma), pildora.destino.left, vuelo)
                    val hijo = medible.measure(Constraints.fixed(ancho.roundToInt().coerceAtLeast(0), alto.roundToInt().coerceAtLeast(0)))
                    layout(limites.maxWidth, limites.maxHeight) {
                        hijo.placeWithLayer(x.roundToInt(), pildora.y.value.roundToInt()) {
                            alpha = (1f - (vuelo - 0.55f) * 3.2f).coerceIn(0f, 1f)
                        }
                    }
                }
                // Anillo del fondo: sin él se perdería sobre la tarjeta de crédito, que también es negra.
                .drawBehind {
                    val borde = 3.dp.toPx()
                    val radio = radioDe(pildora, size.height)
                    drawRoundRect(colores.background, Offset(-borde, -borde), Size(size.width + 2 * borde, size.height + 2 * borde), CornerRadius(radio + borde))
                    drawRoundRect(colores.primary, cornerRadius = CornerRadius(radio))
                }
                .clipToBounds(),
        ) {
            if (pildora.conTextoDeGuardar) {
                Text(
                    stringResource(R.string.guardar_monto, monto),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    modifier = Modifier.align(Alignment.Center).graphicsLayer { alpha = (1f - pildora.contenido.value * 3f).coerceIn(0f, 1f) },
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp),
                modifier = Modifier
                    .padding(start = 14.dp, end = 7.dp)
                    .graphicsLayer { alpha = (pildora.contenido.value * 2.4f - 1.1f).coerceIn(0f, 1f) },
            ) {
                Icon(painterResource(iconoDeCategoria(registro.categoria)), contentDescription = null, modifier = Modifier.size(20.dp))
                Text(
                    registro.nombre,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                TextoDiscreto(
                    (if (esIngreso) "+" else "−") + monto,
                    style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                    maxLines = 1,
                    modifier = Modifier.clipToBounds().layout { medible, _ ->
                        val hijo = medible.measure(Constraints())
                        // Los 9 dp completan el margen derecho que cerrada ya da la separación de la fila.
                        layout(((hijo.width + 9.dp.toPx()) * pildora.apertura.value).roundToInt().coerceAtLeast(0), hijo.height) { hijo.place(0, 0) }
                    },
                )
            }
        }
    }
}

private fun Density.radioDe(pildora: Pildora, alto: Float) = minOf(alto / 2f, lerp(14f, 26f, pildora.contenido.value).dp.toPx())

/** La fila de un registro nuevo espera cerrada a su píldora y se abre cuando llega. */
@Composable
fun Modifier.esperaSuPildora(id: MovimientoId?): Modifier {
    val camino = LocalDineroEnCamino.current
    val espera = id != null && camino.porLlegar == id
    val apertura = remember { Animatable(if (espera) 0f else 1f) }
    var lugar by remember { mutableStateOf<LayoutCoordinates?>(null, neverEqualPolicy()) }
    val altoNatural = remember { intArrayOf(0) }
    LaunchedEffect(espera) {
        if (espera) {
            apertura.snapTo(0f)
            snapshotFlow { lugar }.collect { if (it != null) camino.lugarPorLlegar = it to altoNatural[0] }
        } else apertura.animateTo(1f, spring(dampingRatio = 0.95f, stiffness = 300f, visibilityThreshold = 0.001f))
    }
    return onGloballyPositioned { lugar = it }
        .clipToBounds()
        .layout { medible, limites ->
            val hijo = medible.measure(limites)
            altoNatural[0] = hijo.height
            layout(hijo.width, (hijo.height * apertura.value).roundToInt().coerceAtLeast(0)) {
                hijo.placeWithLayer(0, 0) { alpha = ((apertura.value - 0.6f) * 3f).coerceIn(0f, 1f) }
            }
        }
}
