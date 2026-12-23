package io.github.joako601.finanzas.ui.cuentas

import io.github.joako601.finanzas.core.ui.llegaDelDedo
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.joako601.finanzas.R
import io.github.joako601.finanzas.core.domain.libro.esEfectivo
import io.github.joako601.finanzas.ui.componentes.Campo
import io.github.joako601.finanzas.ui.componentes.TECLADO_MONTO
import io.github.joako601.finanzas.ui.componentes.ErrorAlGuardar

/**
 * Diálogo para dar de alta o editar una cuenta de efectivo o débito con su saldo actual. Al
 * editar ofrece "Archivar cuenta", que se confirma en el mismo diálogo.
 */
@Composable
fun DialogoNuevaCuenta(
    nuevaCuenta: NuevaCuenta,
    onCambiarNombre: (String) -> Unit,
    onCambiarSaldo: (String) -> Unit,
    onCambiarClabe: (String) -> Unit,
    onCambiarTerminacion: (String) -> Unit,
    /** Solo en una persona: quién le debe a quién. */
    onCambiarLeDebo: (Boolean) -> Unit,
    /** Solo al crear: el usuario marcó Crédito; la tarjeta tiene su propio formulario. */
    onElegirCredito: () -> Unit,
    onGuardar: () -> Unit,
    onCerrar: () -> Unit,
    onPedirArchivar: () -> Unit = {},
    onCancelarArchivar: () -> Unit = {},
    onArchivar: () -> Unit = {},
    puedeArchivar: Boolean = true,
    /** Al editar: cierra el diálogo y abre la búsqueda filtrada por esta cuenta. `null` = no se ofrece. */
    onVerMovimientos: (() -> Unit)? = null,
) {
    val editando = nuevaCuenta.editando
    if (editando != null && nuevaCuenta.confirmandoArchivar) {
        ConfirmarArchivar(
            nombre = editando.cuenta.nombre,
            ayuda = stringResource(if (nuevaCuenta.persona) R.string.archivar_persona_ayuda else R.string.archivar_cuenta_ayuda),
            trabajando = nuevaCuenta.guardando,
            error = nuevaCuenta.errorAlGuardar,
            onArchivar = onArchivar,
            onCancelar = onCancelarArchivar,
        )
        return
    }
    val esEdicion = editando != null
    // Efectivo solo cambia de saldo: sin nombre, banco ni archivar.
    val esEfectivo = editando?.cuenta?.esEfectivo == true
    val persona = nuevaCuenta.persona
    val titulo = when {
        persona -> if (esEdicion) R.string.editar_persona else R.string.nueva_persona
        else -> if (esEdicion) R.string.editar_cuenta else R.string.nueva_cuenta
    }
    AlertDialog(
        modifier = Modifier.llegaDelDedo(),
        onDismissRequest = onCerrar,
        title = {
            Text(if (esEfectivo) editando.cuenta.nombre else stringResource(titulo))
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                if (!esEdicion && !persona) {
                    if (nuevaCuenta.permitirCredito) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = true, onClick = {}, label = { Text(stringResource(R.string.debito)) })
                            FilterChip(
                                selected = false,
                                onClick = onElegirCredito,
                                enabled = !nuevaCuenta.guardando,
                                label = { Text(stringResource(R.string.credito)) },
                            )
                        }
                    }
                    SelectorBanco(nuevaCuenta.nombre, stringResource(R.string.sufijo_debito), onCambiarNombre)
                }
                if (!esEfectivo) {
                    Campo(
                        valor = nuevaCuenta.nombre,
                        onCambio = onCambiarNombre,
                        etiqueta = stringResource(if (persona) R.string.nombre_persona else R.string.nombre_cuenta),
                        error = if (nuevaCuenta.errorNombre) stringResource(R.string.error_nombre_vacio) else null,
                        teclado = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
                    )
                }
                if (persona) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(false to R.string.me_debe, true to R.string.le_debo).forEach { (leDebo, texto) ->
                            FilterChip(
                                selected = nuevaCuenta.leDebo == leDebo,
                                onClick = { onCambiarLeDebo(leDebo) },
                                label = { Text(stringResource(texto)) },
                            )
                        }
                    }
                }
                Campo(
                    valor = nuevaCuenta.saldoTexto,
                    onCambio = onCambiarSaldo,
                    etiqueta = stringResource(if (persona) R.string.cuanto_hoy else R.string.saldo_actual),
                    prefijo = "$",
                    error = if (nuevaCuenta.errorSaldo) stringResource(R.string.error_saldo_invalido) else null,
                    teclado = TECLADO_MONTO.copy(imeAction = if (esEfectivo || persona) ImeAction.Done else ImeAction.Next),
                )
                if (!esEfectivo && !persona) {
                    Text(
                        text = stringResource(R.string.datos_opcionales),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Campo(
                        valor = nuevaCuenta.clabe,
                        onCambio = onCambiarClabe,
                        etiqueta = stringResource(R.string.clabe),
                        error = if (nuevaCuenta.errorClabe) stringResource(R.string.error_clabe_invalida) else null,
                        teclado = TECLADO_DIGITOS,
                    )
                    CampoTerminacion(nuevaCuenta.terminacion, onCambiarTerminacion, nuevaCuenta.errorTerminacion)
                }
                if (esEdicion) {
                    Text(
                        text = stringResource(R.string.editar_cuenta_ayuda),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (onVerMovimientos != null) {
                        TextButton(
                            onClick = onVerMovimientos,
                            enabled = !nuevaCuenta.guardando,
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) { Text(stringResource(R.string.ver_movimientos)) }
                    }
                    // La última cuenta de efectivo o débito no se archiva (D-022).
                    if (puedeArchivar) {
                        TextButton(
                            onClick = onPedirArchivar,
                            enabled = !nuevaCuenta.guardando,
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) { Text(stringResource(if (persona) R.string.archivar else R.string.archivar_cuenta)) }
                    }
                }
                ErrorAlGuardar(nuevaCuenta.errorAlGuardar)
            }
        },
        confirmButton = {
            TextButton(onClick = onGuardar, enabled = !nuevaCuenta.guardando) {
                Text(stringResource(if (esEdicion) R.string.guardar else R.string.crear))
            }
        },
        dismissButton = {
            TextButton(onClick = onCerrar) { Text(stringResource(R.string.cancelar)) }
        },
    )
}

