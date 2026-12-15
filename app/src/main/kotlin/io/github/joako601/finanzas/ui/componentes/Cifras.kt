package io.github.joako601.finanzas.ui.componentes

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.spring
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.LastBaseline
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.util.lerp
import io.github.joako601.finanzas.R
import io.github.joako601.finanzas.core.domain.dinero.Dinero
import io.github.joako601.finanzas.core.domain.dinero.pesoFrenteA
import io.github.joako601.finanzas.nube.componentes.MONTO_OCULTO
import io.github.joako601.finanzas.nube.componentes.UltimoToque
import io.github.joako601.finanzas.nube.componentes.rememberAnimacionesDesactivadas
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.floor
import kotlin.math.roundToInt

// ---- Modo discreto: tinta sobre los montos ----

/** Hasta aquí la barra cubre el monto; de aquí a 1 se ajusta al ancho fijo, que no revela la cantidad. */
private const val CUBIERTO = 0.7f

/** Ancho fijo de la barra de una cifra suelta, en veces el tamaño de la letra. */
private const val ANCHO_TAPADO = 3.5f

/** Lo que tarda en llegar la tinta por cada dp de distancia al dedo. */
private const val RETRASO_POR_DP = 0.42f

/** Estado de la tinta de un texto: [avance] 0 = se lee, 1 = tapado. */
private class Tapado(oculto: Boolean) {
    val avance = Animatable(if (oculto) 1f else 0f)

    /** Al mostrar, la barra se retira hacia la derecha en lugar de regresar por donde vino. */
    var seRetira by mutableStateOf(false)
    var lugar: LayoutCoordinates? = null

    val cubierto: Boolean get() = avance.value >= CUBIERTO

    /** 0 = la barra todavía mide lo que el monto, 1 = ya mide lo mismo que todas. */
    val ajuste: Float get() = ((avance.value - CUBIERTO) / (1f - CUBIERTO)).coerceIn(0f, 1f)
}

/** La tinta nace donde tocó el dedo: los montos cercanos se tapan antes que los lejanos. */
@Composable
private fun rememberTapado(): Tapado {
    val oculto = LocalMontosOcultos.current
    val quieto = rememberAnimacionesDesactivadas()
    val densidad = LocalDensity.current.density
    val tapado = remember { Tapado(oculto) }
    LaunchedEffect(oculto) {
        val destino = if (oculto) 1f else 0f
        if (tapado.avance.value == destino) return@LaunchedEffect
        if (!quieto) {
            val distancia = tapado.lugar?.takeIf { it.isAttached }
                ?.let { (it.positionOnScreen() - UltimoToque.enPantalla).getDistance() / densidad } ?: 0f
            delay((distancia * RETRASO_POR_DP).toLong())
        }
        tapado.seRetira = !oculto && tapado.avance.value > 0.98f
        tapado.avance.animateTo(destino, spring(dampingRatio = 1f, stiffness = 300f, visibilityThreshold = 0.001f))
    }
    return tapado
}

/** Dibuja [contenido] sin lo que cubre la tinta, y encima las barras de [montos] (de borde a borde de cada monto). */
private fun DrawScope.conTinta(tapado: Tapado, montos: List<Rect>, color: Color, contenido: DrawScope.() -> Unit) {
    val q = (tapado.avance.value / CUBIERTO).coerceIn(0f, 1f)
    if (q <= 0.001f || montos.isEmpty()) return contenido()
    val barras = montos.map { monto ->
        val ancho = monto.width * q
        val izquierda = if (tapado.seRetira) monto.right - ancho else monto.left
        Rect(izquierda, monto.top, izquierda + ancho, monto.bottom)
    }
    // Se recorta la altura completa del renglón: las comas y el "$" salen un poco de la barra.
    val tapadas = Path().apply { barras.forEach { addRect(it.inflate(it.height * 0.4f).copy(left = it.left, right = it.right)) } }
    clipPath(tapadas, ClipOp.Difference) { contenido() }
    barras.forEach { drawRoundRect(color, it.topLeft, it.size, CornerRadius(it.height / 2f)) }
}

