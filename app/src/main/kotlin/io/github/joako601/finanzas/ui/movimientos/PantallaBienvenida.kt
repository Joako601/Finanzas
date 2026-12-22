package io.github.joako601.finanzas.ui.movimientos

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.joako601.finanzas.R
import io.github.joako601.finanzas.core.domain.dinero.Dinero
import io.github.joako601.finanzas.core.domain.disponible.LineaDeTiempo
import io.github.joako601.finanzas.core.domain.disponible.TipoEvento
import io.github.joako601.finanzas.core.domain.libro.ClaseRegistro
import io.github.joako601.finanzas.nube.componentes.BotonPrincipal
import io.github.joako601.finanzas.nube.componentes.BotonSecundario
import io.github.joako601.finanzas.nube.componentes.cambioVertical
import io.github.joako601.finanzas.nube.componentes.rememberAnimacionesDesactivadas
import io.github.joako601.finanzas.ui.componentes.LocalMontosOcultos
import io.github.joako601.finanzas.ui.componentes.TextoDiscreto
import io.github.joako601.finanzas.ui.componentes.enPantalla
import io.github.joako601.finanzas.ui.formatoDiaCorto
import io.github.joako601.finanzas.ui.formatoEncabezado
import io.github.joako601.finanzas.ui.hoy
import io.github.joako601.finanzas.ui.recurrentes.Frecuencia
import io.github.joako601.finanzas.ui.tema.TemaFinanzas
import kotlinx.datetime.daysUntil

/** Un pago o ingreso fijo que se agrega en un toque: abre la hoja con nombre y frecuencia puestos. */
enum class SugerenciaFijo(@StringRes val nombre: Int, val clase: ClaseRegistro, val frecuencia: Frecuencia) {
    QUINCENA(R.string.sugerencia_quincena, ClaseRegistro.INGRESO, Frecuencia.QUINCENAL),
    RENTA(R.string.sugerencia_renta, ClaseRegistro.GASTO, Frecuencia.MENSUAL),
    CFE(R.string.sugerencia_cfe, ClaseRegistro.GASTO, Frecuencia.BIMESTRAL),
    INTERNET(R.string.sugerencia_internet, ClaseRegistro.GASTO, Frecuencia.MENSUAL),
}

/**
 * Un renglón de lo ya anotado, escrito desde la [hoja] en que se configura. Un fijo entra (+) o
 * sale (−); un saldo va sin signo y una deuda de tarjeta, sin signo y [apagado] (regla de montos).
 */
class RenglonBienvenida(
    val nombre: String,
    val monto: Dinero,
    val hoja: Int,
    val clase: ClaseRegistro? = null,
    val apagado: Boolean = false,
)

/** Portada, cuatro hojas para configurar, una por pestaña y el cierre. */
internal const val HOJAS_BIENVENIDA = 11
private const val HOJA_PORTADA = 1
internal const val HOJA_DINERO = 2
internal const val HOJA_FIJOS = 3
internal const val HOJA_TARJETA = 4
private const val HOJA_CUENTAS = 5
private const val PRIMERA_PESTANA = 6
private const val HOJA_CIERRE = 11

/** Renglones de lo anotado que caben en la hoja; los demás se resumen en "y N más arriba". */
private const val RENGLONES_VISIBLES = 5
/** Alto de la hoja en renglones del cuaderno. */
private const val RENGLONES_HOJA = 11

private val Pestanas = listOf(R.string.nav_inicio, R.string.nav_analisis, R.string.nav_presupuesto, R.string.nav_mercado, R.string.nav_perfil)

/** Letra a mano del cuaderno (Caveat, OFL): solo para nombres y notas; los montos van con la letra de Kren. */
private val ALaMano = FontFamily(
    Font(R.font.caveat, FontWeight.Medium, variationSettings = FontVariation.Settings(FontVariation.weight(500))),
    Font(R.font.caveat, FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700))),
)