/** Bancos que más se usan en México; solo nombre, sin logos ni colores (D-014). */
private val BANCOS = listOf("BBVA", "Nu", "Santander", "Banorte", "Banamex", "Mercado Pago", "HSBC", "Banco Azteca")

private val TECLADO_DIGITOS = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Next)

/**
 * Chips de banco: tocar uno escribe "BBVA débito" en el nombre, que sigue editable.
 * "Otro" lo borra para escribirlo. El banco no se guarda aparte: el nombre basta.
 */
@Composable
internal fun SelectorBanco(nombre: String, sufijo: String, onCambiarNombre: (String) -> Unit) {
    var otro by rememberSaveable { mutableStateOf(false) }
    val elegido = BANCOS.firstOrNull { nombre == it || nombre.startsWith("$it ") }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        BANCOS.forEach { banco ->
            FilterChip(
                selected = banco == elegido,
                onClick = {
                    otro = false
                    onCambiarNombre("$banco $sufijo")
                },
                label = { Text(banco) },
            )
        }
        FilterChip(
            selected = elegido == null && (otro || nombre.isNotBlank()),
            onClick = {
                otro = true
                // Solo borra lo que puso un chip; "BBVA nómina" escrito a mano se queda.
                if (nombre == "$elegido $sufijo") onCambiarNombre("")
            },
            label = { Text(stringResource(R.string.banco_otro)) },
        )
    }
}

/** Últimos 4 dígitos de la tarjeta; lo usan la cuenta de débito y la tarjeta de crédito. */
@Composable
internal fun CampoTerminacion(valor: String, onCambio: (String) -> Unit, error: Boolean) {
    Campo(
        valor = valor,
        onCambio = onCambio,
        etiqueta = stringResource(R.string.terminacion),
        error = if (error) stringResource(R.string.error_terminacion) else null,
        teclado = TECLADO_DIGITOS.copy(imeAction = ImeAction.Done),
    )
}

/**
 * Confirmación de archivar una cuenta o tarjeta. No es borrar: los movimientos se conservan;
 * por eso el botón no va en rojo.
 */
@Composable
internal fun ConfirmarArchivar(
    nombre: String,
    ayuda: String,
    trabajando: Boolean,
    error: Boolean,
    onArchivar: () -> Unit,
    onCancelar: () -> Unit,
) {
    AlertDialog(
        modifier = Modifier.llegaDelDedo(),
        onDismissRequest = { if (!trabajando) onCancelar() },
        title = { Text(stringResource(R.string.archivar_pregunta, nombre)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(ayuda, style = MaterialTheme.typography.bodyMedium)
                ErrorAlGuardar(error)
            }
        },
        confirmButton = {
            TextButton(onClick = onArchivar, enabled = !trabajando) { Text(stringResource(R.string.archivar)) }
        },
        dismissButton = {
            TextButton(onClick = onCancelar, enabled = !trabajando) { Text(stringResource(R.string.cancelar)) }
        },
    )
}
