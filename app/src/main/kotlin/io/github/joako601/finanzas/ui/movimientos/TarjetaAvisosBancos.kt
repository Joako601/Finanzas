package io.github.joako601.finanzas.ui.movimientos

import androidx.compose.material3.AssistChip
import androidx.compose.runtime.remember
import io.github.joako601.finanzas.core.domain.recurrentes.Recurrente
import io.github.joako601.finanzas.core.domain.recurrentes.fijoDelAviso
import io.github.joako601.finanzas.ui.componentes.TextoDiscreto
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.joako601.finanzas.FinanzasApp
import io.github.joako601.finanzas.R
import io.github.joako601.finanzas.core.domain.aviso.AvisoPendiente
import io.github.joako601.finanzas.core.domain.libro.ClaseRegistro
import io.github.joako601.finanzas.ui.componentes.IconoEnCirculo
import io.github.joako601.finanzas.ui.componentes.TarjetaFinanzas
import io.github.joako601.finanzas.ui.componentes.enPantalla
import io.github.joako601.finanzas.ui.formatoCorto
import io.github.joako601.finanzas.ui.tema.TemaFinanzas

/** Lo que Inicio necesita para mostrar las sugerencias de los bancos. */
class AvisosBancos(
    val pendientes: List<AvisoPendiente> = emptyList(),
    val revisar: (AvisoPendiente, Recurrente?) -> Unit = { _, _ -> },
    val descartar: (AvisoPendiente) -> Unit = {},
    /** Pagos y cobros fijos, para ofrecer el que corresponda a cada aviso. */
    val fijos: List<Recurrente> = emptyList(),
)

/**
 * Movimientos que avisaron los bancos, por confirmar. Tocar uno abre la hoja de registro ya
 * llena; la ✕ lo descarta. Muestra los [MAXIMO] más recientes y cuántos quedan.
 */
@Composable
fun TarjetaAvisosBancos(avisos: AvisosBancos, modifier: Modifier = Modifier) {
    if (avisos.pendientes.isEmpty()) return
    val preferencias = (LocalContext.current.applicationContext as FinanzasApp).contenedor.preferenciasLectura
    val apps by preferencias.apps.collectAsState()
    val nombres = apps.associate { it.paquete to it.nombre }

    TarjetaFinanzas(modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Column(Modifier.padding(vertical = 12.dp)) {
            Text(
                pluralStringResource(R.plurals.avisos_bancos_titulo, avisos.pendientes.size, avisos.pendientes.size),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            )
            avisos.pendientes.take(MAXIMO).forEach { p ->
                FilaAviso(
                    p,
                    nombres[p.paquete] ?: p.paquete,
                    onRevisar = { avisos.revisar(p, null) },
                    onDescartar = { avisos.descartar(p) },
                )
                val fijo = remember(p, avisos.fijos) { fijoDelAviso(p.aviso, p.fecha(), avisos.fijos) }
                if (fijo != null) {
                    val texto = if (fijo.clase == ClaseRegistro.GASTO) R.string.avisos_bancos_es_pago else R.string.avisos_bancos_es_cobro
                    AssistChip(
                        onClick = { avisos.revisar(p, fijo) },
                        label = { Text(stringResource(texto, fijo.nombre)) },
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                }
            }
            val resto = avisos.pendientes.size - MAXIMO
            if (resto > 0) {
                Text(
                    pluralStringResource(R.plurals.avisos_bancos_mas, resto, resto),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun FilaAviso(p: AvisoPendiente, banco: String, onRevisar: () -> Unit, onDescartar: () -> Unit) {
    val aviso = p.aviso
    val (signo, color) = if (aviso.clase == ClaseRegistro.GASTO) "−" to TemaFinanzas.colores.gasto else "+" to TemaFinanzas.colores.ingreso
    val titulo = aviso.detalle ?: stringResource(
        if (aviso.clase == ClaseRegistro.GASTO) R.string.avisos_bancos_pago else R.string.avisos_bancos_recibido,
    )
    val detalle = listOfNotNull(
        banco,
        p.fecha().formatoCorto(),
        stringResource(R.string.avisos_bancos_sin_verificar).takeUnless { aviso.verificado },
    ).joinToString(" · ")

    ListItem(
        modifier = Modifier.clickable(onClickLabel = stringResource(R.string.avisos_bancos_revisar), onClick = onRevisar),
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        leadingContent = { IconoEnCirculo(R.drawable.ic_banco) },
        headlineContent = { Text(titulo, style = MaterialTheme.typography.titleSmall, maxLines = 1) },
        supportingContent = { Text(detalle) },
        trailingContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextoDiscreto(signo + aviso.monto.enPantalla(), color = color, style = MaterialTheme.typography.titleMedium)
                IconButton(onClick = onDescartar) {
                    Icon(painterResource(R.drawable.ic_cerrar), contentDescription = stringResource(R.string.avisos_bancos_descartar))
                }
            }
        },
    )
}

private const val MAXIMO = 3