private fun aMano(tamano: Int, peso: FontWeight = FontWeight.Medium) =
    TextStyle(fontFamily = ALaMano, fontWeight = peso, fontSize = tamano.sp)

/** Lo que cada paso de la bienvenida abre: las mismas hojas y diálogos de siempre. */
class AccionesBienvenida(
    val saldoEfectivo: (() -> Unit)?,
    val agregarDebito: () -> Unit,
    val agregarFijo: (SugerenciaFijo?) -> Unit,
    val agregarTarjeta: () -> Unit,
    val anterior: () -> Unit,
    val siguiente: () -> Unit,
    val saltar: () -> Unit,
)

/**
 * Bienvenida del Día 1 como un cuaderno (D-033): cada hoja se pasa hacia arriba. Primero una
 * pregunta, luego cuatro hojas para configurar (dinero de hoy, fijos, tarjeta y las cuentas del
 * monto) en las que lo guardado queda escrito con el Disponible real abajo, una hoja por pestaña
 * con su dibujo en miniatura y el cierre con la respuesta. No guarda nada por sí misma.
 * "Saltar" siempre está a la vista y Atrás regresa una hoja (en la primera, salta).
 *
 * @param renglones todo lo anotado; cada hoja enseña lo suyo y lo de las anteriores.
 */
