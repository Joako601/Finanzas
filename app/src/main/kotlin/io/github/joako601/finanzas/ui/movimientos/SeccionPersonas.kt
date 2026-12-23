package io.github.joako601.finanzas.ui.movimientos

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.joako601.finanzas.R
import io.github.joako601.finanzas.core.domain.libro.Cuenta
import io.github.joako601.finanzas.ui.componentes.IconoEnCirculo
import io.github.joako601.finanzas.ui.componentes.TarjetaKren
import io.github.joako601.finanzas.ui.componentes.TextoDiscreto
import io.github.joako601.finanzas.ui.componentes.TituloSeccion
import io.github.joako601.finanzas.ui.componentes.enPantalla
import io.github.joako601.finanzas.ui.cuentas.SaldoCuenta

/** Lo que se puede hacer con "Me deben / Debo"; tocar a alguien lo edita como a una cuenta. */
class AccionesPersonas(
    val agregar: () -> Unit = {},
    /** `true` = le doy dinero (prestar o pagarle); `false` = me lo da. */
    val mover: (Cuenta, Boolean) -> Unit = { _, _ -> },
)

/** Con quién hay préstamos y cuánto se debe (D-035). Los montos van sin signo ni color: no son gasto ni ingreso. */
@Composable
internal fun SeccionPersonas(personas: List<SaldoCuenta>, acciones: AccionesPersonas, onEditar: (SaldoCuenta) -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.fillMaxWidth().padding(start = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            TituloSeccion(stringResource(R.string.personas_titulo), Modifier.weight(1f))
            TextButton(onClick = acciones.agregar) { Text(stringResource(R.string.agregar_recurrente)) }
        }
        TarjetaKren(Modifier.fillMaxWidth()) {
            personas.forEachIndexed { indice, persona ->
                if (indice > 0) HorizontalDivider(Modifier.padding(start = 72.dp, end = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                FilaPersona(persona, acciones, onEditar = { onEditar(persona) })
            }
        }
    }
}

@Composable
private fun FilaPersona(persona: SaldoCuenta, acciones: AccionesPersonas, onEditar: () -> Unit) {
    val (cuenta, saldo) = persona
    val situacion = when {
        saldo.esPositivo -> R.string.te_debe
        saldo.esNegativo -> R.string.le_debes
        else -> R.string.a_mano
    }
    ListItem(
        modifier = Modifier.clickable(onClickLabel = stringResource(R.string.editar_persona), onClick = onEditar),
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        leadingContent = { IconoEnCirculo(R.drawable.ic_cat_transferencia) },
        headlineContent = { Text(cuenta.nombre, style = MaterialTheme.typography.titleMedium) },
        supportingContent = { Text(stringResource(situacion)) },
        trailingContent = {
            TextoDiscreto(
                saldo.absoluto().enPantalla(),
                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurface,
            )
        },
    )
    Row(Modifier.padding(start = 60.dp, bottom = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(onClick = { acciones.mover(cuenta, true) }) { Text(stringResource(R.string.le_di)) }
        TextButton(onClick = { acciones.mover(cuenta, false) }) { Text(stringResource(R.string.me_dio)) }
    }
}
