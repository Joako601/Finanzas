package io.github.joako601.finanzas.ui.movimientos

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import io.github.joako601.finanzas.ui.componentes.textoError
import io.github.joako601.finanzas.R
import io.github.joako601.finanzas.core.domain.libro.Cuenta
import io.github.joako601.finanzas.core.domain.libro.CuentaId
import io.github.joako601.finanzas.core.domain.libro.ErrorRegistro
import io.github.joako601.finanzas.core.ui.toqueTactil
import io.github.joako601.finanzas.ui.componentes.iconoDeCategoria
import io.github.joako601.finanzas.ui.tema.TemaFinanzas
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

private const val CATEGORIAS_VISIBLES_INICIALES = 7
private const val COLUMNAS_CATEGORIAS = 4
private val DIAMETRO_CATEGORIA = 52.dp

/**
 * Cuadrícula de íconos de 4 columnas: las primeras por uso y "Ver todas"; la elegida siempre se ve.
 * La elegida se marca con una sola gota de tinta que viaja de una a otra.
 */
@Composable
internal fun SeccionCategorias(captura: Captura, categorias: List<Cuenta>, onElegir: (CuentaId) -> Unit, animar: Boolean) {
    var mostrarTodasCategorias by rememberSaveable(captura.clase) { mutableStateOf(false) }
    val hayMasCategorias = categorias.size > CATEGORIAS_VISIBLES_INICIALES
    val categoriasVisibles = remember(categorias, mostrarTodasCategorias, captura.categoriaId) {
        if (mostrarTodasCategorias) categorias else categoriasIniciales(categorias, captura.categoriaId)
    }
    val error = captura.errores.firstOrNull {
        it == ErrorRegistro.SIN_CATEGORIA || it == ErrorRegistro.CATEGORIA_NO_CORRESPONDE
    }
    // null es la celda "Ver todas / Ver menos".
    val celdas: List<Cuenta?> = categoriasVisibles + if (hayMasCategorias) listOf(null) else emptyList()

    val centros = remember { mutableStateMapOf<CuentaId?, Offset>() }
    var cuadricula by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val gota = remember { GotaDeTinta() }
    val elegida = captura.categoriaId
    val centroElegida = elegida?.let { centros[it] }
    LaunchedEffect(elegida, centroElegida) { gota.marcar(elegida, centroElegida) }
    val tinta = MaterialTheme.colorScheme.primary
    val base = TemaFinanzas.colores.fondoIcono

    Column(
        modifier = (if (animar) Modifier.animateContentSize(spring(dampingRatio = 0.88f, stiffness = 420f)) else Modifier)
            .selectableGroup()
            .onGloballyPositioned { cuadricula = it }
            // Los círculos se dibujan aquí y no en cada celda: la tinta pasa encima de ellos y debajo de los íconos.
            .drawBehind {
                val radio = DIAMETRO_CATEGORIA.toPx() / 2f
                celdas.forEach { celda -> centros[celda?.id]?.let { drawCircle(base, radio, it) } }
                gota.dibujar(this, tinta)
            },
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        celdas.chunked(COLUMNAS_CATEGORIAS).forEach { fila ->
            Row(Modifier.fillMaxWidth()) {
                fila.forEach { categoria ->
                    val modificador = Modifier.weight(1f)
                    val enCuadricula = Modifier.onGloballyPositioned { lugar ->
                        cuadricula?.takeIf { it.isAttached }?.let { centros[categoria?.id] = it.localPositionOf(lugar, lugar.size.toSize().center) }
                    }
                    if (categoria == null) {
                        CeldaCategoria(
                            nombre = if (mostrarTodasCategorias) {
                                stringResource(R.string.ver_menos_categorias)
                            } else {
                                stringResource(R.string.ver_todas_categorias, categorias.size)
                            },
                            icono = null,
                            elegida = false,
                            cubierta = { false },
                            onClick = { mostrarTodasCategorias = !mostrarTodasCategorias },
                            modifier = modificador,
                            circulo = enCuadricula,
                        )
                    } else {
                        CeldaCategoria(
                            nombre = categoria.nombre,
                            icono = iconoDeCategoria(categoria),
                            elegida = captura.categoriaId == categoria.id,
                            cubierta = { centros[categoria.id]?.let(gota::cubre) ?: false },
                            onClick = { onElegir(categoria.id) },
                            modifier = modificador,
                            circulo = enCuadricula,
                        )
                    }
                }
                repeat(COLUMNAS_CATEGORIAS - fila.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        if (error != null) {
            Text(textoError(error), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
    }
}

/** Ícono en círculo con el nombre abajo. [cubierta]: la tinta ya está debajo del ícono, aunque vaya de paso. */
@Composable
private fun CeldaCategoria(
    nombre: String,
    icono: Int?,
    elegida: Boolean,
    cubierta: () -> Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
    circulo: Modifier,
) {
    val interaccion = remember { MutableInteractionSource() }
    val colores = MaterialTheme.colorScheme
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
            .toqueTactil(interaccion)
            .then(
                if (icono == null) {
                    Modifier.clickable(interactionSource = interaccion, indication = null, role = Role.Button, onClick = onClick)
                } else {
                    Modifier.selectable(elegida, interactionSource = interaccion, indication = null, role = Role.RadioButton, onClick = onClick)
                },
            )
            .padding(vertical = 6.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = circulo.size(DIAMETRO_CATEGORIA),
        ) {
            if (icono != null) {
                val enTinta by remember(nombre) { derivedStateOf(cubierta) }
                Icon(
                    painterResource(icono),
                    contentDescription = null,
                    tint = if (enTinta) colores.onPrimary else TemaFinanzas.colores.icono,
                    modifier = Modifier.size(24.dp),
                )
            } else {
                Text("···", style = MaterialTheme.typography.titleMedium, color = TemaFinanzas.colores.icono)
            }
        }
        Text(
            nombre,
            style = MaterialTheme.typography.bodySmall,
            color = if (elegida) colores.onSurface else colores.onSurfaceVariant,
            fontWeight = if (elegida) FontWeight.SemiBold else null,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Las primeras [CATEGORIAS_VISIBLES_INICIALES] más la elegida, si quedó fuera. */
internal fun categoriasIniciales(categorias: List<Cuenta>, elegida: CuentaId?): List<Cuenta> {
    val iniciales = categorias.take(CATEGORIAS_VISIBLES_INICIALES)
    val seleccionada = elegida?.let { id -> categorias.firstOrNull { it.id == id } }
    return if (seleccionada != null && iniciales.none { it.id == seleccionada.id }) iniciales + seleccionada else iniciales
}

/** Cápsula de tinta entre dos puntos: la cabeza llega antes que la cola, y entre más estirada más delgada. */
private class GotaDeTinta {
    private val cabeza = Animatable(Offset.Zero, Offset.VectorConverter)
    private val cola = Animatable(Offset.Zero, Offset.VectorConverter)
    private val tamano = Animatable(0f)
    private var marcada: CuentaId? = null

    suspend fun marcar(id: CuentaId?, centro: Offset?) {
        val anterior = marcada
        when {
            id == null -> { marcada = null; tamano.snapTo(0f) }
            centro == null -> Unit
            // La primera brota en su lugar.
            anterior == null -> { marcada = id; saltar(centro); brotar() }
            // La cuadrícula cambió de forma ("Ver todas"): la marca se mueve con su categoría.
            anterior == id -> { saltar(centro); brotar() }
            else -> coroutineScope {
                marcada = id
                launch { cabeza.animateTo(centro, spring(dampingRatio = 0.92f, stiffness = 620f)) }
                launch { cola.animateTo(centro, spring(dampingRatio = 0.95f, stiffness = 190f)) }
                launch { brotar() }
            }
        }
    }

    private suspend fun saltar(centro: Offset) {
        cabeza.snapTo(centro)
        cola.snapTo(centro)
    }

    private suspend fun brotar() {
        tamano.animateTo(1f, spring(dampingRatio = 0.68f, stiffness = 520f))
    }

    private var pixelesPorDp = 1f

    private val grosor: Float
        get() {
            val largo = (cabeza.value - cola.value).getDistance() / pixelesPorDp
            return DIAMETRO_CATEGORIA.value * pixelesPorDp * tamano.value * (1f - (largo / 230f).coerceAtMost(0.62f))
        }

    /** Si la tinta tapa lo suficiente de ese ícono como para cambiarle el color. */
    fun cubre(punto: Offset): Boolean {
        val tramo = cabeza.value - cola.value
        val largo2 = tramo.getDistanceSquared()
        val desdeCola = punto - cola.value
        val parte = if (largo2 == 0f) 0f else ((desdeCola.x * tramo.x + desdeCola.y * tramo.y) / largo2).coerceIn(0f, 1f)
        return (desdeCola - tramo * parte).getDistance() < grosor * 0.42f
    }

    fun dibujar(lienzo: DrawScope, color: Color) {
        pixelesPorDp = lienzo.density
        val ancho = grosor
        if (ancho <= 0f) return
        // El círculo aparte: una línea de largo cero no se dibuja igual en todos los teléfonos.
        lienzo.drawCircle(color, ancho / 2f, cabeza.value)
        lienzo.drawLine(color, cola.value, cabeza.value, ancho, StrokeCap.Round)
    }
}
