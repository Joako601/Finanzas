package io.github.joako601.finanzas.ui.componentes

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import io.github.joako601.finanzas.R
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.joako601.finanzas.core.domain.dinero.Dinero
import io.github.joako601.finanzas.ui.tema.TemaFinanzas
import io.github.joako601.finanzas.nube.componentes.MONTO_OCULTO

/**
 * Tarjeta blanca (gris carbón en modo oscuro) sin elevación y con borde sutil de 1 dp:
 * el bloque básico de la interfaz ("Aireada Apple").
 */
@Composable
fun TarjetaFinanzas(modifier: Modifier = Modifier, contenido: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        content = contenido,
    )
}

/** Modo discreto: con `true`, los montos de Inicio se muestran como [MONTO_OCULTO]. */
val LocalMontosOcultos = staticCompositionLocalOf { false }

/** El ojo del modo discreto, para usar la app en público: "$ ••••" en lugar de montos. */
@Composable
fun BotonModoDiscreto(onAlternar: () -> Unit) {
    val oculto = LocalMontosOcultos.current
    androidx.compose.material3.IconButton(onClick = onAlternar) {
        Icon(
            painterResource(if (oculto) R.drawable.ic_ojo_tachado else R.drawable.ic_ojo),
            contentDescription = stringResource(if (oculto) R.string.mostrar_montos else R.string.ocultar_montos),
        )
    }
}

/** El monto formateado, o [MONTO_OCULTO] en modo discreto. */
@Composable
fun Dinero.enPantalla(): String = if (LocalMontosOcultos.current) MONTO_OCULTO else formatear()

/** Ícono dentro de un círculo de color suave, como encabezado de una fila. */
@Composable
fun IconoEnCirculo(
    @DrawableRes icono: Int,
    tamano: Dp = 40.dp,
    fondo: Color = TemaFinanzas.colores.fondoIcono,
    tinte: Color = TemaFinanzas.colores.icono,
) {
    Box(
        modifier = Modifier
            .size(tamano)
            .clip(CircleShape)
            .background(fondo),
        contentAlignment = Alignment.Center,
    ) {
        // Decorativo: el nombre de la categoría ya está escrito al lado.
        Icon(painterResource(icono), contentDescription = null, tint = tinte, modifier = Modifier.size(tamano * 0.55f))
    }
}

