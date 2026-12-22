package io.github.joako601.finanzas.ui.perfil

import io.github.joako601.finanzas.core.ui.llegaDelDedo
import io.github.joako601.finanzas.ui.componentes.TextoDiscreto
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.joako601.finanzas.R
import androidx.compose.foundation.layout.size
import io.github.joako601.finanzas.core.domain.dinero.Dinero
import io.github.joako601.finanzas.core.domain.libro.Cuenta
import io.github.joako601.finanzas.core.domain.libro.TipoCuenta
import io.github.joako601.finanzas.ui.componentes.enPantalla
import io.github.joako601.finanzas.ui.cuentas.CuentasViewModel
import io.github.joako601.finanzas.ui.tema.TemaFinanzas
import io.github.joako601.finanzas.ui.componentes.ErrorAlGuardar

/**
 * Cuentas y tarjetas: elegir con cuál se abre la captura, archivar las que ya no se usan y
 * reactivar las archivadas. Archivar nunca borra historial.
 */
@Composable
internal fun ContenidoCuentas(viewModel: CuentasViewModel = viewModel(factory = CuentasViewModel.Fabrica)) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val alRegistrar by viewModel.cuentaAlRegistrar.collectAsStateWithLifecycle()
    val error by viewModel.errorCuentas.collectAsStateWithLifecycle()
    DisposableEffect(Unit) { onDispose(viewModel::consumirErrorCuentas) }
    var porArchivar by remember { mutableStateOf<Cuenta?>(null) }
    // Lo que el usuario entiende: saldo en efectivo y débito, deuda (positiva) en una tarjeta.
    fun montoDe(cuenta: Cuenta): Dinero = (estado.saldos[cuenta.id] ?: Dinero.CERO).let { if (cuenta.tipo == TipoCuenta.PASIVO) -it else it }

    Text(
        stringResource(R.string.cuentas_al_registrar),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    ErrorAlGuardar(error)

    Grupo(R.string.cuentas_activas, filas = true) {
    (estado.cuentasDeDinero.map { it.cuenta } + estado.tarjetas).forEach { cuenta ->
        FilaCuenta(
            cuenta = cuenta,
            monto = montoDe(cuenta),
            seleccionada = alRegistrar == cuenta.id,
            onElegir = { viewModel.elegirCuentaAlRegistrar(cuenta.id) },
            accion = R.string.archivar,
            accionHabilitada = viewModel.puedeArchivar(cuenta),
            onAccion = { porArchivar = cuenta },
        )
    }
    }
    if (estado.cuentasDeDinero.size == 1) {
        Text(
            stringResource(R.string.cuentas_ultima_activa),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    if (estado.archivadas.isNotEmpty()) {
        Grupo(R.string.cuentas_archivadas, filas = true) {
            estado.archivadas.forEach { (cuenta) ->
                FilaCuenta(
                    cuenta = cuenta,
                    monto = montoDe(cuenta),
                    seleccionada = null,
                    onElegir = {},
                    accion = R.string.cuentas_reactivar,
                    onAccion = { viewModel.cambiarArchivada(cuenta, archivada = false) },
                )
            }
        }
    }

    porArchivar?.let { cuenta ->
        val monto = montoDe(cuenta)
        AlertDialog(
            modifier = Modifier.llegaDelDedo(),
            onDismissRequest = { porArchivar = null },
            title = { Text(stringResource(R.string.archivar_pregunta, cuenta.nombre)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(if (cuenta.tipo == TipoCuenta.PASIVO) R.string.archivar_tarjeta_ayuda else R.string.archivar_cuenta_ayuda))
                    // Un saldo o una deuda que deja de contar cambia el disponible: se dice con su monto.
                    if (!monto.esCero) {
                        TextoDiscreto(
                            stringResource(
                                if (cuenta.tipo == TipoCuenta.PASIVO) R.string.cuentas_aviso_deuda else R.string.cuentas_aviso_saldo,
                                monto.enPantalla(),
                            ),
                            color = TemaFinanzas.colores.aviso,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.cambiarArchivada(cuenta, archivada = true)
                    porArchivar = null
                }) { Text(stringResource(R.string.archivar)) }
            },
            dismissButton = { TextButton(onClick = { porArchivar = null }) { Text(stringResource(R.string.cancelar)) } },
        )
    }
}

/**
 * Una cuenta con su saldo. Con [seleccionada] no nula, tocarla la elige para registrar
 * (radio); la acción de la derecha archiva o reactiva.
 */
@Composable
private fun FilaCuenta(
    cuenta: Cuenta,
    monto: Dinero,
    seleccionada: Boolean?,
    onElegir: () -> Unit,
    @StringRes accion: Int,
    onAccion: () -> Unit,
    accionHabilitada: Boolean = true,
) {
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 56.dp)
                .then(
                    if (seleccionada != null) Modifier.selectable(selected = seleccionada, role = Role.RadioButton, onClick = onElegir) else Modifier,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (seleccionada != null) RadioButton(selected = seleccionada, onClick = null)
            Column(Modifier.padding(start = if (seleccionada != null) 8.dp else 0.dp)) {
                Text(cuenta.nombre, style = MaterialTheme.typography.bodyLarge)
                TextoDiscreto(
                    monto.enPantalla(),
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        TextButton(onClick = onAccion, enabled = accionHabilitada) { Text(stringResource(accion)) }
    }
}