/** La barra de un monto que va de [izquierda] a [derecha], centrada en su renglón: 0.74 del tamaño de la letra. */
private fun barra(izquierda: Float, derecha: Float, centro: Float, letra: Float) =
    Rect(izquierda, centro - letra * 0.37f, derecha, centro + letra * 0.37f)

private val MontoVisible = Regex("""[+−-]?\$[\d,]+\.\d{2}""")
private val MontoTapado = Regex("[+−-]?" + Regex.escape(MONTO_OCULTO))

/**
 * Un texto con montos de [enPantalla]. Al cerrar el ojo, cada monto queda tachado con una barra
 * de tinta; al abrirlo, la barra se retira. El resto de la frase no cambia.
 */
@Composable
fun TextoDiscreto(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    style: TextStyle = LocalTextStyle.current,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
) {
    val oculto = LocalMontosOcultos.current
    val tapado = rememberTapado()
    // El texto nuevo ya viene con o sin montos; mientras la tinta no lo cubre se sigue viendo el anterior.
    var visible by remember { mutableStateOf(text) }
    var secreto by remember { mutableStateOf(text) }
    if (oculto) secreto = text else visible = text
    val cubierto by remember { derivedStateOf { tapado.cubierto } }
    val mostrado = if (cubierto) secreto else visible
    var renglones by remember { mutableStateOf<TextLayoutResult?>(null) }
    // Lo que medía el monto antes de taparse: la barra llega de ese ancho al suyo sin brincar.
    var anchoVisible by remember { mutableFloatStateOf(0f) }
    val tinta = LocalContentColor.current

    fun sobra(texto: TextLayoutResult): Float =
        if (anchoVisible == 0f || texto.lineCount > 1) 0f else (anchoVisible - texto.getLineRight(0)) * (1f - tapado.ajuste)

    Text(
        text = mostrado,
        color = color,
        style = style,
        fontWeight = fontWeight,
        textAlign = textAlign,
        maxLines = maxLines,
        overflow = overflow,
        onTextLayout = {
            renglones = it
            if (!tapado.cubierto) anchoVisible = if (it.lineCount == 1) it.getLineRight(0) else 0f
        },
        modifier = modifier
            .onGloballyPositioned { tapado.lugar = it }
            .layout { medible, limites ->
                val hijo = medible.measure(limites)
                val extra = if (tapado.cubierto) renglones?.let(::sobra) ?: 0f else 0f
                layout((hijo.width + extra.roundToInt()).coerceIn(limites.minWidth, limites.maxWidth), hijo.height) { hijo.place(0, 0) }
            }
            .drawWithContent {
                val capa = renglones
                val dibujado = capa?.layoutInput?.text?.text
                if (capa == null || dibujado == null || tapado.avance.value <= 0.001f) {
                    drawContent()
                    return@drawWithContent
                }
                val letra = capa.layoutInput.style.fontSize.toPx()
                val hallados = (if (tapado.cubierto) MontoTapado else MontoVisible).findAll(dibujado).toList()
                val extra = if (tapado.cubierto && hallados.size == 1) sobra(capa) else 0f
                val montos = hallados.map { hallado ->
                    val inicio = capa.getBoundingBox(hallado.range.first)
                    val final = capa.getBoundingBox(hallado.range.last)
                    barra(inicio.left, final.right + extra, final.center.y, letra)
                }
                conTinta(tapado, montos, tinta) { this@drawWithContent.drawContent() }
            },
    )
}

// ---- Cifra que rueda ----

/** Un lugar de la cifra: un dígito que rueda, o una coma o punto fijos. */
private class Columna(val caracter: Char, anchoInicial: Float) {
    val esDigito = caracter.isDigit()

    /** Crece sin tope (12 se ve como 2): así 9 → 0 sigue rodando en la misma dirección. */
    val posicion = Animatable(if (esDigito) caracter.digitToInt().toFloat() else 0f)
    val ancho = Animatable(anchoInicial)
    var meta = posicion.value.roundToInt()
    var seVa = false
}

