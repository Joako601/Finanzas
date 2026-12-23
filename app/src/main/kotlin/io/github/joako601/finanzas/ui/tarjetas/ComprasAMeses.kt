package io.github.joako601.finanzas.ui.tarjetas

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.joako601.finanzas.R
import io.github.joako601.finanzas.core.domain.dinero.sumar
import io.github.joako601.finanzas.ui.componentes.TextoDiscreto
import io.github.joako601.finanzas.ui.componentes.enPantalla
import io.github.joako601.finanzas.ui.formatoMesCorto

/** Las compras a meses de una tarjeta (D-022): cuánto llevan, cuándo terminan y su cuota. */
@Composable
internal fun BloqueCompras(resumen: ResumenTarjeta, titulo: String) {
    val ultimoCorte = resumen.analisis.ultimoCorte
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = titulo,
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.semantics { heading() },
        )
        resumen.compras.forEach { compra ->
            FilaDatoDetalle(
                etiqueta = stringResource(
                    R.string.msi_fila,
                    compra.movimiento.descripcion.ifBlank { compra.total.enPantalla() },
                    compra.facturadasAl(ultimoCorte),
                    compra.meses,
                    "${compra.terminaEl.formatoMesCorto()} ${compra.terminaEl.year}",
                ),
                valor = stringResource(R.string.msi_cuota, compra.cuota.enPantalla()),
            )
        }
        FilaDatoDetalle(
            etiqueta = stringResource(R.string.msi_por_facturar),
            valor = resumen.compras.map { it.porFacturarAl(ultimoCorte) }.sumar().enPantalla(),
        )
    }
}

/** Lo que se paga al mes a meses sin intereses entre todas las tarjetas; tocarlo abre la lista. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RenglonMeses(tarjetas: List<ResumenTarjeta>) {
    val conCompras = tarjetas.filter { it.compras.isNotEmpty() }
    if (conCompras.isEmpty()) return
    var abierta by rememberSaveable { mutableStateOf(false) }
    val alMes = stringResource(R.string.msi_cuota, conCompras.flatMap { it.compras }.map { it.cuota }.sumar().enPantalla())
    Row(
        Modifier.fillMaxWidth().clickable { abierta = true }.heightIn(min = 48.dp).padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(R.string.msi_plazo),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        TextoDiscreto(alMes, style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"))
    }
    if (!abierta) return
    ModalBottomSheet(
        onDismissRequest = { abierta = false },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Column {
                Text(
                    stringResource(R.string.msi_plazo),
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.semantics { heading() },
                )
                TextoDiscreto(
                    alMes,
                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            conCompras.forEach { BloqueCompras(it, it.tarjeta.cuenta.nombre) }
        }
    }
}
