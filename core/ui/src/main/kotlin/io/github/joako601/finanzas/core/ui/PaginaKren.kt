package io.github.joako601.finanzas.core.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * El cuerpo de una pestaña o subpantalla dentro de su `Scaffold`: se desplaza, deja 20 dp a los
 * lados y en una pantalla ancha se centra con 480 dp como máximo. [abajo] se suma a la barra del
 * sistema: es lo que tapa la barra de navegación más el aire al final.
 */
@Composable
fun PaginaKren(
    margenes: PaddingValues,
    arriba: Dp,
    abajo: Dp,
    separacion: Dp,
    contenido: @Composable ColumnScope.() -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = margenes.calculateTopPadding())
            .consumeWindowInsets(margenes),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 480.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = arriba, bottom = margenes.calculateBottomPadding() + abajo),
            verticalArrangement = Arrangement.spacedBy(separacion),
            content = contenido,
        )
    }
}