private fun columnasDe(monto: Dinero): SnapshotStateList<Columna> =
    mutableStateListOf<Columna>().apply { digitosDe(monto).forEach { add(Columna(it, 1f)) } }

/** "1,234.50", sin signo ni "$". */
private fun digitosDe(monto: Dinero): String = monto.absoluto().formatear().drop(1)

/** Cuántos lugares rueda un dígito: hacia arriba si el saldo sube, hacia abajo si baja, 0 si no cambia. */
internal fun pasoDeDigito(desde: Int, hasta: Int, sube: Boolean): Int =
    if (sube) (hasta - desde).mod(10) else -(desde - hasta).mod(10)

/**
 * Muestra un monto en números tabulares. Al cambiar solo ruedan los dígitos que cambian: hacia
 * abajo si el dinero sale, hacia arriba si entra, más despacio entre más pesa el cambio. Si en
 * ese momento la cifra no está a la vista, rueda cuando se vuelve a ver; si el dinero viene en
 * camino ([DineroEnCamino]), cuando llega. Nunca cuenta desde $0.
 *
 * En modo discreto queda bajo una barra de tinta. TalkBack solo oye el monto final o "Monto oculto".
 *
 * [rigidez] fija la velocidad cuando la cifra sigue al dedo.
 */
@Composable
fun TextoMontoAnimado(
    monto: Dinero,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    rigidez: Float? = null,
) {
    val quieto = rememberAnimacionesDesactivadas()
    val alcance = rememberCoroutineScope()
    val medidor = rememberTextMeasurer(cacheSize = 16)
    val glifos = remember(style, medidor) {
        val estilo = style.copy(fontFeatureSettings = "tnum")
        listOf("$", "−$", ",", ".", "0", "1", "2", "3", "4", "5", "6", "7", "8", "9").associateWith { medidor.measure(it, estilo) }
    }
    // Saveable: al volver a la pestaña o al subir la lista, rueda desde lo último que se vio.
    var visto by rememberSaveable { mutableLongStateOf(monto.centavos) }
    val columnas = remember { columnasDe(Dinero(visto)) }
    var aLaVista by remember { mutableStateOf(false) }
    val tapado = rememberTapado()
    val camino = LocalDineroEnCamino.current

    LaunchedEffect(monto) {
        if (monto.centavos == visto) return@LaunchedEffect
        if (!quieto) {
            // Un cuadro: el aviso de un registro nuevo llega junto con el saldo y decide si hay que esperar.
            withFrameNanos { }
            snapshotFlow { aLaVista && !camino.retenerCifras }.first { it }
        }
        val antes = Dinero(visto)
        visto = monto.centavos
        val velocidad = rigidez ?: lerp(330f, 95f, (monto - antes).pesoFrenteA(antes.absoluto()))
        // En el alcance de la cifra y no en el efecto: otro cambio a medio camino no deja columnas a medias.
        alcance.launch { columnas.rodarHasta(monto, sube = monto > antes, velocidad, quieto) }
    }

    val tinta = LocalContentColor.current
    val colorCifra = color.takeOrElse { tinta }
    val prefijo = glifos.getValue(if (visto < 0) "−$" else "$")
    val letra = with(LocalDensity.current) { style.fontSize.toPx() }
    val hablado = if (LocalMontosOcultos.current) stringResource(R.string.monto_oculto) else monto.formatear()

    fun anchoDe(columna: Columna): Float =
        columna.ancho.value * glifos.getValue(if (columna.esDigito) "0" else columna.caracter.toString()).avance

    fun anchoNatural(): Float = prefijo.avance + columnas.fold(0f) { suma, columna -> suma + anchoDe(columna) }

    Layout(
        content = {},
        modifier = modifier
            .clearAndSetSemantics { text = AnnotatedString(hablado) }
            .onGloballyPositioned {
                tapado.lugar = it
                aLaVista = !it.boundsInWindow().isEmpty
            }
            .drawBehind {
                val natural = anchoNatural()
                val monto0 = barra(0f, if (tapado.cubierto) size.width else natural, size.height / 2f, letra)
                conTinta(tapado, listOf(monto0), tinta) {
                    if (tapado.cubierto) return@conTinta
                    // En una pantalla angosta con letra grande la cifra se encoge en vez de cortarse.
                    scale(minOf(1f, size.width / natural), pivot = Offset(0f, size.height / 2f)) {
                        clipRect(left = -size.width, right = natural * 2f) {
                            drawText(prefijo, colorCifra)
                            var x = prefijo.avance
                            columnas.forEach { columna ->
                                dibujar(columna, glifos, x, colorCifra)
                                x += anchoDe(columna)
                            }
                        }
                    }
                }
            },
    ) { _, limites ->
        val ancho = lerp(anchoNatural(), letra * ANCHO_TAPADO, tapado.ajuste).roundToInt()
        val base = prefijo.firstBaseline.roundToInt()
        layout(
            ancho.coerceIn(limites.minWidth, limites.maxWidth),
            prefijo.size.height.coerceIn(limites.minHeight, limites.maxHeight),
            mapOf(FirstBaseline to base, LastBaseline to base),
        ) {}
    }
}