@Composable
fun PantallaBienvenida(
    hoja: Int,
    linea: LineaDeTiempo?,
    renglones: List<RenglonBienvenida>,
    sugerencias: List<SugerenciaFijo>,
    acciones: AccionesBienvenida,
) {
    Dialog(
        // Atrás: una hoja hacia atrás; en la primera equivale a "Saltar".
        onDismissRequest = acciones.anterior,
        properties = DialogProperties(
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Box(Modifier.fillMaxSize().systemBarsPadding(), contentAlignment = Alignment.TopCenter) {
                Column(Modifier.widthIn(max = 480.dp).fillMaxWidth()) {
                    Encabezado(hoja, acciones)
                    val desplazamientoPx = with(LocalDensity.current) { 24.dp.roundToPx() }
                    AnimatedContent(
                        targetState = hoja,
                        transitionSpec = { cambioVertical(adelante = targetState > initialState, desplazamientoPx) },
                        modifier = Modifier.weight(1f),
                        label = "hojaBienvenida",
                    ) { mostrada ->
                        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                            Cuaderno(mostrada, linea, renglones, Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp))
                            TextoDeHoja(mostrada, linea, Modifier.padding(start = 20.dp, end = 20.dp, top = 24.dp))
                            AccionesDeHoja(mostrada, sugerencias, acciones, Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 8.dp))
                        }
                    }
                    BotonPrincipal(
                        texto = stringResource(
                            when (hoja) {
                                HOJA_PORTADA -> R.string.bienvenida_empezar
                                HOJA_CIERRE -> R.string.bienvenida_ir_inicio
                                else -> R.string.bienvenida_siguiente
                            },
                        ),
                        onClick = acciones.siguiente,
                        modifier = Modifier.padding(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun Encabezado(hoja: Int, acciones: AccionesBienvenida) {
    Row(
        Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Atrás a la vista, no solo con el gesto; en la portada el hueco deja el texto en su lugar.
        if (hoja > HOJA_PORTADA) {
            IconButton(onClick = acciones.anterior) {
                Icon(painterResource(R.drawable.ic_volver), contentDescription = stringResource(R.string.bienvenida_anterior))
            }
        } else {
            Spacer(Modifier.size(48.dp))
        }
        Text(
            stringResource(R.string.bienvenida_hoja_de, hoja, HOJAS_BIENVENIDA),
            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = acciones.saltar, modifier = Modifier.heightIn(min = 48.dp)) {
            Text(stringResource(R.string.bienvenida_saltar), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** La hoja rayada con dos hojas asomando detrás y, a la derecha, los separadores de las pestañas. */
@Composable
private fun Cuaderno(hoja: Int, linea: LineaDeTiempo?, renglones: List<RenglonBienvenida>, modifier: Modifier) {
    val renglon = with(LocalDensity.current) { 30.sp.toDp() }
    val raya = MaterialTheme.colorScheme.outlineVariant
    val papel = MaterialTheme.colorScheme.surface
    Box(modifier.fillMaxWidth()) {
        HojaDeAtras(Modifier.padding(start = 12.dp, end = 30.dp).offset(y = (-8).dp).alpha(0.6f), papel, raya)
        HojaDeAtras(Modifier.padding(start = 6.dp, end = 24.dp).offset(y = (-4).dp), papel, raya)
        Row(Modifier.fillMaxWidth()) {
            val forma = RoundedCornerShape(20.dp)
            Column(
                Modifier
                    .weight(1f)
                    .heightIn(min = renglon * RENGLONES_HOJA)
                    .clip(forma)
                    .background(papel)
                    .drawBehind {
                        val paso = renglon.toPx()
                        var y = 14.dp.toPx() + paso
                        while (y < size.height) {
                            drawLine(raya, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
                            y += paso
                        }
                    }
                    .border(1.dp, raya, forma)
                    .padding(top = 14.dp),
            ) {
                val hoy = linea?.hoy ?: hoy()
                when (hoja) {
                    HOJA_PORTADA -> Portada(hoy.formatoEncabezado(hoy), renglon)
                    HOJA_CUENTAS -> CuentaDeLaCena(hoy.formatoEncabezado(hoy), renglon)
                    in PRIMERA_PESTANA until HOJA_CIERRE -> {
                        val pestana = hoja - PRIMERA_PESTANA
                        Nota(stringResource(R.string.bienvenida_pestana, stringResource(Pestanas[pestana])), renglon, color = MaterialTheme.colorScheme.onSurface, tamano = 24)
                        MiniaturaPestana(pestana, Modifier.fillMaxWidth().background(papel).padding(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 14.dp))
                    }
                    else -> {
                        val encabezado = hoy.formatoEncabezado(hoy)
                        LoAnotado(
                            encabezado = if (hoja == HOJA_CIERRE) stringResource(R.string.bienvenida_listo_encabezado, encabezado) else encabezado,
                            renglones = if (hoja == HOJA_CIERRE) renglones else renglones.filter { it.hoja <= hoja },
                            disponible = linea?.disponible,
                            renglon = renglon,
                        )
                    }
                }
            }
            Separadores(hoja - PRIMERA_PESTANA, Modifier.padding(top = 16.dp).offset(x = (-1).dp))
        }
    }
}

@Composable
private fun HojaDeAtras(modifier: Modifier, papel: Color, raya: Color) {
    val forma = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)
    Box(modifier.fillMaxWidth().height(20.dp).clip(forma).background(papel).border(1.dp, raya, forma))
}

/** Un renglón escrito a mano, pegado a su raya. */
@Composable
private fun Nota(
    texto: String,
    renglon: Dp,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    tamano: Int = 22,
    peso: FontWeight = FontWeight.Medium,
    alto: Int = 1,
) {
    Box(Modifier.padding(horizontal = 18.dp).heightIn(min = renglon * alto), contentAlignment = Alignment.BottomStart) {
        Text(texto, style = aMano(tamano, peso), color = color)
    }
}

@Composable
private fun Portada(encabezado: String, renglon: Dp) {
    Nota(encabezado, renglon)
    Spacer(Modifier.height(renglon))
    EscritoAMano(nuevo = true) {
        Nota(stringResource(R.string.bienvenida_portada_pregunta), renglon, MaterialTheme.colorScheme.onSurface, tamano = 38, peso = FontWeight.Bold, alto = 2)
    }
    Spacer(Modifier.height(renglon * 2))
    Nota(stringResource(R.string.bienvenida_portada_respuesta), renglon)
}

/** 1200 ÷ 4 apuntado en la hoja: el nombre a mano, la cuenta con la letra y los botones del monto. */
@Composable
private fun CuentaDeLaCena(encabezado: String, renglon: Dp) {
    val gasto = TemaFinanzas.colores.gasto
    Nota(encabezado, renglon)
    Spacer(Modifier.height(renglon))
    Nota(stringResource(R.string.bienvenida_paso4_cena), renglon, MaterialTheme.colorScheme.onSurface, tamano = 26)
    // Ilustración: TalkBack lee el texto de la hoja, que ya lo explica.
    Column(Modifier.clearAndSetSemantics { }) {
        EscritoAMano(nuevo = true) {
            Box(Modifier.padding(horizontal = 18.dp).heightIn(min = renglon * 2), contentAlignment = Alignment.BottomStart) {
                Text("1200 ÷ 4", style = MaterialTheme.typography.headlineLarge.copy(fontFeatureSettings = "tnum"), color = gasto)
            }
        }
        EscritoAMano(nuevo = true, retrasoMs = 600) {
            Row(Modifier.padding(horizontal = 18.dp).heightIn(min = renglon * 2), verticalAlignment = Alignment.Bottom) {
                Text("= " + Dinero.pesos(300).enPantalla(), style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"), color = gasto, fontWeight = FontWeight.Bold)
                Text(" " + stringResource(R.string.bienvenida_paso4_toca), style = aMano(28, FontWeight.Bold), color = gasto)
            }
        }
        FilaOperadores(Modifier.padding(start = 18.dp, top = 12.dp, bottom = 12.dp), resaltado = "÷")
    }
}

/**
 * Lo anotado hasta esta hoja y, abajo, lo que de verdad puedes gastar. Los renglones que se
 * guardan mientras la hoja está abierta se escriben a la vista; los de antes ya estaban.
 */
@Composable
private fun LoAnotado(encabezado: String, renglones: List<RenglonBienvenida>, disponible: Dinero?, renglon: Dp) {
    val yaEstaban = remember { renglones.map { it.hoja to it.nombre }.toSet() }
    Nota(encabezado, renglon)
    val mostrados = renglones.takeLast(RENGLONES_VISIBLES)
    val ocultos = renglones.size - mostrados.size
    if (ocultos > 0) Nota(stringResource(R.string.bienvenida_mas_renglones, ocultos), renglon, tamano = 20)
    mostrados.forEach { r ->
        key(r.hoja, r.nombre) {
            EscritoAMano(nuevo = (r.hoja to r.nombre) !in yaEstaban) { RenglonAnotado(r, renglon) }
        }
    }
    // Lo que falta para que "Puedo gastar" quede siempre en el mismo renglón.
    val usados = mostrados.size + (if (ocultos > 0) 1 else 0)
    Spacer(Modifier.height(renglon * (RENGLONES_VISIBLES + 1 - usados)))
    val conCifra = renglones.isNotEmpty() && disponible != null
    val tinta = when {
        !conCifra -> MaterialTheme.colorScheme.onSurfaceVariant
        disponible.esNegativo -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.onSurface
    }
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp)
            .heightIn(min = renglon * 2)
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
    ) {
        Text(stringResource(R.string.bienvenida_puedo_gastar), style = aMano(24), color = MaterialTheme.colorScheme.onSurface)
        TextoDiscreto(
            if (conCifra) disponible.enPantalla() else "¿ ?",
            style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.Bold,
            color = tinta,
            // Doble raya de total, como en un cuaderno de cuentas.
            modifier = Modifier.padding(bottom = 6.dp).drawBehind {
                val grueso = 1.5.dp.toPx()
                drawLine(tinta, Offset(0f, size.height + grueso), Offset(size.width, size.height + grueso), grueso)
                drawLine(tinta, Offset(0f, size.height + grueso * 3), Offset(size.width, size.height + grueso * 3), grueso)
            },
        )
    }
}

@Composable
private fun RenglonAnotado(renglon: RenglonBienvenida, alto: Dp) {
    val (signo, color) = when (renglon.clase) {
        ClaseRegistro.GASTO -> "− " to TemaFinanzas.colores.gasto
        ClaseRegistro.INGRESO -> "+ " to TemaFinanzas.colores.ingreso
        null -> "" to if (renglon.apagado) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
    }
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 18.dp).heightIn(min = alto).semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        Text(renglon.nombre, style = aMano(23), color = MaterialTheme.colorScheme.onSurface, maxLines = 1, modifier = Modifier.weight(1f))
        TextoDiscreto(
            signo + renglon.monto.enPantalla(),
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
            color = color,
            modifier = Modifier.padding(bottom = 3.dp),
        )
    }
}

private val Escritura = CubicBezierEasing(0.2f, 0.9f, 0.3f, 1f)

/** Lo nuevo se escribe de izquierda a derecha, como la tinta; nada se desplaza. */
@Composable
private fun EscritoAMano(nuevo: Boolean, retrasoMs: Int = 0, contenido: @Composable () -> Unit) {
    val quieto = rememberAnimacionesDesactivadas()
    val avance = remember { Animatable(if (nuevo && !quieto) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (avance.value < 1f) avance.animateTo(1f, tween(500, retrasoMs, Escritura))
    }
    Box(Modifier.drawWithContent { clipRect(right = size.width * avance.value) { this@drawWithContent.drawContent() } }) {
        contenido()
    }
}

/** Las pestañas como separadores del cuaderno; la de la hoja actual, en tinta. Decorativos: el título ya la nombra. */
@Composable
private fun Separadores(actual: Int, modifier: Modifier) {
    val forma = RoundedCornerShape(topEnd = 10.dp, bottomEnd = 10.dp)
    Column(modifier.clearAndSetSemantics { }, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Pestanas.forEachIndexed { i, nombre ->
            val activa = i == actual
            Box(
                Modifier
                    .widthIn(min = if (activa) 20.dp else 16.dp)
                    .heightIn(min = 58.dp)
                    .clip(forma)
                    .background(if (activa) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, forma),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    stringResource(nombre),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (activa) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (activa) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.vertical().rotate(90f).padding(horizontal = 6.dp),
                )
            }
        }
    }
}

/** Mide el texto acostado y le da el lugar de parado, para girarlo después. */
private fun Modifier.vertical() = layout { medible, _ ->
    val p = medible.measure(Constraints())
    layout(p.height, p.width) { p.place(-(p.width - p.height) / 2, (p.width - p.height) / 2) }
}

@Composable
private fun TextoDeHoja(hoja: Int, linea: LineaDeTiempo?, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (hoja == HOJA_CIERRE) {
            Cierre(linea)
            return@Column
        }
        val (titulo, texto, fuerte) = when (hoja) {
            HOJA_PORTADA -> Triple(R.string.bienvenida_portada_titulo, R.string.bienvenida_portada_texto, R.string.bienvenida_portada_fuerte)
            HOJA_DINERO -> Triple(R.string.bienvenida_paso1_titulo, R.string.bienvenida_paso1_texto, R.string.bienvenida_paso1_fuerte)
            HOJA_FIJOS -> Triple(R.string.bienvenida_paso2_titulo, R.string.bienvenida_paso2_texto, R.string.bienvenida_paso2_fuerte)
            HOJA_TARJETA -> Triple(R.string.bienvenida_paso3_titulo, R.string.bienvenida_paso3_texto, R.string.bienvenida_paso3_fuerte)
            HOJA_CUENTAS -> Triple(R.string.bienvenida_paso4_titulo, R.string.bienvenida_paso4_texto, R.string.bienvenida_paso4_fuerte)
            6 -> Triple(R.string.bienvenida_inicio_titulo, R.string.bienvenida_inicio_texto, R.string.bienvenida_inicio_fuerte)
            7 -> Triple(R.string.bienvenida_analisis_titulo, R.string.bienvenida_analisis_texto, R.string.bienvenida_analisis_fuerte)
            8 -> Triple(R.string.bienvenida_metas_titulo, R.string.bienvenida_metas_texto, R.string.bienvenida_metas_fuerte)
            9 -> Triple(R.string.bienvenida_mercado_titulo, R.string.bienvenida_mercado_texto, R.string.bienvenida_mercado_fuerte)
            else -> Triple(R.string.bienvenida_perfil_titulo, R.string.bienvenida_perfil_texto, R.string.bienvenida_perfil_fuerte)
        }
        Titulo(stringResource(titulo))
        val parte = stringResource(fuerte)
        Cuerpo(stringResource(texto, parte), parte)
    }
}

/** La respuesta a la pregunta de la portada, con el Disponible real y cuánto toca al día hasta el próximo ingreso. */
@Composable
private fun Cierre(linea: LineaDeTiempo?) {
    val disponible = linea?.disponible?.takeIf { it.esPositivo }
    if (disponible == null) {
        Titulo(stringResource(R.string.bienvenida_cierre_titulo_sin_numero))
        Cuerpo(stringResource(R.string.bienvenida_cierre_texto_sin_numero), null)
        return
    }
    Titulo(stringResource(R.string.bienvenida_cierre_titulo, disponible.enPantalla()), discreto = true)
    val ingreso = linea.eventos.firstOrNull { it.tipo == TipoEvento.INGRESO_ESPERADO && it.fecha > linea.hoy }
    if (ingreso == null) {
        Cuerpo(stringResource(R.string.bienvenida_cierre_texto_sin_numero), null)
        return
    }
    val alDia = stringResource(R.string.bienvenida_cierre_fuerte, Dinero(disponible.centavos / linea.hoy.daysUntil(ingreso.fecha)).enPantalla())
    Cuerpo(stringResource(R.string.bienvenida_cierre_texto, alDia, ingreso.fecha.formatoDiaCorto(linea.hoy)), alDia, discreto = true)
}

@Composable
private fun Titulo(texto: String, discreto: Boolean = false) {
    val estilo = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum")
    val modificador = Modifier.semantics { heading() }
    if (discreto) TextoDiscreto(texto, modificador, style = estilo) else Text(texto, modificador, style = estilo)
}

/** El texto de la hoja con su promesa en tinta. Con el ojo cerrado, sin resaltar, para que se tapen los montos. */
@Composable
private fun Cuerpo(texto: String, fuerte: String?, discreto: Boolean = false) {
    val estilo = MaterialTheme.typography.bodyMedium
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    if (discreto && LocalMontosOcultos.current) {
        TextoDiscreto(texto, style = estilo, color = color)
    } else {
        Text(conFuerte(texto, fuerte, MaterialTheme.colorScheme.onSurface), style = estilo, color = color)
    }
}

private fun conFuerte(texto: String, fuerte: String?, tinta: Color): AnnotatedString = buildAnnotatedString {
    append(texto)
    val i = fuerte?.let(texto::indexOf) ?: -1
    if (i >= 0) addStyle(SpanStyle(color = tinta, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"), i, i + fuerte!!.length)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AccionesDeHoja(hoja: Int, sugerencias: List<SugerenciaFijo>, acciones: AccionesBienvenida, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        when (hoja) {
            HOJA_DINERO -> {
                acciones.saldoEfectivo?.let { BotonSecundario(stringResource(R.string.bienvenida_saldo_efectivo), it) }
                BotonSecundario(stringResource(R.string.bienvenida_agregar_debito), acciones.agregarDebito)
            }
            HOJA_FIJOS -> {
                if (sugerencias.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        sugerencias.forEach { sugerencia ->
                            OutlinedButton(
                                onClick = { acciones.agregarFijo(sugerencia) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) { Text(stringResource(sugerencia.nombre)) }
                        }
                    }
                }
                BotonSecundario(stringResource(R.string.bienvenida_agregar_fijo), { acciones.agregarFijo(null) })
            }
            HOJA_TARJETA -> BotonSecundario(stringResource(R.string.agregar_tarjeta), acciones.agregarTarjeta)
            else -> Unit
        }
    }
}
