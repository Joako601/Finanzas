package io.github.joako601.finanzas.ui.componentes

import androidx.annotation.DrawableRes
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import io.github.joako601.finanzas.R

/** Fondo del punto y del círculo del ícono, y el color del ícono encima. */
internal data class ColorCategoria(val fondo: Color, val icono: Color)

private val Blanco = Color(0xFFFFFFFF)
private val Tinta = Color(0xFF111111)

private fun par(fondo: Long, icono: Color) = ColorCategoria(Color(fondo), icono)

/*
 * Excepción a "cero color decorativo", solo en la tarjeta de categorías (D-031): el color dice
 * qué es cada punto. Es de la categoría, no de su lugar en la lista: Renta es azul en
 * cualquier mes. La paleta evita el rojo de gasto, el verde de ingreso y el naranja de aviso.
 */
private val claros: Map<Int, ColorCategoria> = mapOf(
    R.drawable.ic_cat_casa to par(0xFF054FC9, Blanco),
    R.drawable.ic_cat_super to par(0xFF21B1AF, Tinta),
    R.drawable.ic_cat_comida to par(0xFFFC7260, Tinta),
    R.drawable.ic_cat_transporte to par(0xFF4086F3, Blanco),
    R.drawable.ic_cat_gasolina to par(0xFF6E2E90, Blanco),
    R.drawable.ic_cat_servicios to par(0xFFD6B202, Tinta),
    R.drawable.ic_cat_suscripciones to par(0xFFF885DA, Tinta),
    R.drawable.ic_cat_regalos to par(0xFFB13562, Blanco),
    R.drawable.ic_cat_salud to par(0xFF6BA204, Blanco),
    R.drawable.ic_cat_internet to par(0xFF86630F, Blanco),
    R.drawable.ic_cat_educacion to par(0xFF00838C, Blanco),
    R.drawable.ic_cat_ropa to par(0xFFACA9F9, Tinta),
    R.drawable.ic_cat_entretenimiento to par(0xFFC351B0, Blanco),
    R.drawable.ic_cat_mascotas to par(0xFFB69985, Tinta),
    R.drawable.ic_cat_impuestos to par(0xFF4E5B87, Blanco),
)

private val oscuros: Map<Int, ColorCategoria> = mapOf(
    R.drawable.ic_cat_casa to par(0xFF0A64D6, Blanco),
    R.drawable.ic_cat_super to par(0xFF19A4A1, Blanco),
    R.drawable.ic_cat_comida to par(0xFFED7D63, Tinta),
    R.drawable.ic_cat_transporte to par(0xFF6E93FF, Tinta),
    R.drawable.ic_cat_gasolina to par(0xFF8A4FA5, Blanco),
    R.drawable.ic_cat_servicios to par(0xFFCDBD2D, Tinta),
    R.drawable.ic_cat_suscripciones to par(0xFFFF8CD9, Tinta),
    R.drawable.ic_cat_regalos to par(0xFFD0316B, Blanco),
    R.drawable.ic_cat_salud to par(0xFF4CA609, Blanco),
    R.drawable.ic_cat_internet to par(0xFF906303, Blanco),
    R.drawable.ic_cat_educacion to par(0xFF377676, Blanco),
    R.drawable.ic_cat_ropa to par(0xFFB2AEFD, Tinta),
    R.drawable.ic_cat_entretenimiento to par(0xFFCF6AD4, Blanco),
    R.drawable.ic_cat_mascotas to par(0xFFCBB5A1, Tinta),
    R.drawable.ic_cat_impuestos to par(0xFF777FAC, Blanco),
)

/** Color de la categoría según su ícono; "Otros gastos", "Otras categorías" y las sin ícono van en gris. */
@Composable
@ReadOnlyComposable
internal fun colorDeCategoria(@DrawableRes icono: Int): ColorCategoria {
    val oscuro = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    return (if (oscuro) oscuros else claros)[icono]
        ?: ColorCategoria(if (oscuro) Color(0xFF8E8E93) else Color(0xFF77777C), Blanco)
}