/** Lo que avanza el renglón, sin redondear a pixeles como `size.width`: los dígitos no se separan. */
private val TextLayoutResult.avance: Float get() = getLineRight(0)

/** Un dígito a medio rodar: el que se va y el que llega, uno encima del otro. */
private fun DrawScope.dibujar(columna: Columna, glifos: Map<String, TextLayoutResult>, x: Float, color: Color) {
    val alfa = columna.ancho.value.coerceIn(0f, 1f)
    if (!columna.esDigito) return drawText(glifos.getValue(columna.caracter.toString()), color, Offset(x, 0f), alfa)
    val abajo = floor(columna.posicion.value)
    val recorrido = columna.posicion.value - abajo
    fun digito(valor: Int) = glifos.getValue(valor.mod(10).toString())
    drawText(digito(abajo.toInt()), color, Offset(x, -recorrido * size.height), alfa)
    if (recorrido > 0f) drawText(digito(abajo.toInt() + 1), color, Offset(x, (1f - recorrido) * size.height), alfa)
}

/** Alinea por la derecha: los centavos siempre son los mismos lugares, crezca o no la cifra. */
private suspend fun SnapshotStateList<Columna>.rodarHasta(monto: Dinero, sube: Boolean, rigidez: Float, quieto: Boolean) =
    kotlinx.coroutines.coroutineScope {
        val lista = this@rodarHasta
        val destino = digitosDe(monto).reversed()
        val vivas = lista.filterNot { it.seVa }.asReversed()
        destino.forEachIndexed { lugar, caracter ->
            val columna = vivas.getOrNull(lugar) ?: Columna(if (caracter.isDigit()) '0' else caracter, 0f).also {
                lista.add(0, it)
                launch { it.ancho.animateTo(1f, spring(dampingRatio = 1f, stiffness = rigidez)) }
            }
            if (columna.esDigito) {
                val paso = pasoDeDigito(columna.meta, caracter.digitToInt(), sube)
                columna.meta += paso
                if (paso != 0) {
                    launch {
                        if (!quieto) delay(lugar * 20L)
                        // `meta` y no una copia: si hubo otro cambio durante la espera, va al más nuevo.
                        columna.posicion.rodar(columna, rigidez)
                    }
                }
            }
        }
        vivas.drop(destino.length).forEach { sobrante ->
            sobrante.seVa = true
            launch {
                sobrante.ancho.animateTo(0f, spring(dampingRatio = 1f, stiffness = rigidez))
                lista.remove(sobrante)
            }
        }
    }

private suspend fun Animatable<Float, AnimationVector1D>.rodar(columna: Columna, rigidez: Float) {
    animateTo(columna.meta.toFloat(), spring(dampingRatio = 0.86f, stiffness = rigidez, visibilityThreshold = 0.002f))
}
